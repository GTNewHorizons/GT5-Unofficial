package tectech.voidcraft.cover;

import javax.annotation.Nullable;

import net.minecraft.util.StatCollector;

import gregtech.api.covers.CoverContext;
import gregtech.api.interfaces.ITexture;
import gregtech.common.covers.Cover;
import tectech.voidcraft.VoidcraftTextures;
import tectech.voidcraft.ship.VoidcraftCoverComponent;
import tectech.voidcraft.ship.VoidcraftCoverRegistry;

/**
 * A compact Voidcraft component cover mounted on a hull face.
 *
 * <p>
 * The cover has a dedicated 16x16 icon and a {@link VoidcraftCoverComponent} reference. Assembler scans and stat math
 * read the component. Thruster covers count toward thrust only on the ship's REAR face.
 */
public class CoverVoidcraftComponent extends Cover {

    @Nullable
    private final VoidcraftCoverComponent component;
    private final ITexture faceTexture;

    public CoverVoidcraftComponent(CoverContext context) {
        super(context, null);
        this.component = VoidcraftCoverRegistry.byStack(context.getCoverItem());
        // Mount-time construction happens after the icon phase. The texture comes from the load-phase cache.
        this.faceTexture = component == null ? null : VoidcraftTextures.coverTexture(component);
    }

    @Override
    public ITexture getSpecialFaceTexture() {
        return faceTexture;
    }

    @Override
    public ITexture getOverlayTexture() {
        return faceTexture == null ? super.getOverlayTexture() : faceTexture;
    }

    @Override
    public String getDescription() {
        return component == null ? "" : StatCollector.translateToLocal(component.getLangKey());
    }

    /** @return the cover part behind this cover instance (null only if the item was unregistered at build time) */
    @Nullable
    public VoidcraftCoverComponent getComponent() {
        return component;
    }
}
