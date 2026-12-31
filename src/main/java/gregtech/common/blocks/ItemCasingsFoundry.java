package gregtech.common.blocks;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.util.GTTooltipDataCache.getAllLines;
import static gregtech.common.tileentities.machines.multi.foundry.FoundryTooltipValues.coolingStrOrder;
import static gregtech.common.tileentities.machines.multi.foundry.FoundryTooltipValues.createFoundryFlavorText;
import static gregtech.common.tileentities.machines.multi.foundry.FoundryTooltipValues.createModuleBaseText;
import static gregtech.common.tileentities.machines.multi.foundry.FoundryTooltipValues.createModuleLimitText;
import static gregtech.common.tileentities.machines.multi.foundry.FoundryTooltipValues.createTierLine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import gregtech.api.util.tooltip.TooltipHelper;
import gregtech.api.util.tooltip.TooltipTier;

public class ItemCasingsFoundry extends ItemCasings {

    public ItemCasingsFoundry(Block block) {
        super(block);
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer aPlayer, List<String> tooltip, boolean aF3_H) {
        switch (aStack.getItemDamage()) {
            case 1 -> {
                tooltip.add(createTierLine(10));
                tooltip.add(createFoundryFlavorText("gt.blockmachines.multimachine.foundry.chassis1.flavor"));
            }
            case 2 -> {
                tooltip.add(createTierLine(11));
                tooltip.add(createFoundryFlavorText("gt.blockmachines.multimachine.foundry.chassis2.flavor"));
            }
            case 3 -> {
                tooltip.add(createTierLine(13));
                tooltip.add(createFoundryFlavorText("gt.blockmachines.multimachine.foundry.chassis3.flavor"));
            }
            case 4 -> {
                tooltip.add(createModuleBaseText());
                tooltip.add(createModuleLimitText());
                tooltip.addAll(
                    getAllLines(
                        "gt.blockmachines.multimachine.foundry.universalcollapser.tooltip",
                        TooltipHelper.SPEED_COLOR,
                        TooltipHelper.SPEED_COLOR));
                tooltip.add(createTierLine(13));
                tooltip.add(createFoundryFlavorText("gt.blockmachines.multimachine.foundry.universalcollapser.flavor"));
            }
            case 5 -> {
                tooltip.add(createModuleBaseText());
                tooltip.add(createModuleLimitText());
                tooltip.addAll(
                    getAllLines(
                        "gt.blockmachines.multimachine.foundry.efficientoc.tooltip",
                        TooltipHelper.SPEED_COLOR));

                tooltip.add(createTierLine(12));
                tooltip.add(createFoundryFlavorText("gt.blockmachines.multimachine.foundry.efficientoc.flavor"));
            }
            case 6 -> {
                tooltip.add(createModuleBaseText());
                tooltip.addAll(
                    getAllLines(
                        "gt.blockmachines.multimachine.foundry.powerefficient.tooltip",
                        TooltipHelper.EFF_COLOR,
                        TooltipHelper.EFF_COLOR,
                        TooltipHelper.EFF_COLOR));
                tooltip.add(createTierLine(10));
                tooltip.add(createFoundryFlavorText("gt.blockmachines.multimachine.foundry.powerefficient.flavor"));
            }
            case 7 -> {
                tooltip.add(createModuleBaseText());
                tooltip.addAll(
                    getAllLines(
                        "gt.blockmachines.multimachine.foundry.heliocastreinforcement.tooltip",
                        TooltipHelper.SPEED_COLOR,
                        TooltipHelper.EFF_COLOR,
                        TooltipHelper.PARALLEL_COLOR,
                        TooltipHelper.TIER_COLOR));
                tooltip.add(createTierLine(11));
                tooltip.add(
                    createFoundryFlavorText("gt.blockmachines.multimachine.foundry.heliocastreinforcement.flavor"));
            }
            case 8 -> {
                tooltip.add(createModuleBaseText());
                tooltip.addAll(
                    getAllLines(
                        "gt.blockmachines.multimachine.foundry.parallel.tooltip",
                        TooltipTier.VOLTAGE.getValue(),
                        TooltipTier.VOLTAGE.getValue()));
                tooltip.add(createTierLine(10));
                tooltip.add(createFoundryFlavorText("gt.blockmachines.multimachine.foundry.parallel.flavor"));
            }
            case 9 -> {
                tooltip.add(createModuleBaseText());
                tooltip.add(createModuleLimitText());
                tooltip.addAll(
                    getAllLines(
                        "gt.blockmachines.multimachine.foundry.hypercooler.tooltip",
                        coolingStrOrder(formatNumber(100), formatFluid(50)),
                        coolingStrOrder("Super Coolant", "Spacetime"),
                        coolingStrOrder(formatNumber(1), formatNumber(2)),
                        formatFluid(25),
                        formatNumber(3)));
                tooltip.add(createTierLine(11));
                tooltip.add(createFoundryFlavorText("gt.blockmachines.multimachine.foundry.hypercooler.flavor"));
            }
            case 10 -> {
                tooltip.add(createModuleBaseText());
                tooltip.addAll(
                    getAllLines(
                        "gt.blockmachines.multimachine.foundry.streamlinedcasters.tooltip",
                        TooltipHelper.SPEED_COLOR,
                        TooltipHelper.SPEED_COLOR));
                tooltip.add(createTierLine(10));
                tooltip.add(createFoundryFlavorText("gt.blockmachines.multimachine.foundry.streamlinedcasters.flavor"));
            }
        }
    }

    // copied methods so I can avoid a public static in MTEExoFoundry class

}
