package gregtech.api.registries;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.common.items.MetaGeneratedItem01;
import gregtech.common.items.MetaGeneratedItem03;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

public class RemovedMetaRegistry {

    private static final Short2ObjectOpenHashMap<IntOpenHashSet> _registry = new Short2ObjectOpenHashMap<>();
    private static final Short2ObjectOpenHashMap<Int2ObjectOpenHashMap<ItemStack>> _remaps = new Short2ObjectOpenHashMap<>();
    private static boolean _remapsInitialized;

    public static void init() {
        _registry.clear();
        // Muffler Upgrade (IDMetaItem01 = 727)
        addItem((short) Item.getIdFromItem(MetaGeneratedItem01.INSTANCE), MetaGeneratedItem01.INSTANCE.mOffset + 727);
        _remaps.clear();
        _remapsInitialized = false;
    }

    public static void remap(NBTTagCompound tag) {
        initRemaps();
        Int2ObjectOpenHashMap<ItemStack> remaps = _remaps.get(tag.getShort("id"));
        if (remaps == null) return;
        ItemStack replacement = remaps.get(tag.getInteger("Damage"));
        if (replacement == null) return;
        tag.setShort("id", (short) Item.getIdFromItem(replacement.getItem()));
        tag.setInteger("Damage", replacement.getItemDamage());
    }

    private static void initRemaps() {
        if (_remapsInitialized || MetaGeneratedItem01.INSTANCE == null
            || MetaGeneratedItem03.INSTANCE == null
            || !ItemList.Glial_Cell.hasBeenSet()) return;
        ItemStack psycofluxCell = Materials.PsycofluxSubstrate.getCells(1);
        ItemStack glialCell = ItemList.Glial_Cell.get(1);
        if (psycofluxCell == null || glialCell == null) return;
        _remapsInitialized = true;
        short metaItem01 = (short) Item.getIdFromItem(MetaGeneratedItem01.INSTANCE);
        short metaItem03 = (short) Item.getIdFromItem(MetaGeneratedItem03.INSTANCE);
        // Cells of the removed bio growth mediums
        addRemap(metaItem01, 30_603, psycofluxCell);
        addRemap(metaItem01, 30_604, psycofluxCell);
        // Removed bio cells
        addRemap(metaItem03, 32_076, glialCell);
    }

    private static void addRemap(short itemID, int meta, ItemStack replacement) {
        _remaps.computeIfAbsent(itemID, key -> new Int2ObjectOpenHashMap<>())
            .put(meta, replacement);
    }

    /**
     *
     * @param itemID item id to be removed
     * @param meta   metadata value of item to be removed
     */
    private static void addItem(short itemID, int meta) {
        var key = _registry.computeIfAbsent(itemID, (key1 -> new IntOpenHashSet()));
        key.add(meta);
    }

    /**
     * @param itemID
     * @param meta
     * @return if itemID + meta is in registry
     */
    public static boolean contains(short itemID, int meta) {
        if (!_registry.containsKey(itemID)) return false;

        return _registry.get(itemID)
            .contains(meta);
    }
}
