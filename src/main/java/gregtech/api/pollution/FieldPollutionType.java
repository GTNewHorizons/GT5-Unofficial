package gregtech.api.pollution;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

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

    public void emit(World world, BlockPos pos, double strength, int radius) {
        if (world.isRemote || !GTMod.proxy.mPollution) return;
        if (strength == 0 || radius <= 0) {
            remove(world, pos);
            return;
        }

        long now = world.getTotalWorldTime();
        List<Source> sources = grid(world).sourcesInChunkOf(pos);
        Source existing = findSourceAt(sources, pos);
        if (existing != null) {
            existing.emit(strength, radius, now);
        } else {
            sources.add(new Source(pos, strength, radius, now));
        }
    }

    public void remove(World world, BlockPos pos) {
        SourceGrid grid = dimensions.get(world.provider.dimensionId);
        if (grid == null) return;
        grid.sourcesInChunk(ChunkPos.fromBlock(pos.getX()), ChunkPos.fromBlock(pos.getZ()))
            .removeIf(source -> source.isAt(pos));
    }

    @Override
    public double getValue(World world, BlockPos pos) {
        return sumAt(world, pos, false);
    }

    public double getValueFromOthers(World world, BlockPos pos) {
        return sumAt(world, pos, true);
    }

    protected double contribution(double strength, int radius, double distance) {
        return strength * (1 - distance / radius);
    }

    private double sumAt(World world, BlockPos pos, boolean skipSourceAtPosition) {
        if (world.isRemote) return 0;
        SourceGrid grid = dimensions.get(world.provider.dimensionId);
        if (grid == null) return 0;

        int chunkRange = ChunkPos.chunksToCover(maxRadius);
        int centerChunkX = ChunkPos.fromBlock(pos.getX());
        int centerChunkZ = ChunkPos.fromBlock(pos.getZ());

        double total = 0;
        for (int chunkX = centerChunkX - chunkRange; chunkX <= centerChunkX + chunkRange; chunkX++) {
            for (int chunkZ = centerChunkZ - chunkRange; chunkZ <= centerChunkZ + chunkRange; chunkZ++) {
                for (Source source : grid.sourcesInChunk(chunkX, chunkZ)) {
                    if (skipSourceAtPosition && source.isAt(pos)) continue;
                    total += source.valueAt(pos);
                }
            }
        }
        return total;
    }

    @Nullable
    private static Source findSourceAt(List<Source> sources, BlockPos pos) {
        for (Source source : sources) {
            if (source.isAt(pos)) return source;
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

        List<Source> sourcesInChunkOf(BlockPos pos) {
            return sourcesByChunk.computeIfAbsent(ChunkPos.keyOfBlock(pos.getX(), pos.getZ()), key -> new ArrayList<>());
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

        private final BlockPos position;
        private double strength;
        private int radius;
        private long lastDecayTick;

        Source(BlockPos pos, double strength, int radius, long now) {
            this.position = pos.copy();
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
            strength = strength * retainedFraction - totalFlatLoss;
            lastDecayTick += updates * UPDATE_INTERVAL_TICKS;
        }

        boolean isAt(BlockPos pos) {
            return position.equals(pos.getX(), pos.getY(), pos.getZ());
        }

        boolean isWeak() {
            return strength < MIN_SOURCE_STRENGTH;
        }

        double valueAt(BlockPos pos) {
            double distance = position.distance(pos);
            if (distance >= radius) return 0;
            return contribution(strength, radius, distance);
        }
    }
}
