package gtPlusPlus.xmod.gregtech.common.tileentities.automation;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public class MTETesseractTerminal extends MTETesseractBase {

    private boolean wasConnected;
    public static boolean interDimensionalTesseractAllowed = true;
    private static int TESSERACT_ENERGY_COST_DIMENSIONAL = 512;

    public MTETesseractTerminal(int id, String name, String regionalName, int tier) {
        super(id, name, regionalName, tier);
    }

    public MTETesseractTerminal(String name, int tier, String[] description, ITexture[][][] textures) {
        super(name, tier, description, textures);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new MTETesseractTerminal(getMetaName(), (int) getInputTier(), new String[0], mTextures);
    }

    @Override
    public long getMinimumStoredEU() {
        return getBaseMetaTileEntity().getEUCapacity() / 100;
    }

    @Override
    public long maxEUInput() {
        return TESSERACT_ENERGY_COST_DIMENSIONAL;
    }

    @Override
    public long maxEUStore() {
        return (long) TESSERACT_ENERGY_COST_DIMENSIONAL * 8 * 32;
    }

    @Override
    public void onConfigLoad() {
        interDimensionalTesseractAllowed = true;
        TESSERACT_ENERGY_COST_DIMENSIONAL = 2048;
    }

    @Override
    protected String getNotOwnerKey() {
        return "GT5U.chat.tesseract.terminal.not_owner";
    }

    @Nullable
    public MTETesseractGenerator getTesseract(int frequency, boolean workIrrelevant) {
        if (!isServerTile()) return null;
        MTETesseractGenerator generator = TesseractRegistry.get(ownerUuid, frequency);
        if (generator == null || !generator.isValidTesseractGenerator(null, workIrrelevant)) return null;
        if (!interDimensionalTesseractAllowed && generator.getBaseMetaTileEntity()
            .getWorld() != getBaseMetaTileEntity().getWorld()) return null;
        return generator;
    }

    @Override
    protected MTETesseractGenerator getSource() {
        return getTesseract(frequency, false);
    }

    @Override
    protected int getConnectionStatus() {
        return isServerTile() && getBaseMetaTileEntity().isAllowedToWork() && getSource() != null ? CONNECTED
            : DISCONNECTED;
    }

    @Override
    public ItemStack[] getStoredItemData() {
        if (getConnectionStatus() == DISCONNECTED) return null;
        return super.getStoredItemData();
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        if (!base.isServerSide()) return;
        resolveOwner();
        MTETesseractGenerator generator = base.isAllowedToWork() ? getTesseract(frequency, true) : null;
        boolean connected = generator != null && generator.addEnergyConsumption(this)
            && generator.isValidTesseractGenerator(null, false);
        if (connected != wasConnected) {
            wasConnected = connected;
            base.issueBlockUpdate();
            if (connected) base.decreaseStoredEnergyUnits(128, false);
        }
    }
}
