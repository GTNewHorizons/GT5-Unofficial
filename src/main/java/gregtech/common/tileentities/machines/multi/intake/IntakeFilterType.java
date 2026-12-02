package gregtech.common.tileentities.machines.multi.intake;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.function.Consumer;

public enum IntakeFilterType {

    // Behavior
    Sulfurous("gt.item.filter.sulfurous", plant -> {}, false), // Nether Air
    Chronic("gt.item.filter.chronic", plant -> {}, false), // Ender Air, disabled
    Cosmic("gt.item.filter.cosmic", plant -> {}, false), // T1 Space Air, disabled
    Caustic("gt.item.filter.caustic", plant -> {}, false), // Toxic Everglades Air
    Freezing("gt.item.filter.freezing", plant -> {}, false), // Liquid Air

    // Processing Upgrades
    Clean("gt.item.filter.clean", plant -> {}, true), // EU Eff
    Scope("gt.item.filter.scope", plant -> {}, true), // Parallels
    Breadth("gt.item.filter.breadth", plant -> {}, true), // Speed
    Causal("gt.item.filter.causal", plant -> {}, true), // Massive Production Increase

    // Machine Upgrades
    Voltage("gt.item.filter.voltage", plant -> {}, false), // Multi-Amp

    ;

    IntakeFilterType(String key, Consumer<MTEIntakePlant> modifier, boolean simple) {
        this.key = key;
        this.modifier = modifier;
        this.simple = simple;
    }

    final String key; // lang key for tooltip
    final Consumer<MTEIntakePlant> modifier; // what this Filter does to the Plant
    final boolean simple;

    public static String buildTooltip(IntakeFilterType filterType) {
        String base = translateToLocal("gt.item.filter.base");
        base += translateToLocalFormatted(
            filterType.simple ? "gt.item.filter.booster" : "gt.item.filter.behavior",
            translateToLocal(filterType.key));
        return base;
    }
}
