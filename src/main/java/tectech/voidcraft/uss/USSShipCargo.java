package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import gregtech.api.enums.Materials;

/**
 * Stores deterministic cargo for a completed mission.
 *
 * <p>
 * Miner cargo contains registered planet ores weighted by selection weight and capped by the remaining reserve.
 *
 * <p>
 * Starlifter cargo contains produced star fluids with the same reserve cap.
 *
 * <p>
 * One to three of the three star materials are produced.
 *
 * <p>
 * Cargo on a ship uses abstract item and fluid entries.
 *
 * <p>
 * The item list tag is {@code vc_items}. The fluid list tag is {@code vc_fluids}.
 *
 * <p>
 * Delivery converts item entries to stacks of at most 64 items.
 *
 * <p>
 * Item stack conversion happens at the bay delivery method.
 *
 * <p>
 * Each item entry has {@code id}, {@code Damage}, {@code amount}, and an optional {@code material} name.
 *
 * <p>
 * Each fluid entry has {@code material} and {@code amount}. Fluid amounts are in millibuckets.
 *
 * <p>
 * Abstract item amounts are ints. Abstract fluid amounts are longs in millibuckets.
 *
 * <p>
 * The NBT Count byte and the 64-item stack cap apply only at delivery.
 *
 * <p>
 * Mining amounts come from {@link USSConstants#minerOreAmount(long)}.
 *
 * <p>
 * Siphoning amounts come from {@link USSConstants#starlifterPlasmaAmount(long)}.
 *
 * <p>
 * Fluid delivery is abstract in the bay.
 */
public final class USSShipCargo {

    /** The tag for the item list in a cargo compound. */
    public static final String TAG_ITEMS = "vc_items";

    /** The registry item id in an abstract item entry. */
    public static final String ENTRY_ID = "id";

    /** The item damage or metadata in an abstract item entry. */
    public static final String ENTRY_DAMAGE = "Damage";

    /** The abstract item amount as an int. */
    public static final String ENTRY_AMOUNT = "amount";

    /** The optional GT material name in an item entry. */
    public static final String ITEM_ENTRY_MATERIAL = "material";

    /** The tag for the fluid list in a cargo compound. */
    public static final String TAG_FLUIDS = "vc_fluids";

    /** The GT material name in an abstract fluid entry. */
    public static final String FLUID_ENTRY_MATERIAL = "material";

    /** The abstract fluid amount in millibuckets as a long. */
    public static final String FLUID_ENTRY_AMOUNT = "amount";

    private USSShipCargo() {
        throw new AssertionError("Static helpers");
    }

    /** Contains mining cargo and the updated reserve. */
    public static final class MinerResult {

        public final NBTTagCompound cargo;

        public final VoidcraftUSS.MaterialReserve newReserve;

        MinerResult(NBTTagCompound cargo, VoidcraftUSS.MaterialReserve newReserve) {
            this.cargo = cargo;
            this.newReserve = newReserve;
        }
    }

    /**
     * Returns cargo and the updated reserve for one planet.
     *
     * <p>
     * The reserve starts from {@code ore.amount * 1_000_000 * planetSize^2}.
     *
     * <p>
     * Each ore share is the base amount times weight divided by total weight, capped by the remaining reserve.
     *
     * @param planet         the planet definition
     * @param miningPower    the total mining power
     * @param currentReserve the current reserve, or null for initialization
     * @return the cargo and updated reserve
     */
    public static MinerResult minePlanet(USSPlanets.USSPlanet planet, long miningPower,
        VoidcraftUSS.MaterialReserve currentReserve) {
        if (planet == null || planet.definition == null) {
            return new MinerResult(
                new NBTTagCompound(),
                currentReserve != null ? currentReserve
                    : new VoidcraftUSS.MaterialReserve(new java.util.LinkedHashMap<>()));
        }
        List<USSPlanetOre> ores = planet.definition.getOres();
        if (ores == null || ores.isEmpty()) {
            return new MinerResult(
                new NBTTagCompound(),
                currentReserve != null ? currentReserve
                    : new VoidcraftUSS.MaterialReserve(new java.util.LinkedHashMap<>()));
        }

        VoidcraftUSS.MaterialReserve reserve = currentReserve != null ? currentReserve
            : VoidcraftUSS.MaterialReserve.fromPlanet(planet.definition, planet.scale);

        long base = USSConstants.minerOreAmount(miningPower);
        double totalWeight = 0.0;
        for (USSPlanetOre ore : ores) {
            totalWeight += Math.max(0.0, ore.getWeight());
        }
        if (totalWeight <= 0.0) {
            return new MinerResult(new NBTTagCompound(), reserve);
        }

        NBTTagList items = new NBTTagList();
        for (USSPlanetOre ore : ores) {
            Materials material = ore.getOreType();
            if (material == null || material == Materials._NULL || ore.getWeight() <= 0.0) {
                continue;
            }
            long share = (long) (base * (ore.getWeight() / totalWeight));
            long capped = Math.min(share, reserve.remaining(material));
            if (capped <= 0L) {
                continue;
            }
            NBTTagCompound entry = abstractEntry(material, capped);
            if (entry != null) {
                items.appendTag(entry);
            }
            reserve = reserve.mine(material, capped);
        }

        NBTTagCompound cargo = new NBTTagCompound();
        cargo.setTag(TAG_ITEMS, items);
        return new MinerResult(cargo, reserve);
    }

