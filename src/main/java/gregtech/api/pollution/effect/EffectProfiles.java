package gregtech.api.pollution.effect;

import gregtech.api.pollution.PollutionTypes;

public final class EffectProfiles {

    public static final EffectProfile MAINTENANCE = EffectProfile.builder()
        .stat(PollutionTypes.AIR, MachineStats.MAINTENANCE, Response.points(100_000, 1, 1_000_000, 3, 5_000_000, 10))
        .build();

    private EffectProfiles() {}
}
