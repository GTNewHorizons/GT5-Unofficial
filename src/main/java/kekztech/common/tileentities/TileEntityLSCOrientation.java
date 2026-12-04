package kekztech.common.tileentities;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

public class TileEntityLSCOrientation extends TileEntity {

    private static final String FACING_KEY = "LSCFacing";
    private int facingIndex = -1;

    @Override
    public boolean canUpdate() {
        return false;
    }

    public ExtendedFacing getFacing() {
        return facingIndex < 0 ? null : ExtendedFacing.byIndex(facingIndex);
    }

    public void setFacing(ExtendedFacing facing) {
        if (worldObj == null || worldObj.isRemote || facingIndex == facing.getIndex()) return;
        facingIndex = facing.getIndex();
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setInteger(FACING_KEY, facingIndex);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        readFacing(nbt);
    }

    private void readFacing(NBTTagCompound nbt) {
        int index = nbt.hasKey(FACING_KEY) ? nbt.getInteger(FACING_KEY) : -1;
        facingIndex = index >= 0 && index < ExtendedFacing.values().length ? index : -1;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setInteger(FACING_KEY, facingIndex);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, nbt);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        readFacing(packet.func_148857_g());
        worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }
}
