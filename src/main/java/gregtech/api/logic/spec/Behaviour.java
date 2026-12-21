package gregtech.api.logic.spec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.OverclockCalculator;

/**
 * Each line of a {@link MachineSpec} adds one machine mechanic, such as parallels per voltage tier or a check of the
 * recipe tier. The machine of each method is the registered machine of the machine id, never a placed machine.
 */
public interface Behaviour<M> {

    default void contribute(StatTotals totals, M machine, KnobValues knobs) {}

    /** {@code calculator} has the stat totals already. */
    default void configure(OverclockCalculator calculator, M machine, KnobValues knobs) {}

    /**
     * Sets the numbers of the calculator that depend on the recipe, such as overclocks counted from the recipe tier.
     * {@link OverclockCalculator#forRecipe} calls this method on a copy of the calculator for each recipe.
     */
    @Nonnull
    default OverclockCalculator adjustForRecipe(OverclockCalculator calculator, M machine, KnobValues knobs,
        GTRecipe recipe) {
        return calculator;
    }

    /** Returns a failed result for a recipe that the machine can't run at the knob values. */
    @Nonnull
    default CheckRecipeResult check(StatTotals totals, M machine, KnobValues knobs, GTRecipe recipe) {
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Nullable
    default String describe(Survey survey) {
        return null;
    }
}
