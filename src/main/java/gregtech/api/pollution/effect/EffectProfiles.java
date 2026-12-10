package gregtech.api.pollution.effect;

import gregtech.api.pollution.PollutionTypes;

public final class EffectProfiles {

    public static final EffectProfile MAINTENANCE = EffectProfile.builder()
        .stat(PollutionTypes.AIR, MachineStats.MAINTENANCE, Response.points(100, 1, 1_000, 3, 5_000, 10))
        .build();

    private EffectProfiles() {}
}
