package gregtech.api.logic.spec;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;
import java.util.function.ObjDoubleConsumer;

import net.minecraft.util.StatCollector;

import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.tooltip.TooltipHelper;

/**
 * Behaviours add to a stat, and {@code apply} sets the total on the calculator. {@code combine} joins two
 * contributions, and {@code formatValue} formats a contribution for the tooltip line {@code gt.spec.stat.<id>}.
 * {@code shownValue} maps a contribution to the number of the tooltip line, and maps that number back to the
 * contribution. An addon makes a new stat with a new instance.
 */
public record Stat(String id, double identity, DoubleBinaryOperator combine,
    ObjDoubleConsumer<OverclockCalculator> apply, DoubleFunction<String> formatValue, DoubleUnaryOperator shownValue) {

    public static final Stat PARALLELS = new Stat(
        "parallels",
        0,
        Double::sum,
        (calculator, total) -> calculator.setParallel((int) total),
        parallels -> TooltipHelper.coloredText(
            parallels >= Integer.MAX_VALUE ? StatCollector.translateToLocal("gt.spec.unlimited")
                : formatNumber(parallels),
            TooltipHelper.PARALLEL_COLOR),
        parallels -> parallels);
    /** The total is a product of duration factors. {@code speed(5)} adds the factor 0.2, and the line reads 500%. */
    public static final Stat DURATION = new Stat(
        "duration",
        1,
        (first, second) -> first * second,
        OverclockCalculator::setDurationModifier,
        factor -> TooltipHelper.coloredText(formatPercent(1 / factor), TooltipHelper.SPEED_COLOR),
        factor -> 1 / factor);
    public static final Stat EU_USAGE = new Stat(
        "eu_usage",
        1,
        (first, second) -> first * second,
        OverclockCalculator::setEUtDiscount,
        factor -> TooltipHelper.coloredText(formatPercent(factor), TooltipHelper.EU_USAGE_COLOR),
        factor -> factor);
    public static final Stat HEAT = new Stat(
        "heat",
        0,
        Double::sum,
        (calculator, total) -> calculator.setMachineHeat((int) total),
        heat -> TooltipHelper.coloredText(formatNumber(heat) + "K", TooltipHelper.HEAT_COLOR),
        heat -> heat);

    String describe(double value) {
        return StatCollector.translateToLocalFormatted("gt.spec.stat." + id, formatValue.apply(value));
    }

    private static String formatPercent(double factor) {
        return StatCollector
            .translateToLocalFormatted("gt.spec.percent", formatNumber(Math.round(10_000 * factor) / 100.0));
    }

    String describeShown(double shown) {
        return describe(shownValue.applyAsDouble(shown));
    }

    String describeShownRange(double minShown, double maxShown) {
        return StatCollector.translateToLocalFormatted(
            "gt.spec.stat." + id,
            StatCollector.translateToLocalFormatted(
                "gt.spec.range",
                formatValue.apply(shownValue.applyAsDouble(minShown)),
                formatValue.apply(shownValue.applyAsDouble(maxShown))));
    }
}
