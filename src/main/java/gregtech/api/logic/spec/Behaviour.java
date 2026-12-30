package gregtech.api.logic.spec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.OverclockCalculator;

/**
 * Changes the calculator of a machine, such as the parallels or the speed. Each builder call of a {@link MachineSpec}
 * adds one {@code Behaviour}. The {@code machine} parameter is the registered machine, never a placed machine.
 *
 * @param <C> {@link OverclockCalculator}, or {@link FuelCalculator} for a generator
 */
public interface Behaviour<M, C> {

    default void contribute(StatTotals<C> totals, M machine, KnobValues knobs) {}

    /** {@code calculator} has the stat totals already. */
    default void configure(C calculator, M machine, KnobValues knobs) {}

    /** Sets the numbers that depend on the recipe. {@code calculator} is a copy for {@code recipe}. */
    @Nonnull
    default C adjustForRecipe(C calculator, M machine, KnobValues knobs, GTRecipe recipe) {
        return calculator;
    }

    /** Returns a failed result when the machine can't run {@code recipe} at the knob values. */
    @Nonnull
    default CheckRecipeResult check(StatTotals<C> totals, M machine, KnobValues knobs, GTRecipe recipe) {
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Nullable
    default String describe(Survey survey) {
        return null;
    }
}
