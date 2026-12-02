package gregtech.api.material;

import java.util.function.Supplier;

import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.ITextureBuilder;
import gregtech.api.render.TextureFactory;
import gregtech.common.render.GTStitchedMaterialTexture;

/// Builds the [ITexture] a material [IIconContainer] draws as, so a material's art stacks the same way everywhere.
/// `of` fixes the layer-0 tint it is given. `stored` re-resolves that tint after each atlas stitch, for a caller
/// that holds one texture across resource reloads.
public final class GTMaterialTextures {

    private GTMaterialTextures() {}

    /// Returns a texture drawing `container`'s whole icon layer stack. Layer 0 is tinted with `rgba`, every further
    /// layer with the color the container reports for it, and `glow` applies to all of them. Art that
    /// [IIconContainer#drawsUncolored] draws untinted unless `untintUncoloredArt` is false, as for a painted frame
    /// that keeps its dye.
    public static ITexture of(IIconContainer container, short[] rgba, boolean glow, boolean untintUncoloredArt) {
        ITextureBuilder builder = TextureFactory.builder()
            .addIcon(container)
            .setRGBA(rgba)
            .glow(glow);
        if (untintUncoloredArt) builder = builder.untintUncoloredIcon();
        return builder.build();
    }

    /// As [#of(IIconContainer, short[], boolean, boolean)] with uncolored art drawing untinted.
    public static ITexture of(IIconContainer container, short[] rgba, boolean glow) {
        return of(container, rgba, glow, true);
    }

    /// As [#of(IIconContainer, short[], boolean)] for art that does not glow.
    public static ITexture of(IIconContainer container, short[] rgba) {
        return of(container, rgba, false);
    }

    /// Returns a texture composing `container`'s layer stack as [#of(IIconContainer, short[], boolean)] does,
    /// rebuilt with a fresh tint from `rgba` on the first draw after every atlas stitch.
    public static ITexture stored(IIconContainer container, Supplier<short[]> rgba, boolean glow) {
        return new GTStitchedMaterialTexture(container, rgba, glow);
    }

    /// As [#stored(IIconContainer, Supplier, boolean)] for art that does not glow.
    public static ITexture stored(IIconContainer container, Supplier<short[]> rgba) {
        return stored(container, rgba, false);
    }
}
