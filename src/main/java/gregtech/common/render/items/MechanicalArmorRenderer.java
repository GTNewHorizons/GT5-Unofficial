package gregtech.common.render.items;

import java.awt.Color;
import java.util.Arrays;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.gtnhlib.color.ColorResource;

import gregtech.api.items.armor.ArmorState;
import gregtech.api.items.armor.ArmorStateCache;
import gregtech.api.items.armor.AugmentIconSlot;
import gregtech.api.items.armor.MechArmorAugmentRegistries.ArmorType;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Augments;
import gregtech.api.util.ColorUtils;
import gregtech.common.items.armor.MechArmorBase;
import gregtech.common.items.armor.MechArmorCosmetics;
import gregtech.common.render.GTRenderUtil;

public class MechanicalArmorRenderer implements IItemRenderer {

    private static final long ANIMATION_MILLIS = 60_000L;

    private static final ColorResource[] CORE_COLORS = { ColorUtils.mechArmorCore1, ColorUtils.mechArmorCore2,
        ColorUtils.mechArmorCore3, ColorUtils.mechArmorCore4 };

    private final Augments[] slotIcons = new Augments[AugmentIconSlot.VALUES.length];

    @Override
    public boolean handleRenderType(final ItemStack item, final ItemRenderType type) {
        return type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON
            || type == ItemRenderType.INVENTORY
            || type == ItemRenderType.ENTITY;
    }

    @Override
    public boolean shouldUseRenderHelper(final ItemRenderType type, final ItemStack item,
        final ItemRendererHelper helper) {
        return type == ItemRenderType.ENTITY && helper == ItemRendererHelper.ENTITY_BOBBING
            || (helper == ItemRendererHelper.ENTITY_ROTATION && Minecraft.getMinecraft().gameSettings.fancyGraphics);

    }

    @Override
    public void renderItem(final ItemRenderType type, final ItemStack item, final Object... data) {
        if (!(item.getItem() instanceof MechArmorBase armorItem)) return;

        IIcon baseLayer = item.getIconIndex();
        IIcon coreLayer = armorItem.getCoreIcon();
        IIcon frameLayer = armorItem.getFrameIcon();

        if (baseLayer == null || coreLayer == null) {
            return;
        }

        ArmorState state = ArmorStateCache.get(item);

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_ALPHA_TEST);

        GTRenderUtil.renderItem(type, baseLayer);

