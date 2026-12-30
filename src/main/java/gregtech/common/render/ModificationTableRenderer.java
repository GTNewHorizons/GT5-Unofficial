package gregtech.common.render;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.gtnhlib.color.ColorResource;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.GTMod;
import gregtech.api.enums.Textures;
import gregtech.api.render.ISBRContext;
import gregtech.api.util.ColorUtils;
import gregtech.common.render.ModificationTableModel.Part;
import gregtech.common.render.ModificationTableModel.QuadConsumer;
import gregtech.common.render.ModificationTablePiece.Layer;

@SideOnly(Side.CLIENT)
public final class ModificationTableRenderer {

    private static final int SIZE = ModificationTablePiece.SIZE;
    private static final float CELL = ModificationTablePiece.CELL;
    private static final int WHITE = 0xFFFFFF;

    private static final ColorResource[] CORES = { ColorUtils.mechArmorCore1, ColorUtils.mechArmorCore2,
        ColorUtils.mechArmorCore3, ColorUtils.mechArmorCore4 };
    private static final ColorResource[] PAINTS = { ColorUtils.modificationTablePaintRed,
        ColorUtils.modificationTablePaintOrange, ColorUtils.modificationTablePaintYellow,
        ColorUtils.modificationTablePaintGreen, ColorUtils.modificationTablePaintBlue,
        ColorUtils.modificationTablePaintIndigo, ColorUtils.modificationTablePaintViolet };
    private static final int[] PAINT_LIKE_CORE = { 0, 3, 4, 1 };

    private static final int ITEM_INDEX = 81;
    private static final int GRIP_ROW = 7;
    private static final float KNUCKLE_X = 0.95F;
    private static final float KNUCKLE_Y = -1.34F;
    private static final float FINGERTIP_Y = -2.44F;
    private static final float FINGER_LENGTH = 1.5F;
    private static final float LENS_DISTANCE = 0.82F;
    private static final float LENS_SIZE = 0.36F;
    private static final int LIGHT_STEPS = 8;
    private static final float LIGHT_STRENGTH = 0.5F;
    private static final float FULL_PAINT_SHADE = 180F;
    private static final float HOLOGRAM_STRENGTH = 0.8F;
    private static final float CORE_GLOW_STRENGTH = 0.6F;

    private static ModificationTableAnimation animation;
    private static int lists = -1;
    private static boolean reloadRegistered;
    private static boolean outdated = true;

    private ModificationTableRenderer() {}

    public static void render(World world, int blockX, int blockY, int blockZ, double x, double y, double z,
        ForgeDirection facing, float partialTicks) {
        prepare();
        animation.update(
            GTMod.clientProxy()
                .getAnimationTicks(),
            partialTicks);

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        GL11.glRotatef(rotation(facing), 0F, 1F, 0F);
        GL11.glScalef(1F / 16F, 1F / 16F, 1F / 16F);
        int brightness = world.getLightBrightnessForSkyBlocks(blockX, blockY, blockZ, 0);
        float lastX = OpenGlHelper.lastBrightnessX;
        float lastY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper
            .setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, brightness % 65536, (float) (brightness / 65536));
        draw(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
        GL11.glPopMatrix();
    }

    public static void renderItem() {
        prepare();
        animation.showFinished(ITEM_INDEX);
        draw(true);
    }

    public static void renderWorld(IBlockAccess world, int x, int y, int z, Block block, RenderBlocks renderBlocks,
        ForgeDirection facing) {
        double angle = Math.toRadians(rotation(facing));
        float cos = Math.round(Math.cos(angle));
        float sin = Math.round(Math.sin(angle));
        int brightness = block.getMixedBrightnessForBlock(world, x, y, z);
        boolean overridden = renderBlocks.hasOverrideBlockTexture();
        IIcon icon = overridden ? renderBlocks.overrideBlockTexture
            : Textures.BlockIcons.MODIFICATION_TABLE_MODEL.getIcon();

        emitWorld(false, x, y, z, cos, sin, brightness, icon, overridden);
        if (overridden) return;
        IIcon glow = Textures.BlockIcons.MODIFICATION_TABLE_MODEL_GLOW.getIcon();
        emitWorld(true, x, y, z, cos, sin, ISBRContext.MAX_BRIGHTNESS, glow, false);
    }

