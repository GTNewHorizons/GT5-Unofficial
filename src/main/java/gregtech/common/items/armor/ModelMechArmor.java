package gregtech.common.items.armor;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.gtnhlib.color.ColorResource;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Augments;
import gregtech.api.items.armor.behaviors.BehaviorName;
import gregtech.api.util.ColorUtils;
import gregtech.common.items.armor.AugmentModel.Anchor;
import gregtech.common.items.armor.MechArmorPart.Layer;

@SideOnly(Side.CLIENT)
public class ModelMechArmor extends ModelBiped {

    private static final int ANIMATION_TICKS = 50_400;

    public static final String SPINE = "spine";

    private static final ColorResource[] CORE_COLORS = { ColorUtils.mechArmorCore1, ColorUtils.mechArmorCore2,
        ColorUtils.mechArmorCore3, ColorUtils.mechArmorCore4 };

    private final boolean leggings;
    private final List<MechArmorPart> parts = new ArrayList<>();
    private final Map<Layer, MechArmorPart[]> partsByLayer = new EnumMap<>(Layer.class);
    private final AugmentModel[] activeAugments = new AugmentModel[AugmentModel.Slot.VALUES.length];

    private final ArmorRenderContext context = new ArmorRenderContext();
    private final Map<Entity, Integer> lastEffectTick = new WeakHashMap<>();

    private short[] color = new short[] { -1 };
    private int[] customColors = { MechArmorCosmetics.DEFAULT, MechArmorCosmetics.DEFAULT, MechArmorCosmetics.DEFAULT };
    private int coreTier;
    private MechArmorStyle.Helmet helmetStyle = MechArmorStyle.Helmet.DEFAULT;
    private MechArmorStyle.Sleeves sleeveStyle = MechArmorStyle.Sleeves.DEFAULT;
    private MechArmorPart visorPart;
    private final Predicate<MechArmorPart> customizable = this::isCustomizable;
    private final Predicate<MechArmorPart> fixedColor = part -> !isCustomizable(part);
    private final Predicate<MechArmorPart> covered = this::isCovered;
    private boolean overlaysHidden;
    private boolean lightsOff;
    private Set<MechArmorStyle.Part> removedParts = Collections.emptySet();
    private float ticks;
    private float scale;

    public ModelMechArmor(boolean leggings) {
        super(0F, 0F, MechArmorTexture.WIDTH, MechArmorTexture.SECTION_HEIGHT);
        this.leggings = leggings;
        bipedHeadwear.showModel = false;
        if (leggings) {
            buildLeggings();
        } else {
            buildArmor();
        }
        buildAugmentParts();
        for (Layer layer : Layer.values()) {
            partsByLayer.put(
                layer,
                parts.stream()
                    .filter(part -> part.hasLayer(layer))
                    .toArray(MechArmorPart[]::new));
        }
    }

