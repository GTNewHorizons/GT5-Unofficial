package gregtech.api.logic.spec;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.ObjLongConsumer;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToIntBiFunction;
import java.util.function.ToLongBiFunction;
import java.util.function.UnaryOperator;

import javax.annotation.Nullable;

import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.logic.MachineMode;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.StandardBehaviours.EnergySetting;
import gregtech.api.logic.spec.StandardBehaviours.MaxOverclocksUpToTier;
import gregtech.api.logic.spec.StandardBehaviours.Measured;
import gregtech.api.logic.spec.StandardBehaviours.MetadataAtMost;
import gregtech.api.logic.spec.StandardBehaviours.RecipeTierAtMost;
import gregtech.api.logic.spec.StandardBehaviours.RequiresRecipeHeat;
import gregtech.api.logic.spec.StandardBehaviours.Setting;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;

/** A lambda of a builder method takes the registered machine of the machine id and the knob values. */
public abstract sealed class Scope<M extends MTEMultiBlockBase, S extends Scope<M, S>> permits Stats,MachineSpec.MachineBuilder {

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

    public S add(Behaviour<? super M> behaviour) {
        return addBound(behaviour, null);
    }

    public S mode(MachineMode mode, Consumer<Stats<M>> body) {
        return when(new Condition.ModeIs(mode), body);
    }

    public <T> S when(Knob<T> knob, T value, Consumer<Stats<M>> body) {
        return when(new Condition.KnobIs<>(knob, value), body);
    }

    public S when(Condition condition, Consumer<Stats<M>> body) {
        final List<Condition> nested = new ArrayList<>(conditions);
        nested.add(condition);
        body.accept(new Stats<>(machineClass, entries, List.copyOf(nested), isShown));
        return self();
    }

    /** The parts of {@code body} apply to the calculator and the checks, and don't print a tooltip line. */
    public S hidden(Consumer<Stats<M>> body) {
        body.accept(new Stats<>(machineClass, entries, conditions, false));
        return self();
    }

    public S stat(Stat stat, ToDoubleBiFunction<M, KnobValues> value) {
        return addMeasured(stat, null, value);
    }

    public S parallels(int parallels) {
        return addMeasured(Stat.PARALLELS, null, (machine, knobs) -> parallels);
    }

    public S parallels(ToDoubleBiFunction<M, KnobValues> parallels) {
        return addMeasured(Stat.PARALLELS, null, parallels);
    }

    public S parallels(String langKey, ToDoubleBiFunction<M, KnobValues> parallels) {
        return addMeasured(Stat.PARALLELS, langKey, parallels);
    }

    public S parallelsPerVoltageTier(int parallelsPerTier) {
        return addMeasured(
            Stat.PARALLELS,
            null,
            (machine, knobs) -> parallelsPerTier * GTUtility.getTier(knobs.maxInputVoltage()));
    }

    /** A ULV energy hatch counts as LV. */
    public S parallelsPerVoltageTierFromLv(int parallelsPerTier) {
        return addMeasured(
            Stat.PARALLELS,
            null,
            (machine, knobs) -> parallelsPerTier
                * Math.max(VoltageIndex.LV, GTUtility.getTier(knobs.maxInputVoltage())));
    }

    public S parallelsPerUnit(Knob<Integer> knob, int parallelsPerUnit) {
        return addMeasured(Stat.PARALLELS, null, (machine, knobs) -> parallelsPerUnit * knobs.get(knob));
    }

    public S parallelsDoublingPerTier(Knob<?> knob, int baseParallels) {
        return addMeasured(Stat.PARALLELS, null, (machine, knobs) -> baseParallels * (1L << knobs.index(knob)));
    }

    public S speed(double speed) {
        return addMeasured(Stat.SPEED, null, (machine, knobs) -> speed);
    }

    public S speed(ToDoubleBiFunction<M, KnobValues> speed) {
        return addMeasured(Stat.SPEED, null, speed);
    }

    public S duration(ToDoubleBiFunction<M, KnobValues> factor) {
        return addMeasured(Stat.DURATION, null, factor);
    }

    public S speedPerUnit(Knob<Integer> knob, double baseSpeed, double speedPerUnit) {
        return addMeasured(Stat.SPEED, null, (machine, knobs) -> baseSpeed + speedPerUnit * knobs.get(knob));
    }

