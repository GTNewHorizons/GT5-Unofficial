package gregtech.api.logic.spec;

import gregtech.api.logic.knob.KnobValues;

/** Sets a number of the calculator that doesn't have a standard builder method, such as a fixed recipe duration. */
@FunctionalInterface
public interface CalculatorSetting<M, C> {

    void apply(M machine, KnobValues knobs, C calculator);
}
