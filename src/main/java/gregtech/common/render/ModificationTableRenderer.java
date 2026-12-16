package gregtech.common.render;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.gtnhlib.color.ColorResource;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.render.ISBRContext;
import gregtech.api.util.ColorUtils;

@SideOnly(Side.CLIENT)
public final class ModificationTableRenderer {

    private static final int NONE = -1;
    private static final int GLOW = 1 << 24;

    private static final ColorResource CARBON = ColorUtils.modificationTableCarbon;
    private static final ColorResource CARBON_WEAVE = ColorUtils.modificationTableCarbonWeave;
    private static final ColorResource STEEL_0 = ColorUtils.modificationTableSteel0;
    private static final ColorResource STEEL_1 = ColorUtils.modificationTableSteel1;
    private static final ColorResource STEEL_2 = ColorUtils.modificationTableSteel2;
    private static final ColorResource STEEL_3 = ColorUtils.modificationTableSteel3;
    private static final ColorResource PLATE_0 = ColorUtils.modificationTablePlate0;
    private static final ColorResource PLATE_1 = ColorUtils.modificationTablePlate1;
    private static final ColorResource PLATE_2 = ColorUtils.modificationTablePlate2;
    private static final ColorResource PLATE_3 = ColorUtils.modificationTablePlate3;
    private static final ColorResource FOOT = ColorUtils.modificationTableFoot;
    private static final ColorResource RECESS = ColorUtils.modificationTableRecess;
    private static final ColorResource CYAN = ColorUtils.modificationTableCyan;
    private static final ColorResource CYAN_DIM = ColorUtils.modificationTableCyanDim;
    private static final ColorResource LASER = ColorUtils.modificationTableLaser;
    private static final ColorResource HOT = ColorUtils.modificationTableHot;
    private static final ColorResource SPARK = ColorUtils.modificationTableSpark;

    private static final float PLATE_TOP = 15F;
    private static final float PLATE_HALF = 5.5F;
    private static final float PIXEL = 11F / 16F;
    private static final float EMITTER_Y = 18.75F;
    private static final float RAIL_X = 6.25F;
    private static final float PARK_X = 0F;
    private static final float PARK_Z = 5F;

    private static final float MOVE_TICKS = 14F;
    private static final float ETCH_SPEED = 0.9F;
    private static final float HOLD_TICKS = 140F;
    private static final float WIPE_TICKS = 8F;
    private static final float HOT_LENGTH = 16F;

    private static final String[] PIECES = { "helmet", "chestplate", "leggings", "boots" };
    private static final String[] LAYERS = { "skeleton", "frame", "core", "core_shine" };

    private enum Face {

        NORTH(0.86F),
        SOUTH(0.64F),
        EAST(0.58F),
        WEST(0.76F),
        UP(1F),
        DOWN(0.45F);

        final float shade;

        Face(float shade) {
            this.shade = shade;
        }
    }

    @FunctionalInterface
    private interface Paint {

        int color(Face face, int i, int j, int width, int height);
    }

    @FunctionalInterface
    private interface TexelColor {

        boolean apply(Face face, int i, int j, int width, int height);
    }

    private static final class WorldTarget {

        final IIcon icon;
        final double x;
        final double y;
        final double z;
        final float cos;
        final float sin;
        final int brightness;

        WorldTarget(IIcon icon, double x, double y, double z, float cos, float sin, int brightness) {
            this.icon = icon;
            this.x = x;
            this.y = y;
            this.z = z;
            this.cos = cos;
            this.sin = sin;
            this.brightness = brightness;
        }
    }

    private static final class Etching {

        final int[][] pixels = new int[16][16];
        final int[] order = new int[256];
        final List<int[]> path = new ArrayList<>();
        float etchTicks;
        float totalTicks;
    }

    private static final ColorResource[] PALETTE = { CARBON, CARBON_WEAVE, STEEL_0, STEEL_1, STEEL_2, STEEL_3, PLATE_0,
        PLATE_1, PLATE_2, PLATE_3, FOOT, RECESS, CYAN, CYAN_DIM, LASER };

    private static int lists = -1;
    private static int compiledPalette;
    private static final ThreadLocal<WorldTarget> WORLD_TARGET = new ThreadLocal<>();
    private static volatile Etching[] etchings;
    private static boolean reloadRegistered;

