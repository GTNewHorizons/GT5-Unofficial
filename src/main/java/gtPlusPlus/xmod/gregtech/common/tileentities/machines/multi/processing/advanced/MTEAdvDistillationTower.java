package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.advanced;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofHatchAdder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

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
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.pollution.PollutionConfig;

@IMetaTileEntity.SkipGenerateDescription
public class MTEAdvDistillationTower extends MTEExtendedPowerMultiBlockBase<MTEAdvDistillationTower>
    implements ISurvivalConstructable, ICasingTextureProvider {

    protected static final String STRUCTURE_PIECE_BASE = "base";
    protected static final String STRUCTURE_PIECE_LAYER = "layer";
    protected static final String STRUCTURE_PIECE_LAYER_HINT = "layerHint";
    protected static final String STRUCTURE_PIECE_TOP_HINT = "topHint";
    protected static final int DT_MODE_MAX_PARALLELS = 12;

    private static final int MACHINEMODE_TOWER = 0;
    private static final int MACHINEMODE_DISTILLERY = 1;

    protected final List<List<MTEHatchOutput>> outputHatchesByLayer = new ArrayList<>();
    protected int casingAmount;
    protected int height;
    protected boolean topLayerFound;

    private static IStructureDefinition<MTEAdvDistillationTower> STRUCTURE_DEFINITION = null;

    public MTEAdvDistillationTower(int id, String langKey, String regionalName) {
        super(id, langKey, regionalName);
    }

    public MTEAdvDistillationTower(String langKey) {
        super(langKey);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity igte) {
        return new MTEAdvDistillationTower(this.mName);
    }

    @Override
    public IStructureDefinition<MTEAdvDistillationTower> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            IHatchElement<MTEAdvDistillationTower> layeredOutputHatch = OutputHatch
                .withCount(MTEAdvDistillationTower::getCurrentLayerOutputHatchCount)
                .withAdder(MTEAdvDistillationTower::addLayerOutputHatch);
            STRUCTURE_DEFINITION = StructureDefinition.<MTEAdvDistillationTower>builder()
                .addShape(STRUCTURE_PIECE_BASE, transpose(new String[][] { { "b~b", "bbb", "bbb" }, }))
                .addShape(STRUCTURE_PIECE_LAYER, transpose(new String[][] { { "lll", "lcl", "lll" }, }))
                .addShape(STRUCTURE_PIECE_LAYER_HINT, transpose(new String[][] { { "lll", "l-l", "lll" }, }))
                .addShape(STRUCTURE_PIECE_TOP_HINT, transpose(new String[][] { { "ttt", "ttt", "ttt" }, }))
                .addChannel(GTStructureChannels.STRUCTURE_HEIGHT.get(), 3, 12)
                .addElement(
                    'b',
                    ofChain(
                        buildHatchAdder(MTEAdvDistillationTower.class)
                            .atLeast(Energy, OutputBus, InputHatch, InputBus, Maintenance)
                            .disallowOnly(ForgeDirection.UP)
                            .casingIndex(Casings.CleanStainlessSteelMachineCasing.textureId)
                            .hint(1)
                            .build(),
                        onElementPass((t) -> t.casingAmount++, Casings.CleanStainlessSteelMachineCasing.asElement())))
                .addElement(
                    'l',
                    ofChain(
                        buildHatchAdder(MTEAdvDistillationTower.class).atLeast(layeredOutputHatch, Energy, Maintenance)
                            .disallowOnly(ForgeDirection.UP, ForgeDirection.DOWN)
                            .casingIndex(Casings.CleanStainlessSteelMachineCasing.textureId)
                            .hint(2)
                            .build(),
                        ofHatchAdder(
                            MTEAdvDistillationTower::addMufflerToMachineList,
                            Casings.CleanStainlessSteelMachineCasing.textureId,
                            3),
                        onElementPass((t) -> t.casingAmount++, Casings.CleanStainlessSteelMachineCasing.asElement())))
                .addElement(
                    'c',
                    ofChain(
                        onElementPass(
                            t -> t.onTopLayerFound(false),
                            ofHatchAdder(
                                MTEAdvDistillationTower::addMufflerToMachineList,
                                Casings.CleanStainlessSteelMachineCasing.textureId,
                                3)),
                        onElementPass(
                            t -> t.onTopLayerFound(false),
                            ofHatchAdder(
                                MTEAdvDistillationTower::addLayerOutputHatch,
                                Casings.CleanStainlessSteelMachineCasing.textureId,
                                3)),
                        onElementPass(
                            t -> t.onTopLayerFound(false),
                            ofHatchAdder(
                                MTEAdvDistillationTower::addMaintenanceToMachineList,
                                Casings.CleanStainlessSteelMachineCasing.textureId,
                                3)),
                        onElementPass(
                            t -> t.onTopLayerFound(false),
                            ofHatchAdder(
                                MTEAdvDistillationTower::addEnergyInputToMachineList,
                                Casings.CleanStainlessSteelMachineCasing.textureId,
                                3)),
                        onElementPass(
                            t -> t.onTopLayerFound(true),
                            Casings.CleanStainlessSteelMachineCasing.asElement()),
                        isAir()))
                .addElement(
                    't',
                    ofChain(
                        buildHatchAdder(MTEAdvDistillationTower.class).atLeast(layeredOutputHatch, Muffler)
                            .disallowOnly(ForgeDirection.DOWN)
                            .casingIndex(Casings.CleanStainlessSteelMachineCasing.textureId)
                            .hint(2)
                            .build(),
                        onElementPass((t) -> t.casingAmount++, Casings.CleanStainlessSteelMachineCasing.asElement())))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    protected int getCurrentLayerOutputHatchCount() {
        return outputHatchesByLayer.size() < height || height <= 0 ? 0
            : outputHatchesByLayer.get(height - 1)
                .size();
    }

    protected boolean addLayerOutputHatch(IGregTechTileEntity igte, int baseCasingIndex) {
        if (igte == null || igte.isDead() || !(igte.getMetaTileEntity() instanceof MTEHatchOutput hatch)) return false;
        while (outputHatchesByLayer.size() < height) outputHatchesByLayer.add(new ArrayList<>());
        hatch.updateTexture(baseCasingIndex);
        addIfSmartInput(hatch);
        outputHatchesByLayer.get(height - 1)
            .add(hatch);
        return mOutputHatches.add(hatch);
    }

    protected void onTopLayerFound(boolean isCasing) {
        topLayerFound = true;
        if (isCasing) casingAmount++;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.distillery"))
            .addMarkdown(new ResourceLocation("gregtech", "advanced-distillation-tower-distillery"))
            .addStaticSpeedInfo(2f)
            .addStaticEuEffInfo(0.15f)
            .addMarkdown(new ResourceLocation("gregtech", "advanced-distillation-tower-tower"))
            .addStaticParallelInfo(DT_MODE_MAX_PARALLELS)
            .addStaticSpeedInfo(3f)
            .addStaticEuEffInfo(1f)
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginVariableStructureBlock(3, 3, 3, 12, 3, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("7-82", Casings.CleanStainlessSteelMachineCasing.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1, 2)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1, 2)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_top_casing"), 2)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addOutputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addOutputHatch("2-11", StatCollector.translateToLocal("gt.mbtt.structure.one_per_layer_except_bottom"), 2)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.STRUCTURE_HEIGHT)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_BASE, stackSize, hintsOnly, 1, 0, 0);
        // min 2 output layer, so at least 1 + 2 height
        int totalHeight = GTStructureChannels.STRUCTURE_HEIGHT.getValueLimited(stackSize, 3, 12);
        for (int verticalOffset = 1; verticalOffset < totalHeight - 1; verticalOffset++) {
            buildPiece(STRUCTURE_PIECE_LAYER_HINT, stackSize, hintsOnly, 1, verticalOffset, 0);
        }
        buildPiece(STRUCTURE_PIECE_TOP_HINT, stackSize, hintsOnly, 1, totalHeight - 1, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        height = 0;
        int built = survivalBuildPiece(STRUCTURE_PIECE_BASE, stackSize, 1, 0, 0, elementBudget, env, false, true);
        if (built >= 0) return built;
        // min 2 output layer, so at least 1 + 2 height
        int totalHeight = GTStructureChannels.STRUCTURE_HEIGHT.getValueLimited(stackSize, 3, 12);
        for (int verticalOffset = 1; verticalOffset < totalHeight - 1; verticalOffset++) {
            height = verticalOffset;
            built = survivalBuildPiece(
                STRUCTURE_PIECE_LAYER_HINT,
                stackSize,
                1,
                verticalOffset,
                0,
                elementBudget,
                env,
                false,
                true);
            if (built >= 0) return built;
        }
        height = totalHeight - 1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_TOP_HINT,
            stackSize,
            1,
            totalHeight - 1,
            0,
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        outputHatchesByLayer.forEach(List::clear);
    }

    @Override
    public void checkMachine(IGregTechTileEntity igte, ItemStack stack, List<StructureError> errors) {
        // reset
        height = 1;
        casingAmount = 0;
        topLayerFound = false;

        // check base
        if (!checkPiece(STRUCTURE_PIECE_BASE, 1, 0, 0, errors)) return;

        List<Integer> missingLayers = new ArrayList<>();

        // check each layer
        while (height < 12) {
            if (!checkPiece(STRUCTURE_PIECE_LAYER, 1, height, 0, errors)) return;
            if (outputHatchesByLayer.size() < height || outputHatchesByLayer.get(height - 1)
                .isEmpty()) {
                missingLayers.add(height + 1);
            }
            if (topLayerFound || !mMufflerHatches.isEmpty()) {
                break;
            }
            // not top
            height++;
        }

        if (!missingLayers.isEmpty()) {
            errors.add(StructureErrors.missingOutputHatchDT(missingLayers));
        }

        if (!topLayerFound) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.dangote_missing_top"));
        }
        if (height == 1) {
            errors.add(StructureErrorRegistry.TOO_SHORT_HEIGHT);
        }
        checkCasingMin(errors, casingAmount, 7);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputHatch(errors);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return (machineMode == MACHINEMODE_TOWER) ? RecipeMaps.distillationTowerRecipes : RecipeMaps.distilleryRecipes;
    }

    @Nonnull
    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(RecipeMaps.distilleryRecipes, RecipeMaps.distillationTowerRecipes);
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        // don't rotate a freaking tower, it won't work
        return (d, r, f) -> d.offsetY == 0 && r.isNotRotated() && !f.isVerticallyFliped();
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        if (machineMode == MACHINEMODE_DISTILLERY)
            return PollutionConfig.pollutionPerSecondMultiAdvDistillationTower_ModeDistillery;
        return PollutionConfig.pollutionPerSecondMultiAdvDistillationTower_ModeDT;
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        if (nbt.hasKey("mMode")) {
            machineMode = nbt.getInteger("mMode");
            nbt.removeTag("mMode");
        }
        super.loadNBTData(nbt);
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer player, float x, float y, float z,
        ItemStack screwdriver) {
        setMachineMode(nextMachineMode());
        GTUtility.sendChatTrans(player, "GT5U.MULTI_MACHINE_CHANGE", new ChatComponentTranslation(getMachineModeKey()));
    }

    @Override
    public boolean addOutput(FluidStack fluid) {
        if (fluid == null) return false;
        FluidStack stack = fluid.copy();
        for (List<MTEHatchOutput> hatches : outputHatchesByLayer) {
            addOutputPartial(stack, hatches);
            if (stack.amount == 0) return true;
        }
        return false;
    }

    @Override
    protected boolean addFluidOutputs(FluidStack[] outputFluids) {
        boolean succeed = true;
        if (machineMode == MACHINEMODE_TOWER) {
            // dt mode
            for (int i = 0; i < outputFluids.length && i < outputHatchesByLayer.size(); i++) {
                FluidStack stack = outputFluids[i].copy();
                addOutputPartial(stack, outputHatchesByLayer.get(i));
                if (stack.amount > 0) {
                    succeed = false;
                }
            }
        } else {
            // distillery mode
            for (FluidStack outputFluidStack : outputFluids) {
                if (!addOutput(outputFluidStack)) {
                    succeed = false;
                }
            }
        }
        return succeed;
    }

    @Override
    public List<IOutputHatch> getOutputHatches(FluidStack[] toOutput) {
        return getOutputHatchesByLayers(toOutput, outputHatchesByLayer);
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic().setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    protected void setupProcessingLogic(ProcessingLogic logic) {
        super.setupProcessingLogic(logic);
        logic.setEuModifier(machineMode == MACHINEMODE_DISTILLERY ? 0.15D : 1.0D);
        logic.setSpeedBonus(machineMode == MACHINEMODE_DISTILLERY ? 1.0D / 2.0D : 1.0D / 3.0D);
    }

    @Override
    public int getMaxParallelRecipes() {
        return machineMode == MACHINEMODE_TOWER ? DT_MODE_MAX_PARALLELS
            : (int) (2 * Math.floor((height + 1) / 3f)) * GTUtility.getTier(this.getMaxInputVoltage());
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER,
            Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER_GLOW,
            Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE,
            Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.CleanStainlessSteelMachineCasing.getCasingTexture();
    }

    @Override
    public boolean canDumpFluidToME(List<GTUtility.FluidId> outputs) {
        return canDumpFluidToMEByLayer(outputs, outputHatchesByLayer);
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setString("mode", getMachineModeName());
    }

    @Override
    public String getMachineModeKey() {
        return "GT5U.GTPP_MULTI_ADV_DISTILLATION_TOWER.mode." + machineMode;
    }

    @Override
    public boolean supportsMachineModeSwitch() {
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

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEMultiBlockBaseGui<>(this).withMachineModeIcons(
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_DISTILLATION_TOWER,
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_DISTILLING);
    }
}
