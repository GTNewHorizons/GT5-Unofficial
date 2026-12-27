package tectech.voidcraft.gui;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;

import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;

import tectech.voidcraft.item.ItemVoidcraft;
import tectech.voidcraft.item.VoidcraftTierText;
import tectech.voidcraft.machine.AssemblerReadout;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftCoverComponent;
import tectech.voidcraft.ship.VoidcraftEngineType;
import tectech.voidcraft.ship.VoidcraftFuel;
import tectech.voidcraft.ship.VoidcraftStatBreakdown;
import tectech.voidcraft.ship.VoidcraftStatBreakdown.Part;
import tectech.voidcraft.ship.VoidcraftStatBreakdown.Stat;
import tectech.voidcraft.ship.VoidcraftStats;

/**
 * What the assembler controller screen shows for one readout: the status lines, the stat rows (each with its
 * source breakdown for the tooltip) and the problem lines. Built once per readout on the client — the stats are
 * computed from the synced build, so they match what the digitized item will carry.
 */
final class AssemblerScreenView {

    static final int C_LABEL = 0xFF9DB0C8;
    static final int C_VALUE = 0xFFF0F4FA;
    static final int C_OK = 0xFF7CF29A;
    static final int C_ERROR = 0xFFFF7070;
    static final int C_WARN = 0xFFFFD166;
    static final int C_INFO = 0xFF6FE3FF;
    static final int C_MUTED = 0xFF8A93A3;

    private static final String KEY = "tt.voidcraft.gui.assembler.";
    private static final String PROBLEM_KEY = "GT5U.gui.text.recipe_result.";

    /** One stat row: its label, value and the tooltip that breaks it down. */
    static final class StatRow {

        final String label;
        final String value;
        final int color;
        final List<String> tooltip;

        StatRow(String label, String value, int color, List<String> tooltip) {
            this.label = label;
            this.value = value;
            this.color = color;
            this.tooltip = tooltip;
        }
    }

    /** One problem or warning line. */
    static final class Line {

        final String text;
        final int color;

        Line(String text, int color) {
            this.text = text;
            this.color = color;
        }
    }

    final AssemblerReadout readout;
    final String status;
    final int statusColor;
    final String summary;
    final String cost;
    final List<StatRow> stats;
    final List<Line> problems;

    private AssemblerScreenView(AssemblerReadout readout, String status, int statusColor, String summary, String cost,
        List<StatRow> stats, List<Line> problems) {
        this.readout = readout;
        this.status = status;
        this.statusColor = statusColor;
        this.summary = summary;
        this.cost = cost;
        this.stats = stats;
        this.problems = problems;
    }

    /** True when the hologram should show the build in the problem tint. */
    boolean hasProblems() {
        return !readout.errors()
            .isEmpty();
    }

    static AssemblerScreenView of(AssemblerReadout readout) {
        VoidcraftBlueprint build = readout.build();
        String kind = translateToLocal(KEY + (readout.base ? "kind.base" : "kind.ship"));
        String summary = build == null ? kind
            : translateToLocalFormatted(KEY + "summary", kind, build.componentCount());
        String cost = build == null ? ""
            : translateToLocalFormatted(
                KEY + "cost",
                NumberFormatUtil.formatNumber(readout.digitizeTicks / 20L),
                NumberFormatUtil.formatNumber(readout.digitizeEU));

        List<Line> problems = new ArrayList<>();
        for (AssemblerReadout.Problem problem : readout.errors()) {
            problems.add(new Line("- " + problemText(problem), C_ERROR));
        }
        for (AssemblerReadout.Problem problem : readout.warnings()) {
            problems.add(new Line("- " + problemText(problem), C_WARN));
        }
        if (readout.status == AssemblerReadout.Status.READY) {
            problems.add(new Line(translateToLocal(KEY + "ready_hint"), C_OK));
        }

        return new AssemblerScreenView(
            readout,
            statusText(readout),
            statusColor(readout.status),
            summary,
            cost,
            build == null ? Collections.emptyList() : statRows(build, readout.base),
            problems);
    }

    private static String statusText(AssemblerReadout readout) {
        switch (readout.status) {
            case UNFORMED:
                return translateToLocal(KEY + "status.unformed");
            case EMPTY:
                return translateToLocal(KEY + "status.empty");
            case INVALID:
                return translateToLocalFormatted(
                    KEY + "status.invalid",
                    readout.errors()
                        .size());
            case DIGITIZING:
                return translateToLocal(KEY + "status.digitizing");
            case READY:
            default:
                return translateToLocal(KEY + "status.ready");
        }
    }

    private static int statusColor(AssemblerReadout.Status status) {
        switch (status) {
            case UNFORMED:
            case INVALID:
                return C_ERROR;
            case EMPTY:
                return C_MUTED;
            case DIGITIZING:
                return C_INFO;
            case READY:
            default:
                return C_OK;
        }
    }

