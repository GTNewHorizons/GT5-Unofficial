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
 * The class has docked gateway and Storage Bay registries for the machine.
 *
 * <p>
 * The class also has the star-expiry yield waiting for a bay. The machine state belongs to
 * {@link MTEUnstableSolarSystem}. This class reads and writes that state through {@link #m}.
 */
final class USSModules {

    /** The machine state is available through {@code m}. */
    final MTEUnstableSolarSystem m;

    USSModules(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    /**
     * Register a gateway after the gateway launch-target scan resolves to this USS.
     *
     * <p>
     * Registering the same position again leaves the registry unchanged. The gateway renders as a permanent part of the
     * system view and is independent of the fleet ship list.
     *
     * @param x world block x of the gateway
     * @param y world block y of the gateway
     * @param z world block z of the gateway
     */
    public void registerGateway(int x, int y, int z) {
        m.gatewayBlocks.put(x + ":" + y + ":" + z, new int[] { x, y, z });
    }

    /**
     * Register a Storage Bay docked on one of this structure's faces.
     *
     * <p>
     * Registering the same position again leaves the registry unchanged.
     */
    public void registerBay(int x, int y, int z) {
        m.bayBlocks.put(x + ":" + y + ":" + z, new int[] { x, y, z });
    }

    /**
     * The method returns the first formed Storage Bay still docked here.
     *
     * <p>
     * The registry is pruned of bays that are gone or not formed.
     *
     * @return the first formed docked bay, or null if the registry lacks a formed bay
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

    /**
     * The method returns every formed Storage Bay docked here.
     *
     * <p>
     * Gone bays are pruned from the registry.
     */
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

    /**
     * The waiting star-expiry yield is drained to docked Storage Bays.
     *
     * <p>
     * Any remaining yield keeps waiting.
     */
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

    /** The method returns the number of docked gateways and Storage Bays. */
    public int dockedModuleCount() {
        firstDockedBay(); // prunes the bay registry
        return m.gatewayBlocks.size() + m.bayBlocks.size();
    }

    /**
     * Live gateway positions relative to the fleet anchor are returned.
     *
     * <p>
     * The registry is pruned of gateways whose blocks are destroyed or replaced. Pruning updates the registry in place,
     * so {@link #fleetRenderSignature()} reflects the removal.
     *
     * @param anchor the fleet anchor block (see {@link #shipAnchorPos})
     * @return the live gateways as {@code [x, y, z]} in fleet-anchor blocks, or an empty list if the world is
     *         unavailable or all entries are stale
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
