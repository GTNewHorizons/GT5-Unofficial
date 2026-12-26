package gregtech.common.pollution.pvnrt;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizons.pvnrt.api.GasWorld;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@ParametersAreNonnullByDefault
final class VentPosition {

    private VentPosition() {}

    @Nullable
    static ChunkCoordinates find(World world, GasWorld gas, int x, int y, int z) {
        ForgeDirection front = frontFacing(world, x, y, z);
        if (front != ForgeDirection.UNKNOWN && holdsGas(gas, x, y, z, front)) return beside(x, y, z, front);
        if (gas.getGasAt(x, y, z) != null) return new ChunkCoordinates(x, y, z);
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (holdsGas(gas, x, y, z, side)) return beside(x, y, z, side);
        }
        return null;
    }

    static boolean bordersUnloaded(World world, int x, int y, int z) {
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (!world.blockExists(x + side.offsetX, y + side.offsetY, z + side.offsetZ)) return true;
        }
        return false;
    }

    private static ForgeDirection frontFacing(World world, int x, int y, int z) {
        if (!world.blockExists(x, y, z)) return ForgeDirection.UNKNOWN;
        return world.getTileEntity(x, y, z) instanceof IGregTechTileEntity machine ? machine.getFrontFacing()
            : ForgeDirection.UNKNOWN;
    }

    private static boolean holdsGas(GasWorld gas, int x, int y, int z, ForgeDirection side) {
        return gas.getGasAt(x + side.offsetX, y + side.offsetY, z + side.offsetZ) != null;
    }

    private static ChunkCoordinates beside(int x, int y, int z, ForgeDirection side) {
        return new ChunkCoordinates(x + side.offsetX, y + side.offsetY, z + side.offsetZ);
    }
}
