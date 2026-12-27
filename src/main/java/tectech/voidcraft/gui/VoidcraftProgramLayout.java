package tectech.voidcraft.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import tectech.voidcraft.uss.USSCapabilities;
import tectech.voidcraft.uss.USSCommand;
import tectech.voidcraft.uss.USSProgramDefaults;
import tectech.voidcraft.uss.USSProgramView;
import tectech.voidcraft.uss.USSShipStat;

/**
 * The pure layout model behind the program editor ({@link VoidcraftProgramGui}): how the flat program rows become
 * the visual script (blocks, the C-shaped loop brackets with their foot bars, the "empty body" placeholders), where
 * the next added command goes (the insertion target), and the block categories, colours and friendly labels.
 *
 * <p>
 * Plain Java — no Minecraft or GUI types — so the bare-JVM tests cover it.
 */
public final class VoidcraftProgramLayout {

    private VoidcraftProgramLayout() {}

    // region block categories

    /** A command category: the palette group and the block colour. */
    public enum Category {

        FLIGHT("Flight", 0xFF2F6FD0, 0xFFFFFFFF),
        WORK("Work", 0xFFC9771E, 0xFFFFFFFF),
        CARGO("Cargo", 0xFF2C9A5A, 0xFFFFFFFF),
        DATA("Data", 0xFF7A5BD6, 0xFFFFFFFF),
        CONTROL("Control", 0xFFD1A21C, 0xFF2B2105),
        STATION("Station", 0xFFB0456E, 0xFFFFFFFF);

        /** The palette heading. */
        public final String title;
        /** The block colour (ARGB). */
        public final int color;
        /** The label colour on the block (ARGB). */
        public final int textColor;

        Category(String title, int color, int textColor) {
            this.title = title;
            this.color = color;
            this.textColor = textColor;
        }
    }

    /** One palette entry: a command (or a flow block) and the capability it needs (0 = none). */
    public static final class PaletteEntry {

        /** The block label as the rows show it (MOVE, IF, ...). */
        public final String label;
        /** The palette chip text (CONSTRUCT shows as BUILD). */
        public final String chip;
        /** The command id, or -1 for the flow blocks (IF / WHILE / REPEAT). */
        public final int commandId;
        /** The capability bit the craft needs ({@link USSCapabilities}), 0 = always available. */
        public final int capability;
        /** What the block does (the chip tooltip). */
        public final String description;
        /** What the craft is missing when the chip is greyed out. */
        public final String missing;

        PaletteEntry(String label, String chip, int commandId, int capability, String description, String missing) {
            this.label = label;
            this.chip = chip;
            this.commandId = commandId;
            this.capability = capability;
            this.description = description;
            this.missing = missing;
        }

        /** @return true when the craft can run this block (the chip is live, not greyed out). */
        public boolean availableTo(USSCapabilities caps) {
            return capability == 0 || caps == null || caps.has(capability);
        }
    }

    private static final List<List<PaletteEntry>> PALETTE = buildPalette();

