package gregtech.common.pollution;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;

import com.gtnewhorizon.gtnhlib.capability.Capabilities;

import gregtech.api.interfaces.ICleanroom;
import gregtech.api.interfaces.ICleanroomReceiver;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

// TODO: legacy pollution points, everything here does nothing except dirtying cleanrooms
public class Pollution {

    public static void addPollution(IGregTechTileEntity te, int aPollution) {
        addPollution((TileEntity) te, aPollution);
    }

    public static void addPollution(TileEntity te, int aPollution) {
        if (aPollution <= 0 || te.getWorldObj().isRemote) return;
        ICleanroomReceiver receiver = Capabilities.getCapability(te, ICleanroomReceiver.class);
        if (receiver == null) return;
        ICleanroom cleanroom = receiver.getCleanroom();
        if (cleanroom != null && cleanroom.isValidCleanroom()) cleanroom.pollute();
    }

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
