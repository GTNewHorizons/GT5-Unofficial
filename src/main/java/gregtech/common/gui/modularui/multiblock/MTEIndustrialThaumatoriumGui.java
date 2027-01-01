package gregtech.common.gui.modularui.multiblock;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;

import gregtech.common.gui.modularui.multiblock.base.TTMultiblockBaseGui;
import gregtech.common.tileentities.machines.multi.MTEIndustrialThaumatorium;

public class MTEIndustrialThaumatoriumGui extends TTMultiblockBaseGui<MTEIndustrialThaumatorium> {

    public MTEIndustrialThaumatoriumGui(MTEIndustrialThaumatorium multiblock) {
        super(multiblock);
    }

    @Override
    protected Flow createButtonColumn(ModularPanel panel, PanelSyncManager syncManager) {
        return Flow.column()
            .width(18)
            .leftRel(1, -2, 1)
            .mainAxisAlignment(Alignment.MainAxis.END)
            .child(createStructureUpdateButton(syncManager))
            .child(createPowerSwitchButton())
            .childIf(multiblock.doesBindPlayerInventory(), this::createControllerSlot);
    }

    @Override
    protected ItemSlot createControllerSlot() {
        return super.createControllerSlot()
            .addTooltipLine(StatCollector.translateToLocal("gt.gui.industrial_thaumatorium.tome"));
    }

    @Override
    protected boolean shouldDisplayParametersButtonInPanelGap() {
        return false;
    }
}
