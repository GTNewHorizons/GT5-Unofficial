package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** VoidcraftUSS is the Unstable Solar System model. */
public final class VoidcraftUSS {

    public static final int NBT_FORMAT_VERSION = 2;

    // NBT tags (voidcraft "vc_" naming convention).
    public static final String TAG_FORMAT = "vc_uss_format";
    public static final String TAG_STATE = "vc_uss_state";
    public static final String TAG_TIER = "vc_uss_tier";
    public static final String TAG_STAR_TYPE = "vc_uss_star_type";
    public static final String TAG_LIFESPAN = "vc_uss_lifespan";
    public static final String TAG_IGNITED_AT = "vc_uss_ignited_at";
    public static final String TAG_SHIPS = "vc_uss_ships";
    /** The per-planet ore reserves. */
    public static final String TAG_PLANET_RESERVES = "vc_uss_planet_reserves";
    /** The star's remaining fluid reserve. An absent tag means not yet siphoned. */
    public static final String TAG_STAR_FLUID_RESERVE = "vc_uss_star_fluid_reserve";
    public static final String TAG_RIPPLE_SCANNED = "vc_uss_ripple_scanned";
    /** The USS global variable space as a sparse list of written slots. */
    public static final String TAG_VARIABLES = "vc_uss_variables";
    /** The star-scale infrastructure progress. */
    public static final String TAG_INFRASTRUCTURE = "vc_uss_infra";
    /** The star's current size in size units. The value is 0 while the model is cold. */
    public static final String TAG_STAR_SIZE = "vc_uss_star_size";
    /** The USS virtual orbit clock in machine ticks. */
    public static final String TAG_VIRTUAL_TIME = "vc_uss_virtual_time";
    /** The Stellar Injector's cargo buffer. An absent tag means an empty buffer. */
    public static final String TAG_INJECTOR_BUFFER = "vc_uss_injector_buffer";
    /** The ore list in a planet-reserve compound. */
    public static final String RESERVE_TAG_ORES = "ores";
    /** The GT material name in an ore entry. */
    public static final String RESERVE_TAG_MATERIAL = "m";
    /** The remaining item amount in an ore entry. */
    public static final String RESERVE_TAG_AMOUNT = "a";

    private final USSState state;
    private final int tier;
    private final USSStarType starType;
    private final long lifespanRemaining;
    private final long ignitedAt;
    private final List<String> ships;
    /** The per-planet ore reserves indexed by planet index. Null entries mean not yet mined. */
    private final List<MaterialReserve> planetReserves;

    /** The star's remaining fluid reserve. Null means not yet siphoned. */
    private final MaterialReserve starFluidReserve;

    private final java.util.Set<Integer> scannedRipples;

    /** The USS global variable space shared by the fleet. {@link #withVariables()} returns a new instance. */
    private final USSVariableSpace variableSpace;

    /** The star-scale infrastructure progress. {@link #withInfrastructure()} returns a new instance. */
    private final USSInfrastructure infrastructure;

    /** The star's current size in size units. {@link #withStarSize()} returns a new instance. */
    private final double starSize;

    /** The USS virtual orbit clock in machine ticks. {@link #withVirtualTime()} returns a new instance. */
    private final long virtualTime;

    /** The Stellar Injector's cargo buffer. {@link #withInjectorBuffer()} returns a new instance. */
    private final CargoHold injectorBuffer;

    private VoidcraftUSS(USSState state, int tier, USSStarType starType, long lifespanRemaining, long ignitedAt,
        List<String> ships, List<MaterialReserve> planetReserves, MaterialReserve starFluidReserve,
        java.util.Set<Integer> scannedRipples, USSVariableSpace variableSpace, USSInfrastructure infrastructure,
        double starSize, long virtualTime, CargoHold injectorBuffer) {
        this.state = state;
        this.tier = tier;
        this.starType = starType;
        this.lifespanRemaining = lifespanRemaining;
        this.ignitedAt = ignitedAt;
        this.ships = ships == null ? new ArrayList<>() : new ArrayList<>(ships);
        this.planetReserves = planetReserves == null ? new ArrayList<>() : new ArrayList<>(planetReserves);
        this.starFluidReserve = starFluidReserve;
        this.scannedRipples = scannedRipples == null ? new java.util.TreeSet<Integer>()
            : new java.util.TreeSet<>(scannedRipples);
        this.variableSpace = variableSpace == null ? USSVariableSpace.fresh() : variableSpace;
        this.infrastructure = infrastructure == null ? USSInfrastructure.empty() : infrastructure;
        this.starSize = starSize;
        this.virtualTime = virtualTime;
        this.injectorBuffer = injectorBuffer == null ? CargoHold.of(USSConstants.INJECTOR_BUFFER_CAPACITY_UNITS)
            : injectorBuffer;
    }

