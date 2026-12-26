package gregtech.common.pollution;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.capability.Capabilities;

import gregtech.GTMod;
import gregtech.api.interfaces.ICleanroom;
import gregtech.api.interfaces.ICleanroomReceiver;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.pollution.Exhaust;
import gregtech.api.pollution.FuelExhaust;
import gregtech.common.pollution.pvnrt.ExhaustVenting;

public class Pollution {

    public static void addPollution(IGregTechTileEntity te, int aPollution) {
        addPollution((TileEntity) te, aPollution);
    }

    public static void addPollution(TileEntity te, int aPollution) {
        addPollution(te, aPollution, FuelExhaust.GENERIC);
    }

    public static void addPollution(TileEntity te, int aPollution, FuelExhaust fuel) {
        if (aPollution <= 0 || !isActive(te.getWorldObj())) return;
        dirtyCleanroom(te);
        addPollution(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord, aPollution, fuel);
    }

    public static void addPollution(World world, int x, int y, int z, int aPollution) {
        addPollution(world, x, y, z, aPollution, FuelExhaust.GENERIC);
    }

    public static void addPollution(World world, int x, int y, int z, double aPollution, FuelExhaust fuel) {
        vent(world, x, y, z, fuel.toExhaust(aPollution));
    }

    public static void vent(World world, int x, int y, int z, Exhaust exhaust) {
        if (exhaust.isEmpty() || !isActive(world)) return;
        ExhaustVenting.vent(world, x, y, z, exhaust);
    }

    /**
     * Vents next to the machine and dirties its cleanroom. Nothing is vented if the machine is enclosed.
     */
    public static void vent(IGregTechTileEntity te, Exhaust exhaust) {
        if (exhaust.isEmpty() || !isActive(te.getWorld())) return;
        dirtyCleanroom((TileEntity) te);
        ExhaustVenting.vent(te, exhaust);
    }

    public static void ventFront(IGregTechTileEntity te, Exhaust exhaust) {
        if (exhaust.isEmpty() || !isActive(te.getWorld())) return;
        dirtyCleanroom((TileEntity) te);
        ExhaustVenting.ventFront(te, exhaust);
    }

    public static boolean canVentFront(IGregTechTileEntity te) {
        return !isActive(te.getWorld()) || ExhaustVenting.canVentFront(te);
    }

    private static boolean isActive(World world) {
        return !world.isRemote && GTMod.proxy.mPollution;
    }

    private static void dirtyCleanroom(TileEntity te) {
        ICleanroomReceiver receiver = Capabilities.getCapability(te, ICleanroomReceiver.class);
        if (receiver == null) return;
        ICleanroom cleanroom = receiver.getCleanroom();
        if (cleanroom != null && cleanroom.isValidCleanroom()) cleanroom.pollute();
    }
}
