package gregtech.api.interfaces.tileentity;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.util.FuelCalculator;

/**
 * A multiblock generator that runs on fuel recipes. {@link #createFuelCalculator} reads only {@code knobs}, so a
 * planner gets the fuel use of a machine that isn't placed.
 */
public interface FuelGenerator {

    FuelCalculator createFuelCalculator(KnobValues knobs);
}
