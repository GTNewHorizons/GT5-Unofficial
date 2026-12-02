package gregtech.common.tileentities.machines.multi.intake;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.function.Consumer;

public enum IntakeFilterType {

    // Behavior
    None("", "", plant -> {}, false),
    Sulfurous("gt.item.filter.sulfurous", "gt.item.intake_plant_filter.sulfurous.sh.name", plant -> {}, false), // Nether
                                                                                                                // Air
    Chronic("gt.item.filter.chronic", "gt.item.intake_plant_filter.chronic.sh.name", plant -> {}, false), // Ender Air,
                                                                                                          // disabled
    Cosmic("gt.item.filter.cosmic", "gt.item.intake_plant_filter.cosmic.sh.name", plant -> {}, false), // T1 Space Air,
                                                                                                       // disabled
    Caustic("gt.item.filter.caustic", "gt.item.intake_plant_filter.caustic.sh.name", plant -> {}, false), // Toxic
                                                                                                          // Everglades
                                                                                                          // Air
    Freezing("gt.item.filter.freezing", "gt.item.intake_plant_filter.freezing.sh.name", plant -> {}, false), // Liquid
                                                                                                             // Air

    // Processing Upgrades
    Clean("gt.item.filter.clean", "gt.item.intake_plant_filter.clean.sh.name", plant -> {}, true), // EU Eff
    Scope("gt.item.filter.scope", "gt.item.intake_plant_filter.scope.sh.name", plant -> {}, true), // Parallels
    Breadth("gt.item.filter.breadth", "gt.item.intake_plant_filter.breadth.sh.name", plant -> {}, true), // Speed
    Causal("gt.item.filter.causal", "gt.item.intake_plant_filter.causal.sh.name", plant -> {}, true), // Massive
                                                                                                      // Production
                                                                                                      // Increase

    // Machine Upgrades
    Voltage("gt.item.filter.voltage", "gt.item.intake_plant_filter.voltage.sh.name", plant -> {}, false), // Multi-Amp

    ;

    IntakeFilterType(String tooltipKey, String itemKey, Consumer<MTEIntakePlant> modifier, boolean simple) {
        this.tooltipKey = tooltipKey;
        this.itemKey = itemKey;
        this.modifier = modifier;
        this.simple = simple;
    }

    final String tooltipKey; // lang key for tooltip
    final String itemKey; // lang key for Item name
    final Consumer<MTEIntakePlant> modifier; // what this Filter does to the Plant
    final boolean simple;

    public static String buildTooltip(IntakeFilterType filterType) {
        String base = translateToLocal("gt.item.filter.base");
        base += translateToLocalFormatted(
            filterType.simple ? "gt.item.filter.booster" : "gt.item.filter.behavior",
            translateToLocal(filterType.tooltipKey));
        return base;
    }

    public String getItemKey() {
        return this.itemKey;
    }
}
