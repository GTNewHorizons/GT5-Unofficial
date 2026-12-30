package tectech.voidcraft.item;

import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import tectech.TecTech;

/**
 * A Power Satellite is the infrastructure payload of the Satellite Rail Launcher. The item is stored in ship cargo and
 * is consumed once per launch by a launcher on a station anchored to the star. The satellite is added to the swarm at
 * launch. The swarm is rendered by the star while satellites orbit. The item is stackable and does not place a block.
 */
public final class ItemVoidcraftSatellite extends Item {

    /** The item icon and block-atlas name used by the inventory model. */
    public static final String ICON_NAME = "tectech:iconsets/VC_ITEM_POWER_SATELLITE";

    public static ItemVoidcraftSatellite INSTANCE;

    private static IIcon icon;

    private ItemVoidcraftSatellite() {
        setMaxDamage(0);
        setMaxStackSize(64);
        setUnlocalizedName("tt.voidcraft_satellite");
        setCreativeTab(TecTech.creativeTabTecTech);
    }

    /** Returns one satellite stack for the gateway pull and tests. */
    public static ItemStack stack() {
        return new ItemStack(INSTANCE, 1);
    }

    /** Returns a stack for creative and recipe use. */
    public static ItemStack stack(int count) {
        return new ItemStack(INSTANCE, count);
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer ep, List<String> aList, boolean boo) {
        aList.add(EnumChatFormatting.GRAY + translateToLocal("tt.voidcraft_satellite.hint"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        icon = iconRegister.registerIcon(ICON_NAME);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack aStack, int pass) {
        return icon != null ? icon : super.getIcon(aStack, pass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icon != null ? icon : super.getIconFromDamage(damage);
    }

    public static void run() {
        INSTANCE = new ItemVoidcraftSatellite();
        GameRegistry.registerItem(INSTANCE, INSTANCE.getUnlocalizedName());
    }
}
