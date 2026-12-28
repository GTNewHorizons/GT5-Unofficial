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
import tectech.TecTech;
import tectech.thing.CustomItemList;

public class ItemAstralArrayFabricator extends Item {

    public static ItemAstralArrayFabricator INSTANCE;

    private ItemAstralArrayFabricator() {
        setHasSubtypes(false);
        setUnlocalizedName("tm.itemAstralArrayFabricator");
        setTextureName(Reference.MODID + ":itemAstralArray");
        setCreativeTab(TecTech.creativeTabTecTech);
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer ep, List<String> aList, boolean boo) {
        String gray = EnumChatFormatting.GRAY.toString();
        aList.addAll(
            getColoredLines(
                "item.tm.itemAstralArrayFabricator.desc",
                gray,
                gray,
                gray,
                EnumChatFormatting.AQUA.toString() + EnumChatFormatting.BOLD));
    }

    public static void run() {
        INSTANCE = new ItemAstralArrayFabricator();
        GameRegistry.registerItem(INSTANCE, INSTANCE.getUnlocalizedName());
        CustomItemList.astralArrayFabricator.set(INSTANCE);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        itemIcon = iconRegister.registerIcon(getIconString());
    }

}