    private void buildArmor() {
        bipedHead = biped(0, 0, 0F, 0F).box(-4F, -8F, -4F, 8, 8, 8, 0.55F)
            .layers(Layer.PLATES)
            .onlyWhen(ModelMechArmor::hasFullFace)
            .renderer();
        attach(bipedHead, 32, 32).onlyWhen(ModelMechArmor::hasVisorFace)
            .box(-4F, -8F, -4F, 8, 8, 8, 0.55F)
            .layers(Layer.PLATES);
        attach(bipedHead, 0, 32).onlyWhen(ModelMechArmor::hasOpenFace)
            .box(-4F, -8F, -4F, 8, 8, 8, 0.55F)
            .layers(Layer.PLATES);
        attach(bipedHead, 80, 0).withFrame()
            .onlyWhen(ModelMechArmor::hasFullFace)
            .box(-2.5F, -2.5F, -5.4F, 5, 2, 1)
            .layers(Layer.PLATES);
        bipedBody = biped(16, 16, 0F, 0F).box(-4F, 0F, -2F, 8, 12, 4, 0.5F)
            .layers(Layer.PLATES)
            .renderer();
        bipedRightArm = biped(40, 16, -5F, 2F).box(-3F, -2F, -2F, 4, 12, 4, 0.58F)
            .layers(Layer.PLATES)
            .onlyWhen(ModelMechArmor::hasSleeves)
            .renderer();
        bipedLeftArm = biped(40, 16, 5F, 2F).mirrored()
            .box(-1F, -2F, -2F, 4, 12, 4, 0.58F)
            .layers(Layer.PLATES)
            .onlyWhen(ModelMechArmor::hasSleeves)
            .renderer();
        bipedRightLeg = biped(0, 16, -1.9F, 12F).box(-2F, 0F, -2F, 4, 12, 4, 0.66F)
            .layers(Layer.PLATES, Layer.GLOW)
            .renderer();
        bipedLeftLeg = biped(0, 16, 1.9F, 12F).mirrored()
            .box(-2F, 0F, -2F, 4, 12, 4, 0.7F)
            .layers(Layer.PLATES, Layer.GLOW)
            .renderer();
        visorPart = attach(bipedHead, 64, 17).withFrame()
            .onlyWhen(ModelMechArmor::hasVisor)
            .box(-4.5F, -5F, -5.5F, 9, 2, 1)
            .scale(9.1F / 9F, 1.1375F, 1F)
            .layers(Layer.PLATES, Layer.LIGHT, Layer.SHEEN);
        attach(bipedHead, 88, 24).withFrame()
            .onlyWhen(model -> model.hasPart(MechArmorStyle.Part.FIN))
            .box(-1F, -9.55F, -4.5F, 2, 1, 9)
            .scale(1.1375F, 1F, 9.1F / 9F)
            .layers(Layer.PLATES);
        attach(bipedHead, 112, 0).withFrame()
            .box(-5.5F, -6F, -2F, 1, 4, 4)
            .mirrored()
            .box(4.5F, -6F, -2F, 1, 4, 4)
            .layers(Layer.PLATES, Layer.CORE);
        attach(bipedBody, 64, 3).withFrame()
            .box(-4F, 1F, -3.5F, 8, 6, 1)
            .layers(Layer.PLATES);
        attach(bipedBody, 82, 3).withCore()
            .box(-1.5F, 3F, -4F, 3, 3, 1)
            .layers(Layer.PLATES, Layer.CORE);
        attach(bipedRightLeg, 112, 19).withFrame()
            .box(-3.36F, 7F, -2F, 1, 4, 4)
            .layers(Layer.PLATES, Layer.CORE);
        attach(bipedLeftLeg, 112, 19).withFrame()
            .mirrored()
            .box(2.4F, 7F, -2F, 1, 4, 4)
            .layers(Layer.PLATES, Layer.CORE);
        attach(bipedBody, 84, 11).named(SPINE)
            .withFrame()
            .onlyWhen(model -> model.hasPart(MechArmorStyle.Part.SPINE))
            .box(-1F, -0.625F, 2.5F, 2, 10, 1, -0.125F)
            .layers(Layer.PLATES, Layer.GLOW);
        attach(bipedRightArm, 64, 22).withFrame()
            .box(-4.5F, -3F, -3F, 6, 4, 6)
            .layers(Layer.PLATES, Layer.GLOW);
        attach(bipedLeftArm, 64, 22).withFrame()
            .mirrored()
            .box(-1.5F, -3F, -3F, 6, 4, 6)
            .layers(Layer.PLATES, Layer.GLOW);
        attach(bipedRightArm, 0, 48).withoutFrame()
            .onlyWhen(ModelMechArmor::hasOpenArms)
            .box(-3F, -2F, -2F, 4, 3, 4, 0.58F);
        attach(bipedLeftArm, 0, 48).withoutFrame()
            .onlyWhen(ModelMechArmor::hasOpenArms)
            .mirrored()
            .box(-1F, -2F, -2F, 4, 3, 4, 0.58F);
        attach(bipedRightArm, 112, 12).withFrame()
            .onlyWhen(ModelMechArmor::hasSleeves)
            .box(-3F, 4F, -2F, 4, 3, 4, 0.85F)
            .layers(Layer.PLATES, Layer.GLOW);
        attach(bipedLeftArm, 112, 12).withFrame()
            .onlyWhen(ModelMechArmor::hasSleeves)
            .mirrored()
            .box(-1F, 4F, -2F, 4, 3, 4, 0.85F)
            .layers(Layer.PLATES, Layer.GLOW);
        attach(bipedRightArm, 24, 0).onlyWhen(ModelMechArmor::hasGauntlets)
            .box(-3F, 7F, -2F, 4, 3, 4, 0.59F)
            .layers(Layer.PLATES);
        attach(bipedLeftArm, 24, 0).onlyWhen(ModelMechArmor::hasGauntlets)
            .mirrored()
            .box(-1F, 7F, -2F, 4, 3, 4, 0.59F)
            .layers(Layer.PLATES);
        attach(bipedRightLeg, 64, 14).withFrame()
            .onlyWhen(model -> model.hasPart(MechArmorStyle.Part.TOES))
            .box(-2.1F, 10F, -3.66F, 4, 2, 1, -0.1F)
            .layers(Layer.PLATES);
        attach(bipedLeftLeg, 64, 14).withFrame()
            .onlyWhen(model -> model.hasPart(MechArmorStyle.Part.TOES))
            .mirrored()
            .box(-1.9F, 10F, -3.7F, 4, 2, 1, -0.1F)
            .layers(Layer.PLATES);
    }

