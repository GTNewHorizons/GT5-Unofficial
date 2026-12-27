package tectech.voidcraft.gui;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.List;
import java.util.function.IntFunction;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.serialization.ByteBufAdapters;
import com.cleanroommc.modularui.value.sync.GenericSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;

import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.common.gui.modularui.multiblock.base.TTMultiblockBaseGui;
import tectech.voidcraft.machine.AssemblerReadout;
import tectech.voidcraft.machine.MTEAssemblerBase;
import tectech.voidcraft.render.AssemblerScreenHologram;

/**
 * The Voidcraft / Voidbase Assembler controller screen: the standard TecTech machine screen, widened, with the
 * terminal replaced by a live view of the build volume.
 *
 * <ul>
 * <li>Left: a turning hologram of the build (drag to turn it), the assembler's status, the build's size and what
 * digitizing it costs.</li>
 * <li>Right: the build's stats — each with a tooltip that breaks it down by source part — then every problem that
 * keeps it from being digitized and the warnings that don't, plus the assembly bay's own structure errors.</li>
 * </ul>
 *
 * <p>
 * The server rebuilds the readout from a fresh scan once a second ({@link MTEAssemblerBase#readout()}); the client
 * computes the stats from the synced build ({@link AssemblerScreenView}).
 */
public class AssemblerGui extends TTMultiblockBaseGui<MTEAssemblerBase> {

    /** The hologram column's width, added to the standard screen width. */
    private static final int HOLO_COLUMN_W = 128;
    private static final int COLUMN_GAP = 4;
    /** The terminal row's height (the standard is 94 with the player inventory). */
    private static final int ROW_H = 150;
    private static final int HOLO_H = 108;

    /** Fixed row slots: the list shows as many as the current view fills. */
    private static final int STAT_SLOTS = 24;
    private static final int PROBLEM_SLOTS = 16;

    private static final int LIST_W = 182;
    private static final int ROW_TEXT_W = LIST_W - 8;

    private ReadoutSyncValue readoutSyncer;
    private IntSyncValue progressSyncer;

    private AssemblerReadout viewOf;
    private AssemblerScreenView view;

    public AssemblerGui(MTEAssemblerBase multiblock) {
        super(multiblock);
    }

    /** The readout as an NBT-synced value (server: the machine's readout; client: the last one received). */
    private static final class ReadoutSyncValue extends GenericSyncValue<AssemblerReadout, ReadoutSyncValue> {

        ReadoutSyncValue(java.util.function.Supplier<AssemblerReadout> getter) {
            super(
                AssemblerReadout.class,
                getter,
                null,
                ByteBufAdapters.makeAdapter(
                    buf -> AssemblerReadout.readFromNBT(buf.readNBTTagCompoundFromBuffer()),
                    (buf, readout) -> buf.writeNBTTagCompoundToBuffer(readout.writeToNBT()),
                    AssemblerReadout::equals),
                null,
                false);
        }
    }

    @Override
    protected void registerSyncValues(PanelSyncManager syncManager) {
        super.registerSyncValues(syncManager);
        readoutSyncer = new ReadoutSyncValue(multiblock::readout);
        progressSyncer = new IntSyncValue(multiblock::digitizeProgressPermille);
        syncManager.syncValue("vc_readout", readoutSyncer);
        syncManager.syncValue("vc_progress", progressSyncer);
    }

    /** The view of the current readout (rebuilt when a new one arrives). */
    private AssemblerScreenView view() {
        AssemblerReadout readout = readoutSyncer == null ? null : readoutSyncer.getValue();
        if (readout == null) {
            readout = AssemblerReadout.empty();
        }
        if (readout != viewOf || view == null) {
            view = AssemblerScreenView.of(readout);
            viewOf = readout;
        }
        return view;
    }

    // region layout

    @Override
    protected int getBasePanelWidth() {
        return super.getBasePanelWidth() + HOLO_COLUMN_W + COLUMN_GAP;
    }

    @Override
    protected int getBasePanelHeight() {
        return super.getBasePanelHeight() + getTerminalRowHeight() - super.getTerminalRowHeight();
    }

