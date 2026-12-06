package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTOreDictUnificator.getAssociation;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.ParallelHelper.addFluidsLong;
import static gregtech.api.util.ParallelHelper.addItemsLong;
import static gregtech.api.util.ParallelHelper.calculateIntegralChancedOutputMultiplier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.ITierConverter;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.TAE;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchBulkCatalystHousing;
import gregtech.api.objects.ItemData;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.ISBRWorldContext;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.ParallelHelper;
import gregtech.common.misc.GTStructureChannels;
import gregtech.crossmod.ae2.PatternTargetKey.MaxSpecialValue;
import gtPlusPlus.core.block.ModBlocks;
import gtPlusPlus.core.material.MaterialsElements;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import io.netty.buffer.ByteBuf;

@SuppressWarnings("SpellCheckingInspection")
@IMetaTileEntity.SkipGenerateDescription
public class MTEQuantumForceTransformer extends MTEExtendedPowerMultiBlockBase<MTEQuantumForceTransformer>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private int mCasing;
    protected int mCraftingTier = 0;
    protected int mFocusingTier = 0;
    protected int mMaxParallel = 0;
    private boolean mFluidMode = false, doFermium = false, doNeptunium = false;
    private boolean renderDisabled = false;
    private static final Fluid mNeptunium = MaterialsElements.getInstance().NEPTUNIUM.getPlasma();
    private static final Fluid mFermium = MaterialsElements.getInstance().FERMIUM.getPlasma();
    private static final String MAIN_PIECE = "main";
    private static final int PLASMA_PER_FOCUS_TIER = 4;
    private static final double FORCE_FIELD_RADIUS = 7.5;
    private static final int FORCE_FIELD_CURVE_SEGMENTS = 32;
    private static final int FORCE_FIELD_BACK_OFFSET = 3;
    private static final int FORCE_FIELD_SECTION_SIZE = 16;
    private static final double FORCE_FIELD_VERTEX_MIN = -7.99;
    private static final double FORCE_FIELD_VERTEX_MAX = 23.99;
    private final ArrayList<MTEHatchBulkCatalystHousing> catalystHousings = new ArrayList<>();
    // y-axis offset by +0.5 to counter the coordinate adjustment when rendering
    private static final double FORCE_FIELD_ORIGINAL_TOP_B = -3.5;
    private static final double FORCE_FIELD_ORIGINAL_BOTTOM_B = 0.5;
    private static final double[][] FORCE_FIELD_PANEL_DIRECTIONS = { { 4, 6.65 }, { -4, 6.65 }, { -6.65, 4 },
        { -6.65, -4 }, { -4, -6.65 }, { 4, -6.65 }, { 6.65, -4 }, { 6.65, 4 } };
    private static final int FORCE_FIELD_PANEL_COUNT = FORCE_FIELD_PANEL_DIRECTIONS.length;
    // Structure local B increases downwards. Row 17 ends at B = -2.5, row 20 is the base.
    private static final double FORCE_FIELD_TOP_B = -2.5 + 1.0 / 64.0;
    // Keep the lower edge half a block above the bottom of the supporting pillars.
    private static final double FORCE_FIELD_BOTTOM_B = 0.0;
    // spotless:off
    private static final String[][] STRUCTURE_SHAPE = { // A - 142, B - 234, C - 177, D - 96, E - 224, H - 36, M - 21
    {"               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "   BBBBABBBB   ", "   BAAAAAAAB   ", "   BABBABBAB   ", "   BA     AB   ", "    A     A    ", "    A     A    ", "    A     A    "},
    {"               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "   AAABBBAAA   ", "  BAAAAAAAAAB  ", "  B         B  ", "  A         A  ", "  A         A  ", "               ", "               ", "               "},
    {"               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "    AA   AA    ", "  AA       AA  ", " BAA       AAB ", " B           B ", " A           A ", " A           A ", "               ", "               ", "               "},
    {"               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "     BAAAB     ", "   AA     AA   ", " AA         AA ", "BAA         AAB", "B             B", "A             A", "A             A", "A             A", "A             A", "A             A"},
    {"      TTT      ", "      EEE      ", "      EEE      ", "      EEE      ", "      DDD      ", "      EEE      ", "      DDD      ", "      EEE      ", "      EEE      ", "      EEE      ", "      DDD      ", "    BAEEEAB    ", "  AA  EEE  AA  ", " A    EEE    A ", "BA    DDD    AB", "B     EEE     B", "B     DDD     B", "      EEE      ", "      EEE      ", "      EEE      ", "      H~H      "},
    {"     TTTTT     ", "     ECCCE     ", "     ECCCE     ", "     ECCCE     ", "     D   D     ", "     ECCCE     ", "     D   D     ", "     ECCCE     ", "     ECCCE     ", "     ECCCE     ", "     D   D     ", "   BAECCCEAB   ", "  A  ECCCE  A  ", " A   ECCCE   A ", "BA   D   D   AB", "B    ECCCE    B", "B    D   D    B", "B    ECCCE    B", "     ECCCE     ", "     ECCCE     ", "     HHHHH     "},
    {"    TTTTTTT    ", "    ECCCCCE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "  BAEC   CEAB  ", " B  EC   CE  B ", "BB  EC   CE  BB", "BA  D     D  AB", "A   EC   CE   A", "A   D     D   A", "A   EC   CE   A", "    EC   CE    ", "    EC   CE    ", "    HHHHHHH    "},
    {"    TTTTTTT    ", "    ECCCCCE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "  AAEC   CEAA  ", " A  EC   CE  A ", "AB  EC   CE  BA", "AA  D     D  AA", "A   EC   CE   A", "A   D     D   A", "    EC   CE    ", "    EC   CE    ", "    EC   CE    ", "    HHHHHHH    "},
    {"    TTTTTTT    ", "    ECCCCCE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "  BAEC   CEAB  ", " B  EC   CE  B ", "BB  EC   CE  BB", "BA  D     D  AB", "A   EC   CE   A", "A   D     D   A", "A   EC   CE   A", "    EC   CE    ", "    EC   CE    ", "    HHHHHHH    "},
    {"     TTTTT     ", "     ECCCE     ", "     ECCCE     ", "     ECCCE     ", "     D   D     ", "     ECCCE     ", "     D   D     ", "     ECCCE     ", "     ECCCE     ", "     ECCCE     ", "     D   D     ", "   BAECCCEAB   ", "  A  ECCCE  A  ", " A   ECCCE   A ", "BA   D   D   AB", "B    ECCCE    B", "B    D   D    B", "B    ECCCE    B", "     ECCCE     ", "     ECCCE     ", "     HHHHH     "},
    {"      TTT      ", "      EEE      ", "      EEE      ", "      EEE      ", "      DDD      ", "      EEE      ", "      DDD      ", "      EEE      ", "      EEE      ", "      EEE      ", "      DDD      ", "    BAEEEAB    ", "  AA  EEE  AA  ", " A    EEE    A ", "BA    DDD    AB", "B     EEE     B", "B     DDD     B", "      EEE      ", "      EEE      ", "      EEE      ", "      HHH      "},
    {"               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "     BAAAB     ", "   AA     AA   ", " AA         AA ", "BAA         AAB", "B             B", "A             A", "A             A", "A             A", "A             A", "A             A"},
    {"               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "    AA   AA    ", "  AA       AA  ", " BAA       AAB ", " B           B ", " A           A ", " A           A ", "               ", "               ", "               "},
    {"               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "   AAABBBAAA   ", "  BAAAAAAAAAB  ", "  B         B  ", "  A         A  ", "  A         A  ", "               ", "               ", "               "},
    {"               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "   BBBBABBBB   ", "   BBBAAABBB   ", "   ABBAAABBA   ", "   A BA AB A   ", "      A A      ", "      A A      ", "      A A      "},
    };
    // spotless:on
    private static final IStructureDefinition<MTEQuantumForceTransformer> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEQuantumForceTransformer>builder()
        .addShape(MAIN_PIECE, STRUCTURE_SHAPE)
        .addElement(
            'A',
            GTStructureChannels.QFT_MANIPULATOR.use(
                StructureUtility.ofBlocksTiered(
                    craftingTierConverter(),
                    getAllCraftingTiers(),
                    0,
                    MTEQuantumForceTransformer::setCraftingTier,
                    MTEQuantumForceTransformer::getCraftingTier)))
        .addElement(
            'B',
            GTStructureChannels.QFT_SHIELDING.use(
                StructureUtility.ofBlocksTiered(
                    focusingTierConverter(),
                    getAllFocusingTiers(),
                    0,
                    MTEQuantumForceTransformer::setFocusingTier,
                    MTEQuantumForceTransformer::getFocusingTier)))
        .addElement('C', ofBlock(ModBlocks.blockCasings4Misc, 4))
        .addElement('D', ofBlock(ModBlocks.blockCasings2Misc, 12))
        .addElement('E', lazy(t -> ofBlock(t.getCasingBlock1(), t.getCasingMeta1())))
        .addElement(
            'H',
            buildHatchAdder(MTEQuantumForceTransformer.class)
                .atLeast(InputBus, InputHatch, Energy.or(ExoticEnergy), SpecialHatchElement.CatalystHousing)
                .casingIndex(TAE.getIndexFromPage(0, 10))
                .hint(1)
                .buildAndChain(onElementPass(x -> ++x.mCasing, ofBlock(ModBlocks.blockCasings2Misc, 12))))
        .addElement(
            'T',
            buildHatchAdder(MTEQuantumForceTransformer.class).atLeast(OutputBus, OutputHatch)
                .casingIndex(TAE.getIndexFromPage(0, 10))
                .hint(2)
                .buildAndChain(onElementPass(x -> ++x.mCasing, ofBlock(ModBlocks.blockCasings2Misc, 12))))
        .build();

    public MTEQuantumForceTransformer(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEQuantumForceTransformer(final String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTEQuantumForceTransformer(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.quantum_force_transformer"))
            .addMarkdown(new ResourceLocation("gregtech", "quantum-force-transformer"), ImmutableMap.of("plasma", PLASMA_PER_FOCUS_TIER))
            .addUnlimitedTierSkips()
            .addSupportAny()
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(15, 21, 15, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center_of_central_column"))
            .addCasing("236", StatCollector.translateToLocal("gt.mbtt.structure.pulse_manipulator_casing"), true)
            .addCasing("224", Casings.ForceFieldGlass.getLocalizedName(), false)
            .addCasing("177", Casings.QuantumForceTransformerCoilCasing.getLocalizedName(), false)
            .addCasing("80-149", Casings.BulkProductionFrame.getLocalizedName(), false)
            .addCasing("142", StatCollector.translateToLocal("gt.mbtt.structure.shielding_core_casing"), true)
            .addMiscHatch("1+", ItemList.Hatch_Catalyst_Bulk.get(1).getDisplayName(), StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addInputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addOutputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_top_casing"), 2)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.QFT_MANIPULATOR)
            .addSubChannel(GTStructureChannels.QFT_SHIELDING)
            .toolTipFinisher();
        return tt;
        //spotless:on
    }

    @Override
    public IStructureDefinition<MTEQuantumForceTransformer> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        this.mCasing = 0;
        this.mCraftingTier = 0;
        this.mFocusingTier = 0;
        catalystHousings.clear();
        if (!checkPiece(MAIN_PIECE, 7, 20, 4, errors)) return;
        checkHasAnyEnergy(errors);
        checkHasAnyInput(errors);
        checkHasAnyOutput(errors);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(MAIN_PIECE, stackSize, hintsOnly, 7, 20, 4);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(MAIN_PIECE, stackSize, 7, 20, 4, elementBudget, env, false, true);
    }

    public static List<Pair<Block, Integer>> getAllCraftingTiers() {
        return new ArrayList<>() {

            {
                add(Pair.of(ModBlocks.blockCasings5Misc, 7));
                add(Pair.of(ModBlocks.blockCasings5Misc, 8));
                add(Pair.of(ModBlocks.blockCasings5Misc, 9));
                add(Pair.of(ModBlocks.blockCasings5Misc, 10));
            }
        };
    }

    public static List<Pair<Block, Integer>> getAllFocusingTiers() {
        return new ArrayList<>() {

            {
                add(Pair.of(ModBlocks.blockCasings5Misc, 11));
                add(Pair.of(ModBlocks.blockCasings5Misc, 12));
                add(Pair.of(ModBlocks.blockCasings5Misc, 13));
                add(Pair.of(ModBlocks.blockCasings5Misc, 14));
            }
        };
    }

    public static ITierConverter<Integer> craftingTierConverter() {
        return (block, meta) -> {
            if (block == null) {
                return null;
            } else if (block == ModBlocks.blockCasings5Misc) { // Resonance Chambers
                switch (meta) {
                    case 7 -> {
                        return 1;
                    }
                    case 8 -> {
                        return 2;
                    }
                    case 9 -> {
                        return 3;
                    }
                    case 10 -> {
                        return 4;
                    }
                }
            }
            return null;
        };
    }

    public static ITierConverter<Integer> focusingTierConverter() {
        return (block, meta) -> {
            if (block == null) {
                return null;
            } else if (block == ModBlocks.blockCasings5Misc) { // Generation Coils
                switch (meta) {
                    case 11 -> {
                        return 1;
                    }
                    case 12 -> {
                        return 2;
                    }
                    case 13 -> {
                        return 3;
                    }
                    case 14 -> {
                        return 4;
                    }
                }
            }
            return null;
        };
    }

    private void setCraftingTier(int tier) {
        mCraftingTier = tier;
    }

    private void setFocusingTier(int tier) {
        mFocusingTier = tier;
    }

    private int getCraftingTier() {
        return mCraftingTier;
    }

    private int getFocusingTier() {
        return mFocusingTier;
    }

    protected int getCasingTextureId() {
        return TAE.getIndexFromPage(0, 10);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.quantumForceTransformerRecipes;
    }

    @Override
    protected MaxSpecialValue getPatternRecipeFilter() {
        return new MaxSpecialValue(getCraftingTier());
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            private int[] chances;
            private FluidStack[] fluidModeItems;

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                if (!getPatternRecipeFilter().test(recipe)) {
                    return CheckRecipeResultRegistry.insufficientMachineTier(recipe.mSpecialValue);
                }

                int numberOfCatalyst = 0;
                ItemStack requiredCatalyst = recipe.getMetadata(GTRecipeConstants.QFT_CATALYST);
                assert requiredCatalyst != null;
                int catalystMeta = requiredCatalyst.getItemDamage();
                if (catalystHousings.isEmpty()) {
                    return SimpleCheckRecipeResult.ofFailure("no_catalyst");
                }
                boolean catalystsFound = false;
                for (MTEHatchBulkCatalystHousing catalystHousing : catalystHousings) {
                    ItemStack storedCatalysts = catalystHousing.getItemStack();
                    int storedCatalystMeta = catalystHousing.getStoredCatalystMeta();
                    if (storedCatalysts == null || storedCatalystMeta != catalystMeta) {
                        continue;
                    }
                    numberOfCatalyst = catalystHousing.getItemCount();
                    catalystsFound = true;
                    break;
                }
                if (!catalystsFound) {
                    return SimpleCheckRecipeResult.ofFailure("no_catalyst");
                }

                mMaxParallel = numberOfCatalyst;
                maxParallel = mMaxParallel;
                doFermium = false;
                doNeptunium = false;

                // prevents neptunium plasma being consumed if there is nothing to focus
                int circuit = findProgrammedCircuitNumber();
                int outputCount = recipe.mOutputs.length + recipe.mFluidOutputs.length;
                if (recipe.getMetadataOrDefault(GTRecipeConstants.QFT_FOCUS_TIER, 1) <= getFocusingTier()) {
                    FluidStack[] fluids = inputFluids;
                    for (FluidStack fluid : fluids) {
                        if (fluid.getFluid()
                            .equals(mNeptunium) && circuit >= 0
                            && circuit < outputCount) {
                            doNeptunium = true;
                        }
                        if (fluid.getFluid()
                            .equals(mFermium)) {
                            doFermium = true;
                        }
                    }
                }

                chances = getOutputChances(recipe, doNeptunium ? circuit : -1);

                // Handle Fluid Mode. Add fluid that item can be turned into to fluidModeItems.
                // null if Fluid Mode is disabled or item cannot be turned into fluid.
                fluidModeItems = new FluidStack[recipe.mOutputs.length];
                if (mFluidMode) {
                    for (int i = 0; i < recipe.mOutputs.length; i++) {
                        ItemStack item = recipe.getOutput(i);
                        if (item == null) continue;
                        ItemData data = getAssociation(item);
                        Materials mat = data == null ? null : data.mMaterial.mMaterial;
                        if (mat != null) {
                            if (mat.mStandardMoltenFluid != null) {
                                fluidModeItems[i] = mat.getMolten(1 * INGOTS);
                            } else if (mat.mFluid != null) {
                                fluidModeItems[i] = mat.getFluid(1_000);
                            }
                        }
                    }
                }

                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @NotNull
            @Override
            public ParallelHelper createParallelHelper(@Nonnull GTRecipe recipe) {
                return super.createParallelHelper(recipe).setCustomItemOutputCalculation(parallel -> {
                    ArrayList<ItemStack> items = new ArrayList<>();

                    for (int i = 0; i < recipe.mOutputs.length; i++) {
                        ItemStack item = recipe.getOutput(i);
                        if (item == null || fluidModeItems[i] != null) continue;
                        ItemStack itemToAdd = item.copy();
                        long outputMultiplier = calculateIntegralChancedOutputMultiplier(chances[i], parallel);
                        long itemAmount = item.stackSize * outputMultiplier;
                        addItemsLong(items, itemToAdd, itemAmount);
                    }

                    return items.toArray(new ItemStack[0]);
                })
                    .setCustomFluidOutputCalculation(parallel -> {
                        ArrayList<FluidStack> fluids = new ArrayList<>();

                        if (mFluidMode) {
                            for (int i = 0; i < recipe.mOutputs.length; i++) {
                                FluidStack fluid = fluidModeItems[i];
                                if (fluid == null) continue;
                                FluidStack fluidToAdd = fluid.copy();
                                long outputMultiplier = calculateIntegralChancedOutputMultiplier(chances[i], parallel);
                                int itemAmount = recipe.mOutputs[i].stackSize;
                                long fluidAmount = fluidToAdd.amount * outputMultiplier * itemAmount;
                                addFluidsLong(fluids, fluidToAdd, fluidAmount);
                            }
                        }

                        for (int i = 0; i < recipe.mFluidOutputs.length; i++) {
                            FluidStack fluid = recipe.getFluidOutput(i);
                            if (fluid == null) continue;
                            FluidStack fluidToAdd = fluid.copy();
                            long outputMultiplier = calculateIntegralChancedOutputMultiplier(
                                chances[i + recipe.mOutputs.length],
                                parallel);
                            long fluidAmount = fluidToAdd.amount * outputMultiplier;
                            addFluidsLong(fluids, fluidToAdd, fluidAmount);
                        }

                        return fluids.toArray(new FluidStack[0]);
                    });
            }

            private int findProgrammedCircuitNumber() {
                if (isInputSeparationEnabled()) {
                    for (ItemStack stack : inputItems) {
                        if (GTUtility.isAnyIntegratedCircuit(stack)) {
                            return stack.getItemDamage() - 1;
                        }
                    }
                    return -1;
                } else {
                    for (ItemStack stack : inputItems) {
                        if (GTUtility.isAnyIntegratedCircuit(stack)) {
                            return stack.getItemDamage() - 1;
                        }
                    }
                    final ItemStack controllerStack = getControllerSlot();
                    return GTUtility.isAnyIntegratedCircuit(controllerStack) ? controllerStack.getItemDamage() - 1 : -1;
                }
            }
        };
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        logic.setAvailableVoltage(getAverageInputVoltage());
        logic.setAvailableAmperage(getMaxInputAmps());
        logic.setUnlimitedTierSkips();
    }

    private byte runningTick = 0;

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (!super.onRunningTick(aStack)) {
            return false;
        }

        if (runningTick % 20 == 0) {
            int amount = (int) (getFocusingTier() * PLASMA_PER_FOCUS_TIER
                * Math.sqrt(Math.min(mMaxParallel, processingLogic.getCurrentParallels())));

            if (doNeptunium || doFermium) {
                startRecipeProcessing();
                List<FluidStack> fluids = getStoredFluids();
                for (FluidStack fluid : fluids) {
                    if (fluid == null) continue;
                    if (doNeptunium && fluid.getFluid() == mNeptunium) {
                        FluidStack neptuniumToConsume = new FluidStack(mNeptunium, amount);

                        if (!this.depleteInput(neptuniumToConsume)) {
                            this.depleteInput(fluid);
                            doNeptunium = false;
                            mOutputItems = null;
                            mOutputFluids = null;
                            mProgresstime = mMaxProgresstime;
                        }
                    }
                    if (doFermium && fluid.getFluid() == mFermium) {
                        FluidStack fermiumToConsume = new FluidStack(mFermium, amount);

                        if (!this.depleteInput(fermiumToConsume)) {
                            this.depleteInput(fluid);
                            doFermium = false;
                            mOutputItems = null;
                            mOutputFluids = null;
                            mProgresstime = mMaxProgresstime;
                        }
                    }
                }
                endRecipeProcessing();
            }

            runningTick = 1;
        } else {
            runningTick++;
        }

        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide()) {
            // TODO: Look for proper fix
            // Updates every 30 sec
            if (mUpdate <= -550) mUpdate = 50;
        }
    }

    public static int getBaseOutputChance(GTRecipe tRecipe) {
        int aOutputsAmount = tRecipe.mOutputs.length + tRecipe.mFluidOutputs.length;
        return 10000 / aOutputsAmount;
    }

    private int[] getOutputChances(GTRecipe tRecipe, int aChanceIncreased) {
        int difference = getFocusingTier() - tRecipe.mSpecialValue;
        int aOutputsAmount = tRecipe.mOutputs.length + tRecipe.mFluidOutputs.length;
        int aChancePerOutput = 10000 / aOutputsAmount;
        int[] tChances = new int[aOutputsAmount];
        Arrays.fill(tChances, aChancePerOutput);

        switch (difference) {
            case 0 -> {
                for (int i = 0; i < tChances.length; i++) {
                    if (doNeptunium) {
                        if (i == aChanceIncreased) {
                            tChances[i] += aChancePerOutput / 2 * (aOutputsAmount - 1);
                        } else {
                            tChances[i] /= 2;
                        }
                    }

                    if (doFermium) {
                        tChances[i] += (10000 - tChances[i]) / 4;
                    }
                }
            }
            case 1 -> {
                for (int i = 0; i < tChances.length; i++) {
                    if (doNeptunium) {
                        if (i == aChanceIncreased) {
                            tChances[i] += aChancePerOutput * 3 / 4 * (aOutputsAmount - 1);
                        } else {
                            tChances[i] /= 4;
                        }
                    }

                    if (doFermium) {
                        tChances[i] += (10000 - tChances[i]) / 3;
                    }
                }
            }
            case 2, 3 -> {
                for (int i = 0; i < tChances.length; i++) {
                    if (doNeptunium) {
                        if (i == aChanceIncreased) {
                            tChances[i] = 10000;
                        } else {
                            tChances[i] = 0;
                        }
                    }

                    if (doFermium) {
                        tChances[i] += (10000 - tChances[i]) / 2;
                    }
                }
            }
        }
        return tChances;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (aPlayer.isSneaking()) {
            renderDisabled = !renderDisabled;
            getBaseMetaTileEntity().issueTileUpdate();
            GTUtility.sendChatTrans(aPlayer, "GT5U.machines.animations." + (renderDisabled ? "disabled" : "enabled"));
            return;
        }
        mFluidMode = !mFluidMode;
        GTUtility.sendChatTrans(aPlayer, "miscutils.machines.QFTFluidMode", mFluidMode);
    }

    public boolean addCatalystHousingToMachineList(IGregTechTileEntity tileEntity, int baseCasingIndex) {
        if (tileEntity == null) return false;
        IMetaTileEntity metaTileEntity = tileEntity.getMetaTileEntity();
        if (metaTileEntity instanceof MTEHatchBulkCatalystHousing catalystHousing) {
            addIfSmartInput(catalystHousing);
            catalystHousing.updateTexture(baseCasingIndex);
            this.catalystHousings.add(catalystHousing);
            return true;
        }
        return false;
    }

    private enum SpecialHatchElement implements IHatchElement<MTEQuantumForceTransformer> {

        CatalystHousing("GT5U.MBTT.BulkCatalystHousing", MTEQuantumForceTransformer::addCatalystHousingToMachineList,
            MTEHatchBulkCatalystHousing.class) {

            @Override
            public long count(MTEQuantumForceTransformer gtMetaTileEntityQFT) {
                return gtMetaTileEntityQFT.catalystHousings.size();
            }
        };

        private final String name;
        private final List<Class<? extends IMetaTileEntity>> mteClasses;
        private final IGTHatchAdder<MTEQuantumForceTransformer> adder;

        @SafeVarargs
        SpecialHatchElement(String name, IGTHatchAdder<MTEQuantumForceTransformer> adder,
            Class<? extends IMetaTileEntity>... mteClasses) {
            this.name = name;
            this.mteClasses = Collections.unmodifiableList(Arrays.asList(mteClasses));
            this.adder = adder;
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return mteClasses;
        }

        @Override
        public IGTHatchAdder<? super MTEQuantumForceTransformer> adder() {
            return adder;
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

    public Block getCasingBlock1() {
        return ModBlocks.blockCasings5Misc;
    }

    public byte getCasingMeta1() {
        return 15;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setBoolean("mFluidMode", mFluidMode);
        aNBT.setBoolean("renderDisabled", renderDisabled);
        aNBT.setBoolean("doFermium", doFermium);
        aNBT.setBoolean("doNeptunium", doNeptunium);
        aNBT.setInteger("mMaxParallel", mMaxParallel);
        super.saveNBTData(aNBT);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        if (!aNBT.hasKey(INPUT_SEPARATION_NBT_KEY)) {
            inputSeparation = aNBT.getBoolean("mSeparateInputBusses");
        }
        if (!aNBT.hasKey(BATCH_MODE_NBT_KEY)) {
            batchMode = aNBT.getBoolean("mBatchMode");
        }
        mFluidMode = aNBT.getBoolean("mFluidMode");
        renderDisabled = aNBT.getBoolean("renderDisabled");
        doFermium = aNBT.getBoolean("doFermium");
        doNeptunium = aNBT.getBoolean("doNeptunium");
        mMaxParallel = aNBT.getInteger("mMaxParallel");
    }

    @Override
    public void writeToStream(ByteBuf buffer) {
        super.writeToStream(buffer);
        buffer.writeBoolean(renderDisabled);
    }

    @Override
    public void readFromStream(ByteBuf buffer) {
        super.readFromStream(buffer);
        renderDisabled = buffer.readBoolean();
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCAQFT,
            TexturesGtBlock.oMCAQFTGlow,
            TexturesGtBlock.oMCAQFTActive,
            TexturesGtBlock.oMCAQFTActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(getCasingTextureId());
    }

    private static List<ForceFieldStrip> buildForceFieldMesh() {
        List<ForceFieldStrip> strips = new ArrayList<>();
        double[] cuts = new double[2 + 2 * (STRUCTURE_SHAPE.length + 1)];
        double[] curveX = new double[FORCE_FIELD_CURVE_SEGMENTS + 1];
        double[] curveZ = new double[FORCE_FIELD_CURVE_SEGMENTS + 1];
        double[] distances = new double[FORCE_FIELD_CURVE_SEGMENTS + 1];

        for (int panel = 0; panel < FORCE_FIELD_PANEL_COUNT; panel++) {
            double[] start = FORCE_FIELD_PANEL_DIRECTIONS[panel];
            double[] end = FORCE_FIELD_PANEL_DIRECTIONS[(panel + 1) % FORCE_FIELD_PANEL_COUNT];
            double startAngle = Math.atan2(start[1], start[0]);
            double endAngle = Math.atan2(end[1], end[0]);
            if (endAngle <= startAngle) endAngle += 2.0 * Math.PI;
            double sweep = endAngle - startAngle;

            curveX[0] = FORCE_FIELD_RADIUS * start[0] / Math.hypot(start[0], start[1]);
            curveZ[0] = FORCE_FIELD_RADIUS * start[1] / Math.hypot(start[0], start[1]);
            distances[0] = 0.0;
            for (int segment = 1; segment <= FORCE_FIELD_CURVE_SEGMENTS; segment++) {
                double angle = startAngle + sweep * segment / FORCE_FIELD_CURVE_SEGMENTS;
                curveX[segment] = FORCE_FIELD_RADIUS * Math.cos(angle);
                curveZ[segment] = FORCE_FIELD_RADIUS * Math.sin(angle);
                if (segment == FORCE_FIELD_CURVE_SEGMENTS) {
                    double endLength = Math.hypot(end[0], end[1]);
                    curveX[segment] = FORCE_FIELD_RADIUS * end[0] / endLength;
                    curveZ[segment] = FORCE_FIELD_RADIUS * end[1] / endLength;
                }
                distances[segment] = distances[segment - 1]
                    + Math.hypot(curveX[segment] - curveX[segment - 1], curveZ[segment] - curveZ[segment - 1]);
            }
            double length = distances[FORCE_FIELD_CURVE_SEGMENTS];
            // Alternate whole panels, not tiles within a panel. Both sides of each
            // corner sample the same texture edge, including the closing corner.
            double startU = (panel & 1) == 0 ? 1.0 : 0.0;
            double endU = 1.0 - startU;
            for (int segment = 1; segment <= FORCE_FIELD_CURVE_SEGMENTS; segment++) {
                double ax = curveX[segment - 1];
                double az = curveZ[segment - 1];
                double dx = curveX[segment] - ax;
                double dz = curveZ[segment] - az;
                double u0 = startU + (endU - startU) * distances[segment - 1] / length;
                double u1 = startU + (endU - startU) * distances[segment] / length;
                addForceFieldSegment(strips, cuts, ax, az, dx, dz, u0, u1);
            }
        }
        return List.copyOf(strips);
    }

    private static void addForceFieldSegment(List<ForceFieldStrip> strips, double[] cuts, double ax, double az,
        double dx, double dz, double u0, double u1) {
        int count = 0;
        cuts[count++] = 0.0;
        cuts[count++] = 1.0;
        // Split at block boundaries to omit the sections inside the pillars.
        for (int cell = -8; cell <= 7; cell++) {
            double boundary = cell + 0.5;
            if (dx != 0.0) {
                double t = (boundary - ax) / dx;
                if (t > 0.0 && t < 1.0) cuts[count++] = t;
            }
            if (dz != 0.0) {
                double t = (boundary - az) / dz;
                if (t > 0.0 && t < 1.0) cuts[count++] = t;
            }
        }
        Arrays.sort(cuts, 0, count);
        for (int cut = 1; cut < count; cut++) {
            double t0 = cuts[cut - 1];
            double t1 = cuts[cut];
            if (t1 - t0 < 1.0e-9) continue;
            double mid = (t0 + t1) * 0.5;
            int blockX = (int) Math.floor(ax + dx * mid + 0.5);
            int blockZ = (int) Math.floor(az + dz * mid + 0.5);
            // All three lower structure rows have the same perimeter supports.
            // Only omit the portions concealed by those supports, not the roof.
            if (isForceFieldSupport(blockX, blockZ)) continue;

            double leftU = u0 + (u1 - u0) * t0;
            double rightU = u0 + (u1 - u0) * t1;
            strips.add(new ForceFieldStrip(ax + dx * t0, az + dz * t0, ax + dx * t1, az + dz * t1, leftU, rightU));
        }
    }

    private record ForceFieldStrip(double ax, double az, double bx, double bz, double leftU, double rightU) {}

    private static final class ForceFieldMesh {

        private static final List<ForceFieldStrip> STRIPS = buildForceFieldMesh();
        private static final double[][] BOUNDS = getForceFieldBounds(STRIPS);
    }

    private static double[][] getForceFieldBounds(List<ForceFieldStrip> strips) {
        double[] min = { Double.POSITIVE_INFINITY, FORCE_FIELD_TOP_B, Double.POSITIVE_INFINITY };
        double[] max = { Double.NEGATIVE_INFINITY, FORCE_FIELD_BOTTOM_B, Double.NEGATIVE_INFINITY };
        for (ForceFieldStrip strip : strips) {
            min[0] = Math.min(min[0], Math.min(strip.ax(), strip.bx()));
            min[2] = Math.min(min[2], Math.min(strip.az(), strip.bz()));
            max[0] = Math.max(max[0], Math.max(strip.ax(), strip.bx()));
            max[2] = Math.max(max[2], Math.max(strip.az(), strip.bz()));
        }
        return new double[][] { min, max };
    }

    @SideOnly(Side.CLIENT)
    private static double[][] getForceFieldSectionBounds(ExtendedFacing facing, double[] origin) {
        double[] min = { Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY };
        double[] max = { Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY };
        double[] local = new double[3];
        double[] world = new double[3];
        for (int corner = 0; corner < 8; corner++) {
            for (int axis = 0; axis < 3; axis++) {
                local[axis] = ForceFieldMesh.BOUNDS[(corner >> axis) & 1][axis];
            }
            facing.getWorldOffset(local, world);
            for (int axis = 0; axis < 3; axis++) {
                double coordinate = origin[axis] + world[axis];
                min[axis] = Math.min(min[axis], coordinate);
                max[axis] = Math.max(max[axis], coordinate);
            }
        }
        return new double[][] { min, max };
    }

    private record ForceFieldFit(double[] origin, double[] lowerScale, double[] upperScale) {

        private void apply(double[] vertex) {
            for (int axis = 0; axis < 3; axis++) {
                double coordinate = vertex[axis] + origin[axis];
                double fitted = coordinate;
                if (coordinate < 0.0 && lowerScale[axis] != 1.0) {
                    fitted = coordinate * lowerScale[axis];
                } else if (coordinate > FORCE_FIELD_SECTION_SIZE && upperScale[axis] != 1.0) {
                    fitted = FORCE_FIELD_SECTION_SIZE + (coordinate - FORCE_FIELD_SECTION_SIZE) * upperScale[axis];
                }
                vertex[axis] += fitted - coordinate;
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private static ForceFieldFit getForceFieldFit(ExtendedFacing facing, double[] origin) {
        double[][] bounds = getForceFieldSectionBounds(facing, origin);
        double[] lowerScale = new double[3];
        double[] upperScale = new double[3];
        boolean needsFit = false;
        for (int axis = 0; axis < 3; axis++) {
            double min = bounds[0][axis];
            double max = bounds[1][axis];
            lowerScale[axis] = min < FORCE_FIELD_VERTEX_MIN ? FORCE_FIELD_VERTEX_MIN / min : 1.0;
            upperScale[axis] = max > FORCE_FIELD_VERTEX_MAX
                ? (FORCE_FIELD_VERTEX_MAX - FORCE_FIELD_SECTION_SIZE) / (max - FORCE_FIELD_SECTION_SIZE)
                : 1.0;
            needsFit |= lowerScale[axis] != 1.0 || upperScale[axis] != 1.0;
        }
        return needsFit ? new ForceFieldFit(origin, lowerScale, upperScale) : null;
    }

    @SideOnly(Side.CLIENT)
    private void renderForceField(ISBRWorldContext ctx) {
        Tessellator tes = Tessellator.instance;
        IIcon forceField = Textures.BlockIcons.ForceField.getIcon();
        double minU = forceField.getMinU();
        double maxU = forceField.getMaxU();
        double minV = forceField.getMinV();
        double maxV = forceField.getMaxV();
        double[] local = new double[3];
        double[][] vertices = { new double[3], new double[3], new double[3], new double[3] };
        // Use one height for every panel, below the lowest roof casing.
        // Retain the original vertical UV scale so the texture isnt stretched.
        double fullHeight = FORCE_FIELD_ORIGINAL_BOTTOM_B - FORCE_FIELD_ORIGINAL_TOP_B;
        double topV = maxV - (maxV - minV) * (FORCE_FIELD_TOP_B - FORCE_FIELD_ORIGINAL_TOP_B) / fullHeight;
        double bottomV = maxV - (maxV - minV) * (FORCE_FIELD_BOTTOM_B - FORCE_FIELD_ORIGINAL_TOP_B) / fullHeight;
        double uRange = maxU - minU;
        IGregTechTileEntity base = getBaseMetaTileEntity();
        ExtendedFacing facing = getExtendedFacing();
        ForgeDirection back = facing.getRelativeBackInWorld();
        double offsetX = FORCE_FIELD_BACK_OFFSET * back.offsetX;
        double offsetY = FORCE_FIELD_BACK_OFFSET * back.offsetY;
        double offsetZ = FORCE_FIELD_BACK_OFFSET * back.offsetZ;
        double x = ctx.getX() + offsetX + 0.5;
        double y = ctx.getY() + offsetY + 0.5;
        double z = ctx.getZ() + offsetZ + 0.5;
        int sectionMask = FORCE_FIELD_SECTION_SIZE - 1;
        double[] origin = { (base.getXCoord() & sectionMask) + 0.5 + offsetX,
            (base.getYCoord() & sectionMask) + 0.5 + offsetY, (base.getZCoord() & sectionMask) + 0.5 + offsetZ };
        ForceFieldFit fit = getForceFieldFit(facing, origin);
        tes.setColorOpaque_F(1f, 1f, 1f);
        tes.setBrightness(15728880);
        for (ForceFieldStrip strip : ForceFieldMesh.STRIPS) {
            emitForceFieldQuad(
                tes,
                facing,
                local,
                vertices,
                x,
                y,
                z,
                strip,
                minU + uRange * strip.leftU(),
                minU + uRange * strip.rightU(),
                topV,
                bottomV,
                fit);
        }
    }

    private static boolean isForceFieldSupport(int x, int z) {
        return isForceFieldCasing(x, -2, z) || isForceFieldCasing(x, -1, z) || isForceFieldCasing(x, 0, z);
    }

    private static boolean isForceFieldCasing(int x, int b, int z) {
        int slice = z + 7;
        int row = b + 20;
        int column = x + 7;
        return slice >= 0 && slice < STRUCTURE_SHAPE.length
            && row >= 0
            && row < STRUCTURE_SHAPE[slice].length
            && column >= 0
            && column < STRUCTURE_SHAPE[slice][row].length()
            && STRUCTURE_SHAPE[slice][row].charAt(column) != ' ';
    }

    @SideOnly(Side.CLIENT)
    private static void emitForceFieldQuad(Tessellator tes, ExtendedFacing facing, double[] local, double[][] vertices,
        double x, double y, double z, ForceFieldStrip strip, double leftU, double rightU, double topV, double bottomV,
        ForceFieldFit fit) {
        for (int i = 0; i < 4; i++) {
            local[0] = i < 2 ? strip.ax() : strip.bx();
            local[1] = i == 0 || i == 3 ? FORCE_FIELD_TOP_B : FORCE_FIELD_BOTTOM_B;
            local[2] = i < 2 ? strip.az() : strip.bz();
            facing.getWorldOffset(local, vertices[i]);
            if (fit != null) fit.apply(vertices[i]);
        }
        for (int i = 0; i < 8; i++) {
            int vertex = i < 4 ? i : 7 - i;
            double[] point = vertices[vertex];
            tes.addVertexWithUV(
                point[0] + x,
                point[1] + y,
                point[2] + z,
                vertex < 2 ? leftU : rightU,
                vertex == 0 || vertex == 3 ? topV : bottomV);
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean renderInWorld(ISBRWorldContext ctx) {
        if (getBaseMetaTileEntity().isActive() && !renderDisabled) {
            renderForceField(ctx);
        }
        // Needs to be false to render the controller
        return false;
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
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_QUANTUM_FORCE_TRANSFORMER_LOOP;
    }

}
