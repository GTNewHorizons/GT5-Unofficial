package gregtech.api.pollution.effect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.world.World;

import gregtech.api.pollution.PollutionType;

public final class EffectProfile {

    public static final EffectProfile EMPTY = builder().build();

    private final List<StatEffect> effects;
    private final int[] sampleSlots;
    private final int sampleCount;

    private EffectProfile(List<StatEffect> effects) {
        this.effects = effects;
        this.sampleSlots = new int[effects.size()];
        int count = 0;
        for (int i = 0; i < effects.size(); i++) {
            sampleSlots[i] = count;
            for (int j = 0; j < i; j++) {
                if (effects.get(j)
                    .sharesSampleWith(effects.get(i))) {
                    sampleSlots[i] = sampleSlots[j];
                    break;
                }
            }
            if (sampleSlots[i] == count) count++;
        }
        this.sampleCount = count;
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<StatEffect> getEffects() {
        return effects;
    }

    public boolean isEmpty() {
        return effects.isEmpty();
    }

    public Modifiers evaluate(World world, int x, int y, int z) {
        if (effects.isEmpty() || world.isRemote) return Modifiers.NONE;
        StatEffect.Target target = new StatEffect.Target(world, x, y, z);
        double[] samples = new double[sampleCount];
        int sampled = 0;
        for (int i = 0; i < effects.size(); i++) {
            StatEffect effect = effects.get(i);
            int slot = sampleSlots[i];
            if (slot == sampled) samples[sampled++] = effect.sample(target);
            effect.applySample(target, samples[slot]);
        }
        return target.build();
    }

    public static final class Builder {

        private final List<StatEffect> effects = new ArrayList<>();

        private Builder() {}

        public Builder include(EffectProfile profile) {
            effects.addAll(profile.effects);
            return this;
        }

        public Builder stat(PollutionType type, Stat stat, Response response) {
            return stat(type, Sampler.POINT, stat, response);
        }

        public Builder stat(PollutionType type, Sampler<? super StatEffect.Target> sampler, Stat stat,
            Response response) {
            effects.add(new StatEffect(type, sampler, stat, response));
            return this;
        }

        public EffectProfile build() {
            return new EffectProfile(Collections.unmodifiableList(new ArrayList<>(effects)));
        }
    }
}
