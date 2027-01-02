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
 * {@link VoidcraftProgramLayout} is the pure layout model behind the program editor {@link VoidcraftProgramGui}. The
 * flat program rows are converted into visual script blocks, loop brackets, and empty body placeholders. The insertion
 * target and the block categories, colours, and friendly labels are defined by the model.
 *
 * <p>
 * The model is plain Java with no Minecraft or GUI types. The bare-JVM tests are present for the model.
 */
public final class VoidcraftProgramLayout {

    private VoidcraftProgramLayout() {}

    // region block categories

    /** A command category has a palette group and a block colour. */
    public enum Category {

        FLIGHT("Flight", 0xFF2F6FD0, 0xFFFFFFFF),
        WORK("Work", 0xFFC9771E, 0xFFFFFFFF),
        CARGO("Cargo", 0xFF2C9A5A, 0xFFFFFFFF),
        DATA("Data", 0xFF7A5BD6, 0xFFFFFFFF),
        CONTROL("Control", 0xFFD1A21C, 0xFF2B2105),
        STATION("Station", 0xFFB0456E, 0xFFFFFFFF);

        /** The palette heading. */
        public final String title;
        /** The block colour in ARGB. */
        public final int color;
        /** The label colour on the block in ARGB. */
        public final int textColor;

        Category(String title, int color, int textColor) {
            this.title = title;
            this.color = color;
            this.textColor = textColor;
        }
    }

    /**
     * A palette entry has a command or flow block and a required capability. A capability of 0 is always available.
     */
    public static final class PaletteEntry {

        /** The block label used by the program rows. */
        public final String label;
        /** The palette chip text. CONSTRUCT is shown as BUILD. */
        public final String chip;
        /** The command id, or -1 for the flow blocks IF, WHILE, and REPEAT. */
        public final int commandId;
        /** The capability bit required by the craft, or 0 for always available. */
        public final int capability;
        /** The block description used as the chip tooltip. */
        public final String description;
        /** The missing capability when the chip is greyed out. */
        public final String missing;

        PaletteEntry(String label, String chip, int commandId, int capability, String description, String missing) {
            this.label = label;
            this.chip = chip;
            this.commandId = commandId;
            this.capability = capability;
            this.description = description;
            this.missing = missing;
        }

        /**
         * Returns true when the block is available to the craft. The chip is live when the requirement is met.
         *
         * @param caps the craft capabilities
         * @return true when the block is available
         */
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

    /**
     * Returns the palette groups in Category order. One list is present per category.
     */
    public static List<List<PaletteEntry>> palette() {
        return PALETTE;
    }

    /** Returns the category of a block label. Unknown labels are control flow. */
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

    /** Returns the palette entry matching a block label, or null when the label is unknown. */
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

    /** The visual line category has BLOCK, EMPTY, and FOOT values. */
    public enum LineKind {
        /** A block line, including a loop header. */
        BLOCK,
        /** The placeholder inside a loop with an empty body. */
        EMPTY,
        /** The foot bar closing a loop bracket. */
        FOOT
    }

    /** A visual line is a script row representation. */
    public static final class Line {

        public final LineKind kind;
        /** The node for a BLOCK line, or the loop for an EMPTY or FOOT line. */
        public final USSProgramView.Row row;
        /** The index of the row in the row list. */
        public final int rowIndex;
        /** The block labels of loops whose bracket rails pass through this line, outermost first. */
        public final List<String> rails;
        /** A stable key is used for line selection and the insertion cursor. */
        public final String key;

        Line(LineKind kind, USSProgramView.Row row, int rowIndex, List<String> rails) {
            this.kind = kind;
            this.row = row;
            this.rowIndex = rowIndex;
            this.rails = rails;
            this.key = keyOf(kind, row.path);
        }
    }

    /** Returns the stable key for a line kind and node path. */
    public static String keyOf(LineKind kind, int[] path) {
        return kind.name()
            .charAt(0) + Arrays.toString(path);
    }

