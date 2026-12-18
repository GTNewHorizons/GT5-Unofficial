package gregtech.api.items;

import static gregtech.api.enums.Mods.GregTech;
import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent;

public class CircuitComponentFakeItem extends GTGenericItem {

    public final String TextureLocation = ":gt.circuitcomponent/";
    public static CircuitComponentFakeItem INSTANCE = null;
    private final Map<Integer, IIcon> iconMap = new HashMap<>();

    public CircuitComponentFakeItem() {
        super("fakecircuitcomponent", "Fake Circuit Component Item", null);
        setMaxStackSize(Integer.MAX_VALUE);
        setMaxDamage(0);
        setHasSubtypes(true);
        INSTANCE = this;
    }

    @Override
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (CircuitComponent c : CircuitComponent.VALUES) {
            list.add(new ItemStack(item, 1, c.metaId)); // shows all CCs, if the itemstack is shown
        }
    }

    @Override
    public String getUnlocalizedName(ItemStack aStack) {
        CircuitComponent component = CircuitComponent.getFromFakeStackUnsafe(aStack);
        return component.nameKey;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        CircuitComponent component = CircuitComponent.getFromFakeStackUnsafe(stack);

        if (!component.isProcessed) {
            ItemStack realStack = component.realComponent.get();

            if (GTUtility.isStackValid(realStack)) {
                return translateToLocalFormatted("gt.circuitcomponent.base", realStack.getDisplayName());
            }
        }

        return component.getLocalizedName();
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> textList, boolean advanced) {
        CircuitComponent component = CircuitComponent.getFromFakeStackUnsafe(stack);
        textList.add(translateToLocal("gt.circuitcomponent.tooltip.base"));
        if (!component.isProcessed) textList.add(translateToLocal("gt.circuitcomponent.tooltip.cc.base"));
        else textList.add(translateToLocal("gt.circuitcomponent.tooltip.pc.base"));
        super.addInformation(stack, player, textList, advanced);
    }

    @Override
    public IIcon getIconFromDamage(int meta) {
        IIcon icon = iconMap.get(meta);
        if (icon != null) return icon;

        CircuitComponent component = CircuitComponent.tryGetFromMetaId(meta);
        if (component == null || component.realComponent == null) return Textures.InvisibleIcon.INVISIBLE_ICON;

        ItemStack realComponent = component.realComponent.get();
        if (realComponent == null) return Textures.InvisibleIcon.INVISIBLE_ICON;

        IIcon realIcon = realComponent.getIconIndex();
        return realIcon == null ? Textures.InvisibleIcon.INVISIBLE_ICON : realIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        for (CircuitComponent component : CircuitComponent.VALUES) {
            if (component.isProcessed && component.iconString != null) iconMap
                .put(component.metaId, iconRegister.registerIcon(GregTech.ID + TextureLocation + component.iconString));
        }
    }
}
