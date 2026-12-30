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
    private static final int DRY_CHECK_INTERVAL = 20;
    private static final int DRY_CHUNK_BUCKETS = 10;

    private static final Map<World, Set<WeatherShieldField>> fields = new WeakHashMap<>();

    private final int x, y, z;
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
    private byte[] dryChunks;
    private byte refreshBucket;

    public WeatherShieldField(int x, int y, int z, int tier, boolean expanded) {
        this.x = x;
        this.y = y;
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

    public static boolean protects(World world, int x, int y, int z) {
        if (world.isRemote) return ClientWeatherShields.protects(world, x, y, z);
        Set<WeatherShieldField> active = fields.get(world);
        if (active == null) return false;
        for (WeatherShieldField field : active) {
            if (y < rainFloor(field.x, field.y, field.z, x, z, field.radius())) return true;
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

    public record Area(int x, int y, int z, int radius, int previewBase) {

        public Area(int x, int y, int z, int radius) {
            this(x, y, z, radius, 0);
        }

        public int rainFloor(int blockX, int blockZ) {
            return WeatherShieldField.rainFloor(x, y, z, blockX, blockZ, radius);
        }
    }

    public static List<Area> nearby(World world, int playerX, int playerZ) {
        Set<WeatherShieldField> active = fields.get(world);
        if (active == null || active.isEmpty()) return Collections.emptyList();
        List<Area> areas = new ArrayList<>();
        for (WeatherShieldField field : active) {
            int reach = field.preview ? field.expandedRadius + 256 : field.radius() + 64;
            if (field.contains(playerX, playerZ, reach)) {
                areas.add(new Area(field.x, field.y, field.z, field.radius(), field.preview ? field.baseRadius : 0));
            }
        }
        return areas;
    }

    boolean contains(int blockX, int blockZ, int radius) {
        return distanceSquared(x, z, blockX, blockZ) <= radius * radius;
    }

    private static int rainFloor(int x, int y, int z, int blockX, int blockZ, int radius) {
        double remaining = radius * radius - distanceSquared(x, z, blockX, blockZ);
        if (radius == 0 || remaining < 0) return Integer.MIN_VALUE;
        return y + 1 + (int) Math.floor(0.5 + Math.sqrt(remaining));
    }

    private static double distanceSquared(int x, int z, int blockX, int blockZ) {
        double dx = Math.max(0, Math.abs((double) blockX - x) - 0.5);
        double dz = Math.max(0, Math.abs((double) blockZ - z) - 0.5);
        return dx * dx + dz * dz;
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
        if (!foundWetBlock) dryTicks = DRY_CHECK_INTERVAL - 1;
        return foundWetBlock;
    }

    private boolean findWetBlock(World world) {
        if (canPrecipitate(world, x, z)) {
            wetX = x;
            wetZ = z;
            return true;
        }
        int minX = (x - expandedRadius) >> 4;
        int maxX = (x + expandedRadius) >> 4;
        int minZ = (z - expandedRadius) >> 4;
        int maxZ = (z + expandedRadius) >> 4;
        if (dryChunks == null) dryChunks = new byte[(maxX - minX + 1) * (maxZ - minZ + 1)];
        refreshBucket = (byte) (refreshBucket % DRY_CHUNK_BUCKETS + 1);
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                int index = (cx - minX) * (maxZ - minZ + 1) + cz - minZ;
                int startX = cx << 4;
                int startZ = cz << 4;
                if (!world.blockExists(startX, 0, startZ)) {
                    dryChunks[index] = 0;
                    continue;
                }
                if (dryChunks[index] != 0 && dryChunks[index] != refreshBucket) continue;
                dryChunks[index] = 0;
                for (int bx = startX; bx < startX + 16; bx++) {
                    for (int bz = startZ; bz < startZ + 16; bz++) {
                        if (contains(bx, bz, expandedRadius) && canPrecipitate(world, bx, bz)) {
                            wetX = bx;
                            wetZ = bz;
                            return true;
                        }
                    }
                }
                dryChunks[index] = (byte) (index % DRY_CHUNK_BUCKETS + 1);
            }
        }
        return false;
    }

    private static boolean canPrecipitate(World world, int x, int z) {
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        return biome.canSpawnLightningBolt() || biome.getEnableSnow();
    }
}