    public S euUsage(double euUsage) {
        return addMeasured(Stat.EU_USAGE, null, (machine, knobs) -> euUsage);
    }

    public S euUsage(ToDoubleBiFunction<M, KnobValues> euUsage) {
        return addMeasured(Stat.EU_USAGE, null, euUsage);
    }

    public S euDiscountPerTier(Knob<?> knob, double factorPerTier) {
        return addMeasured(
            Stat.EU_USAGE,
            null,
            (machine, knobs) -> GTUtility.powInt(factorPerTier, knobs.index(knob) + 1));
    }

    public S coilHeat(Knob<HeatingCoilLevel> knob) {
        return addMeasured(
            Stat.HEAT,
            null,
            (machine, knobs) -> knobs.get(knob)
                .getHeat());
    }

    public S heat(ToDoubleBiFunction<M, KnobValues> heat) {
        return addMeasured(Stat.HEAT, null, heat);
    }

    public S heatPerVoltageTier(int heatPerTier, int fromTier) {
        return addMeasured(
            Stat.HEAT,
            null,
            (machine, knobs) -> heatPerTier * (GTUtility.getTier(knobs.maxInputVoltage()) - fromTier));
    }

    public S noOverclocks() {
        return addSetting("gt.spec.setting.no_overclocks", calculator -> calculator.setNoOverclock(true));
    }

    public S perfectOverclocks() {
        return addSetting("gt.spec.setting.perfect_overclocks", OverclockCalculator::enablePerfectOC);
    }

    public S perfectOverclocks(ToDoubleBiFunction<M, KnobValues> count) {
        return addMeasured(Stat.PERFECT_OVERCLOCKS, null, count);
    }

    public S heatOverclocks() {
        return addSetting(
            "gt.spec.setting.heat_overclocks",
            calculator -> calculator.setHeatOC(true)
                .setHeatDiscount(true),
            formatNumber(OverclockCalculator.HEAT_DISCOUNT_THRESHOLD),
            formatNumber(OverclockCalculator.DEFAULT_HEAT_DISCOUNT_PERCENT_FOR_TOOLTIPS),
            formatNumber(OverclockCalculator.HEAT_OVERCLOCK_THRESHOLD));
    }

    /**
     * Sets the EU/t factor and the duration divisor of each overclock. A later {@code overclockFactors()} replaces an
     * earlier {@code overclockFactors()}.
     */
    public S overclockFactors(double euIncrease, double durationDecrease) {
        return addSetting(
            "gt.spec.setting.overclock_factors",
            calculator -> calculator.setEUtIncreasePerOC(euIncrease)
                .setDurationDecreasePerOC(durationDecrease),
            formatNumber(euIncrease),
            formatNumber(durationDecrease));
    }

    public S unlimitedTierSkips() {
        return addSetting("GT5U.MBTT.Structure.UnlimitedTierSkips", OverclockCalculator::setUnlimitedTierSkips);
    }

    public S noTierSkips() {
        return addSetting("GT5U.MBTT.Structure.NoTierSkips", calculator -> calculator.setMaxTierSkips(0));
    }

    public S noAmperageOverclocks() {
        return addSetting(null, calculator -> calculator.setAmperageOC(false));
    }

    public S singleAmperage() {
        return addSetting(null, calculator -> calculator.setAmperage(1));
    }

    public S amperagePerParallel() {
        return addSetting(null, calculator -> calculator.setAmperage(calculator.getParallel()));
    }

    public S pinParallelBudget() {
        return addSetting(null, OverclockCalculator::pinParallelBudget);
    }

    public S voltage(ToLongBiFunction<M, KnobValues> voltage) {
        return addEnergySetting(null, voltage, OverclockCalculator::setEUt);
    }

    public S voltage(String langKey, ToLongBiFunction<M, KnobValues> voltage) {
        return addEnergySetting(langKey, voltage, OverclockCalculator::setEUt);
    }

    /** Runs at the EU/t of all energy hatches together as one amp, with unlimited tier skips. */
    public S totalInputVoltage() {
        addEnergySetting(
            null,
            (machine, knobs) -> knobs.maxInputEu(),
            (calculator, eu) -> calculator.setEUt(eu)
                .setAmperage(1));
        return unlimitedTierSkips();
    }

