package gregtech.api.logic.spec;

import static gregtech.api.enums.GTValues.VN;
import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import java.util.function.ToDoubleBiFunction;

import javax.annotation.Nullable;

import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;

import gregtech.api.logic.MachineMode;
import gregtech.api.logic.knob.EnergyHatch;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.GTUtility;

/**
 * The tooltip line of a lambda has the shape of the values that {@code Survey} gets from runs of the lambda on the
 * registered machine. {@code Survey} runs the lambda at each value of one knob, once with the other knobs at the first
 * value and once with the other knobs at the last value. A shape fits when each value equals one function of the knob.
 * The energy hatch and the energy hatch count are one knob, and the voltage tier of the hatches is the position of that
 * knob.
 *
 * <pre>
 *     8 Parallels
 *     4 Parallels per Voltage Tier
 *     16 Parallels, +8 Parallels per Coke Oven Width
 *     80% EU Usage, x0.9 per Heating Coil
 *     75% EU Usage, or 110% EU Usage when Overheated
 *     0 to 1,080 Parallels, by Energy Hatch, Solenoid Coil
 * </pre>
 */
public final class Survey {

    // a shown value of a double computation is off by rounding from a value of a shape
    private static final double TOLERANCE = 1e-6;

    private final MTEMultiBlockBase machine;
    private final MachineSpec<?> spec;
    @Nullable
    private Samples samples;

    Survey(MTEMultiBlockBase machine, MachineSpec<?> spec) {
        this.machine = machine;
        this.spec = spec;
    }

    public String describeStat(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value) {
        if (samples == null) samples = createSamples(spec.listSampledKnobs(), null);

        return describeSamples(stat, value, samples, true);
    }

    private String describeSamples(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value,
        Samples knobSamples, boolean canFactorVoltageTier) {
        final List<Series> changingSeries = new ArrayList<>();
        for (KnobSamples samplesOfKnob : knobSamples.byKnob()) {
            final Series series = measureSeries(stat, value, samplesOfKnob);
            if (series.changes()) changingSeries.add(series);
        }
        if (changingSeries.isEmpty()) return stat.describeShown(measureShown(stat, value, knobSamples.firstValues()));
        if (changingSeries.size() == 1) {
            final String line = describeShape(stat, changingSeries.get(0));
            if (line != null) return line;
        }
        if (canFactorVoltageTier) {
            final String line = describePerVoltageTier(stat, value, changingSeries);
            if (line != null) return line;
        }

        return describeRange(stat, value, knobSamples, changingSeries);
    }

    /**
     * Describes the value divided by the voltage tier, when the quotient doesn't change with the energy knobs. Returns
     * {@code null} otherwise.
     *
     * <pre>
     *     6 Parallels per Solenoid Coil Tier, per Voltage Tier
     * </pre>
     */
    @Nullable
    private String describePerVoltageTier(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value,
        List<Series> changingSeries) {
        final Series energySeries = changingSeries.stream()
            .filter(series -> series.knob() == Knobs.ENERGY_HATCH)
            .findFirst()
            .orElse(null);
        if (energySeries == null) return null;

        final List<Point> pointsPerTier = new ArrayList<>();
        for (Point point : energySeries.points()) {
            if (point.position() > 0) {
                pointsPerTier.add(new Point(point.group(), point.position(), point.shown() / point.position()));
            }
        }
        if (new Series(Knobs.ENERGY_HATCH, pointsPerTier).changes()) return null;

        final ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> valuePerTier = (sampleMachine, knobs) -> stat
            .shownValue()
            .applyAsDouble(
                stat.shownValue()
                    .applyAsDouble(value.applyAsDouble(sampleMachine, knobs))
                    / GTUtility.getTier(knobs.maxInputVoltage()));
        final List<Knob<?>> otherKnobs = new ArrayList<>(spec.listSampledKnobs());
        otherKnobs.removeAll(List.of(Knobs.ENERGY_HATCH, Knobs.ENERGY_HATCH_COUNT));
        final KnobValues baseValues = findValuesAboveUlv();
        if (baseValues == null) return null;

        final String linePerTier = describeSamples(stat, valuePerTier, createSamples(otherKnobs, baseValues), false);
        return translateToLocalFormatted("gt.spec.times_voltage_tier", linePerTier);
    }

