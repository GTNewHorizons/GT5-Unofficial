package tectech.voidcraft.render;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;

import com.gtnewhorizon.gtnhlib.client.renderer.TessellatorManager;
import com.gtnewhorizon.gtnhlib.client.renderer.vao.IVertexArrayObject;
import com.gtnewhorizon.gtnhlib.client.renderer.vao.VertexBufferType;
import com.gtnewhorizon.gtnhlib.client.renderer.vertex.DefaultVertexFormat;
import com.gtnewhorizon.gtnhlib.client.renderer.vertex.VertexFormat;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.render.shader.SharedShaders;
import tectech.TecTech;
import tectech.voidcraft.VoidcraftTextures;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftCoverComponent;

/**
 * Builds the ship hologram VAO from a blueprint on the client thread.
 *
 * <p>
 * Occupied cells become textured face quads in one captured vertex array. Covers add quads just outside visible hull
 * faces. Icons are read from the block atlas by registered name. Face culling is precomputed from occupied neighbor
 * cells.
 */
@SideOnly(Side.CLIENT)
public final class ShipModelBuilder {

    /** Distance in blocks that cover quads sit outside the hull face. */
    public static final float COVER_QUAD_OFFSET = 0.003f;

    /** Missing icon names already warned about in this session. */
    private static final Set<String> WARNED_MISSING_ICONS = new HashSet<>();

    private ShipModelBuilder() {
        throw new AssertionError("Static helpers");
    }

