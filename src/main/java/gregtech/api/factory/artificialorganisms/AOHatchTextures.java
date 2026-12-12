package gregtech.api.factory.artificialorganisms;

import static gregtech.api.enums.Dyes.MACHINE_METAL;

import gregtech.api.enums.Dyes;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.render.TextureFactory;

public final class AOHatchTextures {

    private static final IIconContainer ACTIVE = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_EM_D_ACTIVE");
    private static final IIconContainer SIDES = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_EM_D_SIDES");
    private static final IIconContainer CONN = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/EM_DATA_CONN");

    private AOHatchTextures() {}

    public static ITexture[] getActive(IGregTechTileEntity base, ITexture baseTexture) {
        return new ITexture[] { baseTexture, overlay(base, ACTIVE), TextureFactory.of(CONN) };
    }

    public static ITexture[] getInactive(IGregTechTileEntity base, ITexture baseTexture) {
        return new ITexture[] { baseTexture, overlay(base, SIDES), TextureFactory.of(CONN) };
    }

    private static ITexture overlay(IGregTechTileEntity base, IIconContainer icon) {
        // AO hatches can't be dyed, so the colorization is -1 and getModulation falls back to the machine metal tint.
        return TextureFactory.of(icon, Dyes.getModulation(base.getColorization(), MACHINE_METAL.getRGBA()));
    }
}
