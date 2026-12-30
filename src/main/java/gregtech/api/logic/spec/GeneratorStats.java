package gregtech.api.logic.spec;

import java.util.List;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/** Collects the behaviours in the body of a condition of a generator. */
public final class GeneratorStats<M extends MTEMultiBlockBase> extends GeneratorScope<M, GeneratorStats<M>> {

    GeneratorStats(Class<M> machineClass, List<Entry> entries, List<Condition> conditions, boolean isShown) {
        super(machineClass, entries, conditions, isShown);
    }

    @Override
    GeneratorStats<M> self() {
        return this;
    }
}