    public S amperage(ToLongBiFunction<M, KnobValues> amperage) {
        return addEnergySetting(null, amperage, OverclockCalculator::setAmperage);
    }

    public S requiresRecipeHeat() {
        return addBehaviour(new RequiresRecipeHeat(), null);
    }

    public S requiresRecipeTierAtMost(Knob<Integer> knob, int tierOffset) {
        return addBehaviour(new RecipeTierAtMost(knob, tierOffset), null);
    }

    public S requiresMetadataAtMost(String langKey, RecipeMetadataKey<Integer> key, int maxValue) {
        return addBehaviour(new MetadataAtMost(key, maxValue), langKey);
    }

    public S requires(String langKey, Requirement<? super M> requirement) {
        return addBound(new Behaviour<M>() {

            @Override
            public CheckRecipeResult check(StatTotals totals, M machine, KnobValues knobs, GTRecipe recipe) {
                return requirement.check(machine, knobs, recipe);
            }
        }, langKey);
    }

    public S maxOverclocksUpToTier(ToIntBiFunction<M, KnobValues> machineTier) {
        return addBehaviour(
            new MaxOverclocksUpToTier((machine, knobs) -> machineTier.applyAsInt(cast(machine), knobs)),
            null);
    }

    public S setting(String langKey, CalculatorSetting<? super M> setting) {
        return addBound(new Behaviour<M>() {

            @Override
            public void configure(OverclockCalculator calculator, M machine, KnobValues knobs) {
                setting.apply(machine, knobs, calculator);
            }
        }, langKey);
    }

    public S recipeRule(String langKey, RecipeRule<? super M> rule) {
        return addBound(new Behaviour<M>() {

            @Override
            public OverclockCalculator adjustForRecipe(OverclockCalculator calculator, M machine, KnobValues knobs,
                GTRecipe recipe) {
                return rule.apply(machine, knobs, calculator, recipe);
            }
        }, langKey);
    }

    private S addMeasured(Stat stat, @Nullable String langKey, ToDoubleBiFunction<M, KnobValues> value) {
        return addBehaviour(new Measured(stat, (machine, knobs) -> value.applyAsDouble(cast(machine), knobs)), langKey);
    }

    private S addSetting(@Nullable String langKey, UnaryOperator<OverclockCalculator> setting, Object... arguments) {
        return addBehaviour(new Setting(langKey, setting, List.of(arguments)), null);
    }

    private S addEnergySetting(@Nullable String langKey, ToLongBiFunction<M, KnobValues> value,
        ObjLongConsumer<OverclockCalculator> setter) {
        final ToLongBiFunction<MTEMultiBlockBase, KnobValues> bound = (machine, knobs) -> value
            .applyAsLong(cast(machine), knobs);
        return addBehaviour(new EnergySetting(bound, setter), langKey);
    }

    private S addBound(Behaviour<? super M> behaviour, @Nullable String langKey) {
        return addBehaviour(new BoundBehaviour<>(machineClass, behaviour), langKey);
    }

    private S addBehaviour(Behaviour<MTEMultiBlockBase> behaviour, @Nullable String langKey) {
        entries.add(new Entry(conditions, behaviour, langKey, isShown));
        return self();
    }

    private M cast(MTEMultiBlockBase machine) {
        return machineClass.cast(machine);
    }

    abstract S self();

    /** Passes the registered machine to {@code behaviour} as the machine class of the spec. */
    private record BoundBehaviour<M> (Class<M> machineClass, Behaviour<? super M> behaviour)
        implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {
            behaviour.contribute(totals, machineClass.cast(machine), knobs);
        }

        @Override
        public void configure(OverclockCalculator calculator, MTEMultiBlockBase machine, KnobValues knobs) {
            behaviour.configure(calculator, machineClass.cast(machine), knobs);
        }

        @Override
        public OverclockCalculator adjustForRecipe(OverclockCalculator calculator, MTEMultiBlockBase machine,
            KnobValues knobs, GTRecipe recipe) {
            return behaviour.adjustForRecipe(calculator, machineClass.cast(machine), knobs, recipe);
        }

        @Override
        public CheckRecipeResult check(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs,
            GTRecipe recipe) {
            return behaviour.check(totals, machineClass.cast(machine), knobs, recipe);
        }

        @Override
        public String describe(Survey survey) {
            return behaviour.describe(survey);
        }
    }
}
