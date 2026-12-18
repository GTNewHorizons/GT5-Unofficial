package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing;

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

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialFluidHeater extends MTEExtendedPowerMultiBlockBase<MTEIndustrialFluidHeater>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private int casingAmount;
    // spotless:off
    private static final String[][] structure = {
        { " TTT ", "TTTTT", "TTTTT", "TTTTT", " TTT " },
        { " XXX ", "X---X", "X---X", "X---X", " XXX " },
        { " XXX ", "X---X", "X---X", "X---X", " XXX " },
        { " XXX ", "X---X", "X---X", "X---X", " XXX " },
        { " X~X ", "X---X", "X---X", "X---X", " XXX " },
        { " BBB ", "BBBBB", "BBBBB", "BBBBB", " BBB " }, };
    // spotless:on
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static IStructureDefinition<MTEIndustrialFluidHeater> STRUCTURE_DEFINITION = null;

    public MTEIndustrialFluidHeater(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialFluidHeater(final String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialFluidHeater(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.fluid_heater"))
            .addBulkMachineInfo(8, 2.2f, 0.9f)
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(5, 6, 5, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addCasing("47", Casings.ThermalContainmentCasing.getLocalizedName(), false)
            .addCasing("34-37", Casings.MultiUseCasing.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_top_or_bottom_casing"), 1, 2)
            .addMaintenanceHatch(
                "1",
                StatCollector.translateToLocal("gt.mbtt.structure.any_top_or_bottom_casing"),
                1,
                2)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_top_or_bottom_casing"), 1, 2)
            .addInputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addOutputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_top_casing"), 2)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .toolTipFinisher();
        return tt;
    }

    @Override
    public IStructureDefinition<MTEIndustrialFluidHeater> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialFluidHeater>builder()
                .addShape(STRUCTURE_PIECE_MAIN, transpose(structure))
                .addElement(
                    'B',
                    buildHatchAdder(MTEIndustrialFluidHeater.class)
                        .atLeast(InputBus, InputHatch, Maintenance, Energy, Muffler)
                        .casingIndex(Casings.MultiUseCasing.textureId)
                        .hint(1)
                        .buildAndChain(onElementPass(x -> ++x.casingAmount, Casings.MultiUseCasing.asElement())))
                .addElement('X', Casings.ThermalContainmentCasing.asElement())
                .addElement(
                    'T',
                    buildHatchAdder(MTEIndustrialFluidHeater.class)
                        .atLeast(OutputBus, OutputHatch, Maintenance, Energy, Muffler)
                        .casingIndex(Casings.MultiUseCasing.textureId)
                        .hint(2)
                        .buildAndChain(onElementPass(x -> ++x.casingAmount, Casings.MultiUseCasing.asElement())))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 2, 4, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 2, 4, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 2, 4, 0, errors)) return;
        checkCasingMin(errors, casingAmount, 34);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasAnyInput(errors);
        checkHasAnyOutput(errors);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            TexturesGtBlock.oMCAFluidHeater,
            TexturesGtBlock.oMCAFluidHeaterGlow,
            TexturesGtBlock.oMCAFluidHeaterActive,
            TexturesGtBlock.oMCAFluidHeaterActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.MultiUseCasing.getCasingTexture();
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.fluidHeaterRecipes;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic().setSpeedBonus(1.0D / 2.2D)
            .setEuModifier(0.9D)
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    public int getMaxParallelRecipes() {
        return (8 * GTUtility.getTier(this.getMaxInputVoltage()));
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiIndustrialFluidHeater;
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
