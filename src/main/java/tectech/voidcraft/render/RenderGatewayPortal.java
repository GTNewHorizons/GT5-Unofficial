package tectech.voidcraft.render;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import com.gtnewhorizon.gtnhlib.client.renderer.shader.ShaderProgram;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.render.shader.RenderState;
import gregtech.common.render.shader.ShaderHandle;

/**
 * Portal quads are drawn for Dimensional Gateway openings.
 *
 * <p>
 * Each formed gateway opening from {@link GatewayPortals} is a quad flush with the outer face. The
 * {@code voidcraft_portal} shader has a starfield and a distant system star with parallax, plus a thin energy rim.
 *
 * <p>
 * The renderer runs from {@code RenderWorldLastEvent}. The quad is opaque and depth-tested and writes depth. Later
 * translucent effects sort correctly against the quad depth.
 */
@SideOnly(Side.CLIENT)
public final class RenderGatewayPortal {

    /**
     * The maximum portal distance from the camera is in blocks.
     *
     * <p>
     * Portals beyond this distance are not drawn.
     */
    private static final double MAX_DISTANCE = 160.0;

    private static final Matrix4f MODEL_MATRIX = new Matrix4f();

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        final Minecraft mc = Minecraft.getMinecraft();
        final World world = mc.theWorld;
        final Entity camera = mc.renderViewEntity;
        if (world == null || camera == null) {
            return;
        }
        final List<GatewayPortals.Portal> portals = GatewayPortals.current(world);
        if (portals.isEmpty()) {
            return;
        }
        final ShaderHandle shader = VoidcraftShaders.portal();
        if (shader == null || !shader.isValid()) {
            return;
        }
        final double camX = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * event.partialTicks;
        final double camY = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * event.partialTicks;
        final double camZ = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * event.partialTicks;
        final float time = (float) ((world.getTotalWorldTime() % 24000L) + event.partialTicks) / 20.0F;

        final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean blendOn = GL11.glIsEnabled(GL11.GL_BLEND);
        final long blend = RenderState.savedBlendFunc();
        final boolean depthMaskOn = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        try {
            shader.use();
            shader.uploadModel(MODEL_MATRIX.identity());
            GL20.glUniform1f(shader.loc(VoidcraftShaders.PORTAL_TIME), time);
            for (GatewayPortals.Portal p : portals) {
                final double dx = p.cx - camX, dy = p.cy - camY, dz = p.cz - camZ;
                if (dx * dx + dy * dy + dz * dz > MAX_DISTANCE * MAX_DISTANCE) {
                    continue;
                }
                GL20.glUniform3f(shader.loc(VoidcraftShaders.PORTAL_CENTER), (float) dx, (float) dy, (float) dz);
                GL20.glUniform3f(
                    shader.loc(VoidcraftShaders.PORTAL_RIGHT),
                    (float) (p.right[0] * p.half),
                    (float) (p.right[1] * p.half),
                    (float) (p.right[2] * p.half));
                GL20.glUniform3f(
                    shader.loc(VoidcraftShaders.PORTAL_UP),
                    (float) (p.up[0] * p.half),
                    (float) (p.up[1] * p.half),
                    (float) (p.up[2] * p.half));
                GL20.glUniform3f(shader.loc(VoidcraftShaders.PORTAL_IN), p.in[0], p.in[1], p.in[2]);
                if (p.starColor >= 0) {
                    GL20.glUniform4f(
                        shader.loc(VoidcraftShaders.PORTAL_STAR),
                        ((p.starColor >> 16) & 255) / 255.0F,
                        ((p.starColor >> 8) & 255) / 255.0F,
                        (p.starColor & 255) / 255.0F,
                        1.0F);
                } else {
                    GL20.glUniform4f(shader.loc(VoidcraftShaders.PORTAL_STAR), 0.0F, 0.0F, 0.0F, 0.0F);
                }
                GL20.glUniform1f(shader.loc(VoidcraftShaders.PORTAL_SEED), p.seed);
                VoidcraftGeometry.portalQuad()
                    .render();
            }
            ShaderProgram.clear();
        } finally {
            GL11.glDepthFunc(depthFunc);
            GL11.glDepthMask(depthMaskOn);
            RenderState.restoreBlendFunc(blend);
            RenderState.restore(GL11.GL_BLEND, blendOn);
            RenderState.restore(GL11.GL_CULL_FACE, cullOn);
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world != null && event.world.isRemote) {
            GatewayPortals.clear();
        }
    }
}
