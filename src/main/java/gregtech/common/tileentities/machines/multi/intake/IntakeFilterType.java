package gregtech.common.tileentities.machines.multi.intake;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.function.Consumer;

public enum IntakeFilterType {

    None("", "", plant -> {}, false),

    // Behavior
    Freezing("gt.item.filter.freezing", "gt.item.intake_plant_filter.freezing.sh.name",
        plant -> { plant.cryoFilter = true; }, false),
    Noble("gt.item.filter.noble", "gt.item.intake_plant_filter.noble.sh.name", plant -> { plant.nobleFilter = true; },
        false),
    // Processing Upgrades
    Clean("gt.item.filter.clean", "gt.item.intake_plant_filter.clean.sh.name", plant -> { plant.euEfficiency *= 0.5; },
        true), // EU Eff
    Scope("gt.item.filter.scope", "gt.item.intake_plant_filter.scope.sh.name", plant -> {
        plant.speed *= 2;
        plant.euEfficiency *= 1.4;
    }, true), // Parallels
    Breadth("gt.item.filter.breadth", "gt.item.intake_plant_filter.breadth.sh.name", plant -> { plant.parallels *= 4; },
        true), // Speed
    Causal("gt.item.filter.causal", "gt.item.intake_plant_filter.causal.sh.name", plant -> {
        if (plant.hasCausal) return;
        plant.hasCausal = true;
        plant.parallels *= 256;
        plant.speed *= 16;
        plant.euEfficiency *= 0.8;
    }, true),

    // Machine Upgrades
    Voltage("gt.item.filter.voltage", "gt.item.intake_plant_filter.voltage.sh.name",
        plant -> { plant.multiAmpFilter = true; }, false), // Multi-Amp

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