    /** A fresh-system constructor (cold / ignited / toCold: a new system has a fresh variable space). */
    private VoidcraftUSS(USSState state, int tier, USSStarType starType, long lifespanRemaining, long ignitedAt,
        List<String> ships, List<MaterialReserve> planetReserves, java.util.Set<Integer> scannedRipples) {
        this(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            ships,
            planetReserves,
            null,
            scannedRipples,
            USSVariableSpace.fresh(),
            USSInfrastructure.empty(),
            0.0,
            0L,
            null);
    }

    public static final class MaterialReserve {

        private final Map<gregtech.api.enums.Materials, Long> remaining;

        MaterialReserve(Map<gregtech.api.enums.Materials, Long> remaining) {
            this.remaining = new LinkedHashMap<>(remaining);
        }

        /**
         * @param material the ore material (null → 0)
         * @return the remaining amount (0 when the material is absent)
         */
        public long remaining(gregtech.api.enums.Materials material) {
            if (material == null) {
                return 0L;
            }
            Long v = remaining.get(material);
            return v == null ? 0L : v;
        }

        /**
         * @return an unmodifiable view of the remaining amounts
         */
        public Map<gregtech.api.enums.Materials, Long> getRemaining() {
            return Collections.unmodifiableMap(remaining);
        }

        public boolean isEmpty() {
            for (Long v : remaining.values()) {
                if (v != null && v > 0L) {
                    return false;
                }
            }
            return true;
        }

        /**
         * @param material the ore material
         * @param amount   the amount to subtract (clamped at 0)
         * @return a new reserve with the amount subtracted from the material (all other entries preserved)
         */
        public MaterialReserve mine(gregtech.api.enums.Materials material, long amount) {
            Map<gregtech.api.enums.Materials, Long> next = new LinkedHashMap<>(remaining);
            long current = next.getOrDefault(material, 0L);
            next.put(material, Math.max(0L, current - amount));
            return new MaterialReserve(next);
        }

        /**
         * @return a new reserve with the material's remaining set to the given amount (added if absent)
         */
        public MaterialReserve setAmount(gregtech.api.enums.Materials material, long amount) {
            Map<gregtech.api.enums.Materials, Long> next = new LinkedHashMap<>(remaining);
            next.put(material, Math.max(0L, amount));
            return new MaterialReserve(next);
        }

        public void writeToNBT(NBTTagCompound nbt) {
            if (nbt == null) {
                return;
            }
            NBTTagList ores = new NBTTagList();
            for (Map.Entry<gregtech.api.enums.Materials, Long> e : remaining.entrySet()) {
                NBTTagCompound ore = new NBTTagCompound();
                ore.setString(
                    RESERVE_TAG_MATERIAL,
                    e.getKey()
                        .getName());
                ore.setLong(RESERVE_TAG_AMOUNT, e.getValue());
                ores.appendTag(ore);
            }
            nbt.setTag(RESERVE_TAG_ORES, ores);
        }

        public static MaterialReserve fromPlanet(USSPlanetDefinition definition, double planetSize) {
            Map<gregtech.api.enums.Materials, Long> map = new LinkedHashMap<>();
            if (definition != null) {
                double sizeSq = Math.max(0.0, planetSize) * Math.max(0.0, planetSize);
                for (USSPlanetOre ore : definition.getOres()) {
                    if (ore.getOreType() == null || ore.getOreType() == gregtech.api.enums.Materials._NULL) {
                        continue;
                    }
                    long amount = (long) (ore.getAmount() * 1_000_000L * sizeSq);
                    map.put(ore.getOreType(), Math.max(0L, amount));
                }
            }
            return new MaterialReserve(map);
        }

        public static MaterialReserve fromStar(USSStarDefinition definition, double starSize) {
            Map<gregtech.api.enums.Materials, Long> map = new LinkedHashMap<>();
            if (definition != null) {
                double sizeSq = Math.max(0.0, starSize) * Math.max(0.0, starSize);
                for (USSStarMaterial material : definition.getMaterials()) {
                    if (material == null || material.getMaterial() == null
                        || material.getMaterial() == gregtech.api.enums.Materials._NULL
                        || material.getAmount() <= 0L) {
                        continue;
                    }
                    long amount = (long) (material.getAmount() * 1_000_000L * sizeSq);
                    map.put(material.getMaterial(), Math.max(0L, amount));
                }
            }
            return new MaterialReserve(map);
        }