    private static void emitWorld(boolean glow, int x, int y, int z, float cos, float sin, int brightness, IIcon icon,
        boolean overridden) {
        Tessellator tessellator = Tessellator.instance;
        Part.FRAME.emit(glow, (xs, ys, zs, us, vs, normalX, normalY, normalZ) -> {
            float shade = glow ? 1F : shade(normalX * cos + normalZ * sin, normalY, normalZ * cos - normalX * sin);
            tessellator.setBrightness(brightness);
            tessellator.setColorOpaque_F(shade, shade, shade);
            float originU = overridden ? min(us) : 0F;
            float originV = overridden ? min(vs) : 0F;
            float scale = overridden ? 1F : 16F / ModificationTableModel.TEXTURE_SIZE;
            for (int i = 0; i < 4; i++) {
                float localX = xs[i] - 8F;
                float localZ = zs[i] - 8F;
                tessellator.addVertexWithUV(
                    x + 0.5 + (localX * cos + localZ * sin) / 16F,
                    y + ys[i] / 16F,
                    z + 0.5 + (localZ * cos - localX * sin) / 16F,
                    icon.getInterpolatedU((us[i] - originU) * scale),
                    icon.getInterpolatedV((vs[i] - originV) * scale));
            }
        });
    }

    private static float shade(float normalX, float normalY, float normalZ) {
        return Math.min(
            1F,
            normalX * normalX * 0.6F + normalZ * normalZ * 0.8F + normalY * normalY * (normalY > 0F ? 1F : 0.5F));
    }

    private static float min(float[] values) {
        return Math.min(Math.min(values[0], values[1]), Math.min(values[2], values[3]));
    }

    private static float rotation(ForgeDirection facing) {
        return switch (facing) {
            case SOUTH -> 180F;
            case WEST -> 90F;
            case EAST -> -90F;
            default -> 0F;
        };
    }

    private static void prepare() {
        if (!reloadRegistered && Minecraft.getMinecraft()
            .getResourceManager() instanceof IReloadableResourceManager manager) {
            reloadRegistered = true;
            manager.registerReloadListener(resources -> outdated = true);
        }
        if (!outdated) return;
        outdated = false;
        animation = new ModificationTableAnimation();
        if (lists >= 0) GL11.glDeleteLists(lists, Part.VALUES.length * 2);
        lists = GL11.glGenLists(Part.VALUES.length * 2);
        for (Part part : Part.VALUES) {
            compile(part, false, Textures.BlockIcons.MODIFICATION_TABLE_MODEL.getIcon());
            if (part.isGlowing()) compile(part, true, Textures.BlockIcons.MODIFICATION_TABLE_MODEL_GLOW.getIcon());
        }
    }

    private static void compile(Part part, boolean glow, IIcon icon) {
        Tessellator tessellator = Tessellator.instance;
        float scale = 16F / ModificationTableModel.TEXTURE_SIZE;
        QuadConsumer consumer = (xs, ys, zs, us, vs, normalX, normalY, normalZ) -> {
            tessellator.setNormal(normalX, normalY, normalZ);
            for (int i = 0; i < 4; i++) {
                tessellator.addVertexWithUV(
                    xs[i],
                    ys[i],
                    zs[i],
                    icon.getInterpolatedU(us[i] * scale),
                    icon.getInterpolatedV(vs[i] * scale));
            }
        };
        GL11.glNewList(list(part, glow), GL11.GL_COMPILE);
        tessellator.startDrawingQuads();
        part.emit(glow, consumer);
        tessellator.draw();
        GL11.glEndList();
    }

    private static int list(Part part, boolean glow) {
        return lists + part.ordinal() * 2 + (glow ? 1 : 0);
    }

    private static void call(Part part, boolean glow) {
        if (!glow || part.isGlowing()) GL11.glCallList(list(part, glow));
    }

    private static void draw(boolean withBody) {
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LIGHTING_BIT
                | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslatef(-8F, 0F, -8F);
        GL11.glEnable(GL11.GL_NORMALIZE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        color(WHITE);

        if (withBody) call(Part.FRAME, false);
        drawArm();
        drawProjector(false);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        drawPieces();

        float lastX = OpenGlHelper.lastBrightnessX;
        float lastY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        color(WHITE);
        if (withBody) call(Part.FRAME, true);
        drawProjector(true);
        if (animation.projected != null || animation.coreFlash > 0F) drawLights();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);

        GL11.glPopMatrix();
        GL11.glPopAttrib();
        color(WHITE);
    }

