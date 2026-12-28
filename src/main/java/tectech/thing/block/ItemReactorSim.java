package tectech.thing.block;

import static gregtech.api.util.GTTooltipDataCache.getColoredLines;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

/**
 * Created by danie_000 on 30.09.2017.
 */
public class ItemReactorSim extends ItemBlock {

    public static ItemQuantumGlass INSTANCE;

    public ItemReactorSim(Block block) {
        super(block);
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer aPlayer, List<String> aList, boolean aF3_H) {
        aList.addAll(
            getColoredLines("tile.reactorSim.desc", "", EnumChatFormatting.AQUA.toString() + EnumChatFormatting.BOLD));
    }
}
