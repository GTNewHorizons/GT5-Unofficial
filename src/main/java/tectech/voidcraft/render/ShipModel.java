package tectech.voidcraft.render;

import com.gtnewhorizon.gtnhlib.client.renderer.vao.IVertexArrayObject;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Every visible component face is stored in one immutable VBO for a built ship hologram. The model dimensions are
 * stored for centering.
 *
 * <p>
 * The client builds and caches one hologram for each distinct blueprint through {@link VoidcraftShipModelCache}.
 */
@SideOnly(Side.CLIENT)
public final class ShipModel {

    /** The captured geometry (position/texture/normal). */
    public final IVertexArrayObject vao;

    /** Blueprint width (X). */
    public final int width;

    /** Blueprint height (Y). */
    public final int height;

    /** Blueprint depth (Z). */
    public final int depth;

    ShipModel(IVertexArrayObject vao, int width, int height, int depth) {
        this.vao = vao;
        this.width = width;
        this.height = height;
        this.depth = depth;
    }

    /**
     * @return the longest axis in blocks (used for scaling)
     */
    public int maxAxis() {
        return Math.max(width, Math.max(height, depth));
    }
}
