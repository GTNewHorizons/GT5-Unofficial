package gregtech.common.items.armor;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;

public final class MechArmorStyle {

    public static final String HELMET_TAG = "MechArmorHelmetStyle";
    public static final String SLEEVE_TAG = "MechArmorSleeveStyle";

    public enum Helmet {

        NO_VISOR("no_visor"),
        VISOR("visor"),
        FULL_HELM("full_helm");

        public static final Helmet[] VALUES = values();
        public static final Helmet DEFAULT = VISOR;

        private final String key;

        Helmet(String key) {
            this.key = key;
        }

        public String getTranslationKey() {
            return "gt.gui.mechArmorStyle.helmet." + key;
        }

        public String getLocalizedName() {
            return StatCollector.translateToLocal(getTranslationKey());
        }

        public Helmet next() {
            return VALUES[(ordinal() + 1) % VALUES.length];
        }
    }

    public enum Sleeves {

        NO_SLEEVES("no_sleeves"),
        SLEEVES("sleeves"),
        FULL_ARMS("full_arms");

        public static final Sleeves[] VALUES = values();
        public static final Sleeves DEFAULT = SLEEVES;

        private final String key;

        Sleeves(String key) {
            this.key = key;
        }

        public String getTranslationKey() {
            return "gt.gui.mechArmorStyle.sleeves." + key;
        }

        public String getLocalizedName() {
            return StatCollector.translateToLocal(getTranslationKey());
        }

        public Sleeves next() {
            return VALUES[(ordinal() + 1) % VALUES.length];
        }
    }

    private MechArmorStyle() {}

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
