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
import javax.annotation.Nullable;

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
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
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
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.common.misc.GTStructureChannels;
import gregtech.crossmod.ae2.PatternTargetKey.MaxSpecialValue;
import gtPlusPlus.core.block.ModBlocks;
import gtPlusPlus.core.material.MaterialsElements;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;

@SuppressWarnings("SpellCheckingInspection")
@IMetaTileEntity.SkipGenerateDescription
public class MTEQuantumForceTransformer extends MTEExtendedPowerMultiBlockBase<MTEQuantumForceTransformer>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final Knob<Integer> CATALYST_COUNT = Knob
        .<Integer>ofInt("gregtech:quantum_force_transformer_catalyst_count", 1, Integer.MAX_VALUE)
        .inItem("gt.knob.place.catalyst_housing", count -> null);
    private static final Knob<Integer> CRAFTING_TIER = Knob
        .ofInt("gregtech:quantum_force_transformer_crafting_tier", 1, 4)
        .inStructure(
            GTStructureChannels.QFT_MANIPULATOR,
            tier -> new ItemStack(ModBlocks.blockCasings5Misc, 1, tier + 6));
    private static final Knob<Integer> FOCUSING_TIER = Knob
        .ofInt("gregtech:quantum_force_transformer_focusing_tier", 1, 4)
        .inStructure(
            GTStructureChannels.QFT_SHIELDING,
            tier -> new ItemStack(ModBlocks.blockCasings5Misc, 1, tier + 10));
    /** Counts the item outputs first, then the fluid outputs. 0 is a machine without a programmed circuit. */
    private static final Knob<Integer> FOCUSED_OUTPUT = Knob
        .ofInt("gregtech:quantum_force_transformer_focused_output", 0, 12)
        .inItem("gt.knob.place.input_bus", circuit -> circuit == 0 ? null : GTUtility.getIntegratedCircuit(circuit));
    private static final Knob<Boolean> NEPTUNIUM_PLASMA = Knob
        .ofBoolean("gregtech:quantum_force_transformer_neptunium_plasma")
        .inItem(
            "gt.knob.place.input_hatch",
            isPresent -> isPresent ? GTUtility.getFluidDisplayStack(MTEQuantumForceTransformer.mNeptunium) : null);
    private static final Knob<Boolean> FERMIUM_PLASMA = Knob
        .ofBoolean("gregtech:quantum_force_transformer_fermium_plasma")
        .inItem(
            "gt.knob.place.input_hatch",
            isPresent -> isPresent ? GTUtility.getFluidDisplayStack(MTEQuantumForceTransformer.mFermium) : null);
    private static final Knob<Boolean> FLUID_MODE = Knob.ofBoolean("gregtech:quantum_force_transformer_fluid_mode");
    private int mCasing;
    protected int mCraftingTier = 0;
    protected int mFocusingTier = 0;
    protected int mMaxParallel = 0;
    private int focusedOutput = 0;
    private boolean mFluidMode = false, doFermium = false, doNeptunium = false;
    private boolean renderDisabled = false;
    private static final Fluid mNeptunium = MaterialsElements.getInstance().NEPTUNIUM.getPlasma();
    private static final Fluid mFermium = MaterialsElements.getInstance().FERMIUM.getPlasma();
    private static final String MAIN_PIECE = "main";
    private static final int PLASMA_PER_FOCUS_TIER = 4;
    private final ArrayList<MTEHatchBulkCatalystHousing> catalystHousings = new ArrayList<>();
    // spotless:off
    // y-axis offset by +0.5 to counter the coordinate adjustment when rendering
    private static final double[][] FORCE_FIELD_BASE_COORDINATES = {
        { 3, -3.5, 7 }, { 3, 0.5, 7 },
        { -3, -3.5, 7 }, { -3, 0.5, 7 },
        { -7, -3.5, 3 }, { -7, 0.5, 3 },
        { -7, -3.5, -3 }, { -7, 0.5, -3 },
        { -3, -3.5, -7 }, { -3, 0.5, -7 },
        { 3, -3.5, -7 }, { 3, 0.5, -7 },
        { 7, -3.5, -3 }, { 7, 0.5, -3 },
        { 7, -3.5, 3 }, { 7, 0.5, 3 },
        { 3, -3.5, 7 }, { 3, 0.5, 7 }
    };
    // spotless:on
    private static final IStructureDefinition<MTEQuantumForceTransformer> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEQuantumForceTransformer>builder()
        .addShape(
            MAIN_PIECE,
            new String[][] { // A - 142, B - 234, C - 177, D - 96, E - 224, H - 36, M - 21
                // spotless:off
                { "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "   BBBBABBBB   ", "   BAAAAAAAB   ", "   BABBABBAB   ", "   BA     AB   ", "    A     A    ", "    A     A    ", "    A     A    " },
                { "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "   AAABBBAAA   ", "  BAAAAAAAAAB  ", "  B         B  ", "  A         A  ", "  A         A  ", "               ", "               ", "               " },
                { "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "    AA   AA    ", "  AA       AA  ", " BAA       AAB ", " B           B ", " A           A ", " A           A ", "               ", "               ", "               " },
                { "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "     BAAAB     ", "   AA     AA   ", " AA         AA ", "BAA         AAB", "B             B", "A             A", "A             A", "A             A", "A             A", "A             A" },
                { "      TTT      ", "      EEE      ", "      EEE      ", "      EEE      ", "      DDD      ", "      EEE      ", "      DDD      ", "      EEE      ", "      EEE      ", "      EEE      ", "      DDD      ", "    BAEEEAB    ", "  AA  EEE  AA  ", " A    EEE    A ", "BA    DDD    AB", "B     EEE     B", "B     DDD     B", "      EEE      ", "      EEE      ", "      EEE      ", "      H~H      " },
                { "     TTTTT     ", "     ECCCE     ", "     ECCCE     ", "     ECCCE     ", "     D   D     ", "     ECCCE     ", "     D   D     ", "     ECCCE     ", "     ECCCE     ", "     ECCCE     ", "     D   D     ", "   BAECCCEAB   ", "  A  ECCCE  A  ", " A   ECCCE   A ", "BA   D   D   AB", "B    ECCCE    B", "B    D   D    B", "B    ECCCE    B", "     ECCCE     ", "     ECCCE     ", "     HHHHH     " },
                { "    TTTTTTT    ", "    ECCCCCE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "  BAEC   CEAB  ", " B  EC   CE  B ", "BB  EC   CE  BB", "BA  D     D  AB", "A   EC   CE   A", "A   D     D   A", "A   EC   CE   A", "    EC   CE    ", "    EC   CE    ", "    HHHHHHH    " },
                { "    TTTTTTT    ", "    ECCCCCE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "  AAEC   CEAA  ", " A  EC   CE  A ", "AB  EC   CE  BA", "AA  D     D  AA", "A   EC   CE   A", "A   D     D   A", "    EC   CE    ", "    EC   CE    ", "    EC   CE    ", "    HHHHHHH    " },
                { "    TTTTTTT    ", "    ECCCCCE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    D     D    ", "    EC   CE    ", "    EC   CE    ", "    EC   CE    ", "    D     D    ", "  BAEC   CEAB  ", " B  EC   CE  B ", "BB  EC   CE  BB", "BA  D     D  AB", "A   EC   CE   A", "A   D     D   A", "A   EC   CE   A", "    EC   CE    ", "    EC   CE    ", "    HHHHHHH    " },
                { "     TTTTT     ", "     ECCCE     ", "     ECCCE     ", "     ECCCE     ", "     D   D     ", "     ECCCE     ", "     D   D     ", "     ECCCE     ", "     ECCCE     ", "     ECCCE     ", "     D   D     ", "   BAECCCEAB   ", "  A  ECCCE  A  ", " A   ECCCE   A ", "BA   D   D   AB", "B    ECCCE    B", "B    D   D    B", "B    ECCCE    B", "     ECCCE     ", "     ECCCE     ", "     HHHHH     " },
                { "      TTT      ", "      EEE      ", "      EEE      ", "      EEE      ", "      DDD      ", "      EEE      ", "      DDD      ", "      EEE      ", "      EEE      ", "      EEE      ", "      DDD      ", "    BAEEEAB    ", "  AA  EEE  AA  ", " A    EEE    A ", "BA    DDD    AB", "B     EEE     B", "B     DDD     B", "      EEE      ", "      EEE      ", "      EEE      ", "      HHH      " },
                { "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "     BAAAB     ", "   AA     AA   ", " AA         AA ", "BAA         AAB", "B             B", "A             A", "A             A", "A             A", "A             A", "A             A" },
                { "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "    AA   AA    ", "  AA       AA  ", " BAA       AAB ", " B           B ", " A           A ", " A           A ", "               ", "               ", "               " },
                { "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "   AAABBBAAA   ", "  BAAAAAAAAAB  ", "  B         B  ", "  A         A  ", "  A         A  ", "               ", "               ", "               " },
                { "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "               ", "      BAB      ", "   BBBBABBBB   ", "   BBBAAABBB   ", "   ABBAAABBA   ", "   A BA AB A   ", "      A A      ", "      A A      ", "      A A      " }, })
                // spotless:on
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
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(CATALYST_COUNT, () -> mMaxParallel)
            .add(CRAFTING_TIER, this::getCraftingTier)
            .add(FOCUSING_TIER, this::getFocusingTier)
            .add(FOCUSED_OUTPUT, () -> focusedOutput)
            .add(NEPTUNIUM_PLASMA, () -> doNeptunium)
            .add(FERMIUM_PLASMA, () -> doFermium)
            .add(FLUID_MODE, () -> mFluidMode);
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        return super.createCalculator(knobs).setAmperage(knobs.maxInputAmperage())
            .setUnlimitedTierSkips()
            .setParallel(knobs.get(CATALYST_COUNT));
    }

    @Override
    public CheckRecipeResult validateRecipe(KnobValues knobs, GTRecipe recipe) {
        return recipe.mSpecialValue <= knobs.get(CRAFTING_TIER) ? CheckRecipeResultRegistry.SUCCESSFUL
            : CheckRecipeResultRegistry.insufficientMachineTier(recipe.mSpecialValue);
    }

    @Override
    public GTRecipe adjustRecipe(KnobValues knobs, GTRecipe recipe) {
        final int[] chances = computeOutputChances(knobs, recipe);
        final List<ItemStack> items = new ArrayList<>();
        final List<FluidStack> fluids = new ArrayList<>();
        final IntList itemChances = new IntArrayList();
        final IntList fluidChances = new IntArrayList();

        for (int i = 0; i < recipe.mOutputs.length; i++) {
            final ItemStack item = recipe.getOutput(i);
            if (item == null) continue;
            final FluidStack fluid = knobs.get(FLUID_MODE) ? convertToFluid(item) : null;
            if (fluid == null) {
                items.add(item);
                itemChances.add(chances[i]);
            } else {
                fluids.add(fluid);
                fluidChances.add(chances[i]);
            }
        }
        for (int i = 0; i < recipe.mFluidOutputs.length; i++) {
            final FluidStack fluid = recipe.getFluidOutput(i);
            if (fluid == null) continue;
            fluids.add(fluid);
            fluidChances.add(chances[recipe.mOutputs.length + i]);
        }

        final GTRecipe adjusted = recipe.copy();
        adjusted.mOutputs = items.toArray(new ItemStack[0]);
        adjusted.mOutputChances = itemChances.toIntArray();
        adjusted.mFluidOutputs = fluids.toArray(new FluidStack[0]);
        adjusted.mFluidOutputChances = fluidChances.toIntArray();
        return adjusted;
    }

    private static int[] computeOutputChances(KnobValues knobs, GTRecipe recipe) {
        final int outputCount = recipe.mOutputs.length + recipe.mFluidOutputs.length;
        final int baseChance = getBaseOutputChance(recipe);
        final int[] chances = new int[outputCount];
        Arrays.fill(chances, baseChance);

        final int focusingTier = knobs.get(FOCUSING_TIER);
        final int tiersAboveRecipe = focusingTier - recipe.mSpecialValue;
        if (tiersAboveRecipe < 0 || !canFocus(recipe, focusingTier)) return chances;

        final int focusedOutput = knobs.get(FOCUSED_OUTPUT);
        final boolean hasFocusedOutput = focusedOutput >= 1 && focusedOutput <= outputCount;
        if (knobs.get(NEPTUNIUM_PLASMA) && hasFocusedOutput) {
            Arrays.fill(chances, switch (tiersAboveRecipe) {
                case 0 -> baseChance / 2;
                case 1 -> baseChance / 4;
                default -> 0;
            });
            chances[focusedOutput - 1] = switch (tiersAboveRecipe) {
                case 0 -> baseChance + baseChance / 2 * (outputCount - 1);
                case 1 -> baseChance + baseChance * 3 / 4 * (outputCount - 1);
                default -> 10000;
            };
        }

        if (knobs.get(FERMIUM_PLASMA)) {
            final int divisor = Math.max(4 - tiersAboveRecipe, 2);
            Arrays.setAll(chances, i -> chances[i] + (10000 - chances[i]) / divisor);
        }
        return chances;
    }

    private static boolean canFocus(GTRecipe recipe, int focusingTier) {
        return recipe.getMetadataOrDefault(GTRecipeConstants.QFT_FOCUS_TIER, 1) <= focusingTier;
    }

    @Nullable
    private static FluidStack convertToFluid(ItemStack item) {
        final ItemData data = getAssociation(item);
        final Materials material = data == null ? null : data.mMaterial.mMaterial;
        if (material == null) return null;

        if (material.mStandardMoltenFluid != null) return material.getMolten(item.stackSize * INGOTS);
        return material.mFluid == null ? null : material.getFluid(item.stackSize * 1_000L);
    }

    // `powerPanelMaxParallel` doesn't apply to the parallel of the catalyst
    @Override
    protected int getPowerPanelParallelLimit() {
        return Integer.MAX_VALUE;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            private GTRecipe foundRecipe;

            @NotNull
            @Override
            protected GTRecipe adjustRecipeForInputs(@NotNull GTRecipe recipe) {
                foundRecipe = recipe;
                final int circuit = findProgrammedCircuitNumber();
                final int outputCount = recipe.mOutputs.length + recipe.mFluidOutputs.length;
                focusedOutput = circuit <= outputCount ? circuit : 0;

                // `onRunningTick()` consumes the plasmas with an effect on the recipe
                final boolean canFocus = canFocus(recipe, getFocusingTier());
                doNeptunium = canFocus && focusedOutput > 0 && hasInputFluid(mNeptunium);
                doFermium = canFocus && hasInputFluid(mFermium);
                return MTEQuantumForceTransformer.this.adjustRecipe(readInputKnobs(), recipe);
            }

            private boolean hasInputFluid(Fluid plasma) {
                for (FluidStack fluid : inputFluids) {
                    if (fluid.getFluid() == plasma) return true;
                }
                return false;
            }

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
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
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @NotNull
            @Override
            protected KnobValues readInputKnobs() {
                return knobs.with(CATALYST_COUNT, mMaxParallel)
                    .with(FOCUSED_OUTPUT, focusedOutput)
                    .with(NEPTUNIUM_PLASMA, doNeptunium)
                    .with(FERMIUM_PLASMA, doFermium);
            }

            @NotNull
            @Override
            public ParallelHelper createParallelHelper(@Nonnull GTRecipe recipe) {
                // void protection reserves space for the full amount of each output of the found recipe
                return super.createParallelHelper(foundRecipe).setCustomItemOutputCalculation(parallel -> {
                    final var items = new ArrayList<ItemStack>();
                    for (int i = 0; i < recipe.mOutputs.length; i++) {
                        final ItemStack item = recipe.mOutputs[i];
                        final int chance = recipe.getOutputChance(i);
                        final long rolls = calculateIntegralChancedOutputMultiplier(chance, parallel);
                        addItemsLong(items, item.copy(), item.stackSize * rolls);
                    }
                    return items.toArray(new ItemStack[0]);
                })
                    .setCustomFluidOutputCalculation(parallel -> {
                        final var fluids = new ArrayList<FluidStack>();
                        for (int i = 0; i < recipe.mFluidOutputs.length; i++) {
                            final FluidStack fluid = recipe.mFluidOutputs[i];
                            final int chance = recipe.getFluidOutputChance(i);
                            final long rolls = calculateIntegralChancedOutputMultiplier(chance, parallel);
                            addFluidsLong(fluids, fluid.copy(), fluid.amount * rolls);
                        }
                        return fluids.toArray(new FluidStack[0]);
                    });
            }

            private int findProgrammedCircuitNumber() {
                for (ItemStack stack : inputItems) {
                    if (GTUtility.isAnyIntegratedCircuit(stack)) return stack.getItemDamage();
                }
                if (isInputSeparationEnabled()) return 0;

                final ItemStack controllerStack = getControllerSlot();
                return GTUtility.isAnyIntegratedCircuit(controllerStack) ? controllerStack.getItemDamage() : 0;
            }
        };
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

    @SideOnly(Side.CLIENT)
    private void renderForceField(double x, double y, double z, double minU, double maxU, double minV, double maxV) {
        // spotless:off
        Tessellator tes = Tessellator.instance;
        // Convert base coords to world offset -> position transform -> push to tessellator
        double [][] forceFieldCoordinates = new double [FORCE_FIELD_BASE_COORDINATES.length][];
        for (int i = 0; i < FORCE_FIELD_BASE_COORDINATES.length; i++) {
            double [] transformed = new double[3];
            getExtendedFacing().getWorldOffset(FORCE_FIELD_BASE_COORDINATES[i], transformed);
            transformed[0] += x;
            transformed[1] += y;
            transformed[2] += z;
            forceFieldCoordinates[i] = transformed;
        }
        for (int cur = 0; cur < forceFieldCoordinates.length - 3; cur += 2) {
            double [] cur_bot = forceFieldCoordinates[cur];
            double [] cur_top = forceFieldCoordinates[cur+1];
            double [] nex_bot = forceFieldCoordinates[cur+2];
            double [] nex_top = forceFieldCoordinates[cur+3];
            tes.addVertexWithUV(cur_bot[0], cur_bot[1], cur_bot[2], maxU, maxV);
            tes.addVertexWithUV(cur_top[0], cur_top[1], cur_top[2], maxU, minV);
            tes.addVertexWithUV(nex_top[0], nex_top[1], nex_top[2], minU, minV);
            tes.addVertexWithUV(nex_bot[0], nex_bot[1], nex_bot[2], minU, maxV);
            tes.addVertexWithUV(nex_bot[0], nex_bot[1], nex_bot[2], minU, maxV);
            tes.addVertexWithUV(nex_top[0], nex_top[1], nex_top[2], minU, minV);
            tes.addVertexWithUV(cur_top[0], cur_top[1], cur_top[2], maxU, minV);
            tes.addVertexWithUV(cur_bot[0], cur_bot[1], cur_bot[2], maxU, maxV);
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean renderInWorld(ISBRWorldContext ctx) {
        Tessellator tes = Tessellator.instance;
        IIcon forceField = Textures.BlockIcons.ForceField.getIcon();
        if (getBaseMetaTileEntity().isActive() && !renderDisabled) {
            double minU = forceField.getMinU();
            double maxU = forceField.getMaxU();
            double minV = forceField.getMinV();
            double maxV = forceField.getMaxV();
            double xBaseOffset = 3 * getExtendedFacing().getRelativeBackInWorld().offsetX;
            double yBaseOffset = 3 * getExtendedFacing().getRelativeBackInWorld().offsetY;
            double zBaseOffset = 3 * getExtendedFacing().getRelativeBackInWorld().offsetZ;
            tes.setColorOpaque_F(1f, 1f, 1f);
            tes.setBrightness(15728880);
            //Center O:  0,  0         1 ------- 8
            //Corner 1:  7, -2        /           \
            //Corner 2:  3, -6     2 /             \ 7
            //Corner 3: -2, -6      |               |
            //Corner 4: -6, -2      |       O       |
            //Corner 5: -6,  3      |               |
            //Corner 6: -2,  7     3 \             / 6
            //Corner 7:  3,  7        \           /
            //Corner 8:  7,  3         4 ------- 5
            renderForceField(ctx.getX() + xBaseOffset + 0.5, ctx.getY() + yBaseOffset + 0.5, ctx.getZ() + zBaseOffset + 0.5, minU, maxU, minV, maxV);
        }
        // Needs to be false to render the controller
        return false;
        //spotless:on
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
