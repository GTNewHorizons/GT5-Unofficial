package gregtech.api.recipe;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import gregtech.GTMod;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;
import gregtech.nei.RecipeDisplayInfo;

/** An {@link EnergyLines} writes the energy text under each recipe of an NEI recipe page. */
@FunctionalInterface
public interface EnergyLines {

    /**
     * The total EU and the EU/t. The voltage and the amperage are lines when {@link NeiRecipeView#amperage} isn't 1.
     */
    EnergyLines EU = EnergyLines::drawEU;
    /** The total steam and the steam per second. */
    EnergyLines STEAM = EnergyLines::drawSteam;
    /** A machine without energy, such as the windmill. */
    EnergyLines NONE = (recipeInfo, recipeView) -> {};

    void draw(RecipeDisplayInfo recipeInfo, NeiRecipeView recipeView);

    private static void drawEU(RecipeDisplayInfo recipeInfo, NeiRecipeView recipeView) {
        final OverclockCalculator calculator = recipeInfo.calculator;
        final long usage = calculator.getConsumption();
        if (usage <= 0) return;

        if (calculator.getDuration() > 0) drawTotalEU(recipeInfo);
        final boolean showsAmperage = recipeView.amperage() != 1;
        recipeInfo.drawText(
            translateToLocalFormatted(
                "GT5U.nei.display.usage",
                formatNumber(usage),
                showsAmperage ? "" : formatTierName(usage, calculator)));
        if (showsAmperage) {
            final long voltage = usage / recipeView.amperage();
            recipeInfo.drawText(
                translateToLocalFormatted(
                    "GT5U.nei.display.voltage",
                    formatNumber(voltage),
                    formatTierName(voltage, calculator)));
        }
        if (calculator.getPerformedOverclocks() > 0 && GTMod.proxy.mNEIOriginalVoltage) {
            drawOriginalUsage(recipeInfo, showsAmperage);
        }
        if (showsAmperage) {
            recipeInfo
                .drawText(translateToLocalFormatted("GT5U.nei.display.amperage", formatNumber(recipeView.amperage())));
        }
    }

    static void drawTotalEU(RecipeDisplayInfo recipeInfo) {
        final OverclockCalculator calculator = recipeInfo.calculator;
        recipeInfo.drawText(
            translateToLocalFormatted(
                "GT5U.nei.display.total",
                formatNumber(calculator.getConsumption() * calculator.getDuration())));
    }

    static String formatTierName(long voltage, OverclockCalculator calculator) {
        final String tierName = GTUtility.getTierNameWithParentheses(voltage);
        if (calculator.getPerformedOverclocks() == 0) return tierName;
        return translateToLocalFormatted(
            "GT5U.nei.display.overclocked_tier",
            translateToLocal("GT5U.nei.display.overclock"),
            tierName);
    }

    static void drawOriginalUsage(RecipeDisplayInfo recipeInfo, boolean showsAmperage) {
        final long originalUsage = OverclockCalculator.ofNoOverclock(recipeInfo.recipe)
            .calculate()
            .getConsumption();
        recipeInfo.drawText(
            translateToLocalFormatted(
                "GT5U.nei.display.usage.original",
                formatNumber(originalUsage),
                showsAmperage ? "" : GTUtility.getTierNameWithParentheses(originalUsage)));
    }

    private static void drawSteam(RecipeDisplayInfo recipeInfo, NeiRecipeView recipeView) {
        final OverclockCalculator calculator = recipeInfo.calculator;
        if (calculator.getConsumption() <= 0) return;

        // 2 L of steam is 1 EU
        final long steamPerTick = 2 * calculator.getConsumption();
        recipeInfo.drawText(
            translateToLocalFormatted(
                "GT5U.nei.display.total.steam",
                formatFluid(steamPerTick * calculator.getDuration())));
        recipeInfo.drawText(translateToLocalFormatted("GT5U.nei.display.usage.steam", formatFluid(20 * steamPerTick)));
    }
}
