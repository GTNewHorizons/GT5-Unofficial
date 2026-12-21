package gregtech.api.logic.spec;

import javax.annotation.Nonnull;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.util.GTRecipe;

/** The behaviour of {@link Scope#requires} calls the requirement from {@link Behaviour#check}. */
@FunctionalInterface
public interface Requirement<M> {

    @Nonnull
    CheckRecipeResult check(M machine, KnobValues knobs, GTRecipe recipe);
}
