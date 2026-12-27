package tectech.voidcraft.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumChatFormatting;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.factory.GuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.value.sync.DynamicLinkedSyncHandler;
import com.cleanroommc.modularui.value.sync.GenericListSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.scroll.ScrollData;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.DropDownMenu;
import com.cleanroommc.modularui.widgets.DynamicSyncedWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import cpw.mods.fml.relauncher.Side;
import tectech.voidcraft.gui.VoidcraftProgramLayout.Category;
import tectech.voidcraft.gui.VoidcraftProgramLayout.Line;
import tectech.voidcraft.gui.VoidcraftProgramLayout.LineKind;
import tectech.voidcraft.gui.VoidcraftProgramLayout.PaletteEntry;
import tectech.voidcraft.gui.VoidcraftProgramLayout.Target;
import tectech.voidcraft.gui.VoidcraftProgramLayout.ValueKind;
import tectech.voidcraft.uss.USSCapabilities;
import tectech.voidcraft.uss.USSCommandRepair;
import tectech.voidcraft.uss.USSConstants;
import tectech.voidcraft.uss.USSProgram;
import tectech.voidcraft.uss.USSProgramDefaults;
import tectech.voidcraft.uss.USSProgramView;
import tectech.voidcraft.uss.USSShipStat;

/**
 * The Voidcraft program editor — a Scratch-style block editor, opened by right-clicking the controller block or a
 * digitized blueprint item (ship / base) in hand.
 *
 * <p>
 * Layout:
 * <ul>
 * <li>HEADER: the craft's name, its capability chips, and the program's node / depth budget.</li>
 * <li>SCRIPT (left): the program as colour-coded blocks (one colour per {@link Category}), line numbers in the
 * gutter, loops drawn as C-shaped brackets (a rail down their body and a foot bar), empty loop bodies as a
 * placeholder. Each block shows its arguments as pills (text / variable / ship stat / location); hovering a block
 * shows its actions (move up, move down, duplicate, delete). Clicking a block selects it and sets the insertion
 * cursor (a cyan line): after a plain block, at the start of a loop's body (its header or placeholder), or after a
 * loop (its foot bar).</li>
 * <li>INSPECTOR (below the script): every argument of the selected block as a labelled editor — target menus,
 * number fields, a text / variable / stat / location picker for values, and the operator chips of a
 * condition.</li>
 * <li>PALETTE (right): the commands grouped by category; a command the craft cannot run is greyed out with what it
 * is missing in its tooltip. A click inserts the block at the cursor and selects it. Below: the presets.</li>
 * <li>STATUS (bottom): the last server rejection, or where the next block goes.</li>
 * </ul>
 *
 * <p>
 * Sync (server authoritative): the program lives in the {@link VoidcraftProgramSource} (the controller block NBT
 * or the blueprint item NBT); the ROWS sync (S2C list of row JSON) drives the script; every edit is one C2S action
 * ({@code uss.action}, see {@link tectech.voidcraft.uss.USSProgramSync}) — the server runs the editor and pushes the
 * new rows + note. The selection and the insertion cursor are client-side only; the layout logic lives in the pure
 * {@link VoidcraftProgramLayout}.
 */
@SuppressWarnings({ "deprecation", "unchecked", "rawtypes" })
public class VoidcraftProgramGui {

    // region palette node specs (see USSProgramSync#readNode)

    private static final Map<String, String> SPECS = new HashMap<>();

    static {
        SPECS.put("MOVE", "{\"t\":0,\"c\":0,\"p\":{\"target\":\"NEAREST_PLANET\"}}");
        SPECS.put("MINE", "{\"t\":0,\"c\":1}");
        SPECS.put("WRITE", "{\"t\":0,\"c\":2,\"p\":{\"value\":\"\",\"slot\":0}}");
        SPECS.put("READ", "{\"t\":0,\"c\":3,\"p\":{\"from\":0,\"to\":1}}");
        SPECS.put("WAIT", "{\"t\":0,\"c\":4,\"p\":{\"ticks\":20}}");
        SPECS.put("STOP", "{\"t\":0,\"c\":5}");
        SPECS.put("CONSTRUCT", "{\"t\":0,\"c\":6}");
        SPECS.put("REPAIR", "{\"t\":0,\"c\":7,\"p\":{\"target\":\"SELF\"}}");
        SPECS.put("SCAN", "{\"t\":0,\"c\":8}");
        SPECS.put("SIPHON", "{\"t\":0,\"c\":9}");
        SPECS.put("SEND", "{\"t\":0,\"c\":10,\"p\":{\"amount\":-1,\"filter\":\"*\",\"target\":\"NEARBY\"}}");
        SPECS.put("TAKE", "{\"t\":0,\"c\":11,\"p\":{\"amount\":-1,\"filter\":\"*\",\"target\":\"NEARBY\"}}");
        SPECS.put("STABILIZE", "{\"t\":0,\"c\":12,\"p\":{\"ticks\":" + USSConstants.STABILIZE_DEFAULT_TICKS + "}}");
        SPECS.put("IF", "{\"t\":1,\"l\":{\"k\":0,\"s\":\"\"},\"op\":0,\"r\":{\"k\":0,\"s\":\"\"}}");
        SPECS.put("WHILE", "{\"t\":2,\"l\":{\"k\":0,\"s\":\"\"},\"op\":0,\"r\":{\"k\":0,\"s\":\"\"}}");
        SPECS.put("REPEAT", "{\"t\":3,\"n\":2}");
    }

    private static final String[][] PRESETS = { { "Miner", "miner" }, { "Starlifter", "starlifter" },
        { "Explorer", "explorer" }, { "Builder", "constructor" }, { "Stabilizer", "stabilizer" },
        { "Clear", "clear" } };

    // endregion

    // region geometry + palette

    private static final int W = 460;
    private static final int H = 300;
    private static final int PAD = 6;
    private static final int TOP = 24;
    private static final int LEFT_W = 288;
    private static final int SCRIPT_H = 180;
    private static final int INSP_Y = TOP + SCRIPT_H + 4;
    private static final int INSP_H = 74;
    private static final int PAL_X = PAD + LEFT_W + 6;
    private static final int PAL_W = W - PAL_X - PAD;
    private static final int LINE_W = LEFT_W - 10;
    private static final int LINE_H = 16;
    private static final int GUTTER = 18;
    private static final int RAIL = 8;

