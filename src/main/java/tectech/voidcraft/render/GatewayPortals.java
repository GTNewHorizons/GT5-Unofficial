package tectech.voidcraft.render;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.thing.block.TileEntityEyeOfHarmony;
import tectech.voidcraft.machine.GatewayLayout;
import tectech.voidcraft.machine.MTEVoidcraftGateway;
import tectech.voidcraft.machine.VoidcraftModules;

/**
 * The client's formed gateways, for {@link RenderGatewayPortal}: each gateway's client-side MTE publishes its opening
 * every tick it is loaded and formed; an entry not refreshed for {@link #STALE_TICKS} (unloaded, broken, removed) is
 * dropped. Client thread only (the client tick and the render pass share it in 1.7.10). Holds no client classes, so
 * the gateway may call it from common code.
 */
public final class GatewayPortals {

    /** Ticks without a refresh after which a portal is dropped. */
    static final long STALE_TICKS = 40;

    /** One gateway opening, in world coordinates. */
    public static final class Portal {

        public final int dimension;
        /** The opening's outer surface center (block coordinates, block corners at integers). */
        public final double cx, cy, cz;
        /** Unit vectors: across, up, and into the opening (toward the Eye of Harmony). */
        public final int[] right, up, in;
        /** Half the opening's side, in blocks. */
        public final double half;
        /** The star's RGB (0xRRGGBB) seen through the window, or -1 when the system has no star. */
        public final int starColor;
        /** A stable per-gateway value in [0, 1) (decorrelates the shimmer of neighbouring portals). */
        public final float seed;
        final long seenAt;

        Portal(int dimension, double cx, double cy, double cz, int[] right, int[] up, int[] in, double half,
            int starColor, float seed, long seenAt) {
            this.dimension = dimension;
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            this.right = right;
            this.up = up;
            this.in = in;
            this.half = half;
            this.starColor = starColor;
            this.seed = seed;
            this.seenAt = seenAt;
        }
    }

    private static final Map<String, Portal> PORTALS = new LinkedHashMap<>();

    private GatewayPortals() {}

    private static int[] offsets(ForgeDirection d) {
        return new int[] { d.offsetX, d.offsetY, d.offsetZ };
    }

    /** Publish (or refresh) a formed gateway's opening — called from the gateway's client tick. */
    public static void publish(MTEVoidcraftGateway gateway, IGregTechTileEntity base, int tier) {
        final World world = base.getWorld();
        final ExtendedFacing facing = gateway.getExtendedFacing();
        if (world == null || facing == null || tier < 1) {
            return;
        }
        final int[] up = offsets(facing.getRelativeUpInWorld());
        final int[] in = offsets(facing.getRelativeBackInWorld());
        final int[] right = offsets(facing.getRelativeRightInWorld());
        final int above = GatewayLayout.openingAbove(tier);
        // The opening's center block is `above` blocks over the controller; its outer surface is half a block in
        // front of the block center (the front points away from the Eye of Harmony).
        final double cx = base.getXCoord() + 0.5 + up[0] * above - in[0] * 0.5;
        final double cy = base.getYCoord() + 0.5 + up[1] * above - in[1] * 0.5;
        final double cz = base.getZCoord() + 0.5 + up[2] * above - in[2] * 0.5;

        int starColor = -1;
        final int[] center = VoidcraftModules.center(base, facing, above, GatewayLayout.depth(tier));
        if (world.blockExists(center[0], center[1], center[2])) {
            final TileEntity te = world.getTileEntity(center[0], center[1], center[2]);
            if (te instanceof TileEntityEyeOfHarmony eoh) {
                starColor = eoh.getStarColor() & 0xFFFFFF;
            }
        }
        final int x = base.getXCoord(), y = base.getYCoord(), z = base.getZCoord();
        final float seed = ((x * 73856093) ^ (y * 19349663) ^ (z * 83492791)) / (float) Integer.MAX_VALUE;
        final String key = world.provider.dimensionId + ":" + x + ":" + y + ":" + z;
        PORTALS.put(
            key,
            new Portal(
                world.provider.dimensionId,
                cx,
                cy,
                cz,
                right,
                up,
                in,
                GatewayLayout.aperture(tier) / 2.0,
                starColor,
                Math.abs(seed) % 1.0F,
                world.getTotalWorldTime()));
    }

    /** @return the live portals in the dimension (stale ones are dropped) */
    static List<Portal> current(World world) {
        final List<Portal> out = new ArrayList<>();
        final long now = world.getTotalWorldTime();
        final Iterator<Portal> it = PORTALS.values()
            .iterator();
        while (it.hasNext()) {
            final Portal p = it.next();
            if (now - p.seenAt > STALE_TICKS || now < p.seenAt) {
                it.remove();
            } else if (p.dimension == world.provider.dimensionId) {
                out.add(p);
            }
        }
        return out;
    }

    /** Forget every portal (world unload). */
    static void clear() {
        PORTALS.clear();
    }
}
