package gregtech.api.logic.spec;

import javax.annotation.Nonnull;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.util.GTRecipe;

/** {@code check()} returns a failed result for a recipe that the machine can't run at the knob values. */
@FunctionalInterface
public non-sealed interface Requirement<M> extends Part<M> {

    @Nonnull
    CheckRecipeResult check(M machine, KnobValues knobs, GTRecipe recipe);
}
