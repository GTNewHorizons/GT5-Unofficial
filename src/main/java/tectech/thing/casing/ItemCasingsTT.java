package tectech.thing.casing;

import static gregtech.api.util.GTTooltipDataCache.getColoredLines;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import gregtech.common.blocks.ItemCasings;

/**
 * Created by danie_000 on 03.10.2016.
 */
public class ItemCasingsTT extends ItemCasings {

    public ItemCasingsTT(Block par1) {
        super(par1);
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer aPlayer, List<String> tooltip, boolean aF3_H) {
        int meta = aStack.getItemDamage();
        String variant = meta >= 0 && meta <= 15 ? Integer.toString(meta) : "default";
        String color = meta >= 0 && meta < 15 ? EnumChatFormatting.AQUA.toString() + EnumChatFormatting.BOLD
            : EnumChatFormatting.BLUE.toString();
        tooltip.addAll(getColoredLines("gt.blockcasingsTT." + variant + ".desc", "", color));
    }
}
