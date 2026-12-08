package gregtech.common.gui.modularui.multiblock.dronecenter.sync;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ChatComponentTranslation;

import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.api.IPacketWriter;
import com.cleanroommc.modularui.value.sync.SyncHandler;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.dronecenter.DroneCenterGuiUtil;
import gregtech.common.tileentities.machines.multi.drone.DroneConnection;
import gregtech.common.tileentities.machines.multi.drone.MTEDroneCenter;

/**
 * Syncs the connections of a drone center or a downlink to the client, and applies the row actions that the client
 * sends. The server sends each connection when the GUI opens. After that, the server scans for connections that were
 * added, removed or changed every {@link #SCAN_INTERVAL_TICKS} ticks, and sends them. A scan without a change doesn't
 * send a packet.
 */
public class DroneConnectionSyncHandler extends SyncHandler<DroneConnectionSyncHandler> {

    private static final int CONNECTIONS_PACKET = 0;
    private static final int ACTION_PACKET = 1;
    private static final int SCAN_INTERVAL_TICKS = 5;

    private final Supplier<List<DroneConnection>> source;

    private final Map<UUID, DroneConnection.State> sentStates = new HashMap<>();
    private final Map<UUID, DroneConnection> serverConnections = new HashMap<>();
    private final Set<UUID> scannedUuids = new HashSet<>();
    private long ticksSinceScan;
    private boolean isDirty;

    private final Map<UUID, DroneConnection> clientConnections = new LinkedHashMap<>();
    private Consumer<Change> changeListener = change -> {};

    public DroneConnectionSyncHandler(Supplier<List<DroneConnection>> source) {
        this.source = source;
        allowC2S();
    }

    @Override
    public void detectAndSendChanges(boolean init) {
        if (!(init || isDirty || ++ticksSinceScan >= SCAN_INTERVAL_TICKS)) return;
        ticksSinceScan = 0;
        isDirty = false;
        if (init) {
            sentStates.clear();
            serverConnections.clear();
        }

        List<DroneConnection> added = new ArrayList<>();
        List<DroneConnection> changed = new ArrayList<>();
        scannedUuids.clear();
        for (DroneConnection connection : source.get()) {
            if (!scannedUuids.add(connection.uuid)) continue;
            serverConnections.put(connection.uuid, connection);
            DroneConnection.State sent = sentStates.get(connection.uuid);
            if (sent == null) {
                added.add(connection);
            } else if (!connection.hasState(sent)) {
                changed.add(connection);
            } else {
                continue;
            }
            sentStates.put(connection.uuid, connection.getState());
        }

        List<UUID> removed = new ArrayList<>();
        for (UUID uuid : sentStates.keySet()) {
            if (!scannedUuids.contains(uuid)) removed.add(uuid);
        }
        for (UUID uuid : removed) {
            sentStates.remove(uuid);
            serverConnections.remove(uuid);
        }

        if (!init && added.isEmpty() && changed.isEmpty() && removed.isEmpty()) return;
        syncToClient(CONNECTIONS_PACKET, buffer -> {
            buffer.writeBoolean(init);
            buffer.writeVarIntToBuffer(removed.size());
            for (UUID uuid : removed) DroneConnection.writeUuid(buffer, uuid);
            buffer.writeVarIntToBuffer(added.size());
            for (DroneConnection connection : added) connection.writeToBuffer(buffer);
            buffer.writeVarIntToBuffer(changed.size());
            for (DroneConnection connection : changed) {
                DroneConnection.writeUuid(buffer, connection.uuid);
                DroneConnection.writeState(buffer, sentStates.get(connection.uuid));
            }
        });
    }

    @Override
    public void readOnClient(int id, PacketBuffer buffer) throws IOException {
        if (id != CONNECTIONS_PACKET) return;
        boolean isReset = buffer.readBoolean();
        if (isReset) clientConnections.clear();

        int removedCount = buffer.readVarIntFromBuffer();
        for (int i = 0; i < removedCount; i++) clientConnections.remove(DroneConnection.readUuid(buffer));
        int addedCount = buffer.readVarIntFromBuffer();
        for (int i = 0; i < addedCount; i++) {
            DroneConnection connection = new DroneConnection(buffer);
            clientConnections.put(connection.uuid, connection);
        }
        int changedCount = buffer.readVarIntFromBuffer();
        for (int i = 0; i < changedCount; i++) {
            DroneConnection connection = clientConnections.get(DroneConnection.readUuid(buffer));
            DroneConnection.State state = DroneConnection.readState(buffer);
            if (connection != null) connection.setState(state);
        }

        boolean isStructureChange = isReset || removedCount > 0 || addedCount > 0;
        changeListener.accept(isStructureChange ? Change.STRUCTURE : Change.STATE);
    }

