package gregtech.common.gui.modularui.util;

import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.utils.item.ItemStackHandler;

import gregtech.api.metatileentity.MetaTileEntity;

public class MTEItemStackHandler extends ItemStackHandler {

    private final MetaTileEntity mte;

    public MTEItemStackHandler(ItemStack[] inventory, MetaTileEntity mte) {
        super(inventory);
        this.mte = mte;
    }

    @Override
    protected void onContentsChanged(int slot) {
        mte.onContentsChanged(slot);
    }

    @Override
    public int getSlotLimit(int slot) {
        return mte.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return mte.isItemValidForSlot(slot, stack) || mte.isItemValidForPhantomSlot(slot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (mte.isSlotLocked(slot)) {
            return stack;
        }
        return super.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (mte.isSlotLocked(slot)) {
            return null;
        }
        return super.extractItem(slot, amount, simulate);
    }

    @Override
    protected int getStackLimit(int slot, @Nullable ItemStack stack) {
        return mte.getStackSizeLimit(slot, stack);
    }
}
