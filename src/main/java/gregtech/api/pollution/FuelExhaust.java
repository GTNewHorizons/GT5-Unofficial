package gregtech.api.pollution;

import javax.annotation.ParametersAreNonnullByDefault;

import com.gtnewhorizons.pvnrt.Gases;

@ParametersAreNonnullByDefault
public enum FuelExhaust {

    WOOD(1.5, mix(60, 35, 5)),
    CHARCOAL(1.2, mix(75, 22, 3)),
    COAL(1, mix(80, 10, 10)),
    COKE(0.6, mix(85, 13, 2)),
    COKE_OVEN(1, mix(50, 40, 10)),
    LAVA(1, mix(50, 0, 50)),
    OIL(1, mix(85, 5, 10)),
    GAS(1, mix(95, 5, 0)),
    HYDROGEN(0, ExhaustMix.CARBON_DIOXIDE),
    EXPLOSION(1, mix(50, 40, 10)),
    GENERIC(1, ExhaustMix.CARBON_DIOXIDE);

    private final double factor;
    private final ExhaustMix mix;

    FuelExhaust(double factor, ExhaustMix mix) {
        this.factor = factor;
        this.mix = mix;
    }

    public double getFactor() {
        return factor;
    }

    public ExhaustMix getMix() {
        return mix;
    }

    public Exhaust toExhaust(double pollution) {
        return mix.toExhaust(pollution * factor);
    }

    private static ExhaustMix mix(double carbonDioxide, double carbonMonoxide, double sulfurDioxide) {
        return ExhaustMix.builder()
            .add(Gases.CARBON_DIOXIDE, carbonDioxide)
            .add(Gases.CARBON_MONOXIDE, carbonMonoxide)
            .add(Gases.SULFUR_DIOXIDE, sulfurDioxide)
            .build();
    }
}
