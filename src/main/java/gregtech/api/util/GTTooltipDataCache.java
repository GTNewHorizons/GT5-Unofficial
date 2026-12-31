package gregtech.api.util;

import static gregtech.api.util.GTTooltipDataCache.getAllLines;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.util.StatCollector;

import gregtech.GTMod;

public class GTTooltipDataCache {

    public static class TooltipData {

        public List<String> text;
        public List<String> shiftText;

        public TooltipData(List<String> text, List<String> shiftText) {
            this.text = text;
            this.shiftText = shiftText;
        }
    }

    private final Map<String, TooltipData> fetchedTooltipData = new HashMap<>();

    /**
     * Returns tooltip data respecting the user's configured verbosity levels, applying any formatting arguments.
     *
     * @param key  the key to lookup
     * @param args arguments for string formatting (prefer using positional arguments)
     * @return The tooltip data the user asked for
     */
    public TooltipData getData(String key, Object... args) {
        TooltipData tooltipData = fetchedTooltipData.get(key);
        if (tooltipData == null) {
            tooltipData = getUncachedTooltipData(key, args);
            fetchedTooltipData.put(key, tooltipData);
        }
        return tooltipData;
    }

    /**
     * Builds tooltip data respecting the user's configured verbosity levels, applying any formatting arguments.
     *
     * @param key  the key to lookup
     * @param args arguments for string formatting (prefer using positional arguments)
     * @return The tooltip data the user asked for
     */
    public TooltipData getUncachedTooltipData(String key, Object... args) {
        List<String> lines = getAllLines(key, args);
        int normalLines = lines.size();
        if (Math.max(GTMod.proxy.mTooltipVerbosity, GTMod.proxy.mTooltipShiftVerbosity) >= 3) {
            lines.addAll(getAllLines(key + ".extended", args));
        }
        if (lines.isEmpty()) {
            lines.add(key); // Fallback in case no lines could be found at all
        }
        return new TooltipData(
            lines.subList(0, getVerbosityIndex(GTMod.proxy.mTooltipVerbosity, normalLines, lines.size())),
            lines.subList(0, getVerbosityIndex(GTMod.proxy.mTooltipShiftVerbosity, normalLines, lines.size())));
    }

    public static List<String> getColoredLines(String key, String... prefixes) {
        List<String> lines = getAllLines(key);
        for (int i = 0; i < Math.min(lines.size(), prefixes.length); i++) {
            lines.set(i, prefixes[i] + lines.get(i));
        }
        return lines;
    }

    public static List<String> getAllLines(String key, Object... args) {
        List<String> lines = new ArrayList<>();
        if (!StatCollector.canTranslate(key)) {
            return lines;
        }

        String text = args.length == 0 ? StatCollector.translateToLocal(key)
            : StatCollector.translateToLocalFormatted(key, args);
        Collections.addAll(lines, GTUtility.breakLines(text));
        // Older TXLoader packs split a tooltip across numbered keys.
        if (!text.contains("\\n")) {
            for (int i = 1; StatCollector.canTranslate(key + "." + i); i++) {
                String legacyKey = key + "." + i;
                lines.add(
                    args.length == 0 ? StatCollector.translateToLocal(legacyKey)
                        : StatCollector.translateToLocalFormatted(legacyKey, args));
            }
        }
        return lines;
    }

    /**
     * Determines how many lines from a tooltip to include from the full line list to respect a given verbosity level.
     *
     * @param tooltipVerbosity the verbosity level we're applying
     * @param defaultIndex     return if tooltipVerbosity is 2
     * @param maxIndex         return if tooltipVerbosity is greater than 2
     * @return verbosity appropriate index
     */
    private static int getVerbosityIndex(int tooltipVerbosity, int defaultIndex, int maxIndex) {
        int index;
        if (tooltipVerbosity < 1) {
            index = 0;
        } else if (tooltipVerbosity == 1) {
            index = 1;
        } else if (tooltipVerbosity == 2) {
            index = defaultIndex;
        } else {
            index = maxIndex;
        }
        return index;
    }
}