    private static void drawArm() {
        GL11.glPushMatrix();
        GL11.glTranslatef(
            ModificationTableAnimation.CENTER_X,
            ModificationTableAnimation.SHOULDER_Y,
            ModificationTableAnimation.SHOULDER_Z);
        GL11.glRotatef(animation.armPitch, 1F, 0F, 0F);
        drawJoint(Part.SHOULDER);
        GL11.glPushMatrix();
        GL11.glRotatef(animation.upperArmAngle, 0F, 0F, 1F);
        call(Part.UPPER_ARM, false);
        GL11.glPopMatrix();
        GL11.glTranslatef(animation.elbowX, animation.elbowY, 0F);
        drawJoint(Part.ELBOW);
        GL11.glRotatef(animation.forearmAngle, 0F, 0F, 1F);
        call(Part.FOREARM, false);
        GL11.glPopMatrix();

        GL11.glPushMatrix();
        GL11.glTranslatef(ModificationTableAnimation.CENTER_X, animation.wristY, animation.wristZ);
        GL11.glRotatef(-animation.handAngle, 1F, 0F, 0F);
        call(Part.HAND, false);
        drawFinger(-1F);
        drawFinger(1F);
        GL11.glPopMatrix();
    }

    private static void drawJoint(Part part) {
        GL11.glPushMatrix();
        GL11.glRotatef(90F, 1F, 0F, 0F);
        call(part, false);
        GL11.glPopMatrix();
    }

    private static void drawFinger(float side) {
        float x = animation.fingerReach - KNUCKLE_X, y = FINGERTIP_Y - KNUCKLE_Y;
        float distance = (float) Math.sqrt(x * x + y * y);
        float direction = (float) Math.toDegrees(Math.atan2(x, -y));
        float bend = (float) Math.toDegrees(Math.acos(Math.min(1F, distance / 2F / FINGER_LENGTH)));
        float upper = direction + bend, lower = direction - bend;

        GL11.glPushMatrix();
        GL11.glTranslatef(KNUCKLE_X * side, KNUCKLE_Y, 0F);
        GL11.glPushMatrix();
        GL11.glRotatef(upper * side, 0F, 0F, 1F);
        call(Part.FINGER, false);
        GL11.glPopMatrix();
        GL11.glTranslatef(
            ModificationTableAnimation.sin(upper) * FINGER_LENGTH * side,
            -ModificationTableAnimation.cos(upper) * FINGER_LENGTH,
            0F);
        drawJoint(Part.KNUCKLE);
        GL11.glRotatef(lower * side, 0F, 0F, 1F);
        call(Part.FINGER_END, false);
        GL11.glPopMatrix();

        GL11.glPushMatrix();
        GL11.glTranslatef(animation.fingerReach * side, 0F, 0F);
        call(Part.FINGERTIP, false);
        GL11.glPopMatrix();
    }

    private static void drawProjector(boolean glow) {
        GL11.glPushMatrix();
        GL11.glTranslatef(
            ModificationTableAnimation.CENTER_X,
            ModificationTableAnimation.PROJECTOR_Y,
            ModificationTableAnimation.PROJECTOR_Z);
        GL11.glRotatef(90F - animation.projectorAngle, 1F, 0F, 0F);
        if (glow) {
            color(
                mix(rgb(ColorUtils.modificationTableLens), rgb(ColorUtils.modificationTableLensLit), animation.light));
            call(Part.PROJECTOR_LENS, true);
            color(WHITE);
        } else {
            call(Part.PROJECTOR, false);
            GL11.glRotatef(90F, 0F, 0F, 1F);
            call(Part.PROJECTOR_DRUM, false);
        }
        GL11.glPopMatrix();
    }

    private static void drawPieces() {
        if (animation.onPlate != null) {
            GL11.glPushMatrix();
            moveToPlate(animation.onPlate);
            drawLayer(animation.onPlate, animation.onPlateHeight, Float.POSITIVE_INFINITY);
            GL11.glPopMatrix();
        }
        if (animation.held != null) {
            GL11.glPushMatrix();
            moveTo(animation.held, animation.handY, animation.handZ, animation.handAngle);
            drawLayer(animation.held, Float.POSITIVE_INFINITY);
            GL11.glPopMatrix();
        }
        if (animation.coreTop > 0F) {
            GL11.glPushMatrix();
            moveToLandedCores();
            drawLayer(Layer.CORES, animation.coreTop, Float.POSITIVE_INFINITY);
            GL11.glPopMatrix();
        }
        if (animation.projected != null && animation.solid > 0F) {
            GL11.glPushMatrix();
            moveToProjected();
            drawLayer(animation.projected, solidEdge(animation.piece.outline(animation.projected)));
            GL11.glPopMatrix();
        }
    }