        if (state != null) {
            float ticks = (Minecraft.getSystemTime() % ANIMATION_MILLIS) / 50F;

            if (state.frame != null) {
                int main = MechArmorCosmetics.getColor(item, MechArmorCosmetics.Channel.MAIN);
                if (main != MechArmorCosmetics.DEFAULT) {
                    GL11.glColor4f(
                        Math.min(1F, (main >> 16 & 0xFF) / 210F),
                        Math.min(1F, (main >> 8 & 0xFF) / 210F),
                        Math.min(1F, (main & 0xFF) / 210F),
                        1);
                } else {
                    float[] glow = glowColor(state.frame.getColor(), ticks);
                    GL11.glColor4f(0.38F * glow[0] + 0.62F, 0.38F * glow[1] + 0.62F, 0.38F * glow[2] + 0.62F, 1);
                }
                GTRenderUtil.renderItem(type, frameLayer);
                GL11.glColor4f(1, 1, 1, 1);
            }

            if (state.core != null) {
                renderCore(type, item, armorItem, state.core.getTier(), ticks, state.frame != null);
            }

            renderAugmentIcons(type, state, armorItem.getArmorType());
        }
        GL11.glDisable(GL11.GL_BLEND);
    }

    private void renderAugmentIcons(ItemRenderType type, ArmorState state, ArmorType armorType) {
        Arrays.fill(slotIcons, null);
        for (Augments augment : state.augments.values()) {
            IIcon icon = augment.getTexture(armorType);
            if (icon == null) continue;
            AugmentIconSlot slot = augment.getIconSlot(armorType);
            if (slot == null) {
                GTRenderUtil.renderItem(type, icon);
                continue;
            }
            Augments current = slotIcons[slot.ordinal()];
            if (current == null || outranks(augment, current, armorType)) slotIcons[slot.ordinal()] = augment;
        }
        for (Augments augment : slotIcons) {
            if (augment != null) GTRenderUtil.renderItem(type, augment.getTexture(armorType));
        }
    }

    private static boolean outranks(Augments augment, Augments other, ArmorType armorType) {
        int priority = augment.getIconPriority(armorType);
        int otherPriority = other.getIconPriority(armorType);
        return priority != otherPriority ? priority > otherPriority : augment.ordinal() < other.ordinal();
    }

    private static void renderCore(ItemRenderType type, ItemStack item, MechArmorBase armorItem, int tier, float ticks,
        boolean framed) {
        int coreColor = CORE_COLORS[MathHelper.clamp_int(tier, 1, CORE_COLORS.length) - 1].getColor();
        float[] core = { (coreColor >> 16 & 0xFF) / 255F, (coreColor >> 8 & 0xFF) / 255F, (coreColor & 0xFF) / 255F };
        float level = 1F;
        float boost = 0F;
        if (tier == 3) {
            boost = heartbeat(ticks);
            level = 0.8F + 0.2F * boost;
        }
        GL11.glColor4f(
            Math.min(1F, core[0] * level + 0.25F * boost),
            Math.min(1F, core[1] * level + 0.25F * boost),
            Math.min(1F, core[2] * level + 0.25F * boost),
            1);
        GTRenderUtil.renderItem(type, armorItem.getCoreIcon());
        GL11.glColor4f(1, 1, 1, 1);

        IIcon overlay = switch (tier) {
            case 2 -> armorItem.getCoreQuantumIcon();
            case 4 -> armorItem.getCoreSingularityIcon();
            default -> null;
        };
        if (overlay != null) GTRenderUtil.renderItem(type, overlay);
        if (tier != 4) GTRenderUtil.renderItem(type, armorItem.getCoreShineIcon());

        IIcon visor = armorItem.getVisorIcon();
        if (visor != null && framed && !MechArmorCosmetics.areLightsOff(item)) {
            int light = MechArmorCosmetics.getColor(item, MechArmorCosmetics.Channel.LIGHT);
            int tint = light != MechArmorCosmetics.DEFAULT ? light : ColorUtils.mechArmorVisor.getColor();
            GL11.glColor4f((tint >> 16 & 0xFF) / 255F, (tint >> 8 & 0xFF) / 255F, (tint & 0xFF) / 255F, 1);
            GTRenderUtil.renderItem(type, visor);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static float heartbeat(float ticks) {
        float beat = ticks % 240F;
        float boost = 0F;
        if (beat < 14F) boost = MathHelper.sin((float) Math.PI * beat / 14F);
        if (beat >= 20F && beat < 36F) {
            boost = Math.max(boost, 0.7F * MathHelper.sin((float) Math.PI * (beat - 20F) / 16F));
        }
        return boost * 0.75F;
    }

    private static float[] glowColor(short[] color, float ticks) {
        float r, g, b;
        if (color[0] == 255 && color[1] == 255 && color[2] == 255) {
            int rgb = Color.HSBtoRGB((ticks % 150F) / 150F, 1F, 1F);
            r = (rgb >> 16 & 0xFF) / 255F;
            g = (rgb >> 8 & 0xFF) / 255F;
            b = (rgb & 0xFF) / 255F;
        } else {
            r = color[0] / 255F;
            g = color[1] / 255F;
            b = color[2] / 255F;
        }
        float max = Math.max(r, Math.max(g, Math.max(b, 1F / 255F)));
        return new float[] { r / max, g / max, b / max };
    }
}
