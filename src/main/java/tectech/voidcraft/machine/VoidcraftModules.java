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
 * Finding the Eye of Harmony a module (Gateway, Storage Bay) is docked on — see {@link USSModuleDock} for the
 * geometry. Both sides can call it: the server links the module, the client uses it to find the system's star for the
 * Gateway's window.
 */
public final class VoidcraftModules {

    private VoidcraftModules() {}

    private static int[] offsets(ForgeDirection direction) {
        return new int[] { direction.offsetX, direction.offsetY, direction.offsetZ };
    }

    /**
     * The window cell the module docks on (the center of the Eye of Harmony face behind it).
     *
     * @param base    the module controller
     * @param facing  the module's facing
     * @param upSteps how far above the controller the module's center axis runs
     * @param depth   the module's depth
     */
    public static int[] window(IGregTechTileEntity base, ExtendedFacing facing, int upSteps, int depth) {
        return USSModuleDock.window(
            new int[] { base.getXCoord(), base.getYCoord(), base.getZCoord() },
            offsets(facing.getRelativeUpInWorld()),
            offsets(facing.getRelativeBackInWorld()),
            upSteps,
            depth);
    }

    /** @return the sphere center behind the module (where the system's star renders) */
    public static int[] center(IGregTechTileEntity base, ExtendedFacing facing, int upSteps, int depth) {
        return USSModuleDock.center(window(base, facing, upSteps, depth), offsets(facing.getRelativeBackInWorld()));
    }

    /**
     * The formed Eye of Harmony the module is docked on, or null: one of the six controller candidates around the
     * center behind the module, whose own center is that center, and which is not the cell the module docks on (the
     * front face, where the controller sits, takes no module).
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