    private static void moveToProjected() {
        if (animation.projectedOnPlate) {
            moveToPlate(animation.projected);
        } else {
            moveTo(
                animation.projected,
                ModificationTableAnimation.FORMING_Y,
                ModificationTableAnimation.FORMING_Z,
                ModificationTableAnimation.FORMING_ANGLE);
        }
    }

    private static void moveToPlate(Layer layer) {
        moveTo(
            layer,
            ModificationTableAnimation.plateY(GRIP_ROW),
            ModificationTableAnimation.plateZ(GRIP_ROW),
            ModificationTableAnimation.PLATE_TILT);
    }

    private static void moveToLandedCores() {
        float row = animation.piece.gripRow(Layer.CORES);
        moveTo(
            ModificationTablePiece.HEIGHT,
            ModificationTableAnimation.plateY(row),
            ModificationTableAnimation.plateZ(row),
            ModificationTableAnimation.PLATE_TILT);
    }

    private static void moveTo(Layer layer, float y, float z, float angle) {
        moveTo(ModificationTablePiece.gripHeight(layer), y, z, angle);
    }

    private static void moveTo(float height, float y, float z, float angle) {
        GL11.glTranslatef(ModificationTableAnimation.CENTER_X, y, z);
        GL11.glRotatef(-angle, 1F, 0F, 0F);
        GL11.glTranslatef(0F, -height, 0F);
    }

    private static float solidEdge(float[] outline) {
        return animation.solid >= 1F ? Float.POSITIVE_INFINITY
            : ModificationTableAnimation.mix(outline[0], outline[1], animation.solid);
    }

    private static void drawLayer(Layer layer, float end) {
        drawLayer(layer, Float.POSITIVE_INFINITY, end);
    }

    private static void drawLayer(Layer layer, float highest, float end) {
        int core = core(), paint = paint();
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        forEachCell(layer, Float.NEGATIVE_INFINITY, end, (cell, x0, z0, x1, z1, top, sides) -> {
            tessellator.setColorOpaque_I(cellColor(layer, cell, core, paint));
            cell(tessellator, x0, z0, x1, z1, Math.min(top, highest), sides);
        });
        tessellator.draw();
    }

    private static void drawLights() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL11.glDepthMask(false);
        if (animation.projected != null) drawProjection();
        if (animation.coreFlash > 0F) drawCoreFlash();
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void drawCoreFlash() {
        GL11.glPushMatrix();
        moveToPlate(Layer.FINISHED);
        drawCoreGlow(Layer.FINISHED, Float.POSITIVE_INFINITY);
        GL11.glPopMatrix();
        GL11.glPushMatrix();
        moveToLandedCores();
        drawCoreGlow(Layer.CORES, animation.coreTop);
        GL11.glPopMatrix();
    }

    private static void drawCoreGlow(Layer layer, float highest) {
        int core = core();
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        forEachCell(layer, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, (cell, x0, z0, x1, z1, top, sides) -> {
            float glow = animation.piece.coreGlow[cell] * animation.coreFlash * CORE_GLOW_STRENGTH;
            if (glow <= 0F) return;
            tessellator.setColorOpaque_I(shaded(core, glow));
            cell(tessellator, x0, z0, x1, z1, Math.min(top, highest), sides);
        });
        tessellator.draw();
    }

    private static void drawProjection() {
        Layer layer = animation.projected;
        float[] outline = animation.piece.outline(layer);
        GL11.glPushMatrix();
        moveToProjected();
        Tessellator tessellator = Tessellator.instance;
        if (animation.hologram > 0F && animation.solid < 1F) {
            int hologram = rgb(ColorUtils.modificationTableHologram);
            int core = core(), paint = paint();
            float strength = animation.hologram * HOLOGRAM_STRENGTH;
            float start = animation.solid > 0F ? solidEdge(outline) : Float.NEGATIVE_INFINITY;
            tessellator.startDrawingQuads();
            forEachCell(layer, start, Float.POSITIVE_INFINITY, (cell, x0, z0, x1, z1, top, sides) -> {
                float bright = 0.16F + 0.95F * brightness(cellColor(layer, cell, core, paint));
                tessellator.setColorOpaque_I(shaded(shaded(hologram, bright), strength));
                cell(tessellator, x0, z0, x1, z1, top, sides);
            });
            tessellator.draw();
        }
        if (animation.light > 0F) {
            tessellator.startDrawingQuads();
            drawLightCone(tessellator, outline, ModificationTablePiece.gripHeight(layer));
            tessellator.draw();
        }
        GL11.glPopMatrix();
    }

