package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_IMPLOSION_COMPRESSOR;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_IMPLOSION_COMPRESSOR_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_IMPLOSION_COMPRESSOR_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_IMPLOSION_COMPRESSOR_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;

import bartworks.API.recipe.BartWorksRecipeMaps;
import fox.spiteful.avaritia.blocks.LudicrousBlocks;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.structure.error.ErrorType;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.GTStructureChannels;

@IMetaTileEntity.SkipGenerateDescription
public class MTEElectricImplosionCompressor extends MTEExtendedPowerMultiBlockBase<MTEElectricImplosionCompressor>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private int pistonTier = 0;
    private int casingAmount;
    private static final int OFFSET_X = 7;
    private static final int OFFSET_Y = 5;
    private static final int OFFSET_Z = 1;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private int glassTier = -1;

    public MTEElectricImplosionCompressor(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEElectricImplosionCompressor(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
        return new MTEElectricImplosionCompressor(this.mName);
    }

    public static ImmutableList<Pair<Block, Integer>> getTierBlockList() {
        ImmutableList.Builder<Pair<Block, Integer>> builder = ImmutableList.builder();

        builder.add(Pair.of(GregTechAPI.sBlockMetal5, 2));

        if (Mods.Avaritia.isModLoaded()) {
            builder.add(Pair.of(LudicrousBlocks.resource_block, 1));
        }

        builder.add(Pair.of(GregTechAPI.sBlockMetal9, 4));
        builder.add(Pair.of(GregTechAPI.sBlockMetal9, 3));
        builder.add(Pair.of(GregTechAPI.sBlockMetal9, 8));

        return builder.build();
    }

    @Nullable
    public static Integer getTierBlock(Block block, int meta) {
        if (block == null) return null;
        if (block == GregTechAPI.sBlockMetal5 && meta == 2) return 1;

        if (Mods.Avaritia.isModLoaded()) {
            if (block == LudicrousBlocks.resource_block && meta == 1) return 2;
            if (block == GregTechAPI.sBlockMetal9 && meta == 4) return 3;
            if (block == GregTechAPI.sBlockMetal9 && meta == 3) return 4;
            if (block == GregTechAPI.sBlockMetal9 && meta == 8) return 5;
        } else {
            if (block == GregTechAPI.sBlockMetal9 && meta == 4) return 2;
            if (block == GregTechAPI.sBlockMetal9 && meta == 3) return 3;
            if (block == GregTechAPI.sBlockMetal9 && meta == 8) return 4;
        }
        return null;
    }

    // Lazy allocation needed to fix piston tiers not appearing in NEI viewer
    private static IStructureDefinition<MTEElectricImplosionCompressor> STRUCTURE_DEFINITION = null;

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.implosion_compressor"))
            .addMarkdown(
                new ResourceLocation("gregtech", "electric-implosion-compressor"),
                ImmutableMap.<String, Object>builder()
                    .put("tier_1_para", getMaxParallelRecipes(1))
                    .put("tier_2_para", getMaxParallelRecipes(2))
                    .put("tier_3_para", getMaxParallelRecipes(3))
                    .put("tier_4_para", getMaxParallelRecipes(4))
                    .put("tier_5_para", getMaxParallelRecipes(5))
                    .build())
            .addMaxTierSkips(1)
            .addSupportAny()
            .beginStructureBlock(15, 7, 7, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addCasing("230-247", Casings.NaquadahReinforcedBlock.getLocalizedName(), false)
            .addCasing("36", Casings.RobustTungstenSteelMachineCasing.getLocalizedName(), false)
            .addCasing("24", StatCollector.translateToLocal("gt.mbtt.structure.containment_block"), true)
            .addCasing("22", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("10", Casings.PTFEPipeCasing.getLocalizedName(), false)
            .addCasing("2", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Naquadah), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_reinforced_block"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_reinforced_block"), 1)
            .addInputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_reinforced_block"), 1)
            .addOutputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_reinforced_block"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public IStructureDefinition<MTEElectricImplosionCompressor> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEElectricImplosionCompressor>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    new String[][] {
                        { "               ", "F F         F F", "F F         F F", "F F         F F", "F F         F F",
                            "F F         F F", "               " },
                        { "F F         F F", "F F   FFF   F F", "FBF  FFAFF  FBF", "FBF  AAAAA  FBF", "FBF  FFAFF  FBF",
                            "F F   F~F   F F", "F F         F F" },
                        { "F F         F F", "FBF  FFCFF  FBF", "F FFFEEEEEFFF F", "F FAA     AAF F", "F FFFEEEEEFFF F",
                            "FBF  FFCFF  FBF", "F F         F F" },
                        { "F F         F F", "FBFFFFCCCFFFFBF", "F FBBBEDEBBBF F", "F F         F F", "F FBBBEDEBBBF F",
                            "FBFFFFCCCFFFFBF", "F F         F F" },
                        { "F F         F F", "FBF  FFCFF  FBF", "F FFFEEEEEFFF F", "F FAA     AAF F", "F FFFEEEEEFFF F",
                            "FBF  FFCFF  FBF", "F F         F F" },
                        { "F F         F F", "F F   FFF   F F", "FBF  FFAFF  FBF", "FBF  AAAAA  FBF", "FBF  FFAFF  FBF",
                            "F F   FFF   F F", "F F         F F" },
                        { "               ", "F F         F F", "F F         F F", "F F         F F", "F F         F F",
                            "F F         F F", "               " } })
                .addElement('A', chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))
                .addElement('B', Casings.RobustTungstenSteelMachineCasing.asElement())
                .addElement('C', Casings.PTFEPipeCasing.asElement())
                .addElement('D', ofFrame(Materials.Naquadah))
                .addElement(
                    'E',
                    GTStructureChannels.EIC_PISTON.use(
                        StructureUtility.ofBlocksTiered(
                            MTEElectricImplosionCompressor::getTierBlock,
                            getTierBlockList(),
                            -1,
                            (t, m) -> t.pistonTier = m,
                            t -> t.pistonTier)))
                .addElement(
                    'F',
                    buildHatchAdder(MTEElectricImplosionCompressor.class)
                        .atLeast(Energy.or(ExoticEnergy), InputBus, OutputBus, Maintenance, InputHatch, OutputHatch)
                        .casingIndex(Casings.NaquadahReinforcedBlock.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.NaquadahReinforcedBlock.asElement())))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return BartWorksRecipeMaps.electricImplosionCompressorRecipes;
    }

    private static final Knob<Integer> PISTON_TIER = Knob
        .ofInt("gregtech:piston_tier", 1, Mods.Avaritia.isModLoaded() ? 5 : 4)
        .inStructure(GTStructureChannels.EIC_PISTON, MTEElectricImplosionCompressor::getPistonBlock);

    private static ItemStack getPistonBlock(int tier) {
        final Pair<Block, Integer> piston = getTierBlockList().get(tier - 1);
        return new ItemStack(piston.getLeft(), 1, piston.getRight());
    }

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(PISTON_TIER, () -> pistonTier);
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        return super.createCalculator(knobs).setParallel(getMaxParallelRecipes(knobs.get(PISTON_TIER)));
    }

    public static int getMaxParallelRecipes(int pistonTier) {
        return (int) GTUtility.powInt(4, Math.max(pistonTier - 1, 0));
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack itemStack,
        List<StructureError> errors) {
        int mMaxHatchTier = 0;
        casingAmount = 0;
        pistonTier = -1;
        glassTier = -1;

        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;

        List<MTEHatch> energyHatches = getExoticAndNormalEnergyHatchList();
        for (MTEHatch hatch : energyHatches) {
            mMaxHatchTier = Math.max(mMaxHatchTier, hatch.mTier);
        }
        checkCasingMin(errors, casingAmount, 230);
        if (energyHatches.isEmpty()) {
            errors.add(StructureErrors.hatchCount(ErrorType.TOO_FEW, Energy, 0, 1));
        }
        checkHasMaintenanceHatch(errors);
        checkHasAnyInput(errors);
        checkHasAnyOutput(errors);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_IMPLOSION_COMPRESSOR,
            OVERLAY_FRONT_IMPLOSION_COMPRESSOR_GLOW,
            OVERLAY_FRONT_IMPLOSION_COMPRESSOR_ACTIVE,
            OVERLAY_FRONT_IMPLOSION_COMPRESSOR_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.NaquadahReinforcedBlock.getCasingTexture();
    }

    @Override
    public void construct(ItemStack itemStack, boolean b) {
        buildPiece(STRUCTURE_PIECE_MAIN, itemStack, b, OFFSET_X, OFFSET_Y, OFFSET_Z);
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
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    private String createParallelText(EnumChatFormatting blockColor, String block, int parallels) {
        return String.format(
            "%s%s%s : %s%d%s %s",
            blockColor,
            block,
            EnumChatFormatting.GRAY,
            EnumChatFormatting.GOLD,
            parallels,
            EnumChatFormatting.GRAY,
            parallels == 1 ? "Parallel" : "Parallels");
    }
}
