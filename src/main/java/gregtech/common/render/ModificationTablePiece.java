package gregtech.common.render;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Mods;

@SideOnly(Side.CLIENT)
final class ModificationTablePiece {

    static final int SIZE = 16;
    static final int EMPTY = -1;
    static final float CELL = 10F / SIZE;
    static final float HEIGHT = 0.22F;
    static final float CENTER = (SIZE - 1) / 2F;

    private static final float CORE_BLOCK_HEIGHT = 0.6F;
    private static final float CLOSED_REACH = 0.47F;
    private static final float CORE_GLOW_CELLS = 5F;
    private static final float GRIP_ROW = 7F;

    enum Layer {
        SKELETON,
        FRAME,
        CORES,
        FINISHED
    }

    enum Pixel {
        NONE,
        PLATE,
        VISOR
    }

    final Pixel[] pixels = new Pixel[SIZE * SIZE];
    final float[] shade = new float[SIZE * SIZE];
    final float[] coreShade = new float[SIZE * SIZE];
    final int[] baseColor;
    final float[] coreGlow = new float[SIZE * SIZE];

    private final float frameReach;
    private float coreRow = GRIP_ROW;
    private float coreReach;
    private boolean coreOnFrame;

    ModificationTablePiece(String name, float gripColumns) {
        frameReach = gripColumns * CELL;
        baseColor = readLayer(name, "skeleton");
        int[] frame = readLayer(name, "frame");
        int[] core = readLayer(name, "core");
        int[] visor = readLayer(name, "visor");
        for (int i = 0; i < pixels.length; i++) {
            shade[i] = brightness(frame[i]);
            coreShade[i] = brightness(core[i]);
            pixels[i] = classify(frame[i], visor[i] != EMPTY, shade[i]);
        }
        findCores();
    }

    boolean isCore(int cell) {
        return coreShade[cell] > 0F;
    }

    float height(Layer layer, int column, int row) {
        if (column < 0 || row < 0 || column >= SIZE || row >= SIZE) return 0F;
        int cell = row * SIZE + column;
        return switch (layer) {
            case SKELETON -> baseColor[cell] == EMPTY ? 0F : HEIGHT;
            case FRAME -> pixels[cell] == Pixel.NONE ? 0F : HEIGHT;
            case CORES -> isCore(cell) ? CORE_BLOCK_HEIGHT : 0F;
            case FINISHED -> pixels[cell] == Pixel.NONE && !isCore(cell) ? 0F : HEIGHT;
        };
    }

    static float gripHeight(Layer layer) {
        return layer == Layer.CORES ? CORE_BLOCK_HEIGHT : HEIGHT;
    }

    float landedHeight(Layer layer) {
        return layer == Layer.CORES && coreOnFrame ? HEIGHT + CORE_BLOCK_HEIGHT : gripHeight(layer);
    }

    float gripRow(Layer layer) {
        return layer == Layer.CORES ? coreRow : GRIP_ROW;
    }

    float gripReach(Layer layer) {
        return layer == Layer.CORES ? coreReach : frameReach;
    }

    float openReach(Layer layer, float gap) {
        return gripReach(layer) + (layer == Layer.CORES && !coreOnFrame ? -gap : gap);
    }

    float[] outline(Layer layer) {
        int top = SIZE, bottom = EMPTY;
        float reach = 0F;
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                if (height(layer, column, row) <= 0F) continue;
                top = Math.min(top, row);
                bottom = Math.max(bottom, row);
                reach = Math.max(reach, Math.abs(column - CENTER) + 0.5F);
            }
        }
        float grip = gripRow(layer);
        return new float[] { (grip - bottom - 0.5F) * CELL, (grip - top + 0.5F) * CELL, reach * CELL };
    }

    private static Pixel classify(int color, boolean visor, float shade) {
        if (color == EMPTY) return Pixel.NONE;
        return shade > 180F && (visor || shade >= 222F) ? Pixel.VISOR : Pixel.PLATE;
    }

    private void findCoreGlow() {
        for (int i = 0; i < pixels.length; i++) {
            double nearest = CORE_GLOW_CELLS;
            for (int core = 0; core < pixels.length; core++) {
                if (!isCore(core)) continue;
                nearest = Math.min(nearest, Math.hypot(core % SIZE - i % SIZE, core / SIZE - i / SIZE));
            }
            float near = 1F - (float) nearest / CORE_GLOW_CELLS;
            coreGlow[i] = near * near;
        }
    }

    private void findCores() {
        int top = SIZE, bottom = EMPTY, left = SIZE, right = EMPTY;
        for (int i = 0; i < pixels.length; i++) {
            if (!isCore(i)) continue;
            top = Math.min(top, i / SIZE);
            bottom = Math.max(bottom, i / SIZE);
            left = Math.min(left, i % SIZE);
            right = Math.max(right, i % SIZE);
            coreOnFrame |= pixels[i] != Pixel.NONE;
        }
        if (bottom == EMPTY) return;
        coreRow = (top + bottom) / 2F;
        coreReach = Math.max(CLOSED_REACH, (right - left) / 2F * CELL);
        findCoreGlow();
    }

    private static float brightness(int color) {
        return color == EMPTY ? 0F : ((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) / 3F;
    }

    private static int[] readLayer(String piece, String layer) {
        int[] pixels = new int[SIZE * SIZE];
        BufferedImage image = readImage(piece, layer);
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = EMPTY;
            if (image == null) continue;
            int width = image.getWidth();
            int argb = image.getRGB(i % SIZE * width / SIZE, i / SIZE * width / SIZE);
            if (argb >>> 24 != 0) pixels[i] = argb & 0xFFFFFF;
        }
        return pixels;
    }

    private static BufferedImage readImage(String piece, String layer) {
        ResourceLocation location = new ResourceLocation(
            Mods.GregTech.ID,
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
}
