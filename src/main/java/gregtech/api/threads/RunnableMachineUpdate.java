package gregtech.api.threads;

import java.util.LinkedList;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.util.CoordinatePacker;

import gregtech.GTLoggers;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IMachineBlockUpdateable;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.MetaPipeEntity;
import gregtech.api.metatileentity.implementations.MTEFrame;
import gregtech.common.config.Gregtech;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

public class RunnableMachineUpdate implements Runnable {

    // used by runner thread
    protected final RunnableUpdateManager manager;
    protected final int initialX, initialY, initialZ;
    protected final World world;
    protected final LongSet visited = new LongOpenHashSet();
    protected final LongArrayFIFOQueue tQueue = new LongArrayFIFOQueue();

    RunnableMachineUpdate(RunnableUpdateManager manager, World aWorld, int posX, int posY, int posZ) {
        this.manager = manager;
        this.world = aWorld;
        this.initialX = posX;
        this.initialY = posY;
        this.initialZ = posZ;
        final long coords = CoordinatePacker.pack(posX, posY, posZ);
        visited.add(coords);
        tQueue.enqueue(coords);
    }

    @Override
    public void run() {
        int posX, posY, posZ;
        List<BMPEdata> adjacentCableList = new LinkedList<>();
        LongSet adjacentCableKeys = new LongOpenHashSet();
        try {
            int initialQueueSize = tQueue.size();
            int checked = 0;
            while (!tQueue.isEmpty()) {
                final long packedCoords = tQueue.dequeueLong();
                posX = CoordinatePacker.unpackX(packedCoords);
                posY = CoordinatePacker.unpackY(packedCoords);
                posZ = CoordinatePacker.unpackZ(packedCoords);

                if (!world.blockExists(posX, posY, posZ)) {
                    continue;
                }

                final TileEntity tTileEntity = world.getTileEntity(posX, posY, posZ);
                final boolean isMachineBlock = GregTechAPI
                    .isMachineBlock(world.getBlock(posX, posY, posZ), world.getBlockMetadata(posX, posY, posZ));

                // See if the block itself needs an update
                if (tTileEntity instanceof IMachineBlockUpdateable)
                    ((IMachineBlockUpdateable) tTileEntity).onMachineBlockUpdate();

                // Skip propagation through pipes\cables\etc, but save some BaseMetaPipeEntity data for later
                if (Gregtech.features.speedupMachineUpdateThread) {
                    final boolean isBaseMetaPipeEntity = tTileEntity instanceof BaseMetaPipeEntity;
                    if (isBaseMetaPipeEntity) {
                        final BMPEdata bmpeData = new BMPEdata((BaseMetaPipeEntity) tTileEntity, posX, posY, posZ);
                        adjacentCableKeys.add(packedCoords);
                        adjacentCableList.add(bmpeData);
                        if (!bmpeData.isPotentialStructureBlock) continue;
                    }
                }

                // Now see if we should add the nearby blocks to the queue:
                // 1) If we haven't visited the initial set
                // 2) If the tile says we should recursively updated (pipes don't, machine blocks do)
                // 3) If the block at the coordinates is marked as a machine block
                if (checked < initialQueueSize
                    || (tTileEntity instanceof IMachineBlockUpdateable
                        && ((IMachineBlockUpdateable) tTileEntity).isMachineBlockUpdateRecursive())
                    || isMachineBlock) {
                    checked++;
                    for (int i = 0; i < ForgeDirection.VALID_DIRECTIONS.length; i++) {
                        final ForgeDirection side = ForgeDirection.VALID_DIRECTIONS[i];
                        final long tCoords = CoordinatePacker
                            .pack(posX + side.offsetX, posY + side.offsetY, posZ + side.offsetZ);
                        if (visited.add(tCoords)) {
                            tQueue.enqueue(tCoords);
                        }
                    }
                }
            }

            // Check for connected cables-likes and create RunnableCableUpdate for them.
            // Requires a full list of visited machines to avoid missing not-yet-visited connections
            // and a full list of BMPEs to avoid false-positives (e.g. cable runs)
            for (var cable : adjacentCableList) {
                if (!cable.isMetaPipe) continue;
                for (int i = 0; i < ForgeDirection.VALID_DIRECTIONS.length; i++) {
                    final ForgeDirection side = ForgeDirection.VALID_DIRECTIONS[i];
                    if (!cable.metaPipe.isConnectedAtSide(side)) continue;
                    final long targetCoords = CoordinatePacker
                        .pack(cable.x + side.offsetX, cable.y + side.offsetY, cable.z + side.offsetZ);
                    if (adjacentCableKeys.contains(targetCoords)) continue;
                    if (visited.contains(targetCoords)) {
                        manager.setCableUpdateValues(world, cable.x, cable.y, cable.z);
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

    private static class BMPEdata {

        final int x, y, z;
        final BaseMetaPipeEntity baseMetaPipe;
        final IMetaTileEntity metaTile;
        final MetaPipeEntity metaPipe;
        final boolean isMetaPipe;
        final boolean isPotentialStructureBlock;

        BMPEdata(BaseMetaPipeEntity bmpe, int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
            baseMetaPipe = bmpe;
            metaTile = baseMetaPipe.getMetaTileEntity();
            isMetaPipe = metaTile instanceof MetaPipeEntity;
            metaPipe = isMetaPipe ? (MetaPipeEntity) metaTile : null;
            isPotentialStructureBlock = metaPipe instanceof MTEFrame;
        }
    }
}
