package gregtech.api.logic.spec;

import static gregtech.api.enums.GTValues.VN;
import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.List;
import java.util.function.DoubleFunction;
import java.util.function.ObjLongConsumer;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToIntBiFunction;
import java.util.function.ToLongBiFunction;
import java.util.function.UnaryOperator;

import javax.annotation.Nullable;

import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;

/** Each standard builder method of {@link Scope} adds one of these records. */
final class StandardBehaviours {

    private StandardBehaviours() {}

    record Fixed(Stat stat, double value) implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(stat, value);
        }

        @Override
        public String describe(Survey survey) {
            return stat.describe(value);
        }
    }

    /** Adds {@code perTier} for each voltage tier of the best energy hatch above {@code fromTier}. */
    record PerVoltageTier(Stat stat, double perTier, int fromTier, int minTier)
        implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {
            final int tier = Math.max(minTier, GTUtility.getTier(knobs.maxInputVoltage()));
            totals.add(stat, perTier * (tier - fromTier));
        }

        @Override
        public String describe(Survey survey) {
            if (fromTier == 0) return translateToLocalFormatted("gt.spec.per_voltage_tier", stat.describe(perTier));
            return translateToLocalFormatted("gt.spec.per_voltage_tier_above", stat.describe(perTier), VN[fromTier]);
        }
    }

    record SpeedPerUnit(Knob<Integer> knob, double baseSpeed, double speedPerUnit)
        implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(Stat.DURATION, 1 / (baseSpeed + speedPerUnit * knobs.get(knob)));
        }

        @Override
        public String describe(Survey survey) {
            final DoubleFunction<String> formatSpeed = Stat.DURATION.formatValue();
            return translateToLocalFormatted(
                "gt.spec.speed_per_unit",
                formatSpeed.apply(1 / baseSpeed),
                formatSpeed.apply(1 / speedPerUnit),
                translateToLocal(knob.nameKey));
        }
    }

    record PerUnit(Stat stat, Knob<Integer> knob, double perUnit) implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(stat, perUnit * knobs.get(knob));
        }

        @Override
        public String describe(Survey survey) {
            return translateToLocalFormatted(
                "gt.spec.per_unit",
                stat.describe(perUnit),
                translateToLocal(knob.nameKey));
        }
    }

    /** Adds {@code base} at the first value of {@code knob}, and twice as much at each later value. */
    record DoublingPerTier(Stat stat, Knob<?> knob, double base) implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(stat, base * (1L << knobs.index(knob)));
        }

        @Override
        public String describe(Survey survey) {
            return translateToLocalFormatted(
                "gt.spec.doubling_per_tier",
                stat.describe(base),
                translateToLocal(knob.nameKey));
        }
    }

    /**
     * Adds {@code factor} to the power of the tier of {@code knob}. The first value of the knob is tier 1, and a value
     * outside the values of the knob is tier 0.
     */
    record PowerPerTier(Stat stat, Knob<?> knob, double factor) implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(stat, GTUtility.powInt(factor, knobs.index(knob) + 1));
        }

        @Override
        public String describe(Survey survey) {
            return translateToLocalFormatted(
                "gt.spec.power_per_tier",
                stat.describe(factor),
                translateToLocal(knob.nameKey));
        }
    }

    record CoilHeat(Knob<HeatingCoilLevel> knob) implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(
                Stat.HEAT,
                knobs.get(knob)
                    .getHeat());
        }

        @Override
        public String describe(Survey survey) {
            return translateToLocalFormatted("gt.spec.coil_heat", translateToLocal(knob.nameKey));
        }
    }

    record Measured(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value)
        implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(stat, value.applyAsDouble(machine, knobs));
        }

        @Override
        public String describe(Survey survey) {
            return survey.describeStat(stat, value);
        }
    }

    /**
     * Sets a flag of the calculator, such as no overclocks. The tooltip text is the lang entry of {@code langKey} with
     * {@code arguments}, and a setting without a lang key doesn't have a text.
     */
    record Setting(@Nullable String langKey, UnaryOperator<OverclockCalculator> setting, List<Object> arguments)
        implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {}

        @Override
        public void configure(OverclockCalculator calculator, MTEMultiBlockBase machine, KnobValues knobs) {
            setting.apply(calculator);
        }

        @Override
        public String describe(Survey survey) {
            return langKey == null ? null : translateToLocalFormatted(langKey, arguments.toArray());
        }
    }

    /** Sets an energy number of the calculator, such as the voltage. The number replaces the energy hatch number. */
    record EnergySetting(ToLongBiFunction<MTEMultiBlockBase, KnobValues> value,
        ObjLongConsumer<OverclockCalculator> setter) implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {}

        @Override
        public void configure(OverclockCalculator calculator, MTEMultiBlockBase machine, KnobValues knobs) {
            setter.accept(calculator, value.applyAsLong(machine, knobs));
        }
    }

    record RequiresRecipeHeat() implements Behaviour<MTEMultiBlockBase> {

        @Override
        public void contribute(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs) {}

        @Override
        public CheckRecipeResult check(StatTotals totals, MTEMultiBlockBase machine, KnobValues knobs,
            GTRecipe recipe) {
            final boolean isHotEnough = recipe.mSpecialValue <= (int) totals.get(Stat.HEAT);
            return isHotEnough ? CheckRecipeResultRegistry.SUCCESSFUL
                : CheckRecipeResultRegistry.insufficientHeat(recipe.mSpecialValue);
        }

        @Override
        public String describe(Survey survey) {
            return translateToLocal("gt.spec.requires_recipe_heat");
        }
    }

    /** The recipe tier is the special value of the recipe. */
    record RecipeTierAtMost(ToIntBiFunction<MTEMultiBlockBase, KnobValues> machineTier)
        implements Requirement<MTEMultiBlockBase> {

        @Override
        public CheckRecipeResult check(MTEMultiBlockBase machine, KnobValues knobs, GTRecipe recipe) {
            final boolean isTierTooLow = recipe.mSpecialValue > machineTier.applyAsInt(machine, knobs);
            return isTierTooLow ? CheckRecipeResultRegistry.insufficientMachineTier(recipe.mSpecialValue)
                : CheckRecipeResultRegistry.SUCCESSFUL;
        }

        @Override
        public String describe(Survey survey) {
            return translateToLocal("gt.spec.recipe_tier_at_most");
        }
    }

    record MetadataAtMost(RecipeMetadataKey<Integer> key, int maxValue) implements Requirement<MTEMultiBlockBase> {

        @Override
        public CheckRecipeResult check(MTEMultiBlockBase machine, KnobValues knobs, GTRecipe recipe) {
            final boolean isAboveMax = recipe.getMetadataOrDefault(key, 0) > maxValue;
            return isAboveMax ? CheckRecipeResultRegistry.NO_RECIPE : CheckRecipeResultRegistry.SUCCESSFUL;
        }
    }

    /** Limits the overclocks to the tiers between the voltage tier of the recipe and {@code machineTier}. */
    record MaxOverclocksUpToTier(ToIntBiFunction<MTEMultiBlockBase, KnobValues> machineTier)
        implements RecipeRule<MTEMultiBlockBase> {

        @Override
        public OverclockCalculator apply(MTEMultiBlockBase machine, KnobValues knobs, OverclockCalculator calculator,
            GTRecipe recipe) {
            return calculator.setMaxOverclocks(machineTier.applyAsInt(machine, knobs) - GTUtility.getTier(recipe.mEUt));
        }

        @Override
        public String describe(Survey survey) {
            return translateToLocal("gt.spec.max_overclocks_up_to_tier");
        }
    }
}
