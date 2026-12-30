package gregtech.common.tileentities.machines.multi.turbines;

import java.util.function.IntToDoubleFunction;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.logic.spec.Behaviour;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.TurbineStatCalculator;

/**
 * Sets the numbers of a turbine from the rotor. The two functions take
 * {@link TurbineStatCalculator#getOverflowEfficiency}.
 *
 * @param throughput        the optimal flow divided by the optimal flow of the rotor in a large turbine
 * @param maxFlow           returns the highest flow divided by the optimal flow
 * @param overflowTolerance returns how far above the optimal flow the output drops to 0. At 0.5, the output is 0 at 1.5
 *                          times the optimal flow
 */
public record TurbineOutput(TurbineFuel fuel, int throughput, IntToDoubleFunction maxFlow,
    IntToDoubleFunction overflowTolerance) implements Behaviour<MTEMultiBlockBase, FuelCalculator> {

    public static final int XL_THROUGHPUT = 16;

    public TurbineOutput(TurbineFuel fuel, IntToDoubleFunction maxFlow, IntToDoubleFunction overflowTolerance) {
        this(fuel, 1, maxFlow, overflowTolerance);
    }

    public static TurbineOutput ofXL(TurbineFuel fuel) {
        return new TurbineOutput(fuel, XL_THROUGHPUT, overflow -> 1.25, overflow -> 1);
    }

    @Override
    public void configure(FuelCalculator calculator, MTEMultiBlockBase machine, KnobValues knobs) {
        final TurbineStatCalculator rotor = knobs.get(Knobs.TURBINE_ROTOR)
            .getStats();
        final boolean isLoose = knobs.get(Knobs.LOOSE_FIT);
        final double tolerance = overflowTolerance.applyAsDouble(rotor.getOverflowEfficiency());

        calculator.setOutput(throughput * fuel.readOptimalFuelEUt(rotor, isLoose))
            .setEfficiency(fuel.readEfficiency(rotor, isLoose))
            .setDuration(fuel.runTicks)
            .setEUPerLitre(fuel.euPerLitre)
            .setFlowCurve(
                flow -> flow > 1 ? 1 - (flow - 1) / tolerance : flow,
                maxFlow.applyAsDouble(rotor.getOverflowEfficiency()));
    }

    @Override
    public FuelCalculator adjustForRecipe(FuelCalculator calculator, MTEMultiBlockBase machine, KnobValues knobs,
        GTRecipe recipe) {
        if (fuel == TurbineFuel.PLASMA) {
            final double exactLitres = calculator.getOutput() * calculator.getDuration() / calculator.getEUPerLitre();
            return calculator.setFuelUse(Math.ceil(exactLitres));
        }

        final float optimalEUt = knobs.get(Knobs.TURBINE_ROTOR)
            .getStats()
            .getOptimalGasEUt();
        final boolean isTooWeak = fuel == TurbineFuel.GAS && optimalEUt < calculator.getEUPerLitre();
        if (!isTooWeak) return calculator;

        // a turbine uses at least 1 L/t. A part of the EU is lost when the rotor is too weak for the fuel
        return calculator.setFuelUse(1)
            .setEUPerLitre(optimalEUt)
            .setEfficiency(1)
            .setFlowCurve(flow -> 1, 1);
    }
}
