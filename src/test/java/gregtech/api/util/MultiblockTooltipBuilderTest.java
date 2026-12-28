package gregtech.api.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.Arrays;
import java.util.List;

import net.minecraft.util.StatCollector;

import org.junit.jupiter.api.Test;

import gregtech.GTMod;
import gregtech.common.GTProxy;

class MultiblockTooltipBuilderTest {

    @Test
    void casingHintsShowCountsAndDotsWithoutChangingTheControllerTooltip() {
        GTProxy previousProxy = GTMod.proxy;
        try (var translations = mockStatic(StatCollector.class)) {
            GTMod.proxy = mock(GTProxy.class);
            translations.when(() -> StatCollector.translateToLocal(anyString()))
                .thenAnswer(call -> call.getArgument(0));
            MultiblockTooltipBuilder tooltip = new MultiblockTooltipBuilder().addCasingWithHint("30-44", "Steel", 1)
                .addCasingWithHint("24", "Glass")
                .addCasingWithHint("9", "Heatproof")
                .toolTipFinisher();

            List<String> hints = Arrays.asList(tooltip.getStructureHint());
            assertTrue(hints.contains("24× Glass"));
            assertTrue(hints.contains("9× Heatproof"));
            assertTrue(hints.contains("structurelib.blockhint.0.name: Steel"));
            MultiblockTooltipBuilder original = new MultiblockTooltipBuilder().addCasing("30-44", "Steel", false)
                .addCasing("24", "Glass", false)
                .addCasing("9", "Heatproof", false)
                .toolTipFinisher();
            assertArrayEquals(original.getStructureInformation(), tooltip.getStructureInformation());
        } finally {
            GTMod.proxy = previousProxy;
        }
    }
}
