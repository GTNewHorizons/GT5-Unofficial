package gregtech.api.objects.overclockdescriber;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.StatCollector;

import gregtech.api.enums.TieredVariant;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MethodsReturnNonnullByDefault;
import gregtech.api.util.OverclockCalculator;
import gregtech.nei.RecipeDisplayInfo;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class SteamOverclockDescriber extends OverclockDescriber {

    private final TieredVariant tieredVariant;
    private final int euPerTickMultiplier;
    private final int durationMultiplier;

    public SteamOverclockDescriber(TieredVariant tieredVariant, int euPerTickMultiplier, int durationMultiplier) {
        super((byte) 1); // recipe tier is always LV
        this.tieredVariant = tieredVariant;
        this.euPerTickMultiplier = euPerTickMultiplier;
        this.durationMultiplier = durationMultiplier;
    }

    @Override
    public String getTierString() {
        return StatCollector.translateToLocal("GT5U.nei.display.steam_variant." + tieredVariant.toString());
    }

    @Override
    public OverclockCalculator createCalculator(OverclockCalculator template, GTRecipe recipe) {
        return OverclockCalculator.ofNoOverclock(recipe)
            .setEUtDiscount(euPerTickMultiplier)
            .setDurationModifier(durationMultiplier);
    }

    @Override
    public void drawEnergyInfo(RecipeDisplayInfo recipeInfo) {
        drawSteamInfo(recipeInfo);
    }

    public static void drawSteamInfo(RecipeDisplayInfo recipeInfo) {
        if (recipeInfo.calculator.getConsumption() <= 0) return;

        recipeInfo.drawText(getTotalPowerString(recipeInfo.calculator));
        recipeInfo.drawText(getSteamUsageString(recipeInfo.calculator));
    }

    private static String getTotalPowerString(OverclockCalculator calculator) {
        long steamTotal = convertEUToSteam(calculator.getConsumption() * calculator.getDuration());
        return StatCollector.translateToLocalFormatted("GT5U.nei.display.total.steam", formatFluid(steamTotal));
    }

    private static String getSteamUsageString(OverclockCalculator calculator) {
        long steamUsage = 20 * convertEUToSteam(calculator.getConsumption());
        return StatCollector.translateToLocalFormatted("GT5U.nei.display.usage.steam", formatFluid(steamUsage));
    }

    private static long convertEUToSteam(long eu) {
        // 2L normal steam == 1EU
        return 2 * eu;
    }
}
