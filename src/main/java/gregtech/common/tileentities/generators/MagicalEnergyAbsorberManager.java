package gregtech.common.tileentities.generators;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Tracks which magic sources are claimed by which absorber on the server. */
public final class MagicalEnergyAbsorberManager {

    // Concurrent because absorbers unloading on the client thread also call release()
    private final Map<UUID, MTEMagicalEnergyAbsorber> subscribedCrystals = new ConcurrentHashMap<>(4);
    private volatile MTEMagicalEnergyAbsorber activeSiphon;

    /** Drops the absorber's crystals that went out of range and claims the unclaimed ones in range. */
    void updateCrystals(MTEMagicalEnergyAbsorber absorber, List<UUID> crystalsInRange) {
        for (final UUID crystal : subscribedCrystals.keySet()) {
            if (!crystalsInRange.contains(crystal)) {
                subscribedCrystals.remove(crystal, absorber);
            }
        }
        for (final UUID crystal : crystalsInRange) {
            subscribedCrystals.putIfAbsent(crystal, absorber);
        }
    }

    int countCrystals(MTEMagicalEnergyAbsorber absorber) {
        int count = 0;
        for (final MTEMagicalEnergyAbsorber subscriber : subscribedCrystals.values()) {
            if (subscriber == absorber) count++;
        }
        return count;
    }

    void release(MTEMagicalEnergyAbsorber absorber) {
        if (activeSiphon == absorber) activeSiphon = null;
        subscribedCrystals.values()
            .removeIf(subscriber -> subscriber == absorber);
    }

    public void clear() {
        activeSiphon = null;
        subscribedCrystals.clear();
    }

    MTEMagicalEnergyAbsorber getActiveSiphon() {
        return activeSiphon;
    }

    void setActiveSiphon(MTEMagicalEnergyAbsorber activeSiphon) {
        this.activeSiphon = activeSiphon;
    }
}