    private static void drawLightCone(Tessellator tessellator, float[] outline, float height) {
        boolean onPlate = animation.projectedOnPlate;
        float angle = onPlate ? ModificationTableAnimation.PLATE_TILT : ModificationTableAnimation.FORMING_ANGLE;
        float y = ModificationTableAnimation.PROJECTOR_Y
            - (onPlate ? ModificationTableAnimation.plateY(GRIP_ROW) : ModificationTableAnimation.FORMING_Y);
        float z = ModificationTableAnimation.PROJECTOR_Z
            - (onPlate ? ModificationTableAnimation.plateZ(GRIP_ROW) : ModificationTableAnimation.FORMING_Z);
        float sin = ModificationTableAnimation.sin(angle), cos = ModificationTableAnimation.cos(angle);
        float lensY = y * cos - z * sin, lensZ = y * sin + z * cos;
        float shorten = 1F - LENS_DISTANCE / (float) Math.sqrt(lensY * lensY + lensZ * lensZ);
        float upY = lensZ * LENS_SIZE / (float) Math.sqrt(lensY * lensY + lensZ * lensZ);
        float upZ = -lensY * LENS_SIZE / (float) Math.sqrt(lensY * lensY + lensZ * lensZ);
        lensY = lensY * shorten + height;
        lensZ *= shorten;
        float[] startX = { -LENS_SIZE, LENS_SIZE, LENS_SIZE, -LENS_SIZE };
        float[] startY = { lensY - upY, lensY - upY, lensY + upY, lensY + upY };
        float[] startZ = { lensZ - upZ, lensZ - upZ, lensZ + upZ, lensZ + upZ };
        float[] endX = { -outline[2], outline[2], outline[2], -outline[2] };
        float[] endZ = { outline[0], outline[0], outline[1], outline[1] };
        int light = rgb(ColorUtils.modificationTableLight);
        for (int step = 0; step < LIGHT_STEPS; step++) {
            float from = (float) step / LIGHT_STEPS, to = (step + 1F) / LIGHT_STEPS;
            float bright = 0.08F + 0.92F * (float) Math.pow(1F - from, 1.15);
            tessellator.setColorOpaque_I(shaded(light, bright * animation.light * LIGHT_STRENGTH));
            for (int left = 0; left < 4; left++) {
                int right = (left + 1) % 4;
                lightVertex(
                    tessellator,
                    startX[left],
                    startY[left],
                    startZ[left],
                    endX[left],
                    height,
                    endZ[left],
                    from);
                lightVertex(
                    tessellator,
                    startX[right],
                    startY[right],
                    startZ[right],
                    endX[right],
                    height,
                    endZ[right],
                    from);
                lightVertex(
                    tessellator,
                    startX[right],
                    startY[right],
                    startZ[right],
                    endX[right],
                    height,
                    endZ[right],
                    to);
                lightVertex(tessellator, startX[left], startY[left], startZ[left], endX[left], height, endZ[left], to);
            }
        }
    }

    private static void lightVertex(Tessellator tessellator, float startX, float startY, float startZ, float endX,
        float endY, float endZ, float progress) {
        tessellator.addVertex(
            ModificationTableAnimation.mix(startX, endX, progress),
            ModificationTableAnimation.mix(startY, endY, progress),
            ModificationTableAnimation.mix(startZ, endZ, progress));
    }

    @FunctionalInterface
    private interface CellConsumer {

        void accept(int cell, float x0, float z0, float x1, float z1, float top, float[] sides);
    }

