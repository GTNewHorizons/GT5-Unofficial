package kekztech.common.tileentities;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

public class TileEntityLSCOrientation extends TileEntity {

    private static final String FACING_KEY = "LSCFacing";
    private static final int FACING_COUNT = ExtendedFacing.values().length;

    private ExtendedFacing facing;

    @Override
    public boolean canUpdate() {
        return false;
    }

    public ExtendedFacing getFacing() {
        return facing;
    }

    public void setFacing(ExtendedFacing facing) {
        if (worldObj == null || worldObj.isRemote || this.facing == facing) return;

        this.facing = facing;
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        writeFacing(nbt);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        readFacing(nbt);
    }

    private void writeFacing(NBTTagCompound nbt) {
        nbt.setInteger(FACING_KEY, facing == null ? -1 : facing.getIndex());
    }

    private void readFacing(NBTTagCompound nbt) {
        int index = nbt.hasKey(FACING_KEY) ? nbt.getInteger(FACING_KEY) : -1;
        facing = index >= 0 && index < FACING_COUNT ? ExtendedFacing.byIndex(index) : null;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        writeFacing(nbt);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, nbt);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        ExtendedFacing previous = facing;
        readFacing(packet.func_148857_g());

        if (previous != facing) {
            worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
        }
    }
}
