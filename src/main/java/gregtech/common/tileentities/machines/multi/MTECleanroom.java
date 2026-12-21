package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static gregtech.GTLoggers.GT_FML_LOGGER;
import static gregtech.api.enums.GTValues.debugCleanroom;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.Textures.BlockIcons.BLOCK_PLASCRETE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_TOP_CLEANROOM;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_TOP_CLEANROOM_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_TOP_CLEANROOM_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_TOP_CLEANROOM_GLOW;
import static gregtech.api.util.GlassTier.getGlassBlockTier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nonnull;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.capability.Capabilities;
import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement.PlaceResult;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ICleanroom;
import gregtech.api.interfaces.ICleanroomReceiver;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicHull;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchMaintenance;
import gregtech.api.metatileentity.implementations.MTETooltipMultiBlockBase;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.ErrorType;
import gregtech.api.structure.error.PositionedStructureError;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.config.MachineStats;
import gregtech.common.gui.modularui.multiblock.MTECleanRoomGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import ic2.core.block.BlockIC2Door;

@IMetaTileEntity.SkipGenerateDescription
public class MTECleanroom extends MTETooltipMultiBlockBase
    implements ISurvivalConstructable, ICleanroom, ICasingTextureProvider {

    public static final int STARTUP_EU = 40;
    public static final int IDLE_EU = 4;
    public static final int LV_AMPERAGE = 2;
    public static final float MAINTENANCE_PENALTY_PERCENT = 10.0f;
    private static final int MIN_TIER = VoltageIndex.LV;
    private static final int MIN_TIER_FOR_OC = VoltageIndex.HV;

    /**
     * Maximum width (horizontal size) of the cleanroom. Includes walls.
     */
    public static final int MAX_WIDTH = 15;

    /**
     * Maximum height of the cleanroom. Includes floor and ceiling.
     */
    public static final int MAX_HEIGHT = 15;

    private static final int MIN_WIDTH = 3;
    private static final int MIN_HEIGHT = 4;
    private static final IStructureDefinition<MTECleanroom> STRUCTURE_DEFINITION = StructureDefinition
        .<MTECleanroom>builder()
        .addChannel(GTStructureChannels.STRUCTURE_WIDTH.get(), MIN_WIDTH, MAX_WIDTH)
        .addChannel(GTStructureChannels.STRUCTURE_HEIGHT.get(), MIN_HEIGHT, MAX_HEIGHT)
        .addChannel(GTStructureChannels.STRUCTURE_LENGTH.get(), MIN_WIDTH, MAX_WIDTH)
        .build();

    /**
     * List of other blocks allowed in the cleanroom. Format of entries is either just the block's unlocalized name, or
     * <unlocalized name>:<meta>. The former matches all blocks of that name regardless of meta value. Read from config
     * file.
     */
    public static final HashSet<String> ALLOWED_BLOCKS = new HashSet<>();

    // Plascrete blocks.
    protected static Block CASING_BLOCK;
    protected static final int CASING_META = 2;
    // To color hatches.
    protected static final int CASING_INDEX = 210;
    // Filter casings.
    protected static Block FILTER_BLOCK;
    protected static final int FILTER_META = 11;
    // Minimum valid tier of glass. All glasses of at least this tier are always allowed;
    // lower tier glasses can be added separately in ALLOWED_BLOCKS.
    protected static final int MIN_GLASS_TIER = 4; // EV

    private final Set<ICleanroomReceiver> cleanroomReceivers = new HashSet<>();
    private int mHeight = -1;

    // Definition just to include channels, no shapes
    private static final IStructureDefinition<MTECleanroom> STRUCTURE_DEFINITION = StructureDefinition
        .<MTECleanroom>builder()
        .addChannel(GTStructureChannels.STRUCTURE_WIDTH.get(), 3, MAX_WIDTH)
        .addChannel(GTStructureChannels.STRUCTURE_LENGTH.get(), 3, MAX_WIDTH)
        .addChannel(GTStructureChannels.STRUCTURE_HEIGHT.get(), 4, MAX_HEIGHT)
        .build();

    public MTECleanroom(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTECleanroom(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTECleanroom> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTECleanroom(mName);
    }

    @Override
    public int getCleanness() {
        return mEfficiency;
    }

    @Override
    public boolean isValidCleanroom() {
        return isValid() && mMachine;
    }

    @Override
    public void pollute() {
        mEfficiency = 0;
        mWrench = false;
        mScrewdriver = false;
        mSoftMallet = false;
        mHardHammer = false;
        mSolderingTool = false;
        mCrowbar = false;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.cleanroom"))
            .addMarkdown(
                new ResourceLocation("gregtech", "cleanroom"),
                ImmutableMap.<String, Object>builder()
                    .put("startup_eu", STARTUP_EU)
                    .put("idle_eu", IDLE_EU)
                    .put("min_tier_amperage", LV_AMPERAGE)
                    .put("maint_penalty", MAINTENANCE_PENALTY_PERCENT)
                    .put("min_tier", MIN_TIER)
                    .put("min_tier_for_oc", MIN_TIER_FOR_OC)
                    .build())
            .beginVariableStructureBlock(MIN_WIDTH, MAX_WIDTH, MIN_HEIGHT, MAX_HEIGHT, MIN_WIDTH, MAX_WIDTH, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.top_center"))
            .addCasing(MachineStats.cleanroom.minCasingCount + "-1007", ItemList.Block_Plascrete.get(1).getDisplayName(), false)
            .addCasing("0-168", Casings.FilterMachineCasing.getLocalizedName(), false)
            .addEnergyHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_plascrete_block"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_plascrete_block"), 1)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.cleanroom_even_size_controller"))
            .addStructureFooter(StatCollector.translateToLocalFormatted("gt.mbtt.structure.cleanroom_replacement", MachineStats.cleanroom.maxReplacementPercentage))
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.cleanroom_glass"))
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.cleanroom_hulls"))
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.cleanroom_doors"))
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.cleanroom_elevators"))
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.cleanroom_config"))
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.cleanroom_wireless"))
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.STRUCTURE_WIDTH)
            .addSubChannel(GTStructureChannels.STRUCTURE_HEIGHT)
            .addSubChannel(GTStructureChannels.STRUCTURE_LENGTH)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public String[] getStructureDescription(ItemStack itemStack) {
        return new String[] { StatCollector.translateToLocal("gt.mbtt.structure.cleanroom_rectangular_base") };
    }

    @Nonnull
    @Override
    public CheckRecipeResult checkProcessing() {
        mEfficiencyIncrease = 100;
        final long inputVoltage = getMaxInputVoltage();

        // only allow LV+ energy hatches
        if (inputVoltage < TierEU.LV) {
            return CheckRecipeResultRegistry.insufficientPower(STARTUP_EU);
        }

        // use the standard overclock mechanism to determine duration and estimate a maximum consumption
        // if the cleanroom is powered by an LV energy hatch, it will actually accept 2A instead of just 1A.
        int amperage = inputVoltage == TierEU.LV ? LV_AMPERAGE : 1;
        OverclockCalculator calculator = new OverclockCalculator().setRecipeEUt(STARTUP_EU)
            .setEUt(inputVoltage * amperage)
            .setDuration(45 * Math.max(1, mHeight - 1))
            .calculate();
        mEUt = (int) calculator.getConsumption();
        mMaxProgresstime = calculator.getDuration();
        // negate it to trigger the special energy consumption function. divide by 10 to get the actual final
        // consumption.
        mEUt /= -10;
        return SimpleCheckRecipeResult.ofSuccess("cleanroom_running");
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return (facing.flag & (ForgeDirection.UP.flag | ForgeDirection.DOWN.flag)) == 0;
    }

    /*
     * Structure check
     */

    // Extent in all directions. Specifically the offset from the controller to each wall.
    // Min values will always be negative, Max values positive.
    protected int dxMin = 0, dxMax = 0, dzMin = 0, dzMax = 0, dyMin = 0;
    // Total number of plascrete blocks in the structure.
    protected int casingCount;
    // Total number of other blocks in the structure. Does NOT count filter casings or the controller.
    protected int otherCount;
    // Whether the cleanroom contains a door that is "open", efficiency is constantly reduced.
    protected boolean isDoorOpen;

    private enum CleanroomBlockType {
        CASING, // Plascrete block.
        FILTER, // Filter casing.
        GLASS, // Any EV+ tiered glass.
        OTHER, // Another allowed replacement block.
        DOOR, // Reinforced door (IC2).
        HATCH_ENERGY, // Energy hatch.
        HATCH_MAINTENANCE, // Maintenance hatch.
        HATCH_DIODE, // Diode or machine hull.
        INVALID // Invalid block.
    }

    // Specify which blocks are allowed where. This skips checks for other blocks.
    private static final int MASK_CASING = 1;
    private static final int MASK_FILTER = 1 << 1;
    private static final int MASK_GLASS = 1 << 2;
    private static final int MASK_OTHER = 1 << 3;
    private static final int MASK_DOOR = 1 << 4;
    private static final int MASK_HATCH = 1 << 5;

    // Ceiling blocks NOT including edges.
    private static final int MASK_CEILING_INTERNAL = MASK_FILTER;
    // Edges of the ceiling layer. Includes corners of the top layer.
    private static final int MASK_CEILING_EDGE = MASK_CASING | MASK_GLASS | MASK_OTHER | MASK_HATCH;
    // Blocks in the wall, not including vertical edges.
    private static final int MASK_WALL_INTERNAL = MASK_CASING | MASK_GLASS | MASK_OTHER | MASK_DOOR | MASK_HATCH;
    // Vertical edges of walls, not including any corners.
    private static final int MASK_WALL_EDGE = MASK_CASING | MASK_GLASS | MASK_OTHER | MASK_HATCH;
    // Floor, not including edges or corners.
    private static final int MASK_FLOOR_INTERNAL = MASK_CASING | MASK_GLASS | MASK_OTHER | MASK_HATCH;
    // Bottom horizontal edges and corners.
    private static final int MASK_FLOOR_EDGE = MASK_CASING | MASK_GLASS | MASK_OTHER | MASK_HATCH;

    /**
     * Determines the type of the block at a specified offset from the controller. Only types specified by allowedMask
     * are checked, for efficiency. If a block is not one of the allowed types, CleanroomBlockType.INVALID is returned.
     */
    private CleanroomBlockType getBlockType(IGregTechTileEntity aBaseMetaTileEntity, int dx, int dy, int dz,
        int allowedMask) {
        Block block = aBaseMetaTileEntity.getBlockOffset(dx, dy, dz);
        int meta = aBaseMetaTileEntity.getMetaIDOffset(dx, dy, dz);

        if ((allowedMask & MASK_CASING) != 0 && block == CASING_BLOCK && meta == CASING_META)
            return CleanroomBlockType.CASING;

        if ((allowedMask & MASK_FILTER) != 0 && block == FILTER_BLOCK && meta == FILTER_META)
            return CleanroomBlockType.FILTER;

        if ((allowedMask & MASK_GLASS) != 0) {
            Integer glassTier = getGlassBlockTier(block, meta);
            if (glassTier != null && glassTier >= MIN_GLASS_TIER) {
                return CleanroomBlockType.GLASS;
            }
        }

        if ((allowedMask & MASK_OTHER) != 0 && (ALLOWED_BLOCKS.contains(block.getUnlocalizedName())
            || ALLOWED_BLOCKS.contains(block.getUnlocalizedName() + ":" + meta))) return CleanroomBlockType.OTHER;

        if ((allowedMask & MASK_DOOR) != 0
            // This allows doors on the edges, although their open/closed status will not be calculated correctly.
            // The intent is that the wall check calling this method will not allow doors on edges.
            && block instanceof BlockIC2Door) {

            if (!isDoorOpen) { // No need to check again if there is already an open door somewhere else.
                int doorOrientation = getDoorOrientation(aBaseMetaTileEntity, dx, dy, dz);
                if (doorOrientation < 0) {
                    // Somehow an invalid door block.
                    if (debugCleanroom)
                        GT_FML_LOGGER.debug("Cleanroom: Invalid block at offset ({}, {}, {}).", dx, dy, dz);
                    return CleanroomBlockType.INVALID;
                }
                if (doorOrientation % 2 == 0) {
                    // Door on the W or E side (aligned with Z axis).
                    if (dx != dxMin && dx != dxMax)
                        // Door is in the N or S wall, definitely open.
                        isDoorOpen = true;
                    // Otherwise check adjacent blocks for other doors.
                    else if (dz > dzMin
                        && aBaseMetaTileEntity.getBlockOffset(dx, dy, dz - 1) instanceof BlockIC2Door
                        && doorOrientation != getDoorOrientation(aBaseMetaTileEntity, dx, dy, dz - 1))
                        isDoorOpen = true;
                    else if (dz < dzMax
                        && aBaseMetaTileEntity.getBlockOffset(dx, dy, dz + 1) instanceof BlockIC2Door
                        && doorOrientation != getDoorOrientation(aBaseMetaTileEntity, dx, dy, dz + 1))
                        isDoorOpen = true;
                } else {
                    // Door on the N or S side (aligned with X axis).
                    if (dz != dzMin && dz != dzMax)
                        // Door is in the N or S wall, definitely open.
                        isDoorOpen = true;
                    // Check adjacent blocks for other doors.
                    else if (dx > dxMin
                        && aBaseMetaTileEntity.getBlockOffset(dx - 1, dy, dz) instanceof BlockIC2Door
                        && doorOrientation != getDoorOrientation(aBaseMetaTileEntity, dx - 1, dy, dz))
                        isDoorOpen = true;
                    else if (dx < dxMax
                        && aBaseMetaTileEntity.getBlockOffset(dx + 1, dy, dz) instanceof BlockIC2Door
                        && doorOrientation != getDoorOrientation(aBaseMetaTileEntity, dx + 1, dy, dz))
                        isDoorOpen = true;
                }

                if (debugCleanroom && isDoorOpen) {
                    GT_FML_LOGGER.debug("Cleanroom: Open door at offset ({}, {}, {}).", dx, dy, dz);
                }
            }
            return CleanroomBlockType.DOOR;
        }

        if ((allowedMask & MASK_HATCH) != 0) {
            IGregTechTileEntity te = aBaseMetaTileEntity.getIGregTechTileEntityOffset(dx, dy, dz);
            if (te != null) {
                IMetaTileEntity mte = te.getMetaTileEntity();
                return switch (mte) {
                    case MTEHatchMaintenance mteHatchMaintenance -> CleanroomBlockType.HATCH_MAINTENANCE;
                    case MTEHatchEnergy mteHatchEnergy -> CleanroomBlockType.HATCH_ENERGY;
                    // Both hulls and diodes are instanceof MTEBasicHull.
                    case MTEBasicHull mteBasicHull -> CleanroomBlockType.HATCH_DIODE;
                    case null, default -> CleanroomBlockType.INVALID;
                };
            }
        }

        return CleanroomBlockType.INVALID;
    }

    /**
     * Add a block to the cleanroom which is at the specified offset. This properly increases the count of
     * casings/non-casings, and if the block is a hatch, also adds it to the appropriate list.
     *
     * @param allowedMask specifies which types of blocks should be allowed at this position. Any other type of block is
     *                    considered invalid.
     * @return True on success (block was correctly added), false on failure (invalid block type).
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    protected boolean addStructureBlock(IGregTechTileEntity aBaseMetaTileEntity, int dx, int dy, int dz,
        int allowedMask, List<StructureError> errors) {
        switch (getBlockType(aBaseMetaTileEntity, dx, dy, dz, allowedMask)) {
            case CASING:
                ++casingCount;
                return true;

            case FILTER:
                return true;

            case GLASS:
            case OTHER:
            case DOOR:
            case HATCH_DIODE:
                ++otherCount;
                return true;

            case HATCH_ENERGY:
                addEnergyInputToMachineList(aBaseMetaTileEntity.getIGregTechTileEntityOffset(dx, dy, dz), CASING_INDEX);
                ++otherCount;
                return true;

            case HATCH_MAINTENANCE:
                addMaintenanceToMachineList(aBaseMetaTileEntity.getIGregTechTileEntityOffset(dx, dy, dz), CASING_INDEX);
                ++otherCount;
                return true;

            case INVALID:
                if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Invalid block at offset ({}, {}, {}).", dx, dy, dz);
                errors.add(
                    new PositionedStructureError(
                        aBaseMetaTileEntity.getXCoord() + dx,
                        aBaseMetaTileEntity.getYCoord() + dy,
                        aBaseMetaTileEntity.getZCoord() + dz));
                return false;

            default:
                throw new IllegalArgumentException(
                    "Cleanroom error: unknown block type at offset (" + dx + ", " + dy + ", " + dz + ").");
        }
    }

    /**
     * Find the horizontal size of the cleanroom. Populates values dxMin, dxMax, dzMin, and dzMax.
     *
     * @return True on success, false on failure (which means an invalid structure).
     */
    protected boolean checkSize(IGregTechTileEntity aBaseMetaTileEntity) {
        // Footprint must be a rectangle. If the width is odd, the controller must be in the middle.
        // If the width is even, controller must be one of the two middle blocks.

        // X direction

        for (dxMin = -1; dxMin >= -MAX_WIDTH / 2; --dxMin) {
            if (getBlockType(aBaseMetaTileEntity, dxMin, 0, 0, MASK_CEILING_INTERNAL) == CleanroomBlockType.INVALID) {
                break;
            }
        }
        if (dxMin < -MAX_WIDTH / 2) {
            if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Too large (x-axis).");
            return false;
        }

        for (dxMax = 1; dxMax <= MAX_WIDTH / 2; ++dxMax) {
            if (getBlockType(aBaseMetaTileEntity, dxMax, 0, 0, MASK_CEILING_INTERNAL) == CleanroomBlockType.INVALID) {
                break;
            }
        }
        if (dxMax > MAX_WIDTH / 2) {
            if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Too large (x-axis).");
            return false;
        }

        if (Math.abs(dxMin + dxMax) > 1) {
            if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Controller not centered (x-axis).");
            return false;
        }

        // Z direction

        for (dzMin = -1; dzMin >= -MAX_WIDTH / 2; --dzMin) {
            if (getBlockType(aBaseMetaTileEntity, 0, 0, dzMin, MASK_CEILING_INTERNAL) == CleanroomBlockType.INVALID) {
                break;
            }
        }
        if (dzMin < -MAX_WIDTH / 2) {
            if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Too large (z-axis).");
            return false;
        }

        for (dzMax = 1; dzMax <= MAX_WIDTH / 2; ++dzMax) {
            if (getBlockType(aBaseMetaTileEntity, 0, 0, dzMax, MASK_CEILING_INTERNAL) == CleanroomBlockType.INVALID) {
                break;
            }
        }
        if (dzMax > MAX_WIDTH / 2) {
            if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Too large (z-axis).");
            return false;
        }

        if (Math.abs(dzMin + dzMax) > 1) {
            if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Controller not centered (z-axis).");
            return false;
        }

        if (debugCleanroom) GT_FML_LOGGER
            .debug("Cleanroom: dxMin = {}, dxMax = {}, dzMin = {}, dzMax = {}.", dxMin, dxMax, dzMin, dzMax);
        return true;
    }

    /**
     * Checks whether the ceiling layer of the cleanroom is complete. Assumes that
     * {@link #checkSize(IGregTechTileEntity)} has already been run.
     *
     * @return True on success, false on failure.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    protected boolean checkCeiling(IGregTechTileEntity aBaseMetaTileEntity, List<StructureError> errors) {
        // Edges must be plascrete, everything else must be filters (except for the controller).
        for (int dx = dxMin; dx <= dxMax; ++dx) {
            for (int dz = dzMin; dz <= dzMax; ++dz) {
                if (dx == 0 && dz == 0) {
                    // Controller.
                } else if (dx == dxMin || dx == dxMax || dz == dzMin || dz == dzMax) {
                    // Edge.
                    if (!addStructureBlock(aBaseMetaTileEntity, dx, 0, dz, MASK_CEILING_EDGE, errors)) return false;
                } else {
                    // Internal block.
                    if (!addStructureBlock(aBaseMetaTileEntity, dx, 0, dz, MASK_CEILING_INTERNAL, errors)) return false;
                }
            }
        }

        return true;
    }

    /**
     * Checks the floor of the cleanroom. Note that if this fails, it is not necessarily because the structure is
     * invalid, maybe the floor just isn't where we thought it was, and we're looking at a wall.
     *
     * @param dy Vertical offset of the floor from the controller.
     * @return True on success, false on failure.
     */
    protected boolean checkFloor(IGregTechTileEntity aBaseMetaTileEntity, int dy) {
        // Save maintenance and energy hatches, if the check fails, we don't want to add them.

        // We always add all hatches, even if we find more than one. This allows for better error reporting: if there
        // are two energy hatches in the floor layer, we add both, and report the floor as complete. This way, the
        // structure check fails due to multiple hatches, and not due to missing floor.
        int addedCasings = 0;
        int addedOther = 0;
        ArrayList<IGregTechTileEntity> energy = new ArrayList<>();
        ArrayList<IGregTechTileEntity> maintenance = new ArrayList<>();

        for (int dx = dxMin + 1; dx <= dxMax - 1; ++dx) {
            for (int dz = dzMin + 1; dz <= dzMax - 1; ++dz) {
                switch (getBlockType(aBaseMetaTileEntity, dx, dy, dz, MASK_FLOOR_INTERNAL)) {
                    case CASING:
                        ++addedCasings;
                        break;

                    case GLASS:
                    case OTHER:
                    case HATCH_DIODE:
                    case FILTER:
                    case DOOR: // Filters and doors should not be valid in the floor, but are included for completeness.
                        ++addedOther;
                        break;

                    case HATCH_ENERGY:
                        energy.add(aBaseMetaTileEntity.getIGregTechTileEntityOffset(dx, dy, dz));
                        ++addedOther;
                        break;

                    case HATCH_MAINTENANCE:
                        maintenance.add(aBaseMetaTileEntity.getIGregTechTileEntityOffset(dx, dy, dz));
                        ++addedOther;
                        break;

                    case INVALID:
                        // Do not log an error, we might not be at the correct floor level yet.
                        return false;

                    default:
                        throw new IllegalArgumentException(
                            "Cleanroom error: unknown block type at offset (" + dx + ", " + dy + ", " + dz + ").");
                }
            }
        }

        // If we get here, the entire floor is valid. Add hatches to the machine.
        casingCount += addedCasings;
        otherCount += addedOther;
        for (var te : energy) addEnergyInputToMachineList(te, CASING_INDEX);
        for (var te : maintenance) addMaintenanceToMachineList(te, CASING_INDEX);
        return true;
    }

    /**
     * Checks the walls of the cleanroom at a specified vertical offset.
     *
     * @param dy Vertical offset of the floor from the controller.
     * @return True on success, false on failure.
     */
    protected boolean checkWall(IGregTechTileEntity aBaseMetaTileEntity, int dy, List<StructureError> errors) {
        for (int dx = dxMin + 1; dx <= dxMax - 1; ++dx) {
            if (!addStructureBlock(aBaseMetaTileEntity, dx, dy, dzMin, MASK_WALL_INTERNAL, errors)) return false;
            if (!addStructureBlock(aBaseMetaTileEntity, dx, dy, dzMax, MASK_WALL_INTERNAL, errors)) return false;
        }
        for (int dz = dzMin + 1; dz <= dzMax - 1; ++dz) {
            if (!addStructureBlock(aBaseMetaTileEntity, dxMin, dy, dz, MASK_WALL_INTERNAL, errors)) return false;
            if (!addStructureBlock(aBaseMetaTileEntity, dxMax, dy, dz, MASK_WALL_INTERNAL, errors)) return false;
        }

        if (!addStructureBlock(aBaseMetaTileEntity, dxMin, dy, dzMin, MASK_WALL_EDGE, errors)) return false;
        if (!addStructureBlock(aBaseMetaTileEntity, dxMin, dy, dzMax, MASK_WALL_EDGE, errors)) return false;
        if (!addStructureBlock(aBaseMetaTileEntity, dxMax, dy, dzMin, MASK_WALL_EDGE, errors)) return false;
        return addStructureBlock(aBaseMetaTileEntity, dxMax, dy, dzMax, MASK_WALL_EDGE, errors);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        mUpdate = 100;
        cleanroomReceivers.forEach(r -> r.setCleanroom(null));
        cleanroomReceivers.clear();

        casingCount = 0;
        otherCount = 0;
        isDoorOpen = false;

        if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Starting structure check.");

        // Optimization: a vast majority of the time, the size of the CR won't change. Try checking it using the old
        // size, and only if that fails, try to find a new size.
        if (dyMin == 0 || !checkCeiling(aBaseMetaTileEntity, errors)) {
            errors.clear();
            if (!checkSize(aBaseMetaTileEntity)) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.cleanroom_size"));
                return;
            }
            if (!checkCeiling(aBaseMetaTileEntity, errors)) return;
        }

        // Check downward until we find a valid floor.
        // We check specifically internal blocks for a valid floor. This means that in most cases this check
        // immediately falls through, as the first block we check is already invalid (e.g., air or machine).
        for (dyMin = -1; dyMin >= -(MAX_HEIGHT - 1); --dyMin) {
            if (dyMin <= 1 - MIN_HEIGHT && checkFloor(aBaseMetaTileEntity, dyMin)) {
                // Found a valid floor. Add its edges and finish.
                for (int dx = dxMin; dx <= dxMax; ++dx) {
                    if (!addStructureBlock(aBaseMetaTileEntity, dx, dyMin, dzMin, MASK_FLOOR_EDGE, errors)) return;
                    if (!addStructureBlock(aBaseMetaTileEntity, dx, dyMin, dzMax, MASK_FLOOR_EDGE, errors)) return;
                }
                for (int dz = dzMin + 1; dz <= dzMax - 1; ++dz) {
                    if (!addStructureBlock(aBaseMetaTileEntity, dxMin, dyMin, dz, MASK_FLOOR_EDGE, errors)) return;
                    if (!addStructureBlock(aBaseMetaTileEntity, dxMax, dyMin, dz, MASK_FLOOR_EDGE, errors)) return;
                }
                break;
            } else {
                // Not floor yet, check for a wall.
                if (!checkWall(aBaseMetaTileEntity, dyMin, errors)) return;
            }
        }
        if (dyMin < -(MAX_HEIGHT - 1)) {
            if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Too tall.");
            errors.add(StructureErrorRegistry.TOO_TALL);
            return;
        }
        mHeight = -dyMin + 1;

        if (debugCleanroom) GT_FML_LOGGER
            .debug("Cleanroom: Structure complete. Found {} casings, {} other blocks.", casingCount, otherCount);

        // Validate structure.
        if (this.mEnergyHatches.size() != 1) {
            errors.add(StructureErrors.hatchCount(ErrorType.NOT_MATCH, Energy, this.mEnergyHatches.size(), 1));
        }

        if (this.mMaintenanceHatches.size() != 1) {
            errors
                .add(StructureErrors.hatchCount(ErrorType.NOT_MATCH, Maintenance, this.mMaintenanceHatches.size(), 1));
        }

        if (casingCount < MachineStats.cleanroom.minCasingCount) {
            if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Not enough plascrete blocks.");
            errors.add(StructureErrors.missingCasings(casingCount, MachineStats.cleanroom.minCasingCount));
        } else if ((otherCount * 100) / (casingCount + otherCount) > MachineStats.cleanroom.maxReplacementPercentage) {
            if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Too many non-plascrete blocks.");
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.cleanroom_plascrete"));
        }

        if (!errors.isEmpty()) return;

        if (isDoorOpen) {
            this.mEfficiency = Math.max(0, this.mEfficiency - 200);
        }

        for (final ForgeDirection tSide : ForgeDirection.VALID_DIRECTIONS) {
            final byte t = (byte) Math.max(1, (byte) (15 / (10000f / this.mEfficiency)));
            aBaseMetaTileEntity.setInternalOutputRedstoneSignal(tSide, t);
        }

        // Re-add machines inside the cleanroom.

        for (int dy = dyMin + 1; dy < 0; ++dy) {
            for (int dx = dxMin + 1; dx <= dxMax - 1; ++dx) {
                for (int dz = dzMin + 1; dz <= dzMax - 1; dz++) {
                    TileEntity te = aBaseMetaTileEntity.getTileEntityOffset(dx, dy, dz);
                    ICleanroomReceiver receiver = Capabilities.getCapability(te, ICleanroomReceiver.class);
                    if (receiver != null) {
                        receiver.setCleanroom(this);
                        cleanroomReceivers.add(receiver);
                    }
                }
            }
        }

        if (debugCleanroom) GT_FML_LOGGER.debug("Cleanroom: Check successful.");

    }

    @Override
    public boolean allowGeneralRedstoneOutput() {
        return true;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side == ForgeDirection.DOWN ? ForgeDirection.UP : side,
            ForgeDirection.UP,
            aActive,
            OVERLAY_TOP_CLEANROOM,
            OVERLAY_TOP_CLEANROOM_GLOW,
            OVERLAY_TOP_CLEANROOM_ACTIVE,
            OVERLAY_TOP_CLEANROOM_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return TextureFactory.of(BLOCK_PLASCRETE);
    }

    // Lazy because CASING_BLOCK / FILTER_BLOCK are only assigned in onConfigLoad().
    private static final IStructureElement<MTECleanroom> CASING_ELEMENT = lazy(t -> ofBlock(CASING_BLOCK, CASING_META));
    private static final IStructureElement<MTECleanroom> FILTER_ELEMENT = lazy(t -> ofBlock(FILTER_BLOCK, FILTER_META));

    /**
     * Offsets from the controller to each wall for the given hologram channel values.
     * Width runs along X, length along Z, height is total height (floor + ceiling included).
     * For even sizes the controller sits on the lower of the two middle blocks, which the
     * structure check accepts (|min + max| <= 1).
     */
    private record BuildBounds(int xMin, int xMax, int zMin, int zMax, int yMin) {

        static BuildBounds of(ItemStack holoStack) {
            int width = GTStructureChannels.STRUCTURE_WIDTH.getValueLimited(holoStack, 3, MAX_WIDTH);
            int length = GTStructureChannels.STRUCTURE_LENGTH.getValueLimited(holoStack, 3, MAX_WIDTH);
            int height = GTStructureChannels.STRUCTURE_HEIGHT.getValueLimited(holoStack, 4, MAX_HEIGHT);
            return new BuildBounds(
                -(width / 2),
                width - 1 - width / 2,
                -(length / 2),
                length - 1 - length / 2,
                -(height - 1));
        }
    }

    /**
     * Returns the element that belongs at the given offset, or null if nothing should be there
     * (controller or interior air).
     */
    private static IStructureElement<MTECleanroom> getElementAt(BuildBounds b, int dx, int dy, int dz) {
        if (dx == 0 && dy == 0 && dz == 0) return null; // controller

        boolean edgeXZ = dx == b.xMin() || dx == b.xMax() || dz == b.zMin() || dz == b.zMax();

        if (dy == b.yMin()) return CASING_ELEMENT; // floor
        if (dy == 0) return edgeXZ ? CASING_ELEMENT : FILTER_ELEMENT; // ceiling
        return edgeXZ ? CASING_ELEMENT : null; // walls, else interior space
    }

    @Override
    public IStructureDefinition<MTECleanroom> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack trigger, boolean hintsOnly) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        World world = base.getWorld();
        int x = base.getXCoord();
        int y = base.getYCoord();
        int z = base.getZCoord();
        buildShell(trigger, Integer.MAX_VALUE, (dx, dy, dz, mask, block, meta) -> {
            if (hintsOnly) StructureLibAPI.hintParticle(world, x + dx, y + dy, z + dz, block, meta);
            else world.setBlock(x + dx, y + dy, z + dz, block, meta, 2);
            return PlaceResult.ACCEPT;
        });
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        IGregTechTileEntity base = getBaseMetaTileEntity();
        World world = base.getWorld();
        if (elementBudget <= 0 || world.isRemote) return 0;

        return buildShell(trigger, elementBudget, (dx, dy, dz, mask, block, meta) -> {
            int x = base.getXCoord() + dx;
            int y = base.getYCoord() + dy;
            int z = base.getZCoord() + dz;
            if (!world.blockExists(x, y, z)) return PlaceResult.STOP;
            // Door validation during machine checks updates the running room's open-door state.
            if (getBlockType(base, dx, dy, dz, mask & ~MASK_DOOR) != CleanroomBlockType.INVALID)
                return PlaceResult.SKIP;
            if ((mask & MASK_DOOR) != 0 && base.getBlockOffset(dx, dy, dz) instanceof BlockIC2Door
                && getDoorOrientation(base, dx, dy, dz) >= 0) return PlaceResult.SKIP;

            PlaceResult result = StructureUtility.survivalPlaceBlock(
                block,
                meta,
                world,
                x,
                y,
                z,
                env.getSource(),
                env.getActor(),
                env.getActor()::addChatComponentMessage);
            if (result == PlaceResult.REJECT) StructureLibAPI.markHintParticleError(env.getActor(), world, x, y, z);
            return result;
        });
    }

    @FunctionalInterface
    private interface ShellPlacement {

        PlaceResult place(int dx, int dy, int dz, int mask, Block block, int meta);
    }

    private static int buildShell(ItemStack trigger, int budget, ShellPlacement placement) {
        int defaultSize = 2 * Math.max(1, Math.min(trigger.stackSize, MAX_WIDTH / 2)) + 1;
        int width = GTStructureChannels.STRUCTURE_WIDTH.hasValue(trigger)
            ? GTStructureChannels.STRUCTURE_WIDTH.getValueLimited(trigger, MIN_WIDTH, MAX_WIDTH)
            : defaultSize;
        int length = GTStructureChannels.STRUCTURE_LENGTH.hasValue(trigger)
            ? GTStructureChannels.STRUCTURE_LENGTH.getValueLimited(trigger, MIN_WIDTH, MAX_WIDTH)
            : defaultSize;
        int height = GTStructureChannels.STRUCTURE_HEIGHT.hasValue(trigger)
            ? GTStructureChannels.STRUCTURE_HEIGHT.getValueLimited(trigger, MIN_HEIGHT, MAX_HEIGHT)
            : Math.max(MIN_HEIGHT, defaultSize);

        int minX = -width / 2;
        int maxX = minX + width - 1;
        int minZ = -length / 2;
        int maxZ = minZ + length - 1;
        int floorY = 1 - height;
        int built = 0;
        for (int dx = minX; dx <= maxX; dx++) {
            boolean xEdge = dx == minX || dx == maxX;
            for (int dy = 0; dy >= floorY; dy--) {
                for (int dz = minZ; dz <= maxZ; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    int mask = getConstructionMask(xEdge, dz == minZ || dz == maxZ, dy, floorY);
                    if (mask == 0) continue;
                    boolean filter = mask == MASK_CEILING_INTERNAL;
                    PlaceResult result = placement.place(
                        dx,
                        dy,
                        dz,
                        mask,
                        filter ? FILTER_BLOCK : CASING_BLOCK,
                        filter ? FILTER_META : CASING_META);
                    if (result == PlaceResult.SKIP) continue;
                    if (result != PlaceResult.ACCEPT) return built;
                    if (++built >= budget) return built;
                }
            }
        }
        return built == 0 ? -1 : built;
    }

    private static int getConstructionMask(boolean xEdge, boolean zEdge, int dy, int floorY) {
        if (dy == 0) return xEdge || zEdge ? MASK_CEILING_EDGE : MASK_CEILING_INTERNAL;
        if (dy == floorY) return xEdge || zEdge ? MASK_FLOOR_EDGE : MASK_FLOOR_INTERNAL;
        if (xEdge && zEdge) return MASK_WALL_EDGE;
        return xEdge || zEdge ? MASK_WALL_INTERNAL : 0;
    }

    @Override
    public void onConfigLoad() {
        ALLOWED_BLOCKS.clear();
        Collections.addAll(ALLOWED_BLOCKS, MachineStats.cleanroom.allowedBlocks);

        CASING_BLOCK = GregTechAPI.sBlockReinforced;
        FILTER_BLOCK = GregTechAPI.sBlockCasings3;
    }

    /**
     * Doors are funny. So the meta value of the bottom part of the door determines where in the block the door is, when
     * in the "closed" (inactive) position. 0 = lower x coordinate (west). 1 = lower z coordinate (north). 2 = upper x
     * coordinate (east). 3 = upper z coordinate (south). If the door is opened, a 4 is added to this value.
     * <p>
     * The meta of the top part of the door determines which way the door opens. 8 = opens counterclockwise. 9 = opens
     * clockwise.
     * <p>
     * Therefore, to find out where in the block the door currently is, we need to know both the top and the bottom
     * part, as a door that is "closed" on the north side can "open" to either the west or east side. In both cases the
     * meta of the bottom part will be the same (5).
     * <p>
     * This method takes the coordinates of a door block (it is already assumed that this is a door), and returns the
     * direction where the door is. Return value is the same as a default closed door: 0 = west, 1 = north, 2 = east, 3
     * = north.
     */
    protected int getDoorOrientation(IGregTechTileEntity aBaseMetaTileEntity, int dx, int dy, int dz) {
        int meta = aBaseMetaTileEntity.getMetaIDOffset(dx, dy, dz);
        if (meta < 4) {
            // Closed door, easy.
            return meta;
        } else if (meta < 8) {
            // Bottom part of an open door.
            if (aBaseMetaTileEntity.getBlockOffset(dx, dy + 1, dz) instanceof BlockIC2Door) {
                return getDoorOrientation(meta, aBaseMetaTileEntity.getMetaIDOffset(dx, dy + 1, dz));
            } else {
                // Bottom part of a door without the top part? Cheater!
                return -1;
            }
        } else if (meta < 10) {
            // Top part of a door.
            if (aBaseMetaTileEntity.getBlockOffset(dx, dy - 1, dz) instanceof BlockIC2Door) {
                return getDoorOrientation(aBaseMetaTileEntity.getMetaIDOffset(dx, dy - 1, dz), meta);
            } else {
                // Top part of a door without the bottom part? Cheater!
                return -1;
            }
        } else {
            // Invalid meta value?
            return -1;
        }
    }

    protected int getDoorOrientation(int bottomMeta, int topMeta) {
        if (bottomMeta < 4) {
            // Closed door, easy.
            return bottomMeta;
        } else if (bottomMeta < 8) {
            // Open door.
            if (topMeta == 8) {
                // Opens CCW, add one.
                return (bottomMeta + 1) % 4;
            } else if (topMeta == 9) {
                // Opens CW, subtract one.
                return (bottomMeta - 1) % 4;
            }
        }
        // Invalid combination?
        return -1;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTECleanRoomGui(this);
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }
}