    private static final int C_PANEL = 0xFF1B1E26;
    private static final int C_EDGE = 0xFF3A4052;
    private static final int C_BOX = 0xFF14171E;
    private static final int C_HEADER = 0xFF232733;
    private static final int C_TEXT = 0xFFE6E8EE;
    private static final int C_MUTED = 0xFF9AA1B4;
    private static final int C_DIM = 0xFF6D7385;
    private static final int C_CURSOR = 0xFF5BF0FF;
    private static final int C_PILL = 0xFFF1F3F7;
    private static final int C_PILL_TEXT = 0xFF1F2430;
    private static final int C_VAR = 0xFF6B4FD0;
    private static final int C_VAR_TEXT = 0xFFF1EDFF;
    private static final int C_STAT = 0xFF1D8F86;
    private static final int C_STAT_TEXT = 0xFFE0FBF7;
    private static final int C_OP = 0xFF2A2F3A;
    private static final int C_OP_TEXT = 0xFFFFD27A;
    private static final int C_OFF = 0xFF3A3E48;
    private static final int C_OFF_TEXT = 0xFF7B8090;
    private static final int C_FIELD = 0xFF0E1015;
    private static final int C_CHIP = 0xFF2A2F3A;
    private static final int C_CHIP_ON = 0xFF4A5470;
    private static final int C_HOVER = 0x30FFFFFF;
    private static final int C_ERROR = 0xFFFF7A7A;
    private static final int C_CLEAR = 0xFF8A2F3A;

    // endregion

    private final VoidcraftProgramSource source;
    private USSCapabilities caps;

    // sync handlers (created in build)
    private GenericListSyncHandler<String> rowsSyncer;
    private StringSyncValue noteSyncer;
    private PanelSyncManager syncManager;

    // the script as last received (client)
    private List<String> lastRaw = Collections.emptyList();
    private List<USSProgramView.Row> rows = Collections.emptyList();
    private List<Line> lines = Collections.emptyList();
    private int maxDepth;

    // the selection (client): the selected line's kind + node path; null path = nothing selected
    private int[] selPath;
    private LineKind selKind = LineKind.BLOCK;
    private USSProgramView.Row selRow;
    private int selRowIndex = -1;
    private Target target = VoidcraftProgramLayout.append(Collections.emptyList(), Collections.emptyList());
    // the selection to apply once the next row update lands (after an insert / move / duplicate / delete)
    private boolean pendingSet;
    private int[] pendingPath;
    private LineKind pendingKind = LineKind.BLOCK;
    // value pickers: a kind the user switched to that has no value yet (slot label -> kind)
    private final Map<String, ValueKind> kindOverride = new HashMap<>();

    // widgets rebuilt on the client
    private ParentWidget<?> inspectorHost;
    private ListWidget<?, ?> scriptList;
    private int keepScroll = -1;

    public VoidcraftProgramGui(VoidcraftProgramSource source) {
        this.source = source;
    }

    public ModularPanel build(GuiData guiData, PanelSyncManager syncManager, UISettings uiSettings) {
        this.caps = source.getCommandCaps();
        this.syncManager = syncManager;
        rowsSyncer = new GenericListSyncHandler<String>(
            source::getProgramRows,
            null,
            buf -> buf.readStringFromBuffer(32768),
            PacketBuffer::writeStringToBuffer,
            String::equals,
            null);
        noteSyncer = new StringSyncValue(source::getNote);
        syncManager.syncValue("uss.rows", rowsSyncer);
        syncManager.syncValue("uss.note", noteSyncer);
        syncManager.registerSyncedAction("uss.action", Side.SERVER, buf -> {
            String json;
            try {
                json = buf.readStringFromBuffer(32768);
            } catch (IOException e) {
                json = null; // unreadable payload — ignore the action
            }
            if (json != null) {
                source.applyAction(json);
            }
            rowsSyncer.notifyUpdate();
            noteSyncer.notifyUpdate();
        });

        ModularPanel panel = ModularPanel.defaultPanel("voidcraft_program", W, H);
        panel.disableThemeBackground(true)
            .background(
                new Rectangle().color(C_PANEL),
                new Rectangle().color(C_EDGE)
                    .hollow(1));

        DynamicLinkedSyncHandler<GenericListSyncHandler<String>> rowsDynamic = new DynamicLinkedSyncHandler<GenericListSyncHandler<String>>(
            rowsSyncer).widgetProvider((manager, value) -> createScript(value.getValue()));

        inspectorHost = new ParentWidget<>();
        inspectorHost.pos(PAD, INSP_Y)
            .size(LEFT_W, INSP_H)
            .background(
                new Rectangle().color(C_BOX),
                new Rectangle().color(C_EDGE)
                    .hollow(1));

        panel.child(createHeader())
            .child(
                new ParentWidget<>().pos(PAD, TOP)
                    .size(LEFT_W, SCRIPT_H)
                    .background(
                        new Rectangle().color(C_BOX),
                        new Rectangle().color(C_EDGE)
                            .hollow(1))
                    .child(
                        new DynamicSyncedWidget<>().syncHandler(rowsDynamic)
                            .pos(3, 3)
                            .size(LEFT_W - 4, SCRIPT_H - 6)))
            .child(inspectorHost)
            .child(createPalette())
            .child(
                new TextWidget<>(IKey.dynamic(this::statusText)).color(() -> statusColor())
                    .shadow(false)
                    .textAlign(Alignment.CenterLeft)
                    .pos(PAD + 2, H - 13)
                    .size(W - 2 * PAD - 4, 10));
        inspectorHost.child(buildInspector());
        return panel;
    }

    // region header + status

