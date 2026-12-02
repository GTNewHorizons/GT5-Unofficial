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
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.ImmutableMap;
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
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.pollution.PollutionConfig;

@IMetaTileEntity.SkipGenerateDescription
public class MTENuclearSaltProcessingPlant extends MTEExtendedPowerMultiBlockBase<MTENuclearSaltProcessingPlant>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final int BASE_PARALLEL = 2;
    private static final double DURATION_MULTIPLIER = 2.5D;
    private static final double EU_MULTIPLIER = 1.0D;

    private int casingAmount;
    // spotless:off
    private static final String[][] structure = {
        { "AAA   AAA", "ADA   ADA", "AAA   AAA" },
        { "ABBA ACCA", "B  AAA  C", "ABBA ACCA" },
        { "ABBB~CCCA", "B       C", "ABBBFCCCA" },
        { "ABBA ACCA", "B  AAA  C", "ABBA ACCA" },
        { "AAA   AAA", "AEA   AEA", "AAA   AAA" } };
    // spotless:on
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static IStructureDefinition<MTENuclearSaltProcessingPlant> STRUCTURE_DEFINITION = null;

    public MTENuclearSaltProcessingPlant(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTENuclearSaltProcessingPlant(String mName) {
        super(mName);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTENuclearSaltProcessingPlant(this.mName);
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondNuclearSaltProcessingPlant;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.nuclear_salt_processing_plant"))
            .addMarkdown(
                new ResourceLocation("gregtech", "nuclear-salt-processing-plant"),
                ImmutableMap.<String, Object>builder()
                    .put("parallels", BASE_PARALLEL)
                    .put("speed", Math.round(DURATION_MULTIPLIER * 100))
                    .put("eu_eff", Math.round(EU_MULTIPLIER * 100))
                    .build())
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(9, 5, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_3rd_layer"))
            .addCasing("58", Casings.IVMachineCasing.getLocalizedName(), false)
            .addCasing("0-32", Casings.ThermallyInsulatedCasing.getLocalizedName(), false)
            .addEnergyHatch("2", StatCollector.translateToLocal("gt.mbtt.structure.bottom_insulated_casings"), 5)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.casing_behind_controller"), 1)
            .addMufflerHatch("2", StatCollector.translateToLocal("gt.mbtt.structure.top_insulated_casings"), 4)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_left_side_insulated_casing"), 2)
            .addInputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_left_side_insulated_casing"), 2)
            .addOutputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_right_side_insulated_casing"), 3)
            .addOutputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_right_side_insulated_casing"), 3)
            .toolTipFinisher();
        // spotless:on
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
            Textures.BlockIcons.OVERLAY_FRONT_DISASSEMBLER,
            Textures.BlockIcons.OVERLAY_FRONT_DISASSEMBLER_GLOW,
            Textures.BlockIcons.OVERLAY_FRONT_DISASSEMBLER_ACTIVE,
            Textures.BlockIcons.OVERLAY_FRONT_DISASSEMBLER_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.ThermallyInsulatedCasing.getCasingTexture();
    }

    @Override
    public IStructureDefinition<MTENuclearSaltProcessingPlant> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTENuclearSaltProcessingPlant>builder()
                .addShape(STRUCTURE_PIECE_MAIN, transpose(structure))
                .addElement('A', Casings.IVMachineCasing.asElement())
                .addElement(
                    'B',
                    buildHatchAdder(MTENuclearSaltProcessingPlant.class).atLeast(InputBus, InputHatch)
                        .casingIndex(Casings.ThermallyInsulatedCasing.textureId)
                        .hint(2)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.ThermallyInsulatedCasing.asElement())))
                .addElement(
                    'C',
                    buildHatchAdder(MTENuclearSaltProcessingPlant.class).atLeast(OutputBus, OutputHatch)
                        .casingIndex(Casings.ThermallyInsulatedCasing.textureId)
                        .hint(3)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.ThermallyInsulatedCasing.asElement())))
                .addElement(
                    'D',
                    buildHatchAdder(MTENuclearSaltProcessingPlant.class).atLeast(Muffler)
                        .casingIndex(Casings.ThermallyInsulatedCasing.textureId)
                        .hint(4)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.ThermallyInsulatedCasing.asElement())))
                .addElement(
                    'E',
                    buildHatchAdder(MTENuclearSaltProcessingPlant.class).atLeast(Energy)
                        .casingIndex(Casings.ThermallyInsulatedCasing.textureId)
                        .hint(5)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.ThermallyInsulatedCasing.asElement())))
                .addElement(
                    'F', // This is the only position maintenance is allowed, and we force a maintenance hatch here
                    buildHatchAdder(MTENuclearSaltProcessingPlant.class).atLeast(Maintenance)
                        .casingIndex(Casings.ThermallyInsulatedCasing.textureId)
                        .hint(1)
                        .build())
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack itemStack, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, itemStack, hintsOnly, 4, 2, 0);
    }

    @Override
    public int survivalConstruct(ItemStack itemStack, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, itemStack, 4, 2, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity baseMetaTileEntity, ItemStack itemStack, List<StructureError> errors) {
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 4, 2, 0, errors)) return;
        checkCasingMin(errors, casingAmount, 1);
        checkHatchExact(errors, Energy, 2);
        checkHatchExact(errors, Muffler, 2);
        checkHasInputHatch(errors);
        checkHasOutputHatch(errors);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.nuclearSaltProcessingPlantRecipes;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic().setSpeedBonus(1.0D / DURATION_MULTIPLIER)
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    public int getMaxParallelRecipes() {
        return BASE_PARALLEL * (Math.max(1, GTUtility.getTier(getMaxInputVoltage())));
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }
}
