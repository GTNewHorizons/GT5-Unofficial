package gregtech.common.gui.modularui.hatch;

import java.util.Arrays;
import java.util.stream.Collectors;

import net.minecraft.item.ItemStack;

import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Color;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;

import gregtech.api.metatileentity.implementations.MTEHatchMaintenance;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.util.GTSplit;
import gregtech.common.gui.modularui.hatch.base.MTEHatchBaseGui;
import gregtech.common.modularui2.widget.builder.ItemSlotGridBuilder;

public class MTEHatchMaintenanceGui extends MTEHatchBaseGui<MTEHatchMaintenance> {

    private final boolean mAuto;

    public MTEHatchMaintenanceGui(MTEHatchMaintenance hatch, boolean mAuto) {
        super(hatch);
        this.mAuto = mAuto;
    }

    @Override
    protected ParentWidget<?> createContentSection(ModularPanel panel, PanelSyncManager syncManager) {
        ParentWidget<?> parent = super.createContentSection(panel, syncManager);

        // tip box
        parent.child(
            GuiTextures.BUBBLE.asWidget()
                .background(GTGuiTextures.BUTTON_STANDARD)
                .topRel(0)
                .rightRel(0)
                .addTooltipStringLines(
                    Arrays.stream(
                        GTSplit.splitLocalized(mAuto ? "GT5U.gui.text.autorepair_info" : "GT5U.gui.text.repair_info"))
                        .collect(Collectors.toList())));

        parent.childIf(
            mAuto,
            () -> new ItemSlotGridBuilder(machine.inventoryHandler, syncManager).size(2)
                .build()
                .center());

        // maintenance slot background
        parent.childIf(
            !mAuto,
            () -> GTGuiTextures.SLOT_MAINTENANCE.asWidget()
                .size(20)
                .center());

        parent.childIf(!mAuto, () -> createMaintenanceButton(syncManager));

        return parent;
    }

    private ButtonWidget<?> createMaintenanceButton(PanelSyncManager syncManager) {
        InteractionSyncHandler toolClickHandler = new InteractionSyncHandler().setOnMousePressed(mouseData -> {
            if (mouseData.isClient() || machine.getBaseMetaTileEntity() == null) {
                return;
            }
            ItemStack cursorStack = syncManager.getCursorItem();
            if (cursorStack == null) {
                return;
            }

            machine.onToolClick(cursorStack, syncManager.getPlayer());
            // refresh held stack
            syncManager.setCursorItem(cursorStack.stackSize < 1 ? null : cursorStack);
        });
        return new ButtonWidget<>().syncHandler(toolClickHandler)
            .playClickSound(false)
            .size(26)
            .disableThemeBackground(true)
            .disableHoverThemeBackground(true)
            .hoverOverlay(
                new Rectangle().color(Color.withAlpha(Color.WHITE.main, 0x60))
                    .asIcon()
                    .size(16))
            .center();
    }

    @Override
    protected boolean supportsBottomRowOverlap() {
        return true;
    }
}