    /**
     * Builds the hologram for a blueprint.
     *
     * @param blueprint the ship dimensions and component grid
     * @return the built model or an empty model for an empty grid
     */
    public static ShipModel build(VoidcraftBlueprint blueprint) {
        int w = blueprint.width;
        int h = blueprint.height;
        int d = blueprint.depth;

        boolean[][][] occupied = new boolean[w][h][d];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int z = 0; z < d; z++) {
                    occupied[x][y][z] = blueprint.grid[cellIndex(w, h, x, y, z)] != 0;
                }
            }
        }

        ShipRenderFacesInfo[][][] faces = new ShipRenderFacesInfo[w][h][d];
        int visibleCells = 0;
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int z = 0; z < d; z++) {
                    if (!occupied[x][y][z]) {
                        continue;
                    }
                    ShipRenderFacesInfo info = new ShipRenderFacesInfo(true);
                    if (x > 0 && occupied[x - 1][y][z]) info.setXNeg(false);
                    if (x < w - 1 && occupied[x + 1][y][z]) info.setXPos(false);
                    if (y > 0 && occupied[x][y - 1][z]) info.setYNeg(false);
                    if (y < h - 1 && occupied[x][y + 1][z]) info.setYPos(false);
                    if (z > 0 && occupied[x][y][z - 1]) info.setZNeg(false);
                    if (z < d - 1 && occupied[x][y][z + 1]) info.setZPos(false);
                    faces[x][y][z] = info;
                    if (!info.allHidden()) {
                        visibleCells++;
                    }
                }
            }
        }

        if (visibleCells == 0) {
            return new ShipModel(emptyVao(), w, h, d);
        }

        Minecraft mc = Minecraft.getMinecraft();
        mc.getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        TextureMap textureMap = (TextureMap) mc.getTextureManager()
            .getTexture(TextureMap.locationBlocksTexture);

        // direct capture requires GL_QUADS rather than the default point mode
        Tessellator tessellator = TessellatorManager.startCapturingDirect(captureFormat());
        tessellator.startDrawingQuads();
        try {
            // hull faces
            for (int x = 0; x < w; x++) {
                for (int y = 0; y < h; y++) {
                    for (int z = 0; z < d; z++) {
                        if (!occupied[x][y][z] || faces[x][y][z].allHidden()) {
                            continue;
                        }
                        int cell = cellIndex(w, h, x, y, z);
                        VoidcraftComponent component = VoidcraftComponent.fromGridValue(blueprint.grid[cell])
                            .orElse(null);
                        if (component == null) {
                            continue;
                        }
                        String iconName = VoidcraftTextures.componentIconName(component);
                        IIcon icon = textureMap.getAtlasSprite(iconName);
                        if (icon == null || isMissingSprite(icon)) {
                            warnMissingIcon(iconName);
                            continue;
                        }
                        tessellator.setTranslation(x, y, z);
                        renderHullFaces(tessellator, blueprint, cell, faces[x][y][z], icon);
                    }
                }
            }

            // cover faces
            for (int x = 0; x < w; x++) {
                for (int y = 0; y < h; y++) {
                    for (int z = 0; z < d; z++) {
                        if (!occupied[x][y][z]) {
                            continue;
                        }
                        int cell = cellIndex(w, h, x, y, z);
                        tessellator.setTranslation(x, y, z);
                        renderCovers(tessellator, blueprint, cell, faces[x][y][z], textureMap);
                    }
                }
            }
            tessellator.setTranslation(0, 0, 0);
        } finally {
            IVertexArrayObject vao = TessellatorManager.stopCapturingDirectToVBO(VertexBufferType.IMMUTABLE);
            return new ShipModel(vao, w, h, d);
        }
    }

    /** Returns the shared textured shader vertex format for model capture. */
    private static VertexFormat captureFormat() {
        if (SharedShaders.ready()) {
            return SharedShaders.textured()
                .vertexFormat();
        }
        // the empty capture is rebuilt after the next shader reload
        return DefaultVertexFormat.POSITION_TEXTURE_NORMAL;
    }

    /**
     * Draws cover quads on visible faces of a cell.
     *
     * <p>
     * Each cover quad uses the cover icon and sits just outside the hull face.
     */
    private static void renderCovers(Tessellator tess, VoidcraftBlueprint blueprint, int cell, ShipRenderFacesInfo info,
        TextureMap textureMap) {
        boolean[] visible = { info.isYNeg(), info.isYPos(), info.isZNeg(), info.isZPos(), info.isXNeg(),
            info.isXPos() };
        for (int side = 0; side < 6; side++) {
            int coverValue = blueprint.coverGrid[cell * 6 + side];
            if (coverValue == 0 || !visible[side]) {
                continue;
            }
            VoidcraftCoverComponent cover = VoidcraftCoverComponent.fromGridValue(coverValue)
                .orElse(null);
            if (cover == null) {
                continue;
            }
            // read the live icon by the registered atlas name
            String iconName = VoidcraftTextures.coverIconName(cover);
            IIcon icon = textureMap.getAtlasSprite(iconName);
            if (icon == null || isMissingSprite(icon)) {
                warnMissingIcon(iconName);
                continue;
            }
            renderFace(tess, side, icon, COVER_QUAD_OFFSET);
        }
    }

    /**
     * Draws one hull quad for each visible face without a mounted cover.
     *
     * <p>
     * A covered face uses only the cover quad to avoid depth fighting.
     */
    private static void renderHullFaces(Tessellator tess, VoidcraftBlueprint blueprint, int cell,
        ShipRenderFacesInfo info, IIcon icon) {
        if (info.isYNeg() && blueprint.coverGrid[cell * 6] == 0) {
            renderFace(tess, 0, icon, 0f);
        }
        if (info.isYPos() && blueprint.coverGrid[cell * 6 + 1] == 0) {
            renderFace(tess, 1, icon, 0f);
        }
        if (info.isZNeg() && blueprint.coverGrid[cell * 6 + 2] == 0) {
            renderFace(tess, 2, icon, 0f);
        }
        if (info.isZPos() && blueprint.coverGrid[cell * 6 + 3] == 0) {
            renderFace(tess, 3, icon, 0f);
        }
        if (info.isXNeg() && blueprint.coverGrid[cell * 6 + 4] == 0) {
            renderFace(tess, 4, icon, 0f);
        }
        if (info.isXPos() && blueprint.coverGrid[cell * 6 + 5] == 0) {
            renderFace(tess, 5, icon, 0f);
        }
    }

    /**
     * Draws one unit-cube face with icon UVs and a normal offset.
     *
     * <p>
     * The caller translates to the cell first.
     */
    private static void renderFace(Tessellator tess, int side, IIcon icon, float offset) {
        // face corners in draw order with matching UV pairs
        final float[][] C;
        final float[] N;
        switch (side) {
            case 0: // -Y
                C = new float[][] { { 0, 0, 1 }, { 1, 0, 1 }, { 1, 0, 0 }, { 0, 0, 0 } };
                N = new float[] { 0, -1, 0 };
                break;
            case 1: // +Y
                C = new float[][] { { 0, 1, 0 }, { 1, 1, 0 }, { 1, 1, 1 }, { 0, 1, 1 } };
                N = new float[] { 0, 1, 0 };
                break;
            case 2: // -Z
                C = new float[][] { { 1, 0, 0 }, { 0, 0, 0 }, { 0, 1, 0 }, { 1, 1, 0 } };
                N = new float[] { 0, 0, -1 };
                break;
            case 3: // +Z
                C = new float[][] { { 0, 0, 1 }, { 1, 0, 1 }, { 1, 1, 1 }, { 0, 1, 1 } };
                N = new float[] { 0, 0, 1 };
                break;
            case 4: // -X
                C = new float[][] { { 0, 0, 0 }, { 0, 0, 1 }, { 0, 1, 1 }, { 0, 1, 0 } };
                N = new float[] { -1, 0, 0 };
                break;
            default: // +X
                C = new float[][] { { 1, 0, 1 }, { 1, 0, 0 }, { 1, 1, 0 }, { 1, 1, 1 } };
                N = new float[] { 1, 0, 0 };
                break;
        }
        float u0 = icon.getMinU();
        float u1 = icon.getMaxU();
        float v0 = icon.getMinV();
        float v1 = icon.getMaxV();
        float[] UV = { u0, v1, u1, v1, u1, v0, u0, v0 };
        for (int i = 0; i < 4; i++) {
            tess.addVertexWithUV(
                C[i][0] + N[0] * offset,
                C[i][1] + N[1] * offset,
                C[i][2] + N[2] * offset,
                UV[i * 2],
                UV[i * 2 + 1]);
        }
    }

    /**
     * Detects the atlas missing-image sprite.
     *
     * <p>
     * The atlas returns this sprite instead of null for an unregistered icon.
     */
    private static boolean isMissingSprite(IIcon icon) {
        return icon instanceof TextureAtlasSprite && ((TextureAtlasSprite) icon).getIconName()
            .equals("missingno");
    }

    private static void warnMissingIcon(String name) {
        if (WARNED_MISSING_ICONS.add(name)) {
            TecTech.LOGGER
                .warn("Voidcraft ship model: block icon missing from the atlas, faces will be blank: {}", name);
        }
    }

    private static int cellIndex(int w, int h, int x, int y, int z) {
        return x + w * (y + h * z);
    }

    /** Builds an empty vertex array. */
    private static IVertexArrayObject emptyVao() {
        Tessellator tessellator = TessellatorManager.startCapturingDirect(captureFormat());
        return TessellatorManager.stopCapturingDirectToVBO(VertexBufferType.IMMUTABLE);
    }
}
