package gregtech.api.threads;

import java.util.HashMap;

import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.util.CoordinatePacker;

public class UpdateManager {

    private final HashMap<World, MachineUpdate> machineUpdates = new HashMap<>();
    private final HashMap<World, CableUpdate> cableUpdates = new HashMap<>();
    private final ThreadLocal<Boolean> perThreadEnable = ThreadLocal.withInitial(() -> true);
    private boolean enabled = true;

    public void setMachineUpdateValues(World aWorld, int posX, int posY, int posZ) {
        if (enabled && perThreadEnable.get()) {
            final MachineUpdate handler = machineUpdates.get(aWorld);
            if (handler == null) {
                machineUpdates.put(aWorld, new MachineUpdate(this, aWorld, posX, posY, posZ));
            } else {
                final long coords = CoordinatePacker.pack(posX, posY, posZ);
                handler.tQueue.enqueue(coords);
                handler.visited.add(coords);
            }
        }
    }

    public void setCableUpdateValues(World aWorld, int posX, int posY, int posZ) {
        if (enabled) {
            final CableUpdate handler = cableUpdates.get(aWorld);
            if (handler == null) {
                cableUpdates.put(aWorld, new CableUpdate(this, aWorld, posX, posY, posZ));
            } else {
                final long coords = CoordinatePacker.pack(posX, posY, posZ);
                handler.tQueue.enqueue(coords);
                handler.visited.add(coords);
            }
        }
    }

    public void endTick() {
        for (final MachineUpdate handler : machineUpdates.values()) handler.processUpdates();
        machineUpdates.clear();
    }

    public void endCableTick() {
        for (final CableUpdate handler : cableUpdates.values()) handler.processUpdates();
        cableUpdates.clear();
    }

    public void clear() {
        machineUpdates.clear();
        cableUpdates.clear();
    }

    public void setEnabled() {
        enabled = true;
    }

    public void setDisabled() {
        enabled = false;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isCurrentThreadEnabled() {
        return perThreadEnable.get();
    }

    public void setCurrentThreadEnabled(boolean perThreadEnable) {
        this.perThreadEnable.set(perThreadEnable);
    }
}
