package gregtech.api.logic.spec;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.FuelCalculator;

/** The efficiency of an engine rises while the engine runs. {@link Knobs#ENGINE_EFFICIENCY} has the percentage. */
public record EngineWarmUp() implements Behaviour<MTEMultiBlockBase, FuelCalculator> {

    private static final double STARTUP_EFFICIENCY = 0.2;

    @Override
    public void contribute(StatTotals<FuelCalculator> totals, MTEMultiBlockBase machine, KnobValues knobs) {
        totals.add(Stat.EFFICIENCY, knobs.get(Knobs.ENGINE_EFFICIENCY) / 100.0);
    }

    @Override
    public void configure(FuelCalculator calculator, MTEMultiBlockBase machine, KnobValues knobs) {
        if (calculator.getEfficiency() < STARTUP_EFFICIENCY) calculator.setEfficiency(0);
    }
}