    /**
     * The visual script lines are built from the flat rows. The rows are ordered with each child directly after the
     * parent and deeper rows one level lower. Every row is a BLOCK line. A loop body is closed by a FOOT line, and an
     * empty body gets an EMPTY placeholder line first.
     *
     * @param rows the flat program rows
     * @return the visual script lines
     */
    public static List<Line> lines(List<USSProgramView.Row> rows) {
        List<Line> out = new ArrayList<>();
        List<Integer> open = new ArrayList<>(); // the row indices of the open loops, outermost first
        List<Integer> children = new ArrayList<>(); // each open loop has a child count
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

    /**
     * The next insertion target has a list owner path and a position in the list. An empty path is the root list.
     */
    public static final class Target {

        /** The path of the list owner, or an empty path for the root list. A loop path is the loop body path. */
        public final int[] listPath;
        /** The insertion position in the list. */
        public final int index;
        /** The key of the line under the insertion cursor, or null when the cursor is absent. */
        public final String cursorKey;
        /** A short status line description with examples after row 3 or inside REPEAT at row 7. */
        public final String description;

        Target(int[] listPath, int index, String cursorKey, String description) {
            this.listPath = listPath;
            this.index = index;
            this.cursorKey = cursorKey;
            this.description = description;
        }

        /** Returns the path assigned to the inserted block. */
        public int[] insertedPath() {
            int[] p = Arrays.copyOf(listPath, listPath.length + 1);
            p[listPath.length] = index;
            return p;
        }
    }

    /**
     * Returns the target after a node in the same list. The cursor is under the given line.
     */
    public static Target after(USSProgramView.Row node, int rowIndex, String cursorKey) {
        int[] p = node.path;
        return new Target(
            Arrays.copyOf(p, p.length - 1),
            p[p.length - 1] + 1,
            cursorKey,
            "after row " + (rowIndex + 1) + " (" + node.label + ")");
    }

    /**
     * Returns the target at the start of a loop body. The cursor is under the loop header.
     */
    public static Target insideStart(USSProgramView.Row loop, int rowIndex) {
        return new Target(
            loop.path.clone(),
            0,
            keyOf(LineKind.BLOCK, loop.path),
            "inside " + loop.label + " (row " + (rowIndex + 1) + ")");
    }

    /**
     * Returns the target at the end of the program. The selection is cleared, and the cursor is under the last line.
     */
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
     * The click target is selected from a line. A position after a plain block is selected for the block. The start of
     * a loop body is selected for a loop header or empty placeholder. A position after a loop is selected for a foot
     * bar.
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

    /** A program value category is shown by the block. */
    public enum ValueKind {
        TEXT,
        VAR,
        STAT,
        LOC
    }

    /** Returns the kind of a slot display. VAR 3 is VAR, STAT 2 is STAT, LOC is LOC, and other text is TEXT. */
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

    /** Returns the number after VAR or STAT in a slot display, or 0 when the display is malformed. */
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

    /** Returns the friendly name for a USSShipStat, such as cargo full. */
    public static String statLabel(USSShipStat stat) {
        return stat == null ? "?"
            : stat.name()
                .toLowerCase()
                .replace('_', ' ');
    }

    /** Returns the pill text for a slot display, such as var 3, cargo full, here, or the original text. */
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

    /** Returns the MOVE target keywords in menu order as value and label pairs. */
    public static String[][] moveTargets() {
        return Arrays.copyOf(TARGETS, 8);
    }

    /**
     * Returns the friendly label for a target keyword, such as Nearest planet for NEAREST_PLANET. Other text is
     * unchanged.
     */
    public static String targetLabel(String value) {
        for (String[] t : TARGETS) {
            if (t[0].equals(value)) {
                return t[1];
            }
        }
        return value == null ? "" : value;
    }

    /** Returns the symbol for a condition operator, such as EQ for = or NEQ for !=. */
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
