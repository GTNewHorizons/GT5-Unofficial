package gregtech.api.pollution.effect;

public final class MachineStats {

    private static final double MIN_SPEED = 0.01;
    private static final double MIN_ENERGY = 0.01;

    public static final MachineStat SPEED = MachineStat.higherIsBetter(
        "speed",
        (helper, calculator, multiplier) -> calculator
            .setDurationModifier(calculator.getDurationModifier() / Math.max(MIN_SPEED, multiplier)));

    public static final MachineStat ENERGY = MachineStat.lowerIsBetter(
        "energy",
        (helper, calculator, multiplier) -> calculator
            .setConsumptionModifier(calculator.getConsumptionModifier() * Math.max(MIN_ENERGY, multiplier)));

    public static final Stat MAINTENANCE = Stat.lowerIsBetter("maintenance");

    private MachineStats() {}
}
