package gregtech.common.items.armor;

import java.util.Collections;
import java.util.EnumSet;
import java.util.function.Predicate;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class MechArmorPart {

    public enum Layer {
        BASE,
        PLATES,
        GLOW,
        CORE,
        LIGHT,
        SHEEN,
        AUGMENT_GLOW
    }

    @FunctionalInterface
    public interface Motion {

        void apply(ArmorRenderContext context);
    }

    private final ModelBase model;
    private final ModelRenderer anchor;
    private final ModelRenderer renderer;
    private final AugmentModel augment;
    private final int offsetU;
    private final int offsetV;
    private final EnumSet<Layer> layers = EnumSet.of(Layer.BASE);
    private Predicate<ModelMechArmor> condition = armor -> true;
    private Predicate<ModelMechArmor> filter = armor -> true;
    private Motion motion;
    private String name;
    private int textureU;
    private int textureV;
    private float[] lastBox;

    MechArmorPart(ModelBase model, ModelRenderer anchor, AugmentModel augment, int offsetU, int offsetV, int u, int v) {
        this.model = model;
        this.anchor = anchor;
        this.augment = augment;
        this.offsetU = offsetU;
        this.offsetV = offsetV;
        this.textureU = offsetU + u;
        this.textureV = offsetV + v;
        this.renderer = new ModelRenderer(model, textureU, textureV);
    }

    public MechArmorPart box(float x, float y, float z, int width, int height, int depth) {
        return box(x, y, z, width, height, depth, 0F);
    }

    public MechArmorPart box(float x, float y, float z, int width, int height, int depth, float inflate) {
        renderer.addBox(x, y, z, width, height, depth, inflate);
        lastBox = new float[] { x, y, z, width, height, depth, inflate };
        return this;
    }

    public MechArmorPart scale(float x, float y, float z) {
        renderer.cubeList.remove(renderer.cubeList.size() - 1);
        renderer.cubeList.add(new ScaledBox(renderer, textureU, textureV, lastBox, x, y, z));
        return this;
    }

    public MechArmorPart mirrored() {
        renderer.mirror = true;
        return this;
    }

    public MechArmorPart pivot(float x, float y, float z) {
        renderer.setRotationPoint(x, y, z);
        return this;
    }

    public MechArmorPart rotate(float x, float y, float z) {
        renderer.rotateAngleX = (float) Math.toRadians(x);
        renderer.rotateAngleY = (float) Math.toRadians(y);
        renderer.rotateAngleZ = (float) Math.toRadians(z);
        return this;
    }

    public MechArmorPart layers(Layer... extra) {
        Collections.addAll(layers, extra);
        return this;
    }

    public MechArmorPart named(String name) {
        this.name = name;
        return this;
    }

    public MechArmorPart withFrame() {
        condition = ModelMechArmor::isFramed;
        return this;
    }

    public MechArmorPart withoutFrame() {
        condition = armor -> !armor.isFramed();
        return this;
    }

    public MechArmorPart withCore() {
        condition = ModelMechArmor::hasCore;
        return this;
    }

    public MechArmorPart onlyWhen(Predicate<ModelMechArmor> filter) {
        this.filter = filter;
        return this;
    }

    public MechArmorPart motion(Motion motion) {
        this.motion = motion;
        return this;
    }

    public ModelRenderer child(int u, int v) {
        ModelRenderer child = new ModelRenderer(model, offsetU + u, offsetV + v);
        renderer.addChild(child);
        return child;
    }

    public ModelRenderer renderer() {
        return renderer;
    }

    ModelRenderer root() {
        return anchor != null ? anchor : renderer;
    }

    AugmentModel augment() {
        return augment;
    }

    boolean hasLayer(Layer layer) {
        return layers.contains(layer);
    }

    boolean isVisible(ModelMechArmor armor) {
        if (!root().showModel || !filter.test(armor)) return false;
        if (name != null && armor.isHidden(name)) return false;
        return augment != null ? armor.isActive(augment) : condition.test(armor);
    }

    void render(ArmorRenderContext context) {
        if (anchor != null) anchor.postRender(context.scale());
        if (motion != null) motion.apply(context);
        renderer.render(context.scale());
    }

    private static final class ScaledBox extends ModelBox {

        private final float scaleX;
        private final float scaleY;
        private final float scaleZ;
        private final float centerX;
        private final float centerY;
        private final float centerZ;

        ScaledBox(ModelRenderer renderer, int u, int v, float[] box, float scaleX, float scaleY, float scaleZ) {
            super(renderer, u, v, box[0], box[1], box[2], (int) box[3], (int) box[4], (int) box[5], box[6]);
            this.scaleX = scaleX;
            this.scaleY = scaleY;
            this.scaleZ = scaleZ;
            this.centerX = box[0] + box[3] / 2F;
            this.centerY = box[1] + box[4] / 2F;
            this.centerZ = box[2] + box[5] / 2F;
        }

        @Override
        public void render(Tessellator tessellator, float scale) {
            GL11.glPushMatrix();
            GL11.glTranslatef(centerX * scale, centerY * scale, centerZ * scale);
            GL11.glScalef(scaleX, scaleY, scaleZ);
            GL11.glTranslatef(-centerX * scale, -centerY * scale, -centerZ * scale);
            super.render(tessellator, scale);
            GL11.glPopMatrix();
        }
    }
}