    /** Contains starlifter cargo and the updated reserve. */
    public static final class StarlifterResult {

        public final NBTTagCompound cargo;

        public final VoidcraftUSS.MaterialReserve newReserve;

        StarlifterResult(NBTTagCompound cargo, VoidcraftUSS.MaterialReserve newReserve) {
            this.cargo = cargo;
            this.newReserve = newReserve;
        }
    }

    /**
     * Returns fluid cargo and the updated reserve for one star.
     *
     * <p>
     * The reserve starts from {@code material.amount * 1_000_000 * starSize^2}.
     *
     * <p>
     * Each fluid share is the base amount times weight and {@code sqrt(starSize)}, capped by the remaining reserve.
     *
     * @param star           the star definition
     * @param starSize       the sampled star size
     * @param siphonPower    the total siphon power
     * @param currentReserve the current reserve, or null for initialization
     * @return the cargo and updated reserve
     */
    public static StarlifterResult siphonStar(USSStarDefinition star, double starSize, long siphonPower,
        VoidcraftUSS.MaterialReserve currentReserve) {
        VoidcraftUSS.MaterialReserve reserve = currentReserve != null ? currentReserve
            : VoidcraftUSS.MaterialReserve.fromStar(star, starSize);
        if (star == null) {
            return new StarlifterResult(new NBTTagCompound(), reserve);
        }

        long base = USSConstants.starlifterPlasmaAmount(siphonPower);
        double sizeFactor = Math.sqrt(Math.max(0.0, starSize));

        NBTTagList fluids = new NBTTagList();
        for (USSStarMaterial material : star.getMaterials()) {
            if (material == null || material.getMaterial() == null
                || material.getMaterial() == Materials._NULL
                || material.getAmount() <= 0L
                || material.getWeight() <= 0.0) {
                continue;
            }
            long share = (long) (base * material.getWeight() * sizeFactor);
            long capped = Math.min(share, reserve.remaining(material.getMaterial()));
            if (capped <= 0L) {
                continue;
            }
            fluids.appendTag(fluidEntry(material.getMaterial(), capped));
            reserve = reserve.mine(material.getMaterial(), capped);
        }

        NBTTagCompound cargo = new NBTTagCompound();
        cargo.setTag(TAG_FLUIDS, fluids);
        return new StarlifterResult(cargo, reserve);
    }

    /** Contains a filled container and the updated reserve. */
    public static final class HoldYield {

        public final CargoHold hold;

        public final VoidcraftUSS.MaterialReserve newReserve;

        HoldYield(CargoHold hold, VoidcraftUSS.MaterialReserve newReserve) {
            this.hold = hold;
            this.newReserve = newReserve;
        }
    }

