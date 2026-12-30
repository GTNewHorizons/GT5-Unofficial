package tectech.voidcraft.multiblock;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;

import gregtech.api.enums.HarvestTool;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import tectech.voidcraft.VoidcraftTextures;
import tectech.voidcraft.ship.VoidcraftComponent;

/**
 * A Voidcraft multiblock component uses a plain machine-block casing MTE with catalog mass and structure cells for
 * assembler validation. The component structure can be built or prebuilt in-world, and assemblers can whitelist and
 * count the casing cells.
 */
public class MTEVoidcraftMultiblockCasing extends MetaTileEntity {

    private final VoidcraftComponent component;
    private final ITexture texture;

    public MTEVoidcraftMultiblockCasing(int aID, String aName, String aNameRegional, VoidcraftComponent component) {
        super(aID, aName, aNameRegional, 0);
        this.component = component;
        this.texture = VoidcraftTextures.componentTexture(component);
    }

    public MTEVoidcraftMultiblockCasing(String aName, VoidcraftComponent component) {
        super(aName, 0);
        this.component = component;
        this.texture = VoidcraftTextures.componentTexture(component);
    }

    /** @return the catalog entry this casing block represents */
    public VoidcraftComponent getComponent() {
        return component;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEVoidcraftMultiblockCasing(mName, component);
    }

    /** The same component icon is used on every face. */
    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection sideDirection,
        ForgeDirection facingDirection, int colorIndex, boolean active, boolean redstoneLevel) {
        return new ITexture[] { texture };
    }

    /** All six facings are valid (wrench-rotatable). */
    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return true;
    }

    /** Cover placement is unsupported for multiblock component blocks. */
    @Override
    public boolean allowCoverOnSide(ForgeDirection side, ItemStack coverItem) {
        return false;
    }

    /** The hull part is mined with a wrench like other Voidcraft blocks. */
    @Override
    public byte getTileEntityBaseType() {
        return HarvestTool.WrenchLevel2.toTileEntityBaseType();
    }

    /** Inventory insertion is disabled on a casing block. */
    @Override
    public boolean allowPutStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    /** NBT payload loading is disabled on a casing block. */
    @Override
    public void loadNBTData(NBTTagCompound aNBT) {}

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {}

    @Override
    public String[] getDescription() {
        return new String[] { translateToLocal("tt.voidcraft.multiblock_casing_hint"),
            translateToLocalFormatted(
                "tt.voidcraft.item.stat.mass",
                NumberFormatUtil.formatNumber(component.getMass())), };
    }
}
