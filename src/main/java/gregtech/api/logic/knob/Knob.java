package gregtech.api.logic.knob;

import java.util.AbstractList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

import net.minecraft.item.ItemStack;

import gregtech.api.structure.IStructureChannels;

/**
 * A setting that changes the numbers of a machine, such as the coil or the height, and the values of the setting.
 * PlanNH and NEI show one slider per knob, so the values are a finite list, lowest first.
 */
public final class Knob<T> {

    /**
     * Namespaced, such as {@code gregtech:coil}. {@link KnobValues#get} returns one value for each id, so a knob and a
     * copy from {@link #range} read the same value.
     */
    public final String id;
    public final String nameKey;
    private final List<T> values;
    private final Function<T, String> label;
    private final KnobSource<? super T> source;

    private Knob(String id, List<T> values, Function<T, String> label, KnobSource<? super T> source) {
        this.id = id;
        this.nameKey = "gt.knob." + id.replace(':', '.');
        this.values = values;
        this.label = label;
        this.source = source;
    }

    public static Knob<Integer> ofInt(String id, int min, int max) {
        return ofInt(id, min, max, String::valueOf);
    }

    public static Knob<Integer> ofInt(String id, int min, int max, Function<Integer, String> label) {
        return new Knob<>(id, new IntRange(min, max), label, KnobSource.NONE);
    }

    public static Knob<Boolean> ofBoolean(String id) {
        return new Knob<>(id, List.of(false, true), String::valueOf, KnobSource.NONE);
    }

    public static <T> Knob<T> ofValues(String id, Supplier<List<T>> reader, Function<T, String> label) {
        return ofValues(id, new LazyList<>(reader), label);
    }

    public static <T> Knob<T> ofValues(String id, List<T> values, Function<T, String> label) {
        return new Knob<>(id, values, label, KnobSource.NONE);
    }

    public List<T> values() {
        return values;
    }

    public String label(T value) {
        return label.apply(value);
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
        return new Knob<>(id, values.subList(from, to + 1), label, source);
    }

    public KnobSource<? super T> source() {
        return source;
    }

    public Knob<T> inStructure(IStructureChannels channel, Function<T, ItemStack> block) {
        // range() copies the source, so a narrowed knob has the channel values of this list
        return new Knob<>(id, values, label, new StructureSource<>(channel, block, value -> values.indexOf(value) + 1));
    }

    public Knob<T> inStructure(IStructureChannels channel) {
        return inStructure(channel, value -> null);
    }

    public Knob<T> inStructureSize(IStructureChannels channel, ToIntFunction<T> channelValue) {
        return new Knob<>(id, values, label, new StructureSource<T>(channel, value -> null, channelValue));
    }

    public Knob<T> inItem(String placeKey, Function<T, ItemStack> item) {
        return new Knob<>(id, values, label, new ItemSource<>(placeKey, item));
    }

    public Knob<T> countOf(Knob<?> counted) {
        return new Knob<>(id, values, label, new CountSource<>(counted));
    }

    /** Computes each integer from {@code min} in place of storing the integers. */
    private static final class IntRange extends AbstractList<Integer> {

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
