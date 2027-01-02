package tectech.voidcraft.uss;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * {@link USSBaseSite} is the ghost of a station under construction in the Unstable Solar System. The site is created by
 * the first Constructor to reach the anchor with a matching blueprint. Subsequent parts are added by other
 * Constructors.
 *
 * <p>
 * The site has the full blueprint, anchor, and per-part progress. The blueprint is rendered by the client as a gray
 * wireframe. The finished station is spawned at the anchor when every part is delivered.
 *
 * <p>
 * Parts progress is keyed by the blueprint {@code partsList()} keys, with block and cover prefixes. Deliveries beyond
 * the required count are consumed but not credited. The overflow is discarded.
 *
 * <p>
 * The site is bare-JVM safe with NBT and primitives for unit tests.
 */
public final class USSBaseSite {

    private static final String TAG_ANCHOR = "vc_site_anchor";
    private static final String TAG_NAME = "vc_site_name";
    private static final String TAG_CREATED = "vc_site_created";
    private static final String TAG_PAYLOAD = "vc_site_payload";
    private static final String TAG_PARTS = "vc_site_parts";
    private static final String TAG_PART_KEY = "key";
    private static final String TAG_PART_RECEIVED = "received";
    private static final String TAG_PART_REQUIRED = "required";
    /** The infrastructure cargo per key has unbounded delivered amounts. */
    private static final String TAG_CARGO = "vc_site_cargo";
    private static final String TAG_CARGO_KEY = "key";
    private static final String TAG_CARGO_AMOUNT = "amount";
    private static final String TAG_CONSTRUCT_LEG = "vc_site_construct_leg";
    private static final String TAG_CONSTRUCT_TICKS = "vc_site_construct_ticks";
    private static final String TAG_CONSTRUCT_PER_ITEM = "vc_site_construct_per_item";
    private static final String TAG_CONSTRUCT_TOTAL = "vc_site_construct_total";
    private static final String TAG_CONSTRUCT_SEED = "vc_site_construct_seed";

    private final USSBaseAnchor anchor;
    private final String name;
    private final long createdAt;
    private final VoidcraftBlueprint blueprint;
    /** The part progress per key has received and required counts in stable display order. */
    private final LinkedHashMap<String, long[]> parts;

    /**
     * The infrastructure cargo is the Dyson Swarm channel. Delivered amounts per key are unbounded. Power Satellites
     * are delivered to this cargo on constructor arrival and are handed to the finished base storage at spawn. The
     * cargo does not affect site completion.
     */
    private final LinkedHashMap<String, Long> cargo;

    // The active CONSTRUCT leg is server-authoritative. The client animates the constructor beam and site fill from the
    // synced leg id, total, and seed. A leg id of 0 is the inactive state.
    private int constructLegId;
    private long constructTotal;
    private long constructTicksLeft;
    private long constructTicksPerItem;
    private int constructSeed;

    private USSBaseSite(USSBaseAnchor anchor, String name, long createdAt, VoidcraftBlueprint blueprint,
        LinkedHashMap<String, long[]> parts, LinkedHashMap<String, Long> cargo) {
        this.anchor = anchor;
        this.name = name;
        this.createdAt = createdAt;
        this.blueprint = blueprint;
        this.parts = parts;
        this.cargo = cargo;
    }

