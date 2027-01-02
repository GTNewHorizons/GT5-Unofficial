package gregtech.api.threads;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.util.CoordinatePacker;

import gregtech.GTLoggers;
import gregtech.api.interfaces.tileentity.IMachineBlockUpdateable;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.implementations.MTECable;

public class RunnableCableUpdate extends RunnableMachineUpdate {

    RunnableCableUpdate(RunnableUpdateManager manager, World aWorld, int posX, int posY, int posZ) {
        super(manager, aWorld, posX, posY, posZ);
    }

    @Override
    public void processUpdates() {
        int posX, posY, posZ;
        try {
            while (!tQueue.isEmpty()) {
                final long packedCoords = tQueue.dequeueLong();
                posX = CoordinatePacker.unpackX(packedCoords);
                posY = CoordinatePacker.unpackY(packedCoords);
                posZ = CoordinatePacker.unpackZ(packedCoords);

                // we don't want to go over cables that are in unloaded chunks
                if (!world.blockExists(posX, posY, posZ)) {
                    continue;
                }
                final TileEntity tTileEntity = world.getTileEntity(posX, posY, posZ);

                // See if the block itself needs an update
                if (tTileEntity instanceof IMachineBlockUpdateable)
                    ((IMachineBlockUpdateable) tTileEntity).onMachineBlockUpdate();

                // Now see if we should add the nearby blocks to the queue:
                // only add blocks the cable is connected to
                if (tTileEntity instanceof BaseMetaPipeEntity metaPipe
                    && metaPipe.getMetaTileEntity() instanceof MTECable cable) {
                    for (int i = 0; i < ForgeDirection.VALID_DIRECTIONS.length; i++) {
                        final ForgeDirection side = ForgeDirection.VALID_DIRECTIONS[i];
                        if (cable.isConnectedAtSide(side)) {
                            final long tCoords = CoordinatePacker
                                .pack(posX + side.offsetX, posY + side.offsetY, posZ + side.offsetZ);
                            if (visited.add(tCoords)) {
                                tQueue.enqueue(tCoords);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            GTLoggers.GT_FML_LOGGER.error(
                "Well this update was broken... {}, {}, {}, mWorld={{} @dimId {}}",
                initialX,
                initialY,
                initialZ,
                world.getProviderName(),
                world.provider.dimensionId,
                e);
        }
    }
}
