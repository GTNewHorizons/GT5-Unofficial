package gregtech.common.tileentities.machines.basic;

import static gregtech.api.enums.GTValues.V;
import static gregtech.api.enums.Textures.BlockIcons.*;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.GTMod;
import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTETieredMachineBlock;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gregtech.common.misc.WorkAreaChunk;
import gregtech.common.misc.workarea.IWorkAreaProvider;
import gregtech.common.misc.workarea.WorkAreaProviderRegistry;

@IMetaTileEntity.SkipGenerateDescription
public class MTEMagLevPylon extends MTETieredMachineBlock implements IWorkAreaProvider {

    private final static int BASE_PYLON_RANGE = 16;

    /** Client only, shared by all pylons */
    private static boolean showRanges = false;

    private final int poweredRange = getPylonRange(mTier, true);
    private final int unpoweredRange = getPylonRange(mTier, false);
    private final long powerCost = getPylonPowerCost(mTier);
    private int playersConnected;
    private int range = -1;

    public MTEMagLevPylon(int aID, String aName, String aNameRegional, int aTier) {
        super(aID, aName, aNameRegional, aTier, 0, new String[] { "gt.blockmachines.basicmachine.maglev.tooltip" });
    }

    @Override
    public String[] getDescription() {
        return GTSplit.splitLocalizedFormatted(
            "gt.blockmachines.basicmachine.maglev.tooltip",
            getPylonRange(mTier, false),
            getPylonRange(mTier, true),
            getPylonPowerCost(mTier));
    }

    public MTEMagLevPylon(String aName, int aTier, int aInvSlotCount, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aInvSlotCount, aDescription, aTextures);
    }

    // Active state of machine is used to control the animated texture
    // Should only be active when a player is connected
    // If machine is fully disabled, also disable the tether and active state
    // EU should only drain when a player is connected
    // Tether range is determined if the machine has enough EU
    @Override
    public void onPostTick(IGregTechTileEntity mte, long tick) {
        if (!mte.isServerSide()) {
            // The renderer drops hidden providers itself
            if (showRanges) WorkAreaProviderRegistry.setActive(this, true);
            return;
        }
        if (mte.isAllowedToWork()) {
            boolean playerConnected = hasPlayerConnected();
            mte.setActive(playerConnected);
            int prevRange = range;
            if (mte.isUniversalEnergyStored(powerCost)) {
                range = poweredRange;
                if (playerConnected) {
                    mte.decreaseStoredEnergyUnits(powerCost, false);
                }
            } else {
                range = unpoweredRange;
            }
            if (prevRange != range) {
                GTMod.proxy.tetherManager.registerPylon(mte, this, range);
            }
        } else {
            if (range != -1) {
                mte.setActive(false);
                GTMod.proxy.tetherManager.unregisterPylon(mte);
                range = -1;
            }
        }
    }

    @Override
    public void onRemoval() {
        if (this.getBaseMetaTileEntity()
            .isServerSide()) {
            GTMod.proxy.tetherManager.unregisterPylon(getBaseMetaTileEntity());
        }
    }

    @Override
    public void onUnload() {
        if (this.getBaseMetaTileEntity()
            .isServerSide()) {
            GTMod.proxy.tetherManager.unregisterPylon(getBaseMetaTileEntity());
        } else {
            WorkAreaProviderRegistry.unregister(this);
        }
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity baseMetaTileEntity, EntityPlayer player) {
        if (player.getHeldItem() != null) return false;
        if (baseMetaTileEntity.isClientSide()) toggleRanges(player);
        return true;
    }

    /** Hide the ranges again when joining another world */
    public static void resetRanges() {
        showRanges = false;
    }

    private static void toggleRanges(EntityPlayer player) {
        showRanges = !showRanges;
        GTUtility.sendChatTrans(player, showRanges ? "GT5U.maglevPylon.range_shown" : "GT5U.maglevPylon.range_hidden");
    }

    @Override
    public byte getUpdateData() {
        return (byte) Math.max(0, range);
    }

    @Override
    public void onValueUpdate(byte value) {
        range = value;
    }

    @Override
    public boolean isWorkAreaShown() {
        return showRanges;
    }

    @Override
    public World getWorkAreaWorld() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        return base == null ? null : base.getWorld();
    }

    @Override
    public AxisAlignedBB getWorkAreaAABB() {
        if (range <= 0) return null;
        IGregTechTileEntity base = getBaseMetaTileEntity();
        int x = base.getXCoord();
        int y = base.getYCoord();
        int z = base.getZCoord();
        return AxisAlignedBB
            .getBoundingBox(x - range, y - range, z - range, x + range + 1, y + range + 1, z + range + 1);
    }

    @Override
    public boolean isWorkAreaMerged() {
        return true;
    }

    @Override
    public boolean shouldRenderWorkAreaChunkNumbers() {
        return false;
    }

    @Override
    public List<WorkAreaChunk> getWorkAreaChunksInWorkOrder() {
        return Collections.emptyList();
    }

    @Override
    public int getCurrentWorkAreaOrder() {
        return 0;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEMagLevPylon(
            this.mName,
            this.mTier,
            this.mInventory.length,
            this.mDescriptionArray,
            this.mTextures);
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return true;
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
    public boolean isTeleporterCompatible() {
        return false;
    }

    @Override
    public long getMinimumStoredEU() {
        return 512L;
    }

    @Override
    public long maxEUStore() {
        return 512L + V[mTier] * 50;
    }

    @Override
    public long maxEUInput() {
        return V[mTier];
    }

    @Override
    public long maxAmperesIn() {
        return 2;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        if (side == ForgeDirection.UP || side == ForgeDirection.DOWN)
            return new ITexture[] { MACHINE_CASINGS[mTier][colorIndex + 1] };
        if (active) return new ITexture[] { MACHINE_CASINGS[mTier][colorIndex + 1],
            TextureFactory.of(OVERLAY_MAGLEV_ACTIVE), TextureFactory.builder()
                .addIcon(OVERLAY_MAGLEV_ACTIVE_GLOW)
                .glow()
                .build() };
        return new ITexture[] { MACHINE_CASINGS[mTier][colorIndex + 1], TextureFactory.of(OVERLAY_MAGLEV) };
    }

    @Override
    public ITexture[][][] getTextureSet(ITexture[] aTextures) {
        return null;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {}

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {}

    private boolean hasPlayerConnected() {
        return playersConnected > 0;
    }

    public void connectPlayer() {
        playersConnected++;
    }

    public void disconnectPlayer() {
        playersConnected--;
        playersConnected = Math.max(0, playersConnected);
    }

    /**
     * MV (2) = 16 HV (3) = 32 EV (4) = 48
     */
    private static int getPylonRange(int tier, boolean powered) {
        return (int) ((powered ? 1 : 0.5) * (tier - 1) * BASE_PYLON_RANGE);
    }

    private static long getPylonPowerCost(int tier) {
        return GTValues.VP[tier];
    }
}
