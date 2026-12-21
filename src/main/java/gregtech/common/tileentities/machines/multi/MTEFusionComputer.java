package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.Textures.BlockIcons.MACHINE_CASING_FUSION_GLASS;
import static gregtech.api.enums.Textures.BlockIcons.MACHINE_CASING_FUSION_GLASS_YELLOW;
import static gregtech.api.enums.Textures.BlockIcons.MACHINE_CASING_FUSION_GLASS_YELLOW_GLOW;
import static gregtech.api.util.GTRecipeConstants.FUSION_THRESHOLD;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.filterByMTETier;
import static gregtech.api.util.GTUtility.validMTEList;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.math.BigInteger;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.GTMod;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.HatchElement;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoidingMode;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechDeviceInformation;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.EnergyHatch;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.EnergyLines;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.MTEFusionComputerGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.multi.drone.MTEHatchDroneDownLink;
import gregtech.nei.formatter.FusionSpecialValueFormatter;

@IMetaTileEntity.SkipGenerateDescription
public abstract class MTEFusionComputer extends MTEEnhancedMultiBlockBase<MTEFusionComputer>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final int MAX_ENERGY_HATCHES = 16;
    public static final Knob<Boolean> RUNNING_ON_LOAD = Knob.ofBoolean("gregtech:fusion_running_on_load");
    public static final MachineSpec<MTEFusionComputer> SPEC = MachineSpec.builder(MTEFusionComputer.class)
        .knob(RUNNING_ON_LOAD, machine -> machine.mRunningOnLoad)
        .voltage("gregtech.spec.fusion.voltage", (machine, knobs) -> GTValues.V[machine.tier()])
        .singleAmperage()
        .noAmperageOverclocks()
        .unlimitedTierSkips()
        .pinParallelBudget()
        .overclockFactors(2, 2)
        .recipeRule(
            "gregtech.spec.fusion.max_overclocks",
            (machine, knobs, calculator, recipe) -> limitOverclocksToFusionTier(machine.tier(), calculator, recipe))
        .when(
            RUNNING_ON_LOAD,
            false,
            stats -> stats.requires("gregtech.spec.fusion.startup", MTEFusionComputer::checkStartupPower))
        .neiRecipeView(
            (machine, firstValues) -> createNeiKnobs(firstValues, machine.tier(), MAX_ENERGY_HATCHES),
            machine -> getFusionTierLabel(machine.tier()),
            EnergyLines.EU)
        .build();

    public static final String STRUCTURE_PIECE_MAIN = "main";
    private static final ClassValue<IStructureDefinition<MTEFusionComputer>> STRUCTURE_DEFINITION = new ClassValue<>() {

        @Override
        protected IStructureDefinition<MTEFusionComputer> computeValue(Class<?> type) {
            return StructureDefinition.<MTEFusionComputer>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    transpose(
                        new String[][] {
                            { "               ", "      ihi      ", "    hh   hh    ", "   h       h   ",
                                "  h         h  ", "  h         h  ", " i           i ", " h           h ",
                                " i           i ", "  h         h  ", "  h         h  ", "   h       h   ",
                                "    hh   hh    ", "      ihi      ", "               ", },
                            { "      xhx      ", "    hhccchh    ", "   eccxdxcce   ", "  eceh   hece  ",
                                " hce       ech ", " hch       hch ", "xcx         xcx", "hch         hch",
                                "xcx         xcx", " hch       hch ", " hce       ech ", "  eceh   hece  ",
                                "   eccx~xcce   ", "    hhccchh    ", "      xhx      ", },
                            { "               ", "      ihi      ", "    hh   hh    ", "   h       h   ",
                                "  h         h  ", "  h         h  ", " i           i ", " h           h ",
                                " i           i ", "  h         h  ", "  h         h  ", "   h       h   ",
                                "    hh   hh    ", "      ihi      ", "               ", } }))
                .addElement('c', lazy(t -> ofBlock(t.getFusionCoil(), t.getFusionCoilMeta())))
                .addElement('h', lazy(t -> ofBlock(t.getCasing(), t.getCasingMeta())))
                .addElement(
                    'i',
                    lazy(
                        t -> buildHatchAdder(MTEFusionComputer.class)
                            .atLeast(HatchElement.InputHatch.or(HatchElement.InputBus))
                            .casingIndex(53)
                            .hint(1)
                            .buildAndChain(t.getCasing(), t.getCasingMeta())))
                .addElement(
                    'e',
                    lazy(
                        t -> buildHatchAdder(MTEFusionComputer.class).atLeast(
                            ImmutableMap.of(Energy.withAdder(MTEFusionComputer::addEnergyInjector), MAX_ENERGY_HATCHES))
                            .hatchItemFilterAnd(t2 -> filterByMTETier(t2.tier(), Integer.MAX_VALUE))
                            .casingIndex(53)
                            .hint(2)
                            .buildAndChain(t.getCasing(), t.getCasingMeta())))
                .addElement(
                    'x',
                    lazy(
                        t -> buildHatchAdder(MTEFusionComputer.class).atLeast(HatchElement.OutputHatch)
                            .casingIndex(53)
                            .hint(3)
                            .buildAndChain(t.getCasing(), t.getCasingMeta())))
                .addElement(
                    'd',
                    lazy(
                        t -> buildHatchAdder(MTEFusionComputer.class).adder(MTEFusionComputer::addDroneHatch)
                            .hatchId(9401)
                            .casingIndex(53)
                            .hint(4)
                            .buildAndChain(t.getCasing(), t.getCasingMeta())))
                .build();
        }
    };
    public GTRecipe mLastRecipe;
    public long mEUStore;

    static {
        Textures.BlockIcons.setCasingTextureForId(
            52,
            TextureFactory.of(
                TextureFactory.builder()
                    .addIcon(MACHINE_CASING_FUSION_GLASS_YELLOW)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(MACHINE_CASING_FUSION_GLASS_YELLOW_GLOW)
                    .extFacing()
                    .glow()
                    .build()));
    }

    public MTEFusionComputer(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEFusionComputer(String aName) {
        super(aName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        final OverclockCalculator catalystCalculator = createCalculator(
            createNeiKnobs(new KnobValues().with(RUNNING_ON_LOAD, false), tier(), MAX_ENERGY_HATCHES));
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.fusion_reactor"))
            .addSpecLines(describeSpec())
            .addMarkdown(
                new ResourceLocation("gregtech", "fusion-computer"),
                ImmutableMap.<String, Object>builder()
                    .put("power", GTValues.V[tier()] / MAX_ENERGY_HATCHES)
                    .put("capacity", capableStartupCanonical() / MAX_ENERGY_HATCHES)
                    .put("tier", tier())
                    .put("eu_per_oc", catalystCalculator.getEUtIncreasePerOC())
                    .put("time_per_oc", catalystCalculator.getDurationDecreasePerOC())
                    .build())
            .beginStructureBlock(15, 3, 15, false)
            .addController(translateToLocal("gt.mbtt.structure.middle_center_2nd_layer"))
            .addCasing("79-123", new ItemStack(getCasing(), 1, getCasingMeta()).getDisplayName(), false)
            .addCasing("32", new ItemStack(getFusionCoil(), 1, getFusionCoilMeta()).getDisplayName(), false)
            .addEnergyHatch("1-16", StatCollector.translateToLocalFormatted("gt.mbtt.structure.specific_casings_on_each_curve", GTValues.VN[tier()]), 2)
            .addInputHatch("1+", translateToLocal("gt.mbtt.structure.specific_casings_on_each_top_or_bottom"), 1)
            .addOutputHatch("1+", translateToLocal("gt.mbtt.structure.specific_casings_on_each_middle"), 3)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    /** Sets {@code hatchCount} regular energy hatches of {@code voltageTier}. */
    public static KnobValues createNeiKnobs(KnobValues firstValues, int voltageTier, int hatchCount) {
        final EnergyHatch hatch = Knobs.ENERGY_HATCH.values()
            .stream()
            .filter(registered -> registered.tier() == voltageTier && !registered.isExotic())
            .findFirst()
            .orElseThrow();
        return firstValues.with(Knobs.ENERGY_HATCH, hatch)
            .with(Knobs.ENERGY_HATCH_COUNT, hatchCount);
    }

    public static String getFusionTierLabel(int voltageTier) {
        final int fusionTier = voltageTier - VoltageIndex.LuV + 1;
        return StatCollector
            .translateToLocalFormatted("gt.spec.nei_mk_tier", GTValues.TIER_COLORS[voltageTier], fusionTier);
    }

    public abstract int tier();

    @Override
    public long maxEUStore() {
        return computeEUCapacity(mEnergyHatches.size());
    }

    protected long computeEUCapacity(int energyHatches) {
        final long fullCapacity = capableStartupCanonical() + 3000L * Math.abs(tier() - 5);
        return fullCapacity * Math.min(MAX_ENERGY_HATCHES, energyHatches) / MAX_ENERGY_HATCHES;
    }

    /**
     * Unlike {@link #maxEUStore()}, this provides theoretical limit of startup EU, without considering the amount of
     * hatches nor the room for extra energy. Intended for simulation.
     */
    public abstract long capableStartupCanonical();

    @Override
    public abstract MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity);

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        if (mEUt > 0) {
            mEUt = -mEUt;
        }
    }

    @Override
    public IStructureDefinition<MTEFusionComputer> getStructureDefinition() {
        return STRUCTURE_DEFINITION.get(getClass());
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 7, 1, 12, errors)) return;
        checkHasEnergyHatch(errors);
        checkHasInputHatch(errors);
        checkHasOutputHatch(errors);
    }

    private boolean addEnergyInjector(IGregTechTileEntity aBaseMetaTileEntity, int aBaseCasingIndex) {
        IMetaTileEntity aMetaTileEntity = aBaseMetaTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;
        if (!(aMetaTileEntity instanceof MTEHatchEnergy tHatch)) return false;
        if (tHatch.mTier < tier()) return false;
        tHatch.updateTexture(aBaseCasingIndex);
        return mEnergyHatches.add(tHatch);
    }

    private boolean addDroneHatch(IGregTechTileEntity aBaseMetaTileEntity, int aBaseCasingIndex) {
        if (aBaseMetaTileEntity == null) return false;
        IMetaTileEntity aMetaTileEntity = aBaseMetaTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;
        if (!(aMetaTileEntity instanceof MTEHatchDroneDownLink tHatch)) return false;
        tHatch.updateTexture(aBaseCasingIndex);
        return addToMachineList(aBaseMetaTileEntity, aBaseCasingIndex);
    }

    public abstract Block getCasing();

    public abstract int getCasingMeta();

    public abstract Block getFusionCoil();

    public abstract int getFusionCoilMeta();

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        if (side == aFacing) return new ITexture[] { getCasingTexture(), getTextureOverlay() };
        if (aActive) return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(52) };
        return new ITexture[] { getCasingTexture() };
    }

    @Override
    public ITexture getCasingTexture() {
        return TextureFactory.builder()
            .addIcon(MACHINE_CASING_FUSION_GLASS)
            .extFacing()
            .build();
    }

    /**
     * @return The list of textures overlay
     */
    public abstract ITexture getTextureOverlay();

    public static OverclockCalculator limitOverclocksToFusionTier(int voltageTier, OverclockCalculator calculator,
        GTRecipe recipe) {
        final long startupPower = recipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L);
        final int recipeFusionTier = FusionSpecialValueFormatter.getFusionTier(startupPower, recipe.mEUt);
        final int fusionTier = voltageTier - VoltageIndex.LuV + 1;
        return calculator.setMaxOverclocks(fusionTier - recipeFusionTier);
    }

    private static CheckRecipeResult checkStartupPower(MTEFusionComputer machine, KnobValues knobs, GTRecipe recipe) {
        final long startupPower = recipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L);
        final long capacity = machine.computeEUCapacity(knobs.get(Knobs.ENERGY_HATCH_COUNT));
        return startupPower > capacity
            ? CheckRecipeResultRegistry.insufficientStartupPower(BigInteger.valueOf(startupPower))
            : CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.fusionRecipes;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected ParallelHelper createParallelHelper(@NotNull GTRecipe recipe) {
                // When the fusion first loads and is still processing, it does the recipe check without consuming.
                return super.createParallelHelper(recipe).setConsumption(!mRunningOnLoad);
            }

            @NotNull
            @Override
            public CheckRecipeResult process() {
                CheckRecipeResult result = super.process();
                if (mRunningOnLoad) mRunningOnLoad = false;
                turnCasingActive(result.wasSuccessful());
                if (result.wasSuccessful()) {
                    mLastRecipe = lastRecipe;
                } else {
                    mLastRecipe = null;
                }
                return result;
            }
        };
    }

    public boolean turnCasingActive(boolean status) {
        if (this.mEnergyHatches != null) {
            for (MTEHatchEnergy hatch : this.mEnergyHatches) {
                hatch.updateTexture(status ? 52 : 53);
            }
        }
        if (this.mOutputHatches != null) {
            for (MTEHatchOutput hatch : this.mOutputHatches) {
                hatch.updateTexture(status ? 52 : 53);
            }
        }
        if (this.mInputHatches != null) {
            for (MTEHatchInput hatch : this.mInputHatches) {
                hatch.updateTexture(status ? 52 : 53);
            }
        }
        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide()) {
            mTotalRunTime++;
            if (mEfficiency < 0) mEfficiency = 0;
            if (mRunningOnLoad && checkStructure(true, aBaseMetaTileEntity)) {
                this.mEUStore = aBaseMetaTileEntity.getStoredEU();
                checkRecipe();
            }
            if (mUpdated) {
                mUpdate = 50;
                mUpdated = false;
            }
            if (--mUpdate == 0 || --mStartUpCheck == 0) {
                checkStructure(true, aBaseMetaTileEntity);
            }
            if (mStartUpCheck < 0) {
                if (mMachine) {
                    this.mEUStore = aBaseMetaTileEntity.getStoredEU();
                    if (this.mEnergyHatches != null) {
                        for (MTEHatchEnergy tHatch : validMTEList(mEnergyHatches)) {
                            long energyToMove = GTValues.V[tier()] / MAX_ENERGY_HATCHES;
                            if (aBaseMetaTileEntity.getStoredEU() + energyToMove < maxEUStore()
                                && tHatch.getBaseMetaTileEntity()
                                    .decreaseStoredEnergyUnits(energyToMove, false)) {
                                aBaseMetaTileEntity.increaseStoredEnergyUnits(energyToMove, true);
                            }
                        }
                    }
                    if (this.mEUStore <= 0 && mMaxProgresstime > 0) {
                        stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                    }
                    if (mMaxProgresstime > 0) {
                        this.getBaseMetaTileEntity()
                            .decreaseStoredEnergyUnits(-mEUt, true);
                        if (mMaxProgresstime > 0 && ++mProgresstime >= mMaxProgresstime) {
                            if (mOutputItems != null) addItemOutputs(mOutputItems);
                            if (mOutputFluids != null) addFluidOutputs(mOutputFluids);
                            mEfficiency = Math
                                .max(0, Math.min(mEfficiency + mEfficiencyIncrease, getMaxEfficiency(mInventory[1])));
                            mOutputItems = null;
                            mOutputFluids = null;
                            mProgresstime = 0;
                            mMaxProgresstime = 0;
                            mEfficiencyIncrease = 0;
                            recipesDone += Math.max(processingLogic.getCurrentParallels(), lastParallel);
                            mLastWorkingTick = mTotalRunTime;
                            if (mOutputFluids != null && mOutputFluids.length > 0) {
                                try {
                                    GTMod.achievements.issueAchievementHatchFluid(
                                        aBaseMetaTileEntity.getWorld()
                                            .getPlayerEntityByName(aBaseMetaTileEntity.getOwnerName()),
                                        mOutputFluids[0]);
                                } catch (Exception ignored) {}
                            }
                            this.mEUStore = aBaseMetaTileEntity.getStoredEU();
                            if (aBaseMetaTileEntity.isAllowedToWork()) checkRecipe();
                        }
                    } else {
                        if (aTick % 100 == 0 || aBaseMetaTileEntity.hasWorkJustBeenEnabled()
                            || aBaseMetaTileEntity.hasInventoryBeenModified()) {
                            turnCasingActive(mMaxProgresstime > 0);
                            if (aBaseMetaTileEntity.isAllowedToWork()) {
                                this.mEUStore = aBaseMetaTileEntity.getStoredEU();
                                if (checkRecipe()) {
                                    if (this.mEUStore
                                        < this.mLastRecipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L) + this.mEUt) {
                                        stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                                    }
                                    aBaseMetaTileEntity.decreaseStoredEnergyUnits(
                                        this.mLastRecipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L) + this.mEUt,
                                        true);
                                }
                            }
                            if (mMaxProgresstime <= 0) mEfficiency = Math.max(0, mEfficiency - 1000);
                        }
                    }
                } else if (aBaseMetaTileEntity.isAllowedToWork()) {
                    this.mLastRecipe = null;
                    stopMachine(ShutDownReasonRegistry.STRUCTURE_INCOMPLETE);
                }
            }
            setErrorDisplayID((getErrorDisplayID() & ~127) | (mMachine ? 0 : 64));
            aBaseMetaTileEntity.setActive(mMaxProgresstime > 0);
        }
    }

    @Override
    public void onClientSoundStateChanged() {
        doActivitySound(getActivitySoundLoop());
    }

    @Override
    public boolean drainEnergyInput(long aEU) {
        return false;
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        super.stopMachine(reason);
        turnCasingActive(false);
    }

    @Override
    public String[] getInfoData() {
        String tier = tier() == 6 ? EnumChatFormatting.RED + "I" + EnumChatFormatting.RESET
            : tier() == 7 ? EnumChatFormatting.YELLOW + "II" + EnumChatFormatting.RESET
                : tier() == 8 ? EnumChatFormatting.GRAY + "III" + EnumChatFormatting.RESET : "IV";
        float plasmaOut = 0;
        int powerRequired = 0;
        if (this.mLastRecipe != null) {
            powerRequired = this.mLastRecipe.mEUt;
            if (this.mLastRecipe.getFluidOutput(0) != null) {
                plasmaOut = (float) this.mLastRecipe.getFluidOutput(0).amount / (float) this.mLastRecipe.mDuration;
            }
        }

        return new String[] { IGregTechDeviceInformation.encode("GT5U.infodata.fusion.mk_tier", tier),
            IGregTechDeviceInformation.encode("GT5U.infodata.fusion.req", formatNumber(powerRequired)),
            IGregTechDeviceInformation
                .encode("GT5U.multiblock.energy.fmt", formatNumber(mEUStore), formatNumber(maxEUStore())),
            IGregTechDeviceInformation.encode("GT5U.infodata.fusion.plasma", formatNumber(plasmaOut)),
            IGregTechDeviceInformation.encode("GT5U.multiblock.recipesDone.fmt", recipesDone) };
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 7, 1, 12);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 7, 1, 12, elementBudget, env, false, true);
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_FUSION_LOOP;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEFusionComputerGui(this);
    }

    public final long getStoredEU() {
        return getBaseMetaTileEntity().getStoredEU();
    }

    public final long getEUCapacity() {
        return getBaseMetaTileEntity().getEUCapacity();
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public Set<VoidingMode> getAllowedVoidingModes() {
        return VoidingMode.FLUID_ONLY_MODES;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }
}
