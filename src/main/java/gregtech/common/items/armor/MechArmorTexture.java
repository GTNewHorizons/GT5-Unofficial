package gregtech.common.items.armor;

import static gregtech.GTLoggers.GT_FML_LOGGER;
import static gregtech.api.enums.Mods.GregTech;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class MechArmorTexture extends AbstractTexture {

    public static final int WIDTH = 256;
    public static final int SECTION_HEIGHT = 64;
    public static final int AUGMENT_U = 128;
    public static final int AUGMENT_WIDTH = WIDTH - AUGMENT_U;

    public static final int BASE = 0;
    public static final int PLATES = 1;
    public static final int GLOW = 2;
    public static final int CORE = 3;
    public static final int LIGHT = 4;
    public static final int SHEEN = 5;
    public static final int SHEEN_FRAMES = 12;
    public static final int QUANTUM = 17;
    public static final int QUANTUM_FRAMES = 12;
    public static final int SINGULARITY = 29;
    public static final int SINGULARITY_FRAMES = 8;
    public static final int COVERS = 37;
    public static final int AUGMENT_GLOW = 38;
    public static final int MAX_GLOW_FRAMES = 16;
    public static final int MESH = AUGMENT_GLOW + MAX_GLOW_FRAMES;
    public static final int PLATES_CUSTOM = MESH + 1;
    public static final int COVERS_CUSTOM = PLATES_CUSTOM + 1;
    public static final int SECTIONS = COVERS_CUSTOM + 1;

    private final ResourceLocation source;

    private MechArmorTexture(ResourceLocation source) {
        this.source = source;
    }

    public static void register(TextureManager manager) {
        manager.loadTexture(
            new ResourceLocation(MechArmorBase.LAYER_1_TEXTURE),
            new MechArmorTexture(new ResourceLocation(GregTech.ID, "textures/items/mech_armor/mech_armor_layer1.png")));
        manager.loadTexture(
            new ResourceLocation(MechArmorBase.LAYER_2_TEXTURE),
            new MechArmorTexture(new ResourceLocation(GregTech.ID, "textures/items/mech_armor/mech_armor_layer2.png")));
    }

    @Override
    public void loadTexture(IResourceManager manager) throws IOException {
        deleteGlTexture();

        BufferedImage atlas = new BufferedImage(WIDTH, SECTION_HEIGHT * SECTIONS, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = atlas.createGraphics();
        graphics.drawImage(read(manager, source), 0, 0, null);

        for (AugmentModel model : MechArmorAugmentModels.all()) {
            if (!model.hasTexture()) continue;
            BufferedImage image = readAugment(manager, model.texture(), model.width(), model.height());
            if (image == null) continue;
            graphics.drawImage(image, model.u(), model.v() + BASE * SECTION_HEIGHT, null);
            if (model.isTinted()) graphics.drawImage(image, model.u(), model.v() + PLATES * SECTION_HEIGHT, null);
            if (!model.hasGlow()) continue;

            int frames = model.glowFrames();
            BufferedImage glow = readAugment(manager, model.glowTexture(), model.width(), model.height() * frames);
            if (glow == null) continue;
            for (int frame = 0; frame < frames; frame++) {
                graphics.drawImage(
                    glow.getSubimage(0, frame * model.height(), model.width(), model.height()),
                    model.u(),
                    model.v() + (AUGMENT_GLOW + frame) * SECTION_HEIGHT,
                    null);
            }
        }

        graphics.dispose();
        buildColorSections(atlas);
        TextureUtil.uploadTextureImageAllocate(getGlTextureId(), atlas, false, false);
    }

    private static void buildColorSections(BufferedImage atlas) {
        for (int y = 0; y < SECTION_HEIGHT; y++) {
            for (int x = 0; x < AUGMENT_U; x++) {
                int base = atlas.getRGB(x, y + BASE * SECTION_HEIGHT);
                int plate = atlas.getRGB(x, y + PLATES * SECTION_HEIGHT);
                int cover = atlas.getRGB(x, y + COVERS * SECTION_HEIGHT);
                if (cover >>> 24 != 0) atlas.setRGB(x, y + COVERS_CUSTOM * SECTION_HEIGHT, grayPlate(cover));
                if (plate >>> 24 != 0) {
                    atlas.setRGB(x, y + PLATES_CUSTOM * SECTION_HEIGHT, grayPlate(plate));
                } else if (base >>> 24 != 0) {
                    float lum = luminance(base);
                    int value = Math.round(255F * Math.min(1F, 0.45F + 0.75F * Math.min(1F, lum / 70F)));
                    atlas.setRGB(x, y + MESH * SECTION_HEIGHT, gray(base >>> 24, value));
                }
            }
        }
    }

    private static int grayPlate(int argb) {
        return gray(argb >>> 24, Math.min(255, Math.round(255F * (0.25F + luminance(argb) / 150F) / 1.3F)));
    }

    private static float luminance(int argb) {
        return ((argb >> 16 & 0xFF) + (argb >> 8 & 0xFF) + (argb & 0xFF)) / 3F;
    }

    private static int gray(int alpha, int value) {
        return alpha << 24 | value << 16 | value << 8 | value;
    }

    private static BufferedImage read(IResourceManager manager, ResourceLocation location) throws IOException {
        try (InputStream stream = manager.getResource(location)
            .getInputStream()) {
            return ImageIO.read(stream);
        }
    }

    private static BufferedImage readAugment(IResourceManager manager, ResourceLocation location, int width,
        int height) {
        try {
            BufferedImage image = read(manager, location);
            if (image.getWidth() != width || image.getHeight() != height) {
                GT_FML_LOGGER.warn(
                    "Mech armor augment texture {} is {}x{} but its model expects {}x{}",
                    location,
                    image.getWidth(),
                    image.getHeight(),
                    width,
                    height);
                return null;
            }
            return image;
        } catch (IOException e) {
            GT_FML_LOGGER.warn("Missing mech armor augment texture {}", location);
            return null;
        }
    }
}
