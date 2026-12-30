package gregtech.api.logic.knob;

import java.util.function.Function;
import java.util.function.ToIntFunction;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;

/**
 * Links a knob to a structure channel of the hologram projector.
 *
 * @param channelValue returns the value of {@code channel} for a knob value
 * @param block        returns the block of a knob value, or {@code null} when the planner doesn't show the block
 */
record StructureSource<T> (String channel, ToIntFunction<T> channelValue, Function<T, ItemStack> block,
    @Nullable StructureElementFactory<T> elementFactory) implements KnobSource<T> {

    @Override
    @Nullable
    public ItemStack item(T value) {
        return block.apply(value);
    }

    StructureSource<T> withBlock(Function<T, ItemStack> newBlock) {
        return new StructureSource<>(channel, channelValue, newBlock, elementFactory);
    }
}
