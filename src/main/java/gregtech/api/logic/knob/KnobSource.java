package gregtech.api.logic.knob;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;

/** Tells a planner which block or item to show for each value of a knob. */
public interface KnobSource<T> {

    /** A value of runtime state, such as momentum, that a player doesn't place. */
    KnobSource<Object> NONE = value -> null;

    /** What a player places or inserts for {@code value}, or {@code null} when the value isn't an item or a block. */
    @Nullable
    ItemStack item(T value);
}