    /** Returns the first values with an energy hatch above ULV, so a division by the voltage tier is defined. */
    @Nullable
    private KnobValues findValuesAboveUlv() {
        for (EnergyHatch hatch : Knobs.ENERGY_HATCH.values()) {
            final KnobValues knobs = samples.firstValues()
                .with(Knobs.ENERGY_HATCH, hatch);
            if (GTUtility.getTier(knobs.maxInputVoltage()) > 0) return knobs;
        }
        return null;
    }

    private double measureShown(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value, KnobValues knobs) {
        return stat.shownValue()
            .applyAsDouble(value.applyAsDouble(machine, knobs));
    }

    private Series measureSeries(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value,
        KnobSamples knobSamples) {
        final List<Point> points = new ArrayList<>();
        for (int group = 0; group < knobSamples.groups()
            .size(); group++) {
            for (KnobValues knobs : knobSamples.groups()
                .get(group)) {
                points.add(new Point(group, readPosition(knobSamples.knob(), knobs), measureShown(stat, value, knobs)));
            }
        }
        return new Series(knobSamples.knob(), points);
    }

    private static double readPosition(Knob<?> knob, KnobValues knobs) {
        if (knob == Knobs.ENERGY_HATCH) return GTUtility.getTier(knobs.maxInputVoltage());
        if (knobs.get(knob) instanceof Integer number) return number;
        return knobs.index(knob);
    }

    /** Returns {@code null} when the values don't fit a shape. */
    @Nullable
    private static String describeShape(Stat stat, Series series) {
        final Object firstValue = series.knob()
            .values()
            .get(0);
        if (firstValue instanceof MachineMode) return null;

        final String knobName = readKnobName(series.knob());
        Point first = series.points()
            .get(0);
        Point last = first;
        for (Point point : series.points()) {
            if (point.position() < first.position()) first = point;
            if (point.position() > last.position()) last = point;
        }
        final double firstPosition = first.position();
        final double firstShown = first.shown();
        final double lastShown = last.shown();
        final double span = last.position() - firstPosition;
        if (span == 0) return null;
        if (firstValue instanceof Boolean) {
            if (!series.fits(position -> position == firstPosition ? firstShown : lastShown)) return null;
            return translateToLocalFormatted(
                "gt.spec.or_when",
                stat.describeShown(firstShown),
                stat.describeShown(lastShown),
                knobName);
        }

        final double step = (lastShown - firstShown) / span;
        if (series.fits(position -> firstShown + step * (position - firstPosition))) {
            return describeLinear(stat, series.knob(), first, step);
        }
        if (firstShown <= 0 || lastShown <= 0) return null;

        final double factor = Math.pow(lastShown / firstShown, 1 / span);
        if (!series.fits(position -> firstShown * Math.pow(factor, position - firstPosition))) return null;
        if (isClose(factor, 2)) {
            return translateToLocalFormatted("gt.spec.doubling_per_tier", stat.describeShown(firstShown), knobName);
        }
        return translateToLocalFormatted(
            "gt.spec.times_per_unit",
            stat.describeShown(firstShown),
            NumberFormatUtil.formatNumber(factor),
            knobName);
    }

    private static String readKnobName(Knob<?> knob) {
        if (knob == Knobs.ENERGY_HATCH) return translateToLocal("gt.spec.voltage_tier");
        return translateToLocal(knob.nameKey);
    }

    private static String describeLinear(Stat stat, Knob<?> knob, Point first, double step) {
        final String knobName = readKnobName(knob);
        final double shownAtZero = first.shown() - step * first.position();
        if (isClose(shownAtZero, 0)) {
            return translateToLocalFormatted("gt.spec.per_knob", stat.describeShown(step), knobName);
        }

        final double zeroTier = -shownAtZero / step;
        final boolean isWholeTier = isClose(zeroTier, Math.rint(zeroTier)) && zeroTier > 0 && zeroTier < VN.length;
        if (knob == Knobs.ENERGY_HATCH && isWholeTier) {
            return translateToLocalFormatted(
                "gt.spec.per_voltage_tier_above",
                stat.describeShown(step),
                VN[(int) Math.rint(zeroTier)]);
        }

        final String change = step > 0
            ? translateToLocalFormatted("gt.spec.per_unit", stat.describeShown(step), knobName)
            : translateToLocalFormatted("gt.spec.per_knob", stat.describeShown(step), knobName);
        return translateToLocalFormatted("gt.spec.base_and_change", stat.describeShown(first.shown()), change);
    }

