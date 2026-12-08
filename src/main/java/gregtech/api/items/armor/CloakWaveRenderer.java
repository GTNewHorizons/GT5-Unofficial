package gregtech.api.items.armor;

import java.nio.DoubleBuffer;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.ForgeHooksClient;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.items.armor.ModelMechArmor;

@SideOnly(Side.CLIENT)
public final class CloakWaveRenderer {

    private static final float WAVE_TICKS = 24.0F;
    private static final float MODEL_SCALE = 0.9375F;
    private static final float MODEL_Y_OFFSET = -1.5078125F;
    private static final float PIXEL = 0.0625F;

    private static final float FEET_Y = 1.5F;
    private static final float TILT = 0.35F;
    private static final float GRADIENT = 0.4375F;
    private static final int SLICES = 5;
    private static final float RIPPLE = 0.03F;
    private static final float GLOW_STRENGTH = 0.85F;
    private static final float GLOW_R = 0.75F;
    private static final float GLOW_G = 0.92F;
    private static final float GLOW_B = 1.0F;
    private static final float FRONT_START = -GRADIENT - 0.25F;
    private static final float FRONT_END = 2.3F;
    private static final short[] NO_FRAME_COLOR = { -1 };
    private static final float TILT_REACH = 0.2F;
    private static final float[] BODY_HEIGHTS = { 0.0F, 2.1F };
    private static final float[][] SLOT_HEIGHTS = { { 1.4F, 2.15F }, { 0.65F, 2.1F }, { 0.3F, 1.6F },
        { -0.1F, 0.85F } };

    private static final ModelBiped BODY = new ModelBiped(0.0F);
    private static final ModelBiped ARMOR_MAIN = new ModelBiped(1.0F);
    private static final ModelBiped ARMOR_LEGS = new ModelBiped(0.5F);
    private static final DoubleBuffer CLIP = BufferUtils.createDoubleBuffer(4);

    private static final Map<EntityPlayer, WaveState> STATES = new WeakHashMap<>();

    private static float partialTicks;
    private static float swing, swingAmount, age, headYaw, pitch;

    private CloakWaveRenderer() {}

    private static final class WaveState {

        private boolean cloaked;
        private float changedAt;

        private WaveState(boolean cloaked, float changedAt) {
            this.cloaked = cloaked;
            this.changedAt = changedAt;
        }
    }

    public static void setPartialTicks(float ticks) {
        partialTicks = ticks;
    }

    public static boolean renderWave(AbstractClientPlayer player, boolean cloaked, double x, double y, double z) {
        float now = player.worldObj.getTotalWorldTime() + partialTicks;

        WaveState state = STATES.get(player);
        if (state == null) {
            STATES.put(player, new WaveState(cloaked, now - WAVE_TICKS));
            return false;
        }
        if (state.cloaked != cloaked) {
            state.cloaked = cloaked;
            state.changedAt = now;
        }

        float progress = (now - state.changedAt) / WAVE_TICKS;
        if (progress < 0.0F || progress >= 1.0F) return false;

        float covered = cloaked ? progress : 1.0F - progress;
        draw(player, x, y, z, FRONT_START + covered * (FRONT_END - FRONT_START));
        return true;
    }