    /**
     * Returns the filled container and the updated planet reserve.
     *
     * <p>
     * The reserve decreases only by cargo accepted by the container.
     *
     * @param planet         the planet definition
     * @param miningPower    the total mining power
     * @param currentReserve the current reserve, or null for initialization
     * @param hold           the destination container, or null
     * @return the filled container and updated reserve
     */
    public static HoldYield mineIntoHold(USSPlanets.USSPlanet planet, long miningPower,
        VoidcraftUSS.MaterialReserve currentReserve, CargoHold hold) {
        if (planet == null || planet.definition == null || hold == null) {
            return new HoldYield(
                hold,
                currentReserve != null ? currentReserve
                    : new VoidcraftUSS.MaterialReserve(new java.util.LinkedHashMap<>()));
        }
        VoidcraftUSS.MaterialReserve initial = currentReserve != null ? currentReserve
            : VoidcraftUSS.MaterialReserve.fromPlanet(planet.definition, planet.scale);
        MinerResult mined = minePlanet(planet, miningPower, initial);
        CargoHold filled = fillHold(hold, mined.cargo);
        VoidcraftUSS.MaterialReserve reserve = initial;
        java.util.Set<Materials> seen = new java.util.LinkedHashSet<>();
        NBTTagList items = readItems(mined.cargo);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound entry = items.getCompoundTagAt(i);
            Materials material = entry == null ? null : Materials.get(entry.getString(ITEM_ENTRY_MATERIAL));
            if (material == null || material == Materials._NULL || !seen.add(material)) {
                continue;
            }
            long accepted = filled.itemsOf(material) - hold.itemsOf(material);
            if (accepted > 0L) {
                reserve = reserve.mine(material, accepted);
            }
        }
        return new HoldYield(filled, reserve);
    }

    /**
     * Returns the filled container and the updated star reserve.
     *
     * <p>
     * The reserve decreases only by fluid accepted by the container.
     *
     * @param star           the star definition
     * @param starSize       the sampled star size
     * @param siphonPower    the total siphon power
     * @param currentReserve the current reserve, or null for initialization
     * @param hold           the destination container, or null
     * @return the filled container and updated reserve
     */
    public static HoldYield siphonIntoHold(USSStarDefinition star, double starSize, long siphonPower,
        VoidcraftUSS.MaterialReserve currentReserve, CargoHold hold) {
        VoidcraftUSS.MaterialReserve initial = currentReserve != null ? currentReserve
            : VoidcraftUSS.MaterialReserve.fromStar(star, starSize);
        if (star == null || hold == null) {
            return new HoldYield(hold, initial);
        }
        StarlifterResult siphoned = siphonStar(star, starSize, siphonPower, initial);
        CargoHold filled = fillHold(hold, siphoned.cargo);
        VoidcraftUSS.MaterialReserve reserve = initial;
        java.util.Set<Materials> seen = new java.util.LinkedHashSet<>();
        NBTTagList fluids = readFluids(siphoned.cargo);
        for (int i = 0; i < fluids.tagCount(); i++) {
            NBTTagCompound entry = fluids.getCompoundTagAt(i);
            Materials material = entry == null ? null : Materials.get(entry.getString(FLUID_ENTRY_MATERIAL));
            if (material == null || material == Materials._NULL || !seen.add(material)) {
                continue;
            }
            long accepted = filled.fluidsOf(material) - hold.fluidsOf(material);
            if (accepted > 0L) {
                reserve = reserve.mine(material, accepted);
            }
        }
        return new HoldYield(filled, reserve);
    }

    private static NBTTagCompound fluidEntry(Materials material, long amountMiliBuckets) {
        NBTTagCompound entry = new NBTTagCompound();
        entry.setString(FLUID_ENTRY_MATERIAL, material.getName());
        entry.setLong(FLUID_ENTRY_AMOUNT, Math.max(0L, amountMiliBuckets));
        return entry;
    }

    private static NBTTagCompound abstractEntry(Materials material, long amount) {
        ItemStack one = material.getDust(1);
        if (one == null) {
            return null;
        }
        NBTTagCompound entry = new NBTTagCompound();
        entry.setShort(ENTRY_ID, (short) Item.getIdFromItem(one.getItem()));
        entry.setShort(ENTRY_DAMAGE, (short) one.getItemDamage());
        entry.setInteger(ENTRY_AMOUNT, (int) Math.max(0L, amount));
        entry.setString(ITEM_ENTRY_MATERIAL, material.getName());
        return entry;
    }

    /**
     * Returns a container filled with abstract cargo.
     *
     * <p>
     * Capacity clamps each accepted entry.
     *
     * <p>
     * An item key uses the material name when present and the item id plus damage otherwise.
     *
     * @param hold  the container, or null
     * @param cargo the abstract cargo, or null
     * @return the updated container
     */
    public static CargoHold fillHold(CargoHold hold, NBTTagCompound cargo) {
        if (hold == null || cargo == null) {
            return hold;
        }
        CargoHold next = hold;
        NBTTagList items = readItems(cargo);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound entry = items.getCompoundTagAt(i);
            if (entry == null) {
                continue;
            }
            long amount = Math.max(0L, entry.getInteger(ENTRY_AMOUNT));
            if (amount <= 0L) {
                continue;
            }
            String key = entry.hasKey(ITEM_ENTRY_MATERIAL) ? entry.getString(ITEM_ENTRY_MATERIAL) : "";
            if (key.isEmpty()) {
                Item item = Item.getItemById(entry.getShort(ENTRY_ID));
                if (item == null) {
                    continue;
                }
                key = USSItemCargo.keyOf(new ItemStack(item, 1, entry.getShort(ENTRY_DAMAGE)));
            }
            if (key == null || key.isEmpty()) {
                continue;
            }
            next = next.addItem(key, amount);
        }
        NBTTagList fluids = readFluids(cargo);
        for (int i = 0; i < fluids.tagCount(); i++) {
            NBTTagCompound entry = fluids.getCompoundTagAt(i);
            if (entry == null) {
                continue;
            }
            long amount = Math.max(0L, entry.getLong(FLUID_ENTRY_AMOUNT));
            Materials material = Materials.get(entry.getString(FLUID_ENTRY_MATERIAL));
            if (amount <= 0L || material == null || material == Materials._NULL) {
                continue;
            }
            next = next.addFluids(material, amount);
        }
        return next;
    }

    /**
     * Returns abstract cargo derived from a container.
     *
     * @param hold the container, or null for empty cargo
     * @return the cargo compound with {@code vc_items} and {@code vc_fluids}
     */
    public static NBTTagCompound cargoFromHold(CargoHold hold) {
        NBTTagCompound cargo = new NBTTagCompound();
        if (hold == null) {
            return cargo;
        }
        NBTTagList items = new NBTTagList();
        for (Map.Entry<String, Long> e : hold.getItems()
            .entrySet()) {
            NBTTagCompound entry = USSItemCargo.abstractEntry(e.getKey(), e.getValue());
            if (entry != null) {
                items.appendTag(entry);
            }
        }
        NBTTagList fluids = new NBTTagList();
        for (Map.Entry<Materials, Long> e : hold.getFluids()
            .entrySet()) {
            fluids.appendTag(fluidEntry(e.getKey(), e.getValue()));
        }
        cargo.setTag(TAG_ITEMS, items);
        cargo.setTag(TAG_FLUIDS, fluids);
        return cargo;
    }

    /**
     * Returns the item list from a cargo compound.
     *
     * @param cargo the cargo compound, or null
     * @return the item list, empty when absent
     */
    public static NBTTagList readItems(NBTTagCompound cargo) {
        if (cargo == null || !cargo.hasKey(TAG_ITEMS)) {
            return new NBTTagList();
        }
        return cargo.getTagList(TAG_ITEMS, 10);
    }

    /**
     * Returns item stacks for abstract entries.
     *
     * <p>
     * Unresolvable item ids are skipped.
     *
     * @param entries the abstract entry list, or null
     * @return stacks of at most 64 items
     */
    public static List<ItemStack> toStacks(NBTTagList entries) {
        List<ItemStack> stacks = new ArrayList<>();
        if (entries == null) {
            return stacks;
        }
        for (int i = 0; i < entries.tagCount(); i++) {
            NBTTagCompound entry = entries.getCompoundTagAt(i);
            if (entry == null) {
                continue;
            }
            Item item = Item.getItemById(entry.getShort(ENTRY_ID));
            if (item == null) {
                continue;
            }
            int damage = entry.getShort(ENTRY_DAMAGE);
            int amount = Math.max(0, entry.getInteger(ENTRY_AMOUNT));
            while (amount > 0) {
                int take = Math.min(64, amount);
                stacks.add(new ItemStack(item, take, damage));
                amount -= take;
            }
        }
        return stacks;
    }

    /**
     * Returns the fluid list from a cargo compound.
     *
     * @param cargo the cargo compound, or null
     * @return the fluid list, empty when absent
     */
    public static NBTTagList readFluids(NBTTagCompound cargo) {
        if (cargo == null || !cargo.hasKey(TAG_FLUIDS)) {
            return new NBTTagList();
        }
        return cargo.getTagList(TAG_FLUIDS, 10);
    }

}
