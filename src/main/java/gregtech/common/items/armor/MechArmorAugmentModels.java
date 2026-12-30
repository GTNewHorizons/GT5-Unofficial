package gregtech.common.items.armor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.items.armor.MechArmorAugmentRegistries.ArmorType;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Augments;
import gregtech.api.items.armor.behaviors.BehaviorName;
import gregtech.api.util.ColorUtils;
import gregtech.common.items.armor.AugmentModel.Anchor;
import gregtech.common.items.armor.AugmentModel.Slot;

@SideOnly(Side.CLIENT)
public final class MechArmorAugmentModels {

    private static final Map<Augments, AugmentModel> BY_AUGMENT = new EnumMap<>(Augments.class);
    private static final List<AugmentModel> MODELS = new ArrayList<>();
    private static int cursorU;
    private static int cursorV;
    private static int rowHeight;

    static {
        register(antenna(), Augments.SpaceSuit);
        register(nightVision(), Augments.NightVision);
        register(revealing(), Augments.GogglesOfRevealing);
        register(jetpack(), Augments.Jetpack, Augments.VectoredJetpack);
        register(gravityModule(), Augments.CreativeFlight);
        register(bee(), Augments.Apiarist);
    }

    private MechArmorAugmentModels() {}

    public static void register(AugmentModel model, Augments... augments) {
        if (model.hasTexture()) place(model);
        MODELS.add(model);
        for (Augments augment : augments) {
            BY_AUGMENT.put(augment, model);
        }
    }

    public static boolean isShownOn(Augments augment, ArmorType type) {
        AugmentModel model = get(augment);
        return model != null && model.isShownOn(type);
    }

    static AugmentModel get(Augments augment) {
        return BY_AUGMENT.get(augment);
    }

    static List<AugmentModel> all() {
        return Collections.unmodifiableList(MODELS);
    }

    private static void place(AugmentModel model) {
        if (cursorU + model.width() > MechArmorTexture.AUGMENT_WIDTH) {
            cursorU = 0;
            cursorV += rowHeight;
            rowHeight = 0;
        }
        if (model.width() > MechArmorTexture.AUGMENT_WIDTH
            || cursorV + model.height() > MechArmorTexture.SECTION_HEIGHT) {
            throw new IllegalStateException("Mech armor texture has no room left for augment model " + model.name());
        }
        model.place(MechArmorTexture.AUGMENT_U + cursorU, cursorV);
        cursorU += model.width();
        rowHeight = Math.max(rowHeight, model.height());
    }

    private static AugmentModel antenna() {
        return AugmentModel.create("antenna", 4, 4)
            .slot(Slot.HEAD_TOP, 0)
            .glow(ColorUtils.mechArmorAntennaGlow)
            .blink(40, 6)
            .part(Anchor.HEAD, 0, 0, part -> part.box(-5.6F, -9F, 0.5F, 1, 3, 1));
    }

    private static AugmentModel nightVision() {
        return AugmentModel.textureless("night_vision")
            .slot(Slot.VISOR, 0)
            .visorColor(ColorUtils.mechArmorNightVisionVisor);
    }

    private static AugmentModel revealing() {
        return AugmentModel.create("revealing", 16, 8)
            .slot(Slot.HEAD_FRONT, 0)
            .glow(ColorUtils.mechArmorRevealingGlow)
            .part(Anchor.HEAD, 0, 0, lens -> lens.box(-1F, -8.3F, -5.6F, 2, 3, 1))
            .part(
                Anchor.HEAD,
                6,
                0,
                sides -> sides.box(-2F, -7.3F, -5.6F, 1, 1, 1)
                    .mirrored()
                    .box(1F, -7.3F, -5.6F, 1, 1, 1));
    }

    private static AugmentModel jetpack() {
        return AugmentModel.create("jetpack", 32, 16)
            .slot(Slot.BACK, 0)
            .glow(ColorUtils.mechArmorJetpackGlow)
            .effect(MechArmorAugmentModels::jetpackFlames)
            .part(
                Anchor.BODY,
                0,
                0,
                tanks -> tanks.box(-4F, 2F, 2.5F, 3, 7, 3)
                    .mirrored()
                    .box(1F, 2F, 2.5F, 3, 7, 3))
            .part(
                Anchor.BODY,
                12,
                0,
                caps -> caps.box(-3.5F, 1F, 3F, 2, 1, 2)
                    .mirrored()
                    .box(1.5F, 1F, 3F, 2, 1, 2))
            .part(
                Anchor.BODY,
                12,
                3,
                nozzles -> nozzles.box(-3.5F, 9F, 3F, 2, 2, 2)
                    .mirrored()
                    .box(1.5F, 9F, 3F, 2, 2, 2))
            .part(Anchor.BODY, 20, 0, bridge -> bridge.box(-1F, 4F, 3.5F, 2, 1, 1));
    }

    private static void jetpackFlames(ArmorRenderContext context) {
        if (!context.isNewTick() || !context.isAirborne() || !context.isActive(BehaviorName.Jetpack)) return;
        if (!(context.entity() instanceof EntityLivingBase entity)) return;

        float yaw = (float) Math.toRadians(entity.renderYawOffset);
        double backX = MathHelper.sin(yaw) * 0.25;
        double backZ = -MathHelper.cos(yaw) * 0.25;
        double sideX = MathHelper.cos(yaw) * 0.16;
        double sideZ = MathHelper.sin(yaw) * 0.16;
        double y = entity.boundingBox.minY + 0.76;

        for (int side = -1; side <= 1; side += 2) {
            double x = entity.posX + backX + sideX * side;
            double z = entity.posZ + backZ + sideZ * side;
            entity.worldObj.spawnParticle("flame", x, y, z, 0, -0.08, 0);
            if (entity.worldObj.rand.nextInt(3) == 0)
                entity.worldObj.spawnParticle("smoke", x, y - 0.1, z, 0, -0.04, 0);
        }
    }

