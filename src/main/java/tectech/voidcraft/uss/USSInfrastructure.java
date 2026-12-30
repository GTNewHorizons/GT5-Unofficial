package tectech.voidcraft.uss;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * {@link USSInfrastructure} is the star-scale infrastructure progress per target. The Dyson Swarm is the first
 * infrastructure target, and other targets and infrastructure types use the same progress key shape.
 *
 * <p>
 * Each key has a satellite count and a decay accumulator. Satellites decay proportionally to the count. The fractional
 * loss is stored in the accumulator until the stored fraction is one whole unit. The class is immutable, and every
 * mutation returns a new instance through the {@link VoidcraftUSS} factory.
 */
public final class USSInfrastructure {

    /** The Dyson Swarm target on the Unstable Solar System star. */
    public static final String DYSON_STAR_KEY = "dyson_swarm:star";

    // The NBT tags use the voidcraft vc_ naming convention.
    public static final String TAG_ENTRIES = "vc_infra_entries";
    public static final String ENTRY_KEY = "k";
    public static final String ENTRY_COUNT = "c";
    public static final String ENTRY_ACC = "a";

    /** The progress entries per target have a satellite count and a decay accumulator. */
    private final Map<String, Entry> entries;

    private static final class Entry {

        final long count;
        final double acc;

        Entry(long count, double acc) {
            this.count = count;
            this.acc = acc;
        }
    }

    private USSInfrastructure(Map<String, Entry> entries) {
        this.entries = new LinkedHashMap<>(entries);
    }

    /** Returns an empty infrastructure with zero progress on every target. */
    public static USSInfrastructure empty() {
        return new USSInfrastructure(new LinkedHashMap<String, Entry>());
    }

    /**
     * Returns the satellite count on a target.
     *
     * @param key the target key, or null or empty for 0
     * @return the satellite count, or 0 when absent
     */
    public long count(String key) {
        Entry e = entries.get(key);
        return e == null ? 0L : e.count;
    }

    /** Returns true when every target count is 0. */
    public boolean isEmpty() {
        for (Entry e : entries.values()) {
            if (e.count > 0L) {
                return false;
            }
        }
        return true;
    }