    private IWidget createHeader() {
        ParentWidget<?> header = new ParentWidget<>();
        header.pos(PAD, 4)
            .size(W - 2 * PAD, 16)
            .background(
                new Rectangle().color(C_HEADER)
                    .cornerRadius(2));
        String title = source.getTitle();
        header.child(
            new TextWidget<>(IKey.str(title)).color(C_TEXT)
                .textAlign(Alignment.CenterLeft)
                .pos(5, 4)
                .size(textWidth(title, false) + 2, 9));
        int x = 5 + textWidth(title, false) + 8;
        String[][] capNames = { { "MOVE", "move" }, { "MINE", "mine" }, { "SCAN", "scan" }, { "SIPHON", "siphon" },
            { "CONSTRUCT", "build" }, { "SEND", "cargo" }, { "REPAIR", "repair" }, { "STABILIZE", "stabilize" } };
        for (String[] cap : capNames) {
            PaletteEntry entry = VoidcraftProgramLayout.entryOf(cap[0]);
            if (entry == null || entry.capability == 0 || !entry.availableTo(caps)) {
                continue;
            }
            int w = (int) (textWidth(cap[1], false) * 0.75F) + 6;
            header.child(
                new TextWidget<>(
                    IKey.str(cap[1])
                        .color(0xFFFFFFFF)).scale(0.75F)
                            .textAlign(Alignment.Center)
                            .background(
                                new Rectangle().color(VoidcraftProgramLayout.categoryOf(cap[0]).color)
                                    .cornerRadius(2))
                            .pos(x, 4)
                            .size(w, 9));
            x += w + 2;
        }
        header.child(
            new TextWidget<>(IKey.dynamic(() -> "nodes " + rows.size() + "/" + USSProgram.MAX_NODES)).color(C_MUTED)
                .scale(0.75F)
                .textAlign(Alignment.CenterRight)
                .right(118)
                .top(4)
                .size(56, 9));
        header.child(
            new ParentWidget<>().right(70)
                .top(6)
                .size(44, 4)
                .background(new Rectangle().color(C_EDGE), (IDrawable) (ctx, x0, y0, w, h, theme) -> {
                    int fill = Math.min(w, Math.round(w * rows.size() / (float) USSProgram.MAX_NODES));
                    if (fill > 0) {
                        new Rectangle().color(C_CURSOR)
                            .draw(ctx, x0, y0, Math.max(1, fill), h, theme);
                    }
                }));
        header.child(
            new TextWidget<>(IKey.dynamic(() -> "depth " + maxDepth + "/" + USSProgram.MAX_DEPTH)).color(C_MUTED)
                .scale(0.75F)
                .textAlign(Alignment.CenterRight)
                .right(6)
                .top(4)
                .size(60, 9));
        return header;
    }

    private String statusText() {
        String note = noteSyncer == null ? "" : noteSyncer.getStringValue();
        if (note != null && !note.isEmpty()) {
            return "Couldn't apply that: " + note;
        }
        return "New blocks go " + target.description + ".  Click a block to move the cursor.";
    }

    private int statusColor() {
        String note = noteSyncer == null ? "" : noteSyncer.getStringValue();
        return note != null && !note.isEmpty() ? C_ERROR : C_DIM;
    }

    // endregion

    // region script

    private IWidget createScript(List<String> raw) {
        List<String> incoming = raw == null ? Collections.<String>emptyList() : new ArrayList<>(raw);
        boolean changed = !incoming.equals(lastRaw);
        lastRaw = incoming;
        List<USSProgramView.Row> parsed = new ArrayList<>();
        maxDepth = 0;
        for (String json : incoming) {
            USSProgramView.Row row = USSProgramView.rowFromJson(json);
            if (row != null) {
                parsed.add(row);
                maxDepth = Math.max(maxDepth, row.depth);
            }
        }
        rows = parsed;
        lines = VoidcraftProgramLayout.lines(rows);
        if (pendingSet && changed) {
            selPath = pendingPath;
            selKind = pendingKind;
        }
        pendingSet = false;
        resolveSelection();

        List<IWidget> children = new ArrayList<>();
        for (Line line : lines) {
            children.add(createLine(line));
        }
        if (children.isEmpty()) {
            children.add(
                new TextWidget<>(IKey.str("Empty program. Click a command on the right to add it.")).color(C_DIM)
                    .shadow(false)
                    .textAlign(Alignment.CenterLeft)
                    .size(LINE_W, 24));
        }
        // Keep the scroll position across the rebuild. The widget provider also runs on the SERVER (the sync handler
        // builds the widget there too), where the list is never initialised and has no scroll data — guard it.
        ScrollData oldScroll = scriptList == null ? null : scriptList.getScrollData();
        if (oldScroll != null) {
            keepScroll = oldScroll.getScroll();
        }
        final ListWidget<IWidget, ?> list = new ListWidget<>();
        list.children(children)
            .size(LEFT_W - 4, SCRIPT_H - 6)
            .crossAxisAlignment(Alignment.CrossAxis.START);
        list.onUpdateListener(w -> {
            ScrollData scroll = list.getScrollData();
            if (keepScroll > 0 && scroll != null) {
                scroll.scrollTo(list.getScrollArea(), keepScroll);
            }
            keepScroll = -1;
        });
        scriptList = list;
        rebuildInspector();
        return list;
    }

    /** Re-resolve the selection against the current lines (the selected node may have moved or vanished). */
    private void resolveSelection() {
        Line found = null;
        if (selPath != null) {
            for (Line line : lines) {
                if (line.kind == selKind && Arrays.equals(line.row.path, selPath)) {
                    found = line;
                    break;
                }
            }
            if (found == null) {
                for (Line line : lines) {
                    if (line.kind == LineKind.BLOCK && Arrays.equals(line.row.path, selPath)) {
                        found = line;
                        break;
                    }
                }
            }
        }
        if (found == null) {
            selPath = null;
            selRow = null;
            selRowIndex = -1;
            target = VoidcraftProgramLayout.append(rows, lines);
        } else {
            selKind = found.kind;
            selRow = found.row;
            selRowIndex = found.rowIndex;
            target = VoidcraftProgramLayout.targetFor(found);
        }
    }

    private void select(Line line) {
        if (line == null) {
            selPath = null;
        } else {
            selPath = line.row.path.clone();
            selKind = line.kind;
        }
        kindOverride.clear();
        resolveSelection();
        rebuildInspector();
    }

    private boolean isSelected(Line line) {
        return selPath != null && line.kind == selKind && Arrays.equals(line.row.path, selPath);
    }

