package gregtech.api.logic.spec;

import java.util.List;
import java.util.function.ToDoubleBiFunction;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.FuelCalculator;

/**
 * Has the builder methods of a generator. The guide page of a generator has the output and the efficiency, so
 * {@link #output} and {@link #efficiency} don't add a tooltip line.
 */
public abstract sealed class GeneratorScope<M extends MTEMultiBlockBase, S extends GeneratorScope<M, S>>
    extends Scope<M, FuelCalculator, GeneratorStats<M>, S>permits GeneratorStats,MachineSpec.GeneratorBuilder {

    GeneratorScope(Class<M> machineClass, List<Entry> entries, List<Condition> conditions, boolean isShown) {
        super(machineClass, entries, conditions, isShown);
    }

    /** Adds EU/t at 100% efficiency. */
    public S output(double output) {
        return output((machine, knobs) -> output);
    }

    public S output(ToDoubleBiFunction<M, KnobValues> output) {
        return hidden(stats -> stats.stat(Stat.OUTPUT, output));
    }

    /** Multiplies the efficiency. 1 is 100%. */
    public S efficiency(double efficiency) {
        return efficiency((machine, knobs) -> efficiency);
    }

    public S efficiency(ToDoubleBiFunction<M, KnobValues> efficiency) {
        return hidden(stats -> stats.stat(Stat.EFFICIENCY, efficiency));
    }

    /** The default is the fuel for {@link #output}. */
    public S fuelUse(ToDoubleBiFunction<M, KnobValues> litres) {
        return setting(
            null,
            (machine, knobs, calculator) -> calculator.setFuelUse(litres.applyAsDouble(machine, knobs)));
    }

    public S duration(int ticks) {
        return setting(null, (machine, knobs, calculator) -> calculator.setDuration(ticks));
    }

    @Override
    GeneratorStats<M> nest(List<Condition> nestedConditions, boolean isNestedShown) {
        return new GeneratorStats<>(machineClass, entries, nestedConditions, isNestedShown);
    }
}
