package gregtech.api.logic.spec;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import java.util.List;
import java.util.function.ObjLongConsumer;
import java.util.function.Supplier;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToIntBiFunction;
import java.util.function.ToLongBiFunction;
import java.util.function.UnaryOperator;

import javax.annotation.Nullable;

import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.StandardBehaviours.EnergySetting;
import gregtech.api.logic.spec.StandardBehaviours.MaxOverclocksUpToTier;
import gregtech.api.logic.spec.StandardBehaviours.MetadataAtMost;
import gregtech.api.logic.spec.StandardBehaviours.RecipeTierAtMost;
import gregtech.api.logic.spec.StandardBehaviours.RequiresRecipeHeat;
import gregtech.api.logic.spec.StandardBehaviours.RunningFluid;
import gregtech.api.logic.spec.StandardBehaviours.Setting;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;

/** Has the builder methods of a machine that runs recipes. */
public abstract sealed class MachineScope<M extends MTEMultiBlockBase, S extends MachineScope<M, S>>
    extends Scope<M, OverclockCalculator, Stats<M>, S>permits Stats,MachineSpec.MachineBuilder {

    MachineScope(Class<M> machineClass, List<Entry> entries, List<Condition> conditions, boolean isShown) {
        super(machineClass, entries, conditions, isShown);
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

    /**
     * {@link ParallelHelper} splits the EU/t of the machine between the parallels at an EU usage of 1. The overclock
     * reads the {@link Stat#EU_USAGE} of the spec.
     */
    public S pinParallelBudget() {
        return addSetting(null, calculator -> {
            // `MachineSpec.createCalculator()` sets the EU usage before the settings. A call of
            // `OverclockCalculator.pinParallelBudget()` alone would put the EU usage in the budget
            final double euUsage = calculator.getEUtModifier();
            return calculator.setEUtDiscount(1)
                .pinParallelBudget()
                .setEUtDiscount(euUsage);
        });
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

    public S unlimitedTierSkips() {
        return addSetting("GT5U.MBTT.Structure.UnlimitedTierSkips", OverclockCalculator::setUnlimitedTierSkips);
    }

    public S amperage(ToLongBiFunction<M, KnobValues> amperage) {
        return addEnergySetting(null, amperage, OverclockCalculator::setAmperage);
    }

    public S runningFluid(Supplier<FluidStack> fluidPerSecond) {
        return addBehaviour(new RunningFluid(fluidPerSecond), null);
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
        return addBound(new Behaviour<M, OverclockCalculator>() {

            @Override
            public CheckRecipeResult check(StatTotals<OverclockCalculator> totals, M machine, KnobValues knobs,
                GTRecipe recipe) {
                return requirement.check(machine, knobs, recipe);
            }
        }, langKey);
    }

    public S maxOverclocksUpToTier(ToIntBiFunction<M, KnobValues> machineTier) {
        return addBehaviour(
            new MaxOverclocksUpToTier((machine, knobs) -> machineTier.applyAsInt(cast(machine), knobs)),
            null);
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

    @Override
    Stats<M> nest(List<Condition> nestedConditions, boolean isNestedShown) {
        return new Stats<>(machineClass, entries, nestedConditions, isNestedShown);
    }
}
