package gtPlusPlus.core.item.chemistry;

import static gregtech.api.enums.Mods.GTPlusPlus;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;
import gtPlusPlus.core.creative.AddToCreativeTab;
import gtPlusPlus.core.item.base.CoreItem;

public class StandardBaseParticles extends CoreItem {

    public static final int UNKNOWN_META = 24;

    public StandardBaseParticles() {
        super(
            "particleBase",
            AddToCreativeTab.tabOther,
            64,
            0,
            GTValues.emptyStringArray,
            EnumRarity.rare,
            false,
            null);

        setHasSubtypes(true);
        setTextureName(GTPlusPlus.ID + ":particle/24");
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return stack.getItemDamage() == UNKNOWN_META ? "item.particle.base.Unknown" : "item.particle.base.Removed";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        list.add(new ItemStack(item, 1, UNKNOWN_META));
    }
}