    private void buildLeggings() {
        bipedBody = biped(16, 16, 0F, 0F).box(-4F, 0F, -2F, 8, 12, 4, 0.25F)
            .layers(Layer.PLATES)
            .renderer();
        bipedRightLeg = biped(0, 16, -1.9F, 12F).box(-2F, 0F, -2F, 4, 12, 4, 0.3F)
            .layers(Layer.PLATES, Layer.GLOW)
            .renderer();
        bipedLeftLeg = biped(0, 16, 1.9F, 12F).mirrored()
            .box(-2F, 0F, -2F, 4, 12, 4, 0.35F)
            .layers(Layer.PLATES, Layer.GLOW)
            .renderer();
        attach(bipedRightLeg, 88, 0).withFrame()
            .onlyWhen(model -> model.hasPart(MechArmorStyle.Part.KNEES))
            .box(-1.5F, 5F, -3F, 3, 3, 1)
            .layers(Layer.PLATES);
        attach(bipedLeftLeg, 88, 0).withFrame()
            .onlyWhen(model -> model.hasPart(MechArmorStyle.Part.KNEES))
            .mirrored()
            .box(-1.5F, 5F, -3F, 3, 3, 1)
            .layers(Layer.PLATES);
        attach(bipedRightLeg, 96, 0).withFrame()
            .box(-3F, 0.5F, -2F, 1, 4, 4)
            .layers(Layer.PLATES, Layer.CORE);
        attach(bipedLeftLeg, 96, 0).withFrame()
            .mirrored()
            .box(2F, 0.5F, -2F, 1, 4, 4)
            .layers(Layer.PLATES, Layer.CORE);
    }

    private void buildAugmentParts() {
        for (AugmentModel augment : MechArmorAugmentModels.all()) {
            for (AugmentModel.Shape shape : augment.shapes()) {
                if (shape.anchor.leggings != leggings) continue;
                MechArmorPart part = new MechArmorPart(
                    this,
                    anchor(shape.anchor),
                    augment,
                    augment.u(),
                    augment.v(),
                    shape.u,
                    shape.v);
                if (augment.isTinted()) part.layers(Layer.PLATES);
                if (augment.hasGlow()) part.layers(Layer.AUGMENT_GLOW);
                shape.builder.accept(part);
                parts.add(part);
            }
        }
    }

    private ModelRenderer anchor(Anchor anchor) {
        return switch (anchor) {
            case HEAD -> bipedHead;
            case BODY, WAIST -> bipedBody;
            case RIGHT_ARM -> bipedRightArm;
            case LEFT_ARM -> bipedLeftArm;
            case RIGHT_BOOT, RIGHT_LEG -> bipedRightLeg;
            case LEFT_BOOT, LEFT_LEG -> bipedLeftLeg;
        };
    }

    private MechArmorPart biped(int u, int v, float pivotX, float pivotY) {
        MechArmorPart part = new MechArmorPart(this, null, null, 0, 0, u, v).pivot(pivotX, pivotY, 0F);
        parts.add(part);
        return part;
    }

    private MechArmorPart attach(ModelRenderer anchor, int u, int v) {
        MechArmorPart part = new MechArmorPart(this, anchor, null, 0, 0, u, v);
        parts.add(part);
        return part;
    }

