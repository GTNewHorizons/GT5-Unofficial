package gregtech.api.logic.knob;

import java.util.function.Function;

import net.minecraft.item.ItemStack;

/** An item at the place that the lang key {@code placeKey} names, such as the controller slot. */
public record ItemSource<T> (String placeKey, Function<T, ItemStack> stackOf) implements KnobSource<T> {

    @Override
    public ItemStack item(T value) {
        return value == null ? null : stackOf.apply(value);
    }
}