    @Override
    protected int getTerminalRowWidth() {
        return super.getTerminalRowWidth() + HOLO_COLUMN_W + COLUMN_GAP;
    }

    @Override
    protected int getTerminalRowHeight() {
        return Math.max(ROW_H, super.getTerminalRowHeight());
    }

    @Override
    protected Flow createTerminalRow(ModularPanel panel, PanelSyncManager syncManager) {
        return Flow.row()
            .size(getTerminalRowWidth(), getTerminalRowHeight())
            .child(createHologramColumn())
            .child(createReadoutColumn(syncManager));
    }

    // endregion

    // region hologram column

    private IWidget createHologramColumn() {
        int h = getTerminalRowHeight();
        return new ParentWidget<>().size(HOLO_COLUMN_W, h)
            .marginRight(COLUMN_GAP)
            .widgetTheme(GTWidgetThemes.BACKGROUND_TERMINAL)
            .child(
                new HologramWidget().pos(2, 2)
                    .size(HOLO_COLUMN_W - 4, HOLO_H)
                    .tooltip(t -> t.addLine(IKey.str(translateToLocal("tt.voidcraft.gui.assembler.hologram")))))
            .child(text(() -> statusLine(), () -> view().statusColor, 5, HOLO_H + 6))
            .child(text(() -> view().summary, () -> AssemblerScreenView.C_LABEL, 5, HOLO_H + 18))
            .child(text(() -> view().cost, () -> AssemblerScreenView.C_LABEL, 5, HOLO_H + 30));
    }

    private String statusLine() {
        AssemblerScreenView v = view();
        if (v.readout.status == AssemblerReadout.Status.DIGITIZING) {
            return translateToLocalFormatted(
                "tt.voidcraft.gui.assembler.status.digitizing_pct",
                progressSyncer == null ? 0 : progressSyncer.getIntValue() / 10);
        }
        return v.status;
    }

    private static IWidget text(java.util.function.Supplier<String> value, java.util.function.IntSupplier color, int x,
        int y) {
        return new TextWidget<>(IKey.dynamic(value)).color(color)
            .shadow(false)
            .textAlign(Alignment.CenterLeft)
            .scale(0.85F)
            .pos(x, y)
            .size(HOLO_COLUMN_W - 8, 10);
    }

    /** The turning hologram of the build; dragging turns it by hand until the screen is reopened. */
    private final class HologramWidget extends Widget<HologramWidget> implements Interactable {

        private static final float SPIN_DEG_PER_MS = 360.0F / 18_000.0F;

        private float yaw = 30.0F;
        private float pitch = 25.0F;
        private boolean manual;
        private int dragX, dragY;
        private float dragYaw, dragPitch;
        private long lastFrame;

        @Override
        public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
            super.draw(context, widgetTheme);
            long now = System.currentTimeMillis();
            if (!manual && lastFrame != 0L) {
                yaw = (yaw + (now - lastFrame) * SPIN_DEG_PER_MS) % 360.0F;
            }
            lastFrame = now;
            AssemblerScreenView v = view();
            AssemblerScreenHologram.draw(v.readout.build(), getArea().w(), getArea().h(), yaw, pitch, v.hasProblems());
        }

        @Override
        public @NotNull Result onMousePressed(int mouseButton) {
            if (mouseButton != 0) {
                return Result.IGNORE;
            }
            manual = true;
            dragX = getContext().getAbsMouseX();
            dragY = getContext().getAbsMouseY();
            dragYaw = yaw;
            dragPitch = pitch;
            return Result.SUCCESS;
        }

