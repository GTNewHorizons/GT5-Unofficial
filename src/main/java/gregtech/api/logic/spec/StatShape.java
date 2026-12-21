package gregtech.api.logic.spec;

import static gregtech.api.enums.GTValues.VN;
import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;

import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.Knobs;

/**
 * The function of the knobs that {@link Survey} fits to the values of one stat. A guide or a wiki table can read the
 * numbers of the record, and {@link #describe} returns the tooltip text. A knob of {@link Knobs#ENERGY_HATCH} stands
 * for the voltage tier of the energy hatches.
 */
public sealed interface StatShape {

    String describe();

    /**
     * <pre>
     * 8 Parallels
     * </pre>
     */
    record Fixed(Stat stat, double value) implements StatShape {

        @Override
        public String describe() {
            return stat.describe(value);
        }
    }

    /**
     * <pre>
     * 8 Parallels, or 16 Parallels when Rubber Singularity
     * </pre>
     */
    record Toggle(Stat stat, Knob<Boolean> knob, double whenFalse, double whenTrue) implements StatShape {

        @Override
        public String describe() {
            return translateToLocalFormatted(
                "gt.spec.or_when",
                stat.describe(whenFalse),
                stat.describe(whenTrue),
                readKnobName(knob));
        }
    }

    /**
     * The value is {@code base + step * count}. The count of a knob of numbers is the number, and the count of a knob
     * of named values is 1 at the first value, such as Cupronickel.
     *
     * <pre>
     *     8 Parallels per Item Pipe Casing
     *     100% Speed, +50% Speed per Item Pipe Casing
     *     200% Speed, +10% Speed per Heating Coil Tier
     *     100K Heat per Voltage Tier above MV
     * </pre>
     */
    record Linear(Stat stat, Knob<?> knob, double base, double step) implements StatShape {

        @Override
        public String describe() {
            final String knobName = readKnobName(knob);
            if (Survey.isClose(base, 0)) {
                return translateToLocalFormatted("gt.spec.per_knob", stat.describe(step), knobName);
            }

            final double zeroTier = -base / step;
            final boolean isWholeTier = Survey.isClose(zeroTier, Math.rint(zeroTier)) && zeroTier > 0
                && zeroTier < VN.length;
            if ((knob == Knobs.ENERGY_HATCH || knob == Knobs.INPUT_EU_TIER) && isWholeTier) {
                return translateToLocalFormatted(
                    "gt.spec.per_knob_above",
                    stat.describe(step),
                    knobName,
                    VN[(int) Math.rint(zeroTier)]);
            }

            final String changeKey = step > 0 ? "gt.spec.per_unit" : "gt.spec.per_knob";
            final String change = translateToLocalFormatted(changeKey, stat.describe(step), knobName);
            return translateToLocalFormatted("gt.spec.base_and_change", stat.describe(base), change);
        }
    }

    /**
     * The value is {@code firstValue} at the first value of the knob, and {@code factor} times the value before at each
     * later value. {@code base} is the value one step before the first value of a knob of named values, and the first
     * value of a knob of numbers.
     *
     * <pre>
     *     16 Parallels, doubled for each higher Casing Tier
     *     100% EU Usage, x0.9 per Heating Coil Tier
     * </pre>
     */
    record Geometric(Stat stat, Knob<?> knob, double firstValue, double base, double factor) implements StatShape {

        @Override
        public String describe() {
            final String knobName = readKnobName(knob);
            if (Survey.isClose(factor, 2)) {
                return translateToLocalFormatted("gt.spec.doubling_per_tier", stat.describe(firstValue), knobName);
            }
            return translateToLocalFormatted(
                "gt.spec.times_per_unit",
                stat.describe(base),
                NumberFormatUtil.formatNumber(factor),
                knobName);
        }
    }

    /**
     * The value is {@code perTier} times the voltage tier of the energy hatches.
     *
     * <pre>
     *     8 Parallels per Voltage Tier
     *     6 Parallels per Solenoid Coil Tier, per Voltage Tier
     * </pre>
     */
    record PerVoltageTier(StatShape perTier) implements StatShape {

        @Override
        public String describe() {
            if (perTier instanceof Fixed fixed) {
                return translateToLocalFormatted("gt.spec.per_voltage_tier", fixed.describe());
            }
            return translateToLocalFormatted("gt.spec.times_voltage_tier", perTier.describe());
        }
    }

    /**
     * <pre>
     * 512 to 1,024 Parallels, by Structure Height
     * </pre>
     */
    record Range(Stat stat, double min, double max, List<Knob<?>> knobs) implements StatShape {

        public Range {
            knobs = List.copyOf(knobs);
        }

        @Override
        public String describe() {
            final List<String> knobNames = new ArrayList<>();
            for (Knob<?> knob : knobs) knobNames.add(readKnobName(knob));
            return translateToLocalFormatted(
                "gt.spec.by_knobs",
                stat.describeRange(min, max),
                String.join(", ", knobNames));
        }
    }

    /**
     * The value follows {@code middle} between the plateaus. The value of a continuous plateau is the value of
     * {@code middle} at the edge of the plateau.
     *
     * <pre>
     *     100% Speed per Input EU/t Tier above HV, at least 100%, up to 500%
     *     100% EU Usage, -10% EU Usage per Heating Coil Tier, down to 50%
     *     1 Seed Slots, doubled for each higher Input EU/t Tier from EV, 0 below
     * </pre>
     */
    record Clamped(Stat stat, StatShape middle, Knob<?> knob, @Nullable Plateau low, @Nullable Plateau high)
        implements StatShape {

        @Override
        public String describe() {
            final boolean rises = middle instanceof Linear linear ? linear.step() > 0
                : middle instanceof Geometric geometric && geometric.factor() > 1;
            String text = middle.describe();
            if (low != null) {
                final String lowValue = stat.formatValue()
                    .apply(low.value());
                text = low.isContinuous()
                    ? translateToLocalFormatted(rises ? "gt.spec.at_least" : "gt.spec.at_most", text, lowValue)
                    : translateToLocalFormatted(
                        "gt.spec.from_position",
                        text,
                        readPositionName(knob, low.edgePosition()),
                        lowValue);
            }
            if (high != null) {
                final String highValue = stat.formatValue()
                    .apply(high.value());
                text = high.isContinuous()
                    ? translateToLocalFormatted(rises ? "gt.spec.up_to" : "gt.spec.down_to", text, highValue)
                    : translateToLocalFormatted(
                        "gt.spec.then_from_position",
                        text,
                        highValue,
                        readPositionName(knob, high.edgePosition()));
            }
            return text;
        }
    }

    /**
     * {@code edgePosition} is the first middle position after a low plateau, and the first position of a high plateau.
     */
    record Plateau(double value, double edgePosition, boolean isContinuous) {}

    @SuppressWarnings("unchecked")
    private static String readPositionName(Knob<?> knob, double position) {
        final int whole = (int) Math.rint(position);
        if (knob == Knobs.ENERGY_HATCH || knob == Knobs.INPUT_EU_TIER)
            return whole < VN.length ? VN[whole] : NumberFormatUtil.formatNumber(whole);
        final Knob<Object> anyKnob = (Knob<Object>) knob;
        if (knob.values()
            .get(0) instanceof Integer) return anyKnob.label(whole);
        return anyKnob.label(
            knob.values()
                .get(whole));
    }

    private static String readKnobName(Knob<?> knob) {
        if (knob == Knobs.ENERGY_HATCH) return translateToLocal("gt.spec.voltage_tier");
        return translateToLocal(knob.nameKey);
    }
}
