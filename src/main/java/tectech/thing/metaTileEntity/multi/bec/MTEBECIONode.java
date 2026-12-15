package tectech.thing.metaTileEntity.multi.bec;

import static gregtech.api.casing.Casings.CoherencePreservingPlasmaConduit;
import static gregtech.api.casing.Casings.CondensateGuidanceCoil;
import static gregtech.api.casing.Casings.CondensateTransformativeCoil;
import static gregtech.api.casing.Casings.ConflictInducementCasing;
import static gregtech.api.casing.Casings.ElectromagneticWaveguide;
import static gregtech.api.casing.Casings.ElectromagneticallyIsolatedCasing;
import static gregtech.api.casing.Casings.FineStructureConstantManipulator;
import static gregtech.api.casing.Casings.PeaceEnforcementCasing;
import static gregtech.api.enums.GTValues.V;
import static gregtech.api.enums.GTValues.VN;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTDataUtils.oneshot;
import static gregtech.api.util.GTDataUtils.zip;
import static gregtech.api.util.GTUtility.addSafe;
import static gregtech.api.util.GTUtility.mulSafe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nonnegative;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.github.bsideup.jabel.Desugar;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import appeng.api.storage.data.IAEFluidStack;
import appeng.util.item.AEFluidStack;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Mods;
import gregtech.api.enums.NaniteTier;
import gregtech.api.enums.Textures.BlockIcons;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.OCMethod;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.StructureWrapperTooltipBuilder;
import gregtech.api.util.GTDataUtils;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.shutdown.ReasonMissingCondensate;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.SimpleShutDownReason;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.ints.IntIterator;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import tectech.mechanics.boseEinsteinCondensate.CondensateList;
import tectech.recipe.TecTechRecipeMaps;
import tectech.thing.gui.bec.MTEBECIONodeGui;
import tectech.thing.metaTileEntity.hatch.bec.MTEHatchIONodeController;
import tectech.thing.metaTileEntity.hatch.bec.MTEHatchIONodeController.Control;
import tectech.thing.metaTileEntity.hatch.bec.MTEHatchIONodeController.PauseMode;
import tectech.thing.metaTileEntity.hatch.bec.MTEHatchLoS;
import tectech.thing.metaTileEntity.hatch.bec.MTEHatchNaniteDetector;
import tectech.thing.metaTileEntity.multi.base.MTEBECMultiblockBase;
import tectech.thing.metaTileEntity.multi.base.parameter.IParametrized;
import tectech.thing.metaTileEntity.multi.base.parameter.IntegerParameter;
import tectech.thing.metaTileEntity.multi.base.parameter.Parameter;
import tectech.thing.metaTileEntity.multi.structures.BECStructureDefinitions;

@IMetaTileEntity.SkipGenerateDescription
public class MTEBECIONode extends MTEBECMultiblockBase<MTEBECIONode> implements IParametrized {

    private @Nullable NaniteTier[] requiredNanites;
    private @Nullable CondensateList requiredCondensate, consumedCondensate;
    private List<RecipeStep> recipeSteps;

    private @Nullable NaniteTier requiredTier;
    private int subtickCounter, slowdowns, parallelRecipesInProgress;
    private long assemblerEUt;
    private boolean powered;
    private NodeState state = NodeState.Idle;

    private IntegerParameter minParallelParameter;
    private IntegerParameter maxParallelParameter;
    private IntegerParameter speedDivisorParameter;

    public static final String MIN_PARALLEL_PARAMETER = "minParallel";
    public static final String MAX_PARALLEL_PARAMETER = "maxParallel";
    private static final Knob<Long> ASSEMBLER_VOLTAGE = Knob.ofValues(
        "tectech:bec_assembler_voltage",
        Arrays.stream(V)
            .boxed()
            .toList(),
        voltage -> VN[GTUtility.getTier(voltage)]);
    private static final Knob<Integer> PARALLEL = Knob.ofInt("tectech:bec_io_node_parallel", 1, Integer.MAX_VALUE);
    public static final String SPEED_DIVISOR_PARAMETER = "speedDivisor";

    private final List<MTEHatchNaniteDetector> naniteDetectors = new ArrayList<>();
    private final List<MTEHatchIONodeController> controllerHatches = new ArrayList<>();
    private MTEHatchLoS losHatch;

    public enum NodeState {
        Idle,
        Unpowered,
        AssemblerOffline,
        NaniteTierTooLow,
        PausedStep,
        PausedImmediate,
        Crafting,
        InternalError,
    }

    @Desugar
    public record RecipeStep(NaniteTier nanite, int start, int end, int index) {

    }

