package gregtech.common.gui.modularui.singleblock;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;

import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.api.recipe.BasicUIProperties;
import gregtech.common.gui.modularui.singleblock.base.MTEBasicMachineBaseGui;
import gregtech.common.modularui2.widget.builder.ItemSlotGridBuilder;
import gregtech.common.tileentities.machines.basic.MTEQuarry;
import gregtech.common.tileentities.machines.basic.MTEQuarry.Phase;
import gregtech.common.tileentities.machines.basic.QuarryArea;

public final class MTEQuarryGui extends MTEBasicMachineBaseGui<MTEQuarry> {

    private static final String KEY = "GT5U.gui.quarry.";
    private static final Pattern DIGITS = Pattern.compile("[0-9]*");

    public MTEQuarryGui(MTEQuarry machine, BasicUIProperties properties) {
        super(machine, properties);
    }

    @Override
    protected boolean supportsMuffler() {
        return false;
    }

    @Override
    protected boolean supportsChargerSlot() {
        return false;
    }

    @Override
    protected boolean doesAddSpecialSlot() {
        return false;
    }

    @Override
    protected int getBasePanelHeight() {
        return 210;
    }

    @Override
    protected int getContentPaddingHorizontal() {
        return 0;
    }

    @Override
    protected Flow createItemRecipeArea(ModularPanel panel, PanelSyncManager sync) {
        IntSyncValue input = new IntSyncValue(() -> (int) baseMetaTileEntity.getAverageElectricInput());
        sync.syncValue("quarryInput", input);
        IntSyncValue progress = new IntSyncValue(machine::progressPercent);
        sync.syncValue("quarryProgress", progress);
        Flow fields = Flow.column()
            .coverChildren()
            .childPadding(2)
            .child(
                field(
                    "width",
                    machine::maxSide,
                    () -> machine.area()
                        .width(),
                    n -> machine.configure(
                        n,
                        machine.area()
                            .length(),
                        machine.area()
                            .depth())))
            .child(
                field(
                    "length",
                    machine::maxSide,
                    () -> machine.area()
                        .length(),
                    n -> machine.configure(
                        machine.area()
                            .width(),
                        n,
                        machine.area()
                            .depth())))
            .child(
                field(
                    "depth",
                    () -> QuarryArea.MAX_DEPTH,
                    () -> machine.area()
                        .depth(),
                    n -> machine.configure(
                        machine.area()
                            .width(),
                        machine.area()
                            .length(),
                        n)));
        Flow buttons = Flow.column()
            .coverChildren()
            .childPadding(4)
            .child(button("rotate", machine::rotate, true))
            .child(
                new ParentWidget<>().coverChildren()
                    .child(button("start", machine::start, true))
                    .child(button("reset", machine::reset, false)));
        Flow status = Flow.column()
            .size(9 * SLOT_SIZE, 26)
            .widgetTheme(GTWidgetThemes.BACKGROUND_TERMINAL)
            .mainAxisAlignment(Alignment.MainAxis.CENTER)
            .childPadding(2)
            .child(
                IKey.dynamic(
                    () -> machine.statusText()
                        .getUnformattedText())
                    .asWidget()
                    .widgetTheme(GTWidgetThemes.DISPLAY_TEXT_WHITE))
            .child(
                IKey.dynamic(
                    () -> StatCollector
                        .translateToLocalFormatted(KEY + "progress", input.getIntValue(), progress.getIntValue()))
                    .asWidget()
                    .widgetTheme(GTWidgetThemes.DISPLAY_TEXT_WHITE));
        return Flow.column()
            .coverChildren()
            .horizontalCenter()
            .crossAxisAlignment(Alignment.CrossAxis.START)
            .childPadding(3)
            .child(
                Flow.row()
                    .coverChildren()
                    .childPadding(6)
                    .child(fields)
                    .child(buttons))
            .child(status)
            .child(
                new ItemSlotGridBuilder(machine.inventoryHandler, sync).size(9, 1)
                    .indexOffset(machine.getOutputSlot())
                    .slotGroupKey("quarryOutput")
                    .canPut(false)
                    .build());
    }

    private Flow field(String label, LongSupplier limit, IntSupplier get, IntConsumer set) {
        return Flow.row()
            .coverChildren()
            .childPadding(3)
            .child(
                IKey.lang(KEY + label)
                    .alignment(Alignment.CenterLeft)
                    .asWidget()
                    .size(36, 14))
            .child(
                new ParentWidget<>().size(28, 14)
                    .child(
                        IKey.dynamic(() -> String.valueOf(get.getAsInt()))
                            .alignment(Alignment.CenterLeft)
                            .asWidget()
                            .full()
                            .setEnabledIf(w -> machine.phase() != Phase.SURVEY))
                    .child(new TextFieldWidget() {

                        @Override
                        protected void onTextChanged() {
                            // Allow clearing the field without immediately replacing the empty text with 1
                            if (getText().isEmpty()) return;
                            super.onTextChanged();
                            // The limit may have shortened the text, and deleting past its end throws
                            handler.clampCursors();
                        }
                    }.name(label)
                        .value(new IntSyncValue(get, set).allowC2S())
                        .autoUpdateOnChange(true)
                        .formatAsInteger(true)
                        .numbersInt(() -> 1, limit)
                        .setPattern(DIGITS)
                        .full()
                        .setEnabledIf(w -> machine.phase() == Phase.SURVEY)))
            .child(
                IKey.dynamic(() -> StatCollector.translateToLocalFormatted(KEY + "limit", limit.getAsLong()))
                    .alignment(Alignment.CenterLeft)
                    .asWidget()
                    .size(28, 14)
                    .setEnabledIf(w -> machine.phase() == Phase.SURVEY));
    }

    private ButtonWidget<?> button(String key, Runnable action, boolean survey) {
        return new ButtonWidget<>().name(key)
            .size(45, 18)
            .overlay(IKey.lang(KEY + key))
            .setEnabledIf(w -> survey == (machine.phase() == Phase.SURVEY))
            .syncHandler(
                new InteractionSyncHandler()
                    .setOnMousePressed(mouse -> { if (baseMetaTileEntity.isServerSide()) action.run(); }));
    }
}
