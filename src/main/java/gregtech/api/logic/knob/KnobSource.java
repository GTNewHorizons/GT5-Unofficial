package gregtech.api.logic.knob;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;

/**
 * Where the value of a knob lives on a built machine, so a planner can show the block or the item of each value. A new
 * kind of place is a new implementation.
 */
public interface KnobSource<T> {

    /** A value of runtime state, such as momentum, that a player doesn't place. */
    KnobSource<Object> NONE = value -> null;

    /** What a player places or inserts for {@code value}, or {@code null} when the value isn't an item or a block. */
    @Nullable
    ItemStack item(T value);
}
