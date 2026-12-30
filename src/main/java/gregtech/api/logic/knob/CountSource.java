package gregtech.api.logic.knob;

import net.minecraft.item.ItemStack;

/** A count of the item of {@code counted}, such as the number of energy hatches. */
public record CountSource<T> (Knob<?> counted) implements KnobSource<T> {

    @Override
    public ItemStack item(T value) {
        return null;
    }
}