        @Override
        public void onMouseDrag(int mouseButton, long timeSinceClick) {
            yaw = dragYaw + (getContext().getAbsMouseX() - dragX) * 1.5F;
            pitch = Math.max(-89.0F, Math.min(89.0F, dragPitch + (getContext().getAbsMouseY() - dragY) * 1.5F));
        }
    }

    // endregion

    // region readout column

    private IWidget createReadoutColumn(PanelSyncManager syncManager) {
        int h = getTerminalRowHeight();
        ListWidget<IWidget, ?> list = new ListWidget<>();
        list.size(LIST_W, h - 8)
            .pos(4, 4)
            .crossAxisAlignment(Alignment.CrossAxis.START)
            .collapseDisabledChild();
        list.child(header("tt.voidcraft.gui.assembler.stats", () -> !view().stats.isEmpty()));
        for (int i = 0; i < STAT_SLOTS; i++) {
            list.child(statRow(i));
        }
        list.child(header("tt.voidcraft.gui.assembler.problems", () -> !view().problems.isEmpty()));
        list.child(createShutdownReasonWidget(syncManager));
        list.child(createStructureErrorWidget(syncManager));
        for (int i = 0; i < PROBLEM_SLOTS; i++) {
            list.child(problemRow(i));
        }
        return new ParentWidget<>().size(getTerminalRowWidth() - HOLO_COLUMN_W - COLUMN_GAP, h)
            .widgetTheme(GTWidgetThemes.BACKGROUND_TERMINAL)
            .child(list);
    }

    private static IWidget header(String key, java.util.function.BooleanSupplier shown) {
        return new TextWidget<>(IKey.str(translateToLocal(key))).color(AssemblerScreenView.C_INFO)
            .shadow(false)
            .textAlign(Alignment.CenterLeft)
            .size(ROW_TEXT_W, 11)
            .setEnabledIf(w -> shown.getAsBoolean());
    }

    /** The i-th stat row: label left, value right, the source breakdown as its tooltip. */
    private IWidget statRow(int index) {
        IntFunction<AssemblerScreenView.StatRow> row = i -> {
            List<AssemblerScreenView.StatRow> rows = view().stats;
            return i < rows.size() ? rows.get(i) : null;
        };
        int labelW = ROW_TEXT_W * 5 / 9;
        return new ParentWidget<>().size(ROW_TEXT_W, 10)
            .setEnabledIf(w -> row.apply(index) != null)
            .child(new TextWidget<>(IKey.dynamic(() -> {
                AssemblerScreenView.StatRow r = row.apply(index);
                return r == null ? "" : r.label;
            })).color(AssemblerScreenView.C_LABEL)
                .shadow(false)
                .textAlign(Alignment.CenterLeft)
                .pos(0, 0)
                .size(labelW, 10)
                .tooltipBuilder(t -> statTooltip(t, row.apply(index)))
                .tooltipAutoUpdate(true))
            .child(new TextWidget<>(IKey.dynamic(() -> {
                AssemblerScreenView.StatRow r = row.apply(index);
                return r == null ? "" : r.value;
            })).color(() -> {
                AssemblerScreenView.StatRow r = row.apply(index);
                return r == null ? AssemblerScreenView.C_VALUE : r.color;
            })
                .shadow(false)
                .textAlign(Alignment.CenterRight)
                .pos(labelW, 0)
                .size(ROW_TEXT_W - labelW, 10)
                .tooltipBuilder(t -> statTooltip(t, row.apply(index)))
                .tooltipAutoUpdate(true));
    }

    private static void statTooltip(com.cleanroommc.modularui.screen.RichTooltip tooltip,
        AssemblerScreenView.StatRow row) {
        if (row == null) {
            return;
        }
        for (String line : row.tooltip) {
            tooltip.addLine(IKey.str(line));
        }
    }

    /** The i-th problem or warning line (wrapped to the column). */
    private IWidget problemRow(int index) {
        IntFunction<AssemblerScreenView.Line> line = i -> {
            List<AssemblerScreenView.Line> lines = view().problems;
            return i < lines.size() ? lines.get(i) : null;
        };
        return new TextWidget<>(IKey.dynamic(() -> {
            AssemblerScreenView.Line l = line.apply(index);
            return l == null ? "" : l.text;
        })).color(() -> {
            AssemblerScreenView.Line l = line.apply(index);
            return l == null ? AssemblerScreenView.C_VALUE : l.color;
        })
            .shadow(false)
            .textAlign(Alignment.TopLeft)
            .width(ROW_TEXT_W)
            .marginBottom(2)
            .setEnabledIf(w -> line.apply(index) != null);
    }

    // endregion
}
