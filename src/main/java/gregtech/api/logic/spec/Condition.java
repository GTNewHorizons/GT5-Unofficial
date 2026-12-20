package gregtech.api.logic.spec;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.Objects;

import gregtech.api.logic.MachineMode;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;

/** {@code matches()} is true at the knob values where the behaviours of a sub-builder apply. */
@FunctionalInterface
public interface Condition {

    boolean matches(KnobValues knobs);

    default String describe() {
        return translateToLocal("gt.spec.when_condition");
    }

    record KnobIs<T> (Knob<T> knob, T value) implements Condition {

        @Override
        public boolean matches(KnobValues knobs) {
            return Objects.equals(knobs.get(knob), value);
        }

        @Override
        public String describe() {
            if (value instanceof Boolean isTrue) {
                return translateToLocalFormatted(
                    isTrue ? "gt.spec.when_true" : "gt.spec.when_false",
                    translateToLocal(knob.nameKey));
            }
            final String label = knob.label(value);
            if (label.equals(String.valueOf(value))) {
                return translateToLocalFormatted("gt.spec.when_number", translateToLocal(knob.nameKey), label);
            }
            return translateToLocalFormatted("gt.spec.when_value", label);
        }
    }

    record ModeIs(MachineMode mode) implements Condition {

        @Override
        public boolean matches(KnobValues knobs) {
            return knobs.mode() == mode;
        }

        @Override
        public String describe() {
            return translateToLocalFormatted("gt.spec.when_mode", translateToLocal(mode.nameKey()));
        }
    }
}