    @Override
    public void readOnServer(int id, PacketBuffer buffer) throws IOException {
        if (id != ACTION_PACKET) return;
        DroneConnection connection = serverConnections.get(DroneConnection.readUuid(buffer));
        Action action = Action.fromName(buffer.readStringFromBuffer(Short.MAX_VALUE));
        if (connection == null || action == null) return;

        EntityPlayer player = getSyncManager().getPlayer();
        switch (action) {
            case POWER -> setMachinePower(connection, buffer.readBoolean());
            case SELECT -> connection.setSelect(buffer.readBoolean());
            case GROUP -> setActiveGroupMembership(connection, buffer.readBoolean());
            case RENAME -> {
                String name = buffer.readStringFromBuffer(Short.MAX_VALUE);
                connection.setCustomName(
                    name.trim()
                        .isEmpty() ? "" : name);
            }
            case HIGHLIGHT -> player.closeScreen();
            case TELEPORT -> teleportPlayer(connection, player);
        }
        isDirty = true;
    }

    public void setChangeListener(Consumer<Change> changeListener) {
        this.changeListener = changeListener;
    }

    /**
     * On the client, returns the connections that the server sent. On the server, returns the connections of the last
     * scan.
     */
    public Collection<DroneConnection> getConnections() {
        return Collections.unmodifiableCollection(
            getSyncManager().isClient() ? clientConnections.values() : serverConnections.values());
    }

    public @Nullable DroneConnection findConnection(UUID uuid) {
        return clientConnections.get(uuid);
    }

    /** Scans for changes on the next server tick. */
    public void markDirty() {
        isDirty = true;
    }

    public void setPower(DroneConnection connection, boolean isOn) {
        sendAction(connection, Action.POWER, buffer -> buffer.writeBoolean(isOn));
    }

    public void setSelected(DroneConnection connection, boolean isSelected) {
        sendAction(connection, Action.SELECT, buffer -> buffer.writeBoolean(isSelected));
    }

    public void setInActiveGroup(DroneConnection connection, boolean isInGroup) {
        sendAction(connection, Action.GROUP, buffer -> buffer.writeBoolean(isInGroup));
    }

    public void rename(DroneConnection connection, String name) {
        sendAction(connection, Action.RENAME, buffer -> buffer.writeStringToBuffer(name));
    }

    public void highlight(DroneConnection connection) {
        sendAction(connection, Action.HIGHLIGHT, buffer -> {});
    }

    public void teleport(DroneConnection connection) {
        sendAction(connection, Action.TELEPORT, buffer -> {});
    }

    private void sendAction(DroneConnection connection, Action action, IPacketWriter payload) {
        syncToServer(ACTION_PACKET, buffer -> {
            DroneConnection.writeUuid(buffer, connection.uuid);
            buffer.writeStringToBuffer(action.name());
            payload.write(buffer);
        });
    }

    private static void setMachinePower(DroneConnection connection, boolean isOn) {
        MTEMultiBlockBase machine = connection.getLinkedMachine();
        if (machine == null) return;
        if (isOn) {
            machine.enableWorking();
        } else if (machine.isAllowedToWork()) {
            if (machine.maxProgresstime() > 0) {
                machine.disableWorking();
                machine.getBaseMetaTileEntity()
                    .setShutdownStatus(true);
                machine.getBaseMetaTileEntity()
                    .setShutDownReason(ShutDownReasonRegistry.NONE);
            } else {
                machine.stopMachine(ShutDownReasonRegistry.NONE);
            }
        }
    }

    private static void setActiveGroupMembership(DroneConnection connection, boolean isInGroup) {
        if (!(connection.getLinkedCenter() instanceof MTEDroneCenter center)) return;
        int activeGroup = center.getActiveGroup();
        if (activeGroup == 0) return;
        long groupBit = 1L << activeGroup;
        long mask = connection.getGroupMask();
        connection.setGroupMask(isInGroup ? mask | groupBit : mask & ~groupBit);
    }

    private static void teleportPlayer(DroneConnection connection, EntityPlayer player) {
        final int TELEPORT_DRONE_LEVEL = 4;
        if (!(connection.getLinkedCenter() instanceof MTEDroneCenter center)) return;
        if (center.getDroneLevel() < TELEPORT_DRONE_LEVEL) {
            player.addChatMessage(new ChatComponentTranslation("GT5U.gui.chat.drone_level_low"));
        } else {
            DroneCenterGuiUtil.teleportPlayerToMachine(connection, player);
        }
        player.closeScreen();
    }

    /** Whether a packet from the server added or removed connections, or only changed the state of connections. */
    public enum Change {
        STRUCTURE,
        STATE
    }

    private enum Action {

        POWER,
        SELECT,
        GROUP,
        RENAME,
        HIGHLIGHT,
        TELEPORT;

        private static @Nullable Action fromName(String name) {
            for (Action action : values()) {
                if (action.name()
                    .equals(name)) return action;
            }
            return null;
        }
    }
}