    private IWidget createLine(Line line) {
        final ParentWidget<?> w = new ParentWidget<>();
        w.size(LINE_W, LINE_H);
        // the gutter line number, the loop rails, and the insertion cursor (drawn under the line)
        final int railX = GUTTER;
        w.background((IDrawable) (ctx, x, y, width, height, theme) -> {
            for (int k = 0; k < line.rails.size(); k++) {
                int c = VoidcraftProgramLayout.categoryOf(line.rails.get(k)).color;
                new Rectangle().color(c)
                    .draw(ctx, x + railX + k * RAIL, y, 4, height, theme);
            }
        });
        w.overlay((IDrawable) (ctx, x, y, width, height, theme) -> {
            if (line.key.equals(target.cursorKey)) {
                int cx = x + railX + line.rails.size() * RAIL;
                new Rectangle().color(C_CURSOR)
                    .draw(ctx, cx, y + height - 2, Math.max(8, width - (cx - x) - 52), 2, theme);
            }
        });
        // the whole line selects it (the block and its pills sit on top)
        w.child(new ButtonWidget<>().onMousePressed(mb -> {
            select(line);
            return true;
        })
            .disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .hoverBackground(new Rectangle().color(0x14FFFFFF))
            .pos(0, 0)
            .size(LINE_W, LINE_H));
        int indent = railX + line.rails.size() * RAIL;
        if (line.kind == LineKind.BLOCK) {
            w.child(
                new TextWidget<>(IKey.str(String.valueOf(line.rowIndex + 1))).color(C_DIM)
                    .shadow(false)
                    .scale(0.75F)
                    .textAlign(Alignment.CenterRight)
                    .pos(0, 5)
                    .size(GUTTER - 4, 7));
            w.child(createBlock(line, indent));
            w.child(createActions(line, w));
        } else if (line.kind == LineKind.FOOT) {
            int c = VoidcraftProgramLayout.categoryOf(line.row.label).color;
            w.child(new ButtonWidget<>().onMousePressed(mb -> {
                select(line);
                return true;
            })
                .disableThemeBackground(true)
                .disableHoverThemeBackground(true)
                .background(
                    new Rectangle().color(c)
                        .cornerRadius(2),
                    selectionOutline(line))
                .hoverBackground(
                    new Rectangle().color(c)
                        .cornerRadius(2),
                    new Rectangle().color(C_HOVER)
                        .cornerRadius(2))
                .tooltip(t -> t.add(IKey.str("End of " + line.row.label + " - click to add after the loop")))
                .pos(indent, 3)
                .size(44, 8));
        } else {
            w.child(new ButtonWidget<>().onMousePressed(mb -> {
                select(line);
                return true;
            })
                .disableThemeBackground(true)
                .disableHoverThemeBackground(true)
                .background(
                    new Rectangle().color(C_DIM)
                        .hollow(1),
                    selectionOutline(line))
                .hoverBackground(
                    new Rectangle().color(C_MUTED)
                        .hollow(1))
                .overlay(
                    IKey.str("empty - click to add inside")
                        .color(C_DIM)
                        .shadow(false)
                        .scale(0.75F))
                .pos(indent, 1)
                .size(Math.min(150, LINE_W - indent - 4), LINE_H - 2));
        }
        return w;
    }

    private IDrawable selectionOutline(Line line) {
        return (ctx, x, y, width, height, theme) -> {
            if (isSelected(line)) {
                new Rectangle().color(C_CURSOR)
                    .hollow(1)
                    .cornerRadius(2)
                    .draw(ctx, x - 1, y - 1, width + 2, height + 2, theme);
            }
        };
    }

    /** A block: the rounded body in its category colour, the bold label, and the argument pills. */
    private IWidget createBlock(Line line, int x) {
        USSProgramView.Row row = line.row;
        Category cat = VoidcraftProgramLayout.categoryOf(row.label);
        int labelW = textWidth(row.label, true);
        Flow content = Flow.row();
        content.child(
            new TextWidget<>(
                IKey.str(row.label)
                    .style(EnumChatFormatting.BOLD)).color(cat.textColor)
                        .shadow(cat.textColor == 0xFFFFFFFF)
                        .textAlign(Alignment.CenterLeft)
                        .size(labelW + 1, 10));
        int width = 5 + labelW + 1;
        for (int si = 0; si < row.slots.size(); si++) {
            USSProgramView.Slot slot = row.slots.get(si);
            String joiner = joinerBefore(row, slot);
            if (joiner != null) {
                int jw = textWidth(joiner, false);
                content.child(
                    new TextWidget<>(IKey.str(joiner)).color(cat.textColor)
                        .shadow(false)
                        .textAlign(Alignment.Center)
                        .size(jw, 10));
                width += jw + 3;
            }
            int[] pw = new int[1];
            content.child(createPill(line, slot, pw));
            width += pw[0] + 3;
        }
        width = Math.min(width + 3, LINE_W - x - 52);
        return new ButtonWidget<>().onMousePressed(mb -> {
            select(line);
            return true;
        })
            .disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .background(
                new Rectangle().color(cat.color)
                    .cornerRadius(3),
                selectionOutline(line))
            .hoverBackground(
                new Rectangle().color(cat.color)
                    .cornerRadius(3),
                new Rectangle().color(C_HOVER)
                    .cornerRadius(3),
                selectionOutline(line))
            .tooltip(t -> {
                PaletteEntry entry = VoidcraftProgramLayout.entryOf(row.label);
                t.add(IKey.str("Row " + (line.rowIndex + 1) + ": " + row.label));
                if (entry != null) {
                    t.newLine();
                    t.add(IKey.str(entry.description));
                }
            })
            .child(
                content.childPadding(3)
                    .crossAxisAlignment(Alignment.CrossAxis.CENTER)
                    .pos(5, 2)
                    .size(width - 6, 10))
            .pos(x, 1)
            .size(width, LINE_H - 2);
    }

    /** A word drawn between two pills to make a block read as a sentence ("SEND all * to Nearby"). */
    private static String joinerBefore(USSProgramView.Row row, USSProgramView.Slot slot) {
        if (("SEND".equals(row.label) || "TAKE".equals(row.label))
            && USSProgramDefaults.PARAM_TARGET.equals(slot.label)) {
            return "SEND".equals(row.label) ? "to" : "from";
        }
        if ("WRITE".equals(row.label) && "slot".equals(slot.label)) {
            return "into";
        }
        if ("READ".equals(row.label) && "to".equals(slot.label)) {
            return "into";
        }
        return null;
    }

    /** One argument pill. Clicking it selects the block (the inspector then edits it); an operator pill cycles. */
    private IWidget createPill(Line line, USSProgramView.Slot slot, int[] widthOut) {
        String text;
        int bg;
        int fg;
        if (slot.isOp) {
            text = VoidcraftProgramLayout.opSymbol(slot.display);
            bg = C_OP;
            fg = C_OP_TEXT;
        } else {
            text = pillTextFor(line.row, slot);
            switch (VoidcraftProgramLayout.kindOf(slot.display)) {
                case VAR:
                    bg = C_VAR;
                    fg = C_VAR_TEXT;
                    break;
                case STAT:
                case LOC:
                    bg = C_STAT;
                    fg = C_STAT_TEXT;
                    break;
                default:
                    bg = C_PILL;
                    fg = C_PILL_TEXT;
                    break;
            }
        }
        if (text.length() > 18) {
            text = text.substring(0, 17) + "..";
        }
        int w = textWidth(text, false) * 3 / 4 + 8;
        widthOut[0] = w;
        final String shown = text;
        return new ButtonWidget<>().onMousePressed(mb -> {
            if (slot.isOp) {
                sendAction(condopJson(line.row, nextOp(slot.display)));
            }
            select(line);
            return true;
        })
            .disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .background(
                new Rectangle().color(bg)
                    .cornerRadius(4))
            .hoverBackground(
                new Rectangle().color(bg)
                    .cornerRadius(4),
                new Rectangle().color(0x30000000)
                    .cornerRadius(4))
            .overlay(
                IKey.str(shown)
                    .color(fg)
                    .shadow(false)
                    .scale(0.75F))
            .tooltip(
                t -> t.add(
                    IKey.str(slotTitle(line.row, slot) + (slot.isOp ? " (click to cycle)" : "") + ": " + slot.display)))
            .size(w, 10);
    }

