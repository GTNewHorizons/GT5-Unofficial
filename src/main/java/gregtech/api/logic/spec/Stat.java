package gregtech.api.logic.spec;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleFunction;
import java.util.function.ObjDoubleConsumer;

import net.minecraft.util.StatCollector;

import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.tooltip.TooltipHelper;

/**
 * Behaviours add to a stat, and {@code apply} sets the total on the calculator. {@code combine} joins two
 * contributions, and {@code formatValue} formats a contribution for the tooltip line {@code gt.spec.stat.<id>}. An
 * addon makes a new stat with a new instance.
 */
public record Stat(String id, double identity, DoubleBinaryOperator combine,
    ObjDoubleConsumer<OverclockCalculator> apply, DoubleFunction<String> formatValue) {

    public static final Stat PARALLELS = new Stat(
        "parallels",
        0,
        Double::sum,
        (calculator, total) -> calculator.setParallel((int) total),
        parallels -> TooltipHelper.coloredText(
            parallels >= Integer.MAX_VALUE ? StatCollector.translateToLocal("gt.spec.unlimited")
                : formatNumber(parallels),
            TooltipHelper.PARALLEL_COLOR));
    public static final Stat SPEED = new Stat(
        "speed",
        1,
        (first, second) -> first * second,
        (calculator, speed) -> calculator.setDurationModifier(calculator.getDurationModifier() / speed),
        speed -> TooltipHelper.coloredText(formatPercent(speed), TooltipHelper.SPEED_COLOR));
    public static final Stat DURATION = new Stat(
        "duration",
        1,
        (first, second) -> first * second,
        (calculator, factor) -> calculator.setDurationModifier(calculator.getDurationModifier() * factor),
        factor -> TooltipHelper.coloredText(formatPercent(factor), TooltipHelper.SPEED_COLOR));
    public static final Stat EU_USAGE = new Stat(
        "eu_usage",
        1,
        (first, second) -> first * second,
        OverclockCalculator::setEUtDiscount,
        factor -> TooltipHelper.coloredText(formatPercent(factor), TooltipHelper.EU_USAGE_COLOR));
    public static final Stat HEAT = new Stat(
        "heat",
        0,
        Double::sum,
        (calculator, total) -> calculator.setMachineHeat((int) total),
        heat -> TooltipHelper.coloredText(formatNumber(heat) + "K", TooltipHelper.HEAT_COLOR));
    /** The total is the number of perfect overclocks before the regular overclocks of a recipe. */
    public static final Stat PERFECT_OVERCLOCKS = new Stat(
        "perfect_overclocks",
        0,
        Double::sum,
        (calculator, count) -> calculator.setHeatOC(true)
            .setHeatDiscount(false)
            .setRecipeHeat(0)
            .setMachineHeat((int) Math.round(count * OverclockCalculator.HEAT_OVERCLOCK_THRESHOLD)),
        count -> TooltipHelper.coloredText(formatNumber(count), TooltipHelper.PERFECT_OVERCLOCK_COLOR));

    String describe(double value) {
        return StatCollector.translateToLocalFormatted("gt.spec.stat." + id, formatValue.apply(value));
    }

    public static String formatPercent(double factor) {
        return StatCollector
            .translateToLocalFormatted("gt.spec.percent", formatNumber(Math.round(10_000 * factor) / 100.0));
    }

    String describeRange(double min, double max) {
        return StatCollector.translateToLocalFormatted(
            "gt.spec.stat." + id,
            StatCollector.translateToLocalFormatted("gt.spec.range", formatValue.apply(min), formatValue.apply(max)));
    }
}
