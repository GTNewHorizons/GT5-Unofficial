package gregtech.api.pollution.effect;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.world.World;

import gregtech.api.pollution.PollutionType;
import gregtech.api.pollution.PollutionTypes;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;

public final class DimensionProfiles {

    private static final Pattern ENTRY = Pattern
        .compile("\\s*(-?\\d{1,9})\\s*:\\s*([a-z0-9_]+)\\s*=\\s*([-+]?\\d+(?:\\.\\d+)?(?:[eE][-+]?\\d+)?)\\s*");
    private static final Int2ObjectOpenHashMap<Reference2DoubleOpenHashMap<PollutionType>> BASELINES = new Int2ObjectOpenHashMap<>();

    private DimensionProfiles() {}

    public static void loadBaselines(String[] entries) {
        BASELINES.clear();
        for (String entry : entries) {
            Matcher match = ENTRY.matcher(entry);
            if (!match.matches()) {
                GT_FML_LOGGER.warn("Invalid dimension baseline '{}', expected dimension:type=value", entry);
                continue;
            }
            PollutionType type = PollutionTypes.get(match.group(2));
            if (type == null) {
                GT_FML_LOGGER.warn("Unknown pollution type in dimension baseline '{}'", entry);
                continue;
            }
            int dimensionId = Integer.parseInt(match.group(1));
            double value = Double.parseDouble(match.group(3));
            if (!Double.isFinite(value)) {
                GT_FML_LOGGER.warn("Dimension baseline '{}' is out of range", entry);
                continue;
            }
            Reference2DoubleOpenHashMap<PollutionType> baselines = BASELINES
                .computeIfAbsent(dimensionId, id -> new Reference2DoubleOpenHashMap<>());
            if (baselines.containsKey(type)) {
                GT_FML_LOGGER.warn("Duplicate dimension baseline '{}', using the last one", entry);
            }
            baselines.put(type, value);
        }
    }

    public static double baseline(World world, PollutionType type) {
        if (world.isRemote) return 0;
        Reference2DoubleOpenHashMap<PollutionType> baselines = BASELINES.get(world.provider.dimensionId);
        return baselines == null ? 0 : baselines.getDouble(type);
    }
}
