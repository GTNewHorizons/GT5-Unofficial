package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTRecipeConstants.SPARGE_MAX_BYPRODUCT;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofHatchAdder;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.IOutputHatch;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.ParallelHelper;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedTool01;
import gtPlusPlus.core.util.math.MathUtils;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTESpargeTower extends MTEExtendedPowerMultiBlockBase<MTESpargeTower>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final int TOWER_HEIGHT = 8;
    protected static final String STRUCTURE_PIECE_BASE = "base";
    protected static final String STRUCTURE_PIECE_LAYER = "layer";
    protected static final String STRUCTURE_PIECE_LAYER_HINT = "layerHint";
    protected static final String STRUCTURE_PIECE_TOP_HINT = "topHint";
    private static final IStructureDefinition<MTESpargeTower> STRUCTURE_DEFINITION;

    static {
        IHatchElement<MTESpargeTower> layeredOutputHatch = OutputHatch
            .withCount(MTESpargeTower::getCurrentLayerOutputHatchCount)
            .withAdder(MTESpargeTower::addLayerOutputHatch);
        STRUCTURE_DEFINITION = StructureDefinition.<MTESpargeTower>builder()
            .addShape(STRUCTURE_PIECE_BASE, transpose(new String[][] { { "b~b", "bbb", "bbb" }, }))
            .addShape(STRUCTURE_PIECE_LAYER, transpose(new String[][] { { "lll", "lcl", "lll" } }))
            .addShape(STRUCTURE_PIECE_LAYER_HINT, transpose(new String[][] { { "lll", "l-l", "lll" } }))
            .addShape(STRUCTURE_PIECE_TOP_HINT, transpose(new String[][] { { "lll", "lll", "lll" } }))
            .addElement(
                'b',
                buildHatchAdder(MTESpargeTower.class).atLeast(Energy, InputHatch, InputBus, Maintenance)
                    .disallowOnly(ForgeDirection.UP)
                    .casingIndex(Casings.SpargeTowerExteriorCasing.textureId)
                    .hint(1)
                    .buildAndChain(onElementPass(t -> ++t.casingAmount, Casings.SpargeTowerExteriorCasing.asElement())))
            .addElement(
                'l',
                ofChain(
                    buildHatchAdder(MTESpargeTower.class).atLeast(layeredOutputHatch)
                        .disallowOnly(ForgeDirection.UP, ForgeDirection.DOWN)
                        .casingIndex(Casings.SpargeTowerExteriorCasing.textureId)
                        .hint(2)
                        .build(),
                    ofHatchAdder(
                        MTESpargeTower::addEnergyInputToMachineList,
                        Casings.SpargeTowerExteriorCasing.textureId,
                        2),
                    ofHatchAdder(
                        MTESpargeTower::addMaintenanceToMachineList,
                        Casings.SpargeTowerExteriorCasing.textureId,
                        2),
                    onElementPass(t -> ++t.casingAmount, Casings.SpargeTowerExteriorCasing.asElement())))
            .addElement(
                'c',
                ofChain(
                    onElementPass(
                        t -> t.onTopLayerFound(false),
                        ofHatchAdder(
                            MTESpargeTower::addOutputToMachineList,
                            Casings.SpargeTowerExteriorCasing.textureId,
                            3)),
                    onElementPass(
                        t -> t.onTopLayerFound(false),
                        ofHatchAdder(
                            MTESpargeTower::addMaintenanceToMachineList,
                            Casings.SpargeTowerExteriorCasing.textureId,
                            3)),
                    onElementPass(t -> t.onTopLayerFound(true), Casings.SpargeTowerExteriorCasing.asElement()),
                    isAir()))
            .build();
    }

    protected final List<List<MTEHatchOutput>> outputHatchesByLayer = new ArrayList<>();
    protected int height;
    protected int casingAmount;
    protected boolean topLayerFound;

    public MTESpargeTower(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTESpargeTower(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTESpargeTower(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.gas_sparge_tower"))
            .addMarkdown(new ResourceLocation("gregtech", "sparge-tower"), ImmutableMap.of("height", TOWER_HEIGHT))
            .beginStructureBlock(3, 8, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("45-56", Casings.SpargeTowerExteriorCasing.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1, 2)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1, 2)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addOutputHatch("7", StatCollector.translateToLocal("gt.mbtt.structure.one_per_layer_except_bottom"), 2)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .toolTipFinisher();
        return tt;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            TexturesGtBlock.oMCASpargeTower,
            TexturesGtBlock.oMCASpargeTowerGlow,
            TexturesGtBlock.oMCASpargeTowerActive,
            TexturesGtBlock.oMCASpargeTowerActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.SpargeTowerExteriorCasing.getCasingTexture();
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.spargeTowerRecipes;
    }

    private static FluidStack[] randomizeByproducts(FluidStack[] outputFluids, int maximum, FluidStack spargeGas) {
        int byproductTotal = 0;

        for (int i = 2; i < outputFluids.length; i++) {
            // At least 1L so all output hatches are guaranteed to be used, and a maximum that shifts so there
            // can always be at least 1L of overflow for the same reason.
            int gasAmount = MathUtils.randInt(1, Math.min(maximum, spargeGas.amount - byproductTotal - 1));
            outputFluids[i] = new FluidStack(outputFluids[i], gasAmount);
            byproductTotal += gasAmount;
        }

        outputFluids[1] = new FluidStack(spargeGas, spargeGas.amount - byproductTotal);
        return outputFluids;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Override
            protected @NotNull ParallelHelper createParallelHelper(@NotNull GTRecipe recipe) {
                return super.createParallelHelper(modifyRecipe(recipe));
            }

            private GTRecipe modifyRecipe(GTRecipe recipe) {
                GTRecipe newRecipe = recipe.copy();
                newRecipe.mFluidOutputs = randomizeByproducts(
                    recipe.mFluidOutputs,
                    recipe.getMetadataOrDefault(SPARGE_MAX_BYPRODUCT, 0),
                    recipe.mFluidInputs[0]);
                return newRecipe;
            }
        };
    }

    protected void onTopLayerFound(boolean isCasing) {
        topLayerFound = true;
        if (isCasing) {
            casingAmount++;
        }
    }

    protected int getCurrentLayerOutputHatchCount() {
        if (outputHatchesByLayer.size() < height || height <= 0) {
            return 0;
        }
        return outputHatchesByLayer.get(height - 1)
            .size();
    }

    protected boolean addLayerOutputHatch(IGregTechTileEntity igte, int baseCasingIndex) {
        if (igte == null || igte.isDead() || !(igte.getMetaTileEntity() instanceof MTEHatchOutput hatch)) {
            return false;
        }
        while (outputHatchesByLayer.size() < height) {
            outputHatchesByLayer.add(new ArrayList<>());
        }
        hatch.updateTexture(baseCasingIndex);
        addIfSmartInput(hatch);
        return outputHatchesByLayer.get(height - 1)
            .add(hatch);
    }

    @Override
    public List<IOutputHatch> getOutputHatches(FluidStack[] toOutput) {
        return getOutputHatchesByLayers(toOutput, outputHatchesByLayer);
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        // don't rotate a freaking tower, it won't work
        return (d, r, f) -> d.offsetY == 0 && r.isNotRotated() && !f.isVerticallyFliped();
    }

    @Override
    public IStructureDefinition<MTESpargeTower> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        // reset
        outputHatchesByLayer.forEach(List::clear);
        height = 1;
        topLayerFound = false;
        casingAmount = 0;

        // check base
        if (!checkPiece(STRUCTURE_PIECE_BASE, 1, 0, 0, errors)) return;

        // check each layer
        while (height < TOWER_HEIGHT) {
            if (!checkPiece(STRUCTURE_PIECE_LAYER, 1, height, 0, errors)) return;
            if (topLayerFound) {
                break;
            }
            height++;
        }

        checkCasingMin(errors, casingAmount, 45);
        if (!topLayerFound) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.missing_top"));
        }
        if (outputHatchesByLayer.isEmpty() || outputHatchesByLayer.getFirst()
            .isEmpty()) {
            errors.add(StructureErrors.missingOutputHatchDT(List.of(2)));
        }
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasInputHatch(errors);
    }

    @Override
    protected boolean addFluidOutputs(FluidStack[] outputFluids) {
        boolean succeed = true;
        for (int i = 0; i < outputFluids.length && i < outputHatchesByLayer.size(); i++) {
            FluidStack stack = outputFluids[i] != null ? outputFluids[i].copy() : null;
            if (stack == null) {
                continue;
            }
            addOutputPartial(stack, outputHatchesByLayer.get(i));
            if (stack.amount > 0) succeed = false;
        }
        return succeed;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_BASE, stackSize, hintsOnly, 1, 0, 0);
        int tTotalHeight = TOWER_HEIGHT; // min 2 output layer, so at least 1 + 2 height
        for (int i = 1; i < tTotalHeight - 1; i++) {
            buildPiece(STRUCTURE_PIECE_LAYER_HINT, stackSize, hintsOnly, 1, i, 0);
        }
        buildPiece(STRUCTURE_PIECE_TOP_HINT, stackSize, hintsOnly, 1, tTotalHeight - 1, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        height = 0;
        int built = survivalBuildPiece(STRUCTURE_PIECE_BASE, stackSize, 1, 0, 0, elementBudget, env, false, true);
        if (built >= 0) return built;
        for (int i = 1; i < TOWER_HEIGHT - 1; i++) {
            height = i;
            built = survivalBuildPiece(STRUCTURE_PIECE_LAYER_HINT, stackSize, 1, i, 0, elementBudget, env, false, true);
            if (built >= 0) return built;
        }
        height = TOWER_HEIGHT - 1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_TOP_HINT,
            stackSize,
            1,
            TOWER_HEIGHT - 1,
            0,
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        ItemStack heldItem = aPlayer.getHeldItem();
        // Check if the player is holding a plunger
        if (heldItem == null || heldItem.getItem() != MetaGeneratedTool01.INSTANCE
            || heldItem.getItemDamage() != IDMetaTool01.PLUNGER.ID) {
            return super.onRightclick(aBaseMetaTileEntity, aPlayer);
        }

        int layerIndex = 0;
        GTUtility.sendChatTrans(aPlayer, "GT5U.chat.output_hatch.clear_layers", outputHatchesByLayer.size());
        for (List<MTEHatchOutput> layer : this.outputHatchesByLayer) {
            int hatchIndex = 0;
            for (MTEHatchOutput hatch : layer) {
                hatchIndex++;
                if (hatch.mFluid == null) continue;
                GTUtility.sendChatTrans(
                    aPlayer,
                    "GT5U.chat.output_hatch.clear_layer_fluid",
                    hatch.mFluid.amount,
                    hatch.mFluid.getLocalizedName(),
                    hatchIndex,
                    layerIndex);
                hatch.mFluid = null;
            }
            layerIndex++;
        }
        return layerIndex > 0;
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        // Ensure that lEUt is negative from loaded NBT data, since this multi consumes EU
        if (lEUt > 0) {
            lEUt = (-lEUt);
        }
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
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
