package gregtech.api.logic.spec;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.util.OverclockCalculator;

/**
 * Sets numbers of the calculator outside the standard behaviours, such as a fixed recipe duration. The tooltip text of
 * the setting is the lang entry that {@link Scope#setting} takes.
 */
@FunctionalInterface
public interface CalculatorSetting<M> {

    void apply(M machine, KnobValues knobs, OverclockCalculator calculator);
}
