package gregtech.api.metatileentity;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.world.World;

/** Updates the server-side cables that opted out of vanilla tile entity ticking. */
public class CableManager {

    private final Set<BaseMetaPipeEntity> cables = Collections.newSetFromMap(new IdentityHashMap<>());

    void add(BaseMetaPipeEntity cable) {
        cables.add(cable);
    }

    void remove(BaseMetaPipeEntity cable) {
        cables.remove(cable);
    }

    public void tick() {
        if (cables.isEmpty()) return;
        for (final BaseMetaPipeEntity cable : new ArrayList<>(cables)) {
            try {
                if (!cable.tickManagedCable()) cables.remove(cable);
            } catch (Exception e) {
                GT_FML_LOGGER.error(
                    "Error updating non-ticking cable {} at ({}, {}, {})",
                    cable.getMetaTileID(),
                    cable.xCoord,
                    cable.yCoord,
                    cable.zCoord,
                    e);
            }
        }
    }

    public void unloadWorld(World world) {
        for (final BaseMetaPipeEntity cable : new ArrayList<>(cables)) {
            if (cable.getWorldObj() != world) continue;
            try {
                cable.onChunkUnload();
            } catch (Exception e) {
                GT_FML_LOGGER.error(
                    "Error unloading non-ticking cable {} at ({}, {}, {})",
                    cable.getMetaTileID(),
                    cable.xCoord,
                    cable.yCoord,
                    cable.zCoord,
                    e);
            } finally {
                cables.remove(cable);
            }
        }
    }

    public void clear() {
        cables.clear();
    }
}
