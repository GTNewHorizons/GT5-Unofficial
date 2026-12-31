package gtnhintergalactic.item;

import static gregtech.api.util.GTTooltipDataCache.getAllLines;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import gregtech.common.blocks.ItemCasings;
import gtnhintergalactic.tile.multi.elevator.ElevatorUtil;

/**
 * Items of the space elevator motors
 *
 * @author minecraft7771
 */
public class ItemCasingSpaceElevatorMotor extends ItemCasings {

    /**
     * Create a new item for the motor blocks
     *
     * @param block Block which this item represents
     */
    public ItemCasingSpaceElevatorMotor(Block block) {
        super(block);
    }

    /**
     * Add more information to the tooltip of this block
     *
     * @param stack   Item stack, which contains this item
     * @param player  Player which holds the item stack
     * @param tooltip Tooltip of the item stack
     * @param f3_h    Flag if advanced tooltips are enabled
     */
    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean f3_h) {
        int tier = stack.getItemDamage() + 1;
        String flavor = EnumChatFormatting.LIGHT_PURPLE.toString() + EnumChatFormatting.BOLD
            + StatCollector.translateToLocal("gt.blockcasings.ig.motor.t" + tier + ".desc1");
        tooltip.addAll(getAllLines("gt.blockcasings.ig.motor.desc", flavor, ElevatorUtil.getModuleSlotsUnlocked(tier)));
    }
}
