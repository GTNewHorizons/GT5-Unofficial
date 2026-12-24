package gregtech.common.gui.modularui.singleblock;

import static gtPlusPlus.xmod.gregtech.common.tileentities.automation.MTEElectricAutoWorkbench.OUTPUT_SLOT_OFFSET;
import static gtPlusPlus.xmod.gregtech.common.tileentities.automation.MTEElectricAutoWorkbench.PHANTOM_SLOT_OFFSET;
import static gtPlusPlus.xmod.gregtech.common.tileentities.automation.MTEElectricAutoWorkbench.PREVIEW_SLOT;
import static gtPlusPlus.xmod.gregtech.common.tileentities.automation.MTEElectricAutoWorkbench.RESULT_SLOT;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.CycleButtonWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.slot.PhantomItemSlot;

import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.modularui2.GTGuis;
import gtPlusPlus.xmod.gregtech.common.tileentities.automation.MTEElectricAutoWorkbench;

public class MTEElectricAutoWorkbenchGui {

    private final MTEElectricAutoWorkbench machine;

    public MTEElectricAutoWorkbenchGui(MTEElectricAutoWorkbench machine) {
        this.machine = machine;
    }

    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        ModularPanel panel = GTGuis.mteTemplatePanelBuilder(machine, data, syncManager, uiSettings)
            .doesAddGregTechLogo(false)
            .build();

        Flow column = Flow.column()
            .coverChildren()
            .marginTop(4)
            .marginLeft(7);
        column.child(createMainRow().marginBottom(1));

        column.child(
            SlotGroupWidget.builder()
                .matrix("SSSSSSSSS")
                .key(
                    'S',
                    index -> new ItemSlot()
                        .slot(
                            new ModularSlot(machine.inventoryHandler, index + OUTPUT_SLOT_OFFSET)
                                .accessibility(false, true))
                        .backgroundOverlay(GTGuiTextures.SLOT_ITEM_DARK))
                .build());

        panel.child(column);
        return panel;
    }

    private Flow createMainRow() {
        Flow row = Flow.row()
            .coverChildren();

        row.child(
            SlotGroupWidget.builder()
                .matrix("SSS", "SSS", "SSS")
                .key('S', index -> new ItemSlot().slot(new ModularSlot(machine.inventoryHandler, index)))
                .build()
                .marginRight(1));

        ParentWidget<?> phantomGrid = new ParentWidget<>().coverChildren()
            .marginRight(2);
        phantomGrid.child(
            GTGuiTextures.PICTURE_SLOTS_HOLO_3BY3.asWidget()
                .size(54));
        phantomGrid.child(
            SlotGroupWidget.builder()
                .matrix("SSS", "SSS", "SSS")
                .key(
                    'S',
                    index -> new PhantomItemSlot()
                        .slot(new ModularSlot(machine.inventoryHandler, index + PHANTOM_SLOT_OFFSET))
                        .disableThemeBackground(true)
                        .disableHoverThemeBackground(true))
                .build());
        row.child(phantomGrid);

        row.child(createControls());
        return row;
    }

    private Flow createControls() {
        Flow column = Flow.column()
            .size(51, 54);

        Flow topRow = Flow.row()
            .fullWidth()
            .height(18);

        CycleButtonWidget throughputButton = new CycleButtonWidget().marginLeft(2)
            .marginRight(13)
            .value(new IntSyncValue(machine::getThroughput, machine::setThroughput).allowC2S())
            .stateCount(MTEElectricAutoWorkbench.MAX_THROUGHPUT);

        for (int i = 0; i < MTEElectricAutoWorkbench.MAX_THROUGHPUT; i++) {
            throughputButton.stateOverlay(i, GTGuiTextures.OVERLAY_BUTTON_THROUGHPUT[i]);
            String key = "GT5U.gui.tooltip.electric_auto_workbench.throughput." + i;
            throughputButton.tooltipBuilder(i, tooltip -> tooltip.addLine(IKey.lang(key)));
        }
        topRow.child(throughputButton);

        topRow.child(
            new PhantomItemSlot()
                .slot(new ModularSlot(machine.inventoryHandler, PREVIEW_SLOT).accessibility(false, false))
                .backgroundOverlay(GTGuiTextures.OVERLAY_SLOT_ARROW_4));

        Flow middleRow = Flow.row()
            .fullWidth()
            .height(18);

        middleRow.child(
            GTGuiTextures.PICTURE_GT_LOGO_STANDARD.asWidget()
                .marginBottom(1)
                .size(17)
                .marginRight(1));

        middleRow.child(
            GTGuiTextures.PICTURE_WORKBENCH_CIRCLE.asWidget()
                .size(16)
                .marginTop(1)
                .marginRight(3));

        middleRow.child(
            GTGuiTextures.PICTURE_ARROW_WHITE_DOWN.asWidget()
                .size(10, 16)
                .marginTop(1));

        Flow bottomRow = Flow.row()
            .fullWidth()
            .coverChildrenHeight();

        CycleButtonWidget modeButton = new CycleButtonWidget().marginLeft(2)
            .marginRight(13)
            .value(new IntSyncValue(machine::getMode, machine::setMode).allowC2S())
            .stateCount(MTEElectricAutoWorkbench.MAX_MODES);

        for (int i = 0; i < MTEElectricAutoWorkbench.MAX_MODES; i++) {
            modeButton.stateOverlay(i, GTGuiTextures.OVERLAY_BUTTON_MODE[i]);
            String key = "GT5U.gui.tooltip.electric_auto_workbench.mode." + i;
            modeButton.tooltipBuilder(i, tooltip -> tooltip.addLine(IKey.lang(key)));
        }
        bottomRow.child(modeButton);

        bottomRow.child(
            new ItemSlot().slot(new ModularSlot(machine.inventoryHandler, RESULT_SLOT).accessibility(false, true))
                .backgroundOverlay(GTGuiTextures.OVERLAY_SLOT_OUT_STANDARD));

        column.child(topRow);
        column.child(middleRow);
        column.child(bottomRow);
        return column;
    }
}
