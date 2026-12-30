package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.Textures.BlockIcons.COKE_OVEN_OVERLAY_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.COKE_OVEN_OVERLAY_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.COKE_OVEN_OVERLAY_INACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.COKE_OVEN_OVERLAY_INACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.getCasingTextureForId;
import static gregtech.api.objects.XSTR.XSTR_INSTANCE;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static net.minecraftforge.fluids.FluidContainerRegistry.fillFluidContainer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HarvestTool;
import gregtech.api.enums.ParticleFX;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchCokeOven;
import gregtech.api.modularui2.GTGuiTheme;
import gregtech.api.modularui2.GTGuiThemes;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.WorldSpawnedEventBuilder;
import gregtech.common.gui.modularui.multiblock.MTECokeOvenGui;
import gregtech.common.pollution.Pollution;

@IMetaTileEntity.SkipGenerateDescription
public class MTECokeOven extends MTEEnhancedMultiBlockBase<MTECokeOven>
    implements ISurvivalConstructable, ICasingTextureProvider {

    public final static int INPUT_SLOT = 0;
    public final static int OUTPUT_SLOT = 1;
    public final static int FLUID_CAPACITY = 64_000;

    private static final int INCOMPLETE_STRUCTURE_ERROR = 64;

    private FluidStack fluid;
    private final ArrayList<MTEHatchCokeOven> hatches = new ArrayList<>();

    public MTECokeOven(String name) {
        super(name);
    }

    public MTECokeOven(int ID, String name, String nameRegional) {
        super(ID, name, nameRegional);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.coke_oven"))
            .addMarkdown(
                new ResourceLocation("gregtech", "coke-oven"),
                ImmutableMap.<String, Object>builder().build())
            .addPollutionAmount(GTMod.proxy.mPollutionCokeOvenPerSecond)
            .beginStructureBlock(3, 3, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center"))
            .addCasing("0-25", Casings.CokeOvenBricks.getLocalizedName(), false)
            .addMiscHatch("0+", StatCollector.translateToLocal("GT5U.MBTT.CokeOvenHatch"), StatCollector.translateToLocal("gt.mbtt.structure.any_coke_oven_brick"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.wallshare_1"))
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.wallshare_2"))
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    // spotless:off
    private static final String[][] shape = new String[][] {
        { "CCC", "CCC", "CCC" },
        { "C~C", "C-C", "CCC" },
        { "CCC", "CCC", "CCC" } };
    //spotless:on

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private static final IStructureDefinition<MTECokeOven> STRUCTURE_DEFINITION = StructureDefinition
        .<MTECokeOven>builder()
        .addShape(STRUCTURE_PIECE_MAIN, transpose(shape))
        .addElement(
            'C',
            buildHatchAdder(MTECokeOven.class).atLeast(CokeHatchElement.CokeHatch)
                .casingIndex(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings12, 0))
                .hint(1)
                .buildAndChain(ofBlock(GregTechAPI.sBlockCasings12, 0)))
        .build();

    public static final MachineSpec<MTECokeOven> SPEC = MachineSpec.machineBuilder(MTECokeOven.class)
        .withoutEnergyHatches()
        .noOverclocks()
        .build();

    @Override
    public IStructureDefinition<MTECokeOven> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 1, 1, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 1, 1, 0, elementBudget, env, false, true);
    }

    @Override
    public boolean allowCoverOnSide(ForgeDirection side, ItemStack coverItem) {
        return false;
    }

    @Override
    public int getCapacity() {
        return FLUID_CAPACITY;
    }

    @Override
    public FluidStack drain(ForgeDirection side, int maxDrain, boolean doDrain) {
        if (side != ForgeDirection.UNKNOWN || maxDrain <= 0) return null;
        if (fluid == null || fluid.amount <= 0) return null;
        final int toDrain = Math.min(fluid.amount, maxDrain);
        FluidStack drained = GTUtility.copyAmount(toDrain, fluid);
        if (doDrain) {
            fluid.amount -= toDrain;
            if (fluid.amount == 0) fluid = null;
            markDirty();
        }
        return drained;
    }

    @Override
    public GTGuiTheme getGuiTheme() {
        return GTGuiThemes.COKE_OVEN;
    }

    @Override
    protected @NotNull MTECokeOvenGui getGui() {
        return new MTECokeOvenGui(this);
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        hatches.clear();
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 1, 1, 0, errors)) return;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.cokeOvenRecipes;
    }

    @Override
    public boolean isValidSlot(int index) {
        return index == INPUT_SLOT || index == OUTPUT_SLOT;
    }

    @Override
    protected boolean supportsSlotAutomation(int index) {
        return index == INPUT_SLOT || index == OUTPUT_SLOT;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity baseMetaTileEntity, int index, ForgeDirection side,
        ItemStack stack) {
        if (side != ForgeDirection.UNKNOWN) return false;
        return super.allowPutStack(baseMetaTileEntity, index, side, stack);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTECokeOven(mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            COKE_OVEN_OVERLAY_INACTIVE,
            COKE_OVEN_OVERLAY_INACTIVE_GLOW,
            COKE_OVEN_OVERLAY_ACTIVE,
            COKE_OVEN_OVERLAY_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings12, 0));
    }

    @Override
    public IAlignmentLimits getAlignmentLimits() {
        return IAlignmentLimits.UPRIGHT;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void onRandomDisplayTick(IGregTechTileEntity baseMetaTileEntity) {
        if (!baseMetaTileEntity.isActive()) return;

        final ForgeDirection frontFacing = baseMetaTileEntity.getFrontFacing();

        final double oX = baseMetaTileEntity.getOffsetX(frontFacing, 1) + 0.5;
        final double oY = baseMetaTileEntity.getOffsetY(frontFacing, 1);
        final double oZ = baseMetaTileEntity.getOffsetZ(frontFacing, 1) + 0.5;
        final double offset = -0.48;
        final double horizontal = XSTR_INSTANCE.nextDouble() * 8.0 / 16.0 - 4.0 / 16.0;
        final double vertical = XSTR_INSTANCE.nextDouble() * 10.0 / 16.0 + 5.0 / 16.0;

        switch (frontFacing) {
            case NORTH -> {
                final double x = oX + horizontal;
                final double y = oY + vertical;
                final double z = oZ - offset;
                spawnFlameAndSmokeParticles(baseMetaTileEntity, x, y, z);
            }
            case SOUTH -> {
                final double x = oX + horizontal;
                final double y = oY + vertical;
                final double z = oZ + offset;
                spawnFlameAndSmokeParticles(baseMetaTileEntity, x, y, z);
            }
            case WEST -> {
                final double x = oX - offset;
                final double y = oY + vertical;
                final double z = oZ + horizontal;
                spawnFlameAndSmokeParticles(baseMetaTileEntity, x, y, z);
            }
            case EAST -> {
                final double x = oX + offset;
                final double y = oY + vertical;
                final double z = oZ + horizontal;
                spawnFlameAndSmokeParticles(baseMetaTileEntity, x, y, z);
            }
            default -> throw new IllegalStateException("Unexpected facing: " + frontFacing);
        }
    }

    private void spawnFlameAndSmokeParticles(IGregTechTileEntity baseMetaTileEntity, double x, double y, double z) {
        WorldSpawnedEventBuilder.ParticleEventBuilder particleEventBuilder = new WorldSpawnedEventBuilder.ParticleEventBuilder()
            .setMotion(0, 0, 0)
            .setPosition(x, y, z)
            .setWorld(baseMetaTileEntity.getWorld());
        particleEventBuilder.setIdentifier(ParticleFX.SMOKE)
            .run();
        particleEventBuilder.setIdentifier(ParticleFX.FLAME)
            .run();
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        if (fluid != null) nbt.setTag("fluid", this.fluid.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        fluid = FluidStack.loadFluidStackFromNBT(nbt.getCompoundTag("fluid"));
    }

    @Override
    public byte getTileEntityBaseType() {
        return HarvestTool.PickaxeLevel0.toTileEntityBaseType();
    }

    @Override
    public void onPostTick(IGregTechTileEntity baseMetaTileEntity, long tick) {
        if (baseMetaTileEntity.isServerSide()) onPostTickServer(baseMetaTileEntity, tick);
    }

    @Override
    public void onClientSoundStateChanged() {
        doActivitySound(SoundResource.GTCEU_LOOP_FURNACE);
    }

    private void onPostTickServer(IGregTechTileEntity baseMetaTileEntity, long tick) {
        mTotalRunTime++;
        checkRecipeProgress(baseMetaTileEntity);

        if (tick % 20 == 0) {
            mMachine = checkStructure(true, baseMetaTileEntity);

            setErrorDisplayID(mMachine ? 0 : INCOMPLETE_STRUCTURE_ERROR);

            if (baseMetaTileEntity.isActive()) {
                Pollution.addPollution(baseMetaTileEntity, GTMod.proxy.mPollutionCokeOvenPerSecond);
            }
        }

        baseMetaTileEntity.setActive(mMaxProgresstime > 0 && mMachine);
    }

    @Override
    public ArrayList<ItemStack> getStoredInputs() {
        ArrayList<ItemStack> inputs = new ArrayList<>();
        if (mInventory[INPUT_SLOT] != null) inputs.add(mInventory[INPUT_SLOT]);
        for (MTEHatchCokeOven hatch : hatches) {
            if (!hatch.isInput()) continue;
            for (int slot = 0; slot < hatch.getSizeInventory(); slot++) {
                ItemStack stack = hatch.getStackInSlot(slot);
                if (stack != null) inputs.add(stack);
            }
        }
        return inputs;
    }

    private void flushHatchOutputs() {
        for (MTEHatchCokeOven hatch : hatches) {
            int items = hatch.storeItemOutput(mInventory[OUTPUT_SLOT]);
            if (items > 0) decrStackSize(OUTPUT_SLOT, items);
            int fluidAmount = hatch.storeFluidOutput(fluid);
            if (fluidAmount > 0) drain(ForgeDirection.UNKNOWN, fluidAmount, true);
        }
    }

    // Shared hatch space cannot be reserved for a running recipe.
    private boolean canFitOutputsInController(ItemStack itemOutput, FluidStack fluidOutput) {
        ItemStack stored = mInventory[OUTPUT_SLOT];
        if (itemOutput != null) {
            if (itemOutput.stackSize > Math.min(getInventoryStackLimit(), itemOutput.getMaxStackSize())) return false;
            if (stored != null
                && (!GTUtility.areStacksEqual(stored, itemOutput) || (long) stored.stackSize + itemOutput.stackSize
                    > Math.min(getInventoryStackLimit(), stored.getMaxStackSize())))
                return false;
        }
        return fluidOutput == null
            || (fluidOutput.amount <= FLUID_CAPACITY && (fluid == null || (GTUtility.areFluidsEqual(fluid, fluidOutput)
                && (long) fluid.amount + fluidOutput.amount <= FLUID_CAPACITY)));
    }

    private void checkRecipeProgress(IGregTechTileEntity baseMetaTileEntity) {
        if (!mMachine) return;
        flushHatchOutputs();

        if (mMaxProgresstime > 0) {
            if (mProgresstime < mMaxProgresstime) mProgresstime++;
            if (mProgresstime >= mMaxProgresstime) {
                ItemStack pendingItemOutput = mOutputItems == null || mOutputItems.length == 0 ? null : mOutputItems[0];
                FluidStack pendingFluidOutput = mOutputFluids == null || mOutputFluids.length == 0 ? null
                    : mOutputFluids[0];
                if (!canFitOutputsInController(pendingItemOutput, pendingFluidOutput)) return;
                addOutput();
                addOutputFluid();
                mOutputItems = null;
                mOutputFluids = null;
                mProgresstime = 0;
                mMaxProgresstime = 0;
                recipesDone++;
                mLastWorkingTick = mTotalRunTime;
                markDirty();
                flushHatchOutputs();
            }
        }

        if (mMaxProgresstime == 0 && baseMetaTileEntity.isAllowedToWork()) {
            final ItemStack[] inputs = getStoredInputs().toArray(new ItemStack[0]);
            final GTRecipe recipe = getRecipeMap().findRecipeQuery()
                .items(inputs)
                .filter(candidate -> canFitOutputsInController(candidate.getOutput(0), candidate.getFluidOutput(0)))
                .find();
            if (recipe == null) return;
            if (!recipe.isRecipeInputEqual(true, null, inputs)) return;

            if (mInventory[INPUT_SLOT] != null && mInventory[INPUT_SLOT].stackSize <= 0) mInventory[INPUT_SLOT] = null;
            for (MTEHatchCokeOven hatch : hatches) {
                if (!hatch.isInput()) continue;
                for (int slot = 0; slot < hatch.getSizeInventory(); slot++) {
                    ItemStack stack = hatch.getStackInSlot(slot);
                    if (stack != null && stack.stackSize <= 0) hatch.setInventorySlotContents(slot, null);
                }
                hatch.markDirty();
            }
            final OverclockCalculator calculator = createCalculator(readKnobs()).forRecipe(recipe)
                .calculate();
            mMaxProgresstime = calculator.getDuration();
            mOutputItems = recipe.mOutputs;
            mOutputFluids = recipe.mFluidOutputs;
            markDirty();
        }
    }

    private void addOutput() {
        if (mOutputItems == null) return;
        if (mOutputItems.length == 0) return;

        final ItemStack output = mInventory[OUTPUT_SLOT];
        final ItemStack recipeOutput = mOutputItems[0];
        if (recipeOutput == null) return;

        if (output == null) {
            mInventory[OUTPUT_SLOT] = recipeOutput.copy();
            return;
        }

        if (GTUtility.areStacksEqual(output, recipeOutput)) {
            output.stackSize = Math.min(output.getMaxStackSize(), output.stackSize + recipeOutput.stackSize);
        }
    }

    private void addOutputFluid() {
        if (mOutputFluids == null) return;
        if (mOutputFluids.length == 0) return;

        final FluidStack recipeFluid = mOutputFluids[0];
        if (recipeFluid == null) return;

        if (fluid == null) {
            fluid = recipeFluid.copy();
            return;
        }

        if (GTUtility.areFluidsEqual(fluid, recipeFluid)) {
            fluid.amount = Math.min(FLUID_CAPACITY, fluid.amount + recipeFluid.amount);
        }
    }

    @Override
    public FluidStack getFluid() {
        return fluid;
    }

    public void setFluid(FluidStack fluid) {
        this.fluid = fluid;
        markDirty();
    }

    private enum CokeHatchElement implements IHatchElement<MTECokeOven> {

        CokeHatch("GT5U.MBTT.CokeOvenHatch");

        private final String name;

        CokeHatchElement(String name) {
            this.name = name;
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return Collections.singletonList(MTEHatchCokeOven.class);
        }

        @Override
        public IGTHatchAdder<? super MTECokeOven> adder() {
            return MTECokeOven::addHatch;
        }

        @Override
        public long count(MTECokeOven cokeOven) {
            return cokeOven.hatches.size();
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

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        ItemStack heldItem = aPlayer.getHeldItem();
        if (heldItem != null && FluidContainerRegistry.isContainer(heldItem)) {
            if (aBaseMetaTileEntity.isServerSide()) {
                if (fluid != null && fluid.amount >= 1000 && !aPlayer.capabilities.isCreativeMode) {
                    ItemStack singleHeldItem = heldItem.copy();
                    singleHeldItem.stackSize = 1;
                    FluidStack fluidBucket = fluid.copy();
                    fluidBucket.amount = 1000;
                    ItemStack filledFluidContainer = fillFluidContainer(fluidBucket, singleHeldItem);

                    if (filledFluidContainer != null) {
                        if (heldItem.stackSize == 1) {
                            aPlayer.inventory
                                .setInventorySlotContents(aPlayer.inventory.currentItem, filledFluidContainer);
                        } else {
                            aPlayer.inventory.decrStackSize(aPlayer.inventory.currentItem, 1);
                            if (!aPlayer.inventory.addItemStackToInventory(filledFluidContainer)) {
                                aPlayer.worldObj.spawnEntityInWorld(
                                    new EntityItem(
                                        aPlayer.worldObj,
                                        aPlayer.posX,
                                        aPlayer.posY,
                                        aPlayer.posZ,
                                        filledFluidContainer));
                            }
                        }
                        fluid.amount -= 1000;
                        aPlayer.inventory.markDirty();
                        aPlayer.inventoryContainer.detectAndSendChanges();
                        return true;
                    }
                }
                return super.onRightclick(aBaseMetaTileEntity, aPlayer);
            }
            return true;
        }
        return super.onRightclick(aBaseMetaTileEntity, aPlayer);
    }

    private boolean addHatch(IGregTechTileEntity tileEntity, Short baseCasingIndex) {
        if (tileEntity == null) return false;
        IMetaTileEntity metaTileEntity = tileEntity.getMetaTileEntity();
        if (metaTileEntity == null) return false;
        if (metaTileEntity instanceof MTEHatchCokeOven hatch && !hatches.contains(hatch)) {
            hatch.updateTexture(baseCasingIndex);
            return hatches.add(hatch);
        }
        return false;
    }

}