    private ModificationTableRenderer() {}

    public static void render(World world, int blockX, int blockY, int blockZ, double x, double y, double z,
        ForgeDirection facing, float partialTicks) {
        compileIfNeeded();
        Etching[] all = etchings;
        if (all == null) all = loadEtchings();

        double cycleLength = 0;
        for (Etching etching : all) cycleLength += etching.totalTicks;
        float time = (float) ((world.getTotalWorldTime() + (double) partialTicks) % cycleLength);
        int index = 0;
        while (index < all.length - 1 && time >= all[index].totalTicks) {
            time -= all[index].totalTicks;
            index++;
        }
        Etching etching = all[index];

        float headX = PARK_X;
        float headZ = PARK_Z;
        float progress = -1;
        float wipe = 0;
        int lastIndex = etching.path.size() - 1;
        if (lastIndex >= 0) {
            if (time < MOVE_TICKS) {
                float t = time / MOVE_TICKS;
                float[] first = headPosition(etching.path.get(0));
                headX = PARK_X + (first[0] - PARK_X) * t;
                headZ = PARK_Z + (first[1] - PARK_Z) * t;
            } else if (time < MOVE_TICKS + etching.etchTicks) {
                progress = (time - MOVE_TICKS) * ETCH_SPEED;
                float[] head = headPosition(etching.path.get(Math.min(lastIndex, (int) progress)));
                headX = head[0];
                headZ = head[1];
            } else if (time < MOVE_TICKS * 2 + etching.etchTicks) {
                float t = (time - MOVE_TICKS - etching.etchTicks) / MOVE_TICKS;
                float[] last = headPosition(etching.path.get(lastIndex));
                headX = last[0] + (PARK_X - last[0]) * t;
                headZ = last[1] + (PARK_Z - last[1]) * t;
                progress = lastIndex + 1 + HOT_LENGTH * t;
            } else {
                progress = lastIndex + 1 + HOT_LENGTH;
                float wipeStart = etching.totalTicks - WIPE_TICKS;
                if (time >= wipeStart) wipe = (time - wipeStart) / WIPE_TICKS;
            }
        }

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        GL11.glRotatef(rotation(facing), 0F, 1F, 0F);
        GL11.glScalef(1F / 16F, 1F / 16F, 1F / 16F);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);

