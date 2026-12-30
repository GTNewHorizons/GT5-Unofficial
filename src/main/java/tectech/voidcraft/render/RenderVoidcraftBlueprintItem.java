package tectech.voidcraft.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.client.IItemRenderer;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

import com.gtnewhorizon.gtnhlib.client.renderer.shader.ShaderProgram;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.render.shader.RenderState;
import gregtech.common.render.shader.ShaderHandle;
import gregtech.common.render.shader.SharedShaders;
import tectech.voidcraft.item.ItemVoidbaseBlueprint;
import tectech.voidcraft.item.ItemVoidcraft;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * {@link RenderVoidcraftBlueprintItem} is the item renderer for the 3D craft model. The same VAO as the in-flight fleet
 * renderer is used for both blueprint models through {@link ShipModelBuilder} and {@link VoidcraftShipModelCache}. The
 * model is used in inventory slots, hand, and dropped items instead of a flat texture. The Voidbase blueprint is a
 * half-transparent cyan hologram, and the Voidcraft is solid.
 *
 * <p>
 * The renderer is registered per item through
 * {@link net.minecraftforge.client.MinecraftForgeClient#registerItemRenderer} and
 * {@code ClientProxy#registerRenderInfo}. The model is placed inside the standard 3D item-box transform used by Forge
 * for block-style item icons. The item box spans 0 to 1 on each axis and is centered at 0.5 on each axis in slots and
 * hand. The model is scaled so the longest blueprint axis fits the slot. A dropped item is centered at the entity
 * origin.
 *
 * <p>
 * Stacks without a blueprint payload are not claimed, so the vanilla flat icon is used. Empty or corrupt payloads are
 * included in this fallback.
 */
@SideOnly(Side.CLIENT)
public class RenderVoidcraftBlueprintItem implements IItemRenderer {

    /**
     * The fraction of the item box used to scale the model. A small margin remains inside the slot.
     */
    private static final double MODEL_FIT = 0.85;

    /** The scratch matrix for model composition on the client render thread. */
    private static final Matrix4f MODEL_MATRIX = new Matrix4f();

    /**
     * The Voidbase blueprint hologram is half-transparent and cyan. Alpha blending is enabled with depth writes off, so
     * the shell is see-through in both directions.
     */
    private static final float HOLOGRAM_R = 0.4F;
    private static final float HOLOGRAM_G = 0.9F;
    private static final float HOLOGRAM_B = 1.0F;
    private static final float HOLOGRAM_ALPHA = 0.5F;

    /** The item kind for this renderer, either the Voidbase blueprint station item or the Voidcraft ship item. */
    private final boolean base;

    public RenderVoidcraftBlueprintItem(boolean base) {
        this.base = base;
    }

    /**
     * Returns the per-cell scale that fits a model into {@link #MODEL_FIT} of the item box. The result is 0 for a
     * degenerate model.
     *
     * @param maxAxis the longest blueprint axis in cells
     * @return the per-cell scale
     */
    public static double fitScale(int maxAxis) {
        return maxAxis <= 0 ? 0.0 : MODEL_FIT / maxAxis;
    }

    /**
     * Returns whether the stack has a blueprint grid payload.
     *
     * @param stack the item stack
     * @return true when the payload is present
     */
    public static boolean hasBlueprint(ItemStack stack) {
        NBTTagCompound nbt = stack == null ? null : stack.getTagCompound();
        return nbt != null && nbt.hasKey(VoidcraftNbt.TAG_GRID);
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        if (type != ItemRenderType.INVENTORY && type != ItemRenderType.EQUIPPED
            && type != ItemRenderType.EQUIPPED_FIRST_PERSON
            && type != ItemRenderType.ENTITY) {
            return false;
        }
        return hasBlueprint(item);
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        switch (type) {
            case INVENTORY:
                return helper == ItemRendererHelper.INVENTORY_BLOCK;
            case EQUIPPED:
            case EQUIPPED_FIRST_PERSON:
                return helper == ItemRendererHelper.EQUIPPED_BLOCK;
            case ENTITY:
                return helper == ItemRendererHelper.BLOCK_3D || helper == ItemRendererHelper.ENTITY_BOBBING;
            default:
                return false;
        }
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        if (!SharedShaders.ready()) {
            return;
        }
        VoidcraftBlueprint blueprint = base ? ItemVoidbaseBlueprint.getBlueprint(item)
            : ItemVoidcraft.getBlueprint(item);
        if (blueprint == null) {
            return;
        }
        ShipModel model = VoidcraftShipModelCache.get(blueprint);
        if (model == null || model.maxAxis() == 0) {
            return;
        }

        // The item box is centered at (0.5, 0.5, 0.5) in the caller transform. A dropped item is centered on the entity
        // origin.
        final Matrix4f matrix = MODEL_MATRIX.identity();
        if (type != ItemRenderType.ENTITY) {
            matrix.translate(0.5F, 0.5F, 0.5F);
        }
        matrix.scale((float) fitScale(model.maxAxis()));
        // The blueprint cells span 0 to n-1 on each axis. The cells are centered on the origin.
        matrix.translate(-(model.width - 1) / 2.0F, -(model.height - 1) / 2.0F, -(model.depth - 1) / 2.0F);

        // Culling is disabled for the hollow hull and thin cover quads. Back sides are depth-occluded by the cube
        // volume, so the wanted faces are drawn.
        final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final long blend = RenderState.savedBlendFunc();
        final boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final int alphaFunc = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        final float alphaRef = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
        GL11.glDisable(GL11.GL_CULL_FACE);
        if (base) {
            // The Voidbase hologram is alpha-blended with a lowered alpha test. Depth writes are off so the shell is
            // see-through.
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
        } else {
            // The Voidcraft is solid like a standard 3D item icon. Blending is off and the alpha test is stricter.
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.5F);
            GL11.glDisable(GL11.GL_BLEND);
        }
        try {
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            final ShaderHandle shader = SharedShaders.textured();
            shader.use();
            if (base) {
                GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), HOLOGRAM_R, HOLOGRAM_G, HOLOGRAM_B, HOLOGRAM_ALPHA);
            } else {
                GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), 1.0F, 1.0F, 1.0F, 1.0F);
            }
            shader.uploadModel(matrix);
            model.vao.render();
            ShaderProgram.clear();
        } finally {
            GL11.glAlphaFunc(alphaFunc, alphaRef);
            GL11.glDepthMask(depthMask);
            RenderState.restoreBlendFunc(blend);
            RenderState.restore(GL11.GL_CULL_FACE, cull);
        }
    }
}
