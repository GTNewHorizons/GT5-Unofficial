package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.ArrayUtils;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.pollution.PollutionConfig;
import gregtech.common.tileentities.machines.IDualInputHatch;
import gregtech.common.tileentities.machines.IDualInputInventory;
import gregtech.common.tileentities.machines.IDualInputInventoryWithPattern;
import gregtech.common.tileentities.machines.MTEHatchCraftingInputME;
import gregtech.crossmod.ae2.PatternTargetKey;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchChiselBus;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import team.chisel.carving.Carving;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialChisel extends MTEExtendedPowerMultiBlockBase<MTEIndustrialChisel>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final int OFFSET_X = 1;
    private static final int OFFSET_Y = 2;
    private static final int OFFSET_Z = 0;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static IStructureDefinition<MTEIndustrialChisel> STRUCTURE_DEFINITION = null;
    private static ResourceLocation sChiselSound = null;

    private int casingAmount;

    public MTEIndustrialChisel(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialChisel(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialChisel(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.chisel"))
            .addBulkMachineInfo(16, 3f, 0.75f)
            .addMarkdown(
                new ResourceLocation("gregtech", "industrial-chisel"),
                ImmutableMap.<String, Object>builder().build())
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(7, 5, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_left_3rd_layer"))
            .addCasing("20-48", Casings.SturdyPrinterCasing.getLocalizedName(), false)
            .addCasing("37", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Steel), false)
            .addCasing("18", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("12", Casings.SteelPipeCasing.getLocalizedName(), false)
            .addCasing("6", Casings.SteelGearBoxCasing.getLocalizedName(), false)
            .addCasing("1", Casings.IronFence.getLocalizedName(), false)
            .addCasing("1", Casings.CupronickelCoilBlock.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_printer_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_printer_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_printer_casing"), 1)
            .addMiscHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.input_or_chisel_bus"), StatCollector.translateToLocal("gt.mbtt.structure.any_printer_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_printer_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public IStructureDefinition<MTEIndustrialChisel> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialChisel>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    new String[][] { { " HHFFFF", " HHAAAF", " ~HAAAF", " HHAAAF", "FFFFFFF" },
                        { " HHDDDF", "H H   D", "H H   D", "H H   D", "FHHHHHF" },
                        { " HHCCCF", "H H B C", "H H   C", "H H   C", "FHHHEHF" },
                        { " HHDDDF", "H H   D", "H H   D", "H H   D", "FHHHHHF" },
                        { " HHFFFF", " HHAAAF", " HHAAAF", " HHAAAF", "FFFFFFF" } })
                .addElement('A', chainAllGlasses())
                .addElement('B', Casings.IronFence.asElement())
                .addElement('C', Casings.SteelGearBoxCasing.asElement())
                .addElement('D', Casings.SteelPipeCasing.asElement())
                .addElement('E', Casings.CupronickelCoilBlock.asElement())
                .addElement('F', ofFrame(Materials.Steel))
                .addElement(
                    'H',
                    buildHatchAdder(MTEIndustrialChisel.class)
                        .atLeast(InputBus, OutputBus, Maintenance, Energy, Muffler)
                        .casingIndex(Casings.SturdyPrinterCasing.textureId)
                        .hint(1)
                        .buildAndChain(onElementPass(x -> ++x.casingAmount, Casings.SturdyPrinterCasing.asElement())))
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
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkCasingMin(errors, casingAmount, 20);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCAIndustrialChisel,
            TexturesGtBlock.oMCAIndustrialChiselGlow,
            TexturesGtBlock.oMCAIndustrialChiselActive,
            TexturesGtBlock.oMCAIndustrialChiselActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.SturdyPrinterCasing.getCasingTexture();
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.industrialChiselRecipes;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Override
            public boolean tryCachePossibleRecipesFromPattern(IDualInputInventoryWithPattern inv) {
                // Chisel recipes depend on CRIB shared circuit/manual slots, which can change independently.
                return true;
            }

            @Override
            protected CheckRecipeResult validateRecipe(GTRecipe recipe) {
                if (recipe.maxParallelCalculatedByInputs(1, inputFluids, inputItems) < 1) {
                    return CheckRecipeResultRegistry.NO_RECIPE;
                }
                return super.validateRecipe(recipe);
            }
        }.noRecipeCaching()
            .setSpeedBonus(1.0D / 3.0D)
            .setEuModifier(0.75D)
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    @Nonnull
    protected CheckRecipeResult doCheckRecipe() {
        CheckRecipeResult result = CheckRecipeResultRegistry.NO_RECIPE;

        result = checkCRIBs(result);
        if (result.wasSuccessful()) return result;

        result = checkRecipeForCustomHatches(result);
        if (result.wasSuccessful()) return result;

        result = checkChiselBuses(result);
        if (result.wasSuccessful()) return result;

        result = checkRegularBuses(result);
        return result;
    }

    @Nonnull
    private CheckRecipeResult checkCRIBs(@Nonnull CheckRecipeResult currentResult) {
        CheckRecipeResult result = currentResult;
        for (IDualInputHatch dualInputHatch : mDualInputHatches) {
            ItemStack[] sharedItems = dualInputHatch.getSharedItems();
            for (var it = dualInputHatch.inventories(); it.hasNext();) {
                IDualInputInventory slot = it.next();
                if (slot.isEmpty()) continue;

                ItemStack target = extractPatternTarget(slot);

                if (slot instanceof IDualInputInventoryWithPattern withPattern) {
                    if (!processingLogic.tryCachePossibleRecipesFromPattern(withPattern)) {
                        continue;
                    }
                }

                processingLogic.setSpecialSlotItem(target);
                processingLogic.setInputItems(ArrayUtils.addAll(sharedItems, slot.getItemInputs()));
                processingLogic.setInputFluids(slot.getFluidInputs());

                CheckRecipeResult foundResult = processingLogic.process();
                if (foundResult.wasSuccessful()) return foundResult;
                if (foundResult != CheckRecipeResultRegistry.NO_RECIPE) result = foundResult;
            }
        }
        return result;
    }

    @Nullable
    private static ItemStack extractPatternTarget(IDualInputInventory slot) {
        if (slot instanceof MTEHatchCraftingInputME.PatternSlot<?>patternSlot) {
            var details = patternSlot.getPatternDetails();
            if (details != null) {
                var outputs = details.getCondensedOutputs();
                if (outputs.length > 0) {
                    return outputs[0].getItemStack();
                }
            }
        }
        return null;
    }

    @Override
    @Nullable
    protected PatternTargetKey getSubnetPatternTargetKey(List<MTEHatch> inputs) {
        for (MTEHatch input : inputs) {
            if (input instanceof MTEHatchChiselBus) return null;
        }
        return super.getSubnetPatternTargetKey(inputs);
    }

    @Nonnull
    private CheckRecipeResult checkChiselBuses(@Nonnull CheckRecipeResult currentResult) {
        CheckRecipeResult result = currentResult;
        for (MTEHatchInputBus bus : mInputBusses) {
            if (!(bus instanceof MTEHatchChiselBus chiselBus)) continue;

            List<ItemStack> busItems = collectBusItems(bus);
            if (busItems.isEmpty()) continue;

            ItemStack[] inputArray = busItems.toArray(new ItemStack[busItems.size() + 1]);
            int targetIndex = busItems.size();

            for (int g = 0; g < chiselBus.ghostTargets.getSlots(); g++) {
                ItemStack ghostTarget = chiselBus.ghostTargets.getStackInSlot(g);
                if (ghostTarget == null) continue;

                inputArray[targetIndex] = ghostTarget;
                processingLogic.setInputItems(inputArray);
                processingLogic.setSpecialSlotItem(ghostTarget);

                CheckRecipeResult foundResult = processingLogic.process();
                if (foundResult.wasSuccessful()) return foundResult;
                if (foundResult != CheckRecipeResultRegistry.NO_RECIPE) result = foundResult;
            }

            // Default recipe, without a target block
            processingLogic.setInputItems(busItems.toArray(new ItemStack[0]));
            processingLogic.setSpecialSlotItem(null);

            CheckRecipeResult foundResult = processingLogic.process();
            if (foundResult.wasSuccessful()) return foundResult;
            if (foundResult != CheckRecipeResultRegistry.NO_RECIPE) result = foundResult;
        }
        return result;
    }

    @Nonnull
    private CheckRecipeResult checkRegularBuses(@Nonnull CheckRecipeResult currentResult) {
        CheckRecipeResult result = currentResult;

        short hatchColors = 0;
        for (var bus : mInputBusses) hatchColors |= (short) (1 << bus.getColor());
        for (var hatch : mInputHatches) hatchColors |= (short) (1 << hatch.getColor());
        boolean doColorChecking = hatchColors != 0;
        if (!doColorChecking) hatchColors = 0b1;

        for (byte color = 0; color < (doColorChecking ? 16 : 1); color++) {
            if ((hatchColors & (1 << color)) == 0) continue;
            processingLogic.setInputFluids(getStoredFluidsForColor(Optional.of(color)));

            if (isInputSeparationEnabled()) {
                result = checkRegularBusesSeparated(result, color);
            } else {
                result = checkRegularBusesCombined(result, color);
            }
            if (result.wasSuccessful()) return result;
        }
        return result;
    }

    @Nonnull
    private CheckRecipeResult checkRegularBusesSeparated(@Nonnull CheckRecipeResult currentResult, byte color) {
        CheckRecipeResult result = currentResult;
        if (mInputBusses.isEmpty()) {
            CheckRecipeResult foundResult = processingLogic.process();
            if (foundResult.wasSuccessful()) return foundResult;
            if (foundResult != CheckRecipeResultRegistry.NO_RECIPE) result = foundResult;
        } else {
            for (MTEHatchInputBus bus : mInputBusses) {
                if (bus instanceof MTEHatchCraftingInputME) continue;
                if (bus instanceof MTEHatchChiselBus) continue;
                byte busColor = bus.getColor();
                if (busColor != -1 && busColor != color) continue;

                List<ItemStack> inputItems = collectBusItems(bus);
                if (canUseControllerSlotForRecipe() && getControllerSlot() != null) {
                    inputItems.add(getControllerSlot());
                }
                processingLogic.setInputItems(inputItems);
                CheckRecipeResult foundResult = processingLogic.process();
                if (foundResult.wasSuccessful()) return foundResult;
                if (foundResult != CheckRecipeResultRegistry.NO_RECIPE) result = foundResult;
            }
        }
        return result;
    }

    @Nonnull
    private CheckRecipeResult checkRegularBusesCombined(@Nonnull CheckRecipeResult currentResult, byte color) {
        List<ItemStack> inputItems = new ArrayList<>();
        for (MTEHatchInputBus bus : mInputBusses) {
            if (bus instanceof MTEHatchCraftingInputME) continue;
            if (bus instanceof MTEHatchChiselBus) continue;
            byte busColor = bus.getColor();
            if (busColor != -1 && busColor != color) continue;
            inputItems.addAll(collectBusItems(bus));
        }
        if (canUseControllerSlotForRecipe() && getControllerSlot() != null) {
            inputItems.add(getControllerSlot());
        }
        processingLogic.setInputItems(inputItems);
        CheckRecipeResult foundResult = processingLogic.process();
        if (foundResult.wasSuccessful()) return foundResult;
        if (foundResult != CheckRecipeResultRegistry.NO_RECIPE) return foundResult;
        return currentResult;
    }

    private static List<ItemStack> collectBusItems(MTEHatchInputBus bus) {
        List<ItemStack> items = new ArrayList<>(bus.getSizeInventory());
        for (int i = bus.getSizeInventory() - 1; i >= 0; i--) {
            ItemStack stored = bus.getStackInSlot(i);
            if (stored != null) items.add(stored);
        }
        return items;
    }

    @Override
    protected void sendStartMultiBlockSoundLoop() {
        sendLoopStart(PROCESS_START_SOUND_INDEX);
    }

    @Override
    public int getMaxParallelRecipes() {
        return (16 * GTUtility.getTier(this.getMaxInputVoltage()));
    }

    private static ResourceLocation getChiselSound() {
        if (sChiselSound == null) {
            sChiselSound = new ResourceLocation(Carving.chisel.getVariationSound(Blocks.stone, 0));
        }
        return sChiselSound;
    }

    @Override
    public void doSound(byte aIndex, double aX, double aY, double aZ) {
        switch (aIndex) {
            case PROCESS_START_SOUND_INDEX -> GTUtility
                .doSoundAtClient(getChiselSound(), getTimeBetweenProcessSounds(), 1.0F, 1.0F, aX, aY, aZ);
            case INTERRUPT_SOUND_INDEX -> GTUtility
                .doSoundAtClient(SoundResource.IC2_MACHINES_INTERRUPT_ONE, 100, 1.0F, aX, aY, aZ);
        }
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiIndustrialChisel;
    }

    @Override
    public boolean isValidSlot(int aIndex) {
        return aIndex > 1;
    }

    @Override
    protected boolean canUseControllerSlotForRecipe() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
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
