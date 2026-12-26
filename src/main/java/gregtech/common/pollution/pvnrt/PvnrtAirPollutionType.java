package gregtech.common.pollution.pvnrt;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.world.World;

import gregtech.api.pollution.ChunkPollutionType;
import gregtech.api.pollution.CompositePollutionType;
import gregtech.common.pollution.PollutionConfig;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;

@ParametersAreNonnullByDefault
public final class PvnrtAirPollutionType implements CompositePollutionType {

    private static final Pattern WEIGHT = Pattern
        .compile("\\s*([a-z0-9_]+)\\s*=\\s*(\\d+(?:\\.\\d+)?(?:[eE][-+]?\\d+)?)\\s*");

    private final String id;
    private final List<ChunkPollutionType> components;
    private final ChunkPollutionType primary;
    private volatile Reference2DoubleOpenHashMap<ChunkPollutionType> weights = new Reference2DoubleOpenHashMap<>();
    private volatile String[] parsedWeights;

    private PvnrtAirPollutionType(String id, ChunkPollutionType primary, ChunkPollutionType... others) {
        this.id = id;
        this.primary = primary;
        ChunkPollutionType[] all = new ChunkPollutionType[others.length + 1];
        all[0] = primary;
        System.arraycopy(others, 0, all, 1, others.length);
        this.components = Collections.unmodifiableList(Arrays.asList(all));
    }

    public static CompositePollutionType create(String id, ChunkPollutionType primary, ChunkPollutionType... others) {
        return new PvnrtAirPollutionType(id, primary, others);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public List<ChunkPollutionType> getComponents() {
        return components;
    }

    @Override
    public double getWeight(ChunkPollutionType component) {
        String[] entries = PollutionConfig.airGasWeights;
        if (entries != parsedWeights) parseWeights(entries);
        return weights.getDouble(component);
    }

    @Override
    public double getValue(World world, int x, int y, int z) {
        double value = 0;
        for (ChunkPollutionType component : components) {
            double weight = getWeight(component);
            if (weight != 0) value += weight * component.getValue(world, x, y, z);
        }
        return value;
    }

    @Override
    public double getChunkValue(World world, int chunkX, int chunkZ) {
        return weightedChunkValue(world, chunkX, chunkZ, null);
    }

    @Override
    public void addPpm(World world, int chunkX, int chunkZ, double ppm) {
        setPpm(world, chunkX, chunkZ, getChunkValue(world, chunkX, chunkZ) + ppm);
    }

    /**
     * Makes up the difference with the primary gas, and thins out the others when they alone are too much.
     */
    @Override
    public void setPpm(World world, int chunkX, int chunkZ, double ppm) {
        double target = Math.max(0, ppm);
        double weight = getWeight(primary);
        double others = weightedChunkValue(world, chunkX, chunkZ, primary);
        if (weight > 0) primary.setPpm(world, chunkX, chunkZ, (target - others) / weight);
        if (others <= target) return;
        for (ChunkPollutionType component : components) {
            if (component == primary || getWeight(component) == 0) continue;
            double current = component.getChunkValue(world, chunkX, chunkZ);
            component.setPpm(world, chunkX, chunkZ, current * target / others);
        }
    }

    @Override
    public void release(World world, int x, int y, int z, double pollution) {
        primary.release(world, x, y, z, pollution);
    }

    private double weightedChunkValue(World world, int chunkX, int chunkZ, @Nullable ChunkPollutionType skip) {
        double value = 0;
        for (ChunkPollutionType component : components) {
            if (component == skip) continue;
            double weight = getWeight(component);
            if (weight != 0) value += weight * component.getChunkValue(world, chunkX, chunkZ);
        }
        return value;
    }

    private synchronized void parseWeights(String[] entries) {
        if (entries == parsedWeights) return;
        Reference2DoubleOpenHashMap<ChunkPollutionType> parsed = new Reference2DoubleOpenHashMap<>();
        for (String entry : entries) {
            Matcher match = WEIGHT.matcher(entry);
            if (!match.matches()) {
                GT_FML_LOGGER.warn("Invalid air gas weight '{}', expected gas=weight", entry);
                continue;
            }
            ChunkPollutionType component = getComponent(match.group(1));
            if (component == null) {
                GT_FML_LOGGER.warn("Unknown gas in air gas weight '{}'", entry);
                continue;
            }
            double weight = Double.parseDouble(match.group(2));
            if (!Double.isFinite(weight)) {
                GT_FML_LOGGER.warn("Air gas weight '{}' is out of range", entry);
                continue;
            }
            parsed.put(component, weight);
        }
        weights = parsed;
        parsedWeights = entries;
    }
}
