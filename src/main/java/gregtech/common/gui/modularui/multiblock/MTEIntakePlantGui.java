package gregtech.common.gui.modularui.multiblock;

import static gregtech.api.metatileentity.BaseTileEntity.TOOLTIP_DELAY;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;

import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.multi.intake.MTEIntakePlant;

public class MTEIntakePlantGui extends MTEMultiBlockBaseGui<MTEIntakePlant> {

    public MTEIntakePlantGui(MTEIntakePlant multiblock) {
        super(multiblock);
    }

    @Override
    protected Flow createRightPanelGapRow(ModularPanel parent, PanelSyncManager syncManager) {
        return super.createRightPanelGapRow(parent, syncManager).child(createConfigButton(syncManager, parent));
    }

    protected ButtonWidget<?> createConfigButton(PanelSyncManager syncManager, ModularPanel parent) {
        IPanelHandler filterPanel = syncManager
            .syncedPanel("filters", true, (_, _) -> openFilterPanel(syncManager, parent));
        return new ButtonWidget<>().size(18, 18)
            .overlay(GuiTextures.GEAR)
            .onMousePressed(d -> {
                filterPanel.togglePanel();
                return true;
            })
            .tooltipBuilder(t -> t.addLine(IKey.lang("GT5U.gui.button.intake_filter")))
            .tooltipShowUpTimer(TOOLTIP_DELAY);
    }

    private ModularPanel openFilterPanel(PanelSyncManager syncManager, ModularPanel parent) {
        return new ModularPanel("filters").relative(parent)
            .leftRel(1)
            .topRel(0)
            .size(90, 70)
            .child(
                Flow.col()
                    .sizeRel(1)
                    .paddingTop(4)
                    .child(
                        IKey.lang("GT5U.gui.text.filter_title")
                            .asWidget()
                            .paddingBottom(4))
                    .child(
                        SlotGroupWidget.builder()
                            .matrix("II", "II")
                            .key(
                                'I',
                                index -> new ItemSlot().slot(
                                    new ModularSlot(multiblock.filterHolder, index).singletonSlotGroup(50 + index)
                                        .filter(multiblock::isFilter)))
                            .build()
                            .horizontalCenter()));
    }
}