    public MTEBECIONode(int aID, String aName) {
        super(aID, aName);
    }

    protected MTEBECIONode(MTEBECIONode prototype) {
        super(prototype);
    }

    public NodeState getStateEnum() {
        return state;
    }

    public void setState(NodeState state) {
        this.state = state;
    }

    public @Nullable CondensateList getRequiredCondensateSimple() {
        return requiredCondensate;
    }

    public void setRequiredCondensate(@Nullable CondensateList requiredCondensate) {
        this.requiredCondensate = requiredCondensate;
    }

    public @Nullable CondensateList getConsumedCondensateSimple() {
        return consumedCondensate;
    }

    public void setConsumedCondensate(@Nullable CondensateList consumedCondensate) {
        this.consumedCondensate = consumedCondensate;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEBECIONode(this);
    }

    @Override
    public String[][] getDefinition() {
        return BECStructureDefinitions.BEC_IO_NODE;
    }

    @Override
    public IStructureDefinition<MTEBECIONode> compile(String[][] definition) {
        structure.addCasing('A', CoherencePreservingPlasmaConduit);
        structure.addCasing('B', ElectromagneticallyIsolatedCasing)
            .withHatches(1, 32, Arrays.asList(InputBus, OutputBus, NaniteHatch.INSTANCE, ControllerHatch.INSTANCE));
        structure.addCasing('C', FineStructureConstantManipulator);
        structure.addCasing('D', ConflictInducementCasing);
        structure.addCasing('E', PeaceEnforcementCasing);
        structure.addCasing('F', CondensateTransformativeCoil);
        structure.addCasing('G', CondensateGuidanceCoil);
        structure.addCasing('H', ElectromagneticWaveguide);
        structure.addCasing('1', FineStructureConstantManipulator)
            .withHatches(2, 1, List.of(IONodeLineOfSightHatch.INSTANCE));

        return structure.buildStructure(definition);
    }

