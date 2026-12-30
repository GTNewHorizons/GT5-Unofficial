package gregtech.api.logic.knob;

import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.item.ItemStack;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/**
 * A setting that changes the numbers of a machine, such as the coil or the height. The values are a finite list, lowest
 * first, because PlanNH and NEI show one slider per knob.
 */
public sealed class Knob<T> permits StructureKnob {

    /**
     * Namespaced, such as {@code gregtech:coil}. {@link KnobValues#get} returns one value for each id, so a knob and a
     * copy from {@link #range} read the same value.
     */
    public final String id;
    public final String nameKey;
    private final List<T> values;
    private final Function<T, String> label;
    private final KnobSource<? super T> source;
    private final ValueLimit<T> limit;

    Knob(String id, List<T> values, Function<T, String> label, KnobSource<? super T> source, ValueLimit<T> limit) {
        this.id = id;
        this.nameKey = "gt.knob." + id.replace(':', '.');
        this.values = values;
        this.label = label;
        this.source = source;
        this.limit = limit;
    }

    public static Knob<Integer> ofInt(String id, int min, int max) {
        return ofInt(id, min, max, String::valueOf);
    }

    public static Knob<Integer> ofInt(String id, int min, int max, Function<Integer, String> label) {
        return new Knob<>(id, new IntRange(min, max), label, KnobSource.NONE, new LastValue<>());
    }

    public static Knob<Boolean> ofBoolean(String id) {
        return new Knob<>(id, List.of(false, true), String::valueOf, KnobSource.NONE, new LastValue<>());
    }

    public static <T> Knob<T> ofValues(String id, Supplier<List<T>> reader, Function<T, String> label) {
        return ofValues(id, new LazyList<>(reader), label);
    }

    public static <T> Knob<T> ofValues(String id, List<T> values, Function<T, String> label) {
        return new Knob<>(id, values, label, KnobSource.NONE, new LastValue<>());
    }

    /** The first value, {@code null}, is the value of an empty slot. */
    public static <T> Knob<T> ofValuesOrNone(String id, Supplier<List<T>> reader, Function<T, String> label) {
        final Supplier<List<T>> readerWithNone = () -> {
            final List<T> values = new ArrayList<>();
            values.add(null);
            values.addAll(reader.get());
            return values;
        };
        return ofValues(
            id,
            readerWithNone,
            value -> value == null ? translateToLocal("gt.knob.none") : label.apply(value));
    }

    public boolean hasNone() {
        return values.get(0) == null;
    }

    public List<T> values() {
        return values;
    }

    public String label(T value) {
        return label.apply(value);
    }

    public String labelAt(int index) {
        return label.apply(values.get(index));
    }

    Function<T, String> label() {
        return label;
    }

    ValueLimit<T> limit() {
        return limit;
    }

    /**
     * Returns a copy with the same id and the values from {@code min} to {@code max}.
     *
     * @throws IllegalArgumentException when {@code min} or {@code max} isn't a value of the knob, or {@code max} is
     *                                  below {@code min}
     */
    public Knob<T> range(T min, T max) {
        final int from = values.indexOf(min);
        final int to = values.indexOf(max);
        if (from < 0 || to < from) {
            throw new IllegalArgumentException("knob " + id + " has no range from " + min + " to " + max);
        }
        return copy(values.subList(from, to + 1), limit);
    }

    public Knob<T> withValues(Supplier<List<T>> reader) {
        return copy(new LazyList<>(reader), limit);
    }

    public <U> Knob<T> upTo(Knob<U> by, Function<U, T> maxValue) {
        return copy(values, new LimitByKnob<>(by, maxValue));
    }

    Knob<T> copy(List<T> newValues, ValueLimit<T> newLimit) {
        return new Knob<>(id, newValues, label, source, newLimit);
    }

    public KnobSource<? super T> source() {
        return source;
    }

    public Knob<T> inItem(String placeKey, Function<T, ItemStack> item) {
        return new Knob<>(id, values, label, new ItemSource<>(placeKey, item), limit);
    }

    public Knob<T> countOf(Knob<?> counted) {
        return new Knob<>(id, values, label, new CountSource<>(counted), limit);
    }

    public T maxValue(KnobValues others) {
        return limit.computeMax(values, others);
    }

    public T maxValue(MTEMultiBlockBase machine) {
        return limit.computeMax(values, machine);
    }

    /** The values of the knob stop at the value that {@link #computeMax} returns. */
    interface ValueLimit<T> {

        T computeMax(List<T> values, KnobValues others);

        T computeMax(List<T> values, MTEMultiBlockBase machine);
    }

    record LastValue<T> () implements ValueLimit<T> {

        @Override
        public T computeMax(List<T> values, KnobValues others) {
            return values.get(values.size() - 1);
        }

        @Override
        public T computeMax(List<T> values, MTEMultiBlockBase machine) {
            return values.get(values.size() - 1);
        }
    }

    /** {@code getKnob(by)} returns {@code null} before the structure check reads a block of {@code by}. */
    private record LimitByKnob<T, U> (Knob<U> by, Function<U, T> maxValue) implements ValueLimit<T> {

        @Override
        public T computeMax(List<T> values, KnobValues others) {
            return maxValue.apply(others.get(by));
        }

        @Override
        public T computeMax(List<T> values, MTEMultiBlockBase machine) {
            return maxValue.apply(machine.getKnob(by));
        }
    }

    /** Computes each integer from {@code min} in place of storing the integers. */
    static final class IntRange extends AbstractList<Integer> {

        private final int min;
        private final int max;

        IntRange(int min, int max) {
            this.min = min;
            this.max = max;
        }

        @Override
        public Integer get(int index) {
            if (index < 0 || index >= size()) throw new IndexOutOfBoundsException("knob index " + index);
            return min + index;
        }

        @Override
        public int size() {
            return max - min + 1;
        }

        @Override
        public int indexOf(Object value) {
            if (!(value instanceof Integer number) || number < min || number > max) return -1;
            return number - min;
        }

        @Override
        public List<Integer> subList(int fromIndex, int toIndex) {
            return new IntRange(min + fromIndex, min + toIndex - 1);
        }
    }
}