    private static String pillTextFor(USSProgramView.Row row, USSProgramView.Slot slot) {
        if (("SEND".equals(row.label) || "TAKE".equals(row.label)) && USSProgramDefaults.PARAM_AMOUNT.equals(slot.label)
            && "-1".equals(slot.display)) {
            return "all";
        }
        if ("WAIT".equals(row.label) || "STABILIZE".equals(row.label)) {
            return slot.display + " t";
        }
        if ("REPEAT".equals(row.label)) {
            return slot.display + "x";
        }
        if ("WRITE".equals(row.label) && "slot".equals(slot.label)
            || "READ".equals(row.label) && ("from".equals(slot.label) || "to".equals(slot.label))) {
            return "var " + slot.display;
        }
        if (USSCommandRepair.TARGET_SELF.equals(slot.display)) {
            return "Self";
        }
        return VoidcraftProgramLayout.pillText(slot.display);
    }

    private static String nextOp(String op) {
        switch (op) {
            case "EQ":
                return "NEQ";
            case "NEQ":
                return "LT";
            case "LT":
                return "GT";
            default:
                return "EQ";
        }
    }

    /** The hover actions at the right of a block: move up, move down, duplicate, delete. */
    private IWidget createActions(Line line, ParentWidget<?> lineWidget) {
        Flow actions = Flow.row();
        actions.child(actionButton(GuiTextures.MOVE_UP, "Move up", () -> {
            int[] p = line.row.path;
            int[] np = p.clone();
            np[np.length - 1] = Math.max(0, np[np.length - 1] - 1);
            expectSelection(np, LineKind.BLOCK);
            sendAction(moveJson(p, true));
        }))
            .child(actionButton(GuiTextures.MOVE_DOWN, "Move down", () -> {
                int[] p = line.row.path;
                int[] np = p.clone();
                np[np.length - 1] = np[np.length - 1] + 1;
                expectSelection(np, LineKind.BLOCK);
                sendAction(moveJson(p, false));
            }))
            .child(actionButton(GuiTextures.DUPE, "Duplicate", () -> {
                int[] np = line.row.path.clone();
                np[np.length - 1] = np[np.length - 1] + 1;
                expectSelection(np, LineKind.BLOCK);
                sendAction(copyJson(line.row.path));
            }))
            .child(actionButton(GuiTextures.CROSS_TINY, "Delete", () -> {
                expectSelection(null, LineKind.BLOCK);
                sendAction(removeJson(line.row.path));
            }));
        return actions.childPadding(1)
            .setEnabledIf(a -> lineWidget.isBelowMouse() || isSelected(line))
            .right(1)
            .top(2)
            .size(4 * 11 + 3, 11);
    }

    private IWidget actionButton(IDrawable icon, String tip, Runnable run) {
        return new ButtonWidget<>().onMousePressed(mb -> {
            run.run();
            return true;
        })
            .disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .background(
                new Rectangle().color(C_CHIP)
                    .cornerRadius(2))
            .hoverBackground(
                new Rectangle().color(C_CHIP_ON)
                    .cornerRadius(2))
            .overlay(icon)
            .tooltip(t -> t.add(IKey.str(tip)))
            .size(11, 11);
    }

    private void expectSelection(int[] path, LineKind kind) {
        pendingSet = true;
        pendingPath = path;
        pendingKind = kind;
    }

    // endregion

    // region inspector

    private void rebuildInspector() {
        if (inspectorHost == null || !inspectorHost.isValid()) {
            return;
        }
        inspectorHost.removeAll();
        inspectorHost.addChild(buildInspector(), -1);
    }

    private IWidget buildInspector() {
        Flow col = Flow.column();
        col.pos(6, 4)
            .size(LEFT_W - 12, INSP_H - 8)
            .crossAxisAlignment(Alignment.CrossAxis.START)
            .childPadding(2);
        USSProgramView.Row row = selRow;
        if (row == null) {
            col.child(text("Select a block to edit it.", C_MUTED, 1F))
                .child(text("Click a command on the right to add it " + target.description + ".", C_DIM, 0.75F))
                .child(
                    text(
                        "Loops (IF, WHILE, REPEAT): click the header to add inside, the foot bar to add after.",
                        C_DIM,
                        0.75F));
            return col;
        }
        Category cat = VoidcraftProgramLayout.categoryOf(row.label);
        PaletteEntry entry = VoidcraftProgramLayout.entryOf(row.label);
        Flow title = Flow.row();
        title.child(
            new TextWidget<>(
                IKey.str(row.label)
                    .style(EnumChatFormatting.BOLD)).color(cat.textColor)
                        .shadow(cat.textColor == 0xFFFFFFFF)
                        .textAlign(Alignment.Center)
                        .background(
                            new Rectangle().color(cat.color)
                                .cornerRadius(2))
                        .size(textWidth(row.label, true) + 8, 10))
            .child(text("row " + (selRowIndex + 1), C_MUTED, 0.75F))
            .child(text(entry == null ? "" : entry.description, C_DIM, 0.75F))
            .childPadding(5)
            .crossAxisAlignment(Alignment.CrossAxis.CENTER)
            .size(LEFT_W - 12, 10);
        col.child(title);
        if (row.slots.isEmpty()) {
            col.child(text(row.hasBody ? "" : "This block takes no arguments.", C_DIM, 0.75F));
        }
        boolean hasIndex = false;
        for (USSProgramView.Slot slot : row.slots) {
            col.child(fieldRow(row, slot));
            hasIndex |= USSProgramDefaults.PARAM_INDEX.equals(slot.label);
        }
        if ("MOVE".equals(row.label) && !hasIndex && !row.slots.isEmpty() && needsIndex(row.slots.get(0).display)) {
            // PLANET / RIPPLE / SHIP pick one by number: offer the index even before it is set
            col.child(fieldRow(row, new USSProgramView.Slot(USSProgramDefaults.PARAM_INDEX, "0", false)));
        }
        return col;
    }