    public void setState(short[] color, int coreTier, Collection<Augments> augments,
        Predicate<BehaviorName> activeBehaviors, MechArmorStyle.Helmet helmetStyle, MechArmorStyle.Sleeves sleeveStyle,
        Set<MechArmorStyle.Part> removedParts, int[] customColors, boolean lightsOff) {
        this.color = color;
        this.customColors = customColors;
        this.lightsOff = lightsOff;
        this.coreTier = isFramed() ? coreTier : 0;
        this.helmetStyle = helmetStyle;
        this.sleeveStyle = sleeveStyle;
        this.removedParts = removedParts;
        this.overlaysHidden = false;
        context.setActiveBehaviors(activeBehaviors);
        Arrays.fill(activeAugments, null);
        if (!isFramed()) return;
        for (Augments augment : augments) {
            AugmentModel model = MechArmorAugmentModels.get(augment);
            if (model == null) continue;
            int slot = model.slot()
                .ordinal();
            AugmentModel current = activeAugments[slot];
            if (current == null || model.priority() > current.priority()) activeAugments[slot] = model;
        }
    }

    public void hideOverlays() {
        overlaysHidden = true;
    }

    boolean isFramed() {
        return color[0] != -1;
    }

    boolean hasCore() {
        return coreTier > 0;
    }

    boolean hasFullFace() {
        return helmetStyle == MechArmorStyle.Helmet.FULL_HELM;
    }

    boolean hasVisorFace() {
        return helmetStyle == MechArmorStyle.Helmet.VISOR;
    }

    boolean hasOpenFace() {
        return helmetStyle == MechArmorStyle.Helmet.NO_VISOR;
    }

    boolean hasVisor() {
        return helmetStyle != MechArmorStyle.Helmet.NO_VISOR || augmentVisorColor() != null;
    }

    boolean hasOpenArms() {
        return sleeveStyle == MechArmorStyle.Sleeves.NO_SLEEVES;
    }

    boolean hasSleeves() {
        return sleeveStyle != MechArmorStyle.Sleeves.NO_SLEEVES;
    }

    boolean hasPart(MechArmorStyle.Part part) {
        return !removedParts.contains(part);
    }

    boolean hasGauntlets() {
        return sleeveStyle == MechArmorStyle.Sleeves.FULL_ARMS;
    }

    boolean isHidden(String part) {
        for (AugmentModel augment : activeAugments) {
            if (augment != null && augment.hidesPart(part)) return true;
        }
        return false;
    }

    boolean isActive(AugmentModel augment) {
        return activeAugments[augment.slot()
            .ordinal()] == augment;
    }

    private static float animationTicks(Entity entity, float ageInTicks) {
        if (entity == null) return ageInTicks % ANIMATION_TICKS;
        float partial = ageInTicks - entity.ticksExisted;
        return entity.ticksExisted % ANIMATION_TICKS + partial;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        this.ticks = animationTicks(entity, ageInTicks);
        this.scale = scale;
        context.update(entity, ticks, scale, false);

        if (!isFramed()) {
            renderLayer(Layer.BASE, null);
            return;
        }

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        GL11.glScalef(1F, 1F / MechArmorTexture.SECTIONS, 1F);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);

        renderLayer(Layer.BASE, null);
        int mesh = customColor(MechArmorCosmetics.Channel.MESH);
        if (mesh != MechArmorCosmetics.DEFAULT) {
            glColor(mesh);
            renderSectionWhere(Layer.BASE, MechArmorTexture.MESH, customizable);
            GL11.glColor3f(1F, 1F, 1F);
        }
        if (!overlaysHidden) renderOverlays();

        GL11.glPopAttrib();
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    private void renderOverlays() {
        runEffects();

        float[] frameGlow = frameGlowColor();
        float[] glow = glowColor(frameGlow);
        int main = customColor(MechArmorCosmetics.Channel.MAIN);
        if (main != MechArmorCosmetics.DEFAULT) {
            glColor(main);
            renderPlates(MechArmorTexture.PLATES_CUSTOM, MechArmorTexture.COVERS_CUSTOM);
        } else {
            plateTint(glow);
            renderPlates(MechArmorTexture.PLATES, MechArmorTexture.COVERS);
        }
        plateTint(frameGlow);
        renderSectionWhere(Layer.PLATES, MechArmorTexture.PLATES, fixedColor);

        if (hasCore()) {
            renderEmissive(glow, frameGlow);
        }
    }

