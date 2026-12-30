package gregtech.api.logic.spec;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.List;
import java.util.function.ObjLongConsumer;
import java.util.function.Supplier;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToIntBiFunction;
import java.util.function.ToLongBiFunction;
import java.util.function.UnaryOperator;

import javax.annotation.Nullable;

import net.minecraftforge.fluids.FluidStack;

import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;

/** Has the behaviours of the standard builder methods. */
final class StandardBehaviours {

    private StandardBehaviours() {}

    record Measured<C> (Stat<C> stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value)
        implements Behaviour<MTEMultiBlockBase, C> {

        @Override
        public void contribute(StatTotals<C> totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(stat, value.applyAsDouble(machine, knobs));
        }

        @Override
        public String describe(Survey survey) {
            return survey.measureStat(stat, value)
                .describe();
        }
    }

    /**
     * Sets a flag of the calculator, such as no overclocks. The tooltip text is the lang entry of {@code langKey} with
     * {@code arguments}, and a setting without a lang key doesn't have a text.
     */
    record Setting(@Nullable String langKey, UnaryOperator<OverclockCalculator> setting, List<Object> arguments)
        implements Behaviour<MTEMultiBlockBase, OverclockCalculator> {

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
        ObjLongConsumer<OverclockCalculator> setter) implements Behaviour<MTEMultiBlockBase, OverclockCalculator> {

        @Override
        public void configure(OverclockCalculator calculator, MTEMultiBlockBase machine, KnobValues knobs) {
            setter.accept(calculator, value.applyAsLong(machine, knobs));
        }
    }

    /**
     * A running machine drains the fluid once a second, and stops when the fluid runs out. The default of
     * {@link MTEMultiBlockBase#drainRunningFluid} drains the input hatches. Override the method for a separate hatch.
     */
    record RunningFluid(Supplier<FluidStack> fluidPerSecond)
        implements Behaviour<MTEMultiBlockBase, OverclockCalculator> {

        @Override
        public String describe(Survey survey) {
            final FluidStack fluid = fluidPerSecond.get();
            return translateToLocalFormatted(
                "gt.spec.running_fluid",
                formatNumber(fluid.amount),
                fluid.getLocalizedName());
        }
    }

    record RequiresRecipeHeat() implements Behaviour<MTEMultiBlockBase, OverclockCalculator> {

        @Override
        public CheckRecipeResult check(StatTotals<OverclockCalculator> totals, MTEMultiBlockBase machine,
            KnobValues knobs, GTRecipe recipe) {
            final boolean isHotEnough = recipe.mSpecialValue <= (int) totals.get(Stat.HEAT);
            return isHotEnough ? CheckRecipeResultRegistry.SUCCESSFUL
                : CheckRecipeResultRegistry.insufficientHeat(recipe.mSpecialValue);
        }

        @Override
        public String describe(Survey survey) {
            return translateToLocal("gt.spec.requires_recipe_heat");
        }
    }

    record RecipeTierAtMost(Knob<Integer> knob, int tierOffset)
        implements Behaviour<MTEMultiBlockBase, OverclockCalculator> {

        @Override
        public CheckRecipeResult check(StatTotals<OverclockCalculator> totals, MTEMultiBlockBase machine,
            KnobValues knobs, GTRecipe recipe) {
            final boolean isTierTooLow = recipe.mSpecialValue > knobs.get(knob) + tierOffset;
            return isTierTooLow ? CheckRecipeResultRegistry.insufficientMachineTier(recipe.mSpecialValue)
                : CheckRecipeResultRegistry.SUCCESSFUL;
        }

        @Override
        public String describe(Survey survey) {
            final String knobName = translateToLocal(knob.nameKey);
            if (tierOffset == 0) return translateToLocalFormatted("gt.spec.recipe_tier_at_most", knobName);
            return translateToLocalFormatted("gt.spec.recipe_tier_at_most_plus", knobName, tierOffset);
        }
    }

    record MetadataAtMost(RecipeMetadataKey<Integer> key, int maxValue)
        implements Behaviour<MTEMultiBlockBase, OverclockCalculator> {

        @Override
        public CheckRecipeResult check(StatTotals<OverclockCalculator> totals, MTEMultiBlockBase machine,
            KnobValues knobs, GTRecipe recipe) {
            final boolean isAboveMax = recipe.getMetadataOrDefault(key, 0) > maxValue;
            return isAboveMax ? CheckRecipeResultRegistry.NO_RECIPE : CheckRecipeResultRegistry.SUCCESSFUL;
        }
    }

    /** Limits the overclocks to the tiers between the voltage tier of the recipe and {@code machineTier}. */
    record MaxOverclocksUpToTier(ToIntBiFunction<MTEMultiBlockBase, KnobValues> machineTier)
        implements Behaviour<MTEMultiBlockBase, OverclockCalculator> {

        @Override
        public OverclockCalculator adjustForRecipe(OverclockCalculator calculator, MTEMultiBlockBase machine,
            KnobValues knobs, GTRecipe recipe) {
            return calculator.setMaxOverclocks(machineTier.applyAsInt(machine, knobs) - GTUtility.getTier(recipe.mEUt));
        }

        @Override
        public String describe(Survey survey) {
            return translateToLocal("gt.spec.max_overclocks_up_to_tier");
        }
    }
}
