package gregtech.api.logic.spec;

import javax.annotation.Nonnull;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.util.GTRecipe;

/** Changes the numbers of the calculator for one recipe, or for one fuel of a generator. */
@FunctionalInterface
public interface RecipeRule<M, C> {

    @Nonnull
    C apply(M machine, KnobValues knobs, C calculator, GTRecipe recipe);
}