        public static MaterialReserve readFromNBT(NBTTagCompound nbt) {
            Map<gregtech.api.enums.Materials, Long> map = new LinkedHashMap<>();
            if (nbt != null) {
                NBTTagList ores = nbt.getTagList(RESERVE_TAG_ORES, 10);
                for (int i = 0; i < ores.tagCount(); i++) {
                    NBTTagCompound ore = ores.getCompoundTagAt(i);
                    if (ore == null) {
                        continue;
                    }
                    gregtech.api.enums.Materials m = gregtech.api.enums.Materials
                        .get(ore.getString(RESERVE_TAG_MATERIAL));
                    if (m == null || m == gregtech.api.enums.Materials._NULL) {
                        continue;
                    }
                    map.put(m, Math.max(0L, ore.getLong(RESERVE_TAG_AMOUNT)));
                }
            }
            return new MaterialReserve(map);
        }
    }

    /**
     * @return a fresh COLD model (the state a newly built or freshly reloaded system starts in).
     */
    public static VoidcraftUSS cold() {
        return new VoidcraftUSS(USSState.COLD, -1, null, 0L, 0L, null, null, null);
    }

    public static VoidcraftUSS ignite(int tier, USSStarType starType, long nowMillis) {
        tier = USSConstants.clampTier(tier);
        if (starType == null) {
            starType = USSStarType.YELLOW_DWARF; // defensive: an unknown controller is rejected by the machine anyway
        }
        VoidcraftUSS fresh = new VoidcraftUSS(
            USSState.IGNITED,
            tier,
            starType,
            USSConstants.lifespanForType(starType),
            nowMillis,
            null,
            null,
            null);
        // the original star size is sampled from the star type and ignition timestamp.
        return fresh.withStarSize(USSPlanets.sampleStarSize(starType, nowMillis));
    }

