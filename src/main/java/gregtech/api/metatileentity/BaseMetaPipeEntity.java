package gregtech.api.metatileentity;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import gregtech.api.GregTechAPI;
import gregtech.api.covers.CoverRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.HarvestTool;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.graphs.GenerateNodeMap;
import gregtech.api.graphs.Lock;
import gregtech.api.graphs.Node;
import gregtech.api.graphs.paths.NodePath;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IConnectable;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IDebugableTileEntity;
import gregtech.api.interfaces.tileentity.IPipeRenderedTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.common.covers.Cover;
import io.netty.buffer.ByteBuf;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

/**
 * NEVER INCLUDE THIS FILE IN YOUR MOD!!!
 * <p/>
 * This is the main TileEntity for EVERYTHING.
 */
public class BaseMetaPipeEntity extends CommonBaseMetaTileEntity
    implements IPipeRenderedTileEntity, IDebugableTileEntity {

    private static final Set<BaseMetaPipeEntity> MANAGED_CABLES = Collections.newSetFromMap(new IdentityHashMap<>());

    public byte mConnections = IConnectable.NO_CONNECTION;
    protected MetaPipeEntity mMetaTileEntity;
    private boolean mWorkUpdate = false, mWorks = true;
    private byte oldConnections = 0;
    protected Node node;
    protected NodePath nodePath;
    private int nodePathConnections;
    private final boolean cableBaseType;
    private boolean managedCableInitialized;
    private boolean connectionCheckPending;
    // Connected sides that had a tile entity when the graph last walked this node.
    private int occupiedConnectedSides;

    public Node getNode() {
        return node;
    }

    public void setNode(Node node) {
        this.node = node;
    }

    /** Recorded by the graph walk so neighbour updates can spot endpoints added or removed at open connections. */
    public void setOccupiedConnectedSides(int sides) {
        occupiedConnectedSides = sides;
    }

    private int scanOccupiedConnectedSides() {
        int sides = 0;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (mMetaTileEntity.isConnectedAtSide(side) && getTileEntityAtSide(side) != null) sides |= side.flag;
        }
        return sides;
    }

    public NodePath getNodePath() {
        return nodePath;
    }

    public void setNodePath(NodePath nodePath) {
        this.nodePath = nodePath;
        nodePathConnections = nodePath == null || mMetaTileEntity == null ? 0 : mMetaTileEntity.mConnections;
    }

    public Node getNodeMap() {
        return node != null ? node : nodePath == null ? null : nodePath.getNodeMap();
    }

    public void addToLock(TileEntity tileEntity, ForgeDirection side) {
        if (node != null) {
            final Lock lock = node.locks[side.ordinal()];
            if (lock != null) {
                lock.addTileEntity(tileEntity);
            }
        } else if (nodePath != null) {
            nodePath.lock.addTileEntity(tileEntity);
        }
    }

    public void removeFromLock(TileEntity tileEntity, ForgeDirection side) {
        if (node != null) {
            final Lock lock = node.locks[side.ordinal()];
            if (lock != null) {
                lock.removeTileEntity(tileEntity);
            }
        } else if (nodePath != null) {
            nodePath.lock.removeTileEntity(tileEntity);
        }
    }

    public void reloadLocks() {
        final IMetaTileEntity meta = getMetaTileEntity();
        if (meta instanceof MetaPipeEntity) {
            ((MetaPipeEntity) meta).reloadLocks();
        }
    }

    public BaseMetaPipeEntity() {
        this(false);
    }

    public BaseMetaPipeEntity(int baseType) {
        this(
            baseType == HarvestTool.CutterLevel0.toTileEntityBaseType()
                || baseType == HarvestTool.CutterLevel1.toTileEntityBaseType());
    }

    private BaseMetaPipeEntity(boolean cableBaseType) {
        this.cableBaseType = cableBaseType;
        mTickDisabled = cableBaseType;
    }

    @Override
    public boolean canUpdate() {
        return !isNonTickingCable();
    }

    boolean isNonTickingCable() {
        // Addon subclasses may depend on the normal pre/post tick callbacks.
        return mMetaTileEntity == null ? cableBaseType
            : mMetaTileEntity instanceof MTECable cable && cable.isBuiltinCable();
    }

    @Override
    public void enableTicking() {
        if (isNonTickingCable()) {
            scheduleManagedCableTick();
        } else {
            super.enableTicking();
        }
    }

    void scheduleConnectionCheck() {
        connectionCheckPending = true;
        scheduleManagedCableTick();
    }

    private void scheduleManagedCableTick() {
        mTickDisabled = true;
        if (worldObj != null && !worldObj.isRemote) MANAGED_CABLES.add(this);
    }

    public static void tickManagedCables() {
        if (MANAGED_CABLES.isEmpty()) return;
        for (BaseMetaPipeEntity cable : new ArrayList<>(MANAGED_CABLES)) {
            try {
                if (!cable.tickManagedCable()) MANAGED_CABLES.remove(cable);
            } catch (Exception e) {
                GT_FML_LOGGER.error(
                    "Error updating non-ticking cable {} at ({}, {}, {})",
                    cable.getMetaTileID(),
                    cable.xCoord,
                    cable.yCoord,
                    cable.zCoord,
                    e);
            }
        }
    }

    public static void unloadManagedCables(World world) {
        for (BaseMetaPipeEntity cable : new ArrayList<>(MANAGED_CABLES)) {
            if (cable.worldObj != world) continue;
            try {
                cable.onChunkUnload();
            } catch (Exception e) {
                GT_FML_LOGGER.error(
                    "Error unloading non-ticking cable {} at ({}, {}, {})",
                    cable.getMetaTileID(),
                    cable.xCoord,
                    cable.yCoord,
                    cable.zCoord,
                    e);
            } finally {
                MANAGED_CABLES.remove(cable);
            }
        }
    }

    public static void clearManagedCables() {
        MANAGED_CABLES.clear();
    }

    private boolean tickManagedCable() {
        if (worldObj == null || worldObj.isRemote
            || isInvalid()
            || worldObj.getTileEntity(xCoord, yCoord, zCoord) != this
            || !isNonTickingCable()) return false;
        if (!hasValidMetaTileEntity()) return false;

        initializeManagedCable(true);
        final boolean autoConnect = !mMetaTileEntity.getGT6StyleConnection();
        if (connectionCheckPending || autoConnect && worldObj.getTotalWorldTime() % 20 == 0) {
            connectionCheckPending = false;
            mMetaTileEntity.checkConnections();
            updateConnections();
            joinEnet();
        }
        if (getValidCoversMask() != 0 && !doCoverThings()) return false;

        syncConnectionToClient();
        handleUpdateDataChangeServer();
        handleSidedRedstoneChangeServer();
        mWorkUpdate = mInventoryChanged = false;
        return autoConnect || connectionCheckPending || getValidCoversMask() != 0;
    }

    private void initializeManagedCable(boolean serverSide) {
        if ((managedCableInitialized && mTickTimer != 0) || !hasValidMetaTileEntity()) return;
        handleFirstTick(serverSide);
        mTickTimer = 20;
        managedCableInitialized = true;
        if (serverSide) {
            markCableTopologyChanged(true);
            GregTechAPI.causeCableUpdate(worldObj, xCoord, yCoord, zCoord);
            connectionCheckPending = true;
            issueBlockUpdate();
        }
    }

    private void initializeManagedCableOnClient() {
        if (worldObj == null || !worldObj.isRemote || !isNonTickingCable()) return;
        if (managedCableInitialized && mTickTimer != 0) {
            requestCoverDataIfNeeded();
        } else {
            initializeManagedCable(false);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        try {
            super.writeToNBT(nbt);
        } catch (Exception e) {
            GT_FML_LOGGER.error("Encountered CRITICAL ERROR while saving MetaTileEntity", e);
        }
        try {
            nbt.setInteger("mID", mID);
            writeCoverNBT(nbt, false);
            writeCommonNBT(nbt);
            nbt.setByte("mConnections", mConnections);
            nbt.setBoolean("mWorks", !mWorks);
        } catch (Exception e) {
            GT_FML_LOGGER.error("Encountered CRITICAL ERROR while saving MetaTileEntity", e);
        }
        saveMetaTileNBT(nbt);
    }

    @Override
    public void readFromNBT(NBTTagCompound aNBT) {
        super.readFromNBT(aNBT);
        setInitialValuesAsNBT(aNBT, (short) 0);
    }

    @Override
    public void setInitialValuesAsNBT(NBTTagCompound aNBT, short aID) {
        if (aNBT == null) {
            if (aID > 0) mID = aID;
            else mID = mID > 0 ? mID : 0;
            if (mID != 0) createNewMetatileEntity(mID);
        } else {
            if (aID <= 0) mID = (short) aNBT.getInteger("mID");
            else mID = aID;
            mConnections = aNBT.getByte("mConnections");
            mWorks = !aNBT.getBoolean("mWorks");

            readCommonNBT(aNBT);
            readCoverNBT(aNBT);
            loadMetaTileNBT(aNBT);
        }
        initializeManagedCableOnClient();
    }

    @Override
    public void updateEntityProfiled() {
        if (!hasValidMetaTileEntity()) {
            if (mMetaTileEntity == null) return;
            mMetaTileEntity.setBaseMetaTileEntity(this);
        }
        final boolean isServerSide = isServerSide();
        if (hasValidMetaTileEntity()) {
            if (mTickTimer++ == 0) {
                handleFirstTick(isServerSide);
                if (!hasValidMetaTileEntity()) {
                    return;
                }
            }
            if (!isServerSide) {
                handleBlockUpdateClient();

                if (!mNeedsClientTick) {
                    mWorkUpdate = mInventoryChanged = false;
                    tryDisableTicking();
                    return;
                }
            } else {
                if (mTickTimer > 10) {
                    if (!doCoverThings()) {
                        return;
                    }
                    updateConnections();
                }
            }
            mMetaTileEntity.onPreTick(this, mTickTimer);
            if (!hasValidMetaTileEntity()) {
                return;
            }
            if (isServerSide) {
                if (mTickTimer == 10) {
                    issueBlockUpdate();
                    joinEnet();
                }
                handlePositionChange();
            }
            mMetaTileEntity.onPostTick(this, mTickTimer);
            if (!hasValidMetaTileEntity()) {
                return;
            }
            if (isServerSide) {
                if (mTickTimer > 10) {
                    syncConnectionToClient();
                    handleUpdateDataChangeServer();
                }

                if (mNeedsBlockUpdate) {
                    doBlockUpdateServer();
                }

                if (mNeedsTileUpdate) {
                    worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
                    mNeedsTileUpdate = false;
                }
            }
        }
        mWorkUpdate = mInventoryChanged = false;
    }

    @Override
    public void onUnload() {
        MANAGED_CABLES.remove(this);
        if (canAccessData()) {
            onCoverUnload();
            mMetaTileEntity.onUnload();
        }
        invalidateNodeMap();
        super.onUnload();
    }

    public void onChunkLoad() {
        if (!isDead || !isNonTickingCable()) return;
        isDead = false;
        mTickTimer = 0;
        managedCableInitialized = false;
        connectionCheckPending = false;
        scheduleManagedCableTick();
        initializeManagedCableOnClient();
    }

    public void updateConnections() {
        if (mConnections == mMetaTileEntity.mConnections) {
            return;
        }
        markCableTopologyChanged();
        final int newConnections = mMetaTileEntity.mConnections;
        invalidateNodePaths(mConnections & ~newConnections);
        mConnections = (byte) newConnections;
        GregTechAPI.causeCableUpdate(worldObj, xCoord, yCoord, zCoord);
        syncConnectionToClient();
    }

    public final void syncConnectionToClient() {
        if (mConnections == oldConnections) {
            return;
        }
        oldConnections = mConnections;
        sendBlockEvent(GregTechTileClientEvents.CHANGE_COMMON_DATA, oldConnections);
    }

    @Override
    protected void onTickFail() {
        mMetaTileEntity.onTickFail(this, mTickTimer);
    }

    private byte getUpdateData() {
        IMetaTileEntity mte = getMetaTileEntity();
        return mte == null ? 0 : mte.getUpdateData();
    }

    @Override
    public final void tileWriteToStream(ByteBuf buffer) {
        super.tileWriteToStream(buffer);
        buffer.writeByte(mConnections);
        buffer.writeByte(getUpdateData());
        buffer.writeByte(getSidedRedstoneMask());
        buffer.writeByte(getColorRaw());
    }

    @Override
    public final void tileReadFromStream(ByteBuf buffer) {
        super.tileReadFromStream(buffer);
        receiveClientEvent(GregTechTileClientEvents.CHANGE_COMMON_DATA, buffer.readByte());
        receiveClientEvent(GregTechTileClientEvents.CHANGE_CUSTOM_DATA, buffer.readByte());
        receiveClientEvent(GregTechTileClientEvents.CHANGE_REDSTONE_OUTPUT, buffer.readByte());
        receiveClientEvent(GregTechTileClientEvents.CHANGE_COLOR, buffer.readByte());
        initializeManagedCableOnClient();
    }

    @Override
    public boolean receiveClientEvent(int aEventID, int aValue) {
        super.receiveClientEvent(aEventID, aValue);

        if (hasValidMetaTileEntity()) {
            try {
                mMetaTileEntity.receiveClientEvent((byte) aEventID, (byte) aValue);
            } catch (Exception e) {
                GT_FML_LOGGER.error("Encountered Exception while receiving Data from the Server", e);
            }
        }

        if (isClientSide()) {
            switch (aEventID) {
                case GregTechTileClientEvents.CHANGE_COMMON_DATA -> mConnections = (byte) aValue;
                case GregTechTileClientEvents.CHANGE_CUSTOM_DATA -> {
                    if (hasValidMetaTileEntity()) mMetaTileEntity.onValueUpdate((byte) aValue);
                }
                case GregTechTileClientEvents.CHANGE_COLOR -> {
                    if (aValue > 16 || aValue < 0) aValue = 0;
                    setColorRaw((byte) aValue);
                }
                case GregTechTileClientEvents.CHANGE_REDSTONE_OUTPUT -> setRedstoneOutput(aValue);
                case GregTechTileClientEvents.DO_SOUND -> {
                    if (hasValidMetaTileEntity() && isClientSettled())
                        mMetaTileEntity.doSound((byte) aValue, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5);
                }
                case GregTechTileClientEvents.START_SOUND_LOOP -> {
                    if (hasValidMetaTileEntity() && isClientSettled())
                        mMetaTileEntity.startSoundLoop((byte) aValue, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5);
                }
                case GregTechTileClientEvents.STOP_SOUND_LOOP -> {
                    if (hasValidMetaTileEntity() && isClientSettled())
                        mMetaTileEntity.stopSoundLoop((byte) aValue, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5);
                }
            }
            issueTextureUpdate();
        }
        return true;
    }

    @Override
    public void addDebugInfoComp(EntityPlayer player, int logLevel, ArrayList<IChatComponent> components) {
        if (logLevel > 3) {
            components.add(
                new ChatComponentTranslation(
                    "GT5U.scanner.debug.meta_id.v2",
                    new ChatComponentText(String.valueOf(mID))
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE)),
                    new ChatComponentTranslation(
                        hasValidMetaTileEntity() ? "GT5U.multiblock.scanner.valid" : "GT5U.multiblock.scanner.invalid"),
                    (mMetaTileEntity == null
                        ? new ChatComponentTranslation("GT5U.multiblock.scanner.is_meta_tile_entity")
                        : new ChatComponentText(""))));
        }
        if (logLevel > 1) {
            addProfilingInformation(components);
            if (mMetaTileEntity != null) {
                components.add(
                    new ChatComponentTranslation(
                        mMetaTileEntity.isAccessAllowed(player) ? "GT5U.scanner.debug.accessible"
                            : "GT5U.scanner.debug.not_accessible"));
            }
        }
        if (joinedIc2Enet) components.add(new ChatComponentTranslation("GT5U.scanner.debug.ic2_enet"));
        if (mMetaTileEntity != null) mMetaTileEntity.addSpecialDebugInfoComp(this, player, logLevel, components);
    }

    @Override
    public boolean isGivingInformation() {
        return canAccessData() && mMetaTileEntity.isGivingInformation();
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        if (canAccessData()) {
            getMetaTileEntity().getInfoData(info);
        }
    }

    @Override
    public Map<String, String> getInfoMap() {
        return canAccessData() ? getMetaTileEntity().getInfoMap() : Collections.emptyMap();
    }

    @Override
    public ForgeDirection getBackFacing() {
        return getFrontFacing().getOpposite();
    }

    @Override
    public ForgeDirection getFrontFacing() {
        return ForgeDirection.UNKNOWN;
    }

    @Override
    public void setFrontFacing(ForgeDirection aFacing) {
        doEnetUpdate();
    }

    @Override
    public int getSizeInventory() {
        if (canAccessData()) return mMetaTileEntity.getSizeInventory();
        return 0;
    }

    @Override
    public ItemStack getStackInSlot(int aIndex) {
        if (canAccessData()) return mMetaTileEntity.getStackInSlot(aIndex);
        return null;
    }

    @Override
    public void setInventorySlotContents(int aIndex, ItemStack aStack) {
        markDirty();
        mInventoryChanged = true;
        if (canAccessData()) mMetaTileEntity
            .setInventorySlotContents(aIndex, worldObj.isRemote ? aStack : GTOreDictUnificator.setStack(true, aStack));
    }

    @Override
    public String getInventoryName() {
        if (canAccessData()) return mMetaTileEntity.getInventoryName();
        if (GregTechAPI.METATILEENTITIES[mID] != null) return GregTechAPI.METATILEENTITIES[mID].getInventoryName();
        return "";
    }

    @Override
    public int getInventoryStackLimit() {
        if (canAccessData()) return mMetaTileEntity.getInventoryStackLimit();
        return 64;
    }

    @Override
    public void openInventory() {
        /* Do nothing */
    }

    @Override
    public void closeInventory() {
        /* Do nothing */
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer aPlayer) {
        return hasValidMetaTileEntity() && mTickTimer > 1
            && getTileEntityOffset(0, 0, 0) == this
            && aPlayer.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) < 64
            && mMetaTileEntity.isAccessAllowed(aPlayer);
    }

    @Override
    public void validate() {
        super.validate();
        mTickTimer = 0;
        managedCableInitialized = false;
        connectionCheckPending = false;
        if (isNonTickingCable()) scheduleManagedCableTick();
        initializeManagedCableOnClient();
    }

    @Override
    public void invalidate() {
        MANAGED_CABLES.remove(this);
        tileEntityInvalid = false;
        final boolean validMetaTileEntity = hasValidMetaTileEntity();
        if (validMetaTileEntity) {
            mMetaTileEntity.onRemoval();
        }
        invalidateNodeMap();
        if (validMetaTileEntity) mMetaTileEntity.setBaseMetaTileEntity(null);
        leaveEnet();
        super.invalidate();
    }

    private void markCableTopologyChanged() {
        markCableTopologyChanged(false);
    }

    private void markCableTopologyChanged(boolean clear) {
        if (mMetaTileEntity instanceof MTECable) {
            final Node nodeMap = getNodeMap();
            if (clear) invalidateNodeMap();
            else if (nodeMap != null) nodeMap.invalidateNodeMap();
            if (worldObj == null) return;
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                final int x = xCoord + side.offsetX;
                final int y = yCoord + side.offsetY;
                final int z = zCoord + side.offsetZ;
                if (!worldObj.blockExists(x, y, z)) continue;
                final TileEntity tile = worldObj.getTileEntity(x, y, z);
                if (tile instanceof BaseMetaPipeEntity pipe && pipe.mMetaTileEntity instanceof MTECable) {
                    final Node neighbourMap = pipe.getNodeMap();
                    if (clear) pipe.invalidateNodeMap();
                    else if (neighbourMap != null) neighbourMap.invalidateNodeMap();
                }
            }
        }
    }

    private void invalidateNodeMap() {
        if (node != null) {
            GenerateNodeMap.clearNodeMap(node, -1);
        } else if (nodePath != null) {
            nodePath.invalidateNodeMap();
        }
    }

    private void invalidateNodePaths(int removedConnections) {
        if (node != null) {
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                if ((removedConnections & side.flag) != 0 && node.mNodePaths[side.ordinal()] != null) {
                    node.mNodePaths[side.ordinal()].invalidate();
                }
            }
        } else if (nodePath != null && (removedConnections & nodePathConnections) != 0) {
            nodePath.invalidate();
        }
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack stack = getStackInSlot(slot);
        if (stack != null) setInventorySlotContents(slot, null);
        return stack;
    }

    /**
     * Checks validity of meta tile and delegates to it
     */
    @Override
    public void onMachineBlockUpdate() {
        if (!isNonTickingCable()) invalidateNodeMap();
        if (canAccessData()) mMetaTileEntity.onMachineBlockUpdate();
    }

    /**
     * Checks validity of meta tile and delegates to it
     */
    @Override
    public boolean isMachineBlockUpdateRecursive() {
        return canAccessData() && mMetaTileEntity.isMachineBlockUpdateRecursive();
    }

    @Override
    public int getProgress() {
        return canAccessData() ? mMetaTileEntity.getProgresstime() : 0;
    }

    @Override
    public int getMaxProgress() {
        return canAccessData() ? mMetaTileEntity.maxProgresstime() : 0;
    }

    @Override
    public boolean increaseProgress(int aProgressAmountInTicks) {
        return canAccessData() && mMetaTileEntity.increaseProgress(aProgressAmountInTicks) != aProgressAmountInTicks;
    }

    @Override
    public boolean hasThingsToDo() {
        return getMaxProgress() > 0;
    }

    @Override
    public void enableWorking() {
        if (!mWorks) mWorkUpdate = true;
        mWorks = true;
        reloadLocks();
    }

    @Override
    public void disableWorking() {
        mWorks = false;
        reloadLocks();
    }

    @Override
    public boolean isAllowedToWork() {
        return mWorks;
    }

    @Override
    public boolean hasWorkJustBeenEnabled() {
        return mWorkUpdate;
    }

    @Override
    public int getMetaTileID() {
        return mID;
    }

    @Override
    public int setMetaTileID(short aID) {
        return mID = aID;
    }

    @Override
    public void scheduleTexturePacket() {}

    @Nullable
    @Override
    public <T> T getCapability(@NotNull Class<T> capability, @NotNull ForgeDirection side) {
        if (canAccessData()) {
            return mMetaTileEntity.getCapability(capability, side);
        }
        return null;
    }

    @Override
    public boolean isActive() {
        return false;
    }

    @Override
    public void setActive(boolean aActive) {
        /* Do nothing */
    }

    @Override
    public long getTimer() {
        return mTickTimer;
    }

    @Override
    public boolean decreaseStoredEnergyUnits(long aEnergy, boolean aIgnoreTooLessEnergy) {
        return false;
    }

    @Override
    public boolean increaseStoredEnergyUnits(long aEnergy, boolean aIgnoreTooMuchEnergy) {
        return false;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return false;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side, boolean waitForActive) {
        return false;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return false;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side, boolean waitForActive) {
        return false;
    }

    @Override
    public long getOutputAmperage() {
        return 0;
    }

    @Override
    public long getOutputVoltage() {
        return 0;
    }

    @Override
    public long getInputAmperage() {
        return 0;
    }

    @Override
    public long getInputVoltage() {
        return 0;
    }

    @Override
    public long getUniversalEnergyStored() {
        return Math.max(getStoredEU(), getStoredSteam());
    }

    @Override
    public long getUniversalEnergyCapacity() {
        return Math.max(getEUCapacity(), getSteamCapacity());
    }

    @Override
    public long getStoredEU() {
        return 0;
    }

    @Override
    public long getEUCapacity() {
        return 0;
    }

    @Override
    public ITexture[] getTexture(Block aBlock, ForgeDirection side) {
        return getTexture(side);
    }

    @Override
    public ITexture[] getTexture(ForgeDirection side) {
        final ITexture rIcon = getCoverTexture(side);
        if (rIcon != null) return new ITexture[] { rIcon };
        return getTextureUncovered(side);
    }

    @Override
    public ITexture[] getTextureCovered(ForgeDirection side) {
        final ITexture coverTexture = getCoverTexture(side);
        final ITexture[] textureUncovered = getTextureUncovered(side);
        final ITexture[] textureCovered;
        if (coverTexture != null) {
            textureCovered = Arrays.copyOf(textureUncovered, textureUncovered.length + 1);
            textureCovered[textureUncovered.length] = coverTexture;
            return textureCovered;
        } else {
            return textureUncovered;
        }
    }

    @Override
    public ITexture[] getTextureUncovered(ForgeDirection sideDirection) {
        if (!hasValidMetaTileEntity()) return Textures.BlockIcons.ERROR_RENDERING;
        final int tConnections, connexions = mConnections;
        tConnections = switch (connexions) {
            case IConnectable.CONNECTED_WEST, IConnectable.CONNECTED_EAST -> IConnectable.CONNECTED_WEST
                | IConnectable.CONNECTED_EAST;
            case IConnectable.CONNECTED_DOWN, IConnectable.CONNECTED_UP -> IConnectable.CONNECTED_DOWN
                | IConnectable.CONNECTED_UP;
            case IConnectable.CONNECTED_NORTH, IConnectable.CONNECTED_SOUTH -> IConnectable.CONNECTED_NORTH
                | IConnectable.CONNECTED_SOUTH;
            default -> connexions;
        };
        return mMetaTileEntity.getTexture(
            this,
            sideDirection,
            tConnections,
            getColorization(),
            tConnections == 0 || (tConnections & sideDirection.flag) != 0,
            getOutputRedstoneSignal(sideDirection) > 0);
    }

    @Override
    void refreshMetaTileEntityValidity() {
        mMetaTileEntityValid = mMetaTileEntity != null && mMetaTileEntity.getBaseMetaTileEntity() == this;
        mNeedsClientTick = mMetaTileEntity == null || mMetaTileEntity.needsClientTick();
        if (isNonTickingCable()) scheduleManagedCableTick();
        else if (mTickDisabled) {
            if (worldObj == null) mTickDisabled = false;
            else super.enableTicking();
        }
    }

    @Override
    public void doExplosion(long aAmount) {
        if (canAccessData()) {
            mMetaTileEntity.onExplosion();
            mMetaTileEntity.doExplosion(aAmount);
        }
    }

    @Override
    public ArrayList<ItemStack> getDrops() {
        final ItemStack rStack = new ItemStack(GregTechAPI.sBlockMachines, 1, mID);
        final NBTTagCompound tNBT = new NBTTagCompound();

        writeCoverNBT(tNBT, true);

        if (hasValidMetaTileEntity()) mMetaTileEntity.setItemNBT(tNBT);
        if (!tNBT.hasNoTags()) rStack.setTagCompound(tNBT);

        onBaseTEDestroyed();
        return new ArrayList<>(Collections.singletonList(rStack));
    }

    @Override
    public boolean onRightclick(final EntityPlayer aPlayer, final ForgeDirection side, final float aX, final float aY,
        final float aZ) {
        final ForgeDirection wrenchingSide = GTUtility.determineWrenchingSide(side, aX, aY, aZ);
        final ForgeDirection effectiveSide = (!hasCoverAtSide(side)) ? wrenchingSide : side;
        Cover effectiveSideCover = getCoverAtSide(effectiveSide);
        final ItemStack tCurrentItem = aPlayer.inventory.getCurrentItem();

        if (tCurrentItem != null) {
            if (!hasCoverAtSide(effectiveSide)) {
                if (aPlayer.isSneaking() && CoverRegistry.isCover(tCurrentItem)) {
                    if (CoverRegistry.getCoverPlacer(tCurrentItem)
                        .isCoverPlaceable(effectiveSide, tCurrentItem, this)
                        && mMetaTileEntity.allowCoverOnSide(effectiveSide, tCurrentItem)) {

                        CoverRegistry.getCoverPlacer(tCurrentItem)
                            .placeCover(aPlayer, tCurrentItem, this, effectiveSide);
                        mMetaTileEntity.onCoverChangedServer();
                        mMetaTileEntity.markDirty();

                        if (!aPlayer.capabilities.isCreativeMode) tCurrentItem.stackSize--;
                        if (isServerSide()) {
                            sendSoundToPlayers(SoundResource.GTCEU_OP_WRENCH, 1.0F, 1);
                            issueTileUpdate();
                        } else {
                            issueTextureUpdate();
                        }
                    }
                    return true;
                }
            } else {
                if (aPlayer.isSneaking() && GTUtility.isStackInList(tCurrentItem, GregTechAPI.sCrowbarList)) {
                    if (isServerSide()) {
                        if (GTModHandler.damageOrDechargeItem(tCurrentItem, 1, 1000, aPlayer)) {
                            sendSoundToPlayers(SoundResource.RANDOM_BREAK, 1.0F, -1);
                            dropCover(effectiveSide, side);
                            mMetaTileEntity.onCoverChangedServer();
                            mMetaTileEntity.markDirty();
                        }
                    } else {
                        detachCover(effectiveSide);
                        issueTextureUpdate();
                    }
                    return true;
                }
            }
        }
        if (isClientSide()) {
            final ItemStack tCurrentItemClient = aPlayer.inventory.getCurrentItem();
            // The server handles these tools the same regardless of sneaking, so mirror that here too.
            if (isAlwaysHandledGtTool(tCurrentItemClient)) {
                return true;
            }

            // Place/configure Cover, sneak can also be: screwdriver, wrench, side cutter, soldering iron
            if (aPlayer.isSneaking()) {
                return predictSneakRightclick(tCurrentItemClient, effectiveSide, effectiveSideCover);
            }
        }
        if (isServerSide()) {
            if (tCurrentItem != null) {
                if (getColorization() >= 0
                    && GTUtility.areStacksEqual(new ItemStack(Items.water_bucket, 1), tCurrentItem)) {
                    mMetaTileEntity.markDirty();
                    tCurrentItem.func_150996_a(Items.bucket);
                    setColorization((byte) -1);
                    return true;
                }
                if (GTUtility.isStackInList(tCurrentItem, GregTechAPI.sWrenchList)) {

                    if (mMetaTileEntity.onWrenchRightClick(side, wrenchingSide, aPlayer, aX, aY, aZ, tCurrentItem)) {
                        mMetaTileEntity.markDirty();
                        GTModHandler.damageOrDechargeItem(tCurrentItem, 1, 1000, aPlayer);
                        sendSoundToPlayers(SoundResource.GTCEU_OP_WRENCH, 1.0F, 1);
                    }
                    return true;
                }
                if (GTUtility.isStackInList(tCurrentItem, GregTechAPI.sScrewdriverList)) {
                    if (!hasCoverAtSide(side) && hasCoverAtSide(wrenchingSide)) {
                        if (GTModHandler.damageOrDechargeItem(tCurrentItem, 1, 200, aPlayer)) {
                            getCoverAtSide(wrenchingSide).onCoverScrewdriverClick(aPlayer, 0.5F, 0.5F, 0.5F);
                            mMetaTileEntity.onScrewdriverRightClick(wrenchingSide, aPlayer, aX, aY, aZ, tCurrentItem);
                            mMetaTileEntity.markDirty();
                            sendSoundToPlayers(SoundResource.GTCEU_OP_SCREWDRIVER, 1.0F, 1);
                        }
                    } else {
                        if (GTModHandler.damageOrDechargeItem(tCurrentItem, 1, 1000, aPlayer)) {
                            getCoverAtSide(side).onCoverScrewdriverClick(aPlayer, aX, aY, aZ);
                            mMetaTileEntity.onScrewdriverRightClick(side, aPlayer, aX, aY, aZ, tCurrentItem);
                            mMetaTileEntity.markDirty();
                            sendSoundToPlayers(SoundResource.GTCEU_OP_SCREWDRIVER, 1.0F, 1);
                        }
                    }
                    return true;
                }

                if (GTUtility.isStackInList(tCurrentItem, GregTechAPI.sHardHammerList)) {
                    return true;
                }

                if (GTUtility.isStackInList(tCurrentItem, GregTechAPI.sSoftMalletList)) {
                    if (GTModHandler.damageOrDechargeItem(tCurrentItem, 1, 1000, aPlayer)) {
                        if (mWorks) disableWorking();
                        else enableWorking();
                        mMetaTileEntity.markDirty();
                        GTUtility.sendChatTrans(
                            aPlayer,
                            isAllowedToWork() ? "GT5U.chat.pipe.processing.enable"
                                : "GT5U.chat.pipe.processing.disable");
                        sendSoundToPlayers(SoundResource.GTCEU_OP_SOFT_HAMMER, 1.0F, 1);
                    }
                    return true;
                }

                if (GTUtility.isStackInList(tCurrentItem, GregTechAPI.sWireCutterList)) {
                    if (mMetaTileEntity
                        .onWireCutterRightClick(side, wrenchingSide, aPlayer, aX, aY, aZ, tCurrentItem)) {
                        mMetaTileEntity.markDirty();
                        // logic handled internally
                        sendSoundToPlayers(SoundResource.GTCEU_OP_WIRECUTTER, 1.0F, 1);
                    }
                    doEnetUpdate();
                    return true;
                }

                if (GTUtility.isStackInList(tCurrentItem, GregTechAPI.sSolderingToolList)) {
                    if (mMetaTileEntity
                        .onSolderingToolRightClick(side, wrenchingSide, aPlayer, aX, aY, aZ, tCurrentItem)) {
                        mMetaTileEntity.markDirty();
                        // logic handled internally
                        sendSoundToPlayers(SoundResource.IC2_TOOLS_BATTERY_USE, 1.0F, -1);
                    } else if (GTModHandler.useSolderingIron(tCurrentItem, aPlayer)) {
                        GTUtility.sendChatTrans(
                            aPlayer,
                            toggleStrongRedstone(wrenchingSide) ? "GT5U.chat.machine.redstone_output_set.strong"
                                : "GT5U.chat.machine.redstone_output_set.weak",
                            new ChatComponentTranslation(GTUtility.getUnlocalizedSideName(wrenchingSide)));
                        sendSoundToPlayers(SoundResource.IC2_TOOLS_BATTERY_USE, 3.0F, -1);
                    }
                    doEnetUpdate();
                    return true;
                }
            } else if (aPlayer.isSneaking()) { // Sneak click, no tool -> open cover config or turn back.
                return effectiveSideCover.isValid() && effectiveSideCover.onCoverShiftRightClick(aPlayer);
            }

            if (getCoverAtSide(side).onCoverRightClick(aPlayer, aX, aY, aZ)) return true;
        }
        if (!getCoverAtSide(side).isGUIClickable()) return false;
        try {
            if (!aPlayer.isSneaking() && hasValidMetaTileEntity()) {
                boolean value = mMetaTileEntity.onRightclick(this, aPlayer, side, aX, aY, aZ);
                mMetaTileEntity.markDirty();
                return value;
            }
        } catch (Exception e) {
            GT_FML_LOGGER.error("Encountered Exception while right clicking TileEntity", e);
        }

        return false;
    }

    /**
     * Tools the {@code isServerSide()} branch above always handles the same way regardless of {@code isSneaking()}.
     */
    private static boolean isAlwaysHandledGtTool(ItemStack tCurrentItem) {
        return tCurrentItem != null && (GTUtility.isStackInList(tCurrentItem, GregTechAPI.sWrenchList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sScrewdriverList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sHardHammerList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sSoftMalletList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sSolderingToolList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sWireCutterList));
    }

    /**
     * Client-side prediction of whether a sneak rightclick with this item will be handled by
     * {@code isServerSide()} above, so callers relying on the return value (e.g. Backhand) don't see a false
     * failure.
     */
    private boolean predictSneakRightclick(ItemStack tCurrentItem, ForgeDirection effectiveSide,
        Cover effectiveSideCover) {
        if (tCurrentItem == null) {
            return effectiveSideCover.hasCoverGUI();
        }

        if (getColorization() >= 0 && GTUtility.areStacksEqual(new ItemStack(Items.water_bucket, 1), tCurrentItem)) {
            return true;
        }

        if (GTUtility.isStackInList(tCurrentItem, GregTechAPI.sWrenchList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sScrewdriverList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sHardHammerList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sSoftMalletList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sSolderingToolList)
            || GTUtility.isStackInList(tCurrentItem, GregTechAPI.sWireCutterList)) {
            return true;
        }

        if (hasCoverAtSide(effectiveSide)) {
            if (GTUtility.isStackInList(tCurrentItem, GregTechAPI.sCrowbarList)) {
                return true;
            }
            return effectiveSideCover.hasCoverGUI();
        }

        if (CoverRegistry.isCover(tCurrentItem)) {
            // Checks the real placement conditions so an unplaceable cover correctly reports failure.
            return CoverRegistry.getCoverPlacer(tCurrentItem)
                .isCoverPlaceable(effectiveSide, tCurrentItem, this)
                && mMetaTileEntity.allowCoverOnSide(effectiveSide, tCurrentItem);
        }

        return effectiveSideCover.hasCoverGUI();
    }

    @Override
    public void onLeftclick(EntityPlayer aPlayer) {
        try {
            if (aPlayer != null && hasValidMetaTileEntity()) mMetaTileEntity.onLeftclick(this, aPlayer);
        } catch (Exception e) {
            GT_FML_LOGGER.error("Encountered Exception while left clicking TileEntity", e);
        }
    }

    @Override
    public boolean isDigitalChest() {
        return false;
    }

    @Override
    public ItemStack[] getStoredItemData() {
        return null;
    }

    @Override
    public void setItemCount(int aCount) {
        //
    }

    @Override
    public int getMaxItemCount() {
        return 0;
    }

    /**
     * Can put aStack into Slot
     */
    @Override
    public boolean isItemValidForSlot(int aIndex, ItemStack aStack) {
        return canAccessData() && mMetaTileEntity.isItemValidForSlot(aIndex, aStack);
    }

    /**
     * returns all valid Inventory Slots, no matter which Side (Unless it's covered). The Side Stuff is done in the
     * following two Functions.
     */
    @Override
    public int[] getAccessibleSlotsFromSide(int ordinalSide) {
        final Cover cover = getCoverAtSide(ForgeDirection.getOrientation(ordinalSide));
        if (canAccessData() && (cover.letsItemsOut(-1) || cover.letsItemsIn(-1)))
            return mMetaTileEntity.getAccessibleSlotsFromSide(ordinalSide);
        return GTValues.emptyIntArray;
    }

    /**
     * Can put aStack into Slot at Side
     */
    @Override
    public boolean canInsertItem(int aIndex, ItemStack aStack, int ordinalSide) {
        final Cover cover = getCoverAtSide(ForgeDirection.getOrientation(ordinalSide));
        return canAccessData() && cover.letsItemsIn(aIndex)
            && cover.allowsItemInsert(aStack)
            && mMetaTileEntity.canInsertItem(aIndex, aStack, ordinalSide);
    }

    /**
     * Can pull aStack out of Slot from Side
     */
    @Override
    public boolean canExtractItem(int aIndex, ItemStack aStack, int ordinalSide) {
        final ForgeDirection side = ForgeDirection.getOrientation(ordinalSide);
        final Cover cover = getCoverAtSide(side);
        return canAccessData() && cover.letsItemsOut(aIndex)
            && cover.allowsItemExtract(aStack)
            && mMetaTileEntity.canExtractItem(aIndex, aStack, ordinalSide);
    }

    @Override
    public boolean isUpgradable() {
        return false;
    }

    @Override
    public void setGenericRedstoneOutput(boolean aOnOff) {
        // Do nothing
    }

    @Override
    public final IMetaTileEntity getMetaTileEntity() {
        return hasValidMetaTileEntity() ? mMetaTileEntity : null;
    }

    @Override
    public final void setMetaTileEntity(IMetaTileEntity aMetaTileEntity) {
        mMetaTileEntity = (MetaPipeEntity) aMetaTileEntity;
        refreshMetaTileEntityValidity();
    }

    @Override
    public void setLightValue(byte aLightValue) {
        //
    }

    @Override
    public long getAverageElectricInput() {
        return 0;
    }

    @Override
    public long getAverageElectricOutput() {
        return 0;
    }

    @Override
    public String getOwnerName() {
        return "Player";
    }

    @Override
    public String setOwnerName(String aName) {
        return "Player";
    }

    @Override
    public UUID getOwnerUuid() {
        return GTUtility.defaultUuid;
    }

    @Override
    public void setOwnerUuid(UUID uuid) {}

    @Override
    public byte getComparatorValue(ForgeDirection side) {
        return canAccessData() ? mMetaTileEntity.getComparatorValue(side) : 0;
    }

    @Override
    public ItemStack decrStackSize(int aIndex, int aAmount) {
        if (canAccessData()) {
            mInventoryChanged = true;
            return mMetaTileEntity.decrStackSize(aIndex, aAmount);
        }
        return null;
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long aVoltage, long aAmperage) {
        if (canAccessData()) return mMetaTileEntity.injectEnergyUnits(side, aVoltage, aAmperage);
        return 0;
    }

    @Override
    public boolean drainEnergyUnits(ForgeDirection side, long aVoltage, long aAmperage) {
        return false;
    }

    private boolean canMoveFluidOnSide(ForgeDirection side, Fluid fluid, boolean isFill) {
        if (side == ForgeDirection.UNKNOWN) return true;

        final IFluidHandler tTileEntity = getITankContainerAtSide(side);
        // Only require a connection if there's something to connect to - Allows fluid cells & buckets to interact with
        // the pipe
        if (tTileEntity != null && !mMetaTileEntity.isConnectedAtSide(side)) return false;

        if (isFill && mMetaTileEntity.isLiquidInput(side) && getCoverAtSide(side).letsFluidIn(fluid)) return true;

        return !isFill && mMetaTileEntity.isLiquidOutput(side) && getCoverAtSide(side).letsFluidOut(fluid);
    }

    @Override
    public int fill(ForgeDirection side, FluidStack aFluidStack, boolean doFill) {
        if (mTickTimer > 5 && canAccessData()
            && canMoveFluidOnSide(side, aFluidStack == null ? null : aFluidStack.getFluid(), true))
            return mMetaTileEntity.fill(side, aFluidStack, doFill);
        return 0;
    }

    @Override
    public FluidStack drain(ForgeDirection side, int maxDrain, boolean doDrain) {
        if (mTickTimer > 5 && canAccessData()
            && canMoveFluidOnSide(
                side,
                mMetaTileEntity.getFluid() == null ? null
                    : mMetaTileEntity.getFluid()
                        .getFluid(),
                false))
            return mMetaTileEntity.drain(side, maxDrain, doDrain);
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection side, FluidStack aFluidStack, boolean doDrain) {
        if (mTickTimer > 5 && canAccessData()
            && canMoveFluidOnSide(side, aFluidStack == null ? null : aFluidStack.getFluid(), false))
            return mMetaTileEntity.drain(side, aFluidStack, doDrain);
        return null;
    }

    @Override
    public boolean canFill(ForgeDirection side, Fluid aFluid) {
        if (mTickTimer > 5 && canAccessData() && canMoveFluidOnSide(side, aFluid, true))
            return mMetaTileEntity.canFill(side, aFluid);
        return false;
    }

    @Override
    public boolean canDrain(ForgeDirection side, Fluid aFluid) {
        if (mTickTimer > 5 && canAccessData() && canMoveFluidOnSide(side, aFluid, false))
            return mMetaTileEntity.canDrain(side, aFluid);
        return false;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection side) {
        final Cover cover = getCoverAtSide(side);
        if (canAccessData()
            && (side == ForgeDirection.UNKNOWN || (mMetaTileEntity.isLiquidInput(side) && cover.letsFluidIn(null))
                || (mMetaTileEntity.isLiquidOutput(side) && cover.letsFluidOut(null))
            // Doesn't need to be connected to get Tank Info -- otherwise things can't connect
            )) return mMetaTileEntity.getTankInfo(side);
        return GTValues.emptyFluidTankInfo;
    }

    @Override
    public boolean addStackToSlot(int aIndex, ItemStack aStack) {
        if (GTUtility.isStackInvalid(aStack)) return true;
        if (aIndex < 0 || aIndex >= getSizeInventory()) return false;
        final ItemStack tStack = getStackInSlot(aIndex);
        if (GTUtility.isStackInvalid(tStack)) {
            setInventorySlotContents(aIndex, aStack);
            return true;
        }
        aStack = GTOreDictUnificator.get(aStack);
        if (GTUtility.areStacksEqual(tStack, aStack)
            && tStack.stackSize + aStack.stackSize <= Math.min(aStack.getMaxStackSize(), getInventoryStackLimit())) {
            markDirty();
            tStack.stackSize += aStack.stackSize;
            return true;
        }
        return false;
    }

    @Override
    public boolean addStackToSlot(int aIndex, ItemStack aStack, int aAmount) {
        return addStackToSlot(aIndex, GTUtility.copyAmount(aAmount, aStack));
    }

    @Override
    public byte getColorization() {
        return (byte) (getColorRaw() - 1);
    }

    @Override
    public byte setColorization(byte aColor) {
        if (aColor > 15 || aColor < -1) aColor = -1;
        byte rawColor = (byte) (aColor + 1);
        setColorRaw(rawColor);
        return rawColor;
    }

    @Override
    public float getThickNess() {
        if (canAccessData()) return mMetaTileEntity.getThickness();
        return 1.0F;
    }

    public boolean renderInside(ForgeDirection side) {
        if (canAccessData()) return mMetaTileEntity.renderInside(side);
        return false;
    }

    @Override
    public boolean isMufflerUpgradable() {
        return false;
    }

    @Override
    public boolean addMufflerUpgrade() {
        return false;
    }

    @Override
    public boolean isMuffled() {
        return false;
    }

    @Override
    public boolean isUniversalEnergyStored(long aEnergyAmount) {
        return getUniversalEnergyStored() >= aEnergyAmount;
    }

    @Override
    public byte getConnections() {
        return mConnections;
    }

    public void onNeighborBlockChange(int aX, int aY, int aZ) {
        // A placed tile entity doesn't always fire onNeighborChange, so drop cached "nothing here" markers.
        clearNullMarkersFromTileEntityBuffer();
        if (canAccessData()) {
            final IMetaTileEntity meta = getMetaTileEntity();
            if (meta instanceof MetaPipeEntity pipe) {
                // Trigger a checking of connections in case someone placed down a block that the pipe/wire shouldn't be
                // connected to.
                // However; don't do it immediately in case the world isn't finished loading
                // (This caused issues with AE2 GTEU p2p connections.
                pipe.setCheckConnections();
            }
            // An endpoint placed at or removed from an already-open connection leaves the connection bits unchanged.
            if (node != null && meta instanceof MTECable && isServerSide()) {
                final int sides = scanOccupiedConnectedSides();
                if (sides != occupiedConnectedSides) {
                    occupiedConnectedSides = sides;
                    node.invalidateNodeMap();
                }
            }
        }
    }

    @Override
    public int getLightOpacity() {
        return mMetaTileEntity == null ? 0 : mMetaTileEntity.getLightOpacity();
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currentTip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        if (hasValidMetaTileEntity()) {
            getMetaTileEntity().getWailaBody(itemStack, currentTip, accessor, config);
        }
        super.getWailaBody(itemStack, currentTip, accessor, config);
    }

    @Override
    public boolean hasWailaAdvancedBody(ItemStack itemStack, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        if (hasValidMetaTileEntity()) {
            return getMetaTileEntity().hasWailaAdvancedBody(itemStack, accessor, config);
        }
        return super.hasWailaAdvancedBody(itemStack, accessor, config);
    }

    @Override
    public void getWailaAdvancedBody(ItemStack itemStack, List<String> currentTip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        if (hasValidMetaTileEntity()) {
            getMetaTileEntity().getWailaAdvancedBody(itemStack, currentTip, accessor, config);
        }
        super.getWailaAdvancedBody(itemStack, currentTip, accessor, config);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        if (hasValidMetaTileEntity()) {
            getMetaTileEntity().getWailaNBTData(player, tile, tag, world, x, y, z);
        }
    }
}
