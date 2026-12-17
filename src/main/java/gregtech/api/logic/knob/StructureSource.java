package gregtech.api.logic.knob;

import java.util.function.Function;
import java.util.function.ToIntFunction;

import net.minecraft.item.ItemStack;

import gregtech.api.structure.IStructureChannels;

/**
 * StructureLib builds the structure of the hologram projector and the NEI preview from the value of {@code channel}.
 * {@code channelValue} returns the value of {@code channel} for a knob value.
 */
public record StructureSource<T> (IStructureChannels channel, Function<T, ItemStack> block,
    ToIntFunction<T> channelValue) implements KnobSource<T> {

    @Override
    public ItemStack item(T value) {
        return block.apply(value);
    }
}
