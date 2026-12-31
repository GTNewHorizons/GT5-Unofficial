package bartworks.common.items;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import bartworks.common.configs.Configuration;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.pollution.PollutionConfig;

public class ItemBlockHeatedWaterPump extends BWItemBlocks {

    public ItemBlockHeatedWaterPump(Block block) {
        super(block);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack aStack, EntityPlayer aPlayer, List<String> aList, boolean aF3_H) {
        aList.add(
            StatCollector.translateToLocalFormatted(
                "tooltip.tile.waterpump.fmt",
                formatFluid(Configuration.singleBlocks.mbWaterperSec),
                formatNumber(PollutionConfig.pollutionHeatedWaterPumpSecond)));
        aList.add(StatCollector.translateToLocal("tooltip.tile.waterpump.2.name"));
        super.addInformation(aStack, aPlayer, aList, aF3_H);
    }
}
