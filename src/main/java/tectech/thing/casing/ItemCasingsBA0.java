package tectech.thing.casing;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.enums.GTValues.V;
import static gregtech.api.util.GTTooltipDataCache.getAllLines;
import static gregtech.api.util.GTTooltipDataCache.getColoredLines;
import static net.minecraft.util.EnumChatFormatting.AQUA;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import gregtech.api.enums.TierEU;
import gregtech.common.blocks.ItemCasings;

public class ItemCasingsBA0 extends ItemCasings {

    public ItemCasingsBA0(Block par1) {
        super(par1);
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer aPlayer, List<String> tooltip, boolean aF3_H) {
        switch (aStack.getItemDamage()) {
            case 0: // "Redstone Alloy Primary Tesla Windings"
            case 1: // "MV Superconductor Primary Tesla Windings"
            case 2: // "HV Superconductor Primary Tesla Windings"
            case 3: // "EV Superconductor Primary Tesla Windings"
            case 4: // "IV Superconductor Primary Tesla Windings"
            case 5: // "LuV Superconductor Primary Tesla Windings"
                addWindingTooltip(tooltip, V[aStack.getItemDamage() + 1]);
                break;
            case 6: // "Tesla Base Casing"
                tooltip.addAll(
                    getColoredLines(
                        "gt.blockcasingsBA0.6.desc",
                        "",
                        EnumChatFormatting.AQUA.toString() + EnumChatFormatting.BOLD));
                break;
            case 7: // "Tesla Toroid Casing"
                tooltip.addAll(
                    getColoredLines(
                        "gt.blockcasingsBA0.7.desc",
                        "",
                        EnumChatFormatting.AQUA.toString() + EnumChatFormatting.BOLD));
                break;
            case 8: // "Tesla Secondary Windings"
                tooltip.addAll(
                    getColoredLines(
                        "gt.blockcasingsBA0.8.desc",
                        "",
                        EnumChatFormatting.AQUA.toString() + EnumChatFormatting.BOLD));
                break;
            case 9: // "ZPM Superconductor Primary Tesla Windings"
                addWindingTooltip(tooltip, TierEU.ZPM);
                break;
            case 10: // Reinforced Temporal Structure Casing
                tooltip.addAll(
                    getColoredLines(
                        "gt.blockcasingsBA0.10.desc",
                        EnumChatFormatting.AQUA.toString(),
                        EnumChatFormatting.GRAY.toString()));
                break;
            case 11: // Reinforced Spatial Structure Casing
                tooltip.addAll(
                    getColoredLines(
                        "gt.blockcasingsBA0.11.desc",
                        EnumChatFormatting.AQUA.toString(),
                        EnumChatFormatting.GRAY.toString()));
                break;
            case 12: // Infinite Spacetime Energy Boundary Casing
                tooltip.add(AQUA + translateToLocal("gt.blockcasingsBA0.12.desc.0"));
                // Provides a stable bridge between spacetime regions.
                break;
            default:
                tooltip.add("Damn son where did you get that!?");
                tooltip.add(EnumChatFormatting.BLUE + "From outer space... I guess...");
        }
    }

    private static void addWindingTooltip(List<String> tooltip, long voltage) {
        List<String> lines = getAllLines("gt.blockcasingsBA0.0.desc", formatNumber(voltage));
        for (int i = 0; i < lines.size(); i++) {
            tooltip.add(i == 0 ? lines.get(i) : AQUA.toString() + EnumChatFormatting.BOLD + lines.get(i));
        }
    }
}