    private Flow fieldRow(USSProgramView.Row row, USSProgramView.Slot slot) {
        Flow f = Flow.row();
        f.child(text(slotTitle(row, slot), C_MUTED, 0.75F).size(46, 12))
            .childPadding(3)
            .crossAxisAlignment(Alignment.CrossAxis.CENTER)
            .size(LEFT_W - 12, 13);
        String label = slot.label;
        if (slot.isOp) {
            for (String op : new String[] { "EQ", "NEQ", "LT", "GT" }) {
                boolean on = op.equals(slot.display);
                f.child(
                    chip(
                        VoidcraftProgramLayout.opSymbol(op),
                        on ? C_OP_TEXT : C_CHIP,
                        on ? 0xFF2B2105 : C_TEXT,
                        16,
                        () -> sendAction(condopJson(row, op))));
            }
            return f;
        }
        if ("value".equals(label) && "WRITE".equals(row.label) || "left".equals(label) || "right".equals(label)) {
            valuePicker(f, row, slot);
            return f;
        }
        if (USSProgramDefaults.PARAM_TARGET.equals(label)) {
            targetEditor(f, row, slot);
            return f;
        }
        if ("count".equals(label)) {
            f.child(numberField(slot.display, 1, 10_000, 50, text -> sendAction(countJson(row, parseInt(text, 1)))));
            f.child(text("times", C_DIM, 0.75F));
            return f;
        }
        if (USSProgramDefaults.PARAM_AMOUNT.equals(label)) {
            f.child(
                numberField(
                    slot.display,
                    -1,
                    Integer.MAX_VALUE,
                    60,
                    text -> sendAction(paramJson(row, label, text.trim()))));
            f.child(chip("All", C_CHIP, C_TEXT, 22, () -> sendAction(paramJson(row, label, "-1"))));
            f.child(text("-1 = everything", C_DIM, 0.75F));
            return f;
        }
        if (USSProgramDefaults.PARAM_FILTER.equals(label)) {
            f.child(textField(slot.display, 110, "*", text -> sendAction(paramJson(row, label, text))));
            f.child(chip("Any", C_CHIP, C_TEXT, 22, () -> sendAction(paramJson(row, label, "*"))));
            return f;
        }
        if ("ticks".equals(label)) {
            f.child(
                numberField(
                    slot.display,
                    1,
                    Integer.MAX_VALUE,
                    60,
                    text -> sendAction(paramJson(row, label, text.trim()))));
            f.child(text(IKey.dynamic(() -> secondsOf(slot.display)), C_DIM, 0.75F));
            return f;
        }
        // index / slot / from / to: a number
        int max = USSProgramDefaults.PARAM_INDEX.equals(label) ? 1024 : 255;
        f.child(numberField(slot.display, 0, max, 50, text -> sendAction(paramJson(row, label, text.trim()))));
        if (!USSProgramDefaults.PARAM_INDEX.equals(label)) {
            f.child(text("USS variable slot 0-255", C_DIM, 0.75F));
        }
        return f;
    }

    private static boolean needsIndex(String target) {
        return USSProgramDefaults.TARGET_PLANET.equals(target) || USSProgramDefaults.TARGET_RIPPLE.equals(target)
            || USSProgramDefaults.TARGET_SHIP.equals(target);
    }

    private static String secondsOf(String ticks) {
        try {
            long t = Long.parseLong(ticks.trim());
            return "= " + (t / 20.0) + " s";
        } catch (NumberFormatException e) {
            return "";
        }
    }

    /** A target: the MOVE menu, or a free name / index with quick chips (Nearby / Self). */
    private void targetEditor(Flow f, USSProgramView.Row row, USSProgramView.Slot slot) {
        if ("MOVE".equals(row.label)) {
            DropDownMenu dd = new DropDownMenu();
            String[][] targets = VoidcraftProgramLayout.moveTargets();
            int sel = -1;
            for (int i = 0; i < targets.length; i++) {
                final String value = targets[i][0];
                dd.addChoice(menu -> sendAction(paramJson(row, USSProgramDefaults.PARAM_TARGET, value)), targets[i][1]);
                if (value.equals(slot.display)) {
                    sel = i;
                }
            }
            if (sel < 0 && !slot.display.isEmpty()) {
                dd.addChoice(menu -> {}, slot.display);
                sel = targets.length;
            }
            dd.setSelectedIndex(sel);
            f.child(
                dd.size(100, 12)
                    .tooltip(t -> t.add(IKey.str("Where the craft flies"))));
            f.child(text("or", C_DIM, 0.75F));
            f.child(
                textField(
                    sel < targets.length ? "" : slot.display,
                    70,
                    "name / var",
                    text -> sendAction(paramJson(row, USSProgramDefaults.PARAM_TARGET, text))));
            return;
        }
        boolean repair = "REPAIR".equals(row.label);
        String quick = repair ? USSCommandRepair.TARGET_SELF : USSProgramDefaults.TARGET_NEARBY;
        f.child(
            textField(
                slot.display,
                110,
                repair ? "fleet index or name" : "ship index or name",
                text -> sendAction(paramJson(row, USSProgramDefaults.PARAM_TARGET, text))));
        f.child(
            chip(
                repair ? "Self" : "Nearby",
                quick.equals(slot.display) ? C_CHIP_ON : C_CHIP,
                C_TEXT,
                34,
                () -> sendAction(paramJson(row, USSProgramDefaults.PARAM_TARGET, quick))));
    }