    /** Returns an unmodifiable view of the tracked target keys and counts. */
    public Map<String, Long> counts() {
        Map<String, Long> out = new LinkedHashMap<>();
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            out.put(e.getKey(), e.getValue().count);
        }
        return Collections.unmodifiableMap(out);
    }

    /** A decay step contains the updated infrastructure and the whole units lost this tick. */
    public static final class DecayStep {

        /** The infrastructure after the decay, or the same infrastructure when the decay is zero. */
        public final USSInfrastructure infrastructure;

        /** The whole satellite units lost on the key this tick, or 0 for a zero-loss tick. */
        public final long lost;

        DecayStep(USSInfrastructure infrastructure, long lost) {
            this.infrastructure = infrastructure;
            this.lost = lost;
        }
    }

    /**
     * Satellites are added to a target without a capacity clamp. The caller enforces the target capacity.
     *
     * @param key    the target key, or null or empty for no change
     * @param amount the units to add, or a non-positive value for no change
     * @return a new infrastructure with the satellites added
     */
    public USSInfrastructure addUnits(String key, long amount) {
        if (key == null || key.isEmpty() || amount <= 0L) {
            return this;
        }
        Map<String, Entry> next = new LinkedHashMap<>(entries);
        Entry e = entries.get(key);
        next.put(key, new Entry((e == null ? 0L : e.count) + amount, e == null ? 0.0 : e.acc));
        return new USSInfrastructure(next);
    }

    /**
     * Satellites are removed from a target and clamped by the count. The decay accumulator is preserved.
     *
     * @param key    the target key, or null or empty for no change
     * @param amount the units to remove, or a non-positive value for no change
     * @return a new infrastructure with the clamped units removed
     */
    public USSInfrastructure removeUnits(String key, long amount) {
        if (key == null || key.isEmpty() || amount <= 0L) {
            return this;
        }
        Entry e = entries.get(key);
        if (e == null) {
            return this;
        }
        long toRemove = Math.min(amount, e.count);
        if (toRemove <= 0L) {
            return this;
        }
        Map<String, Entry> next = new LinkedHashMap<>(entries);
        long remaining = e.count - toRemove;
        if (remaining <= 0L) {
            next.remove(key);
        } else {
            next.put(key, new Entry(remaining, e.acc));
        }
        return new USSInfrastructure(next);
    }

    /**
     * One tick of proportional decay is applied to a target. The satellite loss is count times perUnitPerTick per tick,
     * independently of star size. The fractional loss accumulates across ticks until the stored fraction is one whole
     * unit.
     *
     * @param key            the target key, or null, empty, or a target with zero satellites for an unchanged step
     * @param perUnitPerTick the decay per satellite per tick, or a non-positive value for an unchanged step
     * @return the possibly updated infrastructure and the whole units lost
     */
    public DecayStep applyDecay(String key, double perUnitPerTick) {
        Entry e = entries.get(key);
        if (key == null || key.isEmpty() || e == null || e.count <= 0L || perUnitPerTick <= 0.0) {
            return new DecayStep(this, 0L);
        }
        double loss = e.count * perUnitPerTick + e.acc;
        // The whole units lost are capped at the satellite count on the target.
        long lost = (long) Math.min(Math.floor(loss), e.count);
        Map<String, Entry> next = new LinkedHashMap<>(entries);
        long remaining = e.count - lost;
        if (remaining <= 0L) {
            next.remove(key);
        } else {
            // The fractional loss is stored in the next tick accumulator. The remainder depends on whether whole units
            // were lost.
            next.put(key, new Entry(remaining, loss - lost));
        }
        if (lost <= 0L) {
            return new DecayStep(new USSInfrastructure(next), 0L);
        }
        return new DecayStep(new USSInfrastructure(next), lost);
    }

    /**
     * Returns whether this instance has the same keys and satellite counts as the given instance. Decay accumulator
     * fractions are not compared, so a fraction-only step is not a visible change.
     *
     * @param other the instance to compare
     * @return true when the progress is equivalent
     */
    public boolean hasSameProgress(USSInfrastructure other) {
        if (other == null) {
            return entries.isEmpty();
        }
        if (entries.size() != other.entries.size()) {
            return false;
        }
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            Entry o = other.entries.get(e.getKey());
            if (o == null || o.count != e.getValue().count) {
                return false;
            }
        }
        return true;
    }

    // region NBT

    /**
     * Writes the infrastructure into an NBT compound.
     *
     * @param nbt the compound to write into, or null for no-op
     */
    public void writeToNBT(NBTTagCompound nbt) {
        if (nbt == null) {
            return;
        }
        NBTTagList list = new NBTTagList();
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            if (e.getValue().count <= 0L) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString(ENTRY_KEY, e.getKey());
            entry.setLong(ENTRY_COUNT, e.getValue().count);
            entry.setDouble(ENTRY_ACC, e.getValue().acc);
            list.appendTag(entry);
        }
        nbt.setTag(TAG_ENTRIES, list);
    }

    /**
     * Returns the infrastructure restored from NBT.
     *
     * @param nbt the compound written by {@link #writeToNBT(NBTTagCompound)}, or null for an empty infrastructure
     * @return the restored infrastructure, which is non-null
     */
    public static USSInfrastructure readFromNBT(NBTTagCompound nbt) {
        Map<String, Entry> map = new LinkedHashMap<>();
        NBTTagList list = nbt != null ? nbt.getTagList(TAG_ENTRIES, 10) : null;
        if (list != null) {
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound entry = list.getCompoundTagAt(i);
                if (entry == null) {
                    continue;
                }
                String key = entry.getString(ENTRY_KEY);
                if (key == null || key.isEmpty()) {
                    continue;
                }
                long count = Math.max(0L, entry.getLong(ENTRY_COUNT));
                if (count <= 0L) {
                    continue;
                }
                map.put(key, new Entry(count, Math.max(0.0, entry.getDouble(ENTRY_ACC))));
            }
        }
        return new USSInfrastructure(map);
    }

    // endregion
}
