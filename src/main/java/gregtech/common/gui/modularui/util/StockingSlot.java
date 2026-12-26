package gregtech.common.gui.modularui.util;

import java.io.IOException;
import java.util.function.Consumer;

import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.network.NetworkUtils;
import com.cleanroommc.modularui.utils.MouseData;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.PhantomItemSlotSH;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.cleanroommc.modularui.widgets.slot.PhantomItemSlot;

import gregtech.api.modularui2.GTGuiTextures;

public class StockingSlot extends PhantomItemSlot {

    public static final int SYNC_RENAME = 103;
    public static final int MAX_NAME_LENGTH = 128;

    private final BooleanSyncValue isLocked;
    private final @Nullable Consumer<StockingSlot> onMiddleClick;

    public StockingSlot(BooleanSyncValue isLocked) {
        this(isLocked, null);
    }

    public StockingSlot(BooleanSyncValue isLocked, @Nullable Consumer<StockingSlot> onMiddleClick) {
        this.isLocked = isLocked;
        this.onMiddleClick = onMiddleClick;

        itemTooltip().tooltipBuilder(tooltip -> {
            if (isLocked.getBoolValue()) {
                tooltip.addLine(StatCollector.translateToLocal("GT5U.machines.stocking_bus.cannot_set_slot"));
            } else {
                tooltip.addLine(StatCollector.translateToLocal("modularui.phantom.single.clear"));
                if (onMiddleClick != null) {
                    tooltip.addLine(StatCollector.translateToLocal("GT5U.machines.stocking_bus.middle_click_rename"));
                }
            }
        });
        tooltipDynamic(tooltip -> {
            if (isLocked.getBoolValue())
                tooltip.addLine(StatCollector.translateToLocal("GT5U.machines.stocking_bus.cannot_set_slot"));
        }).tooltipAutoUpdate(true);
        backgroundOverlay(
            new DynamicDrawable(() -> isLocked.getBoolValue() ? GTGuiTextures.SLOT_ITEM_DARK : GuiTextures.SLOT_ITEM),
            GTGuiTextures.OVERLAY_SLOT_ARROW_ME);
    }

    @Override
    public @NotNull Result onMousePressed(int mouseButton) {
        if (mouseButton == 2 && Interactable.hasControlDown()) {
            if (isLocked.getBoolValue() || onMiddleClick == null) {
                return Result.IGNORE;
            }
            if (getSlot().getStack() != null) {
                onMiddleClick.accept(this);
                return Result.SUCCESS;
            }
            return Result.IGNORE;
        }
        return super.onMousePressed(mouseButton);
    }

    @Override
    public boolean onMouseScroll(UpOrDown scrollDirection, int amount) {
        return false;
    }

    public void renameStack(@Nullable String newName) {
        String name = newName == null ? "" : newName;
        if (name.length() > MAX_NAME_LENGTH) {
            name = name.substring(0, MAX_NAME_LENGTH);
        }
        final String toSend = name;
        getSyncHandler().syncToServer(SYNC_RENAME, buf -> NetworkUtils.writeStringSafe(buf, toSend));
    }

    @Override
    public PhantomItemSlot slot(ModularSlot slot) {
        return syncHandler(new PhantomItemSlotSH(slot) {

            @Override
            public void readOnServer(int id, PacketBuffer buf) throws IOException {
                if (id == SYNC_RENAME) {
                    handleRename(NetworkUtils.readStringSafe(buf));
                    return;
                }
                super.readOnServer(id, buf);
            }

            @Override
            protected void phantomClick(MouseData mouseData, ItemStack cursorStack) {
                if (isLocked.getBoolValue()) return;
                super.phantomClick(mouseData, cursorStack);
            }

            private void handleRename(@Nullable String rawName) {
                if (isLocked.getBoolValue()) return;
                ItemStack current = getSlot().getStack();
                if (current == null) return;

                String newName = rawName == null ? "" : rawName;
                if (newName.length() > MAX_NAME_LENGTH) {
                    newName = newName.substring(0, MAX_NAME_LENGTH);
                }

                ItemStack renamed = current.copy();
                if (newName.isEmpty()) {
                    if (!renamed.hasDisplayName()) return;
                    renamed.func_135074_t();
                } else {
                    if (newName.equals(current.getDisplayName())) return;
                    renamed.setStackDisplayName(newName);
                }

                if (!isItemValid(renamed)) return;
                getSlot().putStack(renamed);
            }
        });
    }
}
