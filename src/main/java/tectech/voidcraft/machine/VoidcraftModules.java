package tectech.voidcraft.machine;

import java.util.Arrays;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.voidcraft.uss.MTEUnstableSolarSystem;
import tectech.voidcraft.uss.USSModuleDock;

/**
 * {@link VoidcraftModules} is the resolver for the Eye of Harmony of a docked module. The module is linked by the
 * server, and the host star is used for the Gateway window by the client. See {@link USSModuleDock} for the geometry.
 */
public final class VoidcraftModules {

    private VoidcraftModules() {}

    private static int[] offsets(ForgeDirection direction) {
        return new int[] { direction.offsetX, direction.offsetY, direction.offsetZ };
    }

    /**
     * Returns the window cell at the center of the Eye of Harmony face behind the module.
     *
     * @param base    the module controller
     * @param facing  the module facing
     * @param upSteps the distance from the controller to the module center axis
     * @param depth   the module depth
     */
    public static int[] window(IGregTechTileEntity base, ExtendedFacing facing, int upSteps, int depth) {
        return USSModuleDock.window(
            new int[] { base.getXCoord(), base.getYCoord(), base.getZCoord() },
            offsets(facing.getRelativeUpInWorld()),
            offsets(facing.getRelativeBackInWorld()),
            upSteps,
            depth);
    }

    /** Returns the sphere center behind the module for the system star rendering. */
    public static int[] center(IGregTechTileEntity base, ExtendedFacing facing, int upSteps, int depth) {
        return USSModuleDock.center(window(base, facing, upSteps, depth), offsets(facing.getRelativeBackInWorld()));
    }

    /**
     * Returns the formed Eye of Harmony docked on the module, or null. The host is one of six controller candidates
     * around the center behind the module. The candidate center must match the computed center. The window cell is
     * skipped. Cells without a loaded block are skipped. The front face is not a module cell.
     */
    public static MTEUnstableSolarSystem findHost(IGregTechTileEntity base, ExtendedFacing facing, int upSteps,
        int depth) {
        final World world = base == null ? null : base.getWorld();
        if (world == null || facing == null) {
            return null;
        }
        final int[] window = window(base, facing, upSteps, depth);
        final int[] center = USSModuleDock.center(window, offsets(facing.getRelativeBackInWorld()));
        for (int[] pos : USSModuleDock.controllerCandidates(center)) {
            if (Arrays.equals(pos, window) || !world.blockExists(pos[0], pos[1], pos[2])) {
                continue;
            }
            final TileEntity te = world.getTileEntity(pos[0], pos[1], pos[2]);
            if (!(te instanceof IGregTechTileEntity)) {
                continue;
            }
            final IMetaTileEntity mte = ((IGregTechTileEntity) te).getMetaTileEntity();
            if (mte instanceof MTEUnstableSolarSystem uss) {
                final int[] hostCenter = uss.hostCenter();
                if (hostCenter != null && Arrays.equals(hostCenter, center)) {
                    return uss;
                }
            }
        }
        return null;
    }
}
