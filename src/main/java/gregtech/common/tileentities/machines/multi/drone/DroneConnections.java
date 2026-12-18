package gregtech.common.tileentities.machines.multi.drone;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

/**
 * {@code DroneConnections} has the drone connections of a drone center or a downlink, keyed by UUID. Each
 * {@link Listener} receives the connections that are added or removed, and the connections whose state changes through
 * a setter of {@link DroneConnection}.
 */
public final class DroneConnections {

    private final Map<UUID, DroneConnection> byUuid = new LinkedHashMap<>();
    private final List<Listener> listeners = new ArrayList<>();

    /** A connection isn't added when the collection already has a connection with the same UUID. */
    public void add(DroneConnection connection) {
        if (byUuid.putIfAbsent(connection.uuid, connection) != null) return;
        connection.addOwner(this);
        for (Listener listener : listeners) listener.onAdded(connection);
    }

    public void remove(DroneConnection connection) {
        if (!byUuid.remove(connection.uuid, connection)) return;
        removed(connection);
    }

    public void removeIf(Predicate<DroneConnection> filter) {
        Iterator<DroneConnection> iterator = byUuid.values()
            .iterator();
        while (iterator.hasNext()) {
            DroneConnection connection = iterator.next();
            if (!filter.test(connection)) continue;
            iterator.remove();
            removed(connection);
        }
    }

    public void clear() {
        removeIf(connection -> true);
    }

    public @Nullable DroneConnection get(UUID uuid) {
        return byUuid.get(uuid);
    }

    /** Returns the connections in insertion order. */
    public Collection<DroneConnection> values() {
        return Collections.unmodifiableCollection(byUuid.values());
    }

    public int size() {
        return byUuid.size();
    }

    public boolean isEmpty() {
        return byUuid.isEmpty();
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    void onStateChanged(DroneConnection connection) {
        for (Listener listener : listeners) listener.onChanged(connection);
    }

    private void removed(DroneConnection connection) {
        connection.removeOwner(this);
        for (Listener listener : listeners) listener.onRemoved(connection);
    }

    public interface Listener {

        void onAdded(DroneConnection connection);

        void onRemoved(DroneConnection connection);

        void onChanged(DroneConnection connection);
    }
}
