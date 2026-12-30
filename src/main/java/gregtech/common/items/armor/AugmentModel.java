package gregtech.common.items.armor;

import static gregtech.api.enums.Mods.GregTech;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.util.ResourceLocation;

import com.gtnewhorizon.gtnhlib.color.ColorResource;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.items.armor.MechArmorAugmentRegistries.ArmorType;

@SideOnly(Side.CLIENT)
public final class AugmentModel {

    public enum Slot {

        HEAD_TOP,
        HEAD_FRONT,
        HEAD_ORBIT,
        VISOR,
        BACK,
        SHOULDERS,
        ARMS,
        WAIST,
        LEGS,
        FEET;

        static final Slot[] VALUES = values();
    }

    public enum Anchor {

        HEAD(ArmorType.Helmet),
        BODY(ArmorType.Chestplate),
        RIGHT_ARM(ArmorType.Chestplate),
        LEFT_ARM(ArmorType.Chestplate),
        RIGHT_BOOT(ArmorType.Boots),
        LEFT_BOOT(ArmorType.Boots),
        WAIST(ArmorType.Leggings),
        RIGHT_LEG(ArmorType.Leggings),
        LEFT_LEG(ArmorType.Leggings);

        final ArmorType armorType;
        final boolean leggings;

        Anchor(ArmorType armorType) {
            this.armorType = armorType;
            this.leggings = armorType == ArmorType.Leggings;
        }
    }

    @FunctionalInterface
    public interface GlowLevel {

        float get(ArmorRenderContext context);
    }

    static final class Shape {

        final Anchor anchor;
        final int u;
        final int v;
        final Consumer<MechArmorPart> builder;

        Shape(Anchor anchor, int u, int v, Consumer<MechArmorPart> builder) {
            this.anchor = anchor;
            this.u = u;
            this.v = v;
            this.builder = builder;
        }
    }

    private final String name;
    private final int width;
    private final int height;
    private final List<Shape> shapes = new ArrayList<>();
    private final Set<String> hiddenParts = new HashSet<>();
    private Slot slot = Slot.HEAD_TOP;
    private int priority;
    private boolean tinted;
    private boolean glow;
    private ColorResource glowColor;
    private ColorResource visorColor;
    private int blinkPeriod;
    private int blinkLength;
    private GlowLevel glowLevel = context -> 1F;
    private int glowFrames = 1;
    private int glowTicksPerFrame = 1;
    private Consumer<ArmorRenderContext> effect;
    private int u;
    private int v;

    private AugmentModel(String name, int width, int height) {
        this.name = name;
        this.width = width;
        this.height = height;
    }

    public static AugmentModel create(String name, int width, int height) {
        return new AugmentModel(name, width, height);
    }

    public static AugmentModel textureless(String name) {
        return new AugmentModel(name, 0, 0);
    }

    public AugmentModel slot(Slot slot, int priority) {
        this.slot = slot;
        this.priority = priority;
        return this;
    }

    public AugmentModel tinted() {
        tinted = true;
        return this;
    }

    public AugmentModel glow() {
        glow = true;
        glowColor = null;
        return this;
    }

    public AugmentModel glow(ColorResource color) {
        glow = true;
        glowColor = color;
        return this;
    }

    public AugmentModel hides(String... parts) {
        Collections.addAll(hiddenParts, parts);
        return this;
    }

    public AugmentModel visorColor(ColorResource color) {
        visorColor = color;
        return this;
    }

    public AugmentModel glowLevel(GlowLevel glowLevel) {
        this.glowLevel = glowLevel;
        return this;
    }

    public AugmentModel glowFrames(int frames, int ticksPerFrame) {
        if (frames < 1 || frames > MechArmorTexture.MAX_GLOW_FRAMES) {
            throw new IllegalArgumentException(
                "Augment model " + name
                    + " needs 1 to "
                    + MechArmorTexture.MAX_GLOW_FRAMES
                    + " glow frames, got "
                    + frames);
        }
        glowFrames = frames;
        glowTicksPerFrame = Math.max(1, ticksPerFrame);
        return this;
    }

    public AugmentModel blink(int period, int length) {
        blinkPeriod = period;
        blinkLength = length;
        return this;
    }

    public AugmentModel effect(Consumer<ArmorRenderContext> effect) {
        this.effect = effect;
        return this;
    }

    public AugmentModel part(Anchor anchor, int u, int v, Consumer<MechArmorPart> builder) {
        shapes.add(new Shape(anchor, u, v, builder));
        return this;
    }

    private static float[] toColor(int rgb) {
        return new float[] { (rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F };
    }

    void place(int u, int v) {
        this.u = u;
        this.v = v;
    }

    String name() {
        return name;
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    int u() {
        return u;
    }

    int v() {
        return v;
    }

    Slot slot() {
        return slot;
    }

    int priority() {
        return priority;
    }

    boolean hasTexture() {
        return width > 0 && height > 0;
    }

    boolean isTinted() {
        return tinted;
    }

    boolean hasGlow() {
        return glow;
    }

    float[] glowColor(float[] frameGlow) {
        return glowColor != null ? toColor(glowColor.getColor()) : frameGlow;
    }

    float[] visorColor() {
        return visorColor != null ? toColor(visorColor.getColor()) : null;
    }

    Consumer<ArmorRenderContext> effect() {
        return effect;
    }

    boolean hidesPart(String part) {
        return hiddenParts.contains(part);
    }

    float glowLevel(ArmorRenderContext context) {
        return glowLevel.get(context);
    }

    int glowFrames() {
        return glowFrames;
    }

    float glowFrame(float ticks) {
        return (ticks / glowTicksPerFrame) % glowFrames;
    }

    boolean isLit(float ticks) {
        return blinkPeriod <= 0 || ticks % blinkPeriod < blinkLength;
    }

    boolean isShownOn(ArmorType type) {
        if (visorColor != null && type == ArmorType.Helmet) return true;
        return shapes.stream()
            .anyMatch(shape -> shape.anchor.armorType == type);
    }

    List<Shape> shapes() {
        return Collections.unmodifiableList(shapes);
    }

    ResourceLocation texture() {
        return new ResourceLocation(GregTech.ID, "textures/models/mech_armor/augments/" + name + ".png");
    }

    ResourceLocation glowTexture() {
        return new ResourceLocation(GregTech.ID, "textures/models/mech_armor/augments/" + name + "_glow.png");
    }
}
