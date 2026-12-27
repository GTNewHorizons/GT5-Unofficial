package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.world.World;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.voidcraft.machine.MTEVoidcraftGateway;
import tectech.voidcraft.machine.MTEVoidcraftStorageBay;

/**
 * The modules docked on the machine's free faces: the gateway and Storage Bay registries, and the star-expiry
 * yield waiting for a bay.
 *
 * <p>
 * Split out of {@link MTEUnstableSolarSystem} (it owns the machine state; this class holds the behaviour and reads and
 * writes that state through {@link #m}).
 */
final class USSModules {

    /** The machine this belongs to. */
    final MTEUnstableSolarSystem m;

    USSModules(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    /**
     * Register one of this system's gateways (called by a {@code MTEVoidcraftGateway} after its launch-target scan
     * resolves to this USS). Idempotent in position — re-registering the same block is a no-op. The gateway renders
     * as a permanent part of the system view, so it is independent of the fleet's ship list.
     *
     * @param x world block x of the gateway
     * @param y world block y of the gateway
     * @param z world block z of the gateway
     */
    public void registerGateway(int x, int y, int z) {
        m.gatewayBlocks.put(x + ":" + y + ":" + z, new int[] { x, y, z });
    }

    /**
     * Register a Storage Bay docked on one of this structure's faces (called by the bay while it is docked).
     * Idempotent in position.
     */
    public void registerBay(int x, int y, int z) {
        m.bayBlocks.put(x + ":" + y + ":" + z, new int[] { x, y, z });
    }

    /**
     * @return the first formed Storage Bay still docked here (the registry is pruned of bays that are gone or no
     *         longer formed), or null when there is none
     */
    public MTEVoidcraftStorageBay firstDockedBay() {
        IGregTechTileEntity base = m.getBaseMetaTileEntity();
        World world = base != null ? base.getWorld() : null;
        if (world == null) {
            return null;
        }
        Iterator<Map.Entry<String, int[]>> it = m.bayBlocks.entrySet()
            .iterator();
        while (it.hasNext()) {
            MTEVoidcraftStorageBay bay = m.mteAt(
                world,
                it.next()
                    .getValue(),
                MTEVoidcraftStorageBay.class);
            if (bay == null || bay.getHost() != m) {
                it.remove();
                continue;
            }
            if (bay.mMachine) {
                return bay;
            }
        }
        return null;
    }

    /** @return every formed Storage Bay docked here (the registry is pruned of bays that are gone) */
    public List<MTEVoidcraftStorageBay> dockedBays() {
        List<MTEVoidcraftStorageBay> out = new ArrayList<>();
        IGregTechTileEntity base = m.getBaseMetaTileEntity();
        World world = base != null ? base.getWorld() : null;
        if (world == null) {
            return out;
        }
        Iterator<Map.Entry<String, int[]>> it = m.bayBlocks.entrySet()
            .iterator();
        while (it.hasNext()) {
            MTEVoidcraftStorageBay bay = m.mteAt(
                world,
                it.next()
                    .getValue(),
                MTEVoidcraftStorageBay.class);
            if (bay == null || bay.getHost() != m) {
                it.remove();
            } else if (bay.mMachine) {
                out.add(bay);
            }
        }
        return out;
    }

    /** Hand the waiting star-expiry yield to the docked Storage Bays (what none takes keeps waiting). */
    void drainExpiryYield() {
        if (m.expiryYield.isEmpty()) {
            return;
        }
        for (MTEVoidcraftStorageBay bay : dockedBays()) {
            m.expiryYield.drain(bay::acceptFluid);
            if (m.expiryYield.isEmpty()) {
                return;
            }
        }
    }

    /** @return how many modules (gateways, bays) are docked on this structure */
    public int dockedModuleCount() {
        firstDockedBay(); // prunes the bay registry
        return m.gatewayBlocks.size() + m.bayBlocks.size();
    }

    /**
     * The system's gateways as fleet-anchor-relative positions, pruned of any whose block is no longer a live
     * {@code MTEVoidcraftGateway} (destroyed / replaced). Pruning also updates the registry in place, so the next
     * {@link #fleetRenderSignature()} reflects the removal.
     *
     * @param anchor the fleet anchor block (see {@link #shipAnchorPos})
     * @return the live gateways as {@code [x, y, z]} in fleet-anchor blocks (never null; empty when none)
     */
    List<int[]> pruneGateways(int[] anchor) {
        List<int[]> out = new ArrayList<int[]>();
        IGregTechTileEntity base = m.getBaseMetaTileEntity();
        World world = base != null ? base.getWorld() : null;
        if (world == null) {
            return out;
        }
        Iterator<Map.Entry<String, int[]>> it = m.gatewayBlocks.entrySet()
            .iterator();
        while (it.hasNext()) {
            int[] pos = it.next()
                .getValue();
            if (m.mteAt(world, pos, MTEVoidcraftGateway.class) == null) {
                it.remove();
                continue;
            }
            out.add(MTEUnstableSolarSystem.rel(anchor, pos));
        }
        return out;
    }
}
