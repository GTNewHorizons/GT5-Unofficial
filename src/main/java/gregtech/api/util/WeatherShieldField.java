package gregtech.api.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

public final class WeatherShieldField {

    public static final int STARTUP_TICKS = 200;

    private static final Map<World, Set<WeatherShieldField>> fields = new WeakHashMap<>();

    private final int x, z;
    private final int baseRadius;
    private final int expandedRadius;
    private final long cost;
    private boolean expanded;
    private boolean enabled = true;
    private boolean preview;
    private boolean canResume;
    private int wetX, wetZ;
    private boolean foundWetBlock;
    private int dryTicks;

    public WeatherShieldField(int x, int z, int tier, boolean expanded) {
        this.x = x;
        this.z = z;
        baseRadius = baseRadius(tier);
        expandedRadius = baseRadius * 4;
        cost = consumption(tier);
        this.expanded = expanded;
        canResume = expanded;
    }

    public static int baseRadius(int tier) {
        return 4 + 12 * tier;
    }

    public static long consumption(int tier) {
        return 1L << (2 * tier);
    }

    public void register(World world) {
        fields.computeIfAbsent(world, ignored -> Collections.newSetFromMap(new WeakHashMap<>()))
            .add(this);
    }

    public void remove(World world) {
        Set<WeatherShieldField> active = fields.get(world);
        if (active != null) active.remove(this);
    }

    public static boolean protects(World world, int x, int z) {
        if (world.isRemote) return ClientWeatherShields.protects(world, x, z);
        Set<WeatherShieldField> active = fields.get(world);
        if (active == null) return false;
        for (WeatherShieldField field : active) {
            if (field.enabled && field.contains(x, z, field.radius())) return true;
        }
        return false;
    }

    public int radius() {
        return enabled ? (expanded ? expandedRadius : baseRadius) : 0;
    }

    public void setDisplayState(boolean enabled, boolean preview) {
        this.enabled = enabled;
        this.preview = preview;
    }

    public record Area(int x, int z, int radius, int previewBase) {

        public Area(int x, int z, int radius) {
            this(x, z, radius, 0);
        }

        public boolean contains(int blockX, int blockZ) {
            return radius > 0 && intersects(x, z, blockX, blockZ, radius);
        }
    }

    public static List<Area> nearby(World world, int playerX, int playerZ) {
        Set<WeatherShieldField> active = fields.get(world);
        if (active == null || active.isEmpty()) return Collections.emptyList();
        List<Area> areas = new ArrayList<>();
        for (WeatherShieldField field : active) {
            int reach = field.preview ? field.expandedRadius + 256 : field.radius() + 64;
            if (field.contains(playerX, playerZ, reach)) {
                areas.add(new Area(field.x, field.z, field.radius(), field.preview ? field.baseRadius : 0));
            }
        }
        return areas;
    }

    boolean contains(int blockX, int blockZ, int radius) {
        return intersects(x, z, blockX, blockZ, radius);
    }

    private static boolean intersects(int x, int z, int blockX, int blockZ, int radius) {
        double dx = Math.max(0, Math.abs((double) blockX - x) - 0.5);
        double dz = Math.max(0, Math.abs((double) blockZ - z) - 0.5);
        return dx * dx + dz * dz <= radius * radius;
    }

    public boolean isExpanded() {
        return expanded;
    }

    public boolean canResume() {
        return canResume;
    }

    public long tick(World world, long energy, boolean raining) {
        expanded = energy >= (canResume ? cost : STARTUP_TICKS * cost);
        long usage = expanded && raining && hasPrecipitation(world) ? cost : 0;
        canResume = expanded && energy - usage >= cost;
        if (!raining || !expanded) dryTicks = 0;
        return usage;
    }

    private boolean hasPrecipitation(World world) {
        if (foundWetBlock && world.blockExists(wetX, 0, wetZ) && canPrecipitate(world, wetX, wetZ)) return true;
        foundWetBlock = false;
        if (dryTicks > 0) {
            dryTicks--;
            return false;
        }
        foundWetBlock = findWetBlock(world);
        if (!foundWetBlock) dryTicks = 19;
        return foundWetBlock;
    }

    private boolean findWetBlock(World world) {
        if (canPrecipitate(world, x, z)) {
            wetX = x;
            wetZ = z;
            return true;
        }
        for (int cx = (x - expandedRadius) >> 4; cx <= (x + expandedRadius) >> 4; cx++) {
            for (int cz = (z - expandedRadius) >> 4; cz <= (z + expandedRadius) >> 4; cz++) {
                int startX = cx << 4;
                int startZ = cz << 4;
                if (!world.blockExists(startX, 0, startZ)) continue;
                for (int bx = startX; bx < startX + 16; bx++) {
                    for (int bz = startZ; bz < startZ + 16; bz++) {
                        if (contains(bx, bz, expandedRadius) && canPrecipitate(world, bx, bz)) {
                            wetX = bx;
                            wetZ = bz;
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean canPrecipitate(World world, int x, int z) {
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        return biome.canSpawnLightningBolt() || biome.getEnableSnow();
    }
}
