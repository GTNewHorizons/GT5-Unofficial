package gregtech.api.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mockStatic;

import java.util.Arrays;

import net.minecraft.util.StatCollector;

import org.junit.jupiter.api.Test;

class GTTooltipDataCacheTest {

    @Test
    void mergedTranslationOverridesNumberedLines() {
        try (var translations = mockStatic(StatCollector.class)) {
            translations.when(() -> StatCollector.canTranslate("slot"))
                .thenReturn(true);
            translations.when(() -> StatCollector.canTranslate("slot.1"))
                .thenReturn(true);
            translations.when(() -> StatCollector.translateToLocalFormatted("slot", "HV"))
                .thenReturn("Power\\n§7HV\\n§r\\n100%");
            assertEquals(Arrays.asList("Power", "§7HV", "§r", "100%"), GTTooltipDataCache.getAllLines("slot", "HV"));
        }
    }

    @Test
    void legacyTranslationKeepsNumberedLines() {
        try (var translations = mockStatic(StatCollector.class)) {
            translations.when(() -> StatCollector.canTranslate("slot"))
                .thenReturn(true);
            translations.when(() -> StatCollector.canTranslate("slot.1"))
                .thenReturn(true);
            translations.when(() -> StatCollector.translateToLocal("slot"))
                .thenReturn("Power");
            translations.when(() -> StatCollector.translateToLocal("slot.1"))
                .thenReturn("100%");
            assertEquals(Arrays.asList("Power", "100%"), GTTooltipDataCache.getAllLines("slot"));
        }
    }

    @Test
    void colorsOnlyApplyToAvailableLines() {
        try (var translations = mockStatic(StatCollector.class)) {
            translations.when(() -> StatCollector.canTranslate("slot"))
                .thenReturn(true);
            translations.when(() -> StatCollector.translateToLocal("slot"))
                .thenReturn("Power\\n100%");
            assertEquals(Arrays.asList("Power", "§b100%"), GTTooltipDataCache.getColoredLines("slot", "", "§b", "§7"));
        }
    }
}
