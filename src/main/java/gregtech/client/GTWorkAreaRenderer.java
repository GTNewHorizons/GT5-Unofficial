package gregtech.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.misc.WorkAreaChunk;
import gregtech.common.misc.workarea.IWorkAreaProvider;
import gregtech.common.misc.workarea.WorkAreaProviderRegistry;

@SideOnly(Side.CLIENT)
public class GTWorkAreaRenderer {

    private static final int WORK_AREA_MINED_CHUNK_COLOR = 0x808080;
    private static final int WORK_AREA_CURRENT_CHUNK_COLOR = 0x00FF00;
    private static final int WORK_AREA_PENDING_CHUNK_COLOR = 0xFFD700;
    private static final int WORK_AREA_ACTIVE_CHUNK_COLOR = 0x00FF00;
    private static final int WORK_AREA_INACTIVE_CHUNK_COLOR = 0x808080;
    private static final int WORK_AREA_COLOR = 0x9003fc;
    private static final int WORK_AREA_FACE_ALPHA = 38; // ~15% of 255
    private static final float NUMBER_SCALE = 0.6F;

    private double[][] mergedBoxes = {};
    private BoxUnion mergedAreas = new BoxUnion(new ArrayList<>());

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();

        if (mc == null || mc.theWorld == null || mc.renderViewEntity == null) {
            return;
        }

        Entity camera = mc.renderViewEntity;

        double cameraX = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * event.partialTicks;
        double cameraY = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * event.partialTicks;
        double cameraZ = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * event.partialTicks;

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_LINE_BIT
                | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();