    @Override
    public void clearHatches() {
        super.clearHatches();

        // These hatches register outside addIfSmartInput, so they need their crafting icon dropped here.
        clearCraftingIcons(naniteDetectors);
        naniteDetectors.clear();
        clearCraftingIcons(controllerHatches);
        controllerHatches.clear();

        if (losHatch != null) {
            losHatch.setOwner(null);
            losHatch = null;
        }
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        StructureWrapperTooltipBuilder<MTEBECIONode> tt = new StructureWrapperTooltipBuilder<>(structure);

        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.bec_io_node"))
            .addMarkdown(new ResourceLocation(Mods.ModIDs.GREG_TECH, "bec/ionode"));

        // spotless:off
        tt.beginStructureBlock(7, 23, 13, true)
            .addController(StatCollector.translateToLocal("GT5U.tooltip.bec-ionode.controller-pos"))
            .addCasing("94", CoherencePreservingPlasmaConduit.getLocalizedName(), false)
            .addCasing("88", ConflictInducementCasing.getLocalizedName(), false)
            .addCasing("56", ElectromagneticWaveguide.getLocalizedName(), false)
            .addCasing("18-48", ElectromagneticallyIsolatedCasing.getLocalizedName(), false)
            .addCasing("44", FineStructureConstantManipulator.getLocalizedName(), false)
            .addCasing("44", CondensateTransformativeCoil.getLocalizedName(), false)
            .addCasing("32", PeaceEnforcementCasing.getLocalizedName(), false)
            .addCasing("20", CondensateGuidanceCoil.getLocalizedName(), false)
            .addMiscHatch("0+", StatCollector.translateToLocal("GT5U.MBTT.NaniteTierDetectorHatch"), StatCollector.translateToLocal("GT5U.tooltip.bec-ionode.hatch-pos"), 1)
            .addMiscHatch("0+", StatCollector.translateToLocal("GT5U.MBTT.TeleportationControllerHatch"), StatCollector.translateToLocal("GT5U.tooltip.bec-ionode.hatch-pos"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("GT5U.tooltip.bec-ionode.hatch-pos"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("GT5U.tooltip.bec-ionode.hatch-pos"), 1)
            .addMiscHatch("1", StatCollector.translateToLocal("GT5U.MBTT.LineOfSightHatch"), StatCollector.translateToLocal("GT5U.tooltip.bec-ionode.los-hatch-pos"), 2)
            .toolTipFinisher();
        return tt;
        //spotless:on
    }

    @Override
    public ITexture getCasingTexture() {
        return CoherencePreservingPlasmaConduit.getCasingTexture();
    }

    @Override
    protected ITexture getActiveTexture() {
        return TextureFactory.builder()
            .addIcon(BlockIcons.BEC_IONODE_ACTIVE)
            .extFacing()
            .glow()
            .build();
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return TecTechRecipeMaps.condensateAssemblingRecipes;
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    protected void declareKnobs(KnobList knobs) {
        knobs.add(ASSEMBLER_VOLTAGE, this::getAssemblerVoltage)
            .add(PARALLEL, this::getControllerMaxParallel);
    }

    private long getAssemblerVoltage() {
        final MTEBECAssembler assembler = getAssembler();
        return GTUtility.roundUpVoltage(assembler == null ? 0 : assembler.getMaxInputEu());
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        return new OverclockCalculator().setEUt(knobs.get(ASSEMBLER_VOLTAGE))
            .setAmperage(1)
            .setUnlimitedTierSkips()
            .setNoOverclock(true)
            .setParallel(knobs.get(PARALLEL));
    }

    // `powerPanelMaxParallel` of the node doesn't apply to the parallel of the controller
    @Override
    protected int getPowerPanelParallelLimit() {
        return Integer.MAX_VALUE;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Override
            protected @NotNull CheckRecipeResult onRecipeStart(@NotNull GTRecipe recipe) {
                setCurrentRecipe(recipe);

                return super.onRecipeStart(recipe);
            }

            private static final CheckRecipeResult NOT_ENOUGH_PARALLELS = SimpleCheckRecipeResult
                .ofFailure("not_enough_parallels");

            @Override
            protected @NotNull CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                double parallels = recipe.maxParallelCalculatedByInputs(
                    MTEBECIONode.this.getControllerMaxParallel(),
                    this.inputFluids,
                    this.inputItems);

                if (parallels >= minParallelParameter.getValue()) {
                    return CheckRecipeResultRegistry.SUCCESSFUL;
                } else {
                    return NOT_ENOUGH_PARALLELS;
                }
            }
        };
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        super.stopMachine(reason);

        clearCurrentRecipe();
    }

    @Override
    public void outputAfterRecipe_EM() {
        super.outputAfterRecipe_EM();

        clearCurrentRecipe();
    }

    @Override
    protected void notAllowedToWork_stopMachine_EM() {

    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    private @Nullable MTEBECAssembler getAssembler() {
        IGregTechTileEntity igte = getBaseMetaTileEntity();

        if (igte == null || igte.isDead()) return null;

        if (!GTUtility.isServer()) return null;

        if (losHatch == null) return null;

        var connection = losHatch.getConnectedHatch();

        if (connection == null) return null;

        if (!(connection.getOwner() instanceof MTEBECAssembler assembler2)) return null;

        return assembler2;
    }

    private static final CheckRecipeResult NO_ASSEMBLER = SimpleCheckRecipeResult.ofFailure("no_bec_assembler");

    @Override
    protected @NotNull CheckRecipeResult checkProcessing_EM() {
        if (getAssembler() == null) {
            return NO_ASSEMBLER;
        }

        return super.checkProcessing_EM();
    }

    @Override
    protected void setEnergyUsage(ProcessingLogic processingLogic) {
        super.setEnergyUsage(processingLogic);

        // Defer the EU/t consumption to the assembler. We allow the ProcessingLogic to set this multi's EU/t, then
        // reset it and pass the number along to the assembler.
        assemblerEUt = -lEUt;
        lEUt = 0;
    }

    private void setCurrentRecipe(@Nullable GTRecipe recipe) {
        this.requiredCondensate = new CondensateList();
        this.consumedCondensate = new CondensateList();

        this.parallelRecipesInProgress = processingLogic.getCurrentParallels();

        // noinspection DataFlowIssue
        for (FluidStack stack : recipe.getMetadata(GTRecipeConstants.CONDENSATE_INPUT)) {
            this.requiredCondensate.addTo(stack.getFluid(), stack.amount * (long) this.parallelRecipesInProgress);
        }

        this.requiredNanites = recipe.getMetadata(GTRecipeConstants.NANITE_TIERS);
        assert this.requiredNanites != null;
        loadRequiredNanites(recipe.mDuration, Arrays.asList(this.requiredNanites));

        state = NodeState.Crafting;

        if (losHatch != null) {
            losHatch.setBeamActive(true);
        }
    }

    private void clearCurrentRecipe() {
        requiredCondensate = null;
        requiredNanites = null;
        recipeSteps = null;
        parallelRecipesInProgress = 0;
        assemblerEUt = 0;
        state = NodeState.Idle;
        setRequiredTier(null);

        if (losHatch != null) {
            losHatch.setBeamActive(false);
        }
    }

    @Nonnegative
    public long getAssemblerEUt() {
        return this.assemblerEUt;
    }

    public boolean isPowered() {
        return this.powered;
    }

    public void setPowered(boolean powered) {
        this.powered = powered;
    }

    public void setRequiredTier(NaniteTier tier) {
        this.requiredTier = tier;

        Iterator<MTEHatchNaniteDetector> iter = this.naniteDetectors.iterator();

        while (iter.hasNext()) {
            MTEHatchNaniteDetector naniteDetector = iter.next();

            if (naniteDetector == null || !naniteDetector.isValid()) {
                iter.remove();
                continue;
            }

            naniteDetector.setRequiredTier(this.requiredTier);
        }
    }

    /// Divides the duration into roughly equal chunks so that we can easily determine which step we're in, given a
    /// specific tick (see [#getCurrentStep()])
    private void loadRequiredNanites(int duration, List<NaniteTier> tiers) {
        IntDivisionIterator iter = new IntDivisionIterator(duration, tiers.size());
        Iterator<NaniteTier> nanites = tiers.iterator();

        this.recipeSteps = new ArrayList<>();

        int current = 0;
        int index = 0;

        for (Pair<Integer, NaniteTier> step : oneshot(zip(iter, nanites))) {
            this.recipeSteps.add(new RecipeStep(step.right(), current, current + step.left(), index++));

            current += step.left();
        }

        setRequiredTier(this.recipeSteps.get(0).nanite);
    }

    private RecipeStep getCurrentStep() {
        if (this.recipeSteps == null) return null;

        for (RecipeStep step : this.recipeSteps) {
            if (step.start <= this.mProgresstime && this.mProgresstime < step.end) return step;
        }

        return null;
    }

    private RecipeStep getNextProgressGate(NaniteTier providedTier) {
        RecipeStep step = getCurrentStep();

        if (step == null || providedTier == null) return null;

        int index = step.index;

        while (this.recipeSteps.get(index).nanite.tier <= providedTier.tier) {
            index++;

            if (index >= this.recipeSteps.size()) return null;
        }

        return this.recipeSteps.get(index);
    }

    /// Finds the first step after the current one that requires a different nanite than the current step. Consecutive
    /// steps using the same nanite are skipped, so the returned step is where the required nanite actually changes.
    /// Returns null when idle or when the current nanite is required for the remainder of the recipe.
    private @Nullable RecipeStep getNextNaniteSwitch() {
        RecipeStep step = getCurrentStep();

        if (step == null) return null;

        for (int i = step.index + 1; i < this.recipeSteps.size(); i++) {
            RecipeStep next = this.recipeSteps.get(i);

            if (next.nanite != step.nanite) return next;
        }

        return null;
    }

    private static final ShutDownReason CLOGGED = SimpleShutDownReason.ofCritical("bec_clogged");

    @Override
    protected void incrementProgressTime() {
        RecipeStep step = getCurrentStep();

        // sanity check, these first four should never happen
        if (step == null) {
            state = NodeState.InternalError;
            return;
        }

        this.requiredTier = step.nanite;

        if (this.requiredTier == null) {
            state = NodeState.InternalError;
            return;
        }

        if (this.requiredCondensate == null) {
            state = NodeState.InternalError;
            return;
        }

        if (this.consumedCondensate == null) {
            state = NodeState.InternalError;
            return;
        }

        var assembler = getAssembler();

        // Assembler is missing or not running
        if (assembler == null || assembler.mMaxProgresstime <= 0) {
            state = NodeState.AssemblerOffline;
            return;
        }

        // Assembler can't deliver enough power; stall crafting
        if (!this.powered) {
            state = NodeState.Unpowered;
            return;
        }

        NaniteTier providedTier = assembler.getCurrentNaniteTier();
        int availableNanites = assembler.getAvailableNanites();

        // if the provided tier is insufficient; do nothing
        if (providedTier == null || providedTier.tier < this.requiredTier.tier) {
            state = NodeState.NaniteTierTooLow;
            return;
        }

        // if any controllers want the multi to pause immediately, then pause
        for (var controller : this.controllerHatches) {
            if (controller.getControl() != Control.PAUSE) continue;
            if (controller.getPauseMode() == PauseMode.PAUSE_INSTANT) {
                if (controller.receivingSignal()) {
                    state = NodeState.PausedImmediate;
                    return;
                }
            }
        }

        this.slowdowns = assembler.getSlowdowns(requiredCondensate.keySet());

        int parallelsDivisor = this.parallelRecipesInProgress;
        int aboveTierDivisor = 1 << Math.abs(this.requiredTier.tier - providedTier.tier);
        int slowdownDivisor = Math.max(this.slowdowns + 1, this.speedDivisorParameter.getValue());

        int divisor = mulSafe(mulSafe(parallelsDivisor, aboveTierDivisor), slowdownDivisor);

        this.subtickCounter += availableNanites;

        int fullTicks = this.subtickCounter / divisor;

        this.subtickCounter -= fullTicks * divisor;

        // If we don't use nextProgress we're wasting the ticks acrued from subtickCounter, but there's no good way to
        // prevent that. It just means the process will be slower by a tick or two if it gets paused.
        int nextProgress = this.mProgresstime + fullTicks;

        RecipeStep nextGate = getNextProgressGate(providedTier);

        // if one of the succeeding steps cannot run with the current nanite tier, the multi cannot proceed past it
        if (nextGate != null) {
            if (nextProgress == nextGate.start) {
                state = NodeState.NaniteTierTooLow;
            }

            nextProgress = Math.min(nextProgress, nextGate.start);
        }

        boolean shouldPauseStep = false;

        for (var controller : this.controllerHatches) {
            if (controller.getControl() != Control.PAUSE) continue;
            if (controller.getPauseMode() == MTEHatchIONodeController.PauseMode.PAUSE_STEP) {
                if (controller.receivingSignal()) {
                    shouldPauseStep = true;
                    break;
                }
            }
        }

        // Check if the multi should pause on the next step.
        // This means that the multi should either:
        // 1. jump to the next step's t=0 time, or
        // 2. do nothing if we're already at a t=0 time
        if (shouldPauseStep) {
            if (this.mProgresstime == step.start) {
                state = NodeState.PausedStep;
                return;
            }

            RecipeStep nextStep = GTDataUtils.getIndexSafe(recipeSteps, step.index + 1);

            // nextStep == null when we're in the last step
            if (nextStep != null) {
                nextProgress = Math.min(nextProgress, nextStep.start);
            }
        }

        // This has to be done after the step pausing logic, to prevent erroneous clogging shutdowns
        // We can safely stop the machine here because we only get to this point if we're incrementing the progress
        // (subtick or otherwise).
        if (this.slowdowns > 3) {
            this.stopMachine(CLOGGED);
            return;
        }

        for (var required : this.requiredCondensate.object2LongEntrySet()) {
            long remainingCondensate = required.getLongValue() - this.consumedCondensate.getLong(required.getKey());

            if (remainingCondensate == 0) continue;

            IAEFluidStack toConsume = AEFluidStack.create(new FluidStack(required.getKey(), 1))
                .setStackSize(remainingCondensate);

            assembler.drainCondensate(toConsume);

            long consumed = remainingCondensate - toConsume.getStackSize();

            this.consumedCondensate.addTo(required.getKey(), consumed);
        }

        this.mProgresstime = nextProgress;
        this.state = NodeState.Crafting;

        if (this.mProgresstime >= this.mMaxProgresstime) {
            // Recipe has finished, check if there's any missing condensate and fail if so
            for (var required : this.requiredCondensate.object2LongEntrySet()) {
                long remainingCondensate = required.getLongValue() - this.consumedCondensate.getLong(required.getKey());

                if (remainingCondensate > 0) {
                    stopMachine(
                        new ReasonMissingCondensate(
                            AEFluidStack.create(new FluidStack(required.getKey(), 1))
                                .setStackSize(remainingCondensate)));
                    return;
                }
            }
        } else {
            RecipeStep nextStep = getCurrentStep();
            if (nextStep == null) {
                state = NodeState.InternalError;
                return;
            }
            setRequiredTier(nextStep.nanite);
        }
    }

    @Override
    protected boolean connectsToNetwork() {
        return false;
    }

    @Override
    public void onUnload() {
        super.onUnload();

        if (GTUtility.isServer()) {
            if (losHatch != null) {
                // Disconnect the peer from our side. Avoid calling disconnectImpl on losHatch itself
                // since its TE may also be unloading.
                var connected = losHatch.getConnectedHatch();
                if (connected != null) {
                    connected.disconnectImpl();
                }
                losHatch.setOwner(null);
                losHatch = null;
            }
        }
    }

    private float getProcessingSpeed() {
        if (parallelRecipesInProgress == 0) return 0;

        MTEBECAssembler assembler = getAssembler();

        NaniteTier providedTier = assembler == null ? null : assembler.getCurrentNaniteTier();
        int availableNanites = assembler == null ? 0 : assembler.getAvailableNanites();

        int parallelsDivisor = this.parallelRecipesInProgress;
        int aboveTierDivisor = this.requiredTier == null || providedTier == null ? 1
            : (1 << Math.abs(this.requiredTier.tier - providedTier.tier));
        int slowdownDivisor = Math.max(this.slowdowns + 1, this.speedDivisorParameter.getValue());

        return availableNanites / (float) parallelsDivisor / (float) aboveTierDivisor / (float) slowdownDivisor;
    }

    protected int getControllerMaxParallel() {
        int maxParallel = this.maxParallel;

        int overrideMaxParallel = 0;

        for (var controller : this.controllerHatches) {
            if (controller.getControl() != Control.PARALLEL) continue;

            int parallel = controller.getParallel();
            overrideMaxParallel = addSafe(overrideMaxParallel, parallel);
        }

        if (overrideMaxParallel != 0) maxParallel = overrideMaxParallel;

        return maxParallel;
    }

    @OCMethod
    public @Nullable CondensateList getRequiredCondensate() {
        return requiredCondensate != null ? requiredCondensate.clone() : null;
    }

    @OCMethod
    public @Nullable CondensateList getConsumedCondensate() {
        return consumedCondensate != null ? consumedCondensate.clone() : null;
    }

    @OCMethod
    public @Nullable NaniteTier getProvidedTier() {
        MTEBECAssembler assembler = getAssembler();

        return assembler == null ? null : assembler.getCurrentNaniteTier();
    }

    @OCMethod
    public @Nullable NaniteTier getRequiredTier() {
        return requiredTier;
    }

    /// The nanite that will be required once the current nanite's steps are finished, or null if the current nanite is
    /// required until the recipe completes (or nothing is running).
    @OCMethod
    public @Nullable NaniteTier getNextNaniteTier() {
        RecipeStep next = getNextNaniteSwitch();

        return next == null ? null : next.nanite;
    }

    /// The progress (in ticks) at which the required nanite changes to [#getNextNaniteTier()], or -1 if it never does.
    @OCMethod
    public int getNextNaniteSwitchProgress() {
        RecipeStep next = getNextNaniteSwitch();

        return next == null ? -1 : next.start;
    }

    @OCMethod
    public int getAvailableNanites() {
        MTEBECAssembler assembler = getAssembler();

        return assembler == null ? 0 : assembler.getAvailableNanites();
    }

    @OCMethod
    public int getSlowdowns() {
        return slowdowns;
    }

    @OCMethod
    public int getParallelRecipesInProgress() {
        return parallelRecipesInProgress;
    }

    @OCMethod
    public int getMinParallel() {
        return minParallelParameter.getValue();
    }

    @OCMethod
    public int getMaxParallel() {
        return maxParallel;
    }

    @OCMethod
    public int getManualSlowdown() {
        return speedDivisorParameter.getValue();
    }

    @OCMethod
    public List<RecipeStep> getRecipeSteps() {
        return new ArrayList<>(recipeSteps);
    }

    @OCMethod
    public String getState() {
        return switch (state) {
            case Idle -> "idle";
            case Unpowered -> "unpowered";
            case AssemblerOffline -> "assembler-offline";
            case NaniteTierTooLow -> "nanite-tier-too-low";
            case PausedStep -> "paused-step";
            case PausedImmediate -> "paused-immediate";
            case Crafting -> "crafting";
            case InternalError -> "internal-error";
        };
    }

    @OCMethod
    public void setMinParallel(int minParallel) {
        this.minParallelParameter.setValue(minParallel);
    }

    @OCMethod
    public void setMaxParallel(int maxParallel) {
        this.maxParallel = maxParallel;
    }

    @OCMethod
    public void setSpeedDivisor(int speedDivisor) {
        this.speedDivisorParameter.setValue(Math.max(1, speedDivisor));
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEBECIONodeGui(this);
    }

    @Override
    public boolean hasRunningText() {
        return false;
    }

    @Override
    public String generateCurrentRecipeInfoString() {
        StringBuffer ret = new StringBuffer(StatCollector.translateToLocal("GT5U.gui.text.progress"));
        ret.append(" ");
        ret.append(mProgresstime);
        ret.append(" / ");
        ret.append(mMaxProgresstime);
        ret.append(" (");

        numberFormat.setMinimumFractionDigits(1);
        numberFormat.setMaximumFractionDigits(1);
        numberFormat.format((double) mProgresstime / mMaxProgresstime * 100, ret);
        ret.append("%");
        numberFormat.setMinimumFractionDigits(0);
        numberFormat.setMaximumFractionDigits(2);

        ret.append(")");

        return ret.toString();
    }

    private static int saveNanite(NaniteTier tier) {
        return tier == null ? -1 : tier.getMaterial().mMetaItemSubID;
    }

    private static NaniteTier loadNanite(int id) {
        return NaniteTier.fromMaterial(GTDataUtils.getIndexSafe(GregTechAPI.sGeneratedMaterials, id));
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setInteger("maxParallel", getControllerMaxParallel());
        tag.setFloat("speed", getProcessingSpeed());
        tag.setInteger("slowdowns", slowdowns);
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        list.add(StatCollector.translateToLocalFormatted("GT5U.chat.bec-max-parallel", tag.getInteger("maxParallel")));
        list.add(StatCollector.translateToLocalFormatted("GT5U.chat.bec-processing-speed", tag.getFloat("speed")));
        list.add(StatCollector.translateToLocalFormatted("GT5U.chat.bec-slowdowns", tag.getInteger("slowdowns")));
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);

        if (requiredNanites != null) {
            aNBT.setInteger("naniteCount", requiredNanites.length);

            for (int i = 0; i < requiredNanites.length; i++) {
                aNBT.setInteger("nanite" + i, saveNanite(requiredNanites[i]));
            }
        }

        if (requiredCondensate != null) {
            aNBT.setTag("required", requiredCondensate.saveToNBT());
        }

        if (consumedCondensate != null) {
            aNBT.setTag("consumed", consumedCondensate.saveToNBT());
        }

        if (recipeSteps != null) {
            NBTTagList steps = new NBTTagList();
            aNBT.setTag("steps", steps);

            for (RecipeStep step : recipeSteps) {
                NBTTagCompound tag = new NBTTagCompound();
                steps.appendTag(tag);

                tag.setInteger("nanite", saveNanite(step.nanite));
            }
        }

        aNBT.setInteger("parallels", parallelRecipesInProgress);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);

        int count = aNBT.getInteger("naniteCount");

        requiredNanites = new NaniteTier[count];

        for (int i = 0; i < count; i++) {
            requiredNanites[i] = loadNanite(aNBT.getInteger("nanite" + i));
        }

        if (aNBT.hasKey("required")) {
            requiredCondensate = new CondensateList();
            requiredCondensate.loadFromNBT(aNBT.getCompoundTag("required"));
        } else {
            requiredCondensate = null;
        }

        if (aNBT.hasKey("consumed")) {
            consumedCondensate = new CondensateList();
            consumedCondensate.loadFromNBT(aNBT.getCompoundTag("consumed"));
        } else {
            consumedCondensate = null;
        }

        if (aNBT.hasKey("steps")) {
            NBTTagList steps = aNBT.getTagList("steps", NBT.TAG_COMPOUND);

            recipeSteps = new ArrayList<>();

            List<NaniteTier> tiers = new ArrayList<>();

            // noinspection unchecked
            for (NBTTagCompound tag : (List<NBTTagCompound>) (List<?>) steps.tagList) {
                tiers.add(loadNanite(tag.getInteger("nanite")));
            }

            loadRequiredNanites(mMaxProgresstime, tiers);
        } else {
            recipeSteps = null;
        }

        parallelRecipesInProgress = aNBT.getInteger("parallels");
    }

