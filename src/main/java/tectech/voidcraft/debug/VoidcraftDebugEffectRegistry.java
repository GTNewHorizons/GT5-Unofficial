package tectech.voidcraft.debug;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import tectech.voidcraft.uss.MTEUnstableSolarSystem;

/** Debug item effects are mapped to machine actions. */
public final class VoidcraftDebugEffectRegistry {

    /**
     * A debug effect applied to the UnstableSolarSystem machine.
     */
    public interface Effect {

        /**
         * Applies the effect to the machine (server side only).
         *
         * @param machine the machine the player right-clicked
         * @param player  the player who right-clicked
         */
        void apply(MTEUnstableSolarSystem machine, EntityPlayer player);
    }

    private static final Map<Item, Effect> EFFECTS = new LinkedHashMap<>();

    private VoidcraftDebugEffectRegistry() {}

    /**
     * Registers a debug item with its effect (replaces any previous effect of the same item).
     *
     * @param item   the debug item identified by {@link Item}. Damage values and NBT do not affect registration.
     * @param effect the effect to apply
     */
    public static void register(Item item, Effect effect) {
        EFFECTS.put(item, effect);
    }

    /** @return the mapped effect, or null when the stack is null or the item is not registered */
    public static Effect effectFor(ItemStack held) {
        if (held == null) {
            return null;
        }
        return EFFECTS.get(held.getItem());
    }

    /**
     * Clears all registrations (unit tests).
     */
    public static void resetForTests() {
        EFFECTS.clear();
    }
}
