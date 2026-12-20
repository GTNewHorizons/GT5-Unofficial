package gregtech.api.logic.knob;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import org.apache.commons.lang3.tuple.Pair;

import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ITierConverter;
import com.gtnewhorizon.structurelib.structure.StructureUtility;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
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
    @Nullable
    private final StructureElementFactory<T> elementFactory;
    private final ValueLimit<T> limit;

    private Knob(String id, List<T> values, Function<T, String> label) {
        this(id, values, label, KnobSource.NONE, null, new LastValue<>());
    }

    private Knob(String id, List<T> values, Function<T, String> label, KnobSource<? super T> source,
        @Nullable StructureElementFactory<T> elementFactory, ValueLimit<T> limit) {
        this.id = id;
        this.nameKey = "gt.knob." + id.replace(':', '.');
        this.values = values;
        this.label = label;
        this.source = source;
        this.elementFactory = elementFactory;
        this.limit = limit;
    }

    public static Knob<Integer> ofInt(String id, int min, int max) {
        return ofInt(id, min, max, String::valueOf);
    }

    public static Knob<Integer> ofInt(String id, int min, int max, Function<Integer, String> label) {
        return new Knob<>(id, new IntRange(min, max), label);
    }

    public static Knob<Boolean> ofBoolean(String id) {
        return new Knob<>(id, List.of(false, true), String::valueOf);
    }

    public static <T> Knob<T> ofValues(String id, Supplier<List<T>> reader, Function<T, String> label) {
        return ofValues(id, new LazyList<>(reader), label);
    }

    public static <T> Knob<T> ofValues(String id, List<T> values, Function<T, String> label) {
        return new Knob<>(id, values, label);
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
        return new Knob<>(id, values.subList(from, to + 1), label, source, elementFactory, limit);
    }

    public KnobSource<? super T> source() {
        return source;
    }

    public Knob<T> inStructure(IStructureChannels channel, Function<T, ItemStack> block) {
        // range() copies the source, so a narrowed knob has the channel values of this list
        return withSource(new StructureSource<>(channel, block, value -> values.indexOf(value) + 1));
    }

    public Knob<T> inStructure(IStructureChannels channel) {
        return inStructure(channel, value -> null);
    }

    public Knob<T> inStructureSize(IStructureChannels channel, ToIntFunction<T> channelValue) {
        return withSource(new StructureSource<T>(channel, value -> null, channelValue));
    }

    public Knob<T> inItem(String placeKey, Function<T, ItemStack> item) {
        return withSource(new ItemSource<>(placeKey, item));
    }

    public Knob<T> countOf(Knob<?> counted) {
        return withSource(new CountSource<>(counted));
    }

    private Knob<T> withSource(KnobSource<? super T> newSource) {
        return new Knob<>(id, values, label, newSource, elementFactory, limit);
    }

    public Knob<T> withElement(StructureElementFactory<T> factory) {
        return new Knob<>(id, values, label, source, factory, limit);
    }

    public <U> Knob<T> upTo(Knob<U> by, Function<U, T> maxValue) {
        return new Knob<>(id, values, label, source, elementFactory, new LimitByKnob<>(by, maxValue));
    }

    public T maxValue(KnobValues others) {
        return limit.computeMax(values, others);
    }

    public T maxValue(MTEMultiBlockBase machine) {
        return limit.computeMax(values, machine);
    }

    /**
     * Returns the structure element of the block of this knob. The element is in the structure channel of the knob, and
     * writes the value of the block to the knob state of the machine. The element of a knob without
     * {@link #withElement} accepts the blocks of the knob values and no other block.
     *
     * @throws IllegalStateException when the knob doesn't have a structure channel
     */
    public <M extends MTEMultiBlockBase> IStructureElement<M> element() {
        if (!(source instanceof StructureSource<?>structure)) {
            throw new IllegalStateException("knob " + id + " doesn't have a structure channel");
        }
        final BiConsumer<M, T> setter = (machine, value) -> machine.setKnob(this, value);
        final Function<M, T> getter = machine -> machine.getKnob(this);
        // the blocks of other mods don't exist when a machine class builds the structure definition
        final IStructureElement<M> element = StructureUtility.lazy(
            () -> elementFactory == null ? createBlockElement(setter, getter)
                : elementFactory.createElement(setter, getter));
        return structure.channel()
            .use(element);
    }

    private <M extends MTEMultiBlockBase> IStructureElement<M> createBlockElement(BiConsumer<M, T> setter,
        Function<M, T> getter) {
        final List<Pair<Block, Integer>> blocks = new ArrayList<>();
        for (T value : values) {
            final ItemStack block = source.item(value);
            blocks.add(Pair.of(Block.getBlockFromItem(block.getItem()), block.getItemDamage()));
        }

        // the hint of channel value n is the block of the value at index n - 1
        final ITierConverter<T> valueOfBlock = (block, meta) -> {
            final int index = blocks.indexOf(Pair.of(block, meta));
            return index < 0 ? null : values.get(index);
        };
        return StructureUtility.ofBlocksTiered(valueOfBlock, blocks, null, setter, getter);
    }

    /** The values of the knob stop at the value that {@link #computeMax} returns. */
    private interface ValueLimit<T> {

        T computeMax(List<T> values, KnobValues others);

        T computeMax(List<T> values, MTEMultiBlockBase machine);
    }

    private record LastValue<T> () implements ValueLimit<T> {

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
