package gregtech.common.tileentities.machines.multi;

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

import javax.annotation.Nonnull;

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

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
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
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.interfaces.tileentity.IOverclockDescriptionProvider;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.objects.overclockdescriber.FusionOverclockDescriber;
import gregtech.api.objects.overclockdescriber.OverclockDescriber;
import gregtech.api.recipe.RecipeEnvironmentRequirements;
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
import gregtech.api.util.scanner.ChatComponentFluidUnit;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.MTEFusionComputerGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.multi.drone.MTEHatchDroneDownLink;

@IMetaTileEntity.SkipGenerateDescription
public abstract class MTEFusionComputer extends MTEEnhancedMultiBlockBase<MTEFusionComputer>
    implements ISurvivalConstructable, IOverclockDescriptionProvider, ICasingTextureProvider {

    private final OverclockDescriber overclockDescriber;

    private static final int MAX_ENERGY_HATCHES = 16;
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
        this.overclockDescriber = createOverclockDescriber();
    }

    public MTEFusionComputer(String aName) {
        super(aName);
        this.overclockDescriber = createOverclockDescriber();
    }

    protected OverclockDescriber createOverclockDescriber() {
        return new FusionOverclockDescriber((byte) tier(), capableStartupCanonical());
    }

    @Nonnull
    @Override
    public OverclockDescriber getOverclockDescriber() {
        return overclockDescriber;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        final FusionOverclockDescriber fod = (FusionOverclockDescriber) getOverclockDescriber();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.fusion_reactor"))
            .addMarkdown(
                new ResourceLocation("gregtech", "fusion-computer"),
                ImmutableMap.<String, Object>builder()
                    .put("power", GTValues.V[tier()] / MAX_ENERGY_HATCHES)
                    .put("capacity", capableStartupCanonical() / MAX_ENERGY_HATCHES)
                    .put("tier", tier())
                    .put("eu_per_oc", fod.getEUtIncreasePerOC())
                    .put("time_per_oc", fod.getDurationDecreasePerOC())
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

    public abstract int tier();

    @Override
    public long maxEUStore() {
        return (capableStartupCanonical() + (3000L * Math.abs(tier() - 5)))
            * (Math.min(((long) MAX_ENERGY_HATCHES), this.mEnergyHatches.size()))
            / ((long) MAX_ENERGY_HATCHES);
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
            protected OverclockCalculator createOverclockCalculator(@NotNull GTRecipe recipe) {
                return overclockDescriber.createCalculator(super.createOverclockCalculator(recipe), recipe);
            }

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                if (!mRunningOnLoad && recipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L) > maxEUStore()) {
                    return CheckRecipeResultRegistry.insufficientStartupPower(
                        BigInteger.valueOf(recipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L)));
                }
                return CheckRecipeResultRegistry.SUCCESSFUL;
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

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        logic.setAvailableVoltage(GTValues.V[tier()]);
        logic.setAvailableAmperage(1);
        logic.setAmperageOC(false);
        logic.setUnlimitedTierSkips();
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
                RecipeEnvironmentRequirements savedEnvironments = getActiveRecipeEnvironments();
                if (!savedEnvironments.matches(this, true)) {
                    mRunningOnLoad = false;
                    stopMachine(getEnvironmentShutdownReason());
                } else {
                    this.mEUStore = aBaseMetaTileEntity.getStoredEU();
                    if (checkRecipe()) {
                        setActiveRecipeEnvironments(getActiveRecipeEnvironments().and(savedEnvironments));
                    }
                }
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
                    if (mMaxProgresstime > 0) {
                        if (this.mEUStore <= 0) {
                            stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                        } else if (!satisfiesActiveRecipeEnvironments(mProgresstime >= mMaxProgresstime - 1)) {
                            stopMachine(getEnvironmentShutdownReason());
                        }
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
                            setActiveRecipeEnvironments(RecipeEnvironmentRequirements.EMPTY);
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
    public void getInfoData(List<IChatComponent> info) {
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

        info.add(new ChatComponentTranslation("GT5U.infodata.fusion.mk_tier", tier));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.fusion.req",
                new ChatComponentNumber(powerRequired).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.energy.fmt",
                new ChatComponentNumber(mEUStore).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(maxEUStore())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.fusion.plasma",
                ChatComponentFluidUnit.amount(plasmaOut, EnumChatFormatting.YELLOW)));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.recipesDone.fmt",
                new ChatComponentNumber(recipesDone).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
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
