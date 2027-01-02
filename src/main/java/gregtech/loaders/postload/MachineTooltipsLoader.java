package gregtech.loaders.postload;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import net.minecraft.item.ItemStack;

import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.common.blocks.ItemMachines;

public final class MachineTooltipsLoader {

    private MachineTooltipsLoader() {}

    public static void load() {
        if (!GTMod.GT.isClientSide()) return;
        GT_FML_LOGGER.debug("GT Mod: Register Block Machine's tooltips");
        for (int i = 0; i < 32768; i++) {
            ItemStack tStack = new ItemStack(GregTechAPI.sBlockMachines, 1, i);
            if (tStack.getItem() != null && tStack.getItem() instanceof ItemMachines) {
                ((ItemMachines) tStack.getItem()).registerDescription(i);
            }
        }
    }
}