    /** The plain text of a problem key (its lang entry without the colour codes). */
    static String problemText(AssemblerReadout.Problem problem) {
        String key = PROBLEM_KEY + problem.key;
        String text = translateToLocalFormatted(key, (Object[]) problem.args());
        return EnumChatFormatting.getTextWithoutFormattingCodes(text);
    }

    // region stat rows

    private static List<StatRow> statRows(VoidcraftBlueprint build, boolean base) {
        VoidcraftStatBreakdown bd = new VoidcraftStatBreakdown();
        VoidcraftStats stats = build.computeStats(bd);
        VoidcraftEngineType family = VoidcraftEngineType.byId(stats.engineType);
        List<StatRow> rows = new ArrayList<>();

        rows.add(row(bd, Stat.MASS, "mass", stats.mass, null));
        if (!base) {
            rows.add(row(bd, Stat.THRUST, "thrust", stats.thrust, null));
            rows.add(speedRow(stats, family));
        }
        rows.add(
            row(
                bd,
                Stat.INTEGRITY,
                "integrity",
                stats.integrity,
                stats.integrity <= 0 ? C_ERROR : C_VALUE,
                translateToLocal(KEY + (base ? "hint.integrity_base" : "hint.integrity"))));
        if (!base && stats.thrusterCount > 0) {
            rows.add(engineRow(stats, family));
        }
        if (stats.fuelCapacity > 0) {
            Fluid fuel = family.requiresFuel() ? VoidcraftFuel.engineFuel(family) : null;
            rows.add(
                row(
                    bd,
                    Stat.FUEL_CAPACITY,
                    "fuel",
                    stats.fuelCapacity,
                    C_VALUE,
                    fuel == null ? translateToLocal(KEY + "hint.fuel_unused")
                        : translateToLocalFormatted(KEY + "hint.fuel", fuel.getLocalizedName())));
        }
        for (Map.Entry<VoidcraftCoverComponent, Long> fee : build.reactorLaunchFuel()
            .entrySet()) {
            Fluid fluid = VoidcraftFuel.reactorLaunchFluid(fee.getKey());
            String fluidName = fluid == null ? "?" : fluid.getLocalizedName();
            List<String> tip = new ArrayList<>();
            tip.add(EnumChatFormatting.WHITE + translateToLocal(KEY + "stat.launch_fuel"));
            tip.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    KEY + "hint.launch_fuel",
                    build.countCover(fee.getKey()),
                    fee.getKey()
                        .getDisplayName(),
                    NumberFormatUtil.formatNumber(fee.getValue()),
                    fluidName));
            rows.add(
                new StatRow(
                    translateToLocal(KEY + "stat.launch_fuel"),
                    NumberFormatUtil.formatNumber(fee.getValue()) + " mB",
                    C_VALUE,
                    tip));
        }
        addIfAny(rows, bd, Stat.CARGO, "cargo", stats.cargoSlots);
        addIfAny(rows, bd, Stat.MINING, "mining", stats.miningPower);
        addIfAny(rows, bd, Stat.SCAN, "scan", stats.scanPower);
        addIfAny(rows, bd, Stat.CONSTRUCTION, "construction", stats.constructionPower);
        addIfAny(rows, bd, Stat.STARLIFTER, "starlifter", stats.starlifterPower);
        addIfAny(rows, bd, Stat.LOGISTICS, "logistics", stats.logisticsPower);
        addIfAny(rows, bd, Stat.REPAIR, "repair", bd.total(Stat.REPAIR));
        addIfAny(rows, bd, Stat.ENERGY_BUFFER, "buffer", stats.energyBuffer);
        addIfAny(rows, bd, Stat.ENERGY_DRAW, "draw", stats.energyDraw);
        addIfAny(rows, bd, Stat.ENERGY_GEN, "gen", stats.energyGen);
        addIfAny(rows, bd, Stat.STARLIGHT_GEN, "gen_starlight", stats.starlightGen);
        addIfAny(rows, bd, Stat.DYSON_GEN, "gen_dyson", stats.dysonGen);
        addIfAny(rows, bd, Stat.REMNANT_GEN, "gen_remnant", stats.remnantGen);
        if (stats.frameTier > 0) {
            List<String> tip = new ArrayList<>();
            tip.add(EnumChatFormatting.WHITE + translateToLocal(KEY + "stat.frame_tier"));
            tip.add(EnumChatFormatting.GRAY + translateToLocal(KEY + "hint.frame_tier"));
            rows.add(
                new StatRow(
                    translateToLocal(KEY + "stat.frame_tier"),
                    EnumChatFormatting.getTextWithoutFormattingCodes(VoidcraftTierText.label(stats.frameTier)),
                    C_VALUE,
                    tip));
        }
        return rows;
    }

    private static void addIfAny(List<StatRow> rows, VoidcraftStatBreakdown bd, Stat stat, String name, long value) {
        if (value != 0) {
            rows.add(row(bd, stat, name, value, null));
        }
    }

    private static StatRow row(VoidcraftStatBreakdown bd, Stat stat, String name, long value, String hint) {
        return row(bd, stat, name, value, C_VALUE, hint);
    }

    /** A summed stat: its total, then every source's share (largest first), then what the build is missing. */
    private static StatRow row(VoidcraftStatBreakdown bd, Stat stat, String name, long value, int color, String hint) {
        String label = translateToLocal(KEY + "stat." + name);
        List<String> tip = new ArrayList<>();
        tip.add(EnumChatFormatting.WHITE + label + ": " + NumberFormatUtil.formatNumber(value));
        if (hint != null) {
            tip.add(EnumChatFormatting.GRAY + hint);
        }
        Map<String, Part> parts = bd.parts(stat);
        if (!parts.isEmpty()) {
            tip.add(EnumChatFormatting.DARK_AQUA + translateToLocal(KEY + "tip.sources"));
            appendParts(tip, parts, EnumChatFormatting.AQUA);
        }
        Map<String, Part> notes = bd.notes(stat);
        if (!notes.isEmpty()) {
            tip.add(EnumChatFormatting.RED + translateToLocal(KEY + "tip.not_counted"));
            appendParts(tip, notes, EnumChatFormatting.RED);
        }
        int rowColor = notes.isEmpty() ? color : C_WARN;
        return new StatRow(label, NumberFormatUtil.formatNumber(value), rowColor, tip);
    }

    private static void appendParts(List<String> tip, Map<String, Part> parts, EnumChatFormatting color) {
        List<Map.Entry<String, Part>> sorted = new ArrayList<>(parts.entrySet());
        sorted.sort(
            (a, b) -> Long.compare(
                Math.abs(
                    b.getValue()
                        .amount()),
                Math.abs(
                    a.getValue()
                        .amount())));
        for (Map.Entry<String, Part> entry : sorted) {
            Part part = entry.getValue();
            String amount = (part.amount() > 0 ? "+" : "") + NumberFormatUtil.formatNumber(part.amount());
            tip.add(
                EnumChatFormatting.GRAY + "  "
                    + part.count()
                    + "x "
                    + sourceName(entry.getKey())
                    + ": "
                    + color
                    + amount);
        }
    }

    /** The display name of a breakdown source. */
    static String sourceName(String source) {
        VoidcraftComponent component = VoidcraftStatBreakdown.componentOf(source);
        if (component != null) {
            return component.getDisplayName();
        }
        VoidcraftCoverComponent cover = VoidcraftStatBreakdown.coverOf(source);
        if (cover != null) {
            return cover.getDisplayName();
        }
        return translateToLocal(KEY + "source." + source);
    }

    private static StatRow speedRow(VoidcraftStats stats, VoidcraftEngineType family) {
        String label = translateToLocal(KEY + "stat.speed");
        String value = String.format("%.2f", stats.speed);
        List<String> tip = new ArrayList<>();
        tip.add(EnumChatFormatting.WHITE + label + ": " + value);
        if (family.isMassIndependent()) {
            tip.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    KEY + "hint.speed_field",
                    NumberFormatUtil.formatNumber(stats.thrust),
                    VoidcraftEngineType.FIELD_REFERENCE_MASS));
        } else {
            tip.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    KEY + "hint.speed",
                    NumberFormatUtil.formatNumber(stats.thrust),
                    NumberFormatUtil.formatNumber(stats.mass)));
        }
        if (family.isStarlightDriven()) {
            tip.add(EnumChatFormatting.YELLOW + translateToLocal("item.tm.voidcraft.stat.sail"));
        }
        tip.add(EnumChatFormatting.GRAY + translateToLocal(KEY + "hint.speed_travel"));
        return new StatRow(label, value, stats.speed > 0 ? C_VALUE : C_ERROR, tip);
    }

    private static StatRow engineRow(VoidcraftStats stats, VoidcraftEngineType family) {
        String label = translateToLocal(KEY + "stat.engine");
        String name = translateToLocal(ItemVoidcraft.engineFamilyKey(stats.engineType));
        List<String> tip = new ArrayList<>();
        tip.add(EnumChatFormatting.WHITE + label + ": " + name + " x" + stats.thrusterCount);
        VoidcraftCoverComponent engine = VoidcraftCoverComponent.engineCoverOf(stats.engineType)
            .orElse(null);
        if (engine != null && engine.getTravelEnergyPerTick() > 0) {
            tip.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "item.tm.voidcraft.stat.travel",
                    NumberFormatUtil.formatNumber(stats.thrusterCount * engine.getTravelEnergyPerTick())));
        }
        if (family.requiresFuel()) {
            Fluid fuel = VoidcraftFuel.engineFuel(family);
            if (fuel != null) {
                tip.add(
                    EnumChatFormatting.GRAY + translateToLocalFormatted(KEY + "hint.fuel", fuel.getLocalizedName()));
            }
        }
        if (family.hullWearPerSecond() > 0) {
            tip.add(
                EnumChatFormatting.RED
                    + translateToLocalFormatted("item.tm.voidcraft.stat.hull_wear", family.hullWearPerSecond()));
        }
        return new StatRow(label, name + " x" + stats.thrusterCount, C_VALUE, tip);
    }

    // endregion
}
