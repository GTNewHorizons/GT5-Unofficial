package tectech.voidcraft.uss;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.jetbrains.annotations.Nullable;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.objects.ItemData;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import tectech.voidcraft.item.ItemVoidcraftCovers;
import tectech.voidcraft.item.ItemVoidcraftInfraComponent;
import tectech.voidcraft.item.ItemVoidcraftSatellite;
import tectech.voidcraft.loader.VoidcraftLoader;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftCoverComponent;
import tectech.voidcraft.ship.VoidcraftCoverRegistry;

/** Cargo item keys are mapped to Forge item stacks at the cargo boundaries. */
public final class USSItemCargo {

    private USSItemCargo() {
        throw new AssertionError("Static helpers");
    }

    /**
     * @param stack the stack on the gateway's input side
     */
    public static String keyOf(ItemStack stack) {
        if (GTUtility.isStackInvalid(stack) || stack.hasTagCompound()) {
            return null;
        }
        if (stack.getItem() == ItemVoidcraftSatellite.INSTANCE) {
            return USSInfra.KEY_POWER_SATELLITE;
        }
        int infraType = ItemVoidcraftInfraComponent.typeOf(stack);
        if (infraType != -1) {
            String key = USSInfra.componentKey(infraType);
            if (key != null) {
                return key;
            }
        }
        if (GTUtility.areStacksEqual(ItemList.Field_Generator_UMV.get(1L), stack)) {
            return USSConstants.FIELD_GENERATOR_UMV;
        }
        if (GTUtility.areStacksEqual(ItemList.Field_Generator_UXV.get(1L), stack)) {
            return USSConstants.FIELD_GENERATOR_UXV;
        }
        for (VoidcraftComponent component : VoidcraftComponent.values()) {
            ItemStack blockStack = VoidcraftLoader.blockItem(component);
            if (blockStack != null && GTUtility.areStacksEqual(blockStack, stack)) {
                return "block." + component.name();
            }
        }
        VoidcraftCoverComponent cover = VoidcraftCoverRegistry.byStack(stack);
        if (cover != null) {
            return "cover." + cover.name();
        }
        ItemData data = GTOreDictUnificator.getAssociation(stack);
        if (data != null && data.mPrefix == OrePrefixes.dust
            && data.mMaterial != null
            && data.mMaterial.mMaterial != null) {
            return data.mMaterial.mMaterial.getName();
        }
        String registryName = Item.itemRegistry.getNameForObject(stack.getItem());
        if (registryName == null) {
            return null;
        }
        return registryName + ":" + stack.getItemDamage();
    }

    /**
     * @param key    the cargo container's item key (null / empty → null)
     * @param amount the amount (≤ 0 → null)
     */
    @Nullable
    public static ItemStack stackOf(String key, long amount) {
        if (key == null || key.isEmpty() || amount <= 0L) {
            return null;
        }
        int size = (int) Math.min(Integer.MAX_VALUE, amount);
        try {
            if (USSInfra.KEY_POWER_SATELLITE.equals(key)) {
                return ItemVoidcraftSatellite.stack(size);
            }
            if (USSInfra.KEY_INJECTOR_COMPONENT.equals(key)) {
                return sized(ItemVoidcraftInfraComponent.stack(USSInfraBuild.INJECTOR), size);
            }
            if (USSInfra.KEY_STABILIZER_COMPONENT.equals(key)) {
                return sized(ItemVoidcraftInfraComponent.stack(USSInfraBuild.STABILIZER), size);
            }
            if (USSInfra.KEY_LENS_COMPONENT.equals(key)) {
                return sized(ItemVoidcraftInfraComponent.stack(USSInfraBuild.LENS), size);
            }
            if (USSConstants.FIELD_GENERATOR_UMV.equals(key)) {
                return ItemList.Field_Generator_UMV.get(amount);
            }
            if (USSConstants.FIELD_GENERATOR_UXV.equals(key)) {
                return ItemList.Field_Generator_UXV.get(amount);
            }
            if (key.startsWith("block.")) {
                ItemStack block = VoidcraftLoader.blockItem(VoidcraftComponent.valueOf(key.substring(6)));
                return block == null ? null : sized(block, size);
            }
            if (key.startsWith("cover.")) {
                return new ItemStack(
                    ItemVoidcraftCovers.INSTANCE,
                    size,
                    VoidcraftCoverComponent.valueOf(key.substring(6))
                        .getId());
            }
            int sep = key.lastIndexOf(':');
            if (sep > 0 && sep < key.length() - 1) {
                int meta;
                try {
                    meta = Integer.parseInt(key.substring(sep + 1));
                } catch (NumberFormatException e) {
                    return null;
                }
                Item item = (Item) Item.itemRegistry.getObject(key.substring(0, sep));
                return item == null ? null : new ItemStack(item, size, meta);
            }
            Materials material = Materials.get(key);
            return material == null || material == Materials._NULL ? null : material.getDust(size);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * @param key    the cargo container's item key
     * @param amount the amount on board
     */
    @Nullable
    public static NBTTagCompound abstractEntry(String key, long amount) {
        if (key == null || key.isEmpty() || amount <= 0L) {
            return null;
        }
        ItemStack one = stackOf(key, 1L);
        if (one == null) {
            return null;
        }
        NBTTagCompound entry = new NBTTagCompound();
        entry.setShort(USSShipCargo.ENTRY_ID, (short) Item.getIdFromItem(one.getItem()));
        entry.setShort(USSShipCargo.ENTRY_DAMAGE, (short) one.getItemDamage());
        entry.setInteger(USSShipCargo.ENTRY_AMOUNT, (int) Math.min(Integer.MAX_VALUE, amount));
        Materials material = Materials.get(key);
        if (material != null && material != Materials._NULL) {
            entry.setString(USSShipCargo.ITEM_ENTRY_MATERIAL, material.getName());
        }
        return entry;
    }

    private static ItemStack sized(ItemStack one, int size) {
        ItemStack out = one.copy();
        out.stackSize = size;
        return out;
    }
}
