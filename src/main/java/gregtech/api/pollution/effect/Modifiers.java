package gregtech.api.pollution.effect;

import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.Reference2DoubleLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMap;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMaps;

public final class Modifiers {

    public static final Modifiers NONE = new Modifiers(Reference2DoubleMaps.emptyMap());

    /** Multipliers this close to 1 are dropped, so a trace of pollution can't shift a rounded recipe duration. */
    private static final double NEUTRAL_MARGIN = 0.005;

    private final Reference2DoubleMap<Stat> multipliers;

    private Modifiers(Reference2DoubleMap<Stat> multipliers) {
        this.multipliers = multipliers;
    }

    public double get(Stat stat) {
        return multipliers.getOrDefault(stat, 1);
    }

    public boolean isNone() {
        return multipliers.isEmpty();
    }

    public Reference2DoubleMap<Stat> asMap() {
        return multipliers;
    }

    public Modifiers without(Stat stat) {
        if (!multipliers.containsKey(stat)) return this;
        Builder builder = new Builder();
        for (Reference2DoubleMap.Entry<Stat> entry : multipliers.reference2DoubleEntrySet()) {
            if (entry.getKey() != stat) builder.multiply(entry.getKey(), entry.getDoubleValue());
        }
        return builder.build();
    }

    public static final class Builder {

        private final Reference2DoubleLinkedOpenHashMap<Stat> multipliers = new Reference2DoubleLinkedOpenHashMap<>();

        public Builder multiply(Stat stat, double multiplier) {
            multipliers.put(stat, multipliers.getOrDefault(stat, 1) * multiplier);
            return this;
        }

        public Modifiers build() {
            ObjectIterator<Reference2DoubleMap.Entry<Stat>> entries = multipliers.reference2DoubleEntrySet()
                .iterator();
            while (entries.hasNext()) {
                double multiplier = entries.next()
                    .getDoubleValue();
                if (Math.abs(multiplier - 1) < NEUTRAL_MARGIN) entries.remove();
            }
            return multipliers.isEmpty() ? NONE : new Modifiers(Reference2DoubleMaps.unmodifiable(multipliers));
        }
    }
}