    /** The range has the samples of each changing knob, and the sample with each knob at the last value. */
    private String describeRange(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value,
        Samples knobSamples, List<Series> changingSeries) {
        double minShown = measureShown(stat, value, knobSamples.lastValues());
        double maxShown = minShown;
        final List<String> knobNames = new ArrayList<>();
        for (Series series : changingSeries) {
            for (Point point : series.points()) {
                minShown = Math.min(minShown, point.shown());
                maxShown = Math.max(maxShown, point.shown());
            }
            knobNames.add(translateToLocal(series.knob().nameKey));
        }
        return translateToLocalFormatted(
            "gt.spec.by_knobs",
            stat.describeShownRange(minShown, maxShown),
            String.join(", ", knobNames));
    }

    private static boolean isClose(double first, double second) {
        return Math.abs(first - second) <= TOLERANCE * Math.max(1, Math.max(Math.abs(first), Math.abs(second)));
    }

    /**
     * {@code baseValues} has the values of the knobs outside {@code sampledKnobs}, and is {@code null} when
     * {@code sampledKnobs} has each knob of the spec.
     */
    private static Samples createSamples(List<Knob<?>> sampledKnobs, @Nullable KnobValues baseValues) {
        KnobValues firstValues = baseValues == null ? new KnobValues() : baseValues;
        KnobValues lastValues = firstValues;
        for (Knob<?> knob : sampledKnobs) {
            firstValues = withValueAt(firstValues, knob, 0);
            lastValues = withValueAt(
                lastValues,
                knob,
                knob.values()
                    .size() - 1);
        }

        final List<KnobSamples> byKnob = new ArrayList<>();
        final List<List<KnobValues>> energyGroups = new ArrayList<>();
        for (Knob<?> knob : sampledKnobs) {
            final List<List<KnobValues>> groups = List
                .of(sampleValues(firstValues, knob), sampleValues(lastValues, knob));
            if (knob == Knobs.ENERGY_HATCH || knob == Knobs.ENERGY_HATCH_COUNT) {
                energyGroups.addAll(groups);
            } else {
                byKnob.add(new KnobSamples(knob, groups));
            }
        }
        if (!energyGroups.isEmpty()) byKnob.add(new KnobSamples(Knobs.ENERGY_HATCH, energyGroups));
        return new Samples(firstValues, lastValues, byKnob);
    }

    private static <T> KnobValues withValueAt(KnobValues knobs, Knob<T> knob, int index) {
        return knobs.with(
            knob,
            knob.values()
                .get(index));
    }

    /** Returns the first value of {@code knob}, and up to 64 later values that are spaced evenly. */
    private static <T> List<KnobValues> sampleValues(KnobValues otherValues, Knob<T> knob) {
        final int maxSamples = 64;
        final List<T> values = knob.values();
        final int lastIndex = values.size() - 1;
        final int sampleCount = Math.min(lastIndex, maxSamples);

        final List<KnobValues> samples = new ArrayList<>();
        samples.add(otherValues.with(knob, values.get(0)));
        for (int sample = 1; sample <= sampleCount; sample++) {
            // an int product overflows on a knob up to `Integer.MAX_VALUE`
            final int index = (int) ((long) sample * lastIndex / sampleCount);
            samples.add(otherValues.with(knob, values.get(index)));
        }
        return samples;
    }

    private record Samples(KnobValues firstValues, KnobValues lastValues, List<KnobSamples> byKnob) {}

    /** The knob changes in each group, and the other knobs stay at one set of values. */
    private record KnobSamples(Knob<?> knob, List<List<KnobValues>> groups) {}

    private record Point(int group, double position, double shown) {}

    private record Series(Knob<?> knob, List<Point> points) {

        /** A change between two groups comes from the other knobs, so only a change inside a group counts. */
        boolean changes() {
            Point groupStart = points.get(0);
            for (Point point : points) {
                if (point.group() != groupStart.group()) groupStart = point;
                if (!isClose(point.shown(), groupStart.shown())) return true;
            }
            return false;
        }

        boolean fits(DoubleUnaryOperator shape) {
            for (Point point : points) {
                if (!isClose(point.shown(), shape.applyAsDouble(point.position()))) return false;
            }
            return true;
        }
    }
}
