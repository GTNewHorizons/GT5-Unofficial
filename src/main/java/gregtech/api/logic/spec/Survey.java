package gregtech.api.logic.spec;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.DoubleUnaryOperator;
import java.util.function.ToDoubleBiFunction;

import javax.annotation.Nullable;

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

    public StatShape measureStat(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value) {
        if (samples == null) samples = createSamples(spec.listSampledKnobs(), null);

        return measureSamples(stat, value, samples, true);
    }

    private StatShape measureSamples(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value,
        Samples knobSamples, boolean canFactorVoltageTier) {
        final List<Series> changingSeries = new ArrayList<>();
        for (KnobSamples samplesOfKnob : knobSamples.byKnob()) {
            final Series series = measureSeries(value, samplesOfKnob);
            if (series.changes()) changingSeries.add(series);
        }
        if (changingSeries.isEmpty()) {
            return new StatShape.Fixed(stat, value.applyAsDouble(machine, knobSamples.firstValues()));
        }
        if (changingSeries.size() == 1) {
            final StatShape shape = fitSeries(stat, changingSeries.get(0));
            if (shape != null) return shape;
        }
        if (canFactorVoltageTier) {
            final StatShape shape = fitPerVoltageTier(stat, value, changingSeries);
            if (shape != null) return shape;
        }

        return measureRange(stat, value, knobSamples, changingSeries);
    }

    /** Returns {@code null} when the value divided by the voltage tier changes with the energy knobs. */
    @Nullable
    private StatShape fitPerVoltageTier(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value,
        List<Series> changingSeries) {
        final Series energySeries = changingSeries.stream()
            .filter(series -> series.knob() == Knobs.ENERGY_HATCH)
            .findFirst()
            .orElse(null);
        if (energySeries == null) return null;

        final List<Point> pointsPerTier = new ArrayList<>();
        for (Point point : energySeries.points()) {
            if (point.position() > 0) {
                pointsPerTier.add(
                    new Point(point.group(), point.position(), point.inputEuTier(), point.shown() / point.position()));
            }
        }
        if (new Series(Knobs.ENERGY_HATCH, pointsPerTier).changes()) return null;

        final ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> valuePerTier = (sampleMachine,
            knobs) -> value.applyAsDouble(sampleMachine, knobs) / GTUtility.getTier(knobs.maxInputVoltage());
        final List<Knob<?>> otherKnobs = new ArrayList<>(spec.listSampledKnobs());
        otherKnobs.removeAll(List.of(Knobs.ENERGY_HATCH, Knobs.ENERGY_HATCH_COUNT));
        final KnobValues baseValues = findValuesAboveUlv();
        if (baseValues == null) return null;

        return new StatShape.PerVoltageTier(
            measureSamples(stat, valuePerTier, createSamples(otherKnobs, baseValues), false));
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

    private Series measureSeries(ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value, KnobSamples knobSamples) {
        final List<Point> points = new ArrayList<>();
        for (int group = 0; group < knobSamples.groups()
            .size(); group++) {
            for (KnobValues knobs : knobSamples.groups()
                .get(group)) {
                final double position = readPosition(knobSamples.knob(), knobs);
                final double inputEuTier = knobSamples.knob() == Knobs.ENERGY_HATCH ? knobs.inputEuTier() : position;
                points.add(new Point(group, position, inputEuTier, value.applyAsDouble(machine, knobs)));
            }
        }
        return new Series(knobSamples.knob(), points);
    }

    private static double readPosition(Knob<?> knob, KnobValues knobs) {
        if (knob == Knobs.ENERGY_HATCH) return GTUtility.getTier(knobs.maxInputVoltage());
        if (knobs.get(knob) instanceof Integer number) return number;
        return knobs.index(knob);
    }

    /**
     * Fits the values of the energy knobs by the voltage tier of the hatches first, and then by the tier of the total
     * input EU/t.
     */
    @Nullable
    private static StatShape fitSeries(Stat stat, Series series) {
        final List<Series> axes = series.knob() == Knobs.ENERGY_HATCH ? List.of(series, series.atInputEuTiers())
            : List.of(series);
        for (Series axis : axes) {
            final StatShape shape = fitShape(stat, axis);
            if (shape != null) return shape;
        }
        for (Series axis : axes) {
            final StatShape shape = fitClamped(stat, axis);
            if (shape != null) return shape;
        }
        return null;
    }

    /** Returns {@code null} when the values don't fit a shape. */
    @Nullable
    @SuppressWarnings("unchecked")
    private static StatShape fitShape(Stat stat, Series series) {
        final Object firstValue = series.knob()
            .values()
            .get(0);
        if (firstValue instanceof MachineMode) return null;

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
            return new StatShape.Toggle(stat, (Knob<Boolean>) series.knob(), firstShown, lastShown);
        }

        final Object firstSampled;
        if (series.knob() == Knobs.ENERGY_HATCH) firstSampled = null;
        else if (firstValue instanceof Integer) firstSampled = (int) firstPosition;
        else firstSampled = series.knob()
            .values()
            .get((int) firstPosition);
        final boolean isNamed = firstSampled != null && !String.valueOf(firstSampled)
            .equals(((Knob<Object>) series.knob()).label(firstSampled));
        final double stepsToFirst = isNamed ? 1 : firstPosition;

        final double step = (lastShown - firstShown) / span;
        if (series.fits(position -> firstShown + step * (position - firstPosition))) {
            return new StatShape.Linear(stat, series.knob(), firstShown - step * stepsToFirst, step);
        }
        if (firstShown <= 0 || lastShown <= 0) return null;

        final double factor = Math.pow(lastShown / firstShown, 1 / span);
        if (!series.fits(position -> firstShown * Math.pow(factor, position - firstPosition))) return null;
        final double base = isNamed ? firstShown / factor : firstShown;
        return new StatShape.Geometric(stat, series.knob(), firstShown, base, factor);
    }

    /**
     * Fits the values between a plateau at the first positions and a plateau at the last positions. The edge of a
     * plateau is part of the middle values when the middle shape continues into the plateau. Returns {@code null} when
     * the values don't have a plateau, or the middle values don't fit a shape.
     */
    @Nullable
    private static StatShape fitClamped(Stat stat, Series series) {
        final SortedMap<Double, Double> valueAt = new TreeMap<>();
        for (Point point : series.points()) {
            final Double knownValue = valueAt.putIfAbsent(point.position(), point.shown());
            if (knownValue != null && !isClose(knownValue, point.shown())) return null;
        }
        final List<Double> positions = new ArrayList<>(valueAt.keySet());
        final int lastIndex = positions.size() - 1;
        final double lowValue = valueAt.get(positions.get(0));
        final double highValue = valueAt.get(positions.get(lastIndex));

        int lowEnd = 0;
        while (lowEnd < lastIndex && isClose(valueAt.get(positions.get(lowEnd + 1)), lowValue)) lowEnd++;
        int highStart = lastIndex;
        while (highStart > lowEnd && isClose(valueAt.get(positions.get(highStart - 1)), highValue)) highStart--;
        final boolean hasLow = lowEnd > 0;
        final boolean hasHigh = highStart < lastIndex;
        if (!(hasLow || hasHigh)) return null;

        for (int lowSkip = 0; lowSkip <= (hasLow ? 1 : 0); lowSkip++) {
            for (int highSkip = 0; highSkip <= (hasHigh ? 1 : 0); highSkip++) {
                final int from = lowEnd + lowSkip;
                final int to = highStart - highSkip;
                if (to - from < 2) continue;

                final StatShape middle = fitShape(stat, series.between(positions.get(from), positions.get(to)));
                if (!(middle instanceof StatShape.Linear || middle instanceof StatShape.Geometric)) continue;
                final StatShape.Plateau low = hasLow
                    ? new StatShape.Plateau(lowValue, positions.get(lowEnd + 1), lowSkip == 0)
                    : null;
                final StatShape.Plateau high = hasHigh
                    ? new StatShape.Plateau(highValue, positions.get(highStart), highSkip == 0)
                    : null;
                return new StatShape.Clamped(stat, middle, series.knob(), low, high);
            }
        }
        return null;
    }

    /** The range has the samples of each changing knob, and the sample with each knob at the last value. */
    private StatShape measureRange(Stat stat, ToDoubleBiFunction<MTEMultiBlockBase, KnobValues> value,
        Samples knobSamples, List<Series> changingSeries) {
        double minShown = value.applyAsDouble(machine, knobSamples.lastValues());
        double maxShown = minShown;
        final List<Knob<?>> knobs = new ArrayList<>();
        for (Series series : changingSeries) {
            for (Point point : series.points()) {
                minShown = Math.min(minShown, point.shown());
                maxShown = Math.max(maxShown, point.shown());
            }
            knobs.add(series.knob());
        }
        return new StatShape.Range(stat, minShown, maxShown, knobs);
    }

    static boolean isClose(double first, double second) {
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

    static <T> KnobValues withValueAt(KnobValues knobs, Knob<T> knob, int index) {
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

    /** {@code inputEuTier} is the position of a point of the energy knobs by {@link KnobValues#inputEuTier}. */
    private record Point(int group, double position, double inputEuTier, double shown) {}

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

        Series atInputEuTiers() {
            final List<Point> pointsByTier = new ArrayList<>();
            for (Point point : points) {
                pointsByTier.add(new Point(point.group(), point.inputEuTier(), point.inputEuTier(), point.shown()));
            }
            return new Series(Knobs.INPUT_EU_TIER, pointsByTier);
        }

        Series between(double firstPosition, double lastPosition) {
            final List<Point> pointsBetween = new ArrayList<>();
            for (Point point : points) {
                if (point.position() >= firstPosition && point.position() <= lastPosition) pointsBetween.add(point);
            }
            return new Series(knob, pointsBetween);
        }

        boolean fits(DoubleUnaryOperator shape) {
            for (Point point : points) {
                if (!isClose(point.shown(), shape.applyAsDouble(point.position()))) return false;
            }
            return true;
        }
    }
}
