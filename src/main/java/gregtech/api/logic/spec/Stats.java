package gregtech.api.logic.spec;

import java.util.List;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/**
 * {@code when()} and {@code mode()} pass a {@code Stats} to the body. A part of the body applies at the knob values
 * where each condition of the path is true.
 */
public final class Stats<M extends MTEMultiBlockBase> extends Scope<M, Stats<M>> {

    Stats(Class<M> machineClass, List<Entry> entries, List<Condition> conditions, boolean isShown) {
        super(machineClass, entries, conditions, isShown);
    }

    @Override
    Stats<M> self() {
        return this;
    }
}
