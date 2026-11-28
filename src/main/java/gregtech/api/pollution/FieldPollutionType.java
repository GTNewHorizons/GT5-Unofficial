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

    private static final int LEASE_TICKS = 2 * TickTime.SECOND;
    private static final int CLEANUP_INTERVAL_TICKS = TickTime.SECOND;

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
        emit(world, x, y, z, strength, radius, LEASE_TICKS);
    }

    public void emit(World world, int x, int y, int z, double strength, int radius, int leaseTicks) {
        if (world.isRemote || !GTMod.proxy.mPollution) return;
        if (strength == 0 || radius <= 0 || leaseTicks <= 0) {
            remove(world, x, y, z);
            return;
        }

        long expiresAt = world.getTotalWorldTime() + leaseTicks;
        int clampedRadius = Math.min(radius, maxRadius);
        List<Source> sources = grid(world).sourcesInChunkOf(x, z);
        Source existing = findSourceAt(sources, x, y, z);
        if (existing != null) {
            existing.renew(strength, clampedRadius, expiresAt);
        } else {
            sources.add(new Source(x, y, z, strength, clampedRadius, expiresAt));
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

        long now = world.getTotalWorldTime();
        int chunkRange = ChunkPos.chunksToCover(maxRadius);
        int centerChunkX = ChunkPos.fromBlock(x);
        int centerChunkZ = ChunkPos.fromBlock(z);

        double total = 0;
        for (int chunkX = centerChunkX - chunkRange; chunkX <= centerChunkX + chunkRange; chunkX++) {
            for (int chunkZ = centerChunkZ - chunkRange; chunkZ <= centerChunkZ + chunkRange; chunkZ++) {
                for (Source source : grid.sourcesInChunk(chunkX, chunkZ)) {
                    if (source.isExpired(now)) continue;
                    if (skipSourceAtPosition && source.isAt(x, y, z)) continue;
                    total += valueOf(source, x, y, z);
                }
            }
        }
        return total;
    }

    private double valueOf(Source source, int x, int y, int z) {
        double distance = source.distanceTo(x, y, z);
        if (distance >= source.radius) return 0;
        return contribution(source.strength, source.radius, distance);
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
        if (now % CLEANUP_INTERVAL_TICKS != 0) return;
        SourceGrid grid = dimensions.get(world.provider.dimensionId);
        if (grid != null) grid.removeExpired(now);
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

        void removeExpired(long now) {
            sourcesByChunk.values()
                .removeIf(sources -> {
                    sources.removeIf(source -> source.isExpired(now));
                    return sources.isEmpty();
                });
        }
    }

    private static final class Source {

        private final int x, y, z;
        private double strength;
        private int radius;
        private long expiresAt;

        Source(int x, int y, int z, double strength, int radius, long expiresAt) {
            this.x = x;
            this.y = y;
            this.z = z;
            renew(strength, radius, expiresAt);
        }

        void renew(double strength, int radius, long expiresAt) {
            this.strength = strength;
            this.radius = radius;
            this.expiresAt = expiresAt;
        }

        boolean isAt(int x, int y, int z) {
            return this.x == x && this.y == y && this.z == z;
        }

        boolean isExpired(long now) {
            return expiresAt < now;
        }

        double distanceTo(int x, int y, int z) {
            double dx = this.x - x;
            double dy = this.y - y;
            double dz = this.z - z;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }
}