    /**
     * A deterministic division algorithm that splits an int up into properly rounded chunks, such that the sum of each
     * chunk equals the original number. Rounding will be performed as equally as possible.
     */
    public static class IntDivisionIterator implements IntIterator {

        public int remaining, divisor, counter, sum;

        public IntDivisionIterator(int total, int divisor) {
            this.remaining = total;
            this.divisor = divisor;
            this.counter = 0;
            this.sum = 0;
        }

        @Override
        public int nextInt() {
            if (remaining == 0) return 0;

            int value = peek();

            remaining -= value;
            sum += value;
            counter++;

            return value;
        }

        public int peek() {
            int bucketsLeft = divisor - counter;

            if (bucketsLeft == 0) return 0;

            if (bucketsLeft == 1) {
                return remaining;
            } else {
                return Math.round(remaining / (float) (divisor - counter));
            }
        }

        @Override
        public boolean hasNext() {
            return remaining > 0;
        }
    }

    public enum NaniteHatch implements IHatchElement<MTEBECIONode> {

        INSTANCE("GT5U.MBTT.NaniteTierDetectorHatch");

        private final String name;

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return Collections.singletonList(MTEHatchNaniteDetector.class);
        }

        NaniteHatch(String name) {
            this.name = name;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(name);
        }

        @Override
        public String getDescriptionLangKey() {
            return name;
        }