    private static final Map<Entity, float[]> GRAVITY_DEPLOY = new WeakHashMap<>();

    private static AugmentModel gravityModule() {
        return AugmentModel.create("gravity_module", 64, 16)
            .slot(Slot.BACK, 1)
            .glow(ColorUtils.mechArmorGravityGlow)
            .glowFrames(16, 3)
            .glowLevel(MechArmorAugmentModels::gravityDeploy)
            .hides(ModelMechArmor.SPINE)
            .part(Anchor.BODY, 0, 0, core -> core.box(-2F, 2F, 2.6F, 4, 6, 2))
            .part(Anchor.BODY, 16, 0, fin -> buildFin(fin, 1, 7, 2F, 0.5F, 12F, 0F))
            .part(Anchor.BODY, 16, 0, fin -> buildFin(fin, -1, 7, 2F, 0.5F, 12F, 0F))
            .part(Anchor.BODY, 32, 0, fin -> buildFin(fin, 1, 6, 4.5F, 4.5F, 0F, 1.3F))
            .part(Anchor.BODY, 32, 0, fin -> buildFin(fin, -1, 6, 4.5F, 4.5F, 0F, 1.3F))
            .part(Anchor.BODY, 46, 0, fin -> buildFin(fin, 1, 5, 7F, 8.5F, -12F, 2.6F))
            .part(Anchor.BODY, 46, 0, fin -> buildFin(fin, -1, 5, 7F, 8.5F, -12F, 2.6F));
    }

    private static float gravityDeploy(ArmorRenderContext context) {
        if (context.isDisplayed()) return 1F;
        Entity entity = context.entity();
        if (entity == null) return 0F;
        float ticks = context.ticks();
        float[] state = GRAVITY_DEPLOY.computeIfAbsent(entity, key -> new float[] { 0F, ticks });
        float elapsed = ticks - state[1];
        if (elapsed != 0F) {
            state[1] = ticks;
            if (elapsed > 0F && elapsed < 20F) {
                float change = elapsed / 10F;
                state[0] = MathHelper.clamp_float(state[0] + (context.isFlying() ? change : -change), 0F, 1F);
            }
        }
        return state[0] * state[0] * (3F - 2F * state[0]);
    }

    private static void buildFin(MechArmorPart fin, int side, int length, float dockY, float deployY, float angle,
        float phase) {
        if (side < 0) fin.mirrored();
        fin.box(side > 0 ? -length : 0F, -1F, -0.5F, length, 2, 1);

        ModelRenderer renderer = fin.renderer();
        fin.motion(context -> {
            float deploy = gravityDeploy(context);
            float bob = 0.5F * deploy * MathHelper.sin(context.ticks() * (float) Math.PI / 20F + phase);
            renderer.rotationPointX = -side * (2.2F + 0.8F * deploy);
            renderer.rotationPointY = dockY + (deployY - dockY) * deploy + bob;
            renderer.rotationPointZ = 3.1F + 1.2F * deploy;
            renderer.rotateAngleY = (float) Math.toRadians((20F + 15F * deploy) * side);
            renderer.rotateAngleZ = (float) Math.toRadians(angle * deploy * side);
        });
    }

    private static AugmentModel bee() {
        return AugmentModel.create("bee", 64, 16)
            .slot(Slot.HEAD_ORBIT, 0)
            .part(Anchor.HEAD, 0, 0, MechArmorAugmentModels::buildBee);
    }

    private static void buildBee(MechArmorPart bee) {
        bee.box(-2F, -2F, -3F, 4, 4, 2);
        bee.child(12, 0)
            .addBox(-2F, -2F, -1F, 4, 4, 2);
        bee.child(24, 0)
            .addBox(-2F, -2F, 1F, 4, 4, 2);
        bee.child(36, 0)
            .addBox(-1.5F, -1.5F, -5F, 3, 3, 2);
        bee.child(46, 0)
            .addBox(-1F, -1F, 3F, 2, 2, 1, -0.2F);

        ModelRenderer leftWing = bee.child(0, 6);
        leftWing.setRotationPoint(-2F, -2F, -0.6F);
        leftWing.addBox(-2.8F, -0.8F, -2F, 3, 1, 4, -0.2F);

        ModelRenderer rightWing = bee.child(0, 6);
        rightWing.mirror = true;
        rightWing.setRotationPoint(2F, -2F, -0.6F);
        rightWing.addBox(-0.2F, -0.8F, -2F, 3, 1, 4, -0.2F);

        bee.motion(context -> {
            float ticks = context.ticks();
            float scale = context.scale();
            float phase = (ticks % 4F) / 4F;
            float flap = (float) Math.toRadians(30) * (phase < 0.5F ? 1F - 4F * phase : 4F * phase - 3F);
            leftWing.rotateAngleZ = flap;
            rightWing.rotateAngleZ = -flap;

            float bob = 0.5F - 0.5F * MathHelper.cos(ticks * (float) Math.PI / 18F);
            GL11.glTranslatef(0F, (-11F - bob) * scale, 0F);
            GL11.glRotatef(-(ticks % 96F) / 96F * 360F, 0F, 1F, 0F);
            GL11.glTranslatef(-5F * scale, 0F, 0F);
            GL11.glScalef(0.35F, 0.35F, 0.35F);
        });
    }
}
