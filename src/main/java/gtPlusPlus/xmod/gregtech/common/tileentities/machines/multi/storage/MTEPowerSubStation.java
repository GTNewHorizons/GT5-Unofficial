package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.storage;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onlyIf;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Dynamo;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticDynamo;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofHatchAdderOptional;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.ITierConverter;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;
import com.gtnewhorizons.modularui.api.NumberFormatMUI;
import com.gtnewhorizons.modularui.api.drawable.Text;
import com.gtnewhorizons.modularui.api.forge.PlayerMainInvWrapper;
import com.gtnewhorizons.modularui.api.math.Alignment;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.api.screen.UIBuildContext;
import com.gtnewhorizons.modularui.common.widget.DrawableWidget;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;
import com.gtnewhorizons.modularui.common.widget.ProgressBar;
import com.gtnewhorizons.modularui.common.widget.SlotGroup;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;

import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchMaintenance;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;
import gtPlusPlus.core.block.ModBlocks;
import gtPlusPlus.core.util.MovingAverageLong;
import gtPlusPlus.core.util.Utils;
import gtPlusPlus.core.util.math.MathUtils;
import gtPlusPlus.xmod.gregtech.api.gui.GTPPUITextures;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyMulti;

@IMetaTileEntity.SkipGenerateDescription
public class MTEPowerSubStation extends MTEExtendedPowerMultiBlockBase<MTEPowerSubStation>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private enum TopState {
        MayBeTop,
        Top,
        NotTop
    }

    protected long averageEuUsage = 0;
    protected final MovingAverageLong averageEuAdded = new MovingAverageLong(20);
    protected final MovingAverageLong averageEuConsumed = new MovingAverageLong(20);
    protected long totalEnergyAdded = 0;
    protected long totalEnergyConsumed = 0;
    protected long totalEnergyLost = 0;
    protected boolean isOutputtingPower = false;
    protected long batteryCapacity = 0;

    private final int ENERGY_TAX = 5;

    private int casingAmount;
    private final int[] cellCount = new int[6];
    private TopState topState = TopState.MayBeTop;

    private static IStructureDefinition<MTEPowerSubStation> STRUCTURE_DEFINITION = null;
    private static final String STRUCTURE_PIECE_TOP = "top";
    private static final String STRUCTURE_PIECE_MID = "mid";
    private static final String STRUCTURE_PIECE_LAYER = "layer";
    private static final String STRUCTURE_PIECE_BOTTOM = "bottom";

    public MTEPowerSubStation(final int id, final String langKey, final String regionalName) {
        super(id, langKey, regionalName);
    }

    public MTEPowerSubStation(final String langKey) {
        super(langKey);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.energy_buffer"))
            .addMarkdown(
                new ResourceLocation("gregtech", "power-sub-station"),
                ImmutableMap.<String, Object>builder()
                    .put("energy_tax", ENERGY_TAX)
                    .put("min_height", CELL_HEIGHT_MIN + 2)
                    .put("max_height", CELL_HEIGHT_MAX + 2)
                    .put("min_tier", VoltageIndex.HV)
                    .put("max_tier_voltage", VoltageIndex.UHV)
                    .put("max_tier", VoltageIndex.MAX)
                    .build())
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("10", Casings.SubStationExternalCasing.getLocalizedName(), false)
            .addDynamoHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addEnergyHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addSubChannel(GTStructureChannels.PSS_CELL)
            .addSubChannel(GTStructureChannels.STRUCTURE_HEIGHT)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public ITexture[] getTexture(final IGregTechTileEntity igte, final ForgeDirection side, final ForgeDirection facing,
        final int colorIndex, final boolean active, final boolean redstoneLevel) {
        if (side == facing) {
            return new ITexture[] { Casings.SubStationExternalCasing.getCasingTexture(), TextureFactory.builder()
                .addIcon(
                    active ? Textures.BlockIcons.OVERLAY_FRONT_DISASSEMBLER_ACTIVE
                        : Textures.BlockIcons.OVERLAY_FRONT_DISASSEMBLER)
                .extFacing()
                .build() };
        }
        if (side == this.getBaseMetaTileEntity()
            .getBackFacing()) {
            return new ITexture[] { Casings.SubStationExternalCasing.getCasingTexture(),
                isOutputtingPower ? Textures.BlockIcons.OVERLAYS_ENERGY_OUT_MULTI_2A[(int) this.getOutputTier() + 1]
                    : Textures.BlockIcons.OVERLAYS_ENERGY_IN_MULTI_2A[(int) this.getInputTier() + 1] };
        }
        return new ITexture[] { Casings.VanadiumRedoxPowerCellEV.getCasingTexture() };
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.SubStationExternalCasing.getCasingTexture();
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity igte, EntityPlayer player) {
        openGui(player);
        return true;
    }

    public static int getCellTier(Block cell, int meta) {
        if (cell == ModBlocks.blockCasings2Misc && meta == 7) {
            return 4;
        } else if (cell == ModBlocks.blockCasings3Misc && meta >= 4 && meta <= 8) {
            return meta + 1;
        }
        return -1;
    }

    public static int getMetaFromTier(int tier) {
        if (tier == 4) return 7;
        if (tier >= 5 && tier <= 9) return tier - 1;
        return 0;
    }

    public static Block getBlockFromTier(int tier) {
        return switch (tier) {
            case 4 -> ModBlocks.blockCasings2Misc;
            case 5, 6, 7, 8, 9 -> ModBlocks.blockCasings3Misc;
            default -> null;
        };
    }

    public static int getMaxHatchTier(int cellTier) {
        if (cellTier == 9) {
            return GTValues.VOLTAGE_NAMES[9].equals("Ultimate High Voltage") ? 15 : 9;
        }
        if (cellTier < 4) {
            return 0;
        }
        return cellTier;
    }

    public static final int CELL_HEIGHT_MAX = 16;
    public static final int CELL_HEIGHT_MIN = 2;

    @Override
    public IStructureDefinition<MTEPowerSubStation> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEPowerSubStation>builder()
                .addShape(
                    STRUCTURE_PIECE_BOTTOM,
                    transpose(new String[][] { { "BB~BB", "BBBBB", "BBBBB", "BBBBB", "BBBBB" } }))
                .addShape(
                    STRUCTURE_PIECE_LAYER,
                    transpose(new String[][] { { "CCCCC", "CIIIC", "CIIIC", "CIIIC", "CCCCC" } }))
                .addShape(
                    STRUCTURE_PIECE_MID,
                    transpose(new String[][] { { "CCCCC", "CHHHC", "CHHHC", "CHHHC", "CCCCC" } }))
                .addShape(
                    STRUCTURE_PIECE_TOP,
                    transpose(new String[][] { { "TTTTT", "TTTTT", "TTTTT", "TTTTT", "TTTTT" } }))
                .addElement(
                    'C',
                    buildHatchAdder(MTEPowerSubStation.class)
                        .atLeast(Energy.or(ExoticEnergy), Dynamo.or(ExoticDynamo), Maintenance)
                        .disallowOnly(ForgeDirection.UP, ForgeDirection.DOWN)
                        .casingIndex(Casings.SubStationExternalCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.SubStationExternalCasing.asElement())))
                .addElement(
                    'B',
                    buildHatchAdder(MTEPowerSubStation.class)
                        .atLeast(Energy.or(ExoticEnergy), Dynamo.or(ExoticDynamo), Maintenance)
                        .disallowOnly(ForgeDirection.UP)
                        .casingIndex(Casings.SubStationExternalCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.SubStationExternalCasing.asElement())))
                .addElement(
                    'T',
                    buildHatchAdder(MTEPowerSubStation.class)
                        .atLeast(Energy.or(ExoticEnergy), Dynamo.or(ExoticDynamo), Maintenance)
                        .disallowOnly(ForgeDirection.DOWN)
                        .casingIndex(Casings.SubStationExternalCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.SubStationExternalCasing.asElement())))
                .addElement(
                    'I',
                    GTStructureChannels.PSS_CELL.use(
                        ofChain(
                            onlyIf(
                                x -> x.topState != TopState.NotTop,
                                onElementPass(
                                    x -> x.topState = TopState.Top,
                                    ofHatchAdderOptional(
                                        MTEPowerSubStation::addPowerSubStationList,
                                        Casings.SubStationExternalCasing.textureId,
                                        1,
                                        Casings.SubStationExternalCasing.getBlock(),
                                        Casings.SubStationExternalCasing.meta))),
                            onlyIf(
                                x -> x.topState != TopState.Top,
                                onElementPass(
                                    x -> x.topState = TopState.NotTop,
                                    ofChain(
                                        onElementPass(x -> ++x.cellCount[0], ofCell(4)),
                                        onElementPass(x -> ++x.cellCount[1], ofCell(5)),
                                        onElementPass(x -> ++x.cellCount[2], ofCell(6)),
                                        onElementPass(x -> ++x.cellCount[3], ofCell(7)),
                                        onElementPass(x -> ++x.cellCount[4], ofCell(8)),
                                        onElementPass(x -> ++x.cellCount[5], ofCell(9))))))))
                .addElement(
                    'H',
                    GTStructureChannels.PSS_CELL.use(
                        // Adding this so preview looks correct
                        ofBlocksTiered(cellTierConverter(), getAllCellTiers(), -1, (te, t) -> {}, (te) -> -1)))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    public static ITierConverter<Integer> cellTierConverter() {
        return (block, meta) -> {
            int tier = getCellTier(block, meta);
            if (tier == -1) return null;
            return tier;
        };
    }

    public static List<Pair<Block, Integer>> getAllCellTiers() {
        ArrayList<Pair<Block, Integer>> tiers = new ArrayList<>();
        tiers.add(Pair.of(ModBlocks.blockCasings2Misc, 7));
        tiers.add(Pair.of(ModBlocks.blockCasings3Misc, 4));
        tiers.add(Pair.of(ModBlocks.blockCasings3Misc, 5));
        tiers.add(Pair.of(ModBlocks.blockCasings3Misc, 6));
        tiers.add(Pair.of(ModBlocks.blockCasings3Misc, 7));
        tiers.add(Pair.of(ModBlocks.blockCasings3Misc, 8));
        return tiers;
    }

    public static <T> IStructureElement<T> ofCell(int index) {
        return new IStructureElement<T>() {

            @Override
            public boolean check(T t, World world, int x, int y, int z) {
                Block block = world.getBlock(x, y, z);
                int meta = world.getBlockMetadata(x, y, z);
                int tier = getCellTier(block, meta);
                return index == tier;
            }

            public int getIndex(int size) {
                if (size > 6) size = 6;
                return size + 3;
            }

            @Override
            public boolean spawnHint(T t, World world, int x, int y, int z, ItemStack trigger) {
                StructureLibAPI.hintParticle(
                    world,
                    x,
                    y,
                    z,
                    getBlockFromTier(getIndex(trigger.stackSize)),
                    getMetaFromTier(getIndex(trigger.stackSize)));
                return true;
            }

            @Override
            public boolean placeBlock(T t, World world, int x, int y, int z, ItemStack trigger) {
                return world.setBlock(
                    x,
                    y,
                    z,
                    getBlockFromTier(getIndex(trigger.stackSize)),
                    getMetaFromTier(getIndex(trigger.stackSize)),
                    3);
            }

            @Override
            public BlocksToPlace getBlocksToPlace(T t, World world, int x, int y, int z, ItemStack trigger,
                AutoPlaceEnvironment env) {
                return BlocksToPlace.create(getBlockFromTier(trigger.stackSize), getMetaFromTier(trigger.stackSize));
            }

            @Override
            public PlaceResult survivalPlaceBlock(T t, World world, int x, int y, int z, ItemStack trigger,
                AutoPlaceEnvironment env) {
                Block block = world.getBlock(x, y, z);
                int meta = world.getBlockMetadata(x, y, z);
                int tier = getCellTier(block, meta);
                if (tier >= 0) return PlaceResult.SKIP;
                return StructureUtility.survivalPlaceBlock(
                    getBlockFromTier(getIndex(trigger.stackSize)),
                    getMetaFromTier(getIndex(trigger.stackSize)),
                    world,
                    x,
                    y,
                    z,
                    env.getSource(),
                    env.getActor(),
                    env.getChatter());
            }
        };
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        int layer = GTStructureChannels.STRUCTURE_HEIGHT.getValueClamped(stackSize, 4, 18);
        buildPiece(STRUCTURE_PIECE_BOTTOM, stackSize, hintsOnly, 2, 0, 0);
        for (int i = 1; i < layer - 1; i++) {
            buildPiece(STRUCTURE_PIECE_MID, stackSize, hintsOnly, 2, i, 0);
        }
        buildPiece(STRUCTURE_PIECE_TOP, stackSize, hintsOnly, 2, layer - 1, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int layer = GTStructureChannels.STRUCTURE_HEIGHT.getValueClamped(stackSize, 4, 18);
        int built;
        built = survivalBuildPiece(STRUCTURE_PIECE_BOTTOM, stackSize, 2, 0, 0, elementBudget, env, false, true);
        if (built >= 0) return built;
        for (int i = 1; i < layer - 1; i++) {
            built = survivalBuildPiece(STRUCTURE_PIECE_MID, stackSize, 2, i, 0, elementBudget, env, false, true);
            if (built >= 0) return built;
        }
        return survivalBuildPiece(STRUCTURE_PIECE_TOP, stackSize, 2, layer - 1, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        for (int i = 0; i < 6; i++) {
            cellCount[i] = 0;
        }
        if (!checkPiece(STRUCTURE_PIECE_BOTTOM, 2, 0, 0, errors)) {
            return;
        }
        int layer = 1;
        topState = TopState.MayBeTop;
        while (true) {
            if (!checkPiece(STRUCTURE_PIECE_LAYER, 2, layer, 0, errors)) return;
            layer++;
            if (topState == TopState.Top) break; // top found, break out
            topState = TopState.MayBeTop;
            if (layer > 18) {
                errors.add(StructureErrorRegistry.TOO_TALL);
                return;
            }
        }
        int level = 0;
        for (int i = 0; i < 6; i++) {
            if (cellCount[i] != 0) {
                if (level == 0) {
                    level = i + 4;
                } else {
                    errors.add(StructureErrors.of("GT5U.gui.text.structure_error.pss_cell"));
                    return;
                }
            }
        }
        int tier = getMaxHatchTier(level);
        long volSum = 0;

        for (MTEHatch hatch : mDynamoHatches) {
            if (hatch.mTier > tier || hatch.mTier < 3) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.pss_dynamo"));
                return;
            }
            volSum += (8L << (hatch.mTier * 2));
        }
        for (MTEHatch hatch : mExoticDynamoHatches) {
            if (hatch.mTier > tier || hatch.mTier < 3) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.pss_dynamo"));
                return;
            }
            volSum += (8L << (hatch.mTier * 2));
        }
        for (MTEHatch hatch : mEnergyHatches) {
            if (hatch.mTier > tier || hatch.mTier < 3) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.pss_energy"));
                return;
            }
            volSum += (8L << (hatch.mTier * 2));
        }
        for (MTEHatch hatch : mExoticEnergyHatches) {
            if (hatch.mTier > tier || hatch.mTier < 3) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.pss_energy"));
                return;
            }
            volSum += (8L << (hatch.mTier * 2));
        }
        batteryCapacity = getCapacityFromCellTier(level) * cellCount[level - 4];
        int hatchSum = mDynamoHatches.size() + mExoticDynamoHatches.size()
            + mEnergyHatches.size()
            + mExoticEnergyHatches.size();
        if (hatchSum > 0) {
            averageEuUsage = volSum / (hatchSum);
        } else averageEuUsage = 0;
    }

    public final boolean addPowerSubStationList(IGregTechTileEntity igte, int baseCasingIndex) {
        if (igte == null) return false;
        IMetaTileEntity imte = igte.getMetaTileEntity();
        return switch (imte) {
            case MTEHatchEnergy ignored -> addToMachineList(igte, baseCasingIndex);
            case MTEHatchDynamo ignored -> addToMachineList(igte, baseCasingIndex);
            case MTEHatchMaintenance ignored -> addToMachineList(igte, baseCasingIndex);
            case MTEHatchEnergyMulti ignored -> addToMachineList(igte, baseCasingIndex);
            case null, default -> false;
        };
    }

    // Define storage capacity of smallest cell tier (EV) and compute higher tiers from it
    private static final long CELL_TIER_EV_CAPACITY = 100 * 1000 * 1000;
    private static final long CELL_TIER_MULTIPLIER = 4; // each tier's capacity is this many times the previous tier

    public static long getCapacityFromCellTier(int overallCellTier) {
        // Use integer math instead of `Math.pow` to avoid range/precision errors
        if (overallCellTier < 4) return 0;
        overallCellTier -= 4;
        long capacity = CELL_TIER_EV_CAPACITY;
        while (overallCellTier > 0) {
            capacity *= CELL_TIER_MULTIPLIER;
            overallCellTier--;
        }
        return capacity;
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity tileEntity) {
        return new MTEPowerSubStation(this.mName);
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        nbt.setLong("mAverageEuUsage", this.averageEuUsage);
        this.averageEuAdded.write(nbt, "mAverageEuAdded");
        this.averageEuConsumed.write(nbt, "mAverageEuConsumed");

        // Usage Stats
        nbt.setLong("mTotalEnergyAdded", this.totalEnergyAdded);
        nbt.setLong("mTotalEnergyLost", this.totalEnergyLost);
        nbt.setLong("mTotalEnergyConsumed", this.totalEnergyConsumed);
        nbt.setBoolean("mIsOutputtingPower", this.isOutputtingPower);
        nbt.setLong("mBatteryCapacity", this.batteryCapacity);
        super.saveNBTData(nbt);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        // Best not to get a long if the Tag Map is holding an int
        if (nbt.hasKey("mAverageEuUsage")) {
            this.averageEuUsage = nbt.getLong("mAverageEuUsage");
        }
        switch (nbt.func_150299_b("mAverageEuAdded")) {
            case NBT.TAG_BYTE_ARRAY -> this.averageEuAdded.read(nbt, "mAverageEuAdded");
            case NBT.TAG_LONG -> this.averageEuAdded.set(nbt.getLong("mAverageEuAdded"));
        }
        switch (nbt.func_150299_b("mAverageEuConsumed")) {
            case NBT.TAG_BYTE_ARRAY -> this.averageEuConsumed.read(nbt, "mAverageEuConsumed");
            case NBT.TAG_LONG -> this.averageEuConsumed.set(nbt.getLong("mAverageEuConsumed"));
        }

        // Usage Stats
        this.totalEnergyAdded = nbt.getLong("mTotalEnergyAdded");
        this.totalEnergyLost = nbt.getLong("mTotalEnergyLost");
        this.totalEnergyConsumed = nbt.getLong("mTotalEnergyConsumed");

        this.isOutputtingPower = nbt.getBoolean("mIsOutputtingPower");

        this.batteryCapacity = nbt.getLong("mBatteryCapacity");

        super.loadNBTData(nbt);
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        this.mProgresstime = 0;
        this.mMaxProgresstime = 200;
        this.lEUt = 0;
        this.mEfficiencyIncrease = 10000;
        return SimpleCheckRecipeResult.ofSuccess("managing_power");
    }

    private long drawEnergyFromHatch(MetaTileEntity hatch) {
        long stored = hatch.getEUVar();
        long voltage = hatch.maxEUInput() * hatch.maxAmperesIn();

        if (voltage > stored || (voltage + this.getEUVar() > this.batteryCapacity)) {
            return 0;
        }

        if (this.getBaseMetaTileEntity()
            .increaseStoredEnergyUnits(voltage, false)) {
            hatch.setEUVar((stored - voltage));
            this.totalEnergyAdded += voltage;
            return voltage;
        }
        return 0;
    }

    private long addEnergyToHatch(MetaTileEntity aHatch) {
        long voltage = aHatch.maxEUOutput() * aHatch.maxAmperesOut();

        if (aHatch.getEUVar() > aHatch.maxEUStore() - voltage) {
            return 0;
        }

        if (this.getBaseMetaTileEntity()
            .decreaseStoredEnergyUnits(voltage, false)) {
            aHatch.getBaseMetaTileEntity()
                .increaseStoredEnergyUnits(voltage, false);
            this.totalEnergyConsumed += voltage;
            return voltage;
        }
        return 0;
    }

    private long computeEnergyTax() {
        float tax = averageEuUsage * (ENERGY_TAX / 100f);

        // Increase tax up to 2x if machine is not fully repaired (does not actually work at the moment, mEfficiency is
        // always 0)
        // tax = tax * (1f + (10000f - mEfficiency) / 10000f);

        return MathUtils.roundToClosestLong(tax);
    }

    @Override
    public boolean onRunningTick(ItemStack stack) {
        // First, decay overcharge (1% of stored energy plus 1000 EU per tick)
        if (this.getEUVar() > this.batteryCapacity) {
            long energy = (long) (this.getEUVar() * 0.990f) - 1000;
            this.setEUVar(energy);
        }

        // Pay Tax
        long decrease = computeEnergyTax();
        this.totalEnergyLost += Math.min(decrease, this.getEUVar());
        this.setEUVar(Math.max(0, this.getEUVar() - decrease));

        long inputAverage = 0;
        long outputAverage = 0;
        // Input Power
        for (MTEHatch hatch : validMTEList(this.mEnergyHatches)) {
            inputAverage += drawEnergyFromHatch(hatch);
        }
        for (MTEHatch hatch : validMTEList(this.mExoticEnergyHatches)) {
            inputAverage += drawEnergyFromHatch(hatch);
        }

        // Output Power
        for (MTEHatch hatch : validMTEList(this.mDynamoHatches)) {
            outputAverage += addEnergyToHatch(hatch);
        }
        for (MTEHatch hatch : validMTEList(this.mExoticDynamoHatches)) {
            outputAverage += addEnergyToHatch(hatch);
        }
        // reset progress time
        mProgresstime = 0;

        this.averageEuAdded.sample(inputAverage);
        this.averageEuConsumed.sample(outputAverage);

        return true;
    }

    @Override
    public boolean drainEnergyInput(long aEU) {
        // Not applicable to this machine
        return true;
    }

    @Override
    public boolean addEnergyOutput(long aEU) {
        // Not applicable to this machine
        return true;
    }

    @Override
    public long maxEUStore() {
        return batteryCapacity;
    }

    @Override
    public long getMinimumStoredEU() {
        return 0;
    }

    @Override
    public long getMaxInputVoltage() {
        return 32768;
    }

    @Override
    public boolean isEnetInput() {
        return !isOutputtingPower;
    }

    @Override
    public boolean isEnetOutput() {
        return isOutputtingPower;
    }

    @Override
    public boolean isInputFacing(ForgeDirection side) {
        return (side == this.getBaseMetaTileEntity()
            .getBackFacing() && !isOutputtingPower);
    }

    @Override
    public boolean isOutputFacing(ForgeDirection side) {
        return (side == this.getBaseMetaTileEntity()
            .getBackFacing() && isOutputtingPower);
    }

    @Override
    public long maxAmperesIn() {
        return 32;
    }

    @Override
    public long maxAmperesOut() {
        return 32;
    }

    @Override
    public long maxEUInput() {
        return 32768;
    }

    @Override
    public long maxEUOutput() {
        return 32768;
    }

    public final long getAverageEuAdded() {
        return this.averageEuAdded.get();
    }

    public final long getAverageEuConsumed() {
        return this.averageEuConsumed.get();
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        isOutputtingPower = !isOutputtingPower;
        if (isOutputtingPower) {
            GTUtility.sendChatTrans(aPlayer, "GT5U.chat.substation.output");
        } else {
            GTUtility.sendChatTrans(aPlayer, "GT5U.chat.substation.input");
        }
    }

    @Override
    public boolean doesBindPlayerInventory() {
        return false;
    }

    @Override
    public int getGUIWidth() {
        return 196;
    }

    @Override
    public int getGUIHeight() {
        return 191;
    }

    @Override
    public void addGregTechLogo(ModularWindow.Builder builder) {
        builder.widget(
            new DrawableWidget().setDrawable(getGUITextureSet().getGregTechLogo())
                .setSize(17, 17)
                .setPos(175, 166));
    }

    private long clientEUIn, clientEUOut, clientEULoss, clientEUStored;
    private float clientProgress;

    protected static final NumberFormatMUI numberFormat = new NumberFormatMUI();

    @Override
    protected boolean useMui2() {
        return false;
    }

    @Override
    public void addUIWidgets(ModularWindow.Builder builder, UIBuildContext buildContext) {
        builder.widget(
            new DrawableWidget().setDrawable(GTUITextures.PICTURE_SCREEN_BLACK)
                .setPos(4, 4)
                .setSize(149, 149))
            .widget(new SlotWidget(inventoryHandler, 0).setPos(154, 4))
            .widget(
                new SlotWidget(inventoryHandler, 1).setAccess(true, false)
                    .setPos(154, 22))
            .widget(
                SlotGroup.ofItemHandler(new PlayerMainInvWrapper(buildContext.getPlayer().inventory), 9)
                    .endAtSlot(8)
                    .build()
                    .setPos(7, 166))
            .widget(
                TextWidget
                    .dynamicString(
                        () -> getErrorDisplayID() == 0
                            ? getBaseMetaTileEntity().isActive()
                                ? StatCollector.translateToLocal("gtpp.gui.text.power_sub_station.running_perfectly")
                                : StatCollector.translateToLocal("gtpp.gui.text.power_sub_station.turn_on_with_mallet")
                            : "")
                    .setSynced(false)
                    .setTextAlignment(Alignment.CenterLeft)
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setPos(10, 8))
            .widget(
                new FakeSyncWidget.BooleanSyncer(
                    () -> getBaseMetaTileEntity().isActive(),
                    val -> getBaseMetaTileEntity().setActive(val)))
            .widget(new FakeSyncWidget.IntegerSyncer(this::getErrorDisplayID, this::setErrorDisplayID))
            .widget(
                new TextWidget(StatCollector.translateToLocal("gtpp.gui.text.in"))
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setPos(178, 10))
            .widget(
                new TextWidget(StatCollector.translateToLocal("gtpp.gui.text.out"))
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setPos(176, 28))
            .widget(new FakeSyncWidget.LongSyncer(this::getAverageEuAdded, val -> clientEUIn = val))
            .widget(
                new TextWidget()
                    .setStringSupplier(
                        () -> StatCollector.translateToLocalFormatted(
                            "gtpp.gui.text.power_sub_station.avg_in",
                            numberFormat.format(clientEUIn)))
                    .setTextAlignment(Alignment.CenterLeft)
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setPos(10, 20))
            .widget(new FakeSyncWidget.LongSyncer(this::getAverageEuConsumed, val -> clientEUOut = val))
            .widget(
                new TextWidget()
                    .setStringSupplier(
                        () -> StatCollector.translateToLocalFormatted(
                            "gtpp.gui.text.power_sub_station.avg_out",
                            numberFormat.format(clientEUOut)))
                    .setTextAlignment(Alignment.CenterLeft)
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setPos(10, 30))
            .widget(new FakeSyncWidget.LongSyncer(this::computeEnergyTax, val -> clientEULoss = val))
            .widget(
                new TextWidget()
                    .setStringSupplier(
                        () -> StatCollector.translateToLocalFormatted(
                            "gtpp.gui.text.power_sub_station.power_loss",
                            numberFormat.format(clientEULoss)))
                    .setTextAlignment(Alignment.CenterLeft)
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setPos(10, 40))
            .widget(
                new DrawableWidget().setDrawable(GTPPUITextures.PICTURE_ENERGY_FRAME)
                    .setPos(4, 155)
                    .setSize(149, 7))
            .widget(new FakeSyncWidget.FloatSyncer(this::getProgress, val -> clientProgress = val))
            .widget(
                new ProgressBar().setProgress(this::getProgress)
                    .setTexture(GTPPUITextures.PROGRESSBAR_PSS_ENERGY, 147)
                    .setDirection(ProgressBar.Direction.RIGHT)
                    .setPos(5, 156)
                    .setSize(147, 5))
            .widget(
                new TextWidget(StatCollector.translateToLocal("gtpp.gui.text.power_sub_station.stored"))
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setTextAlignment(Alignment.CenterLeft)
                    .setPos(10, 132))
            .widget(
                new FakeSyncWidget.LongSyncer(() -> getBaseMetaTileEntity().getStoredEU(), val -> clientEUStored = val))
            .widget(new TextWidget().setTextSupplier(() -> {
                int colorScale = (int) (clientProgress * 100 * 2.55);
                return new Text(numberFormat.format(clientEUStored) + " EU")
                    .color(Utils.rgbtoHexValue((255 - colorScale), colorScale, 0));
            })
                .setTextAlignment(Alignment.CenterLeft)
                .setPos(10, 142))
            .widget(
                new TextWidget().setStringSupplier(() -> numberFormat.format(clientProgress * 100) + "%")
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setPos(70, 155));
    }

    private float getProgress() {
        return (float) getBaseMetaTileEntity().getStoredEU() / getBaseMetaTileEntity().getEUCapacity();
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }
}
