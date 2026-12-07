package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTStructureUtility.ofSheetMetal;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizons.pvnrt.Gases;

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
import gregtech.api.pollution.ExhaustMix;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTEAdvImplosionCompressor extends MTEExtendedPowerMultiBlockBase<MTEAdvImplosionCompressor>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final ExhaustMix EXHAUST_MIX = ExhaustMix.builder()
        .add(Gases.CARBON_DIOXIDE, 50)
        .add(Gases.CARBON_MONOXIDE, 50)
        .build();

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_X = 3;
    private static final int OFFSET_Y = 7;
    private static final int OFFSET_Z = 0;

    private int casingAmount;
    private static final IStructureDefinition<MTEAdvImplosionCompressor> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEAdvImplosionCompressor>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            new String[][] {
                { "       ", "       ", "   A   ", "  A A  ", "   A   ", "   D   ", "  D D  ", "  B~B  ", "  BDB  " },
                { "       ", "  AAA  ", " AA AA ", " A   A ", " AA AA ", " DAAAD ", "       ", " BBBBB ", " DBBBD " },
                { "  CEC  ", " AA AA ", " A   A ", "A     A", " A   A ", " AA AA ", "D  A  D", "BBBBBBB", "BBBBBBB" },
                { "  E E  ", " A   A ", "A     A", "       ", "A     A", "DA   AD", "  A A  ", "BBBBBBB", "DBBBBBD" },
                { "  CEC  ", " AA AA ", " A   A ", "A     A", " A   A ", " AA AA ", "D  A  D", "BBBBBBB", "BBBBBBB" },
                { "       ", "  AAA  ", " AA AA ", " A   A ", " AA AA ", " DAAAD ", "       ", " BBBBB ", " DBBBD " },
                { "       ", "       ", "   A   ", "  A A  ", "   A   ", "   D   ", "  D D  ", "  BBB  ", "  BDB  " } })
        .addElement('A', Casings.RefinedGraphiteBlock.asElement())
        .addElement(
            'B',
            ofChain(
                buildHatchAdder(MTEAdvImplosionCompressor.class)
                    .atLeast(InputBus, OutputBus, Maintenance, Energy, Muffler)
                    .casingIndex(Casings.RobustTungstenSteelMachineCasing.textureId)
                    .hint(1)
                    .build(),
                onElementPass(x -> ++x.casingAmount, Casings.RobustTungstenSteelMachineCasing.asElement())))
        .addElement('C', ofFrame(Materials.Gold))
        .addElement('D', ofFrame(Materials.TungstenSteel))
        .addElement('E', ofSheetMetal(Materials.Gold))
        .build();

    public MTEAdvImplosionCompressor(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEAdvImplosionCompressor(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEAdvImplosionCompressor(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        final String anyCasing = StatCollector.translateToLocal("gt.mbtt.structure.any_casing");
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.implosion_compressor_basic"))
            .addMarkdown(new ResourceLocation("gregtech", "adv-implosion-compressor"))
            .addStaticSpeedInfo(2f)
            .addStaticEuEffInfo(1f)
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(7, 9, 7, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addCasing("80", Casings.RefinedGraphiteBlock.getLocalizedName(), false)
            .addCasing("50-60", Casings.RobustTungstenSteelMachineCasing.getLocalizedName(), false)
            .addCasing("24", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.TungstenSteel), false)
            .addCasing("4", OrePrefixes.sheetmetal.getLocalizedNameForItem(Materials.Gold), false)
            .addCasing("4", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Gold), false)
            .addEnergyHatch("1+", anyCasing, 1)
            .addMaintenanceHatch("1", anyCasing, 1)
            .addMufflerHatch("1", anyCasing, 1)
            .addInputBus("1+", anyCasing, 1)
            .addOutputBus("1+", anyCasing, 1)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public IStructureDefinition<MTEAdvImplosionCompressor> getStructureDefinition() {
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
        checkCasingMin(errors, casingAmount, 50);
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
            TexturesGtBlock.oMCAAdvancedImplosion,
            TexturesGtBlock.oMCAAdvancedImplosionGlow,
            TexturesGtBlock.oMCAAdvancedImplosionActive,
            TexturesGtBlock.oMCAAdvancedImplosionActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.RobustTungstenSteelMachineCasing.getCasingTexture();
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.implosionRecipes;
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -1;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic().noRecipeCaching()
            .setSpeedBonus(1.0D / 2.0D)
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    protected SoundResource getProcessStartSound() {
        return SoundResource.RANDOM_EXPLODE;
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiAdvImplosion;
    }

    @Override
    protected ExhaustMix getExhaustMix() {
        return EXHAUST_MIX;
    }

    @Override
    public int getMaxParallelRecipes() {
        return (GTUtility.getTier(this.getMaxInputVoltage()) / 2 + 1);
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