    private static List<List<PaletteEntry>> buildPalette() {
        List<List<PaletteEntry>> p = new ArrayList<>();
        p.add(
            Arrays.asList(
                new PaletteEntry(
                    "MOVE",
                    "MOVE",
                    USSCommand.MOVE,
                    USSCapabilities.MOVE,
                    "Fly to a target: a planet, the star, a ripple, a ship, or home",
                    "Needs thrusters"),
                new PaletteEntry("WAIT", "WAIT", USSCommand.WAIT, 0, "Pause the program for a number of ticks", ""),
                new PaletteEntry(
                    "STOP",
                    "STOP",
                    USSCommand.STOP,
                    0,
                    "End the program; the craft holds where it is",
                    "")));
        p.add(
            Arrays.asList(
                new PaletteEntry(
                    "MINE",
                    "MINE",
                    USSCommand.MINE,
                    USSCapabilities.MINE,
                    "Mine the body the craft is at",
                    "Needs a mining array"),
                new PaletteEntry(
                    "SCAN",
                    "SCAN",
                    USSCommand.SCAN,
                    USSCapabilities.SCAN,
                    "Scan the system for new ripple points",
                    "Needs a scanner dish"),
                new PaletteEntry(
                    "SIPHON",
                    "SIPHON",
                    USSCommand.SIPHON,
                    USSCapabilities.SIPHON,
                    "Siphon the star into fluid cargo",
                    "Needs a star siphon"),
                new PaletteEntry(
                    "CONSTRUCT",
                    "BUILD",
                    USSCommand.CONSTRUCT,
                    USSCapabilities.CONSTRUCT,
                    "Build the carried base at the current target",
                    "Needs a fabricator and a base blueprint")));
        p.add(
            Arrays.asList(
                new PaletteEntry(
                    "SEND",
                    "SEND",
                    USSCommand.SEND,
                    USSCapabilities.LOGISTICS,
                    "Send cargo to a ship at the same location",
                    "Needs a cargo drone bay"),
                new PaletteEntry(
                    "TAKE",
                    "TAKE",
                    USSCommand.TAKE,
                    USSCapabilities.LOGISTICS,
                    "Take cargo from a ship at the same location",
                    "Needs a cargo drone bay")));
        p.add(
            Arrays.asList(
                new PaletteEntry("WRITE", "WRITE", USSCommand.WRITE, 0, "Store a value in a USS variable slot", ""),
                new PaletteEntry("READ", "READ", USSCommand.READ, 0, "Copy one USS variable slot into another", "")));
        p.add(
            Arrays.asList(
                new PaletteEntry("IF", "IF", -1, 0, "Run the blocks inside once, when the condition holds", ""),
                new PaletteEntry("WHILE", "WHILE", -1, 0, "Repeat the blocks inside while the condition holds", ""),
                new PaletteEntry("REPEAT", "REPEAT", -1, 0, "Repeat the blocks inside a fixed number of times", "")));
        p.add(
            Arrays.asList(
                new PaletteEntry(
                    "REPAIR",
                    "REPAIR",
                    USSCommand.REPAIR,
                    USSCapabilities.REPAIR,
                    "Repair the station, or a fleet member at its location",
                    "Needs a repair bay (stations only)"),
                new PaletteEntry(
                    "STABILIZE",
                    "STABILIZE",
                    USSCommand.STABILIZE,
                    USSCapabilities.STABILIZE,
                    "Run a Stabilization Matrix window for a number of ticks",
                    "Needs a Stabilization Matrix (stations only)")));
        return Collections.unmodifiableList(p);
    }

    /** @return the palette groups in {@link Category} order (one list per category). */
    public static List<List<PaletteEntry>> palette() {
        return PALETTE;
    }

    /** @return the category of a block label (unknown labels count as control flow). */
    public static Category categoryOf(String label) {
        for (int c = 0; c < PALETTE.size(); c++) {
            for (PaletteEntry e : PALETTE.get(c)) {
                if (e.label.equals(label)) {
                    return Category.values()[c];
                }
            }
        }
        return Category.CONTROL;
    }

    /** @return the palette entry for a block label, or null. */
    public static PaletteEntry entryOf(String label) {
        for (List<PaletteEntry> group : PALETTE) {
            for (PaletteEntry e : group) {
                if (e.label.equals(label)) {
                    return e;
                }
            }
        }
        return null;
    }

    // endregion

    // region visual lines

    /** What a visual line of the script is. */
    public enum LineKind {
        /** A block (any node, including a loop's header). */
        BLOCK,
        /** The placeholder inside a loop with an empty body. */
        EMPTY,
        /** The foot bar closing a loop's C-shaped bracket. */
        FOOT
    }

    /** One visual line of the script. */
    public static final class Line {

        public final LineKind kind;
        /** The node (BLOCK) or the loop the line belongs to (EMPTY / FOOT). */
        public final USSProgramView.Row row;
        /** The index of {@link #row} in the row list. */
        public final int rowIndex;
        /** The loops whose bracket rails pass through this line, outermost first (their block labels). */
        public final List<String> rails;
        /** A stable key for the line (selection and the insertion cursor key on it). */
        public final String key;