        @Override
        public long count(MTEBECIONode self) {
            return self.naniteDetectors.size();
        }

        @Override
        public IGTHatchAdder<MTEBECIONode> adder() {
            return (self, igtme, id) -> {
                IMetaTileEntity imte = igtme.getMetaTileEntity();

                if (imte instanceof MTEHatchNaniteDetector hatch) {
                    hatch.updateTexture(id);
                    hatch.updateCraftingIcon(self.getMachineCraftingIcon(), self.getBaseMetaTileEntity());

                    self.naniteDetectors.add(hatch);
                    hatch.setRequiredTier(self.requiredTier);

                    return true;
                } else {
                    return false;
                }
            };
        }
    }

    public enum ControllerHatch implements IHatchElement<MTEBECIONode> {

        INSTANCE("GT5U.MBTT.TeleportationControllerHatch");

        private final String name;

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return Collections.singletonList(MTEHatchIONodeController.class);
        }

        ControllerHatch(String name) {
            this.name = name;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(name);
        }

        @Override
        public String getDescriptionLangKey() {
            return name;
        }

        @Override
        public long count(MTEBECIONode self) {
            return self.controllerHatches.size();
        }

        @Override
        public IGTHatchAdder<MTEBECIONode> adder() {
            return (self, igtme, id) -> {
                IMetaTileEntity imte = igtme.getMetaTileEntity();

                if (imte instanceof MTEHatchIONodeController hatch) {
                    hatch.updateTexture(id);
                    hatch.updateCraftingIcon(self.getMachineCraftingIcon(), self.getBaseMetaTileEntity());

                    self.controllerHatches.add(hatch);

                    return true;
                } else {
                    return false;
                }
            };
        }
    }

    public enum IONodeLineOfSightHatch implements IHatchElement<MTEBECIONode> {

        INSTANCE("GT5U.MBTT.LineOfSightHatch");

        private final String name;

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return List.of(MTEHatchLoS.class);
        }

        IONodeLineOfSightHatch(String name) {
            this.name = name;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(name);
        }

        @Override
        public String getDescriptionLangKey() {
            return name;
        }

        @Override
        public long count(MTEBECIONode self) {
            return self.losHatch != null ? 1 : 0;
        }

        @Override
        public IGTHatchAdder<MTEBECIONode> adder() {
            return (self, igtme, id) -> {
                IMetaTileEntity imte = igtme.getMetaTileEntity();

                if (self.losHatch == null && imte instanceof MTEHatchLoS hatch) {
                    hatch.updateTexture(id);
                    hatch.updateCraftingIcon(self.getMachineCraftingIcon(), self.getBaseMetaTileEntity());
                    hatch.setOwner(self);

                    self.addIfSmartInput(hatch);
                    self.losHatch = hatch;

                    MTEHatchLoS other = hatch.getConnectedHatch();
                    if (other != null && other.getOwner() instanceof MTEBECAssembler assembler) {
                        assembler.getIONodes(true);
                    }

                    return true;
                } else {
                    return false;
                }
            };
        }
    }

    @Override
    public void initParameters() {
        minParallelParameter = new IntegerParameter(
            1,
            "GT5U.gui.text.bec-min-parallels",
            MIN_PARALLEL_PARAMETER,
            () -> 1,
            () -> Integer.MAX_VALUE);
        maxParallelParameter = new IntegerParameter(
            maxParallel,
            "GT5U.gui.text.bec-max-parallels",
            MAX_PARALLEL_PARAMETER,
            () -> 1,
            () -> Integer.MAX_VALUE) {

            @Override
            public Integer getValue() {
                return getMaxParallel();
            }

            @Override
            public void setValue(Integer value) {
                setMaxParallel(value);
            }
        };
        speedDivisorParameter = new SpeedDivisorParameter(
            1,
            "GT5U.gui.text.bec-speed-divisor",
            SPEED_DIVISOR_PARAMETER,
            () -> 1,
            () -> Integer.MAX_VALUE);
    }

    @Override
    public void loadLegacyParameters(NBTTagCompound nbt) {}

    @Override
    public List<Parameter<?, ?>> getParameters() {
        return List.of(minParallelParameter, maxParallelParameter, speedDivisorParameter);
    }

    private class SpeedDivisorParameter extends IntegerParameter {

        public SpeedDivisorParameter(Integer value, String langKey, String nbtKey, Supplier<Integer> min,
            Supplier<Integer> max, Object... langArgs) {
            super(value, langKey, nbtKey, min, max, langArgs);
        }

        @Override
        public void setValue(Integer value) {
            super.setValue(value);

            // Reset the subtick counter to avoid tick accumulation exploits (set speed divisor high, put first step
            // nanite, wait, set speed divisor low - finishes recipe on next tick).
            MTEBECIONode.this.subtickCounter = 0;
        }
    }
}