    private void renderPlates(int plates, int covers) {
        renderSectionWhere(Layer.PLATES, plates, customizable);
        if (lightsOff) renderSectionWhere(Layer.PLATES, covers, covered);
    }

    private boolean isCovered(MechArmorPart part) {
        return part.augment() == null && (part != visorPart || visorColor() == null);
    }

    private boolean isCustomizable(MechArmorPart part) {
        return part.augment() == null && part != visorPart;
    }

    private static void plateTint(float[] glow) {
        GL11.glColor3f(0.38F * glow[0] + 0.62F, 0.38F * glow[1] + 0.62F, 0.38F * glow[2] + 0.62F);
    }

    private void renderEmissive(float[] glow, float[] frameGlow) {
        float lastX = OpenGlHelper.lastBrightnessX;
        float lastY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);

        if (!lightsOff) {
            GL11.glColor3f(glow[0], glow[1], glow[2]);
            renderSection(Layer.GLOW, MechArmorTexture.GLOW, null);
        }

        float[] visor = visorColor();
        if (visor != null) {
            GL11.glColor3f(visor[0], visor[1], visor[2]);
            renderSection(Layer.LIGHT, MechArmorTexture.LIGHT, null);

            float sheen = ticks % 80F;
            if (sheen < MechArmorTexture.SHEEN_FRAMES - 1) {
                renderFrames(Layer.SHEEN, MechArmorTexture.SHEEN, MechArmorTexture.SHEEN_FRAMES, sheen, true);
            }
        }

        for (AugmentModel augment : activeAugments) {
            if (augment == null || !augment.hasGlow() || !augment.isLit(ticks)) continue;
            float level = augment.glowLevel(context);
            if (level <= 0F) continue;
            float[] base = augment.glowColor(frameGlow);
            float[] tint = { base[0] * level, base[1] * level, base[2] * level };
            if (augment.glowFrames() == 1) {
                GL11.glColor3f(tint[0], tint[1], tint[2]);
                renderSection(Layer.AUGMENT_GLOW, MechArmorTexture.AUGMENT_GLOW, augment);
                continue;
            }
            float frame = augment.glowFrame(ticks);
            int current = (int) frame;
            float mix = frame - current;
            GL11.glColor3f(tint[0] * (1F - mix), tint[1] * (1F - mix), tint[2] * (1F - mix));
            renderSection(Layer.AUGMENT_GLOW, MechArmorTexture.AUGMENT_GLOW + current, augment);
            if (mix > 0F) {
                GL11.glColor3f(tint[0] * mix, tint[1] * mix, tint[2] * mix);
                renderSection(
                    Layer.AUGMENT_GLOW,
                    MechArmorTexture.AUGMENT_GLOW + (current + 1) % augment.glowFrames(),
                    augment);
            }
        }

