package tectech.thing.block;

import static gregtech.api.util.GTTooltipDataCache.getColoredLines;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

/**
 * Created by Tec on 11.04.2017.
 */
public class ItemQuantumGlass extends ItemBlock {

    public static ItemQuantumGlass INSTANCE;

    public ItemQuantumGlass(Block block) {
        super(block);
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer aPlayer, List<String> aList, boolean aF3_H) {
        aList.addAll(
            getColoredLines(
                "tile.quantumGlass.desc",
                "",
                EnumChatFormatting.AQUA.toString() + EnumChatFormatting.BOLD));
    }
}
