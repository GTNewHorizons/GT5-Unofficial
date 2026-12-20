package gregtech.api.logic.knob;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import org.apache.commons.lang3.tuple.Pair;

import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ITierConverter;
import com.gtnewhorizon.structurelib.structure.StructureUtility;

import gregtech.api.enums.Mods;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/**
 * The value of a structure knob is a structure block, such as the heating coil, or a structure size, such as the
 * height. The hologram projector and the survival builder read the structure channel of the trigger item in the
 * player's hand, so each knob value has a channel value. Several knobs can share a channel. A copy from {@link #range}
 * has the channel values of the original knob.
 */
public final class StructureKnob<T> extends Knob<T> {

    // StructureLib has one registry of channel descriptions for the game
    private static final Set<String> CHANNELS = new TreeSet<>();
    private final StructureSource<T> structure;

    private StructureKnob(Knob<T> knob, StructureSource<T> structure) {
        super(knob.id, knob.values(), knob.label(), structure, knob.limit());
        this.structure = structure;
    }

    public static StructureKnob<Integer> ofTier(String id, String channel, int min, int max) {
        return create(Knob.ofInt(id, min, max), channel, tier -> tier - min + 1);
    }

    /** Returns a knob that shares the channel of {@code channelOf}, such as the coil tier of one machine. */
    public static StructureKnob<Integer> ofTier(String id, StructureKnob<?> channelOf, int min, int max) {
        return new StructureKnob<>(
            Knob.ofInt(id, min, max),
            new StructureSource<>(channelOf.channel(), tier -> tier - min + 1, value -> null, null));
    }

    public static StructureKnob<Integer> ofSize(String id, String channel, int min, int max) {
        return create(Knob.ofInt(id, min, max), channel, size -> size);
    }

    public static StructureKnob<Boolean> ofSwitch(String id, String channel) {
        return create(Knob.ofBoolean(id), channel, isOn -> isOn ? 1 : 0);
    }

    public static <T> StructureKnob<T> ofValues(String id, String channel, List<T> values, Function<T, String> label) {
        return create(Knob.ofValues(id, values, label), channel, value -> values.indexOf(value) + 1);
    }

    private static <T> StructureKnob<T> create(Knob<T> knob, String channel, ToIntFunction<T> channelValue) {
        CHANNELS.add(channel);
        return new StructureKnob<>(knob, new StructureSource<>(channel, channelValue, value -> null, null));
    }

    /** Registers the lang key {@code channels.gregtech.<channel>} of each channel of the knobs created so far. */
    public static void registerChannelDescriptions() {
        for (String channel : CHANNELS) {
            StructureLibAPI.registerChannelDescription(
                channel,
                Mods.ModIDs.GREG_TECH,
                "channels." + Mods.GregTech.ID + "." + channel);
        }
    }

    @Override
    StructureKnob<T> copy(List<T> newValues, ValueLimit<T> newLimit) {
        return new StructureKnob<>(super.copy(newValues, newLimit), structure);
    }

    @Override
    public StructureKnob<T> range(T min, T max) {
        return (StructureKnob<T>) super.range(min, max);
    }

    @Override
    public <U> StructureKnob<T> upTo(Knob<U> by, Function<U, T> maxValue) {
        return (StructureKnob<T>) super.upTo(by, maxValue);
    }

    public StructureKnob<T> withBlock(Function<T, ItemStack> block) {
        return new StructureKnob<>(this, structure.withBlock(block));
    }

    public StructureKnob<T> withElement(StructureElementFactory<T> factory) {
        return new StructureKnob<>(
            this,
            new StructureSource<>(structure.channel(), structure.channelValue(), structure.block(), factory));
    }

    public StructureKnob<T> withChannelValue(ToIntFunction<T> channelValue) {
        return new StructureKnob<>(
            this,
            new StructureSource<>(structure.channel(), channelValue, structure.block(), structure.elementFactory()));
    }

    public StructureKnob<T> withLabel(Function<T, String> label) {
        return new StructureKnob<>(new Knob<>(id, values(), label, structure, limit()), structure);
    }

    public int channelValue(T value) {
        return structure.channelValue()
            .applyAsInt(value);
    }

    /**
     * Returns the structure element of the block of this knob. The element is in the channel of the knob, and writes
     * the value of the block to the knob state of the machine. The element of a knob without {@link #withElement}
     * rejects a block that {@link #withBlock} doesn't return.
     */
    public <M extends MTEMultiBlockBase> IStructureElement<M> element() {
        final BiConsumer<MTEMultiBlockBase, T> setter = (machine, value) -> machine.setKnob(this, value);
        final Function<MTEMultiBlockBase, T> getter = machine -> machine.getKnob(this);
        final StructureElementFactory<T> factory = structure.elementFactory() == null ? this::createBlockElement
            : structure.elementFactory();
        // the blocks of other mods don't exist when a machine class builds the structure definition
        return castToMachine(use(StructureUtility.lazy(() -> factory.createElement(setter, getter))));
    }

    // the element calls only methods of MTEMultiBlockBase on the machine, so the element accepts any machine class
    @SuppressWarnings("unchecked")
    private static <M extends MTEMultiBlockBase> IStructureElement<M> castToMachine(
        IStructureElement<MTEMultiBlockBase> element) {
        return (IStructureElement<M>) (IStructureElement<?>) element;
    }

    private IStructureElement<MTEMultiBlockBase> createBlockElement(BiConsumer<MTEMultiBlockBase, T> setter,
        Function<MTEMultiBlockBase, T> getter) {
        final List<T> values = values();
        final List<Pair<Block, Integer>> blocks = new ArrayList<>();
        for (T value : values) {
            final ItemStack block = structure.item(value);
            blocks.add(Pair.of(Block.getBlockFromItem(block.getItem()), block.getItemDamage()));
        }

        // the hint of channel value n is the block of the value at index n - 1
        final ITierConverter<T> valueOfBlock = (block, meta) -> {
            final int index = blocks.indexOf(Pair.of(block, meta));
            return index < 0 ? null : values.get(index);
        };
        return StructureUtility.ofBlocksTiered(valueOfBlock, blocks, null, setter, getter);
    }

    public <M> IStructureElement<M> use(IStructureElement<M> element) {
        return StructureUtility.withChannel(channel(), element);
    }

    public String channel() {
        return structure.channel();
    }

    public void registerAsIndicator(ItemStack indicator, int channelValue) {
        StructureLibAPI.registerChannelItem(channel(), Mods.ModIDs.GREG_TECH, channelValue, indicator);
    }

    public boolean hasValue(ItemStack trigger) {
        return ChannelDataAccessor.hasSubChannel(trigger, channel());
    }

    public int getValueClamped(ItemStack trigger, int min, int max) {
        // when min is 4 and max is 6, getValueClamped() returns 4, 5, and 6 for the channel values 1, 2, and 3 or more
        return (int) Math.min(max, (long) getValue(trigger) + min - 1);
    }

    /**
     * Returns the channel value limited to the range from {@code min} to {@code max}.
     *
     * @throws IllegalArgumentException when {@code min} is above {@code max}
     */
    public int getValueLimited(ItemStack trigger, int min, int max) {
        if (min > max) throw new IllegalArgumentException("minimum " + min + " above maximum " + max);
        return Math.max(min, Math.min(max, getValue(trigger)));
    }

    public int getValue(ItemStack trigger) {
        return ChannelDataAccessor.getChannelData(trigger, channel());
    }
}
