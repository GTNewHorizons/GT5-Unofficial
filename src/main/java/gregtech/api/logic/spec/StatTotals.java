package gregtech.api.logic.spec;

import java.util.LinkedHashMap;
import java.util.Map;

/** Combines the values that the active behaviours add to each stat. */
public final class StatTotals<C> {

    private final Map<Stat<C>, Double> totals = new LinkedHashMap<>();

    public void add(Stat<C> stat, double value) {
        totals.merge(stat, value, stat.combine()::applyAsDouble);
    }

    public double get(Stat<?> stat) {
        return totals.getOrDefault(stat, stat.identity());
    }

    void applyTo(C calculator) {
        totals.forEach(
            (stat, total) -> stat.apply()
                .accept(calculator, total));
    }
}
