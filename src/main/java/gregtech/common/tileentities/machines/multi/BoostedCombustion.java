package gregtech.common.tileentities.machines.multi;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.Behaviour;
import gregtech.api.logic.spec.Stat;
import gregtech.api.logic.spec.StatTotals;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;

/** A boosted combustion engine uses twice the fuel for three times the output. */
record BoostedCombustion() implements Behaviour<MTEMultiBlockBase, FuelCalculator> {

    private static final int FUEL_FACTOR = 2;
    private static final int EFFICIENCY = 3;

    @Override
    public void contribute(StatTotals<FuelCalculator> totals, MTEMultiBlockBase machine, KnobValues knobs) {
        totals.add(Stat.EFFICIENCY, EFFICIENCY);
    }

    @Override
    public FuelCalculator adjustForRecipe(FuelCalculator calculator, MTEMultiBlockBase machine, KnobValues knobs,
        GTRecipe recipe) {
        final double exactLitres = FUEL_FACTOR * calculator.getOutput() / calculator.getEUPerLitre();
        // an engine uses whole litres. The fraction of the litres of a strong fuel is the chance of one more litre
        final boolean isStrongFuel = calculator.getEUPerLitre() > calculator.getOutput();
        return calculator.setFuelUse(isStrongFuel ? exactLitres : Math.floor(exactLitres));
    }
}
