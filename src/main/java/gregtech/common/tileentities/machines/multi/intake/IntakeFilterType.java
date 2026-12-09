package gregtech.common.tileentities.machines.multi.intake;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.function.Consumer;

public enum IntakeFilterType {

    None("", "", plant -> {}, false, false),

    // Behavior
    Freezing("gt.item.filter.freezing", "gt.item.intake_plant_filter.freezing.sh.name",
        plant -> {  }, false, true),
    Noble("gt.item.filter.noble", "gt.item.intake_plant_filter.noble.sh.name", plant -> {  },
        false, true),
    // Processing Upgrades
    Clean("gt.item.filter.clean", "gt.item.intake_plant_filter.clean.sh.name", plant -> { plant.euEfficiency *= 0.5; },
        true, false), // EU Eff
    Scope("gt.item.filter.scope", "gt.item.intake_plant_filter.scope.sh.name", plant -> {
        plant.speed *= 2;
        plant.euEfficiency *= 1.4;
    }, true, false), // Parallels
    Breadth("gt.item.filter.breadth", "gt.item.intake_plant_filter.breadth.sh.name", plant -> { plant.parallels *= 4; },
        true, false), // Speed
    Causal("gt.item.filter.causal", "gt.item.intake_plant_filter.causal.sh.name", plant -> {
        if (plant.hasCausal) return;
        plant.hasCausal = true;
        plant.parallels *= 64;
        plant.speed *= 4;
        plant.euEfficiency *= 0.8;
    }, true, false),

    // Machine Upgrades
    Voltage("gt.item.filter.voltage", "gt.item.intake_plant_filter.voltage.sh.name",
        plant -> { plant.multiAmpFilter = true; }, false, false), // Multi-Amp

    ;

    IntakeFilterType(String tooltipKey, String itemKey, Consumer<MTEIntakePlant> modifier, boolean simple, boolean modifiesOutput) {
        this.tooltipKey = tooltipKey;
        this.itemKey = itemKey;
        this.modifier = modifier;
        this.simple = simple;
        this.modifiesOutput = modifiesOutput;
    }

    final String tooltipKey; // lang key for tooltip
    final String itemKey; // lang key for Item name
    final Consumer<MTEIntakePlant> modifier; // what this Filter does to the Plant
    final boolean simple;
    final boolean modifiesOutput;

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
