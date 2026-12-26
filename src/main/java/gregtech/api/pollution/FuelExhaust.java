package gregtech.api.pollution;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.gtnewhorizons.pvnrt.Gases;

@ParametersAreNonnullByDefault
public enum FuelExhaust {

    WOOD(mix(60, 35, 5)),
    CHARCOAL(mix(75, 22, 3)),
    COAL(mix(80, 10, 10)),
    COKE(mix(85, 13, 2)),
    COKE_OVEN(ExhaustMix.COKE_OVEN),
    LAVA(mix(50, 0, 50)),
    OIL(mix(85, 5, 10)),
    GAS(mix(95, 5, 0)),
    HYDROGEN(null),
    EXPLOSION(mix(50, 40, 10)),
    GENERIC(ExhaustMix.CARBON_DIOXIDE);

    /** Null if the fuel burns without any pollution. */
    @Nullable
    private final ExhaustMix mix;

    FuelExhaust(@Nullable ExhaustMix mix) {
        this.mix = mix;
    }

    public Exhaust toExhaust(double pollution) {
        return mix == null ? Exhaust.NONE : mix.toExhaust(pollution);
    }

    private static ExhaustMix mix(double carbonDioxide, double carbonMonoxide, double sulfurDioxide) {
        return ExhaustMix.builder()
            .add(Gases.CARBON_DIOXIDE, carbonDioxide)
            .add(Gases.CARBON_MONOXIDE, carbonMonoxide)
            .add(Gases.SULFUR_DIOXIDE, sulfurDioxide)
            .build();
    }
}