        Line(LineKind kind, USSProgramView.Row row, int rowIndex, List<String> rails) {
            this.kind = kind;
            this.row = row;
            this.rowIndex = rowIndex;
            this.rails = rails;
            this.key = keyOf(kind, row.path);
        }
    }

    /** The key of a line: its kind plus the node path. */
    public static String keyOf(LineKind kind, int[] path) {
        return kind.name()
            .charAt(0) + Arrays.toString(path);
    }

    /**
     * Lay the flat rows (children directly after their parent, deeper by one) out as visual lines: every row is a
     * BLOCK line; a loop's body is closed by a FOOT line, and an empty body gets an EMPTY placeholder line first.
     */
    public static List<Line> lines(List<USSProgramView.Row> rows) {
        List<Line> out = new ArrayList<>();
        List<Integer> open = new ArrayList<>(); // row indices of the open loops, outermost first
        List<Integer> children = new ArrayList<>(); // child count per open loop
        for (int i = 0; i < rows.size(); i++) {
            USSProgramView.Row row = rows.get(i);
            while (!open.isEmpty() && rows.get(open.get(open.size() - 1)).depth >= row.depth) {
                close(rows, open, children, out);
            }
            if (!children.isEmpty()) {
                children.set(children.size() - 1, children.get(children.size() - 1) + 1);
            }
            out.add(new Line(LineKind.BLOCK, row, i, railsOf(rows, open)));
            if (row.hasBody) {
                open.add(i);
                children.add(0);
            }
        }
        while (!open.isEmpty()) {
            close(rows, open, children, out);
        }
        return out;
    }

    private static void close(List<USSProgramView.Row> rows, List<Integer> open, List<Integer> children,
        List<Line> out) {
        int last = open.size() - 1;
        int loop = open.get(last);
        if (children.get(last) == 0) {
            out.add(new Line(LineKind.EMPTY, rows.get(loop), loop, railsOf(rows, open)));
        }
        open.remove(last);
        children.remove(last);
        out.add(new Line(LineKind.FOOT, rows.get(loop), loop, railsOf(rows, open)));
    }

    private static List<String> railsOf(List<USSProgramView.Row> rows, List<Integer> open) {
        List<String> rails = new ArrayList<>(open.size());
        for (int index : open) {
            rails.add(rows.get(index).label);
        }
        return Collections.unmodifiableList(rails);
    }

    // endregion

    // region insertion target

    /** Where the next added block goes: a list (its owner's path; empty = the root) and a position in it. */
    public static final class Target {

        /** The list owner's path (empty = the root list; a loop's path = its body). */
        public final int[] listPath;
        /** The insert position in that list. */
        public final int index;
        /** The key of the line the insertion cursor is drawn under (null = none). */
        public final String cursorKey;
        /** A short description for the status line ("after row 3", "inside REPEAT (row 7)", ...). */
        public final String description;

        Target(int[] listPath, int index, String cursorKey, String description) {
            this.listPath = listPath;
            this.index = index;
            this.cursorKey = cursorKey;
            this.description = description;
        }

        /** @return the path the inserted block will have. */
        public int[] insertedPath() {
            int[] p = Arrays.copyOf(listPath, listPath.length + 1);
            p[listPath.length] = index;
            return p;
        }
    }

    /** The target after a node (in its own list), with the cursor under the given line. */
    public static Target after(USSProgramView.Row node, int rowIndex, String cursorKey) {
        int[] p = node.path;
        return new Target(
            Arrays.copyOf(p, p.length - 1),
            p[p.length - 1] + 1,
            cursorKey,
            "after row " + (rowIndex + 1) + " (" + node.label + ")");
    }

    /** The target at the start of a loop's body, with the cursor under the loop's header. */
    public static Target insideStart(USSProgramView.Row loop, int rowIndex) {
        return new Target(
            loop.path.clone(),
            0,
            keyOf(LineKind.BLOCK, loop.path),
            "inside " + loop.label + " (row " + (rowIndex + 1) + ")");
    }

