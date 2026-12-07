package gregtech.api.pollution;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.gtnewhorizons.pvnrt.Gases;

import gregtech.common.pollution.pvnrt.PvnrtAirPollutionType;
import gregtech.common.pollution.pvnrt.PvnrtGasPollutionType;
import gregtech.common.pollution.pvnrt.PvnrtHeatPollutionType;

public final class PollutionTypes {

    private static final Map<String, PollutionType> TYPES = new LinkedHashMap<>();
    private static final Collection<PollutionType> ALL = Collections.unmodifiableCollection(TYPES.values());
    private static final List<PollutionType> LEAVES = new ArrayList<>();
    private static final List<PollutionType> LEAVES_VIEW = Collections.unmodifiableList(LEAVES);

    public static final ChunkPollutionType CO2 = PvnrtGasPollutionType.create("co2", Gases.CARBON_DIOXIDE);

    public static final ChunkPollutionType SO2 = PvnrtGasPollutionType.create("so2", Gases.SULFUR_DIOXIDE);

    public static final ChunkPollutionType CO = PvnrtGasPollutionType.create("co", Gases.CARBON_MONOXIDE);

    public static final CompositePollutionType AIR = register(PvnrtAirPollutionType.create("air", CO2, SO2, CO));

    public static final EmittingPollutionType HEAT = register(PvnrtHeatPollutionType.create("heat"));

    private PollutionTypes() {}

    public static <T extends PollutionType> T register(T type) {
        if (TYPES.putIfAbsent(type.getId(), type) != null) {
            throw new IllegalArgumentException("Duplicate pollution type: " + type.getId());
        }
        if (type instanceof CompositePollutionType composite) {
            LEAVES.addAll(composite.getComponents());
        } else {
            LEAVES.add(type);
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

    public static List<PollutionType> leaves() {
        return LEAVES_VIEW;
    }
}
