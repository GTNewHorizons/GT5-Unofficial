package tectech.voidcraft.render;

import java.util.LinkedHashMap;
import java.util.Map;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import tectech.voidcraft.ship.VoidcraftBlueprint;

/**
 * The client cache has built ship holograms keyed by blueprint identity.
 *
 * <p>
 * The cache key is {@link VoidcraftBlueprint#hashCode()}, which includes the component grid and covers. The blueprint
 * geometry is fixed after digitization, and the VBO is built once and reused for docked and flying ships.
 *
 * <p>
 * The cache is used on the client main thread during tile entity rendering.
 */
@SideOnly(Side.CLIENT)
public final class VoidcraftShipModelCache {

    /** Cache capacity (distinct ship shapes kept in memory). */
    private static final int CAPACITY = 64;

    private static final Map<Integer, ShipModel> CACHE = new LinkedHashMap<Integer, ShipModel>(16, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, ShipModel> eldest) {
            if (size() <= CAPACITY) {
                return false;
            }
            ShipModel model = eldest.getValue();
            if (model != null && model.vao != null) {
                model.vao.delete();
            }
            return true;
        }
    };

    private VoidcraftShipModelCache() {
        throw new AssertionError("Static cache");
    }

    /**
     * Get (building if absent) the hologram for this blueprint.
     *
     * @param blueprint the ship geometry (non-null)
     * @return the model (never null)
     */
    public static ShipModel get(VoidcraftBlueprint blueprint) {
        int key = blueprint.hashCode();
        ShipModel model = CACHE.get(key);
        if (model == null) {
            model = ShipModelBuilder.build(blueprint);
            CACHE.put(key, model);
        }
        return model;
    }

    /**
     * Drop every cached hologram (e.g. on a client world switch. the VBOs are bound to the client context).
     */
    public static void clear() {
        for (ShipModel model : CACHE.values()) {
            if (model.vao != null) {
                model.vao.delete();
            }
        }
        CACHE.clear();
    }
}
