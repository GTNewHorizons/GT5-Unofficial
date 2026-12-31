package gregtech.common.gui.modularui.hatch;

import net.minecraft.item.ItemStack;

import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.metatileentity.implementations.MTEHatchDataAccess;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.util.AssemblyLineUtils;
import gregtech.common.gui.modularui.hatch.base.MTEHatchBaseGui;
import gregtech.common.modularui2.widget.builder.ItemSlotGridBuilder;

public class MTEHatchDataAccessGui extends MTEHatchBaseGui<MTEHatchDataAccess> {

    public MTEHatchDataAccessGui(MTEHatchDataAccess hatch) {
        super(hatch);
    }

    @Override
    protected ParentWidget<?> createContentSection(ModularPanel panel, PanelSyncManager syncManager) {
        return super.createContentSection(panel, syncManager).child(
            new ItemSlotGridBuilder(machine.inventoryHandler, syncManager).size(machine.mTier == 4 ? 2 : 4)
                .slotGroupKey("data_inv")
                .itemSlotSupplier(() -> new DataStickSlot().backgroundOverlay(GTGuiTextures.OVERLAY_SLOT_CIRCUIT))
                .build()
                .center());
    }

    @Override
    protected boolean supportsBottomRowOverlap() {
        return true;
    }

    private static class DataStickSlot extends ItemSlot {

        @Override
        @SideOnly(Side.CLIENT)
        protected ItemStack getItemStackForRendering(ItemStack stack, boolean dragging) {
            if (dragging) return stack;

            ItemStack output = AssemblyLineUtils.getDataStickOutput(stack);
            if (output == null) return stack;

            output.stackSize = stack.stackSize;
            return output;
        }
    }
}