        renderCores();

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
    }

    private void renderCores() {
        float[] core = rgbFloats(CORE_COLORS[Math.min(coreTier, CORE_COLORS.length) - 1].getColor());
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        switch (coreTier) {
            case 2 -> {
                float sweep = (ticks % 100F) / 2F;
                if (sweep < MechArmorTexture.QUANTUM_FRAMES - 1) {
                    renderFrames(Layer.CORE, MechArmorTexture.QUANTUM, MechArmorTexture.QUANTUM_FRAMES, sweep, false);
                    return;
                }
            }
            case 3 -> {
                renderHeartbeat(core);
                return;
            }
            case 4 -> {
                renderFrames(
                    Layer.CORE,
                    MechArmorTexture.SINGULARITY,
                    MechArmorTexture.SINGULARITY_FRAMES,
                    (ticks / 2F) % MechArmorTexture.SINGULARITY_FRAMES,
                    false);
                return;
            }
            default -> {}
        }

        GL11.glColor4f(core[0], core[1], core[2], 1F);
        renderSection(Layer.CORE, MechArmorTexture.CORE, null);
    }

    private void renderHeartbeat(float[] core) {
        float beat = ticks % 140F;
        float boost = 0F;
        if (beat < 14F) boost = MathHelper.sin((float) Math.PI * beat / 14F);
        if (beat >= 20F && beat < 36F) {
            boost = Math.max(boost, 0.7F * MathHelper.sin((float) Math.PI * (beat - 20F) / 16F));
        }
        boost *= 0.75F;

        float level = 0.8F + 0.2F * boost;
        GL11.glColor4f(core[0] * level, core[1] * level, core[2] * level, 1F);
        renderSection(Layer.CORE, MechArmorTexture.CORE, null);

        if (boost > 0F) {
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GL11.glColor3f(0.25F * boost, 0.25F * boost, 0.25F * boost);
            renderSection(Layer.CORE, MechArmorTexture.CORE, null);
        }
    }

    private void renderFrames(Layer layer, int firstSection, int frames, float frame, boolean additive) {
        int current = (int) frame;
        float mix = frame - current;
        if (additive) {
            GL11.glColor3f(1F - mix, 1F - mix, 1F - mix);
            renderSection(layer, firstSection + current, null);
            GL11.glColor3f(mix, mix, mix);
        } else {
            GL11.glColor4f(1F, 1F, 1F, 1F);
            renderSection(layer, firstSection + current, null);
            GL11.glColor4f(1F, 1F, 1F, mix);
        }
        if (mix > 0F) renderSection(layer, firstSection + (current + 1) % frames, null);
    }

    private void runEffects() {
        boolean checkedTick = false;
        for (AugmentModel augment : activeAugments) {
            if (augment == null) continue;
            Consumer<ArmorRenderContext> effect = augment.effect();
            if (effect == null || !isShown(augment)) continue;
            if (!checkedTick) {
                checkedTick = true;
                Entity entity = context.entity();
                int tick = (int) ticks;
                Integer last = entity != null ? lastEffectTick.put(entity, tick) : null;
                context.update(entity, ticks, scale, entity != null && (last == null || last != tick));
            }
            effect.accept(context);
        }
    }

    private boolean isShown(AugmentModel augment) {
        for (MechArmorPart part : parts) {
            if (part.augment() == augment && part.isVisible(this)) return true;
        }
        return false;
    }

    private float[] augmentVisorColor() {
        for (AugmentModel augment : activeAugments) {
            if (augment != null && augment.visorColor() != null) return augment.visorColor();
        }
        return null;
    }

    private float[] visorColor() {
        float[] visor = augmentVisorColor();
        if (visor != null) return visor;
        return lightsOff ? null : glowColor(rgbFloats(ColorUtils.mechArmorVisor.getColor()));
    }

    private static float[] rgbFloats(int rgb) {
        return new float[] { (rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F };
    }

    private int customColor(MechArmorCosmetics.Channel channel) {
        return customColors[channel.ordinal()];
    }

    private static void glColor(int rgb) {
        GL11.glColor3f((rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F);
    }

    private float[] glowColor(float[] frameGlow) {
        int light = customColor(MechArmorCosmetics.Channel.LIGHT);
        if (light != MechArmorCosmetics.DEFAULT) {
            return new float[] { (light >> 16 & 0xFF) / 255F, (light >> 8 & 0xFF) / 255F, (light & 0xFF) / 255F };
        }
        return frameGlow;
    }

    private float[] frameGlowColor() {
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

    private void renderSection(Layer layer, int section, AugmentModel owner) {
        beginSection(section);
        renderLayer(layer, owner);
        endSection();
    }

    private void renderSectionWhere(Layer layer, int section, Predicate<MechArmorPart> filter) {
        beginSection(section);
        for (MechArmorPart part : partsByLayer.get(layer)) {
            if (filter.test(part)) renderPart(part);
        }
        endSection();
    }

    private static void beginSection(int section) {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslatef(0F, section, 0F);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    private static void endSection() {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    private void renderLayer(Layer layer, AugmentModel owner) {
        for (MechArmorPart part : partsByLayer.get(layer)) {
            if (owner == null || part.augment() == owner) renderPart(part);
        }
    }

    private void renderPart(MechArmorPart part) {
        if (!part.isVisible(this)) return;
        GL11.glPushMatrix();
        if (isChild) scaleForChild(part.root());
        part.render(context);
        GL11.glPopMatrix();
    }

    private void scaleForChild(ModelRenderer root) {
        if (root == bipedHead) {
            GL11.glScalef(0.75F, 0.75F, 0.75F);
            GL11.glTranslatef(0F, 16F * scale, 0F);
        } else {
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            GL11.glTranslatef(0F, 24F * scale, 0F);
        }
    }
}
