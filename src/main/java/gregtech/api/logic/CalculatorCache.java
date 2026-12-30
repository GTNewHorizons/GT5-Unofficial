package gregtech.api.logic;

import java.util.function.Function;

import javax.annotation.Nullable;

import gregtech.api.logic.knob.KnobValues;

/** Keeps the calculator of a placed machine until a knob value changes. */
public final class CalculatorCache<C> {

    @Nullable
    private KnobValues knobs;
    @Nullable
    private C calculator;

    public C get(KnobValues knobs, Function<KnobValues, C> createCalculator) {
        if (calculator == null || !knobs.equals(this.knobs)) {
            calculator = createCalculator.apply(knobs);
            this.knobs = knobs;
        }
        return calculator;
    }

    void clear() {
        knobs = null;
        calculator = null;
    }
}
