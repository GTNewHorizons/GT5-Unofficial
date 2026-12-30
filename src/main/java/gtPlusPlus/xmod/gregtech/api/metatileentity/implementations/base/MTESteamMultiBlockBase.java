package gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.enums.GTValues.V;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTUtility.validMTEList;
import static mcp.mobius.waila.api.SpecialChars.GREEN;
import static mcp.mobius.waila.api.SpecialChars.RED;
import static mcp.mobius.waila.api.SpecialChars.RESET;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import gregtech.GTMod;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TieredVariant;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.IOutputBus;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.logic.spec.Behaviour;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.logic.spec.Stat;
import gregtech.api.logic.spec.StatTotals;
import gregtech.api.logic.spec.Stats;
import gregtech.api.logic.spec.Survey;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.metatileentity.implementations.MTEHatchVoidBus;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.modularui2.GTGuiTheme;
import gregtech.api.modularui2.GTGuiThemes;
import gregtech.api.recipe.EnergyLines;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GTWaila;
import gregtech.api.util.HatchElementBuilder;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.api.util.tooltip.TooltipHelper;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.gui.modularui.multiblock.base.MTESteamMultiBlockBaseGui;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchSteamBusInput;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchSteamBusOutput;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

public abstract class MTESteamMultiBlockBase<T extends MTESteamMultiBlockBase<T>>
    extends MTEExtendedPowerMultiBlockBase<T> implements ICasingTextureProvider {

    public ArrayList<MTEHatchSteamBusInput> mSteamInputs = new ArrayList<>();
    public ArrayList<MTEHatchOutputBus> mSteamOutputs = new ArrayList<>();
    public ArrayList<MTEHatchCustomFluidBase> mSteamInputFluids = new ArrayList<>();

    public static final Casings bronzeCasing = Casings.BronzePlatedBricks;
    public static final Casings steelCasing = Casings.SolidSteelMachineCasing;

    /**
     * A single-block steam machine runs at {@code SINGLE_BLOCK_FACTOR} times the EU/t and the duration of the recipe.
     * The tooltip lines of the steam stats compare the bronze tier with a single-block bronze machine.
     */
    private static final double SINGLE_BLOCK_FACTOR = 2;
    private static final double DURATION_PER_TIER = 1.6;
    private static final double EU_USAGE_PER_TIER = 1.25;

    public static final MachineSpec<?> SPEC = MachineSpec
        .<MTESteamMultiBlockBase<?>>machineBuilder(MTESteamMultiBlockBase.class)
        .withoutEnergyHatches()
        .knob(Knobs.STEAM_TIER, MTESteamMultiBlockBase::getTieredVariant)
        .voltage((machine, knobs) -> V[machine.getTierRecipes()])
        // the parallel helper runs a parallel only when the calculator has an amp for the parallel
        .amperagePerParallel()
        .noAmperageOverclocks()
        .hidden(
            stats -> stats.noTierSkips()
                .requires(
                    "gt.spec.steam.recipe_voltage",
                    (machine, knobs, recipe) -> V[machine.getTierRecipes()] >= recipe.mEUt
                        ? CheckRecipeResultRegistry.SUCCESSFUL
                        : CheckRecipeResultRegistry.insufficientPower(recipe.mEUt)))
        .neiRecipeView(
            machine -> StatCollector.translateToLocal("GT5U.nei.display.steam_variant." + TieredVariant.BRONZE),
            EnergyLines.STEAM)
        .build();

    /** The parent spec of the steam machines with a speed and a steam usage for each {@link Knobs#STEAM_TIER}. */
    protected static final MachineSpec<?> TIERED_SPEC = MachineSpec
        .<MTESteamMultiBlockBase<?>>machineBuilder(MTESteamMultiBlockBase.class, SPEC)
        .pinParallelBudget()
        .hidden(Stats::noOverclocks)
        .parallels(8)
        .add(new SteamSpeed())
        .add(new SteamUsage())
        .showInWaila(Knobs.STEAM_TIER)
        .buildParent();

    public MTESteamMultiBlockBase(String aName) {
        super(aName);
    }

    public MTESteamMultiBlockBase(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public abstract String getMachineType();

    public abstract int getTierRecipes();

    /**
     * Returns true when the structure is partially tier-2
     * affects textures and gui, not actual tier
     */
    protected abstract boolean isHighPressure();

    protected Casings getCurrentCasing() {
        return isHighPressure() ? steelCasing : bronzeCasing;
    }

    protected int getCasingTextureId() {
        return getCurrentCasing().textureId;
    }

    /**
     * Front-face active overlay icon. Must be implemented by every steam multi.
     */
    protected abstract IIconContainer getActiveOverlay();

    /**
     * Front-face inactive overlay icon. Must be implemented by every steam multi.
     */
    protected abstract IIconContainer getInactiveOverlay();

    /**
     * Glow layer shown only when active.
     */
    protected abstract IIconContainer getActiveGlowOverlay();

    /**
     * Glow layer shown only when disabled.
     */
    protected abstract IIconContainer getInactiveGlowOverlay();

    /**
     * Builds the texture array from the overlay hooks above, using the correct tier
     * casing automatically. Subclasses no longer need to override getTexture().
     */
    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            getInactiveOverlay(),
            getInactiveGlowOverlay(),
            getActiveOverlay(),
            getActiveGlowOverlay());
    }

    @Override
    public ITexture getCasingTexture() {
        return getCurrentCasing().getCasingTexture();
    }

    /**
     * Updates all steam hatch textures to match the current casing tier.
     * Call at the end of checkMachine() once the tier has been determined.
     */
    protected void updateHatchTexture() {
        int id = getCasingTextureId();
        for (MTEHatch h : mSteamInputs) h.updateTexture(id);
        for (MTEHatch h : mSteamOutputs) h.updateTexture(id);
        for (MTEHatch h : mSteamInputFluids) h.updateTexture(id);
        for (MTEHatch h : mInputHatches) h.updateTexture(id);
        for (MTEHatch h : mOutputHatches) h.updateTexture(id);
    }

    @Override
    public GTGuiTheme getGuiTheme() {
        return GTGuiThemes.TIERED_VARIANTS.get(getTieredVariant());
    }

    @Override
    public TieredVariant getTieredVariant() {
        return isHighPressure() ? TieredVariant.STEEL : TieredVariant.BRONZE;
    }

    public ArrayList<FluidStack> getAllSteamStacks() {
        ArrayList<FluidStack> aFluids = new ArrayList<>();
        FluidStack aSteam = Materials.Steam.getGas(1);
        for (FluidStack aFluid : this.getStoredFluids()) {
            if (aFluid.isFluidEqual(aSteam)) {
                aFluids.add(aFluid);
            }
        }
        return aFluids;
    }

    public int getTotalSteamStored() {
        int aSteam = 0;
        for (FluidStack aFluid : getAllSteamStacks()) {
            aSteam += aFluid.amount;
        }
        return aSteam;
    }

    public int getTotalSteamCapacity() {
        int aSteam = 0;
        for (MTEHatchCustomFluidBase tHatch : validMTEList(mSteamInputFluids)) {
            aSteam += tHatch.getRealCapacity();
        }
        return aSteam;
    }

    public boolean tryConsumeSteam(int aAmount) {
        if (getTotalSteamStored() <= 0) {
            return false;
        } else {
            return this.depleteInput(Materials.Steam.getGas(aAmount));
        }
    }

    @Override
    public int getMaxEfficiency(ItemStack arg0) {
        return 0;
    }

    @Override
    public void onPostTick(final IGregTechTileEntity aBaseMetaTileEntity, final long aTick) {
        if (aBaseMetaTileEntity.isServerSide()) {
            if (this.mUpdate == 1 || this.mStartUpCheck == 1) {
                // looks completely useless to me, structure check will clear the hatch anyway...
                clearHatches();
            }
        }
        super.onPostTick(aBaseMetaTileEntity, aTick);
    }

    /**
     * Called every tick the Machine runs
     */
    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (lEUt < 0) {
            long aSteamVal = computeSteamUse(-lEUt);
            if (!tryConsumeSteam((int) aSteamVal)) {
                stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                return false;
            }
        }
        return true;
    }

    public long computeSteamUse(long euPerTick) {
        return (euPerTick * 10000) / Math.max(1000, mEfficiency);
    }

    public <E> boolean addToMachineListInternal(ArrayList<E> aList, final E aTileEntity, final int aBaseCasingIndex) {
        if (aTileEntity == null) return false;

        if (aTileEntity instanceof MTEHatch mteHatch) {
            mteHatch.updateTexture(aBaseCasingIndex);
            mteHatch.updateCraftingIcon(this.getMachineCraftingIcon(), getBaseMetaTileEntity());
        }

        // Set recipe map for input hatches.
        if (aTileEntity instanceof MTEHatchInput hatch) hatch.mRecipeMap = getRecipeMap();
        if (aTileEntity instanceof MTEHatchInputBus hatch) hatch.mRecipeMap = getRecipeMap();

        if (aList.contains(aTileEntity)) return false;

        if (!aList.add(aTileEntity)) return false;
        // Register input hatches as watchers so added items/fluids push an immediate recipe check. The base's standard
        // addToMachineList normally does this via addIfSmartInput, but our custom steam hatch lists bypass it.
        if (aTileEntity instanceof IMetaTileEntity mte) addIfSmartInput(mte);
        return true;
    }

    // This function should be deprecated at some point, completely unnecessary and easy to mess up
    @Override
    public boolean addToMachineList(final IGregTechTileEntity aTileEntity, final int aBaseCasingIndex) {
        if (aTileEntity == null) return false;
        final IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;

        if (addSteamInputFluidHatch(aTileEntity, aBaseCasingIndex)) return true;
        if (addSteamBusInput(aTileEntity, aBaseCasingIndex)) return true;
        if (addSteamBusOutput(aTileEntity, aBaseCasingIndex)) return true;

        if (aMetaTileEntity instanceof MTEHatchInput inputHatch) {
            return addToMachineListInternal(mInputHatches, inputHatch, aBaseCasingIndex);
        }

        return false;
    }

    public boolean addSteamBusInput(final IGregTechTileEntity aTileEntity, final int aBaseCasingIndex) {
        if (aTileEntity == null) return false;
        final IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;

        if (aMetaTileEntity instanceof MTEHatchSteamBusInput steamBus) {
            this.resetRecipeMapForHatch(aTileEntity, getRecipeMap());
            return addToMachineListInternal(mSteamInputs, steamBus, aBaseCasingIndex);
        }

        return false;
    }

    public boolean addSteamBusOutput(final IGregTechTileEntity aTileEntity, final int aBaseCasingIndex) {
        if (aTileEntity == null) return false;
        final IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;

        if (aMetaTileEntity instanceof MTEHatchSteamBusOutput || aMetaTileEntity instanceof MTEHatchVoidBus) {
            return addToMachineListInternal(mSteamOutputs, (MTEHatchOutputBus) aMetaTileEntity, aBaseCasingIndex);
        }

        return false;
    }

    public boolean addSteamInputFluidHatch(final IGregTechTileEntity aTileEntity, final int aBaseCasingIndex) {
        if (aTileEntity == null) return false;
        final IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;

        if (aMetaTileEntity instanceof MTEHatchCustomFluidBase fluidHatch
            && fluidHatch.mLockedFluid.equals(Materials.Steam.mGas)
            && mSteamInputFluids.isEmpty()) {
            return addToMachineListInternal(mSteamInputFluids, fluidHatch, aBaseCasingIndex);
        }

        return false;
    }

    public boolean resetRecipeMapForHatch(IGregTechTileEntity aTileEntity, RecipeMap<?> aMap) {
        if (aTileEntity == null) return false;
        IMetaTileEntity meta = aTileEntity.getMetaTileEntity();
        if (meta instanceof MTEHatch hatch) return resetRecipeMapForHatch(hatch, aMap);
        return false;
    }

    public boolean resetRecipeMapForHatch(MTEHatch aTileEntity, RecipeMap<?> aMap) {
        switch (aTileEntity) {
            case null -> {
                return false;
            }
            case MTEHatchInput hatch -> {
                hatch.mRecipeMap = aMap;
                return true;
            }
            case MTEHatchInputBus hatch -> {
                hatch.mRecipeMap = aMap;
                return true;
            }
            default -> {
            }
        }
        return false;
    }

    @Override
    public boolean depleteInput(FluidStack aLiquid) {
        if (aLiquid == null) return false;
        for (MTEHatchCustomFluidBase tHatch : validMTEList(mSteamInputFluids)) {
            FluidStack tLiquid = tHatch.getFluid();
            if (tLiquid != null && tLiquid.isFluidEqual(aLiquid)) {
                tLiquid = tHatch.drain(aLiquid.amount, false);
                if (tLiquid != null && tLiquid.amount >= aLiquid.amount) {
                    tLiquid = tHatch.drain(aLiquid.amount, true);
                    return tLiquid != null && tLiquid.amount >= aLiquid.amount;
                }
            }
        }
        return false;
    }

    @Override
    public boolean depleteInput(ItemStack aStack) {
        if (GTUtility.isStackInvalid(aStack)) return false;
        FluidStack aLiquid = GTUtility.getFluidForFilledItem(aStack, true);
        if (aLiquid != null) return depleteInput(aLiquid);
        for (MTEHatchCustomFluidBase tHatch : validMTEList(mSteamInputFluids)) {
            final IGregTechTileEntity baseMetaTileEntity = tHatch.getBaseMetaTileEntity();
            ItemStack stackInSlot = baseMetaTileEntity.getStackInSlot(0);
            if (GTUtility.areStacksEqual(aStack, stackInSlot) && stackInSlot.stackSize >= aStack.stackSize) {
                baseMetaTileEntity.decrStackSize(0, aStack.stackSize);
                return true;
            }
        }
        for (MTEHatchSteamBusInput tHatch : validMTEList(mSteamInputs)) {
            final IGregTechTileEntity baseMetaTileEntity = tHatch.getBaseMetaTileEntity();
            for (int i = baseMetaTileEntity.getSizeInventory() - 1; i >= 0; i--) {
                ItemStack stackInSlot = baseMetaTileEntity.getStackInSlot(i);
                if (GTUtility.areStacksEqual(aStack, stackInSlot) && stackInSlot.stackSize >= aStack.stackSize) {
                    baseMetaTileEntity.decrStackSize(i, aStack.stackSize);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public ArrayList<FluidStack> getStoredFluidsForColor(Optional<Byte> color) {
        ArrayList<FluidStack> rList = new ArrayList<>();
        for (MTEHatchCustomFluidBase tHatch : validMTEList(mSteamInputFluids)) {
            byte hatchColor = tHatch.getBaseMetaTileEntity()
                .getColorization();
            if (color.isPresent() && hatchColor != -1 && hatchColor != color.get()) continue;
            if (tHatch.getFillableStack() != null) {
                rList.add(tHatch.getFillableStack());
            }
        }
        for (MTEHatchInput hatch : this.mInputHatches) {
            if (hatch.getFillableStack() != null) {
                byte hatchColor = hatch.getBaseMetaTileEntity()
                    .getColorization();
                if (color.isPresent() && hatchColor != -1 && hatchColor != color.get()) continue;
                rList.add(hatch.getFillableStack());
            }
        }
        return rList;
    }

    @Override
    public ArrayList<ItemStack> getStoredInputsForColor(Optional<Byte> color) {
        ArrayList<ItemStack> rList = new ArrayList<>();
        for (MTEHatchSteamBusInput tHatch : validMTEList(mSteamInputs)) {
            byte hatchColor = tHatch.getBaseMetaTileEntity()
                .getColorization();
            if (color.isPresent() && hatchColor != -1 && hatchColor != color.get()) continue;
            for (int i = tHatch.getBaseMetaTileEntity()
                .getSizeInventory() - 1; i >= 0; i--) {
                if (tHatch.getBaseMetaTileEntity()
                    .getStackInSlot(i) != null) {
                    rList.add(
                        tHatch.getBaseMetaTileEntity()
                            .getStackInSlot(i));
                }
            }
        }
        return rList;
    }

    @Override
    public List<IOutputBus> getOutputBusses() {
        List<IOutputBus> output = new ArrayList<>(mSteamOutputs.size());
        for (MTEHatchOutputBus outputBus : mSteamOutputs) {
            if (outputBus.isValid()) output.add(outputBus);
        }
        return output;
    }

    @Override
    public void updateSlots() {
        for (MTEHatchCustomFluidBase tHatch : validMTEList(mSteamInputFluids)) tHatch.updateSlots();
        for (MTEHatchSteamBusInput tHatch : validMTEList(mSteamInputs)) tHatch.updateSlots();
    }

    /*
     * With batch mode enabled (true by default from config), HP steam multi processing times get rounded and look weird
     * Setting to false makes it look normal. Steam multis can't process every tick anyway
     */
    @Override
    public boolean getDefaultBatchMode() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        mSteamInputFluids.clear();
        mSteamInputs.clear();
        mSteamOutputs.clear();
    }

    protected final void checkHasSteamInput(List<StructureError> errors) {
        if (mSteamInputFluids.isEmpty()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.missing_steam_input"));
        }
    }

    @Override
    protected final void checkHasAnyInput(List<StructureError> errors) {
        if (mSteamInputs.isEmpty() && mInputHatches.isEmpty()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.no_input"));
        }
    }

    @Override
    protected final void checkHasAnyOutput(List<StructureError> errors) {
        if (mSteamOutputs.isEmpty() && mOutputHatches.isEmpty()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.no_output"));
        }
    }

    protected final void checkHasSteamInputBus(List<StructureError> errors) {
        if (mSteamInputs.isEmpty()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.missing_steam_input_bus"));
        }
    }

    protected final void checkHasSteamOutputBus(List<StructureError> errors) {
        if (mSteamOutputs.isEmpty()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.missing_steam_output_bus"));
        }
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @Override
    protected boolean forceUseMui2() {
        return true;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTESteamMultiBlockBaseGui(this);
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currentTip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        final NBTTagCompound tag = accessor.getNBTData();

        String efficiency = RESET + StatCollector
            .translateToLocalFormatted("GT5U.waila.multiblock.status.efficiency", tag.getFloat("efficiency"));
        if (tag.getBoolean("hasProblems")) {
            currentTip
                .add(RED + StatCollector.translateToLocal("GT5U.waila.multiblock.status.has_problem") + efficiency);
        } else if (!tag.getBoolean("incompleteStructure")) {
            currentTip
                .add(GREEN + StatCollector.translateToLocal("GT5U.waila.multiblock.status.running_fine") + efficiency);
        }

        boolean isActive = tag.getBoolean("isActive");
        if (isActive) {
            long actualEnergyUsage = tag.getLong("energyUsage");
            if (actualEnergyUsage > 0) {
                currentTip.add(
                    StatCollector
                        .translateToLocalFormatted("GTPP.waila.steam.use", formatFluid(actualEnergyUsage * 20)));
            }
        }
        currentTip.add(
            GTWaila.getMachineProgressString(
                isActive,
                tag.getBoolean("isAllowedToWork"),
                tag.getInteger("maxProgress"),
                tag.getInteger("progress")));
        // Show ns on the tooltip
        if (GTMod.proxy.wailaAverageNS && tag.hasKey("averageNS")) {
            int tAverageTime = tag.getInteger("averageNS");
            currentTip.add(
                StatCollector
                    .translateToLocalFormatted("GT5U.waila.multiblock.status.cpu_load", formatNumber(tAverageTime)));
        }

        currentTip.addAll(describeWailaSpec(tag));
        if (tag.getInteger("maxParallelRecipes") > 1) {
            final String heading = StatCollector.translateToLocal("GT5U.multiblock.curparallelism");
            final String limitTag = tag.hasKey("powerPanelMaxParallel") ? "powerPanelMaxParallel"
                : "maxParallelRecipes";
            currentTip.add(translateToLocalFormatted("gt.spec.waila_value", heading, tag.getInteger(limitTag)));
        }
        getExtraWailaBody(itemStack, currentTip, tag, accessor, config);

        if (tag.getBoolean("incompleteStructure")) {
            currentTip.clear();
            currentTip.add(RED + translateToLocalFormatted("GT5U.waila.multiblock.status.incomplete") + RESET);
        }

        super.getMTEWailaBody(itemStack, currentTip, accessor, config);
    }

    protected static <T extends MTESteamMultiBlockBase<T>> HatchElementBuilder<T> buildSteamInput(Class<T> typeToken) {
        return buildHatchAdder(typeToken).adder(MTESteamMultiBlockBase::addSteamInputFluidHatch)
            .hatchIds(31040)
            .shouldReject(t -> !t.mSteamInputFluids.isEmpty());
    }

    protected enum SteamHatchElement implements IHatchElement<MTESteamMultiBlockBase<?>> {

        InputBus_Steam("hatch.input_bus.tier.steam") {

            @Override
            public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
                return Collections.singletonList(MTEHatchSteamBusInput.class);
            }

            @Override
            public long count(MTESteamMultiBlockBase<?> t) {
                return t.mSteamInputs.size();
            }

            @Override
            public IGTHatchAdder<? super MTESteamMultiBlockBase<?>> adder() {
                return MTESteamMultiBlockBase::addSteamBusInput;
            }

        },
        OutputBus_Steam("hatch.output_bus.tier.steam") {

            @Override
            public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
                return Collections.singletonList(MTEHatchSteamBusOutput.class);
            }

            @Override
            public long count(MTESteamMultiBlockBase<?> t) {
                return t.mSteamOutputs.size();
            }

            @Override
            public IGTHatchAdder<? super MTESteamMultiBlockBase<?>> adder() {
                return MTESteamMultiBlockBase::addSteamBusOutput;
            }

        };

        private final String langKey;

        SteamHatchElement(String mName) {
            this.langKey = "gt.blockmachines." + mName + ".name";
        }

        @Override
        public String getDescriptionLangKey() {
            return langKey;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(langKey);
        }
    }

    private record SteamSpeed() implements Behaviour<MTEMultiBlockBase, OverclockCalculator> {

        @Override
        public void contribute(StatTotals<OverclockCalculator> totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(Stat.SPEED, readTierNumber(knobs) / DURATION_PER_TIER);
        }

        @Override
        public String describe(Survey survey) {
            final float speed = (float) (SINGLE_BLOCK_FACTOR / DURATION_PER_TIER);
            return translateToLocalFormatted("GT5U.MBTT.Speed.Base", TooltipHelper.speedText(speed));
        }
    }

    private static int readTierNumber(KnobValues knobs) {
        return knobs.get(Knobs.STEAM_TIER) == TieredVariant.STEEL ? 2 : 1;
    }

    private record SteamUsage() implements Behaviour<MTEMultiBlockBase, OverclockCalculator> {

        @Override
        public void contribute(StatTotals<OverclockCalculator> totals, MTEMultiBlockBase machine, KnobValues knobs) {
            totals.add(Stat.EU_USAGE, EU_USAGE_PER_TIER * readTierNumber(knobs));
        }

        @Override
        public String describe(Survey survey) {
            final float steamUsage = (float) (EU_USAGE_PER_TIER / SINGLE_BLOCK_FACTOR);
            return translateToLocalFormatted("GT5U.MBTT.SteamDiscount.Base", TooltipHelper.effText(steamUsage));
        }
    }
}
