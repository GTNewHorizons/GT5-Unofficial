package gregtech.api.logic.spec;

import java.util.List;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/** Collects the behaviours in the body of a condition, such as {@code when()} or {@code mode()}. */
public final class Stats<M extends MTEMultiBlockBase> extends MachineScope<M, Stats<M>> {

    Stats(Class<M> machineClass, List<Entry> entries, List<Condition> conditions, boolean isShown) {
        super(machineClass, entries, conditions, isShown);
    }

    @Override
    Stats<M> self() {
        return this;
    }
}
