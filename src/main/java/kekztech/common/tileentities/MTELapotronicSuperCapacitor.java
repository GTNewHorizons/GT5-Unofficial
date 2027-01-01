package kekztech.common.tileentities;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onlyIf;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.filterByMTEClass;
import static gregtech.api.util.tooltip.TooltipHelper.anyCasingText;
import static java.lang.Math.min;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureUtility;
import com.gtnewhorizon.structurelib.util.ItemStackPredicate.NBTMode;

import gregtech.api.enums.Dyes;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Textures.BlockIcons;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.IDataCopyable;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchMaintenance;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.LongData;
import gregtech.api.util.LongRunningAverage;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.scanner.ChatComponentNumberForm;
import gregtech.api.util.scanner.ScannerHelper;
import gregtech.common.gui.modularui.multiblock.MTELapotronicSuperCapacitorGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.misc.WirelessNetworkManager;
import gregtech.common.tileentities.machines.multi.drone.MTEHatchDroneDownLink;
import kekztech.common.Blocks;
import kekztech.common.itemBlocks.ItemBlockLapotronicEnergyUnit;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoTunnel;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyTunnel;

@IMetaTileEntity.SkipGenerateDescription
public class MTELapotronicSuperCapacitor extends MTEEnhancedMultiBlockBase<MTELapotronicSuperCapacitor>
    implements ISurvivalConstructable, IDataCopyable {

    private enum TopState {
        MayBeTop,
        Top,
        NotTop
    }

    private boolean canUseWireless = false;
    private boolean wireless_mode = false;
    private int counter = 1;
    private boolean balanced = false;

    private final LongRunningAverage energyInputValues1h = new LongRunningAverage(3600 * 20);
    private final LongRunningAverage energyOutputValues1h = new LongRunningAverage(3600 * 20);

    private final LongData energyInputValues = energyInputValues1h.view(DURATION_AVERAGE_TICKS);
    private final LongData energyOutputValues = energyOutputValues1h.view(DURATION_AVERAGE_TICKS);

    private final LongData energyInputValues5m = energyInputValues1h.view(5 * 60 * 20);
    private final LongData energyOutputValues5m = energyOutputValues1h.view(5 * 60 * 20);

    private static final long WIRELESS_CAP_PASSIVE_DRAIN_TIER_MULTIPLIER = 100;
    private static final long MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UHV_CAP = 1_000_000;
    private static final long MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UEV_CAP = MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UHV_CAP
        * WIRELESS_CAP_PASSIVE_DRAIN_TIER_MULTIPLIER;
    private static final long MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UIV_CAP = MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UEV_CAP
        * WIRELESS_CAP_PASSIVE_DRAIN_TIER_MULTIPLIER;
    private static final long MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UMV_CAP = MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UIV_CAP
        * WIRELESS_CAP_PASSIVE_DRAIN_TIER_MULTIPLIER;

    /** The number of tiers under the capacitor tier that can be used for the structural glass. */
    private static final int GLASS_TIERS_BELOW_CELL_ALLOWED = 3;

    private final BigInteger guiCapacityStoredReformatLimit = BigInteger.valueOf(1_000_000_000_000L);

    public enum Capacitor {

        IV(VoltageIndex.IV, BigInteger.valueOf(ItemBlockLapotronicEnergyUnit.IV_CAP_STORAGE)),
        LuV(VoltageIndex.LuV, BigInteger.valueOf(ItemBlockLapotronicEnergyUnit.LUV_CAP_STORAGE)),
        ZPM(VoltageIndex.ZPM, BigInteger.valueOf(ItemBlockLapotronicEnergyUnit.ZPM_CAP_STORAGE)),
        UV(VoltageIndex.UV, BigInteger.valueOf(ItemBlockLapotronicEnergyUnit.UV_CAP_STORAGE)),
        UHV(VoltageIndex.UHV, BigInteger.valueOf(ItemBlockLapotronicEnergyUnit.UHV_CAP_STORAGE)),
        None(0, BigInteger.ZERO),
        EV(VoltageIndex.EV, BigInteger.valueOf(ItemBlockLapotronicEnergyUnit.EV_CAP_STORAGE)),
        UEV(VoltageIndex.UEV, BigInteger.valueOf(ItemBlockLapotronicEnergyUnit.UEV_CAP_STORAGE)),
        UIV(VoltageIndex.UIV, BigInteger.valueOf(ItemBlockLapotronicEnergyUnit.UIV_CAP_STORAGE)),
        UMV(VoltageIndex.UMV, ItemBlockLapotronicEnergyUnit.UMV_CAP_STORAGE);

        private final int minimalGlassTier;
        private final BigInteger providedCapacity;
        public static final Capacitor[] VALUES = values();
        public static final Capacitor[] VALUES_BY_TIER = Arrays.stream(values())
            .sorted(Comparator.comparingInt(Capacitor::getMinimalGlassTier))
            .toArray(Capacitor[]::new);

        Capacitor(int voltageIndex, BigInteger providedCapacity) {
            this.minimalGlassTier = Math.max(0, voltageIndex - GLASS_TIERS_BELOW_CELL_ALLOWED);
            this.providedCapacity = providedCapacity;
        }

        public int getMinimalGlassTier() {
            return minimalGlassTier;
        }

        public BigInteger getProvidedCapacity() {
            return providedCapacity;
        }

        public static int getIndexFromGlassTier(int glassTier) {
            for (int index = 0; index < VALUES.length; index++) {
                if (VALUES[index].getMinimalGlassTier() == glassTier) {
                    return index;
                }
            }
            return -1;
        }
    }

    private static final String STRUCTURE_PIECE_BASE = "base";
    private static final String STRUCTURE_PIECE_LAYER = "slice";
    private static final String STRUCTURE_PIECE_TOP = "top";
    private static final String STRUCTURE_PIECE_MID = "mid";
    private static final String COPY_PASTE_IDENTIFIER = "lapotronicsupercapacitor";
    private static final int GLASS_TIER_UNSET = -1;

    private static final Block LSC_PART = Blocks.lscLapotronicEnergyUnit;
    private static final Item LSC_PART_ITEM = Item.getItemFromBlock(LSC_PART);
    private static final int CASING_META = 0;
    private static final int CASING_TEXTURE_ID = (42 << 7) | 127;

    private static final int DURATION_AVERAGE_TICKS = 100;

    private static final BigInteger LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);

    // height channel for height.
    // glass channel for glass
    // capacitor channel for capacitor, but it really just pick whatever capacitor it can find in survival
    private static final IStructureDefinition<MTELapotronicSuperCapacitor> STRUCTURE_DEFINITION = IStructureDefinition
        .<MTELapotronicSuperCapacitor>builder()
        .addShape(
            STRUCTURE_PIECE_BASE,
            transpose(
                new String[][] { { "bbbbb", "bbbbb", "bbbbb", "bbbbb", "bbbbb", },
                    { "bb~bb", "bbbbb", "bbbbb", "bbbbb", "bbbbb", }, }))
        .addShape(
            STRUCTURE_PIECE_LAYER,
            transpose(new String[][] { { "ggggg", "gcccg", "gcccg", "gcccg", "ggggg", }, }))
        .addShape(STRUCTURE_PIECE_TOP, transpose(new String[][] { { "ggggg", "ggggg", "ggggg", "ggggg", "ggggg", }, }))
        .addShape(STRUCTURE_PIECE_MID, transpose(new String[][] { { "ggggg", "gCCCg", "gCCCg", "gCCCg", "ggggg", }, }))
        .addElement(
            'b',
            buildHatchAdder(
                MTELapotronicSuperCapacitor.class).atLeast(LSCHatchElement.Energy, LSCHatchElement.Dynamo, Maintenance)
                    .hatchItemFilterAnd(
                        (t, h) -> GTStructureChannels.BOROGLASS.getValue(h) < 6
                            ? filterByMTEClass(ImmutableList.of(MTEHatchEnergyTunnel.class, MTEHatchDynamoTunnel.class))
                                .negate()
                            : s -> true)
                    .casingIndex(CASING_TEXTURE_ID)
                    .hint(1)
                    .buildAndChain(onElementPass(te -> te.casingAmount++, ofBlock(LSC_PART, CASING_META))))
        .addElement('g', chainAllGlasses(GLASS_TIER_UNSET, (te, t) -> te.glassTier = t, te -> te.glassTier))
        .addElement(
            'c',
            ofChain(
                onlyIf(
                    te -> te.topState != TopState.NotTop,
                    onElementPass(
                        te -> te.topState = TopState.Top,
                        chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))),
                onlyIf(
                    te -> te.topState != TopState.Top,
                    onElementPass(te -> te.topState = TopState.NotTop, CellElement.INSTANCE))))
        .addElement('C', GTStructureChannels.LSC_CAPACITOR.use(CellElement.INSTANCE))
        .build();

    private static final BigInteger MAX_LONG = BigInteger.valueOf(Long.MAX_VALUE);

    private final Set<MTEHatchEnergyMulti> mEnergyHatchesTT = new HashSet<>();
    private final Set<MTEHatchDynamoMulti> mDynamoHatchesTT = new HashSet<>();
    private final Set<MTEHatchEnergyTunnel> mEnergyTunnelsTT = new HashSet<>();
    private final Set<MTEHatchDynamoTunnel> mDynamoTunnelsTT = new HashSet<>();
    /**
     * Count the amount of capacitors of each tier in each slot. Index = meta - 1
     */
    private final int[] capacitors = new int[10];
    private BigInteger capacity = BigInteger.ZERO;
    private BigInteger stored = BigInteger.ZERO;
    private long passiveDischargeAmount = 0;
    private long inputLastTick = 0;
    private long outputLastTick = 0;
    private int repairStatusCache = 0;

    private int glassTier = -1;
    private int casingAmount = 0;
    private TopState topState = TopState.MayBeTop;

    private long mMaxEUIn = 0;
    private long mMaxEUOut = 0;

    public MTELapotronicSuperCapacitor(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTELapotronicSuperCapacitor(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity var1) {
        return new MTELapotronicSuperCapacitor(super.mName);
    }

    @Override
    public IStructureDefinition<MTELapotronicSuperCapacitor> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    Boolean hasRebalanced = false;
    Boolean canRebalance = false;

    public Boolean getCanRebalance() {
        return canRebalance;
    }

    public void setCanRebalance(Boolean canRebalance) {
        this.canRebalance = canRebalance;
    }

    public BigInteger getStored() {
        return stored;
    }

    public Boolean getHasRebalanced() {
        return hasRebalanced;
    }

    public void setHasRebalanced(Boolean hasRebalanced) {
        this.hasRebalanced = hasRebalanced;
    }

    public LongData getEnergyInputValues() {
        return energyInputValues;
    }

    public LongData getEnergyOutputValues() {
        return energyOutputValues;
    }

    public void setStored(BigInteger stored) {
        this.stored = stored;
    }

    public long getPassiveDischargeAmount() {
        return passiveDischargeAmount;
    }

    public BigInteger getEnergyCapacity() {
        return capacity;
    }

    public void setCapacity(BigInteger capacity) {
        this.capacity = capacity;
    }

    private void processInputHatch(MTEHatch aHatch, int aBaseCasingIndex) {
        long maxAmpereIn = aHatch.maxAmperesIn();
        if (aHatch instanceof MTEHatchEnergyMulti multiAmpEnergy) {
            maxAmpereIn = multiAmpEnergy.maxAmperes + (multiAmpEnergy.maxAmperes >> 2);
        }
        mMaxEUIn += aHatch.maxEUInput() * maxAmpereIn;
        aHatch.updateTexture(aBaseCasingIndex);
    }

    private void processOutputHatch(MTEHatch aHatch, int aBaseCasingIndex) {
        mMaxEUOut += aHatch.maxEUOutput() * aHatch.maxAmperesOut();
        aHatch.updateTexture(aBaseCasingIndex);
    }

    private boolean addBottomHatches(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (aTileEntity == null || aTileEntity.isDead()) return false;
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (!(aMetaTileEntity instanceof MTEHatch)) return false;
        switch (aMetaTileEntity) {
            case MTEHatchMaintenance hatch -> {
                ((MTEHatch) aMetaTileEntity).updateTexture(aBaseCasingIndex);
                if (hatch instanceof MTEHatchDroneDownLink droneDownLink) {
                    droneDownLink.registerMachineController(this);
                }
                return MTELapotronicSuperCapacitor.this.mMaintenanceHatches.add(hatch);
            }
            case MTEHatchEnergy tHatch -> {
                // Add GT hatches
                processInputHatch(tHatch, aBaseCasingIndex);
                return mEnergyHatches.add(tHatch);
            }
            case MTEHatchEnergyTunnel tHatch -> {
                // Add TT Laser hatches
                processInputHatch(tHatch, aBaseCasingIndex);
                return mEnergyTunnelsTT.add(tHatch);
            }
            case MTEHatchEnergyMulti tHatch -> {
                // Add TT hatches
                processInputHatch(tHatch, aBaseCasingIndex);
                return mEnergyHatchesTT.add(tHatch);
            }
            case MTEHatchDynamoTunnel tDynamo -> {
                // Add TT Laser hatches
                processOutputHatch(tDynamo, aBaseCasingIndex);
                return mDynamoTunnelsTT.add(tDynamo);
            }
            case MTEHatchDynamoMulti tDynamo -> {
                // Add TT hatches
                processOutputHatch(tDynamo, aBaseCasingIndex);
                return mDynamoHatchesTT.add(tDynamo);
            }
            case MTEHatchDynamo tDynamo -> {
                // Add GT hatches
                processOutputHatch(tDynamo, aBaseCasingIndex);
                return mDynamoHatches.add(tDynamo);
            }
            default -> {
            }
        }
        return false;
    }

    private int getUHVCapacitorCount() {
        return capacitors[4];
    }

    private int getUEVCapacitorCount() {
        return capacitors[7];
    }

    private int getUIVCapacitorCount() {
        return capacitors[8];
    }

    private int getUMVCapacitorCount() {
        return capacitors[9];
    }

    private int wirelessCapableCapacitors() {
        return capacitors[4] + capacitors[7] + capacitors[8] + capacitors[9];
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final ImmutableMap<String, Object> tooltipVars = ImmutableMap.<String, Object>builder()
            .put("maxPassiveDrain", MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UHV_CAP)
            .put("wirelessCapPassiveDrainTierMultiplier", WIRELESS_CAP_PASSIVE_DRAIN_TIER_MULTIPLIER)
            .put("minWirelessCapacitorTier", VoltageIndex.UHV)
            .put("rebalanceTicks", ItemBlockLapotronicEnergyUnit.LSC_TIME_BETWEEN_WIRELESS_REBALANCE_IN_TICKS)
            .put("wirelessCapTierMultiplier", ItemBlockLapotronicEnergyUnit.LSC_WIRELESS_EU_CAP_TIER_MULTIPLIER)
            .put("wirelessEuCap", ItemBlockLapotronicEnergyUnit.LSC_WIRELESS_EU_CAP)
            .put("glassTiersBelowCellAllowed", GLASS_TIERS_BELOW_CELL_ALLOWED)
            .build();
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("kekztech.multiblock.LapotronicSuperCapacitor.machine_type"))
            .addMarkdown(new ResourceLocation("gregtech", "lapotronic-super-capacitor"), tooltipVars)
            .addSupportAny()
            .addMinGlassForLaser(VoltageIndex.UV)
            .beginVariableStructureBlock(5, 5, 4, 50, 5, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addEnergyHatch("0+", anyCasingText(), 1)
            .addDynamoHatch("0+", anyCasingText(), 1)
            .addMaintenanceHatch("1", anyCasingText(), 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Structure.Base"))
            .addCasing(
                "17-48",
                StatCollector.translateToLocal("kekztech.multiblock.LapotronicSuperCapacitor.casing"),
                false)
            .addCasing("41", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), true)
            .addCasing(
                "9",
                StatCollector.translateToLocal("kekztech.multiblock.LapotronicSuperCapacitor.capacitor"),
                true,
                true)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Structure.Layer"))
            .addCasing("16", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), true)
            .addCasing(
                "9",
                StatCollector.translateToLocal("kekztech.multiblock.LapotronicSuperCapacitor.capacitor"),
                true,
                true)
            .addStructureInfo("")
            .addStructureFooter(
                StatCollector.translateToLocal("kekztech.multiblock.LapotronicSuperCapacitor.structure_footer"))
            .addSubChannel(GTStructureChannels.STRUCTURE_HEIGHT)
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .addSubChannel(GTStructureChannels.LSC_CAPACITOR)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstone) {
        return new ITexture[] { TextureFactory.builder()
            .addIcon(
                side == facing && active ? BlockIcons.MACHINE_CASING_FUSION_GLASS_YELLOW
                    : BlockIcons.MACHINE_CASING_FUSION_GLASS)
            .setRGBA(Dyes.getModulation(-1))
            .extFacing()
            .build() };
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    private UUID global_energy_user_uuid;

    @Override
    public void onFirstTick(IGregTechTileEntity tileEntity) {
        super.onFirstTick(tileEntity);

        if (!tileEntity.isServerSide()) return;

        global_energy_user_uuid = WirelessNetworkManager.processInitialSettings(tileEntity);
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        this.mProgresstime = 1;
        this.mMaxProgresstime = 1;
        this.mEUt = 0;
        this.mEfficiencyIncrease = 10000;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public void checkMachine(IGregTechTileEntity thisController, ItemStack guiSlotItem, List<StructureError> errors) {
        // Reset capacitor counts
        Arrays.fill(capacitors, 0);
        // Clear TT hatches
        mEnergyHatchesTT.clear();
        mDynamoHatchesTT.clear();
        mEnergyTunnelsTT.clear();
        mDynamoTunnelsTT.clear();

        mMaxEUIn = 0;
        mMaxEUOut = 0;

        glassTier = GLASS_TIER_UNSET;
        casingAmount = 0;

        if (!checkPiece(STRUCTURE_PIECE_BASE, 2, 1, 0, errors)) return;

        checkCasingMin(errors, casingAmount, 17);

        topState = TopState.NotTop; // need at least one layer of capacitor to form, obviously
        int layer = 2;
        while (true) {
            if (!checkPiece(STRUCTURE_PIECE_LAYER, 2, layer, 0, errors)) return;
            layer++;
            if (topState == TopState.Top) break; // top found, break out
            topState = TopState.MayBeTop;
            if (layer > 50) {
                errors.add(StructureErrorRegistry.TOO_TALL);
                return;
            }
        }

        // Make sure glass tier is T-2 of the highest tier capacitor in the structure
        // Count down from the highest tier until an entry is found
        // Borosilicate glass after 5 are just recolours of 0
        for (int highestGlassTier = capacitors.length - 1; highestGlassTier >= 0; highestGlassTier--) {
            int highestCapacitor = Capacitor.getIndexFromGlassTier(highestGlassTier);
            if (capacitors[highestCapacitor] > 0) {
                int tier = Capacitor.VALUES[highestCapacitor].getMinimalGlassTier();
                if (tier > glassTier) {
                    errors.add(StructureErrors.glassTierNotEnough(tier));
                    return;
                }
                break;
            }
        }

        // Glass has to be at least UV-tier to allow TT Laser hatches
        if (glassTier < 8) {
            if (!mEnergyTunnelsTT.isEmpty() || !mDynamoTunnelsTT.isEmpty()) {
                errors.add(StructureErrors.glassTierNotEnough(8));
                return;
            }
        }

        // Check if enough (more than 50%) non-empty caps
        if (capacitors[5] > capacitors[0] + capacitors[1]
            + capacitors[2]
            + capacitors[3]
            + getUHVCapacitorCount()
            + capacitors[6]
            + getUEVCapacitorCount()
            + getUIVCapacitorCount()
            + getUMVCapacitorCount()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.lsc_cap"));
            return;
        }

        // Calculate total capacity
        capacity = BigInteger.ZERO;
        for (int i = 0; i < capacitors.length; i++) {
            int count = capacitors[i];
            capacity = capacity.add(
                Capacitor.VALUES[i].getProvidedCapacity()
                    .multiply(BigInteger.valueOf(count)));
        }
        // Calculate how much energy to void each tick
        passiveDischargeAmount = recalculateLossWithMaintenance(getRepairStatus());
        checkOneMaintenanceHatch(errors);
        if (errors.isEmpty()) updatePartOrientations(thisController, layer - 1);
    }

    private void updatePartOrientations(IGregTechTileEntity controller, int topLayer) {
        World world = controller.getWorld();
        if (world.isRemote) return;

        ExtendedFacing facing = getExtendedFacing();
        ForgeDirection right = facing.getRelativeRightInWorld();
        ForgeDirection up = facing.getRelativeUpInWorld();
        ForgeDirection back = facing.getRelativeBackInWorld();

        int baseX = controller.getXCoord();
        int baseY = controller.getYCoord();
        int baseZ = controller.getZCoord();

        for (int h = 0; h < topLayer; h++) {
            boolean base = h < 2;
            int radius = base ? 2 : 1;

            for (int a = -radius; a <= radius; a++) {
                for (int c = 2 - radius; c <= 2 + radius; c++) {
                    int x = baseX + a * right.offsetX + h * up.offsetX + c * back.offsetX;
                    int y = baseY + a * right.offsetY + h * up.offsetY + c * back.offsetY;
                    int z = baseZ + a * right.offsetZ + h * up.offsetZ + c * back.offsetZ;
                    if (world.getBlock(x, y, z) != LSC_PART) continue;

                    int meta = world.getBlockMetadata(x, y, z);
                    if (base ? meta != CASING_META : meta <= 0 || meta > Capacitor.VALUES.length) continue;

                    TileEntity tile = world.getTileEntity(x, y, z);
                    if (tile == null) {
                        tile = new TileEntityLSCOrientation();
                        world.setTileEntity(x, y, z, tile);
                    }
                    if (tile instanceof TileEntityLSCOrientation orientation) {
                        orientation.setFacing(facing);
                    }
                }
            }
        }
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        int layer = GTStructureChannels.STRUCTURE_HEIGHT.getValueClamped(stackSize, 4, 50);
        buildPiece(STRUCTURE_PIECE_BASE, stackSize, hintsOnly, 2, 1, 0);
        for (int i = 2; i < layer - 1; i++) buildPiece(STRUCTURE_PIECE_MID, stackSize, hintsOnly, 2, i, 0);
        buildPiece(STRUCTURE_PIECE_TOP, stackSize, hintsOnly, 2, layer - 1, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int layer = GTStructureChannels.STRUCTURE_HEIGHT.getValueClamped(stackSize, 4, 50);
        int built;
        built = survivalBuildPiece(STRUCTURE_PIECE_BASE, stackSize, 2, 1, 0, elementBudget, env, false, true);
        if (built >= 0) return built;
        for (int i = 2; i < layer - 1; i++)
            built = survivalBuildPiece(STRUCTURE_PIECE_MID, stackSize, 2, i, 0, elementBudget, env, false, true);
        if (built >= 0) return built;
        return survivalBuildPiece(STRUCTURE_PIECE_TOP, stackSize, 2, layer - 1, 0, elementBudget, env, false, true);
    }

    @Override
    public boolean onRunningTick(ItemStack stack) {
        // Reset I/O cache
        inputLastTick = 0;
        outputLastTick = 0;

        long temp_stored = 0L;

        // Input and output have separate budgets from the starting balance, shared across their hatches.
        long inputRemaining = mEnergyHatches.isEmpty() && mEnergyHatchesTT.isEmpty() && mEnergyTunnelsTT.isEmpty() ? 0
            : getPowerToDraw(Long.MAX_VALUE);
        long outputRemaining = mDynamoHatches.isEmpty() && mDynamoHatchesTT.isEmpty() && mDynamoTunnelsTT.isEmpty() ? 0
            : getPowerToPush(Long.MAX_VALUE);

        // Draw energy from GT hatches
        for (MTEHatchEnergy eHatch : super.mEnergyHatches) {
            if (eHatch == null || !eHatch.isValid()) {
                continue;
            }
            final long hatchWatts = eHatch.maxEUInput() * eHatch.maxAmperesIn();
            final long power = inputRemaining == 0 ? 0 : min(hatchWatts, inputRemaining);
            if (eHatch.getEUVar() >= power) {
                eHatch.setEUVar(eHatch.getEUVar() - power);
                inputRemaining -= power;
                temp_stored += power;
                inputLastTick += power;
            }
        }

        // Output energy to GT hatches
        for (MTEHatchDynamo eDynamo : super.mDynamoHatches) {
            if (eDynamo == null || !eDynamo.isValid()) {
                continue;
            }
            final long power = min(eDynamo.maxEUOutput() * eDynamo.maxAmperesOut(), outputRemaining);
            if (power <= eDynamo.maxEUStore() - eDynamo.getEUVar()) {
                eDynamo.setEUVar(eDynamo.getEUVar() + power);
                outputRemaining -= power;
                temp_stored -= power;
                outputLastTick += power;
            }
        }

        // Draw energy from TT hatches
        for (MTEHatchEnergyMulti eHatch : mEnergyHatchesTT) {
            if (eHatch == null || !eHatch.isValid()) {
                continue;
            }
            final long hatchWatts = eHatch.maxEUInput() * eHatch.maxAmperesIn();
            final long power = inputRemaining == 0 ? 0 : min(hatchWatts, inputRemaining);
            if (eHatch.getEUVar() >= power) {
                eHatch.setEUVar(eHatch.getEUVar() - power);
                inputRemaining -= power;
                temp_stored += power;
                inputLastTick += power;
            }
        }

        // Output energy to TT hatches
        for (MTEHatchDynamoMulti eDynamo : mDynamoHatchesTT) {
            if (eDynamo == null || !eDynamo.isValid()) {
                continue;
            }
            final long power = min(eDynamo.maxEUOutput() * eDynamo.maxAmperesOut(), outputRemaining);
            if (power <= eDynamo.maxEUStore() - eDynamo.getEUVar()) {
                eDynamo.setEUVar(eDynamo.getEUVar() + power);
                outputRemaining -= power;
                temp_stored -= power;
                outputLastTick += power;
            }
        }

        // Draw energy from TT Laser hatches
        for (MTEHatchEnergyTunnel eHatch : mEnergyTunnelsTT) {
            if (eHatch == null || !eHatch.isValid()) {
                continue;
            }
            final long ttLaserWattage = eHatch.maxEUInput() * eHatch.getAmperes() - (eHatch.getAmperes() / 20);
            final long power = inputRemaining == 0 ? 0 : min(ttLaserWattage, inputRemaining);
            if (eHatch.getEUVar() >= power) {
                eHatch.setEUVar(eHatch.getEUVar() - power);
                inputRemaining -= power;
                temp_stored += power;
                inputLastTick += power;
            }
        }

        // Output energy to TT Laser hatches
        for (MTEHatchDynamoTunnel eDynamo : mDynamoTunnelsTT) {
            if (eDynamo == null || !eDynamo.isValid()) {
                continue;
            }
            final long ttLaserWattage = eDynamo.maxEUOutput() * eDynamo.Amperes - (eDynamo.Amperes / 20);
            final long power = min(ttLaserWattage, outputRemaining);
            if (power <= eDynamo.maxEUStore() - eDynamo.getEUVar()) {
                eDynamo.setEUVar(eDynamo.getEUVar() + power);
                outputRemaining -= power;
                temp_stored -= power;
                outputLastTick += power;
            }
        }

        if (wirelessCapableCapacitors() <= 0) {
            wireless_mode = false;
        }

        // Wireless balancing must include energy already transferred through the hatches.
        stored = stored.add(BigInteger.valueOf(temp_stored));

        // Every LSC_TIME_BETWEEN_WIRELESS_REBALANCE_IN_TICKS check against wireless network for re-balancing.
        counter++;
        if (wireless_mode && (counter >= ItemBlockLapotronicEnergyUnit.LSC_TIME_BETWEEN_WIRELESS_REBALANCE_IN_TICKS)) {

            // Reset tick counter.
            counter = rebalance();
        }

        // Lose some energy.
        // Re-calculate if the repair status changed.
        if (super.getRepairStatus() != repairStatusCache) {
            passiveDischargeAmount = recalculateLossWithMaintenance(super.getRepairStatus());
        }

        stored = stored.subtract(BigInteger.valueOf(passiveDischargeAmount));

        // Check that the machine has positive EU stored.
        stored = (stored.compareTo(BigInteger.ZERO) <= 0) ? BigInteger.ZERO : stored;

        IGregTechTileEntity tBMTE = this.getBaseMetaTileEntity();

        tBMTE.injectEnergyUnits(ForgeDirection.UNKNOWN, inputLastTick, 1L);
        tBMTE.drainEnergyUnits(ForgeDirection.UNKNOWN, outputLastTick, 1L);

        // collect stats
        energyInputValues1h.update(inputLastTick);
        energyOutputValues1h.update(outputLastTick);
        return true;
    }

    public int rebalance() {
        if (!canUseWireless()) {
            return 1;
        }

        balanced = true;

        // Find difference.
        BigInteger transferred_eu = stored.subtract(
            (ItemBlockLapotronicEnergyUnit.LSC_WIRELESS_EU_CAP.multiply(BigInteger.valueOf(getUHVCapacitorCount())))
                .add(
                    ItemBlockLapotronicEnergyUnit.UEV_WIRELESS_EU_CAP
                        .multiply(BigInteger.valueOf(getUEVCapacitorCount())))
                .add(
                    ItemBlockLapotronicEnergyUnit.UIV_WIRELESS_EU_CAP
                        .multiply(BigInteger.valueOf(getUIVCapacitorCount())))
                .add(
                    ItemBlockLapotronicEnergyUnit.UMV_WIRELESS_EU_CAP
                        .multiply(BigInteger.valueOf(getUMVCapacitorCount()))));

        // If that difference can be added then do so.
        if (WirelessNetworkManager.addEUToGlobalEnergyMap(global_energy_user_uuid, transferred_eu)) {
            // Only telemetry saturates; the wireless transaction and stored energy remain exact.
            if (transferred_eu.signum() == -1) {
                inputLastTick = BigInteger.valueOf(inputLastTick)
                    .subtract(transferred_eu)
                    .min(LONG_MAX)
                    .longValue();
            } else {
                outputLastTick = BigInteger.valueOf(outputLastTick)
                    .add(transferred_eu)
                    .min(LONG_MAX)
                    .longValue();
            }
            // If it succeeds there was sufficient energy so set the internal capacity as such.
            stored = ItemBlockLapotronicEnergyUnit.LSC_WIRELESS_EU_CAP
                .multiply(BigInteger.valueOf(getUHVCapacitorCount()))
                .add(
                    ItemBlockLapotronicEnergyUnit.UEV_WIRELESS_EU_CAP
                        .multiply(BigInteger.valueOf(getUEVCapacitorCount()))
                        .add(
                            ItemBlockLapotronicEnergyUnit.UIV_WIRELESS_EU_CAP
                                .multiply(BigInteger.valueOf(getUIVCapacitorCount())))
                        .add(
                            ItemBlockLapotronicEnergyUnit.UMV_WIRELESS_EU_CAP
                                .multiply(BigInteger.valueOf(getUMVCapacitorCount()))));
        }

        return 1;
    }

    /**
     * To be called whenever the maintenance status changes or the capacity was recalculated
     *
     * @param repairStatus This machine's repair status
     * @return new BigInteger instance for passiveDischargeAmount
     */
    private long recalculateLossWithMaintenance(int repairStatus) {
        repairStatusCache = repairStatus;

        long temp_capacity_divided = 0;

        if (wirelessCapableCapacitors() == 0) {
            temp_capacity_divided = capacity.divide(BigInteger.valueOf(100L * 86400L * 20L))
                .longValue();
        }

        // Passive loss is multiplied by number of UHV+ caps. Minimum of 1 otherwise loss is 0 for non-UHV+ caps
        // calculations.
        if (wirelessCapableCapacitors() != 0) {
            temp_capacity_divided = getUHVCapacitorCount() * MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UHV_CAP
                + getUEVCapacitorCount() * MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UEV_CAP
                + getUIVCapacitorCount() * MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UIV_CAP
                + getUMVCapacitorCount() * MAX_PASSIVE_DRAIN_EU_PER_TICK_PER_UMV_CAP;
        }

        // Passive loss is multiplied by number of maintenance issues.
        // Maximum of 100,000 EU/t drained per UHV cell. The logic is 1% of EU capacity should be drained every 86400
        // seconds (1 day).
        return temp_capacity_divided * (getIdealStatus() - repairStatus + 1);
    }

    /**
     * Calculate how much EU to draw from an Energy Hatch
     *
     * @param hatchWatts Hatch amperage * voltage
     * @return EU amount
     */
    private long getPowerToDraw(long hatchWatts) {
        if (stored.compareTo(capacity) >= 0) return 0;
        final BigInteger remcapActual = capacity.subtract(stored);
        final BigInteger recampLimited = (MAX_LONG.compareTo(remcapActual) > 0) ? remcapActual : MAX_LONG;
        return min(hatchWatts, recampLimited.longValue());
    }

    /**
     * Calculate how much EU to push into a Dynamo Hatch
     *
     * @param hatchWatts Hatch amperage * voltage
     * @return EU amount
     */
    private long getPowerToPush(long hatchWatts) {
        final BigInteger remStoredLimited = (MAX_LONG.compareTo(stored) > 0) ? stored : MAX_LONG;
        return min(hatchWatts, remStoredLimited.longValue());
    }

    public IChatComponent getTimeTo() {
        double avgIn = energyInputValues.avgLong();
        double avgOut = energyOutputValues.avgLong();
        double passLoss = passiveDischargeAmount;
        double cap = capacity.doubleValue();
        double sto = stored.doubleValue();
        if (avgIn >= avgOut + passLoss) {
            // Calculate time to full if charging
            if (avgIn - passLoss > 0) {
                double timeToFull = (cap - sto) / (avgIn - (passLoss + avgOut)) / 20;
                return new ChatComponentTranslation(
                    "kekztech.infodata.lapotronic_super_capacitor.time_to.full",
                    ScannerHelper.timeUntil(timeToFull, true));
            }
            return new ChatComponentTranslation("kekztech.infodata.lapotronic_super_capacitor.time_to.sth");
        } else {
            // Calculate time to empty if discharging
            double timeToEmpty = sto / ((avgOut + passLoss) - avgIn) / 20;
            return new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.time_to.empty",
                ScannerHelper.timeUntil(timeToEmpty, false));
        }
    }

    public BigInteger getWirelessValue() {
        return WirelessNetworkManager.getUserEU(global_energy_user_uuid);
    }

    public void setWirelessValue(BigInteger value) {
        WirelessNetworkManager.setUserEU(global_energy_user_uuid, value);
    }

    public boolean isWireless_mode() {
        return wireless_mode;
    }

    public void setWireless_mode(boolean wireless_mode) {
        this.wireless_mode = wireless_mode;
    }

    @Override
    public void getInfoData(List<IChatComponent> ll) {
        int secInterval = DURATION_AVERAGE_TICKS / 20;

        ll.add(new ChatComponentTranslation("kekztech.infodata.operational_data"));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.eu_stored",
                ChatComponentNumberForm.exact(stored)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.eu_stored",
                ChatComponentNumberForm.scientific(stored)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.used_capacity",
                getUsedCapacityPercent()));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.total_capacity",
                ChatComponentNumberForm.exact(capacity)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.total_capacity",
                ChatComponentNumberForm.scientific(capacity)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.passive_loss",
                new ChatComponentNumber(passiveDischargeAmount)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.eu_in",
                new ChatComponentNumber(inputLastTick)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.eu_out",
                new ChatComponentNumber(outputLastTick)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.avg_eu_in.sec",
                new ChatComponentNumber(energyInputValues.avgLong()),
                new ChatComponentNumber(secInterval)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.avg_eu_out.sec",
                new ChatComponentNumber(energyOutputValues.avgLong()),
                new ChatComponentNumber(secInterval)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.avg_eu_in.min5",
                new ChatComponentNumber(energyInputValues5m.avgLong())));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.avg_eu_out.min5",
                new ChatComponentNumber(energyOutputValues5m.avgLong())));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.avg_eu_in.hour1",
                new ChatComponentNumber(energyInputValues1h.avgLong())));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.avg_eu_out.hour1",
                new ChatComponentNumber(energyOutputValues1h.avgLong())));

        ll.add(getTimeTo());

        ll.add(
            new ChatComponentTranslation(
                super.getRepairStatus() == super.getIdealStatus() ? "kekztech.infodata.multi.maintenance_status.ok"
                    : "kekztech.infodata.multi.maintenance_status.bad"));
        ll.add(
            new ChatComponentTranslation(
                wireless_mode ? "kekztech.infodata.lapotronic_super_capacitor.wireless_mode.enabled"
                    : "kekztech.infodata.lapotronic_super_capacitor.wireless_mode.disabled"));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.capacitors",
                GTValues.TIER_COLORS[9] + GTValues.VN[9] + EnumChatFormatting.RESET,
                new ChatComponentNumber(getUHVCapacitorCount())));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.capacitors",
                GTValues.TIER_COLORS[10] + GTValues.VN[10] + EnumChatFormatting.RESET,
                new ChatComponentNumber(getUEVCapacitorCount())));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.capacitors",
                GTValues.TIER_COLORS[11] + GTValues.VN[11] + EnumChatFormatting.RESET,
                new ChatComponentNumber(getUIVCapacitorCount())));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.capacitors",
                GTValues.TIER_COLORS[12] + GTValues.VN[12] + EnumChatFormatting.RESET,
                new ChatComponentNumber(getUMVCapacitorCount())));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.wireless_eu",
                ChatComponentNumberForm.exact(WirelessNetworkManager.getUserEU(global_energy_user_uuid))
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.lapotronic_super_capacitor.wireless_eu",
                ChatComponentNumberForm.scientific(WirelessNetworkManager.getUserEU(global_energy_user_uuid))
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));

    }

    /** How full the store is, with more decimals when it's under 1% so a slow fill still shows. */
    private IChatComponent getUsedCapacityPercent() {
        if (capacity.signum() == 0) return new ChatComponentNumber(0).appendText("%");
        BigDecimal percent = new BigDecimal(stored).multiply(BigDecimal.valueOf(100))
            .divide(new BigDecimal(capacity), 8, RoundingMode.HALF_UP);
        int decimals = percent.compareTo(BigDecimal.ONE) < 0 ? 6 : 2;
        return new ChatComponentNumberForm(percent, ChatComponentNumberForm.Form.EXACT, decimals).appendText("%");
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        nbt = (nbt == null) ? new NBTTagCompound() : nbt;

        nbt.setByteArray("capacity", capacity.toByteArray());
        nbt.setByteArray("stored", stored.toByteArray());
        nbt.setBoolean("wireless_mode", wireless_mode);
        nbt.setInteger("wireless_mode_cooldown", counter);
        nbt.setBoolean("hasRebalanced", hasRebalanced);
        nbt.setBoolean("canRebalance", canRebalance);
        super.saveNBTData(nbt);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        nbt = (nbt == null) ? new NBTTagCompound() : nbt;

        capacity = new BigInteger(nbt.getByteArray("capacity"));
        stored = new BigInteger(nbt.getByteArray("stored"));
        wireless_mode = nbt.getBoolean("wireless_mode");
        counter = nbt.getInteger("wireless_mode_cooldown");
        nbt.getBoolean("hasRebalanced");
        nbt.getBoolean("canRebalance");

        super.loadNBTData(nbt);
    }

    // called by the getEUCapacity() function in BaseMetaTileEntity
    @Override
    public long maxEUStore() {
        return capacity.compareTo(LONG_MAX) > 0 ? Long.MAX_VALUE : capacity.longValue();
    }

    // called by the getEUStored() function in BaseMetaTileEntity
    @Override
    public long getEUVar() {
        return stored.longValue();
    }

    /*
     * all of these are needed for the injectEnergyUnits() and drainEnergyUnits() in IGregTechTileEntity
     */
    @Override
    public long maxEUInput() {
        if (wireless_mode) {
            return Long.MAX_VALUE;
        } else {
            return mMaxEUIn;
        }
    }

    @Override
    public long maxAmperesIn() {
        return 1L;
    }

    @Override
    public long maxEUOutput() {
        if (wireless_mode) {
            return Long.MAX_VALUE;
        } else {
            return mMaxEUOut;
        }
    }

    @Override
    public long maxAmperesOut() {
        return 1L;
    }

    @Override
    public boolean isEnetInput() {
        return true;
    }

    @Override
    public boolean isEnetOutput() {
        return true;
    }

    @Override
    public List<MTEHatch> getExoticEnergyHatches() {
        return new ArrayList<>(mEnergyHatchesTT);
    }

    @Override
    public List<MTEHatch> getExoticDynamoHatches() {
        return new ArrayList<>(mDynamoHatchesTT);
    }

    public boolean canUseWireless() {
        return wirelessCapableCapacitors() != 0;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (canUseWireless()) {
            wireless_mode = !wireless_mode;
            canRebalance = true;
            GTUtility.sendChatTrans(
                aPlayer,
                wireless_mode ? "GT5U.chat.wireless_mode.enabled" : "GT5U.chat.wireless_mode.disabled");
        } else {
            GTUtility.sendChatTrans(
                aPlayer,
                "GT5U.chat.supercapacitor.wireless_requirement",
                GTValues.TIER_COLORS[9] + GTValues.VN[9] + EnumChatFormatting.RESET);
            wireless_mode = false;
        }
    }

    @Override
    public void onLeftclick(IGregTechTileEntity baseMetaTileEntity, EntityPlayer player) {
        if (baseMetaTileEntity.isClientSide()) return;
        ItemStack dataStick = player.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(dataStick, false, true)) {
            super.onLeftclick(baseMetaTileEntity, player);
            return;
        }
        dataStick.stackTagCompound = getCopiedData(player);
        dataStick.setStackDisplayName("LSC Data");
        player.addChatMessage(new ChatComponentTranslation("GT5U.gui.text.data_stick.saved"));
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity baseMetaTileEntity, EntityPlayer player, ForgeDirection side,
        float x, float y, float z) {
        if (baseMetaTileEntity.isClientSide()) return super.onRightclick(baseMetaTileEntity, player, side, x, y, z);
        ItemStack dataStick = player.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(dataStick, false, true)) {
            return super.onRightclick(baseMetaTileEntity, player, side, x, y, z);
        }
        if (!pasteCopiedData(player, dataStick.stackTagCompound)) return false;
        player.addChatMessage(new ChatComponentTranslation("GT5U.gui.text.data_stick.loaded"));
        return true;
    }

    @Override
    public @Nullable NBTTagCompound getCopiedData(EntityPlayer player) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", COPY_PASTE_IDENTIFIER);
        tag.setBoolean("wireless_mode", wireless_mode);
        return tag;
    }

    @Override
    public boolean pasteCopiedData(EntityPlayer player, @Nullable NBTTagCompound nbt) {
        if (nbt == null) return false;
        if (!COPY_PASTE_IDENTIFIER.equals(nbt.getString("type"))) return false;
        wireless_mode = nbt.getBoolean("wireless_mode");
        canRebalance = true;
        return true;
    }

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return COPY_PASTE_IDENTIFIER;
    }

    @Override
    public boolean hasRunningText() {
        return false;
    }

    @Override
    public boolean shouldDisplayCheckRecipeResult() {
        return false;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTELapotronicSuperCapacitorGui(this);
    }

    @Override
    public boolean showMachineStatusInGUI() {
        return false;
    }

    @Override
    public boolean showRecipeTextInGUI() {
        return false;
    }

    public void setCounter(int counter) {
        this.counter = counter;
    }

    private enum LSCHatchElement implements IHatchElement<MTELapotronicSuperCapacitor> {

        Energy("GT5U.MBTT.AnyEnergyHatch", MTEHatchEnergyMulti.class, MTEHatchEnergy.class) {

            @Override
            public long count(MTELapotronicSuperCapacitor t) {
                return t.mEnergyHatches.size() + t.mEnergyHatchesTT.size() + t.mEnergyTunnelsTT.size();
            }
        },
        Dynamo("GT5U.MBTT.AnyEnergyDynamo", MTEHatchDynamoMulti.class, MTEHatchDynamo.class) {

            @Override
            public long count(MTELapotronicSuperCapacitor t) {
                return t.mDynamoHatches.size() + t.mDynamoHatchesTT.size() + t.mDynamoTunnelsTT.size();
            }
        },;

        private final String name;
        private final List<? extends Class<? extends IMetaTileEntity>> mteClasses;

        @SafeVarargs
        LSCHatchElement(String name, Class<? extends IMetaTileEntity>... mteClasses) {
            this.name = name;
            this.mteClasses = Arrays.asList(mteClasses);
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return mteClasses;
        }

        @Override
        public IGTHatchAdder<? super MTELapotronicSuperCapacitor> adder() {
            return MTELapotronicSuperCapacitor::addBottomHatches;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(name);
        }

        @Override
        public String getDescriptionLangKey() {
            return name;
        }
    }

    private enum CellElement implements IStructureElement<MTELapotronicSuperCapacitor> {

        INSTANCE;

        @Override
        public boolean check(MTELapotronicSuperCapacitor t, World world, int x, int y, int z) {
            Block worldBlock = world.getBlock(x, y, z);
            int meta = worldBlock.getDamageValue(world, x, y, z);
            if (LSC_PART != worldBlock || meta == 0) return false;
            t.capacitors[meta - 1]++;
            return true;
        }

        @Override
        public boolean couldBeValid(MTELapotronicSuperCapacitor mteLapotronicSuperCapacitor, World world, int x, int y,
            int z, ItemStack trigger) {
            Block worldBlock = world.getBlock(x, y, z);
            int meta = worldBlock.getDamageValue(world, x, y, z);
            return LSC_PART == worldBlock && meta != 0;
        }

        private int getHint(ItemStack stack) {
            return switch (Capacitor.VALUES_BY_TIER[GTStructureChannels.LSC_CAPACITOR
                .getValueClamped(stack, 1, Capacitor.VALUES_BY_TIER.length) - 1].getMinimalGlassTier() + 1) {
                // This is necessary for mapping from channel number to the correct capacitor tier
                case 2 -> 7;
                case 3 -> 1;
                case 4 -> 2;
                case 5 -> 3;
                case 6 -> 4;
                case 7 -> 5;
                case 8 -> 8;
                case 9 -> 9;
                case 10 -> 10;
                default -> 6;
            };
        }

        @Override
        public boolean spawnHint(MTELapotronicSuperCapacitor t, World world, int x, int y, int z, ItemStack trigger) {
            StructureLibAPI.hintParticle(world, x, y, z, LSC_PART, getHint(trigger));
            return true;
        }

        @Override
        public BlocksToPlace getBlocksToPlace(MTELapotronicSuperCapacitor mteLapotronicSuperCapacitor, World world,
            int x, int y, int z, ItemStack trigger, AutoPlaceEnvironment env) {
            return BlocksToPlace.create(
                new ItemStack(
                    LSC_PART_ITEM,
                    1,
                    GTStructureChannels.LSC_CAPACITOR.getValueClamped(trigger, 1, Capacitor.VALUES_BY_TIER.length)));
        }

        @Override
        public boolean placeBlock(MTELapotronicSuperCapacitor t, World world, int x, int y, int z, ItemStack trigger) {
            world.setBlock(x, y, z, LSC_PART, getHint(trigger), 3);
            return true;
        }

        @Override
        public PlaceResult survivalPlaceBlock(MTELapotronicSuperCapacitor t, World world, int x, int y, int z,
            ItemStack trigger, AutoPlaceEnvironment env) {
            if (check(t, world, x, y, z)) return PlaceResult.SKIP;
            // glass for LSC can be paired with capacitors up to 3 tiers higher
            int glassTier = GTStructureChannels.BOROGLASS.getValue(trigger) + 2;
            ItemStack targetStack;
            // if user specified a capacitor tier, use it.
            // otherwise scan for any capacitor that can be used
            if (GTStructureChannels.LSC_CAPACITOR.hasValue(trigger)) {
                int capacitorTier = GTStructureChannels.LSC_CAPACITOR
                    .getValueClamped(trigger, 1, Capacitor.VALUES_BY_TIER.length);
                if (Capacitor.VALUES_BY_TIER[capacitorTier - 1].getMinimalGlassTier() > glassTier) {
                    env.getChatter()
                        .accept(new ChatComponentTranslation("kekztech.structure.glass_incompatible"));
                    return PlaceResult.REJECT;
                }
                targetStack = new ItemStack(
                    LSC_PART_ITEM,
                    1,
                    Capacitor.VALUES_BY_TIER[capacitorTier - 1].ordinal() + 1);
                if (!env.getSource()
                    .takeOne(targetStack, true)) return PlaceResult.REJECT;
            } else {
                targetStack = env.getSource()
                    .takeOne(
                        s -> s != null && s.stackSize >= 0
                            && s.getItem() == LSC_PART_ITEM
                            && s.getItemDamage() != 0 // LSC casing, not a capacitor
                            && glassTier >= Capacitor.VALUES[min(s.getItemDamage(), Capacitor.VALUES.length) - 1]
                                .getMinimalGlassTier(),
                        true);
            }
            if (targetStack == null) return PlaceResult.REJECT;
            return StructureUtility.survivalPlaceBlock(
                targetStack,
                NBTMode.EXACT,
                targetStack.stackTagCompound,
                true,
                world,
                x,
                y,
                z,
                env.getSource(),
                env.getActor(),
                env.getChatter());
        }
    }
}