    private static void forEachCell(Layer layer, float start, float end, CellConsumer consumer) {
        ModificationTablePiece piece = animation.piece;
        float gripRow = piece.gripRow(layer);
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                float top = piece.height(layer, column, row);
                if (top <= 0F) continue;
                float[] sides = { piece.height(layer, column, row + 1), piece.height(layer, column, row - 1),
                    piece.height(layer, column + 1, row), piece.height(layer, column - 1, row) };
                float x = (ModificationTablePiece.CENTER - column) * CELL;
                float z = (gripRow - row) * CELL;
                float x0 = x - CELL / 2F;
                float x1 = x + CELL / 2F;
                float z0 = z - CELL / 2F;
                float z1 = z + CELL / 2F;
                if (z1 <= start || z0 >= end) continue;
                if (z0 < start) {
                    z0 = start;
                    sides[0] = top;
                }
                if (z1 > end) {
                    z1 = end;
                    sides[1] = 0F;
                }
                consumer.accept(row * SIZE + column, x0, z0, x1, z1, top, sides);
            }
        }
    }

    private static int cellColor(Layer layer, int cell, int core, int paint) {
        ModificationTablePiece piece = animation.piece;
        if (layer == Layer.SKELETON) return piece.baseColor[cell];
        if (layer != Layer.FRAME && piece.isCore(cell)) return coreColor(piece.coreShade[cell], core);
        float shade = piece.shade[cell];
        return switch (piece.pixels[cell]) {
            case VISOR -> shaded(WHITE, shade * 0.92F / 255F);
            default -> shaded(paint, shade / FULL_PAINT_SHADE);
        };
    }

    private static int coreColor(float shade, int core) {
        float bright = shade > 240F ? 0.5F : shade > 190F ? 0.16F : 0F;
        return mix(core, WHITE, Math.max(bright, animation.coreFlash * 0.7F));
    }

    private static int core() {
        int core = (int) Math.floorMod(animation.index + Math.floorDiv(animation.index, 4L), 4L);
        if (PAINT_LIKE_CORE[core] == paintIndex()) core = (core + 1) % CORES.length;
        return rgb(CORES[core]);
    }

    private static int paint() {
        return rgb(PAINTS[paintIndex()]);
    }

    private static int paintIndex() {
        return (int) Math.floorMod(animation.index, (long) PAINTS.length);
    }

    private static int shaded(int color, float shade) {
        return Math.min(255, (int) ((color >> 16 & 0xFF) * shade)) << 16
            | Math.min(255, (int) ((color >> 8 & 0xFF) * shade)) << 8
            | Math.min(255, (int) ((color & 0xFF) * shade));
    }

    private static int mix(int from, int to, float amount) {
        int r = (int) ((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * amount);
        int g = (int) ((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * amount);
        int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * amount);
        return r << 16 | g << 8 | b;
    }

    private static float brightness(int color) {
        return ((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) / 765F;
    }

    private static int rgb(ColorResource color) {
        return color.getColor() & WHITE;
    }

    private static void color(int rgb) {
        GL11.glColor4f((rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F, 1F);
    }

    private static void cell(Tessellator t, float x0, float z0, float x1, float z1, float top, float[] sides) {
        t.setNormal(0F, 1F, 0F);
        t.addVertex(x1, top, z1);
        t.addVertex(x1, top, z0);
        t.addVertex(x0, top, z0);
        t.addVertex(x0, top, z1);
        t.setNormal(0F, -1F, 0F);
        t.addVertex(x0, 0F, z1);
        t.addVertex(x0, 0F, z0);
        t.addVertex(x1, 0F, z0);
        t.addVertex(x1, 0F, z1);
        if (sides[0] < top) {
            t.setNormal(0F, 0F, -1F);
            t.addVertex(x1, top, z0);
            t.addVertex(x1, sides[0], z0);
            t.addVertex(x0, sides[0], z0);
            t.addVertex(x0, top, z0);
        }
        if (sides[1] < top) {
            t.setNormal(0F, 0F, 1F);
            t.addVertex(x0, top, z1);
            t.addVertex(x0, sides[1], z1);
            t.addVertex(x1, sides[1], z1);
            t.addVertex(x1, top, z1);
        }
        if (sides[2] < top) {
            t.setNormal(-1F, 0F, 0F);
            t.addVertex(x0, top, z0);
            t.addVertex(x0, sides[2], z0);
            t.addVertex(x0, sides[2], z1);
            t.addVertex(x0, top, z1);
        }
        if (sides[3] < top) {
            t.setNormal(1F, 0F, 0F);
            t.addVertex(x1, top, z1);
            t.addVertex(x1, sides[3], z1);
            t.addVertex(x1, sides[3], z0);
            t.addVertex(x1, top, z0);
        }
    }
}