        GL11.glTranslated(-cameraX, -cameraY, -cameraZ);

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);

        GL11.glDepthMask(false);

        GL11.glLineWidth(2.0F);

        final List<double[]> boxesToMerge = new ArrayList<>();
        final List<IWorkAreaProvider> providers = WorkAreaProviderRegistry.getActiveProvidersSnapshot();
        for (int p = 0; p < providers.size(); p++) {
            final IWorkAreaProvider workAreaProvider = providers.get(p);
            if (!workAreaProvider.isWorkAreaShown() || workAreaProvider.getWorkAreaWorld() != mc.theWorld) {
                WorkAreaProviderRegistry.unregister(workAreaProvider);
                continue;
            }

            AxisAlignedBB workArea = workAreaProvider.getWorkAreaAABB();
            if (workArea == null) {
                continue;
            }

            if (workAreaProvider.isWorkAreaMerged()) {
                boxesToMerge.add(
                    new double[] { workArea.minX, workArea.minY, workArea.minZ, workArea.maxX, workArea.maxY,
                        workArea.maxZ });
                continue;
            }

            drawWorkAreaFaces(workArea);
            // AxisAlignedBB must not be offset with -cameraX/Y/Z
            RenderGlobal.drawOutlinedBoundingBox(workArea, WORK_AREA_COLOR);

            if (workAreaProvider.shouldRenderWorkAreaChunkNumbers()) {
                final List<WorkAreaChunk> chunks = workAreaProvider.getWorkAreaChunksInWorkOrder();
                for (int c = 0; c < chunks.size(); c++) {
                    final WorkAreaChunk chunk = chunks.get(c);
                    double numberX = (chunk.chunkX() << 4) + 8.0D;
                    double numberY = workAreaProvider.getWorkAreaNumberY();
                    double numberZ = (chunk.chunkZ() << 4) + 8.0D;

                    boolean drawInFrontOfClouds = hasLineOfSightToText(
                        mc,
                        camera,
                        cameraX,
                        cameraY,
                        cameraZ,
                        numberX,
                        numberY,
                        numberZ);

                    renderChunkNumber(
                        mc.fontRenderer,
                        String.valueOf(chunk.order()),
                        numberX,
                        numberY,
                        numberZ,
                        getChunkNumberColor(workAreaProvider.getWorkAreaChunkState(chunk)),
                        drawInFrontOfClouds);
                }
            }
        }

        drawMergedAreas(boxesToMerge);

        GL11.glDepthMask(true);

        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.@NotNull Unload event) {
        if (event.world.isRemote) {
            WorkAreaProviderRegistry.clear();
        }
    }

    private void drawMergedAreas(@NotNull List<double[]> boxes) {
        final double[][] current = boxes.toArray(new double[0][]);
        if (!Arrays.deepEquals(current, mergedBoxes)) {
            mergedBoxes = current;
            mergedAreas = new BoxUnion(boxes);
        }
        if (current.length == 0) return;

        final Tessellator tessellator = Tessellator.instance;

        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_I(WORK_AREA_COLOR, WORK_AREA_FACE_ALPHA);
        for (double[] face : mergedAreas.faces) {
            tessellator.addVertex(face[0], face[1], face[2]);
            tessellator.addVertex(face[3], face[1], face[5]);
            tessellator.addVertex(face[3], face[4], face[5]);
            tessellator.addVertex(face[0], face[4], face[2]);
        }
        tessellator.draw();

        tessellator.startDrawing(GL11.GL_LINES);
        tessellator.setColorOpaque_I(WORK_AREA_COLOR);
        for (double[] edge : mergedAreas.edges) {
            tessellator.addVertex(edge[0], edge[1], edge[2]);
            tessellator.addVertex(edge[3], edge[4], edge[5]);
        }
        tessellator.draw();
    }

    private void drawWorkAreaFaces(@NotNull AxisAlignedBB box) {
        Tessellator tessellator = Tessellator.instance;

        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_I(WORK_AREA_COLOR, WORK_AREA_FACE_ALPHA);

        double minX = box.minX;
        double minY = box.minY;
        double minZ = box.minZ;
        double maxX = box.maxX;
        double maxY = box.maxY;
        double maxZ = box.maxZ;

        // North face - minZ
        tessellator.addVertex(minX, minY, minZ);
        tessellator.addVertex(maxX, minY, minZ);
        tessellator.addVertex(maxX, maxY, minZ);
        tessellator.addVertex(minX, maxY, minZ);

        // South face - maxZ
        tessellator.addVertex(maxX, minY, maxZ);
        tessellator.addVertex(minX, minY, maxZ);
        tessellator.addVertex(minX, maxY, maxZ);
        tessellator.addVertex(maxX, maxY, maxZ);

        // West face - minX
        tessellator.addVertex(minX, minY, maxZ);
        tessellator.addVertex(minX, minY, minZ);
        tessellator.addVertex(minX, maxY, minZ);
        tessellator.addVertex(minX, maxY, maxZ);

        // East face - maxX
        tessellator.addVertex(maxX, minY, minZ);
        tessellator.addVertex(maxX, minY, maxZ);
        tessellator.addVertex(maxX, maxY, maxZ);
        tessellator.addVertex(maxX, maxY, minZ);

        tessellator.draw();
    }

    private void renderChunkNumber(@NotNull FontRenderer fontRenderer, String text, double x, double y, double z,
        int color, boolean ignoreDepth) {
        GL11.glPushMatrix();

        GL11.glTranslated(x, y, z);

        GL11.glRotatef(-RenderManager.instance.playerViewY, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(RenderManager.instance.playerViewX, 1.0F, 0.0F, 0.0F);

        GL11.glScalef(-NUMBER_SCALE, -NUMBER_SCALE, NUMBER_SCALE);

        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);

        GL11.glDepthMask(false);

        if (ignoreDepth) {
            /*
             * We already checked block line-of-sight with rayTraceBlocks.
             * This makes the number appear in front of clouds, without making it
             * appear through solid blocks in normal cases.
             */
            GL11.glDepthFunc(GL11.GL_ALWAYS);
        } else {
            GL11.glDepthFunc(GL11.GL_LEQUAL);
        }

        int width = fontRenderer.getStringWidth(text);
        fontRenderer.drawString(text, -width / 2, 0, color);

        // Back to the state the boxes are drawn with
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDisable(GL11.GL_TEXTURE_2D);

        GL11.glPopMatrix();
    }

    private int getChunkNumberColor(@NotNull IWorkAreaProvider.WorkAreaChunkState state) {
        return switch (state) {
            case MINED -> WORK_AREA_MINED_CHUNK_COLOR;
            case CURRENT -> WORK_AREA_CURRENT_CHUNK_COLOR;
            case PENDING -> WORK_AREA_PENDING_CHUNK_COLOR;
            case ACTIVE -> WORK_AREA_ACTIVE_CHUNK_COLOR;
            case INACTIVE -> WORK_AREA_INACTIVE_CHUNK_COLOR;
        };
    }

    private final Vec3 rayStart = Vec3.createVectorHelper(0, 0, 0);
    private final Vec3 rayEnd = Vec3.createVectorHelper(0, 0, 0);

    private boolean hasLineOfSightToText(@NotNull Minecraft mc, @NotNull Entity camera, double cameraX, double cameraY,
        double cameraZ, double textX, double textY, double textZ) {
        if (mc.theWorld == null) {
            return false;
        }

        rayStart.xCoord = cameraX;
        rayStart.yCoord = cameraY + camera.getEyeHeight();
        rayStart.zCoord = cameraZ;

        rayEnd.xCoord = textX;
        rayEnd.yCoord = textY;
        rayEnd.zCoord = textZ;

        /*
         * MCP name for rayTraceBlocks(
         * Vec3 start, Vec3 end, bool stopOnLiquid, bool ignoreBlockWithoutBoundingBox, bool returnLastUncollidableBlock
         * ) in MC 1.7.10.
         */
        MovingObjectPosition hit = mc.theWorld.func_147447_a(rayStart, rayEnd, false, true, false);

        return hit == null;
    }
}
