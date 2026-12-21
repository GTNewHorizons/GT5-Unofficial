package gregtech.api.logic.spec;

import javax.annotation.Nonnull;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.OverclockCalculator;

/** The behaviour of {@link Scope#recipeRule} calls the rule from {@link Behaviour#adjustForRecipe}. */
@FunctionalInterface
public interface RecipeRule<M> {

    @Nonnull
    OverclockCalculator apply(M machine, KnobValues knobs, OverclockCalculator calculator, GTRecipe recipe);
}