    /** Return a new model with the given remaining lifespan. All other fields are preserved. */
    public VoidcraftUSS withLifespan(long remaining) {
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            remaining,
            ignitedAt,
            ships,
            planetReserves,
            starFluidReserve,
            scannedRipples,
            variableSpace,
            infrastructure,
            starSize,
            virtualTime,
            injectorBuffer);
    }

    /**
     * Return a new model with the given ship UUID registered for docking. Duplicates are ignored.
     */
    public VoidcraftUSS withShip(String shipUuid) {
        List<String> next = new ArrayList<>(ships);
        if (shipUuid != null && !next.contains(shipUuid)) {
            next.add(shipUuid);
        }
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            next,
            planetReserves,
            starFluidReserve,
            scannedRipples,
            variableSpace,
            infrastructure,
            starSize,
            virtualTime,
            injectorBuffer);
    }

    /** Return a cold model with fresh reserves and no star. */
    public VoidcraftUSS toCold() {
        return new VoidcraftUSS(USSState.COLD, -1, null, 0L, 0L, null, null, null);
    }

    public MaterialReserve getPlanetReserve(int planetIndex) {
        if (planetIndex < 0 || planetIndex >= planetReserves.size()) {
            return null;
        }
        return planetReserves.get(planetIndex);
    }

    /** Return an unmodifiable view of the planet ore reserves. Null entries mean not yet mined. */
    public List<MaterialReserve> getPlanetReserves() {
        return Collections.unmodifiableList(planetReserves);
    }

    public MaterialReserve getStarFluidReserve() {
        return starFluidReserve;
    }

    public VoidcraftUSS withPlanetReserve(int planetIndex, MaterialReserve reserve) {
        if (planetIndex < 0) {
            return this;
        }
        List<MaterialReserve> next = new ArrayList<>(planetReserves);
        while (next.size() <= planetIndex) {
            next.add(null);
        }
        next.set(planetIndex, reserve);
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            ships,
            next,
            starFluidReserve,
            scannedRipples,
            variableSpace,
            infrastructure,
            starSize,
            virtualTime,
            injectorBuffer);
    }

    public VoidcraftUSS withStarFluidReserve(MaterialReserve reserve) {
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            ships,
            planetReserves,
            reserve,
            scannedRipples,
            variableSpace,
            infrastructure,
            starSize,
            virtualTime,
            injectorBuffer);
    }

    /**
     * @param index the ripple point index (0..342)
     * @return true if that point has been scanned (revealed) by an Explorer
     */
    public boolean isRippleScanned(int index) {
        return scannedRipples.contains(index);
    }

    /**
     * @return an unmodifiable view of the scanned ripple point indices (0..342). Empty = all ripples still hidden.
     */
    public java.util.Set<Integer> getScannedRipples() {
        return java.util.Collections.unmodifiableSet(scannedRipples);
    }

    /**
     * @param index the ripple point index (0..342) an Explorer has just finished scanning
     * @return a new model with that point marked scanned (revealed). All other fields preserved. No-op if {@code index}
     *         is negative.
     */
    public VoidcraftUSS withRippleScanned(int index) {
        if (index < 0) {
            return this;
        }
        java.util.Set<Integer> next = new java.util.TreeSet<>(scannedRipples);
        next.add(index);
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            ships,
            planetReserves,
            starFluidReserve,
            next,
            variableSpace,
            infrastructure,
            starSize,
            virtualTime,
            injectorBuffer);
    }

    // region the USS global variable space

    /** The USS global variable space is shared by the whole fleet. */
    public USSVariableSpace getVariables() {
        return variableSpace;
    }

    /**
     * @param space the new variable space (null → a fresh empty space)
     * @return a new model with the variable space replaced. All other fields preserved
     */
    public VoidcraftUSS withVariables(USSVariableSpace space) {
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            ships,
            planetReserves,
            starFluidReserve,
            scannedRipples,
            space,
            infrastructure,
            starSize,
            virtualTime,
            injectorBuffer);
    }

    // endregion

    // region the star-scale infrastructure progress

    public USSInfrastructure getInfrastructure() {
        return infrastructure;
    }

    /**
     * @param progress the new infrastructure progress (null → an empty progress)
     * @return a new model with the infrastructure progress replaced. All other fields preserved
     */
    public VoidcraftUSS withInfrastructure(USSInfrastructure progress) {
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            ships,
            planetReserves,
            starFluidReserve,
            scannedRipples,
            variableSpace,
            progress,
            starSize,
            virtualTime,
            injectorBuffer);
    }

    // endregion

    // region the stellar evolution data

    public double getStarSize() {
        return starSize;
    }

    /**
     * @param size the star's new size (size units. Negative clamped to 0)
     * @return a new model with the star's size replaced. All other fields preserved
     */
    public VoidcraftUSS withStarSize(double size) {
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            ships,
            planetReserves,
            starFluidReserve,
            scannedRipples,
            variableSpace,
            infrastructure,
            Math.max(0.0, size),
            virtualTime,
            injectorBuffer);
    }

    public long getVirtualTime() {
        return virtualTime;
    }

    public double primaryFraction() {
        if (starType == null) {
            return 1.0;
        }
        MaterialReserve reserve = getStarFluidReserve();
        if (reserve == null) {
            return 1.0;
        }
        MaterialReserve initial = MaterialReserve
            .fromStar(USSStarRegistry.byType(starType), USSPlanets.sampleStarSize(starType, ignitedAt));
        long total = 0L;
        for (Long v : initial.getRemaining()
            .values()) {
            total += v;
        }
        long remaining = 0L;
        for (Long v : reserve.getRemaining()
            .values()) {
            remaining += v;
        }
        return total <= 0L ? 1.0 : (double) remaining / (double) total;
    }

    public double sizeFactor() {
        if (starType == null) {
            return 1.0;
        }
        double original = USSPlanets.sampleStarSize(starType, ignitedAt);
        if (original <= 0.0) {
            return 1.0;
        }
        return Math.max(1.0, starSize / original);
    }

    /**
     * @param time the new virtual orbit clock value (machine ticks. Negative clamped to 0)
     * @return a new model with the virtual orbit clock replaced. All other fields preserved
     */
    public VoidcraftUSS withVirtualTime(long time) {
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            ships,
            planetReserves,
            starFluidReserve,
            scannedRipples,
            variableSpace,
            infrastructure,
            starSize,
            Math.max(0L, time),
            injectorBuffer);
    }

    public CargoHold getInjectorBuffer() {
        return injectorBuffer;
    }

    /**
     * @param buffer the new injector cargo buffer (null → an empty buffer at the injector's capacity)
     * @return a new model with the injector cargo buffer replaced. All other fields preserved
     */
    public VoidcraftUSS withInjectorBuffer(CargoHold buffer) {
        return new VoidcraftUSS(
            state,
            tier,
            starType,
            lifespanRemaining,
            ignitedAt,
            ships,
            planetReserves,
            starFluidReserve,
            scannedRipples,
            variableSpace,
            infrastructure,
            starSize,
            virtualTime,
            buffer);
    }

    // endregion

    public USSState getState() {
        return state;
    }

    /**
     * @return the spacetime compression tier at ignition (0–8), or -1 while COLD.
     */
    public int getTier() {
        return tier;
    }

    /**
     * @return the star class, or null while COLD.
     */
    public USSStarType getStarType() {
        return starType;
    }

    /**
     * @return remaining lifespan in machine ticks (0 while COLD).
     */
    public long getLifespanRemaining() {
        return lifespanRemaining;
    }

    /**
     * @return ignition timestamp in epoch millis (0 while COLD).
     */
    public long getIgnitedAt() {
        return ignitedAt;
    }

    /**
     * Return an unmodifiable view of the docked ship UUIDs.
     */
    public List<String> getShips() {
        return Collections.unmodifiableList(ships);
    }

    public boolean isIgnited() {
        return state == USSState.IGNITED;
    }

    // region NBT

    /**
     * Serialize this model into the given tag compound (writes the format version plus all fields).
     */
    public void writeToNBT(NBTTagCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.setInteger(TAG_FORMAT, NBT_FORMAT_VERSION);
        nbt.setInteger(TAG_STATE, state.ordinal());
        nbt.setInteger(TAG_TIER, tier);
        if (starType != null) {
            nbt.setInteger(TAG_STAR_TYPE, starType.ordinal());
        }
        nbt.setLong(TAG_LIFESPAN, lifespanRemaining);
        nbt.setLong(TAG_IGNITED_AT, ignitedAt);
        if (!ships.isEmpty()) {
            NBTTagCompound shipsTag = new NBTTagCompound();
            for (int i = 0; i < ships.size(); i++) {
                shipsTag.setString(String.valueOf(i), ships.get(i));
            }
            nbt.setTag(TAG_SHIPS, shipsTag);
        }
        // the per-planet ore reserves are written only when mined.
        boolean anyReserve = false;
        for (MaterialReserve r : planetReserves) {
            if (r != null) {
                anyReserve = true;
                break;
            }
        }
        if (anyReserve) {
            NBTTagList reserves = new NBTTagList();
            for (MaterialReserve r : planetReserves) {
                NBTTagCompound entry = new NBTTagCompound();
                if (r != null) {
                    r.writeToNBT(entry);
                }
                reserves.appendTag(entry);
            }
            nbt.setTag(TAG_PLANET_RESERVES, reserves);
        }
        if (starFluidReserve != null) {
            NBTTagCompound reserveTag = new NBTTagCompound();
            starFluidReserve.writeToNBT(reserveTag);
            nbt.setTag(TAG_STAR_FLUID_RESERVE, reserveTag);
        }
        // scanned ripple indices are written only when present.
        if (!scannedRipples.isEmpty()) {
            int[] arr = new int[scannedRipples.size()];
            int i = 0;
            for (Integer v : scannedRipples) {
                arr[i++] = v;
            }
            nbt.setIntArray(TAG_RIPPLE_SCANNED, arr);
        }
        if (variableSpace != null && variableSpace.writtenCount() > 0) {
            nbt.setTag(TAG_VARIABLES, variableSpace.writeToNBT());
        }
        // the infrastructure satellite counts and decay are persisted only when present.
        if (infrastructure != null && !infrastructure.isEmpty()) {
            NBTTagCompound infraTag = new NBTTagCompound();
            infrastructure.writeToNBT(infraTag);
            nbt.setTag(TAG_INFRASTRUCTURE, infraTag);
        }
        // the star size and virtual orbit clock are always persisted.
        nbt.setDouble(TAG_STAR_SIZE, starSize);
        nbt.setLong(TAG_VIRTUAL_TIME, virtualTime);
        if (injectorBuffer != null && !injectorBuffer.isEmpty()) {
            NBTTagCompound bufferTag = new NBTTagCompound();
            injectorBuffer.writeToNBT(bufferTag);
            nbt.setTag(TAG_INJECTOR_BUFFER, bufferTag);
        }
    }

    /**
     * Deserialize a model from the given tag compound.
     *
     * @param nbt tag compound as written by {@link #writeToNBT(NBTTagCompound)} (may be empty).
     * @return the model, or null if the input is absent or corrupt (wrong format version, invalid enum, inconsistent
     *         ignited state).
     */
    public static VoidcraftUSS readFromNBT(NBTTagCompound nbt) {
        if (nbt == null || !nbt.hasKey(TAG_FORMAT) || nbt.getInteger(TAG_FORMAT) != NBT_FORMAT_VERSION) {
            return null;
        }
        int stateOrdinal = nbt.getInteger(TAG_STATE);
        if (stateOrdinal < 0 || stateOrdinal >= USSState.values().length) {
            return null;
        }
        USSState state = USSState.values()[stateOrdinal];
        if (state == USSState.COLD) {
            return cold();
        }
        // ignited models require every field to be present and consistent.
        int tier = nbt.getInteger(TAG_TIER);
        if (tier < USSConstants.MIN_TIER || tier > USSConstants.MAX_TIER) {
            return null;
        }
        if (!nbt.hasKey(TAG_STAR_TYPE)) {
            return null;
        }
        int starOrdinal = nbt.getInteger(TAG_STAR_TYPE);
        if (starOrdinal < 0 || starOrdinal >= USSStarType.values().length) {
            return null;
        }
        USSStarType starType = USSStarType.values()[starOrdinal];
        long lifespan = nbt.getLong(TAG_LIFESPAN);
        if (lifespan <= 0) {
            return null;
        }
        long ignitedAt = nbt.hasKey(TAG_IGNITED_AT) ? nbt.getLong(TAG_IGNITED_AT) : 0L;
        List<String> ships = new ArrayList<>();
        NBTTagCompound shipsTag = nbt.getCompoundTag(TAG_SHIPS);
        for (int i = 0; shipsTag.hasKey(String.valueOf(i)); i++) {
            String ship = shipsTag.getString(String.valueOf(i));
            if (!ship.isEmpty()) {
                ships.add(ship);
            }
        }
        // a null reserve entry means the planet has not been mined.
        List<MaterialReserve> reserves = new ArrayList<>();
        NBTTagList reservesTag = nbt.getTagList(TAG_PLANET_RESERVES, 10);
        for (int i = 0; i < reservesTag.tagCount(); i++) {
            NBTTagCompound entry = reservesTag.getCompoundTagAt(i);
            reserves.add(entry.hasNoTags() ? null : MaterialReserve.readFromNBT(entry));
        }
        // an absent fluid reserve tag means the star has not been siphoned.
        MaterialReserve starReserve = nbt.hasKey(TAG_STAR_FLUID_RESERVE)
            ? MaterialReserve.readFromNBT(nbt.getCompoundTag(TAG_STAR_FLUID_RESERVE))
            : null;
        java.util.Set<Integer> scanned = new java.util.TreeSet<>();
        int[] scannedArr = nbt.getIntArray(TAG_RIPPLE_SCANNED);
        for (int v : scannedArr) {
            scanned.add(v);
        }
        // an absent variable tag means a fresh empty space. Minecraft 1.7.10 uses tag type 10 for a list of compounds.
        // Tag type 9 returns an empty list.
        USSVariableSpace variables = USSVariableSpace
            .readFromNBT(nbt.hasKey(TAG_VARIABLES) ? nbt.getTagList(TAG_VARIABLES, 10) : null);
        // an absent infrastructure tag means empty progress.
        USSInfrastructure infrastructure = USSInfrastructure.readFromNBT(nbt.getCompoundTag(TAG_INFRASTRUCTURE));
        // absent stellar evolution tags use the fresh-system defaults. the defaults are size 0, clock 0, and an empty
        // injector buffer.
        double starSize = nbt.hasKey(TAG_STAR_SIZE) ? nbt.getDouble(TAG_STAR_SIZE) : 0.0;
        long virtualTime = nbt.hasKey(TAG_VIRTUAL_TIME) ? nbt.getLong(TAG_VIRTUAL_TIME) : 0L;
        CargoHold injectorBuffer = nbt.hasKey(TAG_INJECTOR_BUFFER)
            ? CargoHold.readFromNBT(nbt.getCompoundTag(TAG_INJECTOR_BUFFER))
            : CargoHold.of(USSConstants.INJECTOR_BUFFER_CAPACITY_UNITS);
        return new VoidcraftUSS(
            USSState.IGNITED,
            tier,
            starType,
            lifespan,
            ignitedAt,
            ships,
            reserves,
            starReserve,
            scanned,
            variables,
            infrastructure,
            starSize,
            virtualTime,
            injectorBuffer);
    }

    // endregion
}
