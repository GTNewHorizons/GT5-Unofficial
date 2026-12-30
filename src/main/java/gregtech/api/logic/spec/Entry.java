package gregtech.api.logic.spec;

import java.util.List;

import javax.annotation.Nullable;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/**
 * Pairs a behaviour with the conditions around the behaviour.
 *
 * @param langKey the key of a hand-written tooltip line, or null for the standard line
 * @param isShown false for a behaviour in {@link Scope#hidden}
 */
record Entry(List<Condition> conditions, Behaviour<MTEMultiBlockBase, ?> behaviour, @Nullable String langKey,
    boolean isShown) {

    boolean isActive(KnobValues knobs) {
        for (Condition condition : conditions) {
            if (!condition.matches(knobs)) return false;
        }
        return true;
    }
}
