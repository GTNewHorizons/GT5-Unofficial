package gregtech.api.pollution.effect;

import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;

public final class MachineStat extends Stat {

    private final RecipeApplier applier;

    private MachineStat(String id, boolean higherIsBetter, RecipeApplier applier) {
        super(id, higherIsBetter);
        this.applier = applier;
    }

    public static MachineStat higherIsBetter(String id, RecipeApplier applier) {
        return new MachineStat(id, true, applier);
    }

    public static MachineStat lowerIsBetter(String id, RecipeApplier applier) {
        return new MachineStat(id, false, applier);
    }

    public void apply(ParallelHelper helper, OverclockCalculator calculator, double multiplier) {
        applier.apply(helper, calculator, multiplier);
    }

    @FunctionalInterface
    public interface RecipeApplier {

        void apply(ParallelHelper helper, OverclockCalculator calculator, double multiplier);
    }
}