    /**
     * A fresh site is created at zero progress from a validated base blueprint.
     *
     * @param anchor    the build anchor for the star, planet, or ripple
     * @param name      the display name from the blueprint item
     * @param blueprint the station blueprint
     * @param createdAt the epoch millis
     * @return the new site
     */
    public static USSBaseSite create(USSBaseAnchor anchor, String name, VoidcraftBlueprint blueprint, long createdAt) {
        LinkedHashMap<String, long[]> parts = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : blueprint.partsList()
            .entrySet()) {
            parts.put(entry.getKey(), new long[] { 0L, entry.getValue() });
        }
        return new USSBaseSite(anchor, name, createdAt, blueprint, parts, new LinkedHashMap<String, Long>());
    }

    public USSBaseAnchor anchor() {
        return anchor;
    }

    public String name() {
        return name;
    }

    public long createdAt() {
        return createdAt;
    }

    /** Returns the full station blueprint with the wireframe grid and required parts list. */
    public VoidcraftBlueprint blueprint() {
        return blueprint;
    }

    /** Returns the remaining part count for a key, or 0 when complete or unknown. */
    public long remaining(String key) {
        long[] p = parts.get(key);
        return p == null ? 0L : Math.max(0L, p[1] - p[0]);
    }

    /** Returns the parts delivered so far for a key, or 0 for an unknown key. */
    public long received(String key) {
        long[] p = parts.get(key);
        return p == null ? 0L : p[0];
    }

    /** Returns the required count for a key, or 0 for an unknown key. */
    public long required(String key) {
        long[] p = parts.get(key);
        return p == null ? 0L : p[1];
    }

    /**
     * A delivery is credited against the site. Excess deliveries are consumed but not stored.
     *
     * @param key    a parts-list key
     * @param amount the delivered amount
     * @return the number actually credited, or 0 for an unknown key or a complete site
     */
    public long add(String key, long amount) {
        long[] p = parts.get(key);
        if (p == null || amount <= 0) {
            return 0L;
        }
        long credited = Math.min(amount, p[1] - p[0]);
        p[0] += credited;
        return credited;
    }

    public long totalRequired() {
        long total = 0;
        for (long[] p : parts.values()) {
            total += p[1];
        }
        return total;
    }

    public long totalReceived() {
        long total = 0;
        for (long[] p : parts.values()) {
            total += p[0];
        }
        return total;
    }

    /** Returns true when every part in the parts list is fully delivered. */
    public boolean isComplete() {
        for (long[] p : parts.values()) {
            if (p[0] < p[1]) {
                return false;
            }
        }
        return true;
    }

    /** Returns overall progress from 0 to 1 as total delivered divided by total required. */
    public double progressFraction() {
        long required = totalRequired();
        if (required == 0) {
            return 1.0;
        }
        return (double) totalReceived() / (double) required;
    }

    // region CONSTRUCT leg (the Constructor timed part transfer)

    /**
     * The CONSTRUCT leg is started or restarted with a fresh countdown over totalTicks. One part is deposited at the
     * configured pacing interval. The leg id is incremented for each new leg. A takeover by another Constructor also
     * has a new leg id. The client beam is paired with the leg id and seed.
     *
     * @param totalTicks   the full leg duration in ticks, which is clamped to at least 1
     * @param ticksPerItem the pacing in ticks per part, which is clamped to at least 1
     * @param seed         the executing Constructor launch seed, or 0 for an unset seed
     */
    public void startConstructLeg(long totalTicks, long ticksPerItem, int seed) {
        constructLegId++;
        constructTotal = Math.max(1L, totalTicks);
        constructTicksLeft = constructTotal;
        constructTicksPerItem = Math.max(1L, ticksPerItem);
        constructSeed = seed;
    }

    /**
     * The leg countdown is advanced by one machine tick when a leg is active.
     */
    public void tickConstruct() {
        if (constructTicksLeft > 0L) {
            constructTicksLeft--;
        }
    }

    /**
     * The leg is marked over when the countdown is done or the site is complete first. The pacing fields are zeroed,
     * and the leg id is preserved for {@link #startConstructLeg}. The client beam is absent for a zeroed leg.
     */
    public void finishConstructLeg() {
        constructTotal = 0L;
        constructTicksLeft = 0L;
        constructTicksPerItem = 0L;
        constructSeed = 0;
    }

    /**
     * Returns the monotonic id of the active leg for the client beam animation. The id is 0 for the inactive state.
     */
    public int constructLegId() {
        return constructLegId;
    }

    /** Returns the full duration of the active leg in machine ticks, or 0 for the inactive state. */
    public long constructTotal() {
        return constructTotal;
    }

    /** Returns the machine ticks left in the active leg, or 0 for the inactive or finished state. */
    public long constructTicksLeft() {
        return constructTicksLeft;
    }

    /** Returns the pacing of the active leg in machine ticks per part, or 0 for the inactive state. */
    public long constructTicksPerItem() {
        return constructTicksPerItem;
    }

    /** Returns the Constructor seed of the active leg, or 0 for an unset seed. */
    public int constructSeed() {
        return constructSeed;
    }

    // endregion

    /** Returns an unmodifiable view of part progress with received and required counts per key. */
    public Map<String, long[]> partsView() {
        return Collections.unmodifiableMap(parts);
    }

    // region infrastructure cargo (the Dyson Swarm channel)

    /** Returns the infrastructure cargo delivered for a key, or 0 for an unknown key. */
    public long cargoOf(String key) {
        Long v = cargo.get(key);
        return v == null ? 0L : v;
    }

    /**
     * Infrastructure cargo is deposited without a required-count cap. Excess cargo is not discarded.
     *
     * @param key    the cargo key, or null for no-op
     * @param amount the amount to deposit, or a non-positive value for no-op
     * @return the amount actually deposited, or 0 for a null key or non-positive amount
     */
    public long addCargo(String key, long amount) {
        if (key == null || amount <= 0L) {
            return 0L;
        }
        Long cur = cargo.get(key);
        cargo.put(key, (cur == null ? 0L : cur) + amount);
        return amount;
    }

    /** Returns an unmodifiable view of infrastructure cargo with delivered amounts per key. */
    public Map<String, Long> cargoView() {
        return Collections.unmodifiableMap(cargo);
    }

    // endregion

    /** Writes the site into a compound tag. */
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagCompound anchorTag = new NBTTagCompound();
        anchor.writeToNBT(anchorTag);
        nbt.setTag(TAG_ANCHOR, anchorTag);
        nbt.setString(TAG_NAME, name);
        nbt.setLong(TAG_CREATED, createdAt);
        NBTTagCompound payload = new NBTTagCompound();
        VoidcraftNbt.write(payload, blueprint, "site", name, createdAt);
        nbt.setTag(TAG_PAYLOAD, payload);
        NBTTagList partsList = new NBTTagList();
        for (Map.Entry<String, long[]> entry : parts.entrySet()) {
            NBTTagCompound part = new NBTTagCompound();
            part.setString(TAG_PART_KEY, entry.getKey());
            part.setLong(TAG_PART_RECEIVED, entry.getValue()[0]);
            part.setLong(TAG_PART_REQUIRED, entry.getValue()[1]);
            partsList.appendTag(part);
        }
        nbt.setTag(TAG_PARTS, partsList);
        // The infrastructure cargo is the Dyson Swarm channel. The tag is absent when zero cargo is delivered.
        if (!cargo.isEmpty()) {
            NBTTagList cargoList = new NBTTagList();
            for (Map.Entry<String, Long> entry : cargo.entrySet()) {
                if (entry.getValue() == null || entry.getValue() <= 0L) {
                    continue;
                }
                NBTTagCompound cargoEntry = new NBTTagCompound();
                cargoEntry.setString(TAG_CARGO_KEY, entry.getKey());
                cargoEntry.setLong(TAG_CARGO_AMOUNT, entry.getValue());
                cargoList.appendTag(cargoEntry);
            }
            nbt.setTag(TAG_CARGO, cargoList);
        }
        // The active CONSTRUCT leg is absent before construction. A leg in flight is preserved across a server restart.
        if (constructLegId > 0) {
            nbt.setInteger(TAG_CONSTRUCT_LEG, constructLegId);
            nbt.setLong(TAG_CONSTRUCT_TOTAL, constructTotal);
            nbt.setLong(TAG_CONSTRUCT_TICKS, constructTicksLeft);
            nbt.setLong(TAG_CONSTRUCT_PER_ITEM, constructTicksPerItem);
            nbt.setInteger(TAG_CONSTRUCT_SEED, constructSeed);
        }
    }

    /**
     * Returns the site read from a compound tag.
     *
     * @param nbt the source tag
     * @return the site, or null when the tag is absent or corrupt, the payload is unreadable, or the parts list is
     *         inconsistent
     */
    public static USSBaseSite readFromNBT(NBTTagCompound nbt) {
        if (nbt == null || !nbt.hasKey(TAG_PAYLOAD) || !nbt.hasKey(TAG_PARTS)) {
            return null;
        }
        NBTTagCompound payload = (NBTTagCompound) nbt.getTag(TAG_PAYLOAD);
        VoidcraftBlueprint blueprint = VoidcraftNbt.readBase(payload);
        if (blueprint == null) {
            return null;
        }
        NBTTagList partsTag = nbt.getTagList(TAG_PARTS, 10);
        LinkedHashMap<String, long[]> parts = new LinkedHashMap<>();
        for (int i = 0; i < partsTag.tagCount(); i++) {
            NBTTagCompound part = partsTag.getCompoundTagAt(i);
            if (part == null) {
                return null;
            }
            String key = part.getString(TAG_PART_KEY);
            long required = part.getLong(TAG_PART_REQUIRED);
            if (blueprint.partsList()
                .get(key) == null || required <= 0) {
                return null;
            }
            long received = part.getLong(TAG_PART_RECEIVED);
            if (received < 0 || received > required) {
                return null;
            }
            parts.put(key, new long[] { received, required });
        }
        if (parts.size() != blueprint.partsList()
            .size()) {
            return null;
        }
        // The infrastructure cargo is the Dyson Swarm channel. The tag is absent when zero cargo is delivered.
        LinkedHashMap<String, Long> cargo = new LinkedHashMap<>();
        NBTTagList cargoTag = nbt.getTagList(TAG_CARGO, 10);
        for (int i = 0; i < cargoTag.tagCount(); i++) {
            NBTTagCompound cargoEntry = cargoTag.getCompoundTagAt(i);
            if (cargoEntry == null) {
                continue;
            }
            String cargoKey = cargoEntry.getString(TAG_CARGO_KEY);
            long cargoAmount = cargoEntry.getLong(TAG_CARGO_AMOUNT);
            if (cargoKey == null || cargoKey.isEmpty() || cargoAmount <= 0L) {
                continue;
            }
            Long cur = cargo.get(cargoKey);
            cargo.put(cargoKey, (cur == null ? 0L : cur) + cargoAmount);
        }
        String name = nbt.hasKey(TAG_NAME) ? nbt.getString(TAG_NAME) : "Voidbase";
        long createdAt = nbt.hasKey(TAG_CREATED) ? nbt.getLong(TAG_CREATED) : 0L;
        USSBaseAnchor anchor = USSBaseAnchor
            .readFromNBT(nbt.hasKey(TAG_ANCHOR) ? (NBTTagCompound) nbt.getTag(TAG_ANCHOR) : null);
        USSBaseSite site = new USSBaseSite(anchor, name, createdAt, blueprint, parts, cargo);
        // Corrupt or incomplete leg tags are ignored. The site parts progress is preserved, and the pacing is set by a
        // new Constructor leg.
        if (nbt.hasKey(TAG_CONSTRUCT_LEG) && nbt.hasKey(TAG_CONSTRUCT_TOTAL)) {
            long total = nbt.getLong(TAG_CONSTRUCT_TOTAL);
            long perItem = nbt.getLong(TAG_CONSTRUCT_PER_ITEM);
            if (total > 0L && perItem > 0L) {
                site.constructLegId = nbt.getInteger(TAG_CONSTRUCT_LEG);
                site.constructTotal = total;
                site.constructTicksLeft = Math.min(Math.max(0L, nbt.getLong(TAG_CONSTRUCT_TICKS)), total);
                site.constructTicksPerItem = perItem;
                site.constructSeed = nbt.getInteger(TAG_CONSTRUCT_SEED);
            }
        }
        return site;
    }

    @Override
    public String toString() {
        return "USSBaseSite[" + anchor + " " + name + " " + totalReceived() + "/" + totalRequired() + "]";
    }
}
