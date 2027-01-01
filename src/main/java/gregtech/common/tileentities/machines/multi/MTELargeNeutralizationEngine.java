package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Dynamo;
import static gregtech.api.enums.HatchElement.ExoticDynamo;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_LNE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_LNE_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_LNE_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_LNE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.getCasingTextureForId;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import bartworks.API.recipe.BartWorksRecipeMaps;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.GregTechTileClientEvents;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.maps.FuelBackend;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.scanner.ChatComponentFluidUnit;
import gregtech.common.gui.modularui.multiblock.MTELargeNeutralizationEngineGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.IDualInputHatch;

@IMetaTileEntity.SkipGenerateDescription
public class MTELargeNeutralizationEngine extends MTEEnhancedMultiBlockBase<MTELargeNeutralizationEngine>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final int TOOLTIP_RATE_DIVIDER = 1200;
    private static final float SODIUM_HYDROXIDE_EFF = 1.5F;
    private static final int SODIUM_HYDROXIDE_TICKS = 20;
    private static final float POTASSIUM_HYDROXIDE_EFF = 1.9F;
    private static final int POTASSIUM_HYDROXIDE_TICKS = 50;
    private static final float CAESIUM_HYDROXIDE_EFF = 2.5F;
    private static final int CAESIUM_HYDROXIDE_TICKS = 200;
    private static final float FRANCIUM_HYDROXIDE_EFF = 5.0F;
    private static final int FRANCIUM_HYDROXIDE_TICKS = 240;
    private static final int TIER1_DECAY = 200;
    private static final int TIER1_CAPACITY = 375000;
    private static final int TIER2_DECAY = 400;
    private static final int TIER2_CAPACITY = 1000000;
    private static final int TIER3_DECAY = 700;
    private static final int TIER3_CAPACITY = 2500000;

    // pre-computed for the actual tier passed to the function
    private static final int ROBOT_ARM_BONUS_THRESHOLD = VoltageIndex.IV - 1;
    private static final float ROBOT_ARM_BONUS_LOW = 1.2F;
    private static final float ROBOT_ARM_BONUS_HIGH = 1.4F;
    private static final int ROBOT_ARM_AMOUNT_FOR_DECAY_BOOST = 16;

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private int structureTier;
    private int mCasing;

    private static final int HORIZONTAL_OFF_SET = 5;
    private static final int VERTICAL_OFF_SET = 1;
    private static final int DEPTH_OFF_SET = 0;

    // LNE information
    private int fuelValue = 0;
    private int fuelConsumption = 0;
    private float boosterEUBoost = 1.0F;
    private int boosterBoostTicks = 0;
    public int toxicResidue = 0;
    public int residueDecay;
    public int residueIncrease;
    private float robotArmDecayBoost;
    private int robotArmTier;
    private int robotArmAmount;
    public int residueCapacity;
    /**
     * Whenever this is at 0, robot arms get used and the timer ticks back up to 1200. Every tick that a robot arm is
     * used, this timer decreases by 1
     */
    private int robotArmTicksTimer = 0;

    // random number generation
    private int randomFactor;
    private int randomGoal;
    private boolean isApproachingFromHigher;
    private static final int RANDOM_MIN = 700;
    private static final int RANDOM_MAX = 1300;

    private int maxFluidUse = 200;

    private final static ItemStack FRANCIUM_HYDROXIDE_DUST = Materials.FranciumHydroxide.getDust(1);
    private final static ItemStack CAESIUM_HYDROXIDE_DUST = Materials.CaesiumHydroxide.getDust(1);
    private final static ItemStack POTASSIUM_HYDROXIDE_DUST = Materials.PotassiumHydroxide.getDust(1);
    private final static ItemStack SODIUM_HYDROXIDE_DUST = Materials.SodiumHydroxide.getDust(1);

    private final ArrayList<MTEHatchToxicResidueSensor> sensorHatches = new ArrayList<>();

    public MTELargeNeutralizationEngine(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTELargeNeutralizationEngine(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTELargeNeutralizationEngine(this.mName);
    }

    @Nullable
    private static Integer getStructureCasingTier(Block b, int m) {
        if (b != getBlock()) return null;
        if (m <= 4 || m >= 8) return null;
        return m - 4;
    }

    public void updateResidueCapacity() {
        this.residueCapacity = switch (structureTier) {
            case 1 -> TIER1_CAPACITY;
            case 2 -> TIER2_CAPACITY;
            case 3 -> TIER3_CAPACITY;
            default -> -1;
        };
    }

    public float getResidueUsedPercentage() {
        if (residueCapacity == 0) return 0;
        return Math.round(10 * (float) toxicResidue / residueCapacity * 100F) / 10F;
    }

    private int getBaseResidueDecay() {
        return switch (structureTier) {
            case 1 -> TIER1_DECAY;
            case 2 -> TIER2_DECAY;
            case 3 -> TIER3_DECAY;
            default -> -1;
        };
    }

    private static int normalizeIntoRange(int random) {
        return Math.max(Math.min(random, 1500), 500);
    }

    private int getDistanceFromGoal() {
        return ((randomFactor - randomGoal) * (isApproachingFromHigher ? 1 : -1));
    }

    /*
     * This algorithm basically just picks a random number (randomGoal)
     * for the randomFactor to "walk" to (it will walk randomly but tend to the randomGoal)
     * Once it reaches the randomGoal it will find a new value to walk towards
     */
    private void randomWalk() {
        if (getDistanceFromGoal() <= 0) {
            do {
                randomGoal = getBaseMetaTileEntity().getRandomNumber(RANDOM_MAX - RANDOM_MIN + 1) + RANDOM_MIN;
            } while (Math.abs(randomFactor - randomGoal) <= 50);
            isApproachingFromHigher = randomFactor > randomGoal;
        }
        int randomChange = getBaseMetaTileEntity().getRandomNumber(23) - 7;
        randomFactor = normalizeIntoRange(randomFactor + (isApproachingFromHigher ? -1 : 1) * randomChange);
    }

    private float getRandomIncreaseMultiplier() {
        float randomIncreaseMultiplier = randomFactor / 1000F;
        randomWalk();
        return randomIncreaseMultiplier;
    }

    private static float getRobotArmDecayBoost(int tier) {
        if (tier <= ROBOT_ARM_BONUS_THRESHOLD) return (float) Math.pow(ROBOT_ARM_BONUS_LOW, tier);
        return (float) Math.pow(ROBOT_ARM_BONUS_HIGH, tier);
    }

    private float getResidueScaleDecayBoost() {
        return (float) Math.pow(toxicResidue, 0.08F);
    }

    private float getMachineActiveDecayBoost() {
        return this.isAllowedToWork() ? 1F : 0.1F;
    }

    private int getResidueDecay() {
        return Math.max(
            0,
            (int) (getBaseResidueDecay() * this.robotArmDecayBoost
                * getResidueScaleDecayBoost()
                * getMachineActiveDecayBoost()));
    }

    private float getResidueRate() {
        return (float) (Math.pow(fuelValue, 0.8F) * 0.05F);
    }

    private int getResidueIncrease() {
        return (int) (getResidueRate() * fuelConsumption * getRandomIncreaseMultiplier());
    }

    public int getNetResidue() {
        return residueIncrease - residueDecay;
    }

    private static Block getBlock() {
        return GregTechAPI.sBlockCasings12;
    }

    private int getRobotArmTier() {
        ArrayList<ItemStack> storedInputs = getStoredInputs();
        for (int i = ItemList.ROBOT_ARMS.length - 1; i >= 0; i--) {
            int currentStackSize = 0;
            for (ItemStack storedInput : storedInputs) {
                if (GTUtility.areStacksEqual(storedInput, ItemList.ROBOT_ARMS[i].get(1L), true)) {
                    currentStackSize = Math.max(currentStackSize, storedInput.stackSize);
                }
            }
            if (currentStackSize > 0) {
                robotArmAmount = currentStackSize;
                return i;
            }
        }
        robotArmAmount = 0;
        return -1;
    }

    private static IStructureDefinition<MTELargeNeutralizationEngine> STRUCTURE_DEFINITION = null;

    @Override
    public IStructureDefinition<MTELargeNeutralizationEngine> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTELargeNeutralizationEngine>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    transpose(
                        new String[][] { { "           ", "   PPPPP   ", "           " },
                            { "   CC~CC   ", "  P-----P  ", "   CCCCC   " },
                            { "  CCFFFCC  ", " P--CCC--P ", "  CCFFFCC  " },
                            { " CCF   FCC ", "P--C   C--P", " CCF   FCC " },
                            { " CF     FC ", "P-CF   FC-P", " CF     FC " },
                            { " CF     FC ", "P-CF   FC-P", " CF     FC " },
                            { " F F   F F ", " CFCF FCFC ", " F F   F F " } }))
                .addElement(
                    'C',
                    ofChain(
                        buildHatchAdder(MTELargeNeutralizationEngine.class)
                            .atLeast(
                                Dynamo.or(ExoticDynamo),
                                Maintenance,
                                InputBus,
                                InputHatch,
                                SpecialHatchElement.ToxicResidueSensor)
                            .casingIndex(getCasingTextureId())
                            .allowOnly(ForgeDirection.NORTH)
                            .hint(1)
                            .build(),
                        onElementPass(
                            m -> m.mCasing++,
                            ofBlocksTiered(
                                MTELargeNeutralizationEngine::getStructureCasingTier,
                                ImmutableList.of(
                                    Pair.of(getBlock(), Casings.StrengthenedInanimateCasing.getBlockMeta()),
                                    Pair.of(getBlock(), Casings.PreciseStationaryCasing.getBlockMeta()),
                                    Pair.of(getBlock(), Casings.UltimateStaticCasing.getBlockMeta())),
                                -1,
                                (m, t) -> m.structureTier = t,
                                m -> m.structureTier))))
                .addElement('F', ofFrame(Materials.Polytetrafluoroethylene))
                .addElement('P', ofBlock(GregTechAPI.sBlockCasings8, 1))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.acid_generator"))
            .addMarkdown(
                new ResourceLocation("gregtech", "large-neutralization-engine"),
                ImmutableMap.<String, Object>builder()
                    .put("sodium_hydroxide_eff", SODIUM_HYDROXIDE_EFF * 100)
                    .put("sodium_hydroxide_rate", TOOLTIP_RATE_DIVIDER / SODIUM_HYDROXIDE_TICKS)
                    .put("potassium_hydroxide_eff", POTASSIUM_HYDROXIDE_EFF * 100)
                    .put("potassium_hydroxide_rate", TOOLTIP_RATE_DIVIDER / POTASSIUM_HYDROXIDE_TICKS)
                    .put("caesium_hydroxide_eff", CAESIUM_HYDROXIDE_EFF * 100)
                    .put("caesium_hydroxide_rate", TOOLTIP_RATE_DIVIDER / CAESIUM_HYDROXIDE_TICKS)
                    .put("francium_hydroxide_eff", FRANCIUM_HYDROXIDE_EFF * 100)
                    .put("francium_hydroxide_rate", TOOLTIP_RATE_DIVIDER / FRANCIUM_HYDROXIDE_TICKS)
                    .put("residue_rand_min", RANDOM_MIN / 1000.0)
                    .put("residue_rand_max", RANDOM_MAX / 1000.0)
                    .put("tier1_decay", TIER1_DECAY)
                    .put("tier1_capacity", TIER1_CAPACITY)
                    .put("tier2_decay", TIER2_DECAY)
                    .put("tier2_capacity", TIER2_CAPACITY)
                    .put("tier3_decay", TIER3_DECAY)
                    .put("tier3_capacity", TIER3_CAPACITY)
                    .put("arm_tier_low", ROBOT_ARM_BONUS_THRESHOLD + 1)
                    .put("arm_tier_high", ROBOT_ARM_BONUS_THRESHOLD + 2)
                    .put("robot_arm_bonus_low", ROBOT_ARM_BONUS_LOW)
                    .put("robot_arm_bonus_high", ROBOT_ARM_BONUS_HIGH)
                    .put("robot_arm_amount_for_decay_boost", ROBOT_ARM_AMOUNT_FOR_DECAY_BOOST)
                    .build())
            .addSupportAny()
            .beginStructureBlock(11, 7, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.top_center_6th_layer"))
            .addCasing("30-43", StatCollector.translateToLocal("GT5U.MBTT.Tiers.MachineCasing"), true)
            .addCasing("34", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Polytetrafluoroethylene), false)
            .addCasing("15", Casings.PTFEPipeCasing.getLocalizedName(), false)
            .addMiscHatch(
                "0+",
                StatCollector.translateToLocal("GT5U.MBTT.ToxicResidueSensorHatch"),
                StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"),
                1)
            .addDynamoHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .addStructureInfo("")
            .addMasterChannel(StatCollector.translateToLocal("channels.gregtech.master.casingtier"))
            .toolTipFinisher();
        return tt;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        mCasing = 0;
        structureTier = -1;
        sensorHatches.clear();
        if (!checkPiece(STRUCTURE_PIECE_MAIN, HORIZONTAL_OFF_SET, VERTICAL_OFF_SET, DEPTH_OFF_SET, errors)) return;
        if (structureTier < 1) {
            errors.add(StructureErrorRegistry.UNKNOWN_TIER);
            return;
        }
        checkCasingMin(errors, mCasing, 30);
        checkHasAnyDynamo(errors);
        checkHasMaintenanceHatch(errors);
        checkHasInputHatch(errors);

        getBaseMetaTileEntity().sendBlockEvent(GregTechTileClientEvents.CHANGE_CUSTOM_DATA, getUpdateData());
        updateHatchTexture();
        updateResidueCapacity();
    }

    public void updateHatchTexture() {
        for (IDualInputHatch h : mDualInputHatches) h.updateTexture(getCasingTextureId());
        for (MTEHatch h : mInputBusses) h.updateTexture(getCasingTextureId());
        for (MTEHatch h : mMaintenanceHatches) h.updateTexture(getCasingTextureId());
        for (MTEHatch h : mEnergyHatches) h.updateTexture(getCasingTextureId());
        for (MTEHatch h : mInputHatches) h.updateTexture(getCasingTextureId());
        for (MTEHatch h : mExoticDynamoHatches) h.updateTexture(getCasingTextureId());
        for (MTEHatchDynamo h : mDynamoHatches) h.updateTexture(getCasingTextureId());
        for (MTEHatchToxicResidueSensor h : sensorHatches) h.updateTexture(getCasingTextureId());
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_LNE,
            OVERLAY_FRONT_LNE_GLOW,
            OVERLAY_FRONT_LNE_ACTIVE,
            OVERLAY_FRONT_LNE_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return getCasingTextureForId(getCasingTextureId());
    }

    private int getCasingTextureId() {
        return switch (structureTier) {
            case 2 -> Casings.PreciseStationaryCasing.getTextureId();
            case 3 -> Casings.UltimateStaticCasing.getTextureId();
            default -> Casings.StrengthenedInanimateCasing.getTextureId();
        };
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, HORIZONTAL_OFF_SET, VERTICAL_OFF_SET, DEPTH_OFF_SET);
    }

    @Override
    public RecipeMap<FuelBackend> getRecipeMap() {
        return BartWorksRecipeMaps.acidGenFuels;
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    protected boolean filtersFluid() {
        return false;
    }

    @Override
    public void onValueUpdate(byte aValue) {
        structureTier = aValue;
    }

    @Override
    public byte getUpdateData() {
        return (byte) structureTier;
    }

    private void useBooster() {
        if (depleteInput(FRANCIUM_HYDROXIDE_DUST)) {
            this.boosterEUBoost = FRANCIUM_HYDROXIDE_EFF;
            this.boosterBoostTicks = FRANCIUM_HYDROXIDE_TICKS;
        } else if (depleteInput(CAESIUM_HYDROXIDE_DUST)) {
            this.boosterEUBoost = CAESIUM_HYDROXIDE_EFF;
            this.boosterBoostTicks = CAESIUM_HYDROXIDE_TICKS;
        } else if (depleteInput(POTASSIUM_HYDROXIDE_DUST)) {
            this.boosterEUBoost = POTASSIUM_HYDROXIDE_EFF;
            this.boosterBoostTicks = POTASSIUM_HYDROXIDE_TICKS;
        } else if (depleteInput(SODIUM_HYDROXIDE_DUST)) {
            this.boosterEUBoost = SODIUM_HYDROXIDE_EFF;
            this.boosterBoostTicks = SODIUM_HYDROXIDE_TICKS;
        } else {
            this.boosterEUBoost = 1.0F;
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setByte("structureTier", (byte) structureTier);
        aNBT.setInteger("fuelValue", fuelValue);
        aNBT.setInteger("fuelConsumption", fuelConsumption);
        aNBT.setFloat("boosterEUBoost", boosterEUBoost);
        aNBT.setInteger("boosterBoostTicks", boosterBoostTicks);
        aNBT.setInteger("toxicResidue", toxicResidue);
        aNBT.setInteger("residueIncrease", residueIncrease);
        aNBT.setInteger("residueDecay", residueDecay);
        aNBT.setFloat("robotArmDecayBoost", robotArmDecayBoost);
        aNBT.setInteger("maxFluidUse", maxFluidUse);
        aNBT.setInteger("randomFactor", randomFactor);
        aNBT.setInteger("nextRandomGoal", randomGoal);
        aNBT.setBoolean("isApproachingFromHigher", isApproachingFromHigher);
        aNBT.setInteger("robotArmTier", robotArmTier);
        aNBT.setInteger("robotArmAmount", robotArmAmount);
        aNBT.setInteger("residueCapacity", residueCapacity);
        aNBT.setInteger("robotArmTicksTimer", robotArmTicksTimer);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        structureTier = aNBT.getByte("structureTier");
        fuelValue = aNBT.getInteger("fuelValue");
        fuelConsumption = aNBT.getInteger("fuelConsumption");
        boosterEUBoost = aNBT.getFloat("boosterEUBoost");
        boosterBoostTicks = aNBT.getInteger("boosterBoostTicks");
        toxicResidue = aNBT.getInteger("toxicResidue");
        residueIncrease = aNBT.getInteger("residueIncrease");
        residueDecay = aNBT.getInteger("residueDecay");
        robotArmDecayBoost = aNBT.getFloat("robotArmDecayBoost");
        maxFluidUse = aNBT.getInteger("maxFluidUse");
        randomFactor = aNBT.getInteger("randomFactor");
        randomFactor = normalizeIntoRange(randomFactor);
        randomGoal = aNBT.getInteger("nextRandomGoal");
        randomGoal = normalizeIntoRange(randomGoal);
        isApproachingFromHigher = aNBT.getBoolean("isApproachingFromHigher");
        robotArmTier = aNBT.getInteger("robotArmTier");
        robotArmAmount = aNBT.getInteger("robotArmAmount");
        residueCapacity = aNBT.getInteger("residueCapacity");
        robotArmTicksTimer = aNBT.getInteger("robotArmTicksTimer");
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            HORIZONTAL_OFF_SET,
            VERTICAL_OFF_SET,
            DEPTH_OFF_SET,
            elementBudget,
            env,
            false,
            true);
    }

    public long getMaximumEUOutput() {
        long aTotal = 0;
        for (MTEHatchDynamo aDynamo : validMTEList(mDynamoHatches)) {
            long aVoltage = aDynamo.maxEUOutput();
            aTotal += aDynamo.maxAmperesOut() * aVoltage;
        }
        for (MTEHatch aDynamo : validMTEList(mExoticDynamoHatches)) {
            long aVoltage = aDynamo.maxEUOutput();
            aTotal += aDynamo.maxAmperesOut() * aVoltage;
        }
        return aTotal;
    }

    private int getFuelEUOutput(int fluidAmount) {
        return this.fuelValue * fluidAmount;
    }

    private int getEUOutput(int fluidAmount) {
        return Math
            .min((int) (getFuelEUOutput(fluidAmount) * this.boosterEUBoost), GTUtility.safeInt(getMaximumEUOutput()));
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        ArrayList<FluidStack> storedFluids = this.getStoredFluids();
        if (storedFluids.isEmpty()) {
            this.shutDown();
            return CheckRecipeResultRegistry.NO_FUEL_FOUND;
        }
        for (FluidStack storedFluid : storedFluids) {
            GTRecipe recipe = getRecipeMap().getBackend()
                .findFuel(storedFluid);
            if (recipe == null) continue;
            this.fuelValue = recipe.mSpecialValue;
            FluidStack storedFluidConsume = storedFluid.copy();
            storedFluidConsume.amount = Math.min(storedFluidConsume.amount, maxFluidUse);
            this.fuelConsumption = storedFluidConsume.amount;
            if (!depleteInput(storedFluidConsume)) return CheckRecipeResultRegistry.NO_FUEL_FOUND;
            if (boosterBoostTicks > 0) {
                boosterBoostTicks--;
            } else {
                useBooster();
            }
            this.mEUt = getEUOutput(fuelConsumption);
            this.mEfficiencyIncrease = 50;
            this.mProgresstime = 1;
            this.mMaxProgresstime = 1;
            residueIncrease = getResidueIncrease(); // Residue decrease is in onPostTick so decay can still happen when
                                                    // multi is off
            this.toxicResidue += residueIncrease;
            return CheckRecipeResultRegistry.GENERATING;
        }
        this.shutDown();
        return CheckRecipeResultRegistry.NO_FUEL_FOUND;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        this.residueIncrease = 0;
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (!aBaseMetaTileEntity.isServerSide()) return;
        // done in onPostTick so it can update even when multi is off
        for (MTEHatchToxicResidueSensor toxicResidueSensorHatch : sensorHatches) {
            toxicResidueSensorHatch.updateRedstoneOutput(toxicResidue, residueCapacity);
        }
        robotArmTier = getRobotArmTier(); // robotArmTier is 1 less than real robot arm tier
        if (robotArmTier != -1) {
            int amount = Math.min(robotArmAmount, ROBOT_ARM_AMOUNT_FOR_DECAY_BOOST);
            this.robotArmDecayBoost = (float) (getRobotArmDecayBoost(robotArmTier) * Math.sqrt(amount));
            if (robotArmTicksTimer <= 0) {
                int random = getBaseMetaTileEntity().getRandomNumber(45 * (2 + robotArmTier));
                ItemStack robotArmItemStack = ItemList.ROBOT_ARMS[robotArmTier].get(1);
                if (random < amount) depleteInput(robotArmItemStack);
                robotArmTicksTimer = MINUTES;
            }
            // If the machine is active, toxic residue is
            // increasing so robot arms are being used.
            // Additionally, if there is toxic residue (even if
            // the machine is inactive), then the
            // robot arms are being used to remove the residue. In
            // either case, the timer should
            // count down.
            if (getBaseMetaTileEntity().isActive() || this.toxicResidue > 0) {
                robotArmTicksTimer--;
            }
        } else {
            this.robotArmDecayBoost = 1;
        }
        residueDecay = getResidueDecay();
        this.toxicResidue = Math.max(0, this.toxicResidue - residueDecay);
        if (this.toxicResidue > Math.max(99999, this.residueCapacity)) {// don't explode on construction lmao
            explodeMultiblock();
        }
    }

    private void shutDown() {
        this.mEUt = 0;
        this.mEfficiency = 0;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        long storedEnergy = 0;
        long maxEnergy = 0;
        for (MTEHatchDynamo tHatch : validMTEList(mDynamoHatches)) {
            storedEnergy += tHatch.getBaseMetaTileEntity()
                .getStoredEU();
            maxEnergy += tHatch.getBaseMetaTileEntity()
                .getEUCapacity();
        }
        for (MTEHatch tHatch : validMTEList(mExoticDynamoHatches)) {
            storedEnergy += tHatch.getBaseMetaTileEntity()
                .getStoredEU();
            maxEnergy += tHatch.getBaseMetaTileEntity()
                .getEUCapacity();
        }

        info.add(new ChatComponentTranslation("GT5U.infodata.engine.large_neutralization_title"));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.energy.fmt",
                new ChatComponentNumber(storedEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(maxEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            getIdealStatus() == getRepairStatus() ? new ChatComponentTranslation("GT5U.infodata.engine.maintenance.ok")
                : new ChatComponentTranslation("GT5U.infodata.engine.maintenance.needed"));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.engine.output",
                new ChatComponentNumber((long) mEUt * mEfficiency / 10000)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.engine.consumption",
                ChatComponentFluidUnit.amount(fuelConsumption, EnumChatFormatting.YELLOW)));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.engine.value",
                new ChatComponentNumber(fuelValue).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentFluidUnit()));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.engine.efficiency",
                new ChatComponentNumber(mEfficiency / 100F)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.recipesDone.fmt",
                new ChatComponentNumber(recipesDone).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTELargeNeutralizationEngineGui(this);
    }

    @Override
    public boolean showRecipeTextInGUI() {
        return false;
    }

    public int getMaxFluidUse() {
        return maxFluidUse;
    }

    public void setMaxFluidUse(int maxFluidUse) {
        this.maxFluidUse = maxFluidUse;
    }

    private boolean addSensorHatchToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (aTileEntity == null) return false;
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity instanceof MTEHatchToxicResidueSensor sensor) {
            sensor.updateTexture(aBaseCasingIndex);
            return this.sensorHatches.add(sensor);
        }
        return false;
    }

    private enum SpecialHatchElement implements IHatchElement<MTELargeNeutralizationEngine> {

        ToxicResidueSensor("GT5U.MBTT.ToxicResidueSensorHatch",
            MTELargeNeutralizationEngine::addSensorHatchToMachineList, MTEHatchToxicResidueSensor.class) {

            @Override
            public long count(MTELargeNeutralizationEngine gtMetaTileEntityLargeNeutralizationEngine) {
                return gtMetaTileEntityLargeNeutralizationEngine.sensorHatches.size();
            }
        };

        private final String name;
        private final List<Class<? extends IMetaTileEntity>> mteClasses;
        private final IGTHatchAdder<MTELargeNeutralizationEngine> adder;

        @SafeVarargs
        SpecialHatchElement(String name, IGTHatchAdder<MTELargeNeutralizationEngine> adder,
            Class<? extends IMetaTileEntity>... mteClasses) {
            this.name = name;
            this.mteClasses = Collections.unmodifiableList(Arrays.asList(mteClasses));
            this.adder = adder;
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return mteClasses;
        }

        public IGTHatchAdder<? super MTELargeNeutralizationEngine> adder() {
            return adder;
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
}