    /** A value: the kind chips (text / var / stat / here) and the editor of the chosen kind. */
    private void valuePicker(Flow f, USSProgramView.Row row, USSProgramView.Slot slot) {
        String label = slot.label;
        ValueKind current = kindOverride.containsKey(label) ? kindOverride.get(label)
            : VoidcraftProgramLayout.kindOf(slot.display);
        String[] names = { "text", "var", "stat", "here" };
        ValueKind[] kinds = { ValueKind.TEXT, ValueKind.VAR, ValueKind.STAT, ValueKind.LOC };
        for (int i = 0; i < kinds.length; i++) {
            final ValueKind k = kinds[i];
            boolean on = k == current;
            int bg = !on ? C_CHIP : k == ValueKind.VAR ? C_VAR : k == ValueKind.TEXT ? C_CHIP_ON : C_STAT;
            f.child(chip(names[i], bg, on ? 0xFFFFFFFF : C_MUTED, 22, () -> {
                if (k == ValueKind.LOC) {
                    kindOverride.remove(label);
                    sendAction(valueLocJson(row, label));
                } else {
                    kindOverride.put(label, k);
                    rebuildInspector();
                }
            }));
        }
        boolean sameKind = current == VoidcraftProgramLayout.kindOf(slot.display);
        switch (current) {
            case VAR:
                f.child(
                    numberField(
                        sameKind ? String.valueOf(VoidcraftProgramLayout.refNumber(slot.display)) : "",
                        0,
                        255,
                        40,
                        text -> {
                            kindOverride.remove(label);
                            sendAction(valueVarJson(row, label, parseInt(text, 0)));
                        }));
                f.child(text("slot 0-255", C_DIM, 0.75F));
                break;
            case STAT: {
                DropDownMenu dd = new DropDownMenu();
                USSShipStat[] stats = USSShipStat.values();
                int sel = sameKind ? VoidcraftProgramLayout.refNumber(slot.display) : -1;
                int selIndex = -1;
                for (int i = 0; i < stats.length; i++) {
                    final USSShipStat stat = stats[i];
                    dd.addChoice(menu -> {
                        kindOverride.remove(label);
                        sendAction(valueStatJson(row, label, stat.getId()));
                    }, VoidcraftProgramLayout.statLabel(stat));
                    if (stat.getId() == sel) {
                        selIndex = i;
                    }
                }
                dd.setSelectedIndex(selIndex);
                f.child(
                    dd.size(104, 12)
                        .tooltip(t -> t.add(IKey.str("A live value of the craft, read when the block runs"))));
                break;
            }
            case LOC:
                f.child(text("the craft's current location", C_STAT_TEXT, 0.75F));
                break;
            default:
                f.child(textField(sameKind ? slot.display : "", 100, "text or number", text -> {
                    kindOverride.remove(label);
                    sendAction(valueTextJson(row, label, text));
                }));
                break;
        }
    }

    // endregion

    // region palette

    private IWidget createPalette() {
        Flow col = Flow.column();
        col.pos(PAL_X, TOP)
            .size(PAL_W, H - TOP - 16)
            .crossAxisAlignment(Alignment.CrossAxis.START)
            .childPadding(1);
        List<List<PaletteEntry>> groups = VoidcraftProgramLayout.palette();
        for (int g = 0; g < groups.size(); g++) {
            Category cat = Category.values()[g];
            col.child(text(cat.title, C_MUTED, 0.75F).size(PAL_W, 8));
            Flow chips = Flow.row();
            chips.childPadding(2)
                .size(PAL_W, 13);
            for (PaletteEntry e : groups.get(g)) {
                chips.child(paletteChip(e, cat));
            }
            col.child(chips);
        }
        col.child(text("Presets (replace the program)", C_MUTED, 0.75F).size(PAL_W, 10));
        Flow presetRow = Flow.row();
        presetRow.childPadding(2)
            .size(PAL_W, 13);
        int used = 0;
        for (String[] preset : PRESETS) {
            if (caps != null && !caps.allowsPreset(preset[1])) {
                continue;
            }
            int w = textWidth(preset[0], false) * 3 / 4 + 8;
            if (used + w > PAL_W) {
                col.child(presetRow);
                presetRow = Flow.row();
                presetRow.childPadding(2)
                    .size(PAL_W, 13);
                used = 0;
            }
            used += w + 2;
            boolean clear = "clear".equals(preset[1]);
            presetRow.child(chip(preset[0], clear ? C_CLEAR : C_CHIP, C_TEXT, w, () -> {
                expectSelection(null, LineKind.BLOCK);
                sendAction(applyPresetJson(preset[1]));
            }));
        }
        col.child(presetRow);
        return col;
    }

    private IWidget paletteChip(PaletteEntry e, Category cat) {
        boolean live = e.availableTo(caps);
        int w = textWidth(e.chip, true) + 7;
        String stat = e.commandId >= 0 ? source.getCommandStatLine(e.commandId) : "";
        return new ButtonWidget<>().onMousePressed(mb -> {
            if (live) {
                insertBlock(e.label);
            }
            return true;
        })
            .disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .background(
                new Rectangle().color(live ? cat.color : C_OFF)
                    .cornerRadius(3))
            .hoverBackground(
                new Rectangle().color(live ? cat.color : C_OFF)
                    .cornerRadius(3),
                new Rectangle().color(live ? C_HOVER : 0)
                    .cornerRadius(3))
            .overlay(
                IKey.str(e.chip)
                    .style(EnumChatFormatting.BOLD)
                    .color(live ? cat.textColor : C_OFF_TEXT)
                    .shadow(live && cat.textColor == 0xFFFFFFFF))
            .tooltip(t -> {
                t.add(IKey.str(e.description));
                if (!live) {
                    t.newLine();
                    t.add(IKey.str(EnumChatFormatting.RED + e.missing));
                } else {
                    if (stat != null && !stat.isEmpty()) {
                        t.newLine();
                        t.add(IKey.str(EnumChatFormatting.GRAY + stat));
                    }
                    t.newLine();
                    t.add(IKey.str(EnumChatFormatting.DARK_GRAY + "Click to add " + target.description));
                }
            })
            .size(w, 13);
    }

    private void insertBlock(String label) {
        String spec = SPECS.get(label);
        if (spec == null) {
            return;
        }
        Target t = target;
        expectSelection(t.insertedPath(), LineKind.BLOCK);
        JsonObject o = new JsonObject();
        o.addProperty("op", "insert");
        o.add("path", pathArray(t.listPath));
        o.addProperty("index", t.index);
        o.add(
            "node",
            new JsonParser().parse(spec)
                .getAsJsonObject());
        sendAction(o.toString());
    }

    // endregion

    // region small widgets

    private static TextWidget<?> text(String s, int color, float scale) {
        return text(IKey.str(s), color, scale);
    }

    private static TextWidget<?> text(IKey key, int color, float scale) {
        TextWidget<?> t = new TextWidget<>(key);
        t.color(color)
            .shadow(false)
            .scale(scale)
            .textAlign(Alignment.CenterLeft);
        return t;
    }

    private static IWidget chip(String label, int bg, int fg, int width, Runnable onClick) {
        return new ButtonWidget<>().onMousePressed(mb -> {
            onClick.run();
            return true;
        })
            .disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .background(
                new Rectangle().color(bg)
                    .cornerRadius(2))
            .hoverBackground(
                new Rectangle().color(bg)
                    .cornerRadius(2),
                new Rectangle().color(C_HOVER)
                    .cornerRadius(2))
            .overlay(
                IKey.str(label)
                    .color(fg)
                    .shadow(false)
                    .scale(0.75F))
            .size(width, 11);
    }

