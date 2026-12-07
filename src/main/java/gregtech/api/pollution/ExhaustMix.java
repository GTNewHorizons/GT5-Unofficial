package gregtech.api.pollution;

import java.util.function.ObjDoubleConsumer;

import javax.annotation.ParametersAreNonnullByDefault;

import com.gtnewhorizons.pvnrt.Gas;
import com.gtnewhorizons.pvnrt.Gases;

import gregtech.common.pollution.PollutionConfig;
import gregtech.common.pollution.pvnrt.PvnrtGasPollutionType;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMap;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;

@ParametersAreNonnullByDefault
public final class ExhaustMix {

    public static final ExhaustMix CARBON_DIOXIDE = builder().add(Gases.CARBON_DIOXIDE, 1)
        .build();

    private final Reference2DoubleOpenHashMap<Gas> shares;

    private ExhaustMix(Reference2DoubleOpenHashMap<Gas> shares) {
        this.shares = shares;
    }

    public static Builder builder() {
        return new Builder();
    }

    public void forEach(ObjDoubleConsumer<Gas> action) {
        for (Reference2DoubleMap.Entry<Gas> entry : shares.reference2DoubleEntrySet()) {
            action.accept(entry.getKey(), entry.getDoubleValue());
        }
    }

    private double getAirWeight() {
        double weight = 0;
        for (Reference2DoubleMap.Entry<Gas> entry : shares.reference2DoubleEntrySet()) {
            weight += entry.getDoubleValue() * airWeight(entry.getKey());
        }
        return weight;
    }

    public Exhaust toExhaust(double pollution) {
        if (pollution <= 0) return Exhaust.NONE;
        double airWeight = getAirWeight();
        double micromoles = pollution * PollutionConfig.pvnrtMicromolesPerPollution / (airWeight > 0 ? airWeight : 1);
        Exhaust.Builder builder = Exhaust.builder();
        forEach((gas, share) -> builder.add(gas, Math.round(micromoles * share)));
        return builder.build();
    }

    private static double airWeight(Gas gas) {
        for (ChunkPollutionType component : PollutionTypes.AIR.getComponents()) {
            if (component instanceof PvnrtGasPollutionType type && type.getGas() == gas) {
                return PollutionTypes.AIR.getWeight(component);
            }
        }
        return 0;
    }

    public static final class Builder {

        private final Reference2DoubleOpenHashMap<Gas> parts = new Reference2DoubleOpenHashMap<>();

        private Builder() {}

        public Builder add(Gas gas, double part) {
            if (part > 0) parts.addTo(gas, part);
            return this;
        }

        public ExhaustMix build() {
            double total = 0;
            for (double part : parts.values()) total += part;
            if (total <= 0) throw new IllegalStateException("An exhaust mix needs at least one gas");
            Reference2DoubleOpenHashMap<Gas> shares = new Reference2DoubleOpenHashMap<>();
            for (Reference2DoubleMap.Entry<Gas> entry : parts.reference2DoubleEntrySet()) {
                shares.put(entry.getKey(), entry.getDoubleValue() / total);
            }
            return new ExhaustMix(shares);
        }
    }
}
