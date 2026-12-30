package gregtech.common.items.armor;

import java.util.EnumSet;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import gregtech.api.items.armor.MechArmorAugmentRegistries.ArmorType;

public final class MechArmorStyle {

    public static final String HELMET_TAG = "MechArmorHelmetStyle";
    public static final String SLEEVE_TAG = "MechArmorSleeveStyle";
    public static final String REMOVED_PARTS_TAG = "MechArmorRemovedParts";

    public interface Style {

        String getTranslationKey();
    }

    public enum Helmet implements Style {

        NO_VISOR("no_visor"),
        VISOR("visor"),
        FULL_HELM("full_helm");

        public static final Helmet[] VALUES = values();
        public static final Helmet DEFAULT = VISOR;

        private final String key;

        Helmet(String key) {
            this.key = key;
        }

        @Override
        public String getTranslationKey() {
            return "gt.gui.mechArmorStyle.helmet." + key;
        }
    }

    public enum Sleeves implements Style {

        NO_SLEEVES("no_sleeves"),
        SLEEVES("sleeves"),
        FULL_ARMS("full_arms");

        public static final Sleeves[] VALUES = values();
        public static final Sleeves DEFAULT = SLEEVES;

        private final String key;

        Sleeves(String key) {
            this.key = key;
        }

        @Override
        public String getTranslationKey() {
            return "gt.gui.mechArmorStyle.sleeves." + key;
        }
    }

    public enum Part implements Style {

        FIN("fin", ArmorType.Helmet),
        SPINE("spine", ArmorType.Chestplate),
        KNEES("knees", ArmorType.Leggings),
        TOES("toes", ArmorType.Boots);

        public static final Part[] VALUES = values();

        private final String key;
        private final ArmorType armorType;

        Part(String key, ArmorType armorType) {
            this.key = key;
            this.armorType = armorType;
        }

        public ArmorType getArmorType() {
            return armorType;
        }

        @Override
        public String getTranslationKey() {
            return "gt.gui.mechArmorStyle.part." + key;
        }
    }

    private MechArmorStyle() {}

    public static boolean isPartRemoved(ItemStack stack, Part part) {
        NBTTagCompound tag = stack != null ? stack.getTagCompound() : null;
        return tag != null && tag.hasKey(REMOVED_PARTS_TAG)
            && tag.getCompoundTag(REMOVED_PARTS_TAG)
                .getBoolean(part.key);
    }

    public static Set<Part> getRemovedParts(ItemStack stack) {
        Set<Part> removed = EnumSet.noneOf(Part.class);
        for (Part part : Part.VALUES) {
            if (isPartRemoved(stack, part)) removed.add(part);
        }
        return removed;
    }

    public static void setPartRemoved(ItemStack stack, Part part, boolean removed) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            if (!removed) return;
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        NBTTagCompound parts = tag.getCompoundTag(REMOVED_PARTS_TAG);
        if (removed) parts.setBoolean(part.key, true);
        else parts.removeTag(part.key);
        if (parts.hasNoTags()) tag.removeTag(REMOVED_PARTS_TAG);
        else tag.setTag(REMOVED_PARTS_TAG, parts);
    }

    public static Helmet getHelmet(ItemStack stack) {
        NBTTagCompound tag = stack != null ? stack.getTagCompound() : null;
        if (tag == null || !tag.hasKey(HELMET_TAG)) return Helmet.DEFAULT;
        int index = tag.getByte(HELMET_TAG);
        return index >= 0 && index < Helmet.VALUES.length ? Helmet.VALUES[index] : Helmet.DEFAULT;
    }

    public static Sleeves getSleeves(ItemStack stack) {
        NBTTagCompound tag = stack != null ? stack.getTagCompound() : null;
        if (tag == null || !tag.hasKey(SLEEVE_TAG)) return Sleeves.DEFAULT;
        int index = tag.getByte(SLEEVE_TAG);
        return index >= 0 && index < Sleeves.VALUES.length ? Sleeves.VALUES[index] : Sleeves.DEFAULT;
    }

    public static void setHelmet(ItemStack stack, Helmet style) {
        setStyle(stack, HELMET_TAG, style.ordinal(), style == Helmet.DEFAULT);
    }

    public static void setSleeves(ItemStack stack, Sleeves style) {
        setStyle(stack, SLEEVE_TAG, style.ordinal(), style == Sleeves.DEFAULT);
    }

    private static void setStyle(ItemStack stack, String key, int value, boolean isDefault) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            if (isDefault) return;
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        if (isDefault) tag.removeTag(key);
        else tag.setByte(key, (byte) value);
    }
}
