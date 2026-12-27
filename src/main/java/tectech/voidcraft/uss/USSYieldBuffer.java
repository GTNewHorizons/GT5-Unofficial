package tectech.voidcraft.uss;

import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToLongBiFunction;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * The star-expiry yield waiting for a Storage Bay (plain Java, testable on the bare JVM).
 *
 * <p>
 * A dying star pays out millions of mB of Molten SpaceTime and Universium at once — far more than an output hatch
 * holds. The yield is therefore never pushed into hatches: it is held here, on the Eye of Harmony (saved with the
 * world), and handed to the Storage Bays docked on the structure as fast as they take it (their output hatches first,
 * then their fluid pool). Nothing is ever voided: what no bay takes stays here until one does, across star lives.
 *
 * <p>
 * Entries are keyed like the bay's fluid pool: a GT material name, prefixed {@code molten:} for the molten form (see
 * {@link #molten}).
 */
public final class USSYieldBuffer {

    /** The key prefix of a material's molten form. */
    public static final String MOLTEN_PREFIX = "molten:";

    private static final String TAG_ENTRIES = "vc_yield";
    private static final String TAG_KEY = "k";
    private static final String TAG_AMOUNT = "a";

    private final Map<String, Long> pending = new LinkedHashMap<>();

    /** @return the key of a material's molten form ({@code molten:<name>}) */
    public static String molten(String materialName) {
        return MOLTEN_PREFIX + materialName;
    }

    /** Add a yield (merges with what is already waiting of the same fluid). */
    public void add(String key, long amount) {
        if (key == null || key.isEmpty() || amount <= 0L) {
            return;
        }
        pending.merge(key, amount, Long::sum);
    }

    /**
     * Hand the waiting yield to a taker: for every entry, the taker accepts what it can (its return value, clamped
     * to the offered amount) and the rest keeps waiting.
     *
     * @param taker (key, amount) → mB accepted
     * @return the mB handed over in total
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

    /** @return the waiting yield by key (read-only) */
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
