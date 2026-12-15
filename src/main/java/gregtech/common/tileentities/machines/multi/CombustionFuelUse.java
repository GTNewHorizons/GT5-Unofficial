package gregtech.common.tileentities.machines.multi;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTUtility;

/** A boosted engine uses whole litres per tick. The fraction of the fuel use is the chance of one more litre. */
final class CombustionFuelUse {

    private static final int BOOSTED_EFFICIENCY = 3;
    private static final double STARTUP_EFFICIENCY = 0.2;

    private CombustionFuelUse() {}

    static FuelCalculator createCalculator(KnobValues knobs, int nominalOutput, int boostFactor) {
        final boolean isBoosted = knobs.get(Knobs.ENGINE_BOOST);
        final double efficiency = knobs.get(Knobs.ENGINE_EFFICIENCY) / 100.0 * (isBoosted ? BOOSTED_EFFICIENCY : 1);
        final long outputEUt = efficiency < STARTUP_EFFICIENCY ? 0 : (long) (nominalOutput * efficiency);

        return new FuelCalculator()
            .setFuelUse(
                fuel -> isBoosted ? computeBoostedUse(fuel.mSpecialValue, nominalOutput, boostFactor)
                    : nominalOutput / Math.max(1, fuel.mSpecialValue))
            .setOutput((fuel, fuelUse, litres) -> outputEUt);
    }

    private static double computeBoostedUse(int fuelValue, int nominalOutput, int boostFactor) {
        final int wholeLitres = boostFactor * nominalOutput / Math.max(1, fuelValue);
        final double boostedFuelValue = GTUtility.safeInt((long) (fuelValue * 1.5));
        final double boostedOutput = nominalOutput * BOOSTED_EFFICIENCY;
        if (boostedFuelValue * 2 <= boostedOutput) return wholeLitres;

        final double exactLitres = boostedOutput / boostedFuelValue;
        return wholeLitres + exactLitres - (int) exactLitres;
    }
}
