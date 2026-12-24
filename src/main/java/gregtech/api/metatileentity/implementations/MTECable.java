package gregtech.api.metatileentity.implementations;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.enums.Mods.GalacticraftCore;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;

import cofh.api.energy.IEnergyReceiver;
import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Dyes;
import gregtech.api.enums.HarvestTool;
import gregtech.api.enums.MaterialIconRegistry;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Textures;
import gregtech.api.graphs.GenerateNodeMap;
import gregtech.api.graphs.GenerateNodeMapPower;
import gregtech.api.graphs.Node;
import gregtech.api.graphs.NodeList;
import gregtech.api.graphs.PowerNode;
import gregtech.api.graphs.PowerNodes;
import gregtech.api.graphs.consumers.ConsumerNode;
import gregtech.api.graphs.paths.CableReadout;
import gregtech.api.graphs.paths.PowerNodePath;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IConnectable;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.metatileentity.IMetaTileEntityCable;
import gregtech.api.interfaces.tileentity.IEnergyConnected;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.interfaces.tileentity.ILocalizedMetaPipeEntity;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.MetaPipeEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTGCCompat;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gregtech.api.util.tooltip.TooltipHelper;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.config.Client;
import gregtech.common.covers.Cover;
import gregtech.common.covers.CoverSolarPanel;
import ic2.api.energy.EnergyNet;
import ic2.api.energy.tile.IEnergyEmitter;
import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;
import ic2.api.energy.tile.IEnergyTile;
import ic2.api.reactor.IReactorChamber;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTECable extends MetaPipeEntity implements IMetaTileEntityCable, ILocalizedMetaPipeEntity {

    public final float mThickNess;
    public final Materials mMaterial;
    public final long mCableLossPerMeter, mAmperage, mVoltage;
    public final boolean mInsulated, mCanShock;
    private String prefixKey;
    private boolean needsReloadUpdate;
    private boolean energySource;

    public int mTransferredAmperage = 0;

    private static final String WAILA_THROUGHPUT_EUT = "cableThroughputEUt";
    private static final String WAILA_THROUGHPUT_AMPS = "cableThroughputAmps";
    private static final String WAILA_THROUGHPUT_AVG_EUT = "cableThroughputAvgEUt";
    private static final String WAILA_THROUGHPUT_AVG_AMPS = "cableThroughputAvgAmps";

    public MTECable(int aID, String aName, String aPrefixKey, float aThickNess, Materials aMaterial,
        long aCableLossPerMeter, long aAmperage, long aVoltage, boolean aInsulated, boolean aCanShock) {
        super(aID, aName, 0);
        prefixKey = aPrefixKey;
        mThickNess = aThickNess;
        mMaterial = aMaterial;
        mAmperage = aAmperage;
        mVoltage = aVoltage;
        mInsulated = aInsulated;
        mCanShock = aCanShock;
        mCableLossPerMeter = aCableLossPerMeter;
    }

    public MTECable(String aName, float aThickNess, Materials aMaterial, long aCableLossPerMeter, long aAmperage,
        long aVoltage, boolean aInsulated, boolean aCanShock) {
        super(aName, 0);
        mThickNess = aThickNess;
        mMaterial = aMaterial;
        mAmperage = aAmperage;
        mVoltage = aVoltage;
        mInsulated = aInsulated;
        mCanShock = aCanShock;
        mCableLossPerMeter = aCableLossPerMeter;
    }

    @Override
    public byte getTileEntityBaseType() {
        if (mInsulated) return HarvestTool.CutterLevel1.toTileEntityBaseType();
        return HarvestTool.CutterLevel0.toTileEntityBaseType();
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTECable(
            mName,
            mThickNess,
            mMaterial,
            mCableLossPerMeter,
            mAmperage,
            mVoltage,
            mInsulated,
            mCanShock);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection sideDirection,
        int facingDirection, int colorIndex, boolean active, boolean redstoneLevel) {
        if (!mInsulated) return new ITexture[] { TextureFactory.of(
            mMaterial.mIconSet.mTextures[MaterialIconRegistry.IconType.WIRE.ordinal()],
            Dyes.getModulation(colorIndex, mMaterial.mRGBa)) };
        if (active) {
            float tThickNess = getThickness();
            if (tThickNess < 0.124F) return new ITexture[] { TextureFactory.of(
                Textures.BlockIcons.INSULATION_FULL,
                Dyes.getModulation(colorIndex, Dyes.CABLE_INSULATION.getRGBA())) };
            if (tThickNess < 0.374F) // 0.375 x1
                return new ITexture[] { TextureFactory
                    .of(mMaterial.mIconSet.mTextures[MaterialIconRegistry.IconType.WIRE.ordinal()], mMaterial.mRGBa),
                    TextureFactory.of(
                        Textures.BlockIcons.INSULATION_TINY,
                        Dyes.getModulation(colorIndex, Dyes.CABLE_INSULATION.getRGBA())) };
            if (tThickNess < 0.499F) // 0.500 x2
                return new ITexture[] { TextureFactory
                    .of(mMaterial.mIconSet.mTextures[MaterialIconRegistry.IconType.WIRE.ordinal()], mMaterial.mRGBa),
                    TextureFactory.of(
                        Textures.BlockIcons.INSULATION_SMALL,
                        Dyes.getModulation(colorIndex, Dyes.CABLE_INSULATION.getRGBA())) };
            if (tThickNess < 0.624F) // 0.625 x4
                return new ITexture[] { TextureFactory
                    .of(mMaterial.mIconSet.mTextures[MaterialIconRegistry.IconType.WIRE.ordinal()], mMaterial.mRGBa),
                    TextureFactory.of(
                        Textures.BlockIcons.INSULATION_MEDIUM,
                        Dyes.getModulation(colorIndex, Dyes.CABLE_INSULATION.getRGBA())) };
            if (tThickNess < 0.749F) // 0.750 x8
                return new ITexture[] { TextureFactory
                    .of(mMaterial.mIconSet.mTextures[MaterialIconRegistry.IconType.WIRE.ordinal()], mMaterial.mRGBa),
                    TextureFactory.of(
                        Textures.BlockIcons.INSULATION_MEDIUM_PLUS,
                        Dyes.getModulation(colorIndex, Dyes.CABLE_INSULATION.getRGBA())) };
            if (tThickNess < 0.874F) // 0.825 x12
                return new ITexture[] { TextureFactory
                    .of(mMaterial.mIconSet.mTextures[MaterialIconRegistry.IconType.WIRE.ordinal()], mMaterial.mRGBa),
                    TextureFactory.of(
                        Textures.BlockIcons.INSULATION_LARGE,
                        Dyes.getModulation(colorIndex, Dyes.CABLE_INSULATION.getRGBA())) };
            return new ITexture[] {
                TextureFactory
                    .of(mMaterial.mIconSet.mTextures[MaterialIconRegistry.IconType.WIRE.ordinal()], mMaterial.mRGBa),
                TextureFactory.of(
                    Textures.BlockIcons.INSULATION_HUGE,
                    Dyes.getModulation(colorIndex, Dyes.CABLE_INSULATION.getRGBA())) };
        }
        return new ITexture[] { TextureFactory
            .of(Textures.BlockIcons.INSULATION_FULL, Dyes.getModulation(colorIndex, Dyes.CABLE_INSULATION.getRGBA())) };
    }

    @Override
    public void onEntityCollidedWithBlock(World aWorld, int aX, int aY, int aZ, Entity aEntity) {

        if (!mCanShock) return;

        final BaseMetaPipeEntity baseEntity = (BaseMetaPipeEntity) getBaseMetaTileEntity();

        if (!(aEntity instanceof EntityLivingBase livingEntity)) return;
        if (!(baseEntity.getNodePath() instanceof PowerNodePath powerPath)) return;

        if (isCoverOnSide(baseEntity, livingEntity)) return;

        final long amperage = powerPath.getAmperage();
        final long voltage = powerPath.getVoltage();

        if (amperage == 0L) return;

        GTUtility.applyElectricityDamage(livingEntity, voltage, amperage);
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return false;
    }

    @Override
    public boolean isValidSlot(int aIndex) {
        return true;
    }

    @Override
    public final boolean renderInside(ForgeDirection side) {
        return false;
    }

    @Override
    public int getProgresstime() {
        return mTransferredAmperage * 64;
    }

    @Override
    public int maxProgresstime() {
        return (int) mAmperage * 64;
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
        if (!isConnectedAtSide(side) && side != ForgeDirection.UNKNOWN) return 0;
        if (!getBaseMetaTileEntity().getCoverAtSide(side)
            .letsEnergyIn()) return 0;
        return transferElectricity(side, voltage, amperage, null);
    }

    @Override
    public int connect(ForgeDirection side) {
        final int result = super.connect(side);
        if (result > 0 && getBaseMetaTileEntity() instanceof BaseMetaPipeEntity base && base.isServerSide()) {
            base.updateConnections();
        }
        return result;
    }

    @Override
    public void disconnect(ForgeDirection side) {
        super.disconnect(side);
        if (getBaseMetaTileEntity() instanceof BaseMetaPipeEntity base && base.isServerSide()) {
            base.updateConnections();
        }
    }

    @Override
    public long transferElectricity(ForgeDirection side, long voltage, long amperage,
        HashSet<TileEntity> alreadyPassedSet) {
        if (amperage <= 0 || !getBaseMetaTileEntity().isServerSide()
            || (!isConnectedAtSide(side) && side != ForgeDirection.UNKNOWN)) return 0;
        energySource = true;
        final BaseMetaPipeEntity tBase = (BaseMetaPipeEntity) getBaseMetaTileEntity();
        if (tBase.getNodeMap() != null && tBase.getNodeMap()
            .isNodeMapRefreshDue()) {
            GenerateNodeMap.clearNodeMap(tBase.getNodeMap(), -1);
        }
        if (tBase.getNode() == null) new GenerateNodeMapPower(tBase);
        if (!(tBase.getNode() instanceof PowerNode tNode)) return 0;
        NodeList consumers = getConsumers(tNode);
        if (consumers == null) return 0;
        long usedAmperage = PowerNodes.powerNode(tNode, null, consumers, (int) voltage, (int) amperage);
        if (!consumers.isStale() || tNode.mInvalid) return usedAmperage;

        GenerateNodeMap.clearNodeMap(tNode, -1);
        new GenerateNodeMapPower(tBase);
        if (usedAmperage >= amperage || !(tBase.getNode() instanceof PowerNode rebuiltNode)) return usedAmperage;
        consumers = getConsumers(rebuiltNode);
        return consumers == null ? usedAmperage
            : usedAmperage
                + PowerNodes.powerNode(rebuiltNode, null, consumers, (int) voltage, (int) (amperage - usedAmperage));
    }

    /**
     * True only for unmodified built-in cable implementations; addon subclasses may rely on normal ticks or on
     * transferElectricity's passed set.
     */
    public boolean isBuiltinCable() {
        return getClass() == MTECable.class;
    }

    public boolean isEnergySource() {
        return energySource;
    }

    private static NodeList getConsumers(PowerNode node) {
        int tPlace = 0;
        Node[] tToPower = null;
        if (node.mHadVoltage) {
            for (ConsumerNode consumer : node.mConsumers) {
                if (consumer.needsEnergy()) {
                    if (tToPower == null) tToPower = new Node[node.mConsumers.size()];
                    tToPower[tPlace++] = consumer;
                }
            }
            if (tToPower == null) return null;
        } else {
            tToPower = new Node[node.mConsumers.size()];
            node.mHadVoltage = true;
            for (ConsumerNode consumer : node.mConsumers) {
                tToPower[tPlace++] = consumer;
            }
        }
        return new NodeList(tToPower);
    }

    @Override
    public boolean needsClientTick() {
        return false;
    }

    @Override
    public void onFirstTick(IGregTechTileEntity base) {
        super.onFirstTick(base);
        if (((BaseMetaPipeEntity) base).canUpdate()) {
            GregTechAPI.causeCableUpdate(base.getWorld(), base.getXCoord(), base.getYCoord(), base.getZCoord());
        }
    }

    @Override
    public void onUnload() {
        super.onUnload();
        needsReloadUpdate = true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        // Only addon subclasses use normal tile ticks; built-in cables use the manager.
        if (!base.isServerSide()) return;
        if (needsReloadUpdate) {
            needsReloadUpdate = false;
            GregTechAPI.causeCableUpdate(base.getWorld(), base.getXCoord(), base.getYCoord(), base.getZCoord());
        }
        if (tick % 20 == 0 && (mCheckConnections || !getGT6StyleConnection())) checkConnections();
    }

    @Override
    public void onLeftclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        // Only perform the logic if the player is sneaking.
        if (!aPlayer.isSneaking()) {
            return;
        }

        ItemStack handItem = aPlayer.inventory.getCurrentItem();
        if (handItem == null) {
            return;
        }

        IMetaTileEntity meta = ItemMachines.getMetaTileEntity(handItem);
        if (!(meta instanceof MTECable handCable)) {
            return;
        }

        // 1) Record & disconnect old cable from all sides where it was connected
        MTECable oldCable = this;
        byte oldConnections = oldCable.mConnections;

        // We'll remember which sides were connected, so we can reconnect the new cable
        List<ForgeDirection> oldConnectedSides = new ArrayList<>();
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (oldCable.isConnectedAtSide(side)) {
                oldConnectedSides.add(side);
            }
        }

        short newMetaID = (short) handItem.getItemDamage();
        long oldVoltage = this.mVoltage;
        long oldAmperage = this.mAmperage;

        short oldMetaID = (short) aBaseMetaTileEntity.getMetaTileID();

        // If the cable is the same as old one, skip
        if (oldMetaID == newMetaID) {
            return;
        }

        // Construct the new cable
        MTECable newCable = new MTECable(
            handCable.mName,
            handCable.mThickNess,
            handCable.mMaterial,
            handCable.mCableLossPerMeter,
            handCable.mAmperage,
            handCable.mVoltage,
            handCable.mInsulated,
            handCable.mCanShock);

        // Swap in the new cable
        aBaseMetaTileEntity.setMetaTileID(newMetaID);
        newCable.setBaseMetaTileEntity(aBaseMetaTileEntity);

        aBaseMetaTileEntity.markDirty();
        aBaseMetaTileEntity.issueBlockUpdate();
        aBaseMetaTileEntity.issueTileUpdate();

        // 7) Reconnect the *new* cable to the old sides (modified for both cables and machines)
        if (newCable.getBaseMetaTileEntity() != null) {
            // For each side that was previously connected
            for (ForgeDirection side : oldConnectedSides) {
                IGregTechTileEntity neighborTile = newCable.getBaseMetaTileEntity()
                    .getIGregTechTileEntityAtSide(side);
                int result = newCable.connect(side);
                // If there is a neighbor tile, then:
                if (neighborTile != null) {
                    // If the neighbor is a cable (implements IConnectable), then require a successful connection
                    if (neighborTile.getMetaTileEntity() instanceof IConnectable) {
                        if (result > 0) {
                            ((IConnectable) neighborTile.getMetaTileEntity()).connect(side.getOpposite());
                        } else {
                            newCable.disconnect(side);
                        }
                    }
                    // Otherwise, if the neighbor is a machine (or any non-cable tile), don't connect.
                } else {
                    // No neighbor exists at this side, so disconnect
                    newCable.disconnect(side);
                }
            }
        }
        aBaseMetaTileEntity.issueTextureUpdate();

        // Handle inventory changes (old <-> new cable) if not creative
        if (!aPlayer.capabilities.isCreativeMode) {
            ItemStack oldCableStack = new ItemStack(handItem.getItem(), 1, oldMetaID);
            boolean addedToInventory = false;

            if (oldCableStack != null) {
                // Try stacking with existing inventory
                for (int i = 0; i < aPlayer.inventory.mainInventory.length; i++) {
                    ItemStack slot = aPlayer.inventory.mainInventory[i];
                    if (slot != null && slot.getItem() == oldCableStack.getItem()
                        && slot.getItemDamage() == oldCableStack.getItemDamage()
                        && slot.stackSize < slot.getMaxStackSize()) {
                        slot.stackSize++;
                        addedToInventory = true;
                        break;
                    }
                }

                // If not stacked, add new item
                if (!addedToInventory) {
                    addedToInventory = aPlayer.inventory.addItemStackToInventory(oldCableStack);
                }
                // If still unsuccessful, drop it
                if (!addedToInventory) {
                    aPlayer.dropPlayerItemWithRandomChoice(oldCableStack, false);
                }
            }

            // Decrease the held cable quantity
            handItem.stackSize--;
            if (handItem.stackSize <= 0) {
                aPlayer.inventory.setInventorySlotContents(aPlayer.inventory.currentItem, null);
            }
        }

        // Optionally, notify the player if voltage or amperage changed
        if (oldAmperage != handCable.mAmperage || oldVoltage != handCable.mVoltage) {
            StringBuilder message = new StringBuilder();
            if (oldAmperage != handCable.mAmperage) {
                message.append(oldAmperage)
                    .append("A → ")
                    .append(handCable.mAmperage > oldAmperage ? EnumChatFormatting.GREEN : EnumChatFormatting.RED)
                    .append(handCable.mAmperage)
                    .append("A")
                    .append(EnumChatFormatting.RESET);
            }
            if (oldAmperage != handCable.mAmperage && oldVoltage != handCable.mVoltage) {
                message.append(" | ");
            }
            if (oldVoltage != handCable.mVoltage) {
                message.append(oldVoltage)
                    .append("V → ")
                    .append(handCable.mVoltage > oldVoltage ? EnumChatFormatting.GREEN : EnumChatFormatting.RED)
                    .append(handCable.mVoltage)
                    .append("V")
                    .append(EnumChatFormatting.RESET);
            }
            GTUtility.sendChatTrans(aPlayer, "GT5U.item.cable.swapped.s", message.toString());
        }
    }

    /**
     * Consumes enough durability to connect one cable.
     *
     * @param aPlayer The player using the tool.
     * @return True if the tool has enough durability.
     */
    private boolean consumeDurabilityForConnection(EntityPlayer aPlayer) {
        return GTModHandler.damageOrDechargeItem(aPlayer.inventory.getCurrentItem(), 1, 500, aPlayer);
    }

    @Override
    public boolean onWireCutterRightClick(ForgeDirection side, ForgeDirection wrenchingSide, EntityPlayer aPlayer,
        float aX, float aY, float aZ, ItemStack aTool) {
        if (GTMod.proxy().gt6Cable) {
            if (!aPlayer.isSneaking() || !GTMod.proxy().cableMultiConnectEnabled) {
                // Regular connection.
                if (consumeDurabilityForConnection(aPlayer)) {
                    if (isConnectedAtSide(wrenchingSide)) {
                        disconnect(wrenchingSide);
                        GTUtility.sendChatTrans(aPlayer, "GT5U.chat.disconnected");
                    } else if (!GTMod.proxy().costlyCableConnection) {
                        if (connect(wrenchingSide) > 0) GTUtility.sendChatTrans(aPlayer, "GT5U.chat.connected");
                    }
                    return true;
                }
            } else {
                // Multi-connection.

                // Two concurrent BFS queues. The first one looks for cables which are already connected to the starting
                // point, so that we don't connect them again. The second one looks for new cables to connect.
                Queue<MTECable> ConnectedNext = new ArrayDeque<>();
                Queue<ForgeDirection> ConnectedFrom = new ArrayDeque<>();
                Set<MTECable> ConnectedAll = new HashSet<>();

                Queue<MTECable> ToConnectNext = new ArrayDeque<>();
                Queue<ForgeDirection> ToConnectFrom = new ArrayDeque<>();
                Set<MTECable> ToConnectAll = new HashSet<>();

                if (wrenchingSide == side) {
                    // Clicked the middle of the block, search in all directions other than the one clicked.
                    ConnectedNext.add(this);
                    ConnectedFrom.add(wrenchingSide);
                } else {
                    // Search in the direction that was clicked.
                    IMetaTileEntity mte = getConnectableMTE(wrenchingSide);
                    if (mte instanceof MTECable cable) {
                        // Connect to a cable and begin search for other connectable cables.
                        ForgeDirection from = wrenchingSide.getOpposite();
                        if (this.isConnectedAtSide(wrenchingSide) && cable.isConnectedAtSide(from)) {
                            // Already connected, search for more connections.
                            ConnectedNext.add(cable);
                            ConnectedFrom.add(from);
                            ConnectedAll.add(cable);
                        } else {
                            // Connect here.
                            ToConnectNext.add(cable);
                            ToConnectFrom.add(from);
                            ToConnectAll.add(cable);
                        }
                    } else if (mte != null) {
                        // Connect to a single machine.
                        if (!consumeDurabilityForConnection(aPlayer)) return true; // Not enough durability.
                        connect(wrenchingSide);
                        return true;
                    } else {
                        // Nothing to do.
                        return true;
                    }
                }
                ConnectedAll.add(this);

                // Begin search.

                int cablesTraversed = 0;
                int cablesConnected = 0;
                int blocksConnected = 0;

                // While there is still something to do
                while (!ConnectedNext.isEmpty() || !ToConnectNext.isEmpty()) {
                    // First add any cables that are already connected.
                    while (!ConnectedNext.isEmpty()) {
                        MTECable cable = ConnectedNext.remove();
                        ForgeDirection from = ConnectedFrom.remove();
                        ++cablesTraversed;
                        if (cablesTraversed > GTMod.proxy().cableMultiConnectLimit) {
                            GTUtility.sendChatTrans(aPlayer, "GT5U.item.cable.multi.infinite_loop");
                            return true;
                        }

                        // Start search continuing in the same direction.
                        // This makes connections more consistent with different cardinal orientations.
                        int start = from.getOpposite()
                            .ordinal();
                        for (int offset = 0; offset < 6; ++offset) {
                            ForgeDirection to = ForgeDirection.VALID_DIRECTIONS[(start + offset) % 6];
                            if (to == from) continue; // Do not go backwards.

                            if (cable.isConnectedAtSide(to) && cable.getBaseMetaTileEntity()
                                .getAirAtSide(to)) {
                                // Clean up loose ends.
                                if (!consumeDurabilityForConnection(aPlayer)) return true; // Not enough durability.
                                cable.disconnect(to);
                                continue;
                            }
                            // Check for a connection.
                            IMetaTileEntity mte = cable.getConnectableMTE(to);
                            if (mte instanceof MTECable nextCable) {
                                // Connect to a cable and continue search.
                                ForgeDirection nextFrom = to.getOpposite();
                                if (cable.isConnectedAtSide(to) && nextCable.isConnectedAtSide(nextFrom)) {
                                    if (!ConnectedAll.contains(nextCable)) {
                                        // Keep searching this way.
                                        ConnectedNext.add(nextCable);
                                        ConnectedFrom.add(nextFrom);
                                        ConnectedAll.add(nextCable);
                                    }
                                } else {
                                    if (!ConnectedAll.contains(nextCable) && !ToConnectAll.contains(nextCable)) {
                                        // Mark for connecting.
                                        ToConnectNext.add(nextCable);
                                        ToConnectFrom.add(nextFrom);
                                        ToConnectAll.add(nextCable);
                                    }
                                }
                            } else if (mte != null) {
                                // Connect to a machine.
                                if (!cable.isConnectedAtSide(to)) {
                                    if (!consumeDurabilityForConnection(aPlayer)) return true; // Not enough durability.
                                    cable.connect(to);
                                    ++blocksConnected;
                                }
                            }
                        }
                    }

                    if (!ToConnectNext.isEmpty()) {
                        MTECable cable = ToConnectNext.remove();
                        ForgeDirection from = ToConnectFrom.remove();
                        if (ConnectedAll.contains(cable)) continue; // This triggers if we already connected this cable
                                                                    // from another direction.
                        if (!consumeDurabilityForConnection(aPlayer)) return true; // Not enough durability.
                        cable.connect(from);
                        ++cablesConnected;

                        // Find other connections this cable may have.
                        ConnectedNext.add(cable);
                        ConnectedFrom.add(from);
                        ConnectedAll.add(cable);
                    }
                }

                GTUtility.sendChatTrans(
                    aPlayer,
                    "GT5U.item.cable.multi.success",
                    cablesTraversed,
                    cablesConnected,
                    blocksConnected);
                return true;
            }
        }
        return false;
    }

    /**
     * This method is a part of the multi-connection algorithm. It checks whether the given side of the cable is facing
     * a MetaTileEntity that can be safely connected to this cable. This can be:
     * <ul>
     * <li>A machine that can output or accept power of the same voltage as this cable on that side.</li>
     * <li>A cable that is made of the same material and colored by the same color as this cable.</li>
     * </ul>
     * If a valid MTE is found, it is returned. Otherwise, the method returns null.
     *
     * @param side The side to check.
     * @return A connectable tile or null.
     */
    public IMetaTileEntity getConnectableMTE(ForgeDirection side) {
        IGregTechTileEntity thisBMTE = this.getBaseMetaTileEntity();
        if (thisBMTE.getTileEntityAtSide(side) instanceof IGregTechTileEntity otherBMTE) {
            IMetaTileEntity otherMTE = otherBMTE.getMetaTileEntity();
            if (otherMTE instanceof MTECable cable) {
                return (cable.mMaterial == this.mMaterial && cable.mInsulated == this.mInsulated
                // Do not connect uncolored cables to colored ones for electrical safety.
                    && otherBMTE.getColorization() == thisBMTE.getColorization()) ? cable : null;
            }
            if (otherMTE instanceof MetaTileEntity metaTile) {
                if (metaTile.isEnetInput() && metaTile.isInputFacing(side.getOpposite())
                    && metaTile.maxEUInput() == this.mVoltage) {
                    return otherMTE;
                }
                if (metaTile.isEnetOutput() && metaTile.isOutputFacing(side.getOpposite())
                    && metaTile.maxEUOutput() == this.mVoltage) {
                    return otherMTE;
                }
            }
        }
        return null;
    }

    @Override
    public boolean onSolderingToolRightClick(ForgeDirection side, ForgeDirection wrenchingSide, EntityPlayer aPlayer,
        float aX, float aY, float aZ, ItemStack aTool) {
        if (GTMod.proxy().gt6Cable
            && GTModHandler.damageOrDechargeItem(aPlayer.inventory.getCurrentItem(), 1, 500, aPlayer)) {
            if (isConnectedAtSide(wrenchingSide)) {
                disconnect(wrenchingSide);
                GTUtility.sendChatTrans(aPlayer, "GT5U.chat.disconnected");
            } else if (!GTMod.proxy().costlyCableConnection || GTModHandler.consumeSolderingMaterial(aPlayer)) {
                if (connect(wrenchingSide) > 0) GTUtility.sendChatTrans(aPlayer, "GT5U.chat.connected");
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean letsIn(Cover cover) {
        return cover.letsEnergyIn();
    }

    @Override
    public boolean letsOut(Cover cover) {
        return cover.letsEnergyOut();
    }

    @Override
    public boolean canConnect(ForgeDirection side, TileEntity tileEntity) {
        final IGregTechTileEntity baseMetaTile = getBaseMetaTileEntity();
        final ForgeDirection oppositeSide = side.getOpposite();

        // GT Machine handling
        if (((tileEntity instanceof IEnergyConnected energyConnected)
            && (energyConnected.inputEnergyFrom(oppositeSide, false)
                || energyConnected.outputsEnergyTo(oppositeSide, false))))
            return true;

        // Solar Panel Compat
        if (baseMetaTile.getCoverAtSide(side) instanceof CoverSolarPanel) return true;

        // ((tIsGregTechTileEntity && tIsTileEntityCable) && (tAlwaysLookConnected || tLetEnergyIn || tLetEnergyOut) )
        // --> Not needed
        if (GalacticraftCore.isModLoaded() && GTGCCompat.canConnect(tileEntity, oppositeSide)) return true;

        // AE2-p2p Compat
        if (tileEntity instanceof appeng.tile.powersink.IC2 ic2sink
            && ic2sink.acceptsEnergyFrom((TileEntity) baseMetaTile, oppositeSide)) return true;

        // IC2 Compat
        {
            final TileEntity ic2Energy;

            if (tileEntity instanceof IReactorChamber)
                ic2Energy = (TileEntity) ((IReactorChamber) tileEntity).getReactor();
            else ic2Energy = (tileEntity == null || tileEntity instanceof IEnergyTile
                || EnergyNet.instance == null
                || baseMetaTile.isClientSide())
                    ? tileEntity
                    : EnergyNet.instance.getTileEntity(
                        tileEntity.getWorldObj(),
                        tileEntity.xCoord,
                        tileEntity.yCoord,
                        tileEntity.zCoord);

            // IC2 Sink Compat
            if ((ic2Energy instanceof IEnergySink)
                && ((IEnergySink) ic2Energy).acceptsEnergyFrom((TileEntity) baseMetaTile, oppositeSide)) return true;

            // IC2 Source Compat
            if (GTMod.proxy().ic2EnergySourceCompat && (ic2Energy instanceof IEnergySource)) {
                if (((IEnergySource) ic2Energy).emitsEnergyTo((TileEntity) baseMetaTile, oppositeSide)) {
                    return true;
                }
            }
        }
        // RF Output Compat
        if (GregTechAPI.mOutputRF && tileEntity instanceof IEnergyReceiver
            && ((IEnergyReceiver) tileEntity).canConnectEnergy(oppositeSide)) return true;

        // RF Input Compat
        return GregTechAPI.mInputRF && (tileEntity instanceof IEnergyEmitter
            && ((IEnergyEmitter) tileEntity).emitsEnergyTo((TileEntity) baseMetaTile, oppositeSide));
    }

    @Override
    public boolean getGT6StyleConnection() {
        // Yes if GT6 Cables are enabled
        return GTMod.proxy().gt6Cable;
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
    public String[] getDescription() {
        return GTSplit.splitLocalizedFormatted(
            "gt.blockmachines.cable.desc",
            TooltipHelper.voltageText(mVoltage),
            TooltipHelper.ampText(mAmperage),
            TooltipHelper.cableLossText(mCableLossPerMeter));
    }

    @Override
    public float getCollisionThickness() {
        return mThickNess;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        if (GTMod.proxy().gt6Cable) aNBT.setByte("mConnections", mConnections);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        if (GTMod.proxy().gt6Cable) {
            mConnections = aNBT.getByte("mConnections");
        }
    }

    @Override
    public boolean isGivingInformation() {
        return true;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        final BaseMetaPipeEntity base = (BaseMetaPipeEntity) getBaseMetaTileEntity();
        final PowerNodePath path = (PowerNodePath) base.getNodePath();

        if (path == null) {
            info.add(new ChatComponentTranslation("GT5U.infodata.cable.failed"));
            return;
        }

        path.reloadLocks();

        final CableReadout readout = path.getReadout();

        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.cable.voltage",
                new ChatComponentNumber(readout.voltage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(readout.maxVoltage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.cable.throughput",
                new ChatComponentNumber(readout.eut()).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(readout.maxEut())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentNumber(readout.amps())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(readout.maxAmps())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.cable.avg",
                new ChatComponentNumber(readout.avgEut())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentNumber(readout.avgAmps())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
    }

    @Override
    public boolean shouldJoinIc2Enet() {
        if (!GTMod.proxy().ic2EnergySourceCompat) return false;

        if (mConnections != 0) {
            final IGregTechTileEntity baseMeta = getBaseMetaTileEntity();
            for (final ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                if (isConnectedAtSide(side)) {
                    final TileEntity tTileEntity = baseMeta.getTileEntityAtSide(side);
                    final TileEntity tEmitter = (tTileEntity == null || tTileEntity instanceof IEnergyTile
                        || EnergyNet.instance == null)
                            ? tTileEntity
                            : EnergyNet.instance.getTileEntity(
                                tTileEntity.getWorldObj(),
                                tTileEntity.xCoord,
                                tTileEntity.yCoord,
                                tTileEntity.zCoord);

                    if (tEmitter instanceof IEnergyEmitter) return true;
                }
            }
        }
        return false;
    }

    @Override
    public void reloadLocks() {
        final BaseMetaPipeEntity pipe = (BaseMetaPipeEntity) getBaseMetaTileEntity();
        if (pipe.getNode() != null) {
            for (final ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                final Cover cover = pipe.getCoverAtSide(side);
                if (isConnectedAtSide(side) && cover.isValid() && (!letsIn(cover) || !letsOut(cover))) {
                    pipe.addToLock(pipe, side);
                } else {
                    pipe.removeFromLock(pipe, side);
                }
            }
        } else {
            boolean dontAllow = false;
            for (final ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                if (isConnectedAtSide(side)) {
                    final Cover cover = pipe.getCoverAtSide(side);
                    if (!cover.isValid()) continue;

                    if (!letsIn(cover) || !letsOut(cover)) {
                        dontAllow = true;
                    }
                }
            }
            if (dontAllow) {
                pipe.addToLock(pipe, ForgeDirection.DOWN);
            } else {
                pipe.removeFromLock(pipe, ForgeDirection.DOWN);
            }
        }
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {

        Collections.addAll(
            currenttip,
            GTSplit.splitLocalizedFormatted(
                "gt.blockmachines.cable.desc",
                TooltipHelper.voltageText(mVoltage),
                TooltipHelper.ampText(mAmperage),
                TooltipHelper.cableLossText(mCableLossPerMeter)));

        if (!Client.waila.showCableThroughput) return;

        final NBTTagCompound tag = accessor.getNBTData();
        if (tag == null || !tag.hasKey(WAILA_THROUGHPUT_EUT)) return;

        currenttip.add(
            translateToLocalFormatted(
                "GT5U.waila.cable.throughput",
                formatNumber(tag.getLong(WAILA_THROUGHPUT_EUT)),
                formatNumber(tag.getLong(WAILA_THROUGHPUT_AMPS))));
        currenttip.add(
            translateToLocalFormatted(
                "GT5U.waila.cable.avg",
                formatNumber(tag.getDouble(WAILA_THROUGHPUT_AVG_EUT)),
                formatNumber(tag.getDouble(WAILA_THROUGHPUT_AVG_AMPS))));
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);

        final BaseMetaPipeEntity base = (BaseMetaPipeEntity) getBaseMetaTileEntity();
        if (base == null || !(base.getNodePath() instanceof PowerNodePath path)) return;

        // deliberately not calling path.reloadLocks() here: it mutates the shared lock state and walks every cable of
        // the segment, and Waila polls this several times a second for every player looking at a cable
        final CableReadout readout = path.getReadout();

        tag.setLong(WAILA_THROUGHPUT_EUT, readout.eut());
        tag.setLong(WAILA_THROUGHPUT_AMPS, readout.amps());
        tag.setDouble(WAILA_THROUGHPUT_AVG_EUT, readout.avgEut());
        tag.setDouble(WAILA_THROUGHPUT_AVG_AMPS, readout.avgAmps());
    }

    @Override
    public IOreMaterial getMaterial() {
        return mMaterial;
    }

    @Override
    public String getPrefixKey() {
        return prefixKey;
    }
}
