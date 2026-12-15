package gregtech.api.interfaces.tileentity;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.util.FuelCalculator;

/**
 * A generator that runs on fuel. {@link #createFuelCalculator} reads only {@code knobs}, so a planner gets the fuel use
 * of a machine that isn't placed. A single-block generator doesn't have knobs, because each tier is a separate block.
 */
public interface FuelGenerator {

    FuelCalculator createFuelCalculator(KnobValues knobs);
}
