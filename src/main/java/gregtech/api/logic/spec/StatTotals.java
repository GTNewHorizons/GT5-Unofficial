package gregtech.api.logic.spec;

import java.util.LinkedHashMap;
import java.util.Map;

import gregtech.api.util.OverclockCalculator;

/**
 * {@code StatTotals} sums the contributions of the active behaviours of a spec by the operator of each stat.
 * {@code applyTo()} skips a stat without a contribution.
 */
public final class StatTotals {

    private final Map<Stat, Double> totals = new LinkedHashMap<>();

    public void add(Stat stat, double value) {
        totals.merge(stat, value, stat.combine()::applyAsDouble);
    }

    public double get(Stat stat) {
        return totals.getOrDefault(stat, stat.identity());
    }

    void applyTo(OverclockCalculator calculator) {
        totals.forEach(
            (stat, total) -> stat.apply()
                .accept(calculator, total));
    }
}
