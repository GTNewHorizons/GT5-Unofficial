package gregtech.common.items.armor;

import java.awt.Color;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import gregtech.api.items.armor.MechArmorAugmentRegistries.Augments;

public final class MechArmorCosmetics {

    public static final String COLORS_TAG = "MechArmorColors";
    public static final String HIDDEN_TAG = "MechArmorHidden";
    public static final String LIGHTS_OFF_TAG = "MechArmorLightsOff";
    public static final int DEFAULT = -1;
    public static final float MIN_LIGHT_BRIGHTNESS = 0.35F;

    public enum Channel {

        MAIN("main"),
        MESH("mesh"),
        LIGHT("light");

        public static final Channel[] VALUES = values();

        private final String key;

        Channel(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }

        public String getTranslationKey() {
            return "gt.gui.mechArmorCosmetics." + key;
        }
    }

    private MechArmorCosmetics() {}

    public static int getColor(ItemStack stack, Channel channel) {
        NBTTagCompound colors = colors(stack);
        if (colors == null || !colors.hasKey(channel.key)) return DEFAULT;
        return colors.getInteger(channel.key) & 0xFFFFFF;
    }

    public static int[] getColors(ItemStack stack) {
        int[] colors = new int[Channel.VALUES.length];
        for (Channel channel : Channel.VALUES) colors[channel.ordinal()] = getColor(stack, channel);
        return colors;
    }

    public static void setColor(ItemStack stack, Channel channel, int color) {
        NBTTagCompound tag = stack.getTagCompound();
        if (color == DEFAULT) {
            NBTTagCompound colors = colors(stack);
            if (colors == null) return;
            colors.removeTag(channel.key);
            if (colors.hasNoTags()) tag.removeTag(COLORS_TAG);
            return;
        }
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        if (!tag.hasKey(COLORS_TAG)) tag.setTag(COLORS_TAG, new NBTTagCompound());
        int value = channel == Channel.LIGHT ? brightenLight(color) : color & 0xFFFFFF;
        tag.getCompoundTag(COLORS_TAG)
            .setInteger(channel.key, value);
    }

    public static boolean isHidden(ItemStack stack, Augments augment) {
        NBTTagCompound tag = stack != null ? stack.getTagCompound() : null;
        return tag != null && tag.hasKey(HIDDEN_TAG)
            && tag.getCompoundTag(HIDDEN_TAG)
                .getBoolean(augment.name());
    }

    public static boolean hasHidden(ItemStack stack) {
        NBTTagCompound tag = stack != null ? stack.getTagCompound() : null;
        return tag != null && tag.hasKey(HIDDEN_TAG);
    }

    public static void setHidden(ItemStack stack, Augments augment, boolean hidden) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            if (!hidden) return;
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        NBTTagCompound hiddenTag = tag.getCompoundTag(HIDDEN_TAG);
        if (hidden) hiddenTag.setBoolean(augment.name(), true);
        else hiddenTag.removeTag(augment.name());
        if (hiddenTag.hasNoTags()) tag.removeTag(HIDDEN_TAG);
        else tag.setTag(HIDDEN_TAG, hiddenTag);
    }

    public static boolean areLightsOff(ItemStack stack) {
        NBTTagCompound tag = stack != null ? stack.getTagCompound() : null;
        return tag != null && tag.getBoolean(LIGHTS_OFF_TAG);
    }

    public static void setLightsOff(ItemStack stack, boolean off) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            if (!off) return;
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        if (off) tag.setBoolean(LIGHTS_OFF_TAG, true);
        else tag.removeTag(LIGHTS_OFF_TAG);
    }

    public static void clear(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) return;
        tag.removeTag(COLORS_TAG);
        tag.removeTag(HIDDEN_TAG);
        tag.removeTag(LIGHTS_OFF_TAG);
    }

    public static int brightenLight(int color) {
        float[] hsb = Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null);
        if (hsb[2] >= MIN_LIGHT_BRIGHTNESS) return color & 0xFFFFFF;
        return Color.HSBtoRGB(hsb[0], hsb[1], MIN_LIGHT_BRIGHTNESS) & 0xFFFFFF;
    }

    private static NBTTagCompound colors(ItemStack stack) {
        NBTTagCompound tag = stack != null ? stack.getTagCompound() : null;
        return tag != null && tag.hasKey(COLORS_TAG) ? tag.getCompoundTag(COLORS_TAG) : null;
    }
}
