package gregtech.api.util;

import java.util.function.DoubleUnaryOperator;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Computes the fuel use and the EU/t of a generator. Amounts are in litres, or in items for a solid fuel.
 *
 * <p>
 * A generator with {@link #setFlowCurve}, such as a turbine, uses any amount of fuel up to {@link #getMaxFuelUse}. For
 * a generator without a flow curve, {@link #setOutput} sets the highest EU/t.
 *
 * <p>
 * Steam and antimatter don't have a fuel recipe, so call {@link #setEUPerLitre} in place of {@link #forFuel}.
 */
public class FuelCalculator {

    private double output;
    private double efficiency = 1;
    private int duration = 1;
    private double euPerLitre = 1;
    private double fuelUse;
    @Nullable
    private DoubleUnaryOperator flowCurve;
    private double maxFlow;
    @Nullable
    private FuelRule fuelRule;

    /** Sets the EU/t at 100% efficiency, when a run uses the fuel of {@link #getFuelUse}. */
    @Nonnull
    public FuelCalculator setOutput(double output) {
        this.output = output;
        return this;
    }

    /** Sets the factor of the output. The efficiency doesn't change the fuel use. */
    @Nonnull
    public FuelCalculator setEfficiency(double efficiency) {
        this.efficiency = efficiency;
        return this;
    }

    /** Sets the ticks of one run. */
    @Nonnull
    public FuelCalculator setDuration(int duration) {
        this.duration = duration;
        return this;
    }

    @Nonnull
    public FuelCalculator setEUPerLitre(double euPerLitre) {
        this.euPerLitre = euPerLitre;
        return this;
    }

    /** Sets the litres of one run. The default is the whole litres for the output of {@link #setOutput}. */
    @Nonnull
    public FuelCalculator setFuelUse(double fuelUse) {
        this.fuelUse = fuelUse;
        return this;
    }

    /**
     * Sets the factor of the output for the flow, the litres of a run divided by {@link #getFuelUse}.
     *
     * @param maxFlow the highest flow, or infinity for a generator that uses all fuel in the hatches
     */
    @Nonnull
    public FuelCalculator setFlowCurve(@Nonnull DoubleUnaryOperator flowCurve, double maxFlow) {
        this.flowCurve = flowCurve;
        this.maxFlow = maxFlow;
        return this;
    }

    /** Sets the rule that changes the numbers for each fuel. */
    @Nonnull
    public FuelCalculator setFuelRule(@Nonnull FuelRule fuelRule) {
        this.fuelRule = fuelRule;
        return this;
    }

    /** Returns a copy for {@code fuel}. A fuel recipe has the EU per litre in {@code mSpecialValue}. */
    @Nonnull
    public FuelCalculator forFuel(@Nonnull GTRecipe fuel) {
        final FuelCalculator copy = new FuelCalculator().setOutput(output)
            .setEfficiency(efficiency)
            .setDuration(duration)
            .setEUPerLitre(Math.max(1, fuel.mSpecialValue))
            .setFuelUse(fuelUse);
        copy.flowCurve = flowCurve;
        copy.maxFlow = maxFlow;
        return fuelRule == null ? copy : fuelRule.apply(copy, fuel);
    }

    public double getOutput() {
        return output;
    }

    public double getEfficiency() {
        return efficiency;
    }

    public int getDuration() {
        return duration;
    }

    public double getEUPerLitre() {
        return euPerLitre;
    }

    public long getMaxFuelUse() {
        if (flowCurve == null) return (long) Math.ceil(getFuelUse());
        return (long) Math.min(Integer.MAX_VALUE, getFuelUse() * maxFlow);
    }

    public double getFuelUse() {
        return fuelUse > 0 ? fuelUse : Math.floor(output * duration / euPerLitre);
    }

    /** Returns at least 1 when the run makes EU. */
    public long computeEUt(long litresPerRun) {
        if (litresPerRun <= 0) return 0;

        final double fuelEUt = computeFuelEUt(litresPerRun);
        final double flowFactor = flowCurve == null ? 1 : flowCurve.applyAsDouble(litresPerRun / getFuelUse());
        if (!(fuelEUt * flowFactor * efficiency > 0)) return 0;

        // a single cast at the end would raise the output of many turbine rotors by 1 EU/t
        final long flowEUt = (long) ((long) fuelEUt * flowFactor);
        return Math.max(1, (long) (flowEUt * efficiency));
    }

    /** Returns the EU/t of the fuel at 100% efficiency. */
    public double computeFuelEUt(long litresPerRun) {
        final double fuelEUt = litresPerRun * euPerLitre / duration;
        if (flowCurve != null || output <= 0) return fuelEUt;
        return litresPerRun >= getFuelUse() ? output : Math.min(output, fuelEUt);
    }

    @FunctionalInterface
    public interface FuelRule {

        /** {@code calculator} is a copy for {@code fuel}. */
        @Nonnull
        FuelCalculator apply(FuelCalculator calculator, GTRecipe fuel);
    }
}
