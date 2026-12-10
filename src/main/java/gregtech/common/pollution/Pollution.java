package gregtech.common.pollution;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;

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
        if (aPollution <= 0 || te.getWorldObj().isRemote) return;
        dirtyCleanroom(te);
        addPollution(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord, aPollution, fuel);
    }

    public static void addPollution(World world, int x, int y, int z, int aPollution) {
        addPollution(world, x, y, z, aPollution, FuelExhaust.GENERIC);
    }

    public static void addPollution(World world, int x, int y, int z, int aPollution, FuelExhaust fuel) {
        if (aPollution <= 0 || world.isRemote || !GTMod.proxy.mPollution) return;
        ExhaustVenting.vent(world, x, y, z, fuel.toExhaust(aPollution));
    }

    /**
     * Vents a machine's exhaust next to it and dirties its cleanroom. Nothing is vented if the machine is enclosed.
     */
    public static void vent(IGregTechTileEntity te, Exhaust exhaust) {
        if (exhaust.isEmpty() || te.getWorld().isRemote) return;
        dirtyCleanroom((TileEntity) te);
        ExhaustVenting.vent(te, exhaust);
    }

    private static void dirtyCleanroom(TileEntity te) {
        ICleanroomReceiver receiver = Capabilities.getCapability(te, ICleanroomReceiver.class);
        if (receiver == null) return;
        ICleanroom cleanroom = receiver.getCleanroom();
        if (cleanroom != null && cleanroom.isValidCleanroom()) cleanroom.pollute();
    }

    // TODO: legacy chunk pollution; removal is not supported under pVnRT yet
    public static void addPollution(Chunk ch, int aPollution) {}

    public static void addPollution(World w, int chunkX, int chunkZ, int aPollution) {}

    public static int getPollution(IGregTechTileEntity te) {
        return 0;
    }

    public static int getPollution(Chunk ch) {
        return 0;
    }

    public static int getPollution(World w, int chunkX, int chunkZ) {
        return 0;
    }

    public static boolean hasPollution(Chunk ch) {
        return false;
    }

    public static void migrate(ChunkDataEvent.Load e) {}
}