        float lastX = OpenGlHelper.lastBrightnessX;
        float lastY = OpenGlHelper.lastBrightnessY;
        int brightness = world.getLightBrightnessForSkyBlocks(blockX, blockY, blockZ, 0);
        OpenGlHelper
            .setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, brightness % 65536, (float) (brightness / 65536));
        drawParts(headX, headZ, 0, false);
        drawEtching(etching, progress, wipe, false);

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        drawParts(headX, headZ, 1, false);

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        drawEtching(etching, progress, wipe, true);
        if (progress >= 0 && progress <= lastIndex) drawBeam(headX, headZ);
        GL11.glDepthMask(true);

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    public static void renderWorld(IBlockAccess world, int x, int y, int z, Block block, RenderBlocks renderBlocks,
        ForgeDirection facing) {
        IIcon icon = renderBlocks.hasOverrideBlockTexture() ? renderBlocks.overrideBlockTexture
            : Textures.BlockIcons.MODIFICATION_TABLE_BLANK.getIcon();
        double angle = Math.toRadians(rotation(facing));
        WORLD_TARGET.set(
            new WorldTarget(
                icon,
                x + 0.5,
                y,
                z + 0.5,
                Math.round(Math.cos(angle)),
                Math.round(Math.sin(angle)),
                block.getMixedBrightnessForBlock(world, x, y, z)));
        try {
            Tessellator tessellator = Tessellator.instance;
            buildPart(tessellator, 0, false);
            buildPart(tessellator, 0, true);
        } finally {
            WORLD_TARGET.remove();
        }
    }

    public static void renderItem() {
        compileIfNeeded();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        float lastX = OpenGlHelper.lastBrightnessX;
        float lastY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        drawParts(PARK_X, PARK_Z, 0, true);
        drawParts(PARK_X, PARK_Z, 1, true);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
        GL11.glPopAttrib();
    }

    private static void drawParts(float headX, float headZ, int pass, boolean withBase) {
        if (withBase) GL11.glCallList(lists + pass);
        GL11.glPushMatrix();
        GL11.glTranslatef(0F, 0F, headZ);
        GL11.glCallList(lists + 2 + pass);
        GL11.glTranslatef(headX, 0F, 0F);
        GL11.glCallList(lists + 4 + pass);
        GL11.glPopMatrix();
    }

    private static float rotation(ForgeDirection facing) {
        return switch (facing) {
            case SOUTH -> 180F;
            case WEST -> 90F;
            case EAST -> -90F;
            default -> 0F;
        };
    }

    private static float[] headPosition(int[] cell) {
        return new float[] { PLATE_HALF - (cell[0] + 0.5F) * PIXEL, PLATE_HALF - (cell[1] + 0.5F) * PIXEL };
    }

    private static void drawEtching(Etching etching, float progress, float wipe, boolean glowPass) {
        if (progress < 0) return;
        int rows = wipe > 0 ? Math.round(16 * (1 - wipe)) : 16;
        float y = PLATE_TOP + (glowPass ? 0.02F : 0.01F);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        for (int sy = 0; sy < rows; sy++) {
            for (int sx = 0; sx < 16; sx++) {
                int color = etching.pixels[sy][sx];
                if (color == NONE) continue;
                int step = etching.order[sy * 16 + sx];
                if (step > progress) continue;
                if (glowPass) {
                    float heat = 1F - (progress - step) / HOT_LENGTH;
                    if (heat <= 0) continue;
                    tessellator.setColorRGBA_I(rgb(HOT), (int) (255 * heat));
                } else {
                    tessellator.setColorOpaque_I(color);
                }
                float x0 = PLATE_HALF - sx * PIXEL;
                float z0 = PLATE_HALF - sy * PIXEL;
                quad(tessellator, x0, y, z0, x0 - PIXEL, y, z0, x0 - PIXEL, y, z0 - PIXEL, x0, y, z0 - PIXEL);
            }
        }
        tessellator.draw();
    }

    private static void drawBeam(float x, float z) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_I(rgb(LASER), 190);
        beamColumn(tessellator, x, z, 0.18F);
        tessellator.setColorRGBA_I(rgb(SPARK), 200);
        beamColumn(tessellator, x, z, 0.06F);
        float y = PLATE_TOP + 0.03F;
        tessellator.setColorRGBA_I(rgb(HOT), 170);
        quad(tessellator, x - 0.5F, y, z - 0.5F, x + 0.5F, y, z - 0.5F, x + 0.5F, y, z + 0.5F, x - 0.5F, y, z + 0.5F);
        tessellator.setColorRGBA_I(rgb(SPARK), 230);
        quad(tessellator, x - 0.2F, y, z - 0.2F, x + 0.2F, y, z - 0.2F, x + 0.2F, y, z + 0.2F, x - 0.2F, y, z + 0.2F);
        tessellator.draw();
    }

    private static void beamColumn(Tessellator t, float x, float z, float r) {
        float bottom = PLATE_TOP + 0.02F;
        quad(t, x - r, bottom, z - r, x - r, EMITTER_Y, z - r, x + r, EMITTER_Y, z - r, x + r, bottom, z - r);
        quad(t, x + r, bottom, z + r, x + r, EMITTER_Y, z + r, x - r, EMITTER_Y, z + r, x - r, bottom, z + r);
        quad(t, x - r, bottom, z + r, x - r, EMITTER_Y, z + r, x - r, EMITTER_Y, z - r, x - r, bottom, z - r);
        quad(t, x + r, bottom, z - r, x + r, EMITTER_Y, z - r, x + r, EMITTER_Y, z + r, x + r, bottom, z + r);
    }

    private static void compileIfNeeded() {
        int palette = paletteHash();
        if (lists >= 0 && palette == compiledPalette) return;
        if (lists >= 0) GL11.glDeleteLists(lists, 6);
        compiledPalette = palette;
        compile();
    }

    private static int paletteHash() {
        int hash = 1;
        for (ColorResource color : PALETTE) hash = hash * 31 + color.getColor();
        return hash;
    }

    private static int rgb(ColorResource color) {
        return color.getColor() & 0xFFFFFF;
    }

    private static void compile() {
        lists = GL11.glGenLists(6);
        for (int part = 0; part < 3; part++) {
            for (int pass = 0; pass < 2; pass++) {
                GL11.glNewList(lists + part * 2 + pass, GL11.GL_COMPILE);
                Tessellator tessellator = Tessellator.instance;
                tessellator.startDrawingQuads();
                buildPart(tessellator, part, pass == 1);
                tessellator.draw();
                GL11.glEndList();
            }
        }
    }

    private static void buildPart(Tessellator t, int part, boolean glow) {
        switch (part) {
            case 0 -> {
                box(t, glow, -8, 0, -8, 8, 13, 8, ModificationTableRenderer::base);
                box(t, glow, -7, 13, -7, 7, 14, 7, ModificationTableRenderer::deck);
                box(t, glow, -6, 14, -6, 6, 14.5F, 6, ModificationTableRenderer::bed);
                box(
                    t,
                    glow,
                    -PLATE_HALF,
                    14.5F,
                    -PLATE_HALF,
                    PLATE_HALF,
                    PLATE_TOP,
                    PLATE_HALF,
                    ModificationTableRenderer::workPlate);
                for (float cx : new float[] { -RAIL_X, RAIL_X }) {
                    box(t, glow, cx - 0.75F, 14, -7, cx + 0.75F, 15.5F, 7, ModificationTableRenderer::railBase);
                    box(t, glow, cx - 0.5F, 15.5F, -7, cx + 0.5F, 16, 7, ModificationTableRenderer::railCap);
                }
            }
            case 1 -> {
                for (float cx : new float[] { -RAIL_X, RAIL_X }) {
                    box(t, glow, cx - 0.75F, 16, -1.25F, cx + 0.75F, 16.75F, 1.25F, ModificationTableRenderer::shoe);
                    box(t, glow, cx - 0.75F, 15.5F, -1.25F, cx - 0.5F, 16, 1.25F, ModificationTableRenderer::cheek);
                    box(t, glow, cx + 0.5F, 15.5F, -1.25F, cx + 0.75F, 16, 1.25F, ModificationTableRenderer::cheek);
                    box(t, glow, cx - 0.5F, 16.75F, -0.75F, cx + 0.5F, 20, 0.75F, ModificationTableRenderer::leg);
                }
                box(t, glow, -7, 20, -0.75F, 7, 21.5F, 0.75F, ModificationTableRenderer::bridge);
            }
            default -> {
                box(t, glow, -1, 19.25F, -1.25F, 1, 22, 1.25F, ModificationTableRenderer::carriage);
                box(t, glow, -0.25F, EMITTER_Y, -0.25F, 0.25F, 19.25F, 0.25F, (face, i, j, w, h) -> rgb(LASER) | GLOW);
            }
        }
    }

    private static Etching[] loadEtchings() {
        if (!reloadRegistered && Minecraft.getMinecraft()
            .getResourceManager() instanceof IReloadableResourceManager manager) {
            manager.registerReloadListener(resources -> etchings = null);
            reloadRegistered = true;
        }
        Etching[] loaded = new Etching[PIECES.length];
        for (int p = 0; p < PIECES.length; p++) {
            Etching etching = new Etching();
            int[][] rgb = new int[16][16];
            boolean[][] filled = new boolean[16][16];
            for (String layer : LAYERS) {
                BufferedImage image = readImage(PIECES[p], layer);
                if (image == null) continue;
                int size = image.getWidth();
                for (int sy = 0; sy < 16; sy++) {
                    for (int sx = 0; sx < 16; sx++) {
                        int argb = image.getRGB(sx * size / 16, sy * size / 16);
                        int alpha = argb >>> 24;
                        if (alpha == 0) continue;
                        rgb[sy][sx] = mix(rgb[sy][sx], argb & 0xFFFFFF, alpha / 255F);
                        filled[sy][sx] = true;
                    }
                }
            }
            for (int sy = 0; sy < 16; sy++) {
                for (int sx = 0; sx < 16; sx++) {
                    if (!filled[sy][sx]) {
                        etching.pixels[sy][sx] = NONE;
                        continue;
                    }
                    int c = rgb[sy][sx];
                    int r = (int) ((c >> 16 & 0xFF) * 0.9F);
                    int g = (int) ((c >> 8 & 0xFF) * 0.93F);
                    etching.pixels[sy][sx] = r << 16 | g << 8 | (c & 0xFF);
                }
            }
            int row = 0;
            for (int sy = 0; sy < 16; sy++) {
                int min = 16, max = -1;
                for (int sx = 0; sx < 16; sx++) {
                    if (etching.pixels[sy][sx] == NONE) continue;
                    min = Math.min(min, sx);
                    max = Math.max(max, sx);
                }
                if (max < 0) continue;
                for (int k = 0; k <= max - min; k++) {
                    int sx = row % 2 == 0 ? min + k : max - k;
                    etching.order[sy * 16 + sx] = etching.path.size();
                    etching.path.add(new int[] { sx, sy });
                }
                row++;
            }
            etching.etchTicks = etching.path.size() / ETCH_SPEED;
            etching.totalTicks = MOVE_TICKS * 2 + etching.etchTicks + HOLD_TICKS + WIPE_TICKS;
            loaded[p] = etching;
        }
        etchings = loaded;
        return loaded;
    }

    private static BufferedImage readImage(String piece, String layer) {
        ResourceLocation location = new ResourceLocation(
            "gregtech",
            "textures/items/mech_armor/" + piece + "/" + piece + "_" + layer + ".png");
        try (InputStream stream = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(location)
            .getInputStream()) {
            return ImageIO.read(stream);
        } catch (Exception e) {
            return null;
        }
    }

    private static void box(Tessellator tessellator, boolean glowPass, float x0, float y0, float z0, float x1, float y1,
        float z1, Paint paint) {
        boxTexels(tessellator, x0, y0, z0, x1, y1, z1, (face, i, j, w, h) -> {
            int color = paint.color(face, i, j, w, h);
            if (color == NONE) return false;
            boolean glowing = (color & GLOW) != 0;
            if (glowing != glowPass) return false;
            int rgb = color & 0xFFFFFF;
            tessellator.setColorOpaque_I(glowing ? rgb : shade(rgb, face.shade));
            WorldTarget target = WORLD_TARGET.get();
            if (target != null) tessellator.setBrightness(glowing ? ISBRContext.MAX_BRIGHTNESS : target.brightness);
            return true;
        });
    }

    private static void boxTexels(Tessellator tessellator, float x0, float y0, float z0, float x1, float y1, float z1,
        TexelColor colorizer) {
        int w = Math.max(1, Math.round(x1 - x0));
        int h = Math.max(1, Math.round(y1 - y0));
        int d = Math.max(1, Math.round(z1 - z0));
        float sx = (x1 - x0) / w;
        float sy = (y1 - y0) / h;
        float sz = (z1 - z0) / d;
        for (Face face : Face.values()) {
            int fw = switch (face) {
                case NORTH, SOUTH, UP, DOWN -> w;
                default -> d;
            };
            int fh = switch (face) {
                case UP, DOWN -> d;
                default -> h;
            };
            for (int j = 0; j < fh; j++) {
                for (int i = 0; i < fw; i++) {
                    if (!colorizer.apply(face, i, j, fw, fh)) continue;
                    emitTexel(tessellator, face, i, j, x0, y1, z0, x1, y0, z1, sx, sy, sz);
                }
            }
        }
    }

    private static void emitTexel(Tessellator t, Face face, int i, int j, float x0, float y1, float z0, float x1,
        float y0, float z1, float sx, float sy, float sz) {
        float top = y1 - j * sy;
        float bottom = top - sy;
        switch (face) {
            case NORTH -> {
                float a = x0 + i * sx, b = a + sx;
                quad(t, a, bottom, z0, a, top, z0, b, top, z0, b, bottom, z0);
            }
            case SOUTH -> {
                float a = x1 - i * sx, b = a - sx;
                quad(t, a, bottom, z1, a, top, z1, b, top, z1, b, bottom, z1);
            }
            case EAST -> {
                float a = z0 + i * sz, b = a + sz;
                quad(t, x1, bottom, a, x1, top, a, x1, top, b, x1, bottom, b);
            }
            case WEST -> {
                float a = z1 - i * sz, b = a - sz;
                quad(t, x0, bottom, a, x0, top, a, x0, top, b, x0, bottom, b);
            }
            case UP -> {
                float a = x0 + i * sx, b = a + sx, c = z0 + j * sz, e = c + sz;
                quad(t, a, y1, c, b, y1, c, b, y1, e, a, y1, e);
            }
            case DOWN -> {
                float a = x0 + i * sx, b = a + sx, c = z0 + j * sz, e = c + sz;
                quad(t, a, y0, c, a, y0, e, b, y0, e, b, y0, c);
            }
        }
    }

    private static void quad(Tessellator t, float ax, float ay, float az, float bx, float by, float bz, float cx,
        float cy, float cz, float dx, float dy, float dz) {
        WorldTarget target = WORLD_TARGET.get();
        if (target != null) {
            worldQuad(
                t,
                target,
                new float[] { ax, bx, cx, dx },
                new float[] { ay, by, cy, dy },
                new float[] { az, bz, cz, dz });
            return;
        }
        t.addVertex(ax, ay, az);
        t.addVertex(bx, by, bz);
        t.addVertex(cx, cy, cz);
        t.addVertex(dx, dy, dz);
    }

    private static void worldQuad(Tessellator t, WorldTarget target, float[] xs, float[] ys, float[] zs) {
        boolean flatY = isFlat(ys);
        float[] us = flatY || isFlat(zs) ? xs : zs;
        float[] vs = flatY ? zs : ys;
        float[] u = tileCoords(us, 8F);
        float[] v = tileCoords(vs, flatY ? 8F : 0F);
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < 4; k++) {
                int i = pass == 0 ? k : 3 - k;
                float rx = xs[i] * target.cos + zs[i] * target.sin;
                float rz = zs[i] * target.cos - xs[i] * target.sin;
                t.addVertexWithUV(
                    target.x + rx / 16F,
                    target.y + ys[i] / 16F,
                    target.z + rz / 16F,
                    target.icon.getInterpolatedU(u[i]),
                    target.icon.getInterpolatedV(flatY ? v[i] : 16F - v[i]));
            }
        }
    }

    private static boolean isFlat(float[] values) {
        return values[0] == values[1] && values[1] == values[2] && values[2] == values[3];
    }

    private static float[] tileCoords(float[] values, float offset) {
        float min = Float.MAX_VALUE;
        for (float value : values) min = Math.min(min, value + offset);
        float base = (float) Math.floor(min / 16F) * 16F;
        float[] result = new float[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = Math.max(0F, Math.min(16F, values[i] + offset - base));
        }
        return result;
    }

    private static int shade(int rgb, float factor) {
        int r = (int) ((rgb >> 16 & 0xFF) * factor);
        int g = (int) ((rgb >> 8 & 0xFF) * factor);
        int b = (int) ((rgb & 0xFF) * factor);
        return r << 16 | g << 8 | b;
    }

    private static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
        int g = (int) ((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
        int bl = (int) ((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return r << 16 | g << 8 | bl;
    }

    private static boolean isSide(Face face) {
        return face != Face.UP && face != Face.DOWN;
    }

    private static boolean isEdge(int i, int j, int w, int h) {
        return i == 0 || j == 0 || i == w - 1 || j == h - 1;
    }

    private static int steel(Face face, int i, int j, int w, int h) {
        if (face == Face.UP) return isEdge(i, j, w, h) ? rgb(STEEL_3) : rgb(STEEL_2);
        if (face == Face.DOWN) return rgb(STEEL_0);
        if (j == 0) return rgb(STEEL_3);
        if (j == h - 1) return rgb(STEEL_0);
        return mix(rgb(STEEL_2), rgb(STEEL_1), j / (float) Math.max(1, h - 1));
    }

    private static int carbon(int i, int j) {
        return (i / 2 + j / 2) % 2 == 0 && (i + j) % 2 == 0 ? rgb(CARBON_WEAVE) : rgb(CARBON);
    }

    private static int base(Face face, int i, int j, int w, int h) {
        if (!isSide(face)) return steel(face, i, j, w, h);
        if (j == 0) return rgb(STEEL_3);
        if (j == h - 1) return rgb(FOOT);
        if (j == h - 2) return rgb(STEEL_0);
        if (j == h - 3) return mix(rgb(STEEL_2), rgb(STEEL_3), 0.3F);
        if (i == 0 || i == w - 1) return mix(rgb(STEEL_1), rgb(STEEL_2), 0.5F);
        if (j == 1 || i == 1 || i == w - 2) return rgb(STEEL_2);
        int left = 2, right = w - 3, top = 2, bottom = h - 4;
        if (j == top) return rgb(RECESS);
        if (i == left || i == right) return mix(rgb(STEEL_0), rgb(RECESS), 0.4F);
        if (j == bottom) return mix(rgb(STEEL_2), rgb(STEEL_3), 0.4F);
        int ii = i - left - 1, jj = j - top - 1;
        int width = right - left - 1;
        if (face == Face.NORTH && jj == 1 && ii >= 3 && ii <= width - 4) {
            return (ii >= 4 && ii <= width - 5 ? rgb(CYAN) : rgb(CYAN_DIM)) | GLOW;
        }
        return carbon(ii, jj);
    }

    private static int deck(Face face, int i, int j, int w, int h) {
        if (face != Face.UP) return steel(face, i, j, w, h);
        if (isEdge(i, j, w, h)) return rgb(STEEL_3);
        if (i == 1 || j == 1 || i == w - 2 || j == h - 2) return rgb(STEEL_1);
        return rgb(STEEL_2);
    }

    private static int bed(Face face, int i, int j, int w, int h) {
        if (face == Face.UP) return isEdge(i, j, w, h) ? rgb(STEEL_3) : rgb(STEEL_1);
        return j == 0 ? rgb(STEEL_1) : rgb(STEEL_0);
    }

    private static int workPlate(Face face, int i, int j, int w, int h) {
        if (face == Face.UP) return isEdge(i, j, w, h) ? rgb(PLATE_3) : rgb(PLATE_2);
        return rgb(PLATE_1);
    }

    private static int railBase(Face face, int i, int j, int w, int h) {
        if (face == Face.UP) return rgb(STEEL_2);
        if (face == Face.DOWN) return rgb(STEEL_0);
        return mix(rgb(STEEL_2), rgb(STEEL_1), j / (float) Math.max(1, h - 1));
    }

    private static int railCap(Face face, int i, int j, int w, int h) {
        if (face == Face.UP) return j == 0 || j == h - 1 ? rgb(PLATE_3) : rgb(PLATE_2);
        if (face == Face.DOWN) return rgb(PLATE_0);
        return rgb(PLATE_1);
    }

    private static int shoe(Face face, int i, int j, int w, int h) {
        if (face == Face.UP) return isEdge(i, j, w, h) ? rgb(STEEL_3) : rgb(STEEL_2);
        if (face == Face.DOWN) return rgb(STEEL_0);
        return j == 0 ? rgb(STEEL_2) : rgb(STEEL_1);
    }

    private static int cheek(Face face, int i, int j, int w, int h) {
        return face == Face.DOWN ? rgb(STEEL_0) : rgb(STEEL_1);
    }

    private static int leg(Face face, int i, int j, int w, int h) {
        if (!isSide(face)) return rgb(STEEL_2);
        return j == 0 ? rgb(STEEL_3) : mix(rgb(STEEL_2), rgb(STEEL_1), j / (float) Math.max(1, h - 1));
    }

    private static int bridge(Face face, int i, int j, int w, int h) {
        if (face == Face.UP) return j == 0 || j == h - 1 ? rgb(STEEL_3) : rgb(STEEL_2);
        if (face == Face.DOWN) return rgb(STEEL_0);
        return j == 0 ? rgb(STEEL_2) : rgb(STEEL_1);
    }

    private static int carriage(Face face, int i, int j, int w, int h) {
        if (face == Face.UP) return rgb(PLATE_3);
        if (face == Face.DOWN) return rgb(STEEL_0);
        return j == 0 ? rgb(PLATE_2) : rgb(PLATE_0);
    }
}