    /** A text field that applies its text when it loses focus (Enter / click away), if the text changed. */
    private static IWidget textField(String initial, int width, String hint, Consumer<String> apply) {
        final String[] value = { initial == null ? "" : initial };
        TextFieldWidget field = new TextFieldWidget();
        field.value(new StringValue.Dynamic(() -> value[0], text -> {
            String t = text == null ? "" : text;
            if (!t.equals(value[0])) {
                value[0] = t;
                apply.accept(t);
            }
        }))
            .setTextColor(C_TEXT)
            .hintText(hint)
            .hintColor(C_DIM)
            .disableThemeBackground(true)
            .background(
                new Rectangle().color(C_FIELD),
                new Rectangle().color(C_EDGE)
                    .hollow(1))
            .size(width, 12);
        return field;
    }

    private static IWidget numberField(String initial, long min, long max, int width, Consumer<String> apply) {
        final String[] value = { initial == null ? "" : initial };
        TextFieldWidget field = new TextFieldWidget();
        field.setValidator(text -> {
            String t = text == null ? "" : text.trim();
            if (t.isEmpty() || "-".equals(t) && min < 0) {
                return t;
            }
            try {
                long v = Long.parseLong(t);
                return String.valueOf(Math.max(min, Math.min(max, v)));
            } catch (NumberFormatException e) {
                return value[0];
            }
        });
        field.value(new StringValue.Dynamic(() -> value[0], text -> {
            String t = text == null ? "" : text.trim();
            if (!t.isEmpty() && !"-".equals(t) && !t.equals(value[0])) {
                value[0] = t;
                apply.accept(t);
            }
        }))
            .setTextColor(C_TEXT)
            .disableThemeBackground(true)
            .background(
                new Rectangle().color(C_FIELD),
                new Rectangle().color(C_EDGE)
                    .hollow(1))
            .size(width, 12);
        return field;
    }

    private static int parseInt(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** A friendly field name for a slot. */
    private static String slotTitle(USSProgramView.Row row, USSProgramView.Slot slot) {
        switch (slot.label) {
            case "left":
                return "if";
            case "op":
                return "is";
            case "right":
                return "than / to";
            case "slot":
                return "into slot";
            case "from":
                return "from slot";
            case "to":
                return "into slot";
            case "count":
                return "repeat";
            case "ticks":
                return "duration";
            default:
                return slot.label;
        }
    }

    /**
     * An estimate of the Minecraft font's text width (the layout runs on both sides, so the client font renderer
     * is not available): 6 px per character, less for the narrow glyphs; bold adds a pixel per character.
     */
    static int textWidth(String s, boolean bold) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int cw;
            switch (c) {
                case 'i':
                case '.':
                case ',':
                case ':':
                case ';':
                case '!':
                case '|':
                case '\'':
                    cw = 2;
                    break;
                case 'l':
                case '`':
                    cw = 3;
                    break;
                case 'I':
                case 't':
                case ' ':
                case '[':
                case ']':
                case '(':
                case ')':
                case '*':
                    cw = 4;
                    break;
                case 'f':
                case 'k':
                case '<':
                case '>':
                    cw = 5;
                    break;
                default:
                    cw = 6;
            }
            w += cw + (bold ? 1 : 0);
        }
        return Math.max(0, w - 1);
    }

    // endregion

    // region action JSON (one C2S action = one edit)

    private void sendAction(String json) {
        syncManager.callSyncedAction("uss.action", buf -> {
            try {
                buf.writeStringToBuffer(json);
            } catch (IOException e) {
                // payload too large / bad — the action is dropped
            }
        });
    }

    private static JsonArray pathArray(int[] path) {
        JsonArray a = new JsonArray();
        for (int v : path) {
            a.add(new JsonPrimitive(v));
        }
        return a;
    }

    private static JsonObject at(String op, int[] path) {
        JsonObject o = new JsonObject();
        o.addProperty("op", op);
        o.add("path", pathArray(path));
        return o;
    }

    private static String paramJson(USSProgramView.Row row, String key, String value) {
        JsonObject o = at("param", row.path);
        o.addProperty("key", key);
        o.addProperty("value", value);
        return o.toString();
    }

    /** A value edit: the WRITE value (a param) or a condition side. */
    private static JsonObject valueAction(USSProgramView.Row row, String label) {
        if ("left".equals(label) || "right".equals(label)) {
            JsonObject o = at("cond", row.path);
            o.addProperty("side", "left".equals(label) ? 0 : 1);
            return o;
        }
        JsonObject o = at("param", row.path);
        o.addProperty("key", "value");
        return o;
    }

    private static boolean isCondition(String label) {
        return "left".equals(label) || "right".equals(label);
    }

    private static String valueTextJson(USSProgramView.Row row, String label, String text) {
        JsonObject o = valueAction(row, label);
        o.addProperty(isCondition(label) ? "lit" : "value", text);
        return o.toString();
    }

    private static String valueVarJson(USSProgramView.Row row, String label, int slot) {
        JsonObject o = valueAction(row, label);
        o.addProperty("var", Math.max(0, Math.min(255, slot)));
        return o.toString();
    }

    private static String valueStatJson(USSProgramView.Row row, String label, int stat) {
        JsonObject o = valueAction(row, label);
        o.addProperty("stat", stat);
        return o.toString();
    }

    private static String valueLocJson(USSProgramView.Row row, String label) {
        JsonObject o = valueAction(row, label);
        o.addProperty("loc", true);
        return o.toString();
    }

    private static String countJson(USSProgramView.Row row, int value) {
        JsonObject o = at("count", row.path);
        o.addProperty("value", value);
        return o.toString();
    }

    private static String condopJson(USSProgramView.Row row, String op) {
        JsonObject o = at("condop", row.path);
        o.addProperty("operator", op); // "op" is the action discriminator — the operator goes under "operator"
        return o.toString();
    }

    private static String removeJson(int[] path) {
        return at("remove", path).toString();
    }

    private static String copyJson(int[] path) {
        return at("copy", path).toString();
    }

    private static String moveJson(int[] path, boolean up) {
        JsonObject o = at("move", path);
        o.addProperty("up", up);
        return o.toString();
    }

    private static String applyPresetJson(String preset) {
        JsonObject o = new JsonObject();
        o.addProperty("op", "apply");
        o.addProperty("preset", preset);
        return o.toString();
    }

    // endregion

}
