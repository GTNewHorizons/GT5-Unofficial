package tectech.voidcraft.multiblock;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.voidcraft.ship.VoidcraftComponent;

/**
 * The assembler scan has a reference to each multiblock component controller.
 *
 * <p>
 * The reference has the catalog entry, MTE, and tile.
 */
public final class MultiblockControllerRef {

    public final VoidcraftComponent entry;
    public final IMetaTileEntity mte;
    public final IGregTechTileEntity tile;

    public MultiblockControllerRef(VoidcraftComponent entry, IMetaTileEntity mte, IGregTechTileEntity tile) {
        this.entry = entry;
        this.mte = mte;
        this.tile = tile;
    }
}
