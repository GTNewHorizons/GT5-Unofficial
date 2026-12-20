package gregtech.api.logic.spec;

import javax.annotation.Nonnull;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.OverclockCalculator;

/**
 * {@code contribute()} adds the numbers of one machine mechanic to the stats, such as parallels per voltage tier.
 * {@link #configure} sets flags of the calculator, and {@link #check} returns a failed result for a recipe that the
 * stat totals don't allow.
 */
@FunctionalInterface
public non-sealed interface Behaviour<M> extends Part<M> {

    void contribute(StatTotals totals, M machine, KnobValues knobs);

    /** {@code calculator} has the stat totals already. */
    default void configure(OverclockCalculator calculator, M machine, KnobValues knobs) {}

    @Nonnull
    default CheckRecipeResult check(StatTotals totals, M machine, KnobValues knobs, GTRecipe recipe) {
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }
}
