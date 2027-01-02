package tectech.voidcraft.uss;

import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToLongBiFunction;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * The star-expiry yield waiting for a Storage Bay is plain Java and testable in a bare JVM.
 *
 * <p>
 * A dying star has a payout of millions of mB of Molten SpaceTime and Universium at once. The payout exceeds an output
 * hatch capacity. The yield is stored here on the Eye of Harmony and saved with the world. Docked Storage Bays take the
 * yield through their output hatches first and then their fluid pools.
 *
 * <p>
 * Yield remains here until a bay accepts the yield, including across star lives. Entries are keyed like the bay fluid
 * pool: a GT material name, prefixed {@code molten:} for the molten form. See {@link #molten}.
 */
public final class USSYieldBuffer {

    /** The key prefix is for a material's molten form. */
    public static final String MOLTEN_PREFIX = "molten:";

    private static final String TAG_ENTRIES = "vc_yield";
    private static final String TAG_KEY = "k";
    private static final String TAG_AMOUNT = "a";

    private final Map<String, Long> pending = new LinkedHashMap<>();

    /** The method returns the key of a material's molten form, {@code molten:<name>}. */
    public static String molten(String materialName) {
        return MOLTEN_PREFIX + materialName;
    }

    /** A yield is added and merged with the same fluid already waiting. */
    public void add(String key, long amount) {
        if (key == null || key.isEmpty() || amount <= 0L) {
            return;
        }
        pending.merge(key, amount, Long::sum);
    }

    /**
     * The waiting yield is handed to a taker.
     *
     * <p>
     * For every entry, the taker accepts an amount clamped to the offered amount. The unaccepted remainder keeps
     * waiting.
     *
     * @param taker a function from key and amount to mB accepted
     * @return the total mB handed over by the taker
     */
    public long drain(ToLongBiFunction<String, Long> taker) {
        long moved = 0L;
        Iterator<Map.Entry<String, Long>> it = pending.entrySet()
            .iterator();
        while (it.hasNext()) {
            Map.Entry<String, Long> entry = it.next();
            long offered = entry.getValue();
            long accepted = Math.max(0L, Math.min(offered, taker.applyAsLong(entry.getKey(), offered)));
            moved += accepted;
            if (accepted >= offered) {
                it.remove();
            } else if (accepted > 0L) {
                entry.setValue(offered - accepted);
            }
        }
        return moved;
    }

    public boolean isEmpty() {
        return pending.isEmpty();
    }

    /** The method returns the waiting yield by key as a read-only map. */
    public Map<String, Long> entries() {
        return Collections.unmodifiableMap(pending);
    }

    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<String, Long> entry : pending.entrySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString(TAG_KEY, entry.getKey());
            tag.setLong(TAG_AMOUNT, entry.getValue());
            list.appendTag(tag);
        }
        nbt.setTag(TAG_ENTRIES, list);
    }

    public void readFromNBT(NBTTagCompound nbt) {
        pending.clear();
        if (nbt == null || !nbt.hasKey(TAG_ENTRIES)) {
            return;
        }
        NBTTagList list = nbt.getTagList(TAG_ENTRIES, 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            add(tag.getString(TAG_KEY), tag.getLong(TAG_AMOUNT));
        }
    }
}
