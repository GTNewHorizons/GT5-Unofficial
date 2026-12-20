package gregtech.api.logic.spec;

import javax.annotation.Nonnull;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.OverclockCalculator;

/**
 * Sets the numbers of the calculator that depend on the recipe, such as overclocks counted from the recipe tier.
 * {@link OverclockCalculator#forRecipe} calls the rule on a copy of the calculator for each recipe.
 */
@FunctionalInterface
public non-sealed interface RecipeRule<M> extends Part<M> {

    @Nonnull
    OverclockCalculator apply(M machine, KnobValues knobs, OverclockCalculator calculator, GTRecipe recipe);
}
