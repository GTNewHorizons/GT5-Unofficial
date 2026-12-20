package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.List;
import java.util.stream.Stream;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTLog;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.ParallelHelper;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTEThermalBoiler extends MTEExtendedPowerMultiBlockBase<MTEThermalBoiler>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_X = 2;
    private static final int OFFSET_Y = 2;
    private static final int OFFSET_Z = 1;

    private int casingAmountThermalContainment;
    private int casingAmountThermalProcessing;
    private int casingAmountRobust;
    private static final Knob<Boolean> LAVA_FILTER = Knob.ofBoolean("gregtech:thermal_boiler_lava_filter")
        .inItem("gt.knob.place.controller", isPresent -> isPresent ? ItemList.Component_LavaFilter.get(1) : null);
    public static final MachineSpec<MTEThermalBoiler> SPEC = MachineSpec.builder(MTEThermalBoiler.class)
        .knob(
            LAVA_FILTER,
            machine -> ItemList.Component_LavaFilter.isStackEqual(machine.getControllerSlot(), true, true))
        .build();

    private static IStructureDefinition<MTEThermalBoiler> STRUCTURE_DEFINITION = null;

    private static final int lavaFilterResilience = 30;
    private int dryHeatCounter = 0;
    private static final int dryHeatMaximum = 10;

    private static final Item itemObsidian = Item.getItemFromBlock(Blocks.obsidian);
    private static final Fluid fluidWater = FluidRegistry.WATER;
    private static final Fluid fluidDistilledWater = GTModHandler.getDistilledWater(1)
        .getFluid();
    private static final Fluid fluidSteam = Materials.Steam.getGas(1)
        .getFluid();
    private static final Fluid fluidSHSteam = GTModHandler.getSuperHeatedSteam(1)
        .getFluid();

    public MTEThermalBoiler(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEThermalBoiler(String aName) {
        super(aName);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEThermalBoiler(this.mName);
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        return (aStack != null && aStack.getItem() == ItemList.Component_LavaFilter.getItem()) ? 1 : 0;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.thermalBoilerRecipes;
    }

    @Override
    protected boolean filtersFluid() {
        return false;
    }

    @Override
    public GTRecipe adjustRecipe(KnobValues knobs, GTRecipe recipe) {
        if (knobs.get(LAVA_FILTER)) return recipe;

        final GTRecipe adjusted = recipe.copy();
        for (ItemStack output : adjusted.mOutputs) {
            if (output != null && output.getItem() != itemObsidian) output.stackSize = 0;
        }
        return adjusted;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected Stream<GTRecipe> findRecipeMatches(@Nullable RecipeMap<?> map) {
                if (lastRecipe != null && depleteInput(lastRecipe.mFluidInputs[0], true)) {
                    return Stream.of(lastRecipe);
                }
                if (map == null) {
                    return Stream.empty();
                }
                return map.getAllRecipes()
                    .stream()
                    .filter(recipe -> depleteInput(recipe.mFluidInputs[0], true));
            }

            @Nonnull
            @Override
            protected GTRecipe adjustRecipeForInputs(@Nonnull GTRecipe recipe) {
                return MTEThermalBoiler.this.adjustRecipe(knobs.with(LAVA_FILTER, findLavaFilter()), recipe);
            }

            @NotNull
            @Override
            protected ParallelHelper createParallelHelper(@Nonnull GTRecipe recipe) {
                // `useWater()` consumes the water after the recipe starts
                GTRecipe adjustedRecipe = recipe.copy();

                for (FluidStack inputFluid : adjustedRecipe.mFluidInputs) {
                    if (inputFluid != null
                        && (inputFluid.getFluid() == fluidWater || inputFluid.getFluid() == fluidDistilledWater)) {
                        inputFluid.amount = 0;
                    }
                }

                return super.createParallelHelper(adjustedRecipe);
            }
        };
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        int efficiency = mEfficiency;
        CheckRecipeResult result = super.checkProcessing();
        if (result.wasSuccessful()) {
            mEfficiency = efficiency;
            mEfficiencyIncrease = mMaxProgresstime * getEfficiencyIncrease();

            if (mOutputFluids != null) {
                for (FluidStack outputFluid : mOutputFluids) {
                    if (outputFluid != null
                        && (outputFluid.getFluid() == fluidSteam || outputFluid.getFluid() == fluidSHSteam)) {

                        if (outputFluid.getFluid() == fluidSteam) {
                            lEUt = outputFluid.amount / mMaxProgresstime / 2;
                        } else {
                            lEUt = outputFluid.amount / mMaxProgresstime;
                        }

                        if (mEfficiency < getMaxEfficiency(null)) {
                            outputFluid.amount = Math
                                .max(1, (outputFluid.amount * mEfficiency) / getMaxEfficiency(null));
                        }

                        if (!useWater(outputFluid.amount)) {
                            outputFluid.amount = 0;
                            lEUt = 0;
                        }
                    }
                }
            }

            if (mOutputItems != null && mOutputItems.length > 0) {
                if (!damageLavaFilter()) {
                    for (ItemStack outputItem : mOutputItems) {
                        if (outputItem != null && outputItem.getItem() != itemObsidian) {
                            outputItem.stackSize = 0;
                        }
                    }
                }
            }
        }
        return result;
    }

    private boolean findLavaFilter() {
        if (getControllerSlot() == null) {
            for (var bus : mInputBusses) {
                for (ItemStack stack : bus.mInventory) {
                    if (stack != null && stack.getItem() == ItemList.Component_LavaFilter.getItem()) {
                        if (this.mInventory[1] == null) {
                            this.mInventory[1] = stack.copy();
                            this.depleteInput(stack);
                            this.updateSlots();
                        }
                        return true;
                    }
                }
            }
            return false;
        } else {
            return getControllerSlot().getItem() == ItemList.Component_LavaFilter.getItem();
        }
    }

    private boolean damageLavaFilter() {
        if (!findLavaFilter()) return false;
        if (getBaseMetaTileEntity().getRandomNumber(lavaFilterResilience) > 0) return true;

        ItemStack filter = getControllerSlot();
        if (filter.attemptDamageItem(1, getBaseMetaTileEntity().getWorld().rand)) {
            mInventory[1] = null;
        }
        return true;
    }

    private boolean useWater(int steamAmount) {
        int waterAmount = Math.floorDiv(steamAmount + GTValues.STEAM_PER_WATER - 1, GTValues.STEAM_PER_WATER);
        if (depleteInput(Materials.Water.getFluid(waterAmount))
            || depleteInput(GTModHandler.getDistilledWater(waterAmount))) {
            dryHeatCounter = 0;
            return true;
        } else {
            if (dryHeatCounter < dryHeatMaximum) {
                ++dryHeatCounter;
            } else {
                GTLog.writeExplosionLog(this, "was too hot and had no more Water!");
                explodeMultiblock();
            }
            return false;
        }
    }

    public int getEfficiencyIncrease() {
        return 12;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.heat_exchanger"))
            .addSpecLines(describeSpec())
            // dryHeatMaximum counts recipe runs, each recipe takes 1 second
            .addMarkdown(new ResourceLocation("gregtech", "thermal-boiler"), ImmutableMap.of("explode_seconds", formatNumber(dryHeatMaximum)))
            .beginStructureBlock(5, 5, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_3rd_layer"))
            .addCasing("20-25", Casings.ThermalContainmentCasing.getLocalizedName(), false)
            .addCasing("10-17", Casings.RobustTungstenSteelMachineCasing.getLocalizedName(), false)
            .addCasing("10-17", Casings.ThermalProcessingCasing.getLocalizedName(), false)
            .addCasing("16", OrePrefixes.frameGt.getLocalizedNameForItem(MaterialsAlloy.MARAGING350), false)
            .addCasing("6", Casings.TungstensteelPipeCasing.getLocalizedName(), false)
            .addCasing("6", Casings.BronzePipeCasing.getLocalizedName(), false)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_middle_casing"), 2)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_side_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_side_casing"), 1)
            .addOutputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_side_casing"), 1)
            .addOutputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_side_casing"), 1)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCAThermalBoiler,
            TexturesGtBlock.oMCAThermalBoilerGlow,
            TexturesGtBlock.oMCAThermalBoilerActive,
            TexturesGtBlock.oMCAThermalBoilerActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.ThermalContainmentCasing.getCasingTexture();
    }

    @Override
    public IStructureDefinition<MTEThermalBoiler> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEThermalBoiler>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    new String[][] { { "     ", "D   E", "C   B", "D   E", "AA AA" },
                        { "D A E", "DFFFE", "DF~FE", "DFFFE", "DAAAE" },
                        { "CCFBB", "DFFFE", "DF FE", "DFFFE", "CCFBB" },
                        { "D A E", "DFFFE", "DFFFE", "DFFFE", "DAAAE" },
                        { "     ", "D   E", "C   B", "D   E", "AA AA" } })
                .addElement('A', ofFrame(MaterialsAlloy.MARAGING350))
                .addElement('B', Casings.BronzePipeCasing.asElement())
                .addElement('C', Casings.TungstensteelPipeCasing.asElement())
                .addElement(
                    'D',
                    buildHatchAdder(MTEThermalBoiler.class)
                        .atLeast(
                            InputHatch,
                            OutputHatch,
                            InputBus.withCount(t -> t.mInputBusses.size()),
                            OutputBus.withCount(t -> t.mOutputBusses.size()))
                        .casingIndex(Casings.RobustTungstenSteelMachineCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(
                                x -> ++x.casingAmountRobust,
                                Casings.RobustTungstenSteelMachineCasing.asElement())))
                .addElement(
                    'E',
                    buildHatchAdder(MTEThermalBoiler.class)
                        .atLeast(
                            InputHatch,
                            OutputHatch,
                            InputBus.withCount(t -> t.mInputBusses.size()),
                            OutputBus.withCount(t -> t.mOutputBusses.size()))
                        .casingIndex(Casings.ThermalProcessingCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(
                                x -> ++x.casingAmountThermalProcessing,
                                Casings.ThermalProcessingCasing.asElement())))
                .addElement(
                    'F',
                    buildHatchAdder(MTEThermalBoiler.class).atLeast(Maintenance)
                        .casingIndex(Casings.ThermalContainmentCasing.textureId)
                        .hint(2)
                        .buildAndChain(
                            onElementPass(
                                x -> ++x.casingAmountThermalContainment,
                                Casings.ThermalContainmentCasing.asElement())))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, OFFSET_X, OFFSET_Y, OFFSET_Z);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            OFFSET_X,
            OFFSET_Y,
            OFFSET_Z,
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmountThermalContainment = 0;
        casingAmountThermalProcessing = 0;
        casingAmountRobust = 0;

        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkCasingMin(errors, casingAmountRobust, 10);
        checkCasingMin(errors, casingAmountThermalProcessing, 10);
        checkCasingMin(errors, casingAmountThermalContainment, 20);
        checkOneMaintenanceHatch(errors);
        checkHasInputHatch(errors);
        checkHasOutputHatch(errors);
    }

    public void checkHatch(List<StructureError> errors) {

    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }
}
