package gregtech.api.logic.spec;

import java.util.List;

import javax.annotation.Nullable;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/**
 * {@code conditions} are the conditions of the sub-builders around the behaviour. {@code langKey} is the key of a
 * hand-written tooltip line, and is null for the standard line. A behaviour in {@link Scope#hidden} isn't shown.
 */
record Entry(List<Condition> conditions, Behaviour<MTEMultiBlockBase> behaviour, @Nullable String langKey,
    boolean isShown) {

    boolean isActive(KnobValues knobs) {
        for (Condition condition : conditions) {
            if (!condition.matches(knobs)) return false;
        }
        return true;
    }
}
