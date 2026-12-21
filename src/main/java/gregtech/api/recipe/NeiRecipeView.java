package gregtech.api.recipe;

import static gregtech.api.enums.GTValues.V;

import java.util.function.BiFunction;
import java.util.function.Predicate;

import net.minecraft.util.StatCollector;

import com.google.common.primitives.Ints;

import gregtech.api.enums.TieredVariant;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;
import gregtech.nei.RecipeDisplayInfo;

/**
 * `GTNEIDefaultHandler` lists the recipes of a recipe map that {@link #canHandle} accepts for one machine, and computes
 * the numbers under each recipe from {@link #createCalculator}.
 *
 * @param tierLabel   the tier in the title of the recipe page
 * @param calculator  takes a calculator with the EU/t and the duration of the recipe
 * @param recipeCheck the check of a recipe after the check of the tier
 */
public record NeiRecipeView(byte tier, int amperage, String tierLabel,
    BiFunction<OverclockCalculator, GTRecipe, OverclockCalculator> calculator, Predicate<GTRecipe> recipeCheck,
    EnergyLines energyLines) {

    public NeiRecipeView {
        if (amperage < 1) throw new IllegalArgumentException("amperage " + amperage + " below 1");
    }

    /** A machine that overclocks each recipe up to the voltage of {@code tier}. */
    public static NeiRecipeView ofEU(byte tier, int amperage) {
        return ofNoOverclock(tier, amperage)
            .withCalculator((template, recipe) -> template.setEUt(Ints.saturatedCast(V[tier] * amperage)));
    }

    public static NeiRecipeView ofNoOverclock(byte tier, int amperage) {
        return new NeiRecipeView(
            tier,
            amperage,
            GTUtility.getColoredTierNameFromTier(tier),
            (template, recipe) -> OverclockCalculator.ofNoOverclock(recipe),
            recipe -> true,
            EnergyLines.EU);
    }

    public static NeiRecipeView ofSteam(TieredVariant variant, int euPerTickMultiplier, int durationMultiplier) {
        // a steam machine runs the LV recipes of the recipe map
        return ofNoOverclock((byte) VoltageIndex.LV, 1)
            .withTierLabel(StatCollector.translateToLocal("GT5U.nei.display.steam_variant." + variant))
            .withCalculator(
                (template, recipe) -> OverclockCalculator.ofNoOverclock(recipe)
                    .setEUtDiscount(euPerTickMultiplier)
                    .setDurationModifier(durationMultiplier))
            .withEnergyLines(EnergyLines.STEAM);
    }

    public NeiRecipeView withTierLabel(String newTierLabel) {
        return new NeiRecipeView(tier, amperage, newTierLabel, calculator, recipeCheck, energyLines);
    }

    public NeiRecipeView withCalculator(BiFunction<OverclockCalculator, GTRecipe, OverclockCalculator> newCalculator) {
        return new NeiRecipeView(tier, amperage, tierLabel, newCalculator, recipeCheck, energyLines);
    }

    public NeiRecipeView withRecipeCheck(Predicate<GTRecipe> newRecipeCheck) {
        return new NeiRecipeView(tier, amperage, tierLabel, calculator, newRecipeCheck, energyLines);
    }

    public NeiRecipeView withEnergyLines(EnergyLines newEnergyLines) {
        return new NeiRecipeView(tier, amperage, tierLabel, calculator, recipeCheck, newEnergyLines);
    }

    /** Returns the calculator of {@code recipe} before {@link OverclockCalculator#calculate}. */
    public OverclockCalculator createCalculator(GTRecipe recipe) {
        final OverclockCalculator template = new OverclockCalculator().setRecipeEUt(recipe.mEUt)
            .setDuration(recipe.mDuration);
        return calculator.apply(template, recipe);
    }

    public boolean canHandle(GTRecipe recipe) {
        return tier >= GTUtility.getTier(recipe.mEUt) && recipeCheck.test(recipe);
    }

    public void drawEnergyInfo(RecipeDisplayInfo recipeInfo) {
        energyLines.draw(recipeInfo, this);
    }
}
