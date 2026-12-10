package gregtech.common.blocks;

import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Textures;

/**
 * The casings are split into separate files because they are registered as regular blocks, and a regular block can have
 * 16 subtypes at most.
 * This class is for registration. For use inside MTE's, use {@link gregtech.api.casing.Casings#asElement()}
 * Make sure to also register each new Casing inside of {@link gregtech.api.casing.Casings}
 */
public class BlockCasings15 extends BlockCasingsAbstract {

    public BlockCasings15() {
        super(ItemCasings.class, "gt.blockcasings15", MaterialCasings.INSTANCE, 16);
        register(0, ItemList.IntakePlantCasing);
        register(1, ItemList.IntakePlantFilterCasing);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int ordinalSide, int aMeta) {
        return switch (aMeta) {
            case 0 -> Textures.BlockIcons.INTAKE_PLANT_CASING.getIcon();
            case 1 -> Textures.BlockIcons.INTAKE_PLANT_FILTER_CASING.getIcon();
            default -> Textures.BlockIcons.MACHINE_CASING_ROBUST_TUNGSTENSTEEL.getIcon();
        };
    }

    @Override
    public int getTextureIndex(int aMeta) {
        return (17 << 7) | (aMeta + 16);
    }
}