    /** The target at the end of the program (nothing selected), with the cursor under the last line. */
    public static Target append(List<USSProgramView.Row> rows, List<Line> lines) {
        int roots = 0;
        for (USSProgramView.Row row : rows) {
            if (row.depth == 1) {
                roots++;
            }
        }
        String cursor = lines.isEmpty() ? null : lines.get(lines.size() - 1).key;
        return new Target(new int[0], roots, cursor, "at the end of the program");
    }

    /**
     * The target a click on a line selects: after a plain block, at the start of a loop's body (its header or its
     * empty placeholder), or after a loop (its foot bar).
     */
    public static Target targetFor(Line line) {
        switch (line.kind) {
            case FOOT:
                return after(line.row, line.rowIndex, line.key);
            case EMPTY:
                return insideStart(line.row, line.rowIndex);
            default:
                return line.row.hasBody ? insideStart(line.row, line.rowIndex)
                    : after(line.row, line.rowIndex, line.key);
        }
    }

    // endregion

    // region values and labels

    /** The kind of a program value as a block shows it. */
    public enum ValueKind {
        TEXT,
        VAR,
        STAT,
        LOC
    }

    /** @return the kind of a slot display ("VAR 3" = VAR, "STAT 2" = STAT, "LOC" = LOC, anything else TEXT). */
    public static ValueKind kindOf(String display) {
        if (display == null) {
            return ValueKind.TEXT;
        }
        if (display.startsWith("VAR ")) {
            return ValueKind.VAR;
        }
        if (display.startsWith("STAT ")) {
            return ValueKind.STAT;
        }
        if ("LOC".equals(display)) {
            return ValueKind.LOC;
        }
        return ValueKind.TEXT;
    }

    /** @return the number after "VAR " / "STAT " (0 when malformed). */
    public static int refNumber(String display) {
        int space = display == null ? -1 : display.indexOf(' ');
        if (space < 0) {
            return 0;
        }
        try {
            return Integer.parseInt(
                display.substring(space + 1)
                    .trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** @return a ship stat's friendly name ("cargo full"). */
    public static String statLabel(USSShipStat stat) {
        return stat == null ? "?"
            : stat.name()
                .toLowerCase()
                .replace('_', ' ');
    }

    /** @return the pill text of a slot display: "var 3", "cargo full", "here", or the text itself ("" = empty). */
    public static String pillText(String display) {
        switch (kindOf(display)) {
            case VAR:
                return "var " + refNumber(display);
            case STAT:
                return statLabel(USSShipStat.byId(refNumber(display)));
            case LOC:
                return "here";
            default:
                String friendly = targetLabel(display);
                return friendly.isEmpty() ? "-" : friendly;
        }
    }

    private static final String[][] TARGETS = { { USSProgramDefaults.TARGET_STAR, "Star" },
        { USSProgramDefaults.TARGET_PLANET, "Planet" }, { USSProgramDefaults.TARGET_NEAREST_PLANET, "Nearest planet" },
        { USSProgramDefaults.TARGET_RANDOM_PLANET, "Random planet" }, { USSProgramDefaults.TARGET_RIPPLE, "Ripple" },
        { USSProgramDefaults.TARGET_RIPPLE_UNSCANNED, "Unscanned ripple" }, { USSProgramDefaults.TARGET_SHIP, "Ship" },
        { USSProgramDefaults.TARGET_HOME, "Home" }, { USSProgramDefaults.TARGET_NEARBY, "Nearby" } };

    /** @return the MOVE target keywords in menu order (value, label). */
    public static String[][] moveTargets() {
        return Arrays.copyOf(TARGETS, 8);
    }

    /** @return a target keyword's friendly label ("NEAREST_PLANET" = "Nearest planet"); other text unchanged. */
    public static String targetLabel(String value) {
        for (String[] t : TARGETS) {
            if (t[0].equals(value)) {
                return t[1];
            }
        }
        return value == null ? "" : value;
    }

    /** @return the condition operator's symbol ("EQ" = "=", "NEQ" = "!=", "LT" = "<", "GT" = ">"). */
    public static String opSymbol(String op) {
        switch (op) {
            case "NEQ":
                return "!=";
            case "LT":
                return "<";
            case "GT":
                return ">";
            default:
                return "=";
        }
    }

    // endregion
}
