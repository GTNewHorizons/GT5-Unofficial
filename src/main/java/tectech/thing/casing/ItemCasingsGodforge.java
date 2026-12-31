package tectech.thing.casing;

import static gregtech.api.util.GTTooltipDataCache.getColoredLines;
import static net.minecraft.util.EnumChatFormatting.BOLD;
import static net.minecraft.util.EnumChatFormatting.RED;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import gregtech.common.blocks.ItemCasings;

public class ItemCasingsGodforge extends ItemCasings {

    public ItemCasingsGodforge(Block par1) {
        super(par1);
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean aF3_H) {
        int meta = stack.getItemDamage();
        if (meta < 0 || meta > 8) {
            tooltip.add(RED + "" + BOLD + StatCollector.translateToLocal("tt.godforge.casings.Error.Tooltip"));
            return;
        }
        String color = EnumChatFormatting.AQUA.toString() + BOLD;
        tooltip.addAll(getColoredLines("tt.godforge.casings." + meta + ".Tooltip", "", color, color));
    }
}