    private static void draw(AbstractClientPlayer player, double x, double y, double z, float front) {
        float bodyYaw = lerpAngle(player.prevRenderYawOffset, player.renderYawOffset);
        swing = player.limbSwing - player.limbSwingAmount * (1.0F - partialTicks);
        swingAmount = Math.min(
            1.0F,
            player.prevLimbSwingAmount + (player.limbSwingAmount - player.prevLimbSwingAmount) * partialTicks);
        age = player.ticksExisted + partialTicks;
        headYaw = lerpAngle(player.prevRotationYawHead, player.rotationYawHead) - bodyYaw;
        pitch = lerpAngle(player.prevRotationPitch, player.rotationPitch);

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(180.0F - bodyYaw, 0.0F, 1.0F, 0.0F);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glScalef(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE);
        GL11.glTranslatef(0.0F, MODEL_Y_OFFSET, 0.0F);
        GL11.glEnable(GL11.GL_CLIP_PLANE0);

        TextureManager textures = Minecraft.getMinecraft()
            .getTextureManager();

        textures.bindTexture(player.getLocationSkin());
        drawLayer(BODY, player, front, BODY_HEIGHTS);

        for (int pass = 0; pass < 4; pass++) {
            ItemStack stack = player.inventory.armorItemInSlot(3 - pass);
            if (stack == null || !(stack.getItem() instanceof ItemArmor)) continue;
            if (SLOT_HEIGHTS[pass][1] < front - TILT_REACH) continue;

            ModelBiped model = ForgeHooksClient.getArmorModel(player, stack, pass, pass == 2 ? ARMOR_LEGS : ARMOR_MAIN);
            model.bipedHead.showModel = pass == 0;
            model.bipedHeadwear.showModel = pass == 0;
            model.bipedBody.showModel = pass == 1 || pass == 2;
            model.bipedRightArm.showModel = pass == 1;
            model.bipedLeftArm.showModel = pass == 1;
            model.bipedRightLeg.showModel = pass == 2 || pass == 3;
            model.bipedLeftLeg.showModel = pass == 2 || pass == 3;

            textures.bindTexture(RenderBiped.getArmorResource(player, stack, pass, null));
            drawLayer(model, player, front, SLOT_HEIGHTS[pass]);
        }

        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private static void drawLayer(ModelBiped model, AbstractClientPlayer player, float front, float[] heights) {
        model.isChild = false;
        model.isSneak = player.isSneaking();
        model.isRiding = player.isRiding();
        model.heldItemRight = player.getHeldItem() != null ? 1 : 0;
        model.onGround = player.getSwingProgress(partialTicks);

        if (heights[1] < front - TILT_REACH) return;

        if (heights[1] > front + GRADIENT - TILT_REACH) {
            clip(GL11.GL_CLIP_PLANE0, front + GRADIENT, true);
            GL11.glDisable(GL11.GL_CLIP_PLANE1);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDepthMask(true);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            render(model, player);
        }

        if (heights[0] > front + GRADIENT + TILT_REACH) return;
        if (model instanceof ModelMechArmor mech) mech.setColor(NO_FRAME_COLOR);

        GL11.glEnable(GL11.GL_CLIP_PLANE1);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.003921569F);

        for (int i = 0; i < SLICES; i++) {
            float bottom = front + GRADIENT * i / SLICES;
            float top = front + GRADIENT * (i + 1) / SLICES;
            float fade = (i + 0.5F) / SLICES;
            float edge = 1.0F - fade;

            clip(GL11.GL_CLIP_PLANE0, bottom, true);
            clip(GL11.GL_CLIP_PLANE1, top, false);

            GL11.glPushMatrix();
            GL11.glTranslatef(MathHelper.sin((bottom + top) * 7.0F - age * 0.8F) * edge * RIPPLE, 0.0F, 0.0F);
            GL11.glEnable(GL11.GL_BLEND);

            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 0.25F + 0.75F * fade);
            render(model, player);

            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glColor4f(GLOW_R, GLOW_G, GLOW_B, edge * edge * GLOW_STRENGTH);
            render(model, player);

            GL11.glPopMatrix();
        }

        GL11.glDisable(GL11.GL_CULL_FACE);
    }

    private static void clip(int plane, float height, boolean keepAbove) {
        double side = keepAbove ? 1.0D : -1.0D;
        CLIP.clear();
        CLIP.put(-TILT * side)
            .put(-side)
            .put(0.0D)
            .put(side * (FEET_Y - height))
            .flip();
        GL11.glClipPlane(plane, CLIP);
    }

    private static void render(ModelBiped model, AbstractClientPlayer player) {
        model.render(player, swing, swingAmount, age, headYaw, pitch, PIXEL);
    }

    private static float lerpAngle(float previous, float current) {
        return previous + MathHelper.wrapAngleTo180_float(current - previous) * partialTicks;
    }
}
