package tectech.voidcraft.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

import com.gtnewhorizon.gtnhlib.client.renderer.shader.ShaderProgram;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.render.shader.ShaderHandle;
import gregtech.common.render.shader.SharedShaders;
import tectech.voidcraft.ship.VoidcraftBlueprint;

/**
 * Draws a build's hologram inside a GUI rectangle (the assembler controller screen): the same model and tinted look
 * as the hologram over the control room's table, scaled to fit the rectangle and turned by the given angles.
 *
 * <p>
 * Called from the screen's widget with the GL matrix already at the widget's top-left corner (GUI pixels, y down).
 */
@SideOnly(Side.CLIENT)
public final class AssemblerScreenHologram {

    /** Hologram tint (the table hologram's cyan) and the problem tint. */
    private static final float[] TINT_OK = { 0.4F, 0.9F, 1.0F, 0.6F };
    private static final float[] TINT_PROBLEM = { 1.0F, 0.45F, 0.4F, 0.6F };

    /** The fraction of the rectangle the model's bounding sphere fills. */
    private static final float FILL = 0.92F;

    private static final Matrix4f MODEL_MATRIX = new Matrix4f();

    private AssemblerScreenHologram() {}

    /**
     * @param build   the build to show (null draws nothing)
     * @param width   the rectangle's width (GUI pixels)
     * @param height  the rectangle's height
     * @param yaw     turn about the vertical axis (degrees)
     * @param pitch   tilt toward the viewer (degrees)
     * @param problem tint the hologram as a build with problems
     */
    public static void draw(VoidcraftBlueprint build, int width, int height, float yaw, float pitch, boolean problem) {
        if (build == null || !SharedShaders.ready()) {
            return;
        }
        ShipModel model = VoidcraftShipModelCache.get(build);
        if (model == null || model.vao == null) {
            return;
        }
        // Fit the model's bounding sphere, so no turn pushes it out of the rectangle.
        double radius = 0.5 * Math.sqrt(
            (double) model.width * model.width + (double) model.height * model.height
                + (double) model.depth * model.depth);
        float scale = (float) (FILL * Math.min(width, height) / (2.0 * Math.max(0.5, radius)));
        float[] tint = problem ? TINT_PROBLEM : TINT_OK;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);

            // GUI y points down: flip it, so the build's up is up on screen.
            GL11.glTranslatef(width / 2.0F, height / 2.0F, 150.0F);
            GL11.glScalef(scale, -scale, scale);
            GL11.glRotatef(pitch, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(yaw, 0.0F, 1.0F, 0.0F);

            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            ShaderHandle shader = SharedShaders.textured();
            shader.use();
            GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), tint[0], tint[1], tint[2], tint[3]);
            // The blueprint cells span 0..n-1 on each axis: centre the model on the origin.
            shader.uploadModel(
                MODEL_MATRIX.identity()
                    .translate(-(model.width - 1) / 2.0F, -(model.height - 1) / 2.0F, -(model.depth - 1) / 2.0F));
            model.vao.render();
        } finally {
            ShaderProgram.clear();
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
