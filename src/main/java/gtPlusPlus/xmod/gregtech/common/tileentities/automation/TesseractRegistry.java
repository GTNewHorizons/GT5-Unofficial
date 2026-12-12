package gtPlusPlus.xmod.gregtech.common.tileentities.automation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side registry. Only loaded generators are registered. */
public final class TesseractRegistry {

    private static final Map<UUID, Map<Integer, MTETesseractGenerator>> GENERATORS = new HashMap<>();

    private TesseractRegistry() {}

    static MTETesseractGenerator get(UUID owner, int frequency) {
        if (owner == null) return null;
        Map<Integer, MTETesseractGenerator> channels = GENERATORS.get(owner);
        if (channels == null) return null;
        MTETesseractGenerator generator = channels.get(frequency);
        if (generator != null && (!owner.equals(generator.ownerUuid) || frequency != generator.frequency
            || !generator.isValidTesseractGenerator(null, true))) {
            unregister(owner, frequency, generator);
            return null;
        }
        return generator;
    }

    static boolean register(UUID owner, int frequency, MTETesseractGenerator generator) {
        if (owner == null) return false;
        MTETesseractGenerator existing = get(owner, frequency);
        if (existing != null && existing != generator) return false;
        GENERATORS.computeIfAbsent(owner, key -> new HashMap<>())
            .put(frequency, generator);
        return true;
    }

    static void unregister(UUID owner, int frequency, MTETesseractGenerator generator) {
        Map<Integer, MTETesseractGenerator> channels = GENERATORS.get(owner);
        if (channels == null) return;
        channels.remove(frequency, generator);
        if (channels.isEmpty()) GENERATORS.remove(owner);
    }

    public static void clear() {
        GENERATORS.clear();
    }
}
