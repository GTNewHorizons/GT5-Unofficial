package gtPlusPlus.xmod.gregtech.common.tileentities.automation;

import java.util.Objects;
import java.util.UUID;

import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public class MTETesseractGenerator extends MTETesseractBase {

    public static int TESSERACT_ENERGY_COST_DIMENSIONAL = 512;
    public static int TESSERACT_ENERGY_COST = 128;
    private int workingTicks;
    private long neededEnergy;

    private UUID registeredOwner;
    private int registeredFrequency;

    public MTETesseractGenerator(int id, String name, String regionalName, int tier) {
        super(id, name, regionalName, tier);
    }

    public MTETesseractGenerator(String name, int tier, String[] description, ITexture[][][] textures) {
        super(name, tier, description, textures);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new MTETesseractGenerator(getMetaName(), (int) getInputTier(), new String[0], mTextures);
    }

    @Override
    public boolean isEnetInput() {
        return true;
    }

    @Override
    public boolean isInputFacing(ForgeDirection side) {
        return true;
    }

    @Override
    public long getMinimumStoredEU() {
        return getBaseMetaTileEntity().getEUCapacity() / 2;
    }

    @Override
    public long maxEUInput() {
        return 512;
    }

    @Override
    public long maxEUStore() {
        return 512 * 32;
    }

    @Override
    public void onConfigLoad() {
        TESSERACT_ENERGY_COST = 128 * 4;
        TESSERACT_ENERGY_COST_DIMENSIONAL = 512 * 4;
    }

    @Override
    public void onServerStart() {
        TesseractRegistry.clear();
    }

    @Override
    protected MTETesseractGenerator getSource() {
        return this;
    }

    @Override
    protected String getNotOwnerKey() {
        return "GT5U.chat.tesseract.generator.not_owner";
    }

    @Override
    protected int getConnectionStatus() {
        if (!isServerTile()) return DISCONNECTED;
        MTETesseractGenerator generator = TesseractRegistry.get(ownerUuid, frequency);
        if (generator != null && generator != this) return OCCUPIED;
        return generator == this && workingTicks >= 20 ? CONNECTED : DISCONNECTED;
    }

    public boolean isValidTesseractGenerator(String ownerName, boolean workIrrelevant) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        return isServerTile() && !base.isInvalidTileEntity()
            && !base.isDead()
            && base.getMetaTileEntity() == this
            && base.isAllowedToWork()
            && (ownerName == null || ownerName.equals(base.getOwnerName()))
            && (workIrrelevant || workingTicks >= 20);
    }

    public boolean addEnergyConsumption(MTETesseractTerminal terminal) {
        if (!isValidTesseractGenerator(null, true)) return false;
        neededEnergy += getTransferEnergyCost(
            terminal.getBaseMetaTileEntity()
                .getWorld() != getBaseMetaTileEntity().getWorld());
        return true;
    }

    static long getTransferEnergyCost(boolean interDimensional) {
        return 4L * (interDimensional ? TESSERACT_ENERGY_COST_DIMENSIONAL : TESSERACT_ENERGY_COST);
    }

    private void unregister() {
        if (registeredOwner != null) {
            TesseractRegistry.unregister(registeredOwner, registeredFrequency, this);
            registeredOwner = null;
        }
    }

    private void disconnect() {
        unregister();
        workingTicks = 0;
    }

    @Override
    protected void onFrequencyChanged() {
        disconnect();
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        if (base.isServerSide()) {
            resolveOwner();
            boolean wasConnected = workingTicks >= 20;
            if (!Objects.equals(registeredOwner, ownerUuid) || registeredFrequency != frequency) disconnect();
            boolean powered = base.isAllowedToWork() && base.decreaseStoredEnergyUnits(neededEnergy, false);
            neededEnergy = 0;
            if (powered && TesseractRegistry.register(ownerUuid, frequency, this)) {
                registeredOwner = ownerUuid;
                registeredFrequency = frequency;
                if (workingTicks < 20) workingTicks++;
            } else {
                disconnect();
            }
            if (wasConnected != (workingTicks >= 20)) base.issueBlockUpdate();
        }
        super.onPostTick(base, tick);
    }

    @Override
    public void onDisableWorking() {
        disconnect();
        super.onDisableWorking();
    }

    @Override
    public void onUnload() {
        disconnect();
        super.onUnload();
    }

    @Override
    public void inValidate() {
        disconnect();
        super.inValidate();
    }

    @Override
    public void onRemoval() {
        disconnect();
        super.onRemoval();
    }
}
