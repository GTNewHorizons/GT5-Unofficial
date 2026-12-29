package gtPlusPlus.core.item.general;

import static gregtech.api.enums.Mods.GTPlusPlus;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gtPlusPlus.core.creative.AddToCreativeTab;
import gtPlusPlus.core.item.base.CoreItem;

public class ItemMagicFeather extends CoreItem {

    public static final String NAME = "magicfeather";

    public ItemMagicFeather() {
        super(
            "magicfeather",
            AddToCreativeTab.tabMisc,
            1,
            100,
            new String[] { "Lets you fly around Beacons" },
            EnumRarity.uncommon,
            false,
            null);
        setMaxStackSize(1);
        setUnlocalizedName(GTPlusPlus.ID + ":" + NAME);
    }

    @Override
    public int getEntityLifespan(ItemStack itemStack, World world) {
        return Integer.MAX_VALUE;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(final ItemStack stack, final EntityPlayer aPlayer, final List<String> list,
        final boolean adv) {
        list.add(StatCollector.translateToLocal("gtpp.tooltip.magic_feather.0"));
        super.addInformation(stack, aPlayer, list, adv);
        list.add(StatCollector.translateToLocal("gtpp.tooltip.magic_feather.1"));
        list.add(StatCollector.translateToLocal("gtpp.tooltip.magic_feather.2"));
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }
}
