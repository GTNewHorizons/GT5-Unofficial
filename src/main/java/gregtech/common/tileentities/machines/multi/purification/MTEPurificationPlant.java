package gregtech.common.tileentities.machines.multi.purification;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlockAnyMeta;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_PURIFICATION_PLANT;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_PURIFICATION_PLANT_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_PURIFICATION_PLANT_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_PURIFICATION_PLANT_GLOW;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTStructureUtility.ofAnyWater;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitBase.WATER_BOOST_BONUS_CHANCE;
import static gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitBase.WATER_BOOST_NEEDED_FLUID;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentItemName;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.DataStickDisplay;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.MTEPurificationPlantGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;

@IMetaTileEntity.SkipGenerateDescription
public class MTEPurificationPlant extends MTEExtendedPowerMultiBlockBase<MTEPurificationPlant>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final String STRUCTURE_PIECE_MAIN = "main";

    /**
     * Maximum distance in each axis between the purification plant main controller and the controller blocks of the
     * purification plant units.
     */
    public static final int MAX_UNIT_DISTANCE = 64;

    /**
     * Time in ticks for a full processing cycle to complete.
     */
    public static final int CYCLE_TIME_TICKS = 120 * SECONDS;

    public List<LinkedPurificationUnit> getLinkedUnits() {
        return linkedUnits;
    }

    /**
     * Stores all purification units linked to this controller. Normally all units in this list should be valid and
     * unique, if not then there is a bug where they are not being unlinked properly on block destruction/relinking.
     */
    private final List<LinkedPurificationUnit> linkedUnits = new ArrayList<>();

    /**
     * Debug mode is an operational mode that does not produce output or consume input, but cuts down processing time
     * for players to more easily debug their automation setups.
     */
    private boolean debugMode = false;
    private boolean needsWaterFill = false;
    public static final int CYCLE_TIME_IN_DEBUG = 30 * SECONDS;

    private static final IStructureDefinition<MTEPurificationPlant> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEPurificationPlant>builder()
        .addShape(STRUCTURE_PIECE_MAIN, PurificationPlantStructureString.STRUCTURE_STRING)
        // Superplasticizer-treated high strength concrete
        .addElement('A', ofBlock(GregTechAPI.sBlockCasings9, 3))
        // Sterile Water Plant Casing
        .addElement('B', ofBlock(GregTechAPI.sBlockCasings9, 4))
        // Reinforced Sterile Water Plant Casing
        .addElement('C', ofBlock(GregTechAPI.sBlockCasings9, 5))
        // Tinted Industrial Glass
        .addElement('D', ofBlockAnyMeta(GregTechAPI.sBlockTintedGlass, 0))
        .addElement('F', ofChain(ofAnyWater(false), isAir()))
        .addElement('G', ofFrame(Materials.Tungsten))
        // Hatch space
        .addElement(
            'H',
            ofChain(
                lazy(
                    t -> GTStructureUtility.<MTEPurificationPlant>buildHatchAdder()
                        .atLeastList(t.getAllowedHatches())
                        .hint(1)
                        .casingIndex(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings9, 4))
                        .build()),
                ofBlock(GregTechAPI.sBlockCasings9, 4)))
        .build();

    public MTEPurificationPlant(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEPurificationPlant(String aName) {
        super(aName);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 3, 6, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) {
            needsWaterFill = true;
            return -1;
        }
        return survivialBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 3, 6, 0, elementBudget, env, false, true);
    }

    @Override
    public IStructureDefinition<MTEPurificationPlant> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.purification_plant"))
            .addMarkdown(
                new ResourceLocation("gregtech", "purification/purification-plant"),
                ImmutableMap.of(
                    "distance",
                    MAX_UNIT_DISTANCE,
                    "cycle",
                    CYCLE_TIME_TICKS / SECONDS,
                    "boost_fluid",
                    WATER_BOOST_NEEDED_FLUID * 100,
                    "boost_chance",
                    WATER_BOOST_BONUS_CHANCE * 100,
                    "debug_cycle",
                    CYCLE_TIME_IN_DEBUG / SECONDS))
            .addSupportAny()
            .beginStructureBlock(7, 9, 8, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_3rd_layer"))
            .addCasing("77", Casings.ReinforcedSterileWaterPlantCasing.getLocalizedName(), false)
            .addCasing("71-72", Casings.SterileWaterPlantCasing.getLocalizedName(), false)
            .addCasing("56", Casings.SuperplasticizerTreatedHighStrengthConcrete.getLocalizedName(), false)
            .addCasing("30", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Tungsten), false)
            .addCasing(
                "6",
                StatCollector.translateToLocalFormatted(
                    "GT5U.tooltip.windmill.any_color",
                    StatCollector.translateToLocal("gt.blocktintedglass.name")),
                false)
            .addEnergyHatch("1-2", StatCollector.translateToLocal("gt.mbtt.structure.adjacent_to_controller"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.adjacent_to_controller"), 1)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("GT5U.MBTT.Structure.WaterFree"))
            .toolTipFinisher();
        return tt;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEPurificationPlant(this.mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_PURIFICATION_PLANT,
            OVERLAY_FRONT_PURIFICATION_PLANT_GLOW,
            OVERLAY_FRONT_PURIFICATION_PLANT_ACTIVE,
            OVERLAY_FRONT_PURIFICATION_PLANT_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons
            .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings9, 4));
    }

    private List<IHatchElement<? super MTEPurificationPlant>> getAllowedHatches() {
        return ImmutableList.of(Maintenance, Energy, ExoticEnergy);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        needsWaterFill = false;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 3, 6, 0, errors)) {
            needsWaterFill = GTStructureUtility.hasWaterAtStructurePosition(
                aBaseMetaTileEntity,
                getExtendedFacing(),
                PurificationPlantStructureString.STRUCTURE_STRING,
                3,
                6,
                0,
                'F');
            return;
        }

        checkHasAnyEnergy(errors);
        checkHasMaintenanceHatch(errors);
        if (!errors.isEmpty()) return;
        needsWaterFill = true;
    }

    public boolean debugModeOn() {
        return debugMode;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);

        if (aBaseMetaTileEntity.isServerSide()) {
            if (needsWaterFill && aTick % 20 == 0) {
                if (GTStructureUtility.fillStructureWithWater(
                    aBaseMetaTileEntity,
                    getExtendedFacing(),
                    PurificationPlantStructureString.STRUCTURE_STRING,
                    3,
                    6,
                    0,
                    'F')) {
                    needsWaterFill = false;
                }
            }
            // Trigger structure check of linked units, but never all in the same tick, and at most once per cycle.
            for (int i = 0; i < linkedUnits.size(); ++i) {
                if (aTick % CYCLE_TIME_TICKS == i) {
                    LinkedPurificationUnit unit = linkedUnits.get(i);
                    boolean structure = unit.metaTileEntity()
                        .checkStructure(true, aBaseMetaTileEntity);
                    // If unit was active but deformed, set as inactive
                    if (unit.isActive() && !structure) {
                        unit.setActive(false);
                        // Also remember to recalculate power usage, since otherwise the deformed unit will
                        // keep drawing power
                        this.lEUt = -calculateEffectivePowerUsage();
                    }
                }
            }
        }
    }

    @Override
    protected void runMachine(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        updateCycleProgress();
        // Calculate efficiency based on maintenance issues
        if (mMaxProgresstime > 0) {
            mEfficiency = Math.max(
                0,
                Math.min(
                    mEfficiency + mEfficiencyIncrease,
                    getMaxEfficiency(mInventory[1]) - ((getIdealStatus() - getRepairStatus()) * 1000)));
        }
    }

    private void updateCycleProgress() {
        // Since the plant does not run recipes directly, we just continuously loop the base cycle
        if (mMachine) {
            // cycle is running, so simply advance it
            if (mMaxProgresstime > 0) {
                // onRunningTick is responsible for draining power
                if (onRunningTick(mInventory[1])) {
                    markDirty();
                    mProgresstime += 1;
                    // Update progress time for active units
                    for (LinkedPurificationUnit unit : this.linkedUnits) {
                        if (unit.isActive()) {
                            MTEPurificationUnitBase<?> metaTileEntity = unit.metaTileEntity();
                            metaTileEntity.mProgresstime = mProgresstime;
                        }
                    }
                    // Cycle finished
                    if (mProgresstime >= mMaxProgresstime) {
                        this.endCycle();
                    }
                } else {
                    // Power drain failed, shut down all other units due to power loss.
                    // Note that we do not need to shut down self, as this is done in
                    // onRunningTick already
                    for (LinkedPurificationUnit unit : linkedUnits) {
                        if (unit.isActive()) {
                            unit.metaTileEntity()
                                .stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                            unit.setActive(false);
                        }
                    }
                }
            }

            // No cycle running, start a new cycle if the machine is turned on
            if (mMaxProgresstime == 0 && isAllowedToWork()) {
                this.startCycle();
            }
        }
    }

    private void startCycle() {
        mProgresstime = 0;
        // Debug mode uses shorter cycles
        if (debugMode) mMaxProgresstime = CYCLE_TIME_IN_DEBUG;
        else mMaxProgresstime = CYCLE_TIME_TICKS;
        mEfficiency = (10000 - (getIdealStatus() - getRepairStatus()) * 1000);

        // Find active units and notify them that the cycle started
        for (LinkedPurificationUnit unit : this.linkedUnits) {
            MTEPurificationUnitBase<?> metaTileEntity = unit.metaTileEntity();
            PurificationUnitStatus status = metaTileEntity.status();
            // Unit needs to be idle at first before active if it is active it will only check if running recipes.
            if (status == PurificationUnitStatus.IDLE || status == PurificationUnitStatus.ACTIVE) {
                // Perform recipe check for unit and start it if successful
                if (metaTileEntity.doPurificationRecipeCheck()) {
                    unit.setActive(true);
                    metaTileEntity.startCycle(mMaxProgresstime, mProgresstime);
                } else {
                    unit.recordRecipeFailure();
                }
            } else {
                unit.recordSkippedUnit(status);
            }
        }

        // After activating all units, calculate power usage
        lEUt = -calculateEffectivePowerUsage();
    }

    private void endCycle() {
        mMaxProgresstime = 0;

        // Mark all units as inactive and reset their progress time
        for (LinkedPurificationUnit unit : this.linkedUnits) {
            MTEPurificationUnitBase<?> metaTileEntity = unit.metaTileEntity();
            // If this unit was active, end the cycle
            if (unit.isActive()) {
                metaTileEntity.endCycle();
            }
            unit.setActive(false);
        }
        mLastWorkingTick = mTotalRunTime;
    }

    /**
     * Calculate power usage of all units
     */
    private long calculateEffectivePowerUsage() {
        long euT = 0;
        for (LinkedPurificationUnit unit : linkedUnits) {
            if (unit.isActive()) {
                euT += unit.metaTileEntity()
                    .getActualPowerUsage();
            }
        }
        return euT;
    }

    public void registerLinkedUnit(MTEPurificationUnitBase<?> unit) {
        LinkedPurificationUnit link = new LinkedPurificationUnit(unit);
        // Make sure to mark it as active if it is running a recipe. This happens on server restart and fixes
        // waterline multiblocks not resuming their progress until the next cycle.
        link.setActive(unit.mMaxProgresstime > 0);
        this.linkedUnits.add(link);
    }

    public void unregisterLinkedUnit(MTEPurificationUnitBase<?> unit) {
        this.linkedUnits.removeIf(link -> link.metaTileEntity() == unit);
    }

    @Override
    public void onLeftclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        if (!(aPlayer instanceof EntityPlayerMP)) return;

        // Save link data to data stick, very similar to Crafting Input Buffer.

        ItemStack dataStick = aPlayer.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(dataStick, false, true)) return;

        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", "PurificationPlant");
        tag.setInteger("x", aBaseMetaTileEntity.getXCoord());
        tag.setInteger("y", aBaseMetaTileEntity.getYCoord());
        tag.setInteger("z", aBaseMetaTileEntity.getZCoord());

        DataStickDisplay
            .write(dataStick, tag, "purification_link", tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z"));
        aPlayer.addChatMessage(new ChatComponentTranslation("GT5U.chat.link.saved"));
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.recipesDone.fmt",
                new ChatComponentNumber(recipesDone).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        // Show linked purification units and their status
        info.add(new ChatComponentTranslation("GT5U.infodata.purification_plant.linked_units"));
        for (LinkedPurificationUnit unit : this.linkedUnits) {
            final IChatComponent status = switch (unit.metaTileEntity()
                .status()) {
                case ACTIVE -> new ChatComponentTranslation(
                    "GT5U.infodata.purification_plant.linked_units.status.active")
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN));
                case IDLE -> new ChatComponentTranslation("GT5U.infodata.purification_plant.linked_units.status.idle")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN));
                case DISABLED -> new ChatComponentTranslation(
                    "GT5U.infodata.purification_plant.linked_units.status.disabled")
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW));
                case INCOMPLETE_STRUCTURE -> new ChatComponentTranslation(
                    "GT5U.infodata.purification_plant.linked_units.status.incomplete")
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED));
            };
            info.add(
                new ChatComponentText("").appendSibling(
                    new ChatComponentItemName(
                        unit.metaTileEntity()
                            .getStackForm(1)).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.AQUA)))
                    .appendText(": ")
                    .appendSibling(status));
        }
    }

    @Override
    public void onBlockDestroyed() {
        // When the controller is destroyed we want to notify all currently linked units
        for (LinkedPurificationUnit unit : this.linkedUnits) {
            unit.metaTileEntity()
                .unlinkController();
        }
        super.onBlockDestroyed();
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEPurificationPlantGui(this);
    }

    public boolean isDebugMode() {
        return debugMode;
    }

    public boolean setDebugMode(boolean debugMode) {
        this.debugMode = debugMode;
        return debugMode;
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        debugMode = aNBT.getBoolean("debugMode");
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setBoolean("debugMode", debugMode);

    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }
}
