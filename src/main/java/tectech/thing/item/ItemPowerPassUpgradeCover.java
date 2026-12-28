package tectech.thing.item;

import static gregtech.api.util.GTTooltipDataCache.getColoredLines;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import tectech.Reference;
import tectech.thing.CustomItemList;

public final class ItemPowerPassUpgradeCover extends Item {

    public static ItemPowerPassUpgradeCover INSTANCE;

    private ItemPowerPassUpgradeCover() {
        setHasSubtypes(true);
        setUnlocalizedName("tm.powerpassupgradecover");
        setTextureName(Reference.MODID + ":itemPowerPassUpgradeCover");
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer ep, List<String> aList, boolean boo) {
        aList.addAll(
            getColoredLines(
                "item.tm.powerpassupgradecover.desc",
                "",
                EnumChatFormatting.BLUE.toString(),
                EnumChatFormatting.BLUE.toString()));
    }

    public static void run() {
        INSTANCE = new ItemPowerPassUpgradeCover();
        GameRegistry.registerItem(INSTANCE, INSTANCE.getUnlocalizedName());
        CustomItemList.powerPassUpgradeCover.set(INSTANCE);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        itemIcon = iconRegister.registerIcon(getIconString());
    }
}
