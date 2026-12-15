package gregtech.api.util;

import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Computes the fuel use and the EU/t of a generator. {@link #forFuel} sets the fuel recipe. Steam and antimatter don't
 * have a fuel recipe, so the functions of their generators get a null recipe. Amounts are in litres, or in items for a
 * solid fuel.
 */
public class FuelCalculator {

    private ToDoubleFunction<GTRecipe> fuelUse = fuel -> 0;
    private FuelLimitFunction maxFuelUse = (fuel, fuelUse) -> (long) fuelUse;
    private ToIntFunction<GTRecipe> duration = fuel -> 1;
    private OutputFunction output = (fuel, fuelUse, litres) -> 0;
    @Nullable
    private GTRecipe fuel;

    /** Sets the fuel per run at the rated output. The rated output of a turbine is at the optimal flow. */
    @Nonnull
    public FuelCalculator setFuelUse(@Nonnull ToDoubleFunction<GTRecipe> fuelUse) {
        this.fuelUse = fuelUse;
        return this;
    }

    @Nonnull
    public FuelCalculator setMaxFuelUse(@Nonnull FuelLimitFunction maxFuelUse) {
        this.maxFuelUse = maxFuelUse;
        return this;
    }

    /** Sets the ticks of one run. */
    @Nonnull
    public FuelCalculator setDuration(@Nonnull ToIntFunction<GTRecipe> duration) {
        this.duration = duration;
        return this;
    }

    @Nonnull
    public FuelCalculator setOutput(@Nonnull OutputFunction output) {
        this.output = output;
        return this;
    }

    /** Returns a copy for {@code fuel}. A fuel recipe has the EU per litre in {@code mSpecialValue}. */
    @Nonnull
    public FuelCalculator forFuel(@Nonnull GTRecipe fuel) {
        final FuelCalculator copy = new FuelCalculator().setFuelUse(fuelUse)
            .setMaxFuelUse(maxFuelUse)
            .setDuration(duration)
            .setOutput(output);
        copy.fuel = fuel;
        return copy;
    }

    public double getFuelUse() {
        return fuelUse.applyAsDouble(fuel);
    }

    public long getMaxFuelUse() {
        return maxFuelUse.computeMaxFuelUse(fuel, getFuelUse());
    }

    public int getDuration() {
        return duration.applyAsInt(fuel);
    }

    public long computeEUt(long litresPerRun) {
        return litresPerRun <= 0 ? 0 : output.computeEUt(fuel, getFuelUse(), litresPerRun);
    }

    @FunctionalInterface
    public interface FuelLimitFunction {

        /**
         * @param fuelUse {@link #getFuelUse} of the fuel
         * @return the most litres that one run burns
         */
        long computeMaxFuelUse(@Nullable GTRecipe fuel, double fuelUse);
    }

    @FunctionalInterface
    public interface OutputFunction {

        /** @param fuelUse {@link #getFuelUse} of the fuel */
        long computeEUt(@Nullable GTRecipe fuel, double fuelUse, long litres);
    }
}
