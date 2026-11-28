package gregtech.api.pollution;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

public final class PollutionTypes {

    private static final Map<String, PollutionType> TYPES = new LinkedHashMap<>();
    private static final Collection<PollutionType> ALL = Collections.unmodifiableCollection(TYPES.values());

    private static final String LEGACY_AIR_SAVE_ID = "Pollution";
    private static final double AIR_DECAY_PER_CYCLE = 0.0055;
    private static final int HEAT_MAX_RADIUS = 64;

    // TODO: legacy chunk based air, replace with a block based implementation
    public static final LegacyChunkPollutionType AIR = register(
        new LegacyChunkPollutionType("air", LEGACY_AIR_SAVE_ID, AIR_DECAY_PER_CYCLE));

    public static final FieldPollutionType HEAT = register(new FieldPollutionType("heat", HEAT_MAX_RADIUS));

    private PollutionTypes() {}

    public static <T extends PollutionType> T register(T type) {
        if (TYPES.putIfAbsent(type.getId(), type) != null) {
            throw new IllegalArgumentException("Duplicate pollution type: " + type.getId());
        }
        return type;
    }

    @Nullable
    public static PollutionType get(String id) {
        return TYPES.get(id);
    }

    public static Collection<PollutionType> all() {
        return ALL;
    }
}
