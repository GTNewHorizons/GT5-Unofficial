package gregtech.api.pollution.effect;

import gregtech.api.pollution.PollutionType;

public abstract class PollutionEffect<T> {

    private final PollutionType type;
    private final Sampler<? super T> sampler;
    private final Response response;

    protected PollutionEffect(PollutionType type, Sampler<? super T> sampler, Response response) {
        this.type = type;
        this.sampler = sampler;
        this.response = response;
    }

    public final void run(T target) {
        applySample(target, sample(target));
    }

    public final double sample(T target) {
        return sampler.sample(type, target);
    }

    public final void applySample(T target, double sample) {
        if (Double.isNaN(sample)) return;
        double strength = response.at(sample);
        if (!Double.isFinite(strength)) return;
        apply(target, strength);
    }

    public final boolean sharesSampleWith(PollutionEffect<?> other) {
        return type == other.type && sampler == other.sampler;
    }

    protected abstract void apply(T target, double strength);

    public PollutionType getType() {
        return type;
    }
}
