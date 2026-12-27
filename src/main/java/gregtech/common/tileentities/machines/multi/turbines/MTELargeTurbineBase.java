package gregtech.common.tileentities.machines.multi.turbines;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Textures.BlockIcons.*;
import static gregtech.api.util.GTStructureUtility.*;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.INEIPreviewModifier;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.RenderOverlay;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GTUtilityClient;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.api.util.scanner.ChatComponentFluidUnit;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.items.MetaGeneratedTool01;

public abstract class MTELargeTurbineBase extends MTEExtendedPowerMultiBlockBase<MTELargeTurbineBase>
    implements ISurvivalConstructable, INEIPreviewModifier {

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final ClassValue<IStructureDefinition<MTELargeTurbineBase>> STRUCTURE_DEFINITION = new ClassValue<>() {

        @Override
        protected IStructureDefinition<MTELargeTurbineBase> computeValue(Class<?> type) {
            return StructureDefinition.<MTELargeTurbineBase>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    new String[][] { { "---", "---", "---" }, { "CCC", "C~C", "CCC" }, { " B ", "BAB", " B " },
                        { " B ", "BAB", " B " }, { "AEA", "EAE", "AEA" }, { "AEA", "EAE", "AEA" },
                        { "B B", "BDB", "B B" } })
                .addElement(
                    'C',
                    lazy(
                        t -> t.getTurbineCasing()
                            .asElement()))
                .addElement('B', lazy(t -> ofFrame(t.getFrameMaterial())))
                .addElement(
                    'A',
                    lazy(
                        t -> t.getPipeCasing()
                            .asElement()))
                .addElement('D', lazy(t -> Dynamo.newAny(t.getTurbineCasing().textureId, 2)))
                .addElement(
                    'E',
                    lazy(
                        t -> buildHatchAdder(MTELargeTurbineBase.class).atLeast(t.getHatchElements())
                            .casingIndex(t.getTurbineCasing().textureId)
                            .hint(1)
                            .buildAndChain(
                                t.getTurbineCasing()
                                    .asElement())))
                .build();
        }
    };

    /**
     * The EU/t below which the output will jump to the new power
     */
    private static final int ABSOLUTE_EU_STEP_SIZE = 10;

    /**
     * The proportional amount the output EU/t will move relative to the difference
     * (stored as the inverse) each machine tick
     */
    private static final int INVERSE_PROPORTIONAL_EU_STEP_SIZE = 100;

    /**
     * The maximum allowed spin-up energy in EU to avoid overflow issues. Large enough
     * to account for the whole spin-up process of the largest turbines
     * 
     * @see spinUpEnergy
     */
    private static final long MAXIMUM_SPIN_UP_ENERGY = Long.MAX_VALUE / 2L;

    protected int baseEff = 0;
    protected int optFlow = 0;
    protected double realOptFlow = 0;
    protected int storedFluid = 0;
    protected int counter = 0;
    protected boolean looseFit = false;
    protected int overflowMultiplier = 0;
    protected long maxPower = 0;

    /**
     * The amount of energy received in excess of the current output, used to spin up the turbine.
     * This value is also not persisted
     */
    protected long spinUpEnergy = 0L;

    protected final List<RenderOverlay.OverlayTicket> overlayTickets = new ArrayList<>();
    protected boolean mHasTurbine;
    protected boolean mFormed;

    public MTELargeTurbineBase(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
        usesTurbine = true;
    }

    public MTELargeTurbineBase(String aName) {
        super(aName);
        usesTurbine = true;
    }

    public abstract Casings getTurbineCasing();

    public abstract Materials getFrameMaterial();

    public abstract Casings getPipeCasing();

    @Override
    public IStructureDefinition<MTELargeTurbineBase> getStructureDefinition() {
        return STRUCTURE_DEFINITION.get(getClass());
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (d, r, f) -> f.isNotFlipped();
    }

    @Override
    protected ExtendedFacing getCorrectedAlignment(ExtendedFacing aOldFacing) {
        return aOldFacing.with(Flip.NONE);
    }

    @Override
    public boolean isFlipChangeAllowed() {
        return false;
    }

    @Override
    public boolean isRotationChangeAllowed() {
        return true;
    }

    @SuppressWarnings("unchecked")
    protected IHatchElement<? super MTELargeTurbineBase>[] getHatchElements() {
        if (getPollutionPerTick(null) == 0)
            return new IHatchElement[] { Maintenance, InputHatch, OutputHatch, OutputBus, InputBus };
        return new IHatchElement[] { Maintenance, InputHatch, OutputHatch, OutputBus, InputBus, Muffler };
    }

    public boolean requiresOutputHatch() {
        return true;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        maxPower = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 1, 1, 1, errors)) return;
        checkOneMaintenanceHatch(errors);
        if (getPollutionPerTick(null) != 0) {
            checkHasMufflerHatch(errors);
        }
        checkHasInputHatch(errors);
        if (requiresOutputHatch()) {
            checkHasOutputHatch(errors);
        }

        if (!errors.isEmpty()) return;
        maxPower = getMaximumOutput();
    }

    @Override
    public boolean addToMachineList(IGregTechTileEntity tTileEntity, int aBaseCasingIndex) {
        return addMaintenanceToMachineList(tTileEntity, getTurbineCasing().textureId)
            || addInputToMachineList(tTileEntity, getTurbineCasing().textureId)
            || addOutputToMachineList(tTileEntity, getTurbineCasing().textureId)
            || addMufflerToMachineList(tTileEntity, getTurbineCasing().textureId);
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        return getMaxEfficiency(aStack) > 0;
    }

    /**
     * If true, baseEff is taken raw from the turbine stat.
     * If false (default), it is multiplied by 100.
     */
    protected boolean useLegacyEfficiencyScaling() {
        return false;
    }

    /**
     * Calculates the energy stored in the turbine.
     * This is based on the EU output as the turbine spins down using:
     * ∆EU = -max(absoluteStepSize, ceil(EU / inverseProportionalStepSize))
     * This function is the minimum upper-bound on the EU produced by a spin-down
     * made by a piecewise quadratic and linear function.
     *
     * @param absoluteStepSize            the minimum decay in turbine output
     * @param inverseProportionalStepSize the minimum proportional decay in turbine output
     * @param euPerTick                   the current turbine output, must be greater than or equal to zero
     * @return an upper bound on the energy contained in the turbine
     */
    private static long calculateEnergy(int absoluteStepSize, int inverseProportionalStepSize, long euPerTick) {
        // Below this EU/t the turbine will decay at a constant rate
        final int crossoverPoint = absoluteStepSize * inverseProportionalStepSize;
        if (euPerTick <= crossoverPoint) {
            // A small correction to account for the step taking EU over the crossover, this avoids a 1 EU energy
            // error in the upper-bound for EU/t just above 1000 EU
            final int crossoverCorrection = euPerTick == crossoverPoint ? 1 : 0;
            return (euPerTick + absoluteStepSize / 2L) * (euPerTick + absoluteStepSize / 2L) / (2L * absoluteStepSize)
                + crossoverCorrection;
        }

        final long energyAtCrossoverPoint = calculateEnergy(
            absoluteStepSize,
            inverseProportionalStepSize,
            crossoverPoint);

        return (euPerTick - crossoverPoint) * inverseProportionalStepSize + energyAtCrossoverPoint;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        ItemStack controllerSlot = getControllerSlot();
        if ((counter & 7) == 0 && (controllerSlot == null || !(controllerSlot.getItem() instanceof MetaGeneratedTool)
            || controllerSlot.getItemDamage() < 170
            || controllerSlot.getItemDamage() > 179)) {
            stopMachine(ShutDownReasonRegistry.NO_TURBINE);
            return CheckRecipeResultRegistry.NO_TURBINE_FOUND;
        }

        TurbineStatCalculator turbine = new TurbineStatCalculator(
            (MetaGeneratedTool) controllerSlot.getItem(),
            controllerSlot);

        ArrayList<FluidStack> tFluids = getStoredFluids();
        if (!tFluids.isEmpty()) {
            if (baseEff == 0 || optFlow == 0
                || counter >= 512
                || this.getBaseMetaTileEntity()
                    .hasWorkJustBeenEnabled()
                || this.getBaseMetaTileEntity()
                    .hasInventoryBeenModified()) {
                counter = 0;
                baseEff = useLegacyEfficiencyScaling() ? (int) turbine.getBaseEfficiency()
                    : (int) (100 * turbine.getBaseEfficiency());
                optFlow = (int) turbine.getOptimalFlow();
                overflowMultiplier = turbine.getOverflowEfficiency();

                if (optFlow <= 0 || baseEff <= 0) {
                    stopMachine(ShutDownReasonRegistry.NONE);
                    return CheckRecipeResultRegistry.NO_FUEL_FOUND;
                }
            } else {
                counter++;
            }
        }

        long oldPower = this.lEUt;
        int newPower = fluidIntoPower(tFluids, turbine);
        int difference = GTUtility.safeInt((long) newPower - oldPower);

        // The proportional minimum value for max change allowed is rounded up
        // this permits a linear upper-bound of the stored energy in the turbine
        int maxChangeAllowed = Math.max(
            ABSOLUTE_EU_STEP_SIZE,
            (int) ((Math.abs(difference) - 1L + INVERSE_PROPORTIONAL_EU_STEP_SIZE)
                / INVERSE_PROPORTIONAL_EU_STEP_SIZE));
        // The energy stored in the rotation of the turbine in EU
        final long energy = calculateEnergy(
            ABSOLUTE_EU_STEP_SIZE,
            INVERSE_PROPORTIONAL_EU_STEP_SIZE,
            GTUtility.safeInt(oldPower));

        if (Math.abs(difference) > maxChangeAllowed) {
            this.lEUt += maxChangeAllowed * (difference > 0 ? 1 : -1);
        } else {
            this.lEUt = newPower;
        }

        // The spin-down case is always energy-negative due to the definition of the energy function
        // handle the spin-up case here
        if (difference > 0) {
            // Slow the spin-up if we don't have the energy
            final long availableEnergy = Math.min(this.spinUpEnergy + energy + newPower, MAXIMUM_SPIN_UP_ENERGY);

            // The maximum EU/t allowed based on EU in, EU out, and the change in turbine speed
            long newEnergy = calculateEnergy(
                ABSOLUTE_EU_STEP_SIZE,
                INVERSE_PROPORTIONAL_EU_STEP_SIZE,
                GTUtility.safeInt(this.lEUt));

            if (availableEnergy - newEnergy < this.lEUt) {
                // Pause the spin-up until we have enough energy to jump to the next level
                // Cheat 1EU/t at a minimum so that the turbine doesn't stall, this will occur at VERY low input
                // fluid levels from startup
                this.lEUt = Math.max(1L, oldPower);
                newEnergy = energy;
            }

            this.spinUpEnergy = Math
                .clamp(availableEnergy - GTUtility.safeInt(this.lEUt) - newEnergy, 0L, MAXIMUM_SPIN_UP_ENERGY);
        }

        if (this.lEUt <= 0) {
            this.lEUt = 0;
            this.mEfficiency = 0;
            this.spinUpEnergy = 0L;
            return CheckRecipeResultRegistry.NO_FUEL_FOUND;
        } else {
            this.mMaxProgresstime = 1;
            this.mEfficiencyIncrease = 10;
            return CheckRecipeResultRegistry.GENERATING;
        }
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        spinUpEnergy = 0L;
        super.stopMachine(reason);
    }

    public abstract int fluidIntoPower(ArrayList<FluidStack> aFluids, TurbineStatCalculator turbine);

    /**
     * Override to customize overflow efficiency calculation.
     * Not used by all subclasses, legacy turbines bake this into fluidIntoPower directly.
     */
    protected float getOverflowEfficiency(int totalFlow, int actualOptimalFlow, int overflowMultiplier) {
        return 1.0f;
    }

    public long getMaximumOutput() {
        long aTotal = 0;
        for (MTEHatchDynamo aDynamo : validMTEList(mDynamoHatches)) {
            long aVoltage = aDynamo.maxEUOutput();
            aTotal = aDynamo.maxAmperesOut() * aVoltage;
        }
        return aTotal;
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        return 1;
    }

    @Override
    public int getMaxEfficiency(ItemStack aStack) {
        if (GTUtility.isStackInvalid(aStack)) return 0;
        if (aStack.getItem() instanceof MetaGeneratedTool01) return 10000;
        return 0;
    }

    @Override
    public boolean explodesOnComponentBreak(ItemStack aStack) {
        return true;
    }

    public IIconContainer[] getTurbineTextureActive() {
        return TURBINE_NEW_ACTIVE;
    }

    public IIconContainer[] getTurbineTextureFull() {
        return TURBINE_NEW;
    }

    public IIconContainer[] getTurbineTextureEmpty() {
        return TURBINE_NEW_EMPTY;
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        setTurbineOverlay();
    }

    protected void setTurbineOverlay() {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (tile.isServerSide()) return;

        IIconContainer[] tTextures;
        if (tile.isActive()) tTextures = getTurbineTextureActive();
        else if (hasTurbine()) tTextures = getTurbineTextureFull();
        else tTextures = getTurbineTextureEmpty();

        GTUtilityClient.setTurbineOverlay(
            tile.getWorld(),
            tile.getXCoord(),
            tile.getYCoord(),
            tile.getZCoord(),
            getExtendedFacing(),
            tTextures,
            overlayTickets);
    }

    @Override
    public void onTextureUpdate() {
        setTurbineOverlay();
    }

    @Override
    public void onValueUpdate(byte aValue) {
        mHasTurbine = (aValue & 0x1) != 0;
        mFormed = (aValue & 0x2) != 0;
        super.onValueUpdate(aValue);
        setTurbineOverlay();
    }

    @Override
    public void onRemoval() {
        super.onRemoval();
        if (getBaseMetaTileEntity().isClientSide()) GTUtilityClient.clearTurbineOverlay(overlayTickets);
    }

    @Override
    public byte getUpdateData() {
        return (byte) ((hasTurbine() ? 1 : 0) | (mMachine ? 2 : 0));
    }

    public boolean hasTurbine() {
        return getBaseMetaTileEntity() != null && getBaseMetaTileEntity().isClientSide() ? mHasTurbine
            : this.getMaxEfficiency(mInventory[1]) > 0;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setBoolean("turbineFitting", looseFit);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        looseFit = aNBT.getBoolean("turbineFitting");
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        IChatComponent tRunning = mMaxProgresstime > 0
            ? new ChatComponentTranslation("GT5U.turbine.running.true")
                .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))
            : new ChatComponentTranslation("GT5U.turbine.running.false")
                .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED));
        IChatComponent tMaintainance = getIdealStatus() == getRepairStatus()
            ? new ChatComponentTranslation("GT5U.turbine.maintenance.false")
                .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))
            : new ChatComponentTranslation("GT5U.turbine.maintenance.true")
                .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED));

        int tDura = 0;
        if (mInventory[1] != null && mInventory[1].getItem() instanceof MetaGeneratedTool01) {
            tDura = GTUtility.safeInt(
                (long) (100.0f / MetaGeneratedTool.getToolMaxDamage(mInventory[1])
                    * MetaGeneratedTool.getToolDamage(mInventory[1]) + 1));
        }

        long storedEnergy = 0;
        long maxEnergy = 0;
        for (MTEHatchDynamo tHatch : validMTEList(mDynamoHatches)) {
            storedEnergy += tHatch.getBaseMetaTileEntity()
                .getStoredEU();
            maxEnergy += tHatch.getBaseMetaTileEntity()
                .getEUCapacity();
        }

        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.turbine.output",
                tRunning,
                new ChatComponentNumber(lEUt).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        info.add(tMaintainance);
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.turbine.efficiency",
                new ChatComponentNumber(mEfficiency / 100F)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.energy",
                new ChatComponentNumber(storedEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(maxEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                this.mMaxProgresstime == 1 ? "GT5U.infodata.turbine.flow.t" : "GT5U.infodata.turbine.flow.s",
                ChatComponentFluidUnit.amount(GTUtility.safeInt((long) realOptFlow), EnumChatFormatting.YELLOW),
                new ChatComponentTranslation(looseFit ? "GT5U.turbine.loose" : "GT5U.turbine.tight")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.turbine.fuel",
                ChatComponentFluidUnit.amount(storedFluid, EnumChatFormatting.GOLD)));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.turbine.dmg",
                new ChatComponentNumber(tDura).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.turbine.pollution",
                new ChatComponentNumber(getAveragePollutionPercentage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.recipesDone.fmt",
                new ChatComponentNumber(recipesDone).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (side == getBaseMetaTileEntity().getFrontFacing()) {
            looseFit ^= true;
            GTUtility.sendChatTrans(
                aPlayer,
                looseFit ? "GT5U.chat.turbine.fitting.loose" : "GT5U.chat.turbine.fitting.tight");
        }
    }

    @Override
    public boolean showRecipeTextInGUI() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 1, 1, 1);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 1, 1, 1, elementBudget, env, false, true);
    }

    @Override
    public void onPreviewStructureComplete(@NotNull ItemStack trigger) {
        mFormed = true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_LARGE_TURBINES_LOOP;
    }
}
