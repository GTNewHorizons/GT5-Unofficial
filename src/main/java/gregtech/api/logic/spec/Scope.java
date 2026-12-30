package gregtech.api.logic.spec;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.ToDoubleBiFunction;

import javax.annotation.Nullable;

import gregtech.api.logic.MachineMode;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.StandardBehaviours.Measured;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.util.GTRecipe;

/**
 * Has the builder methods that machines and generators share. The {@code machine} that a lambda takes is the registered
 * machine, never a placed machine.
 *
 * @param <C> the calculator of the machine
 * @param <N> the sub-builder for the body of {@link #when}, {@link #mode}, and {@link #hidden}
 */
public abstract sealed class Scope<M extends MTEMultiBlockBase, C, N extends Scope<M, C, N, N>, S extends Scope<M, C, N, S>> permits MachineScope,GeneratorScope {

    final Class<M> machineClass;
    final List<Entry> entries;
    private final List<Condition> conditions;
    private final boolean isShown;

    Scope(Class<M> machineClass, List<Entry> entries, List<Condition> conditions, boolean isShown) {
        this.machineClass = machineClass;
        this.entries = entries;
        this.conditions = conditions;
        this.isShown = isShown;
    }

    public S add(Behaviour<? super M, C> behaviour) {
        return addBound(behaviour, null);
    }

    public S mode(MachineMode mode, Consumer<N> body) {
        return when(new Condition.ModeIs(mode), body);
    }

    public <T> S when(Knob<T> knob, T value, Consumer<N> body) {
        return when(new Condition.KnobIs<>(knob, value), body);
    }

    public S when(Condition condition, Consumer<N> body) {
        final List<Condition> nested = new ArrayList<>(conditions);
        nested.add(condition);
        body.accept(nest(List.copyOf(nested), isShown));
        return self();
    }

    /** The parts of {@code body} apply to the calculator and the checks, and don't print a tooltip line. */
    public S hidden(Consumer<N> body) {
        body.accept(nest(conditions, false));
        return self();
    }

    public S stat(Stat<C> stat, ToDoubleBiFunction<M, KnobValues> value) {
        return addMeasured(stat, null, value);
    }

    public S setting(@Nullable String langKey, CalculatorSetting<? super M, C> setting) {
        return addBound(new Behaviour<M, C>() {

            @Override
            public void configure(C calculator, M machine, KnobValues knobs) {
                setting.apply(machine, knobs, calculator);
            }
        }, langKey);
    }

    /** {@code rule} changes the numbers of the calculator for each recipe, or for each fuel of a generator. */
    public S recipeRule(@Nullable String langKey, RecipeRule<? super M, C> rule) {
        return addBound(new Behaviour<M, C>() {

            @Override
            public C adjustForRecipe(C calculator, M machine, KnobValues knobs, GTRecipe recipe) {
                return rule.apply(machine, knobs, calculator, recipe);
            }
        }, langKey);
    }

    S addMeasured(Stat<C> stat, @Nullable String langKey, ToDoubleBiFunction<M, KnobValues> value) {
        return addBehaviour(
            new Measured<>(stat, (machine, knobs) -> value.applyAsDouble(cast(machine), knobs)),
            langKey);
    }

    S addBound(Behaviour<? super M, C> behaviour, @Nullable String langKey) {
        return addBehaviour(new BoundBehaviour<>(machineClass, behaviour), langKey);
    }

    S addBehaviour(Behaviour<MTEMultiBlockBase, C> behaviour, @Nullable String langKey) {
        entries.add(new Entry(conditions, behaviour, langKey, isShown));
        return self();
    }

    M cast(MTEMultiBlockBase machine) {
        return machineClass.cast(machine);
    }

    abstract N nest(List<Condition> nestedConditions, boolean isNestedShown);

    abstract S self();

    /** Passes the registered machine to {@code behaviour} as the machine class of the spec. */
    private record BoundBehaviour<M, C> (Class<M> machineClass, Behaviour<? super M, C> behaviour)
        implements Behaviour<MTEMultiBlockBase, C> {

        @Override
        public void contribute(StatTotals<C> totals, MTEMultiBlockBase machine, KnobValues knobs) {
            behaviour.contribute(totals, machineClass.cast(machine), knobs);
        }

        @Override
        public void configure(C calculator, MTEMultiBlockBase machine, KnobValues knobs) {
            behaviour.configure(calculator, machineClass.cast(machine), knobs);
        }

        @Override
        public C adjustForRecipe(C calculator, MTEMultiBlockBase machine, KnobValues knobs, GTRecipe recipe) {
            return behaviour.adjustForRecipe(calculator, machineClass.cast(machine), knobs, recipe);
        }

        @Override
        public CheckRecipeResult check(StatTotals<C> totals, MTEMultiBlockBase machine, KnobValues knobs,
            GTRecipe recipe) {
            return behaviour.check(totals, machineClass.cast(machine), knobs, recipe);
        }

        @Override
        public String describe(Survey survey) {
            return behaviour.describe(survey);
        }
    }
}
