package gtPlusPlus.core.item.base.itemblock;

import static gregtech.api.util.GTTooltipDataCache.getAllLines;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import gtPlusPlus.api.interfaces.ITileTooltip;

public class ItemBlockBasicTile extends ItemBlock {

    private final int mID;

    public ItemBlockBasicTile(final Block block) {
        super(block);
        this.mID = ((ITileTooltip) block).getTooltipID();
    }

    @Override
    public void addInformation(final ItemStack stack, final EntityPlayer player, final List<String> list,
        final boolean adv) {
        if (this.mID == 1) { // Fish trap
            list.addAll(getAllLines("GTPP.tooltip.fish_trap"));
        } else if (this.mID == 2) { // Circuit Table
            list.addAll(getAllLines("GTPP.tooltip.circuit_table"));
        } else if (this.mID == 3) { // Decayables Chest
            list.addAll(getAllLines("GTPP.tooltip.decayables_chest"));
        } else if (this.mID == 5) { // Volumetric Flask Setter
            list.addAll(getAllLines("GTPP.tooltip.volumetric_flask_setter"));
        } else {
            list.add(StatCollector.translateToLocalFormatted("GTPP.tooltip.bad_tooltip_id", mID));
        }
        super.addInformation(stack, player, list, adv);
    }
}
