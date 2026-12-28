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

public final class ItemEnderFluidLinkCover extends Item {

    public static ItemEnderFluidLinkCover INSTANCE;

    private ItemEnderFluidLinkCover() {
        setHasSubtypes(true);
        setUnlocalizedName("tm.enderfluidlinkcover");
        setTextureName(Reference.MODID + ":itemEnderFluidLinkCover");
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer ep, List<String> aList, boolean boo) {
        aList.addAll(
            getColoredLines(
                "item.tm.enderfluidlinkcover.desc",
                "",
                EnumChatFormatting.BLUE.toString(),
                EnumChatFormatting.BLUE.toString()));
    }

    public static void run() {
        INSTANCE = new ItemEnderFluidLinkCover();
        GameRegistry.registerItem(INSTANCE, INSTANCE.getUnlocalizedName());
        CustomItemList.enderLinkFluidCover.set(INSTANCE);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        itemIcon = iconRegister.registerIcon(getIconString());
    }
}
