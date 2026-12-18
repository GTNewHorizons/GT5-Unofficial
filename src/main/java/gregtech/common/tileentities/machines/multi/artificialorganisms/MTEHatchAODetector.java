package gregtech.common.tileentities.machines.multi.artificialorganisms;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.render.TextureFactory;
import gregtech.common.gui.modularui.hatch.MTEHatchAODetectorGui;
import gregtech.common.tileentities.machines.multi.MTEHatchRedstoneBase;

/**
 * Emits a redstone signal based on how many Artificial Organisms the Evolution Chamber (HMC) currently stores.
 * Can only be installed on the HMC.
 */
public class MTEHatchAODetector extends MTEHatchRedstoneBase {

    private static final IIconContainer textureFont = Textures.BlockIcons.OVERLAY_HATCH_HEAT_SENSOR;
    private static final IIconContainer textureFont_Glow = Textures.BlockIcons.OVERLAY_HATCH_HEAT_SENSOR_GLOW;

    private int threshold = 0;
    private MTEEvolutionChamber chamber;

    public MTEHatchAODetector(int aID, String aName, String aNameRegional, int aTier) {
        super(
            aID,
            aName,
            aNameRegional,
            aTier,
            0,
            new String[] { "Can only be installed on the Hyperaccelerated Macroevolution Chamber",
                "Emits a redstone signal from its front face while the stored AO amount is at or above the threshold" });
    }

    public MTEHatchAODetector(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, 0, aDescription, aTextures);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEHatchAODetector(this.mName, this.mTier, this.mDescriptionArray, this.mTextures);
    }

    public MTEEvolutionChamber getChamber() {
        return chamber;
    }

    public void setChamber(MTEEvolutionChamber chamber) {
        this.chamber = chamber;
    }

    public int getThreshold() {
        return threshold;
    }

    public void setThreshold(int threshold) {
        this.threshold = Math.max(0, threshold);
        recalculateRedstoneState();
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide() && aTick % 5 == 0) recalculateRedstoneState();
    }

    private void recalculateRedstoneState() {
        IGregTechTileEntity baseTile = getBaseMetaTileEntity();
        if (baseTile == null || !baseTile.isServerSide()) return;
        int storedAOs = chamber == null ? 0 : chamber.getStoredAOAmount();
        setRedstoneSignal(storedAOs >= threshold);
    }

    @Override
    public void setRedstoneSignal(byte signal) {
        IGregTechTileEntity baseTile = getBaseMetaTileEntity();
        if (baseTile == null) return;

        ForgeDirection front = baseTile.getFrontFacing();
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            baseTile.setStrongOutputRedstoneSignal(side, side == front ? signal : 0);
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("mThreshold", threshold);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        threshold = aNBT.getInteger("mThreshold");
    }

    @Override
    public void onRemoval() {
        chamber = null;
        super.onRemoval();
    }

    @Override
    public ModularPanel buildUI(PosGuiData guiData, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEHatchAODetectorGui(this).build(guiData, syncManager, uiSettings);
    }

    @Override
    public ITexture[] getTexturesActive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(textureFont), TextureFactory.builder()
            .addIcon(textureFont_Glow)
            .glow()
            .build() };
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(textureFont) };
    }
}
