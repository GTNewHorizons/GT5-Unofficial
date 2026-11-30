package gregtech.api.pollution;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.world.World;

import gregtech.GTMod;
import gregtech.api.enums.TickTime;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

@ParametersAreNonnullByDefault
public class FieldPollutionType implements PollutionType {

    private static final int UPDATE_INTERVAL_TICKS = TickTime.SECOND;

    private final String id;
    private final int maxRadius;
    private final Int2ObjectOpenHashMap<SourceGrid> dimensions = new Int2ObjectOpenHashMap<>();

    public FieldPollutionType(String id, int maxRadius) {
        this.id = id;
        this.maxRadius = maxRadius;
    }

    @Override
    public String getId() {
        return id;
    }

    public int getMaxRadius() {
        return maxRadius;
    }

    public void emit(World world, int x, int y, int z, double strength, int radius) {
        if (world.isRemote || !GTMod.proxy.mPollution) return;
        if (strength == 0 || radius <= 0) {
            remove(world, x, y, z);
            return;
        }

        long now = world.getTotalWorldTime();
        List<Source> sources = grid(world).sourcesInChunkOf(x, z);
        Source existing = findSourceAt(sources, x, y, z);
        if (existing != null) {
            existing.emit(strength, radius, now);
        } else {
            sources.add(new Source(x, y, z, strength, radius, now));
        }
    }

    public void remove(World world, int x, int y, int z) {
        SourceGrid grid = dimensions.get(world.provider.dimensionId);
        if (grid == null) return;
        grid.sourcesInChunk(ChunkPos.fromBlock(x), ChunkPos.fromBlock(z))
            .removeIf(source -> source.isAt(x, y, z));
    }

    @Override
    public double getValue(World world, int x, int y, int z) {
        return sumAt(world, x, y, z, false);
    }

    public double getValueFromOthers(World world, int x, int y, int z) {
        return sumAt(world, x, y, z, true);
    }

    protected double contribution(double strength, int radius, double distance) {
        return strength * (1 - distance / radius);
    }

    private double sumAt(World world, int x, int y, int z, boolean skipSourceAtPosition) {
        if (world.isRemote) return 0;
        SourceGrid grid = dimensions.get(world.provider.dimensionId);
        if (grid == null) return 0;

        int chunkRange = ChunkPos.chunksToCover(maxRadius);
        int centerChunkX = ChunkPos.fromBlock(x);
        int centerChunkZ = ChunkPos.fromBlock(z);

        double total = 0;
        for (int chunkX = centerChunkX - chunkRange; chunkX <= centerChunkX + chunkRange; chunkX++) {
            for (int chunkZ = centerChunkZ - chunkRange; chunkZ <= centerChunkZ + chunkRange; chunkZ++) {
                for (Source source : grid.sourcesInChunk(chunkX, chunkZ)) {
                    if (skipSourceAtPosition && source.isAt(x, y, z)) continue;
                    total += source.valueAt(x, y, z);
                }
            }
        }
        return total;
    }

    @Nullable
    private static Source findSourceAt(List<Source> sources, int x, int y, int z) {
        for (Source source : sources) {
            if (source.isAt(x, y, z)) return source;
        }
        return null;
    }

    @Override
    public void onWorldTick(World world) {
        long now = world.getTotalWorldTime();
        if (now % UPDATE_INTERVAL_TICKS != 0) return;
        SourceGrid grid = dimensions.get(world.provider.dimensionId);
        if (grid != null) grid.updateSources(now);
    }

    @Override
    public void onWorldUnload(World world) {
        dimensions.remove(world.provider.dimensionId);
    }

    @Override
    public void onServerStopped() {
        dimensions.clear();
    }

    private SourceGrid grid(World world) {
        return dimensions.computeIfAbsent(world.provider.dimensionId, id -> new SourceGrid());
    }

    private static final class SourceGrid {

        private final Long2ObjectOpenHashMap<List<Source>> sourcesByChunk = new Long2ObjectOpenHashMap<>();

        List<Source> sourcesInChunkOf(int blockX, int blockZ) {
            return sourcesByChunk.computeIfAbsent(ChunkPos.keyOfBlock(blockX, blockZ), key -> new ArrayList<>());
        }

        List<Source> sourcesInChunk(int chunkX, int chunkZ) {
            List<Source> sources = sourcesByChunk.get(ChunkPos.key(chunkX, chunkZ));
            return sources != null ? sources : Collections.emptyList();
        }

        void updateSources(long now) {
            sourcesByChunk.values()
                .removeIf(sources -> {
                    sources.removeIf(source -> {
                        source.decay(now);
                        return source.isWeak();
                    });
                    return sources.isEmpty();
                });
        }
    }

    private final class Source {

        private static final double DECAY_PER_UPDATE = 0.0055;
        private static final double FLAT_DECAY = 10;
        private static final double MIN_SOURCE_STRENGTH = 0.01;

        private final int x, y, z;
        private double strength;
        private int radius;
        private long lastDecayTick;

        Source(int x, int y, int z, double strength, int radius, long now) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.strength = strength;
            this.radius = Math.min(radius, maxRadius);
            this.lastDecayTick = now;
        }

        void emit(double strength, int radius, long now) {
            decay(now);
            if (isWeak()) {
                this.strength = 0;
                lastDecayTick = now;
            }
            this.strength += strength;
            this.radius = Math.min(radius, maxRadius);
        }

        void decay(long now) {
            long updates = (now - lastDecayTick) / UPDATE_INTERVAL_TICKS;
            if (updates <= 0) return;
            double retainedFraction = Math.pow(1 - DECAY_PER_UPDATE, updates);
            double totalFlatLoss = FLAT_DECAY * (1 - retainedFraction) / DECAY_PER_UPDATE;
            double remainingMagnitude = Math.max(0, Math.abs(strength) * retainedFraction - totalFlatLoss);
            strength = Math.copySign(remainingMagnitude, strength);
            lastDecayTick += updates * UPDATE_INTERVAL_TICKS;
        }

        boolean isAt(int x, int y, int z) {
            return this.x == x && this.y == y && this.z == z;
        }

        boolean isWeak() {
            return Math.abs(strength) < MIN_SOURCE_STRENGTH;
        }

        double valueAt(int x, int y, int z) {
            double dx = (double) this.x - x;
            double dy = (double) this.y - y;
            double dz = (double) this.z - z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance >= radius) return 0;
            return contribution(strength, radius, distance);
        }
    }
}
