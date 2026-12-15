package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static gregtech.api.GregTechAPI.sBlockCasings4;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_SOLAR_FACTORY_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_SOLAR_FACTORY_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_SOLAR_FACTORY_INACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_SOLAR_FACTORY_INACTIVE_GLOW;
import static gregtech.api.structure.error.StructureErrorRegistry.UNKNOWN_TIER;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.copyAmount;
import static gregtech.api.util.GTUtility.copyAmountUnsafe;
import static net.minecraft.util.EnumChatFormatting.GREEN;

import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import goodgenerator.loader.Loaders;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.GregTechTileClientEvents;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.recipe.metadata.SolarFactoryRecipeDataKey;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.api.util.recipe.SolarFactoryRecipeData;
import gregtech.common.misc.GTStructureChannels;

@IMetaTileEntity.SkipGenerateDescription
public class MTESolarFactory extends MTEExtendedPowerMultiBlockBase<MTESolarFactory>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final int T2_MIN_DIRECT_TIER = VoltageIndex.LV;
    private static final int T2_MAX_DIRECT_TIER = VoltageIndex.LuV;
    private static final int T3_MIN_DIRECT_TIER = VoltageIndex.ZPM;
    private static final int T3_MAX_DIRECT_TIER = VoltageIndex.UV;
    private static final double LOW_OUTPUT_MULT = 0.25D;
    private static final double HIGH_OUTPUT_MULT = 0.5D;
    private static final int MAX_OUTPUT_MULT = 2;

    private static final int CASING_T1_INDEX = 49;
    private static final int CASING_T2_INDEX = 48;
    private static final int CASING_T3_INDEX = 183;
    int mTier;
    int casingAmount;
    int casingTier;
    boolean hasEnoughCasings;

    /** 0 without a wafer. */
    private int waferTier = 1;

    // Left side represents the wafers to look for, right side represents their tier.
    public static ImmutableList<Pair<ItemStack, Integer>> validWafers = ImmutableList.of(
        Pair.of(ItemList.Circuit_Silicon_Wafer.get(1), 1),
        Pair.of(ItemList.Circuit_Silicon_Wafer2.get(1), 2),
        Pair.of(ItemList.Circuit_Silicon_Wafer3.get(1), 3),
        Pair.of(ItemList.Circuit_Silicon_Wafer4.get(1), 4),
        Pair.of(ItemList.Circuit_Silicon_Wafer5.get(1), 5),
        Pair.of(ItemList.Circuit_Silicon_Wafer6.get(1), 6),
        Pair.of(ItemList.Circuit_Silicon_Wafer7.get(1), 7));

    public MTESolarFactory(String aName) {
        super(aName);
    }

    public MTESolarFactory(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTESolarFactory(mName);
    }

    private static final String STRUCTURE_TIER_1 = "t1";
    private static final String STRUCTURE_TIER_2 = "t2";
    private static final String STRUCTURE_TIER_3 = "t3";
    private static final IStructureDefinition<MTESolarFactory> STRUCTURE_DEFINITION = StructureDefinition
        .<MTESolarFactory>builder()
        .addShape(
            STRUCTURE_TIER_1,
            transpose(
                new String[][] { { "EAAAE", "AAAAA", "AAAAA", "AAAAA", "EAAAE" },
                    { "E   E", " GGG ", " G G ", " GGG ", "E   E" }, { "E   E", " GGG ", " G G ", " GGG ", "E   E" },
                    { "E   E", " GGG ", " G G ", " GGG ", "E   E" }, { "EA~AE", "AAAAA", "AAAAA", "AAAAA", "EAAAE" } }))
        .addShape(
            STRUCTURE_TIER_2,
            transpose(
                new String[][] {
                    { " F     F ", "FFF   FFF", " FFF FFF ", "  FBBBF  ", "  FBBBF  ", " FFFFFFF ", "FFF   FFF",
                        " F     F " },
                    { "BBB   BBB", "BBB   BBB", "BB     BB", "   BBB   ", "   BBB   ", "BB     BB", "BBB   BBB",
                        "BBB   BBB" },
                    { "BF     FB", "FBGGGGGBF", " GGGGGGG ", " GGGGGGG ", " GGGGGGG ", " GGGGGGG ", "FBGGGGGBF",
                        "BF     FB" },
                    { "BF     FB", "FBGGGGGBF", " G     G ", " G     G ", " G     G ", " G     G ", "FBGGGGGBF",
                        "BF     FB" },
                    { "BF     FB", "FBGGGGGBF", " G     G ", " G     G ", " G     G ", " G     G ", "FBGGGGGBF",
                        "BF     FB" },
                    { "BBBB~BBBB", "BBFFFFFBB", "BFPPPPPFB", "BFPPPPPFB", "BFPPPPPFB", "BFPPPPPFB", "BBFFFFFBB",
                        "BBBBBBBBB" } }))
        .addShape(
            STRUCTURE_TIER_3,
            transpose(
                new String[][] {
                    { "   CCC   ", "  CCPCC  ", " CCPPPCC ", "CCPPPPPCC", " CCPPPCC ", "  CCPCC  ", "   CCC   " },
                    { "   GGG   ", "  C   C  ", " G     G ", "C       C", " G     G ", "  C   C  ", "   GGG   " },
                    { "   CCC   ", "  CCCCC  ", " CCCCCCC ", "CCCCHCCCC", " CCCCCCC ", "  CCCCC  ", "   CCC   " },
                    { "         ", "  FGGGF  ", "  G   G  ", "F G H G F", "  G   G  ", "  FGGGF  ", "         " },
                    { "         ", "  FGGGF  ", "  G   G  ", "F G H G F", "  G   G  ", "  FGGGF  ", "         " },
                    { "         ", "  FGGGF  ", "  G   G  ", "F G H G F", "  G   G  ", "  FGGGF  ", "         " },
                    { "         ", "  FGGGF  ", "  G   G  ", "F G H G F", "  G   G  ", "  FGGGF  ", "         " },
                    { "   CCC   ", "  CCCCC  ", " CCCCCCC ", "CCCCHCCCC", " CCCCCCC ", "  CCCCC  ", "   CCC   " },
                    { "   G~G   ", "  C   C  ", " G     G ", "C       C", " G     G ", "  C   C  ", "   GGG   " },
                    { "   CCC   ", "  CCPCC  ", " CCPPPCC ", "CCPPPPPCC", " CCPPPCC ", "  CCPCC  ", "   CCC   " } }))
        // Clean stainless steel
        .addElement(
            'A',
            buildHatchAdder(MTESolarFactory.class).atLeast(InputHatch, InputBus, OutputBus, Maintenance, Energy)
                .casingIndex(CASING_T1_INDEX)
                .hint(1)
                .buildAndChain(onElementPass(MTESolarFactory::onCasingAdded, ofBlock(sBlockCasings4, 1))))
        // Tungstensteel
        .addElement(
            'B',
            buildHatchAdder(MTESolarFactory.class)
                .atLeast(InputHatch, InputBus, OutputBus, Maintenance, Energy, MultiAmpEnergy)
                .casingIndex(CASING_T2_INDEX)
                .hint(1)
                .buildAndChain(onElementPass(MTESolarFactory::onCasingAdded, ofBlock(sBlockCasings4, 0))))
        // Advanced iridium
        .addElement(
            'C',
            buildHatchAdder(MTESolarFactory.class)
                .atLeast(InputHatch, InputBus, OutputBus, Maintenance, Energy, MultiAmpEnergy, ExoticEnergy)
                .casingIndex(CASING_T3_INDEX)
                .hint(1)
                .buildAndChain(onElementPass(MTESolarFactory::onCasingAdded, ofBlock(GregTechAPI.sBlockCasings8, 7))))
        .addElement('E', ofFrame(Materials.DamascusSteel))
        .addElement('F', ofFrame(Materials.Tungsten))
        // G for Glass ^-^
        .addElement('G', chainAllGlasses())
        // Black plutonium item pipe
        .addElement('H', ofBlock(GregTechAPI.sBlockCasings11, 7))
        // P for Precise Electronic Unit Casing ^-^
        .addElement(
            'P',
            GTStructureChannels.PRASS_UNIT_CASING.use(
                ofBlocksTiered(
                    (block, meta) -> block == Loaders.preciseUnitCasing ? meta : null,
                    ImmutableList.of(
                        Pair.of(Loaders.preciseUnitCasing, 0),
                        Pair.of(Loaders.preciseUnitCasing, 1),
                        Pair.of(Loaders.preciseUnitCasing, 2),
                        Pair.of(Loaders.preciseUnitCasing, 3)),
                    -3,
                    MTESolarFactory::setCasingTier,
                    MTESolarFactory::getCasingTier)))
        .build();

    public int getCasingTier() {
        return casingTier;
    }

    public void setCasingTier(int i) {
        casingTier = i;
    }

    private void onCasingAdded() {
        casingAmount++;
    }

    @Override
    public IStructureDefinition<MTESolarFactory> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        casingTier = aNBT.getInteger("casingTier");
        mTier = aNBT.getInteger("multiTier");
        super.loadNBTData(aNBT);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setInteger("casingTier", casingTier);
        aNBT.setInteger("multiTier", mTier);
        super.saveNBTData(aNBT);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        hasEnoughCasings = false;
        casingTier = -3;
        mTier = 0;
        if (checkPiece(STRUCTURE_TIER_1, 2, 4, 0, null)) {
            mTier = 1;
            checkCasingMin(errors, casingAmount, 15);
        } else if (checkPiece(STRUCTURE_TIER_2, 4, 5, 0, null)) {
            mTier = 2;
            checkCasingMin(errors, casingAmount, 35);
            if (casingTier < -1) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.solar_factory_precise"));
            }
        } else if (checkPiece(STRUCTURE_TIER_3, 4, 8, 0, null)) {
            mTier = 3;
            checkCasingMin(errors, casingAmount, 50);
            if (casingTier < -1) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.solar_factory_precise"));
            }
        } else {
            errors.add(UNKNOWN_TIER);
            return;
        }
        getBaseMetaTileEntity().sendBlockEvent(GregTechTileClientEvents.CHANGE_CUSTOM_DATA, getUpdateData());
        checkHasAnyEnergy(errors);
        checkHasMaintenanceHatch(errors);
        checkHasInputBus(errors);
        checkHasInputHatch(errors);
        checkHasOutputBus(errors);
    }

    @Override
    public void construct(ItemStack holoStack, boolean hintsOnly) {
        if (holoStack.stackSize == 1) {
            buildPiece(STRUCTURE_TIER_1, holoStack, hintsOnly, 2, 4, 0);
        }
        if (holoStack.stackSize == 2) {
            buildPiece(STRUCTURE_TIER_2, holoStack, hintsOnly, 4, 5, 0);
        }
        if (holoStack.stackSize >= 3) {
            buildPiece(STRUCTURE_TIER_3, holoStack, hintsOnly, 4, 8, 0);
        }
    }

    @Override
    public int survivalConstruct(ItemStack holoStack, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        if (holoStack.stackSize == 1) {
            return survivalBuildPiece(STRUCTURE_TIER_1, holoStack, 2, 4, 0, elementBudget, env, false, true);
        }
        if (holoStack.stackSize == 2) {
            return survivalBuildPiece(STRUCTURE_TIER_2, holoStack, 4, 5, 0, elementBudget, env, false, true);
        }
        if (holoStack.stackSize >= 3) {
            return survivalBuildPiece(STRUCTURE_TIER_3, holoStack, 4, 8, 0, elementBudget, env, false, true);
        }
        return 0;
    }

    private static final Knob<Integer> FACTORY_TIER = Knob.ofInt("gregtech:solar_factory_tier", 1, 3);
    private static final Knob<Integer> CASING_TIER = Knob.ofInt("gregtech:solar_factory_casing_tier", 0, 3)
        .inStructure(GTStructureChannels.PRASS_UNIT_CASING, tier -> new ItemStack(Loaders.preciseUnitCasing, 1, tier));
    private static final Knob<Integer> WAFER_TIER = Knob.ofInt("gregtech:solar_factory_wafer_tier", 1, 7)
        .inItem(
            "gt.knob.place.input_bus",
            tier -> validWafers.get(tier - 1)
                .getLeft());

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(FACTORY_TIER, () -> mTier)
            .add(CASING_TIER, () -> casingTier)
            .add(WAFER_TIER, () -> waferTier);
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        return super.createCalculator(knobs)
            .setParallel(getMaxParallel(knobs.get(FACTORY_TIER), knobs.get(CASING_TIER)));
    }

    @Override
    public GTRecipe adjustRecipe(KnobValues knobs, GTRecipe recipe) {
        final SolarFactoryRecipeData data = recipe.getMetadata(SolarFactoryRecipeDataKey.INSTANCE);
        final int waferTier = knobs.get(WAFER_TIER);
        if (data == null || data.minimumWaferTier == 0 || waferTier == 0) return recipe;

        final ItemStack wafer = validWafers.get(waferTier - 1)
            .getLeft();
        final GTRecipe adjusted = recipe.copy();
        adjusted.mInputs = ArrayUtils.add(adjusted.mInputs, copyAmount(data.minimumWaferCount, wafer));

        final int factoryTier = knobs.get(FACTORY_TIER);
        if (factoryTier >= 2) {
            final double multiplierPerTier = factoryTier >= 3 ? HIGH_OUTPUT_MULT : LOW_OUTPUT_MULT;
            final double multiplier = 1 + multiplierPerTier * (waferTier - data.minimumWaferTier);
            adjusted.mOutputChances = new int[] { (int) (10000 * Math.min(multiplier, MAX_OUTPUT_MULT)) };
        }
        return adjusted;
    }

    // `powerPanelMaxParallel` doesn't apply to the solar factory
    @Override
    protected int getPowerPanelParallelLimit() {
        return Integer.MAX_VALUE;
    }

    @Override
    @Nonnull
    public CheckRecipeResult validateRecipe(KnobValues knobs, GTRecipe recipe) {
        final SolarFactoryRecipeData data = recipe.getMetadata(SolarFactoryRecipeDataKey.INSTANCE);
        if (data == null || data.minimumWaferTier == 0) return CheckRecipeResultRegistry.SUCCESSFUL;

        if (knobs.get(FACTORY_TIER) < data.tierRequired) {
            return CheckRecipeResultRegistry.insufficientMachineTier(data.tierRequired);
        }
        final int waferTier = knobs.get(WAFER_TIER);
        if (waferTier == 0) return SimpleCheckRecipeResult.ofFailure("no_wafer");
        if (waferTier < data.minimumWaferTier) return SimpleCheckRecipeResult.ofFailure("low_wafer_tier");
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            private ItemStack foundWafers;

            @Nonnull
            @Override
            protected GTRecipe adjustRecipeForInputs(@Nonnull GTRecipe recipe) {
                foundWafers = null;
                waferTier = 0;
                for (ItemStack input : inputItems) {
                    for (Pair<ItemStack, Integer> wafer : validWafers) {
                        if (!input.isItemEqual(wafer.getLeft())) continue;
                        foundWafers = input;
                        waferTier = wafer.getRight();
                    }
                }
                return MTESolarFactory.this.adjustRecipe(readInputKnobs(), recipe);
            }

            @Nonnull
            @Override
            protected KnobValues readInputKnobs() {
                return knobs.with(WAFER_TIER, waferTier);
            }

            @NotNull
            @Override
            public CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                final SolarFactoryRecipeData data = recipe.getMetadata(SolarFactoryRecipeDataKey.INSTANCE);
                if (data == null || data.minimumWaferTier == 0) return CheckRecipeResultRegistry.SUCCESSFUL;

                return data.minimumWaferCount <= foundWafers.stackSize ? CheckRecipeResultRegistry.SUCCESSFUL
                    : SimpleCheckRecipeResult.ofFailure("not_enough_wafer");
            }

            @NotNull
            @Override
            protected ParallelHelper createParallelHelper(@Nonnull GTRecipe recipe) {
                final int chance = recipe.getOutputChance(0);
                if (chance <= 10000) return super.createParallelHelper(recipe);

                // void protection doesn't reserve space for the bonus of the wafer
                final GTRecipe recipeWithoutBonus = recipe.copyShallow();
                recipeWithoutBonus.mOutputChances = null;
                return super.createParallelHelper(recipeWithoutBonus).setCustomItemOutputCalculation(parallel -> {
                    final ItemStack output = recipe.mOutputs[0];
                    final long amount = (long) output.stackSize * parallel * chance / 10000;
                    return new ItemStack[] { copyAmountUnsafe((int) amount, output) };
                });
            }
        };
    }

    protected int getMaxParallel() {
        return getMaxParallel(mTier, casingTier);
    }

    // 2^(casingTier + 3)
    private static int getMaxParallel(int mTier, int casingTier) {
        if (mTier <= 1) return 1;
        return (int) GTUtility.powInt(2, 1 + (casingTier + 2));
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        // The recipes for this map are added in NewHorizonsCoreMod
        return RecipeMaps.solarFactoryRecipes;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.solar_factory"))
            .addMarkdown(
                new ResourceLocation("gregtech", "solar-factory"),
                ImmutableMap.<String, Object>builder()
                    .put("t2_min_tier", T2_MIN_DIRECT_TIER)
                    .put("t2_max_tier", T2_MAX_DIRECT_TIER)
                    .put("t3_min_tier", T3_MIN_DIRECT_TIER)
                    .put("t3_max_tier", T3_MAX_DIRECT_TIER)
                    .put("mk1_para", getMaxParallel(2, 0))
                    .put("mk2_para", getMaxParallel(2, 1))
                    .put("mk3_para", getMaxParallel(2, 2))
                    .put("mk4_para", getMaxParallel(2, 3))
                    .put("low_output_mult", LOW_OUTPUT_MULT * 100)
                    .put("high_output_mult", HIGH_OUTPUT_MULT * 100)
                    .build())
            .beginStructureBlock(9, 10, 8, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .addMaintenanceHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.One"))
            .addCasing("15-36", Casings.CleanStainlessSteelMachineCasing.getLocalizedName(), false)
            .addCasing("24", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("20", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.DamascusSteel), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Two"))
            .addCasing("35-96", Casings.RobustTungstenSteelMachineCasing.getLocalizedName(), false)
            .addCasing("75", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Tungsten), false)
            .addCasing("74", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("20", StatCollector.translateToLocal("preciseUnitCasing.name"), true)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Three"))
            .addCasing("50-134", Casings.AdvancedIridiumPlatedMachineCasing.getLocalizedName(), false)
            .addCasing("67", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("26", StatCollector.translateToLocal("preciseUnitCasing.name"), true)
            .addCasing("24", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Tungsten), false)
            .addCasing("6", Casings.BlackPlutoniumItemPipeCasing.getLocalizedName(), false)
            .addStructureInfo("")
            .addMasterChannel(StatCollector.translateToLocal("channels.gregtech.master.structuretier"))
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    private int getIndex(int tier) {
        if (tier <= 1) return CASING_T1_INDEX;
        if (tier == 2) return CASING_T2_INDEX;
        return CASING_T3_INDEX;
    }

    @Override
    public byte getUpdateData() {
        return (byte) mTier;
    }

    @Override
    public void receiveClientEvent(byte aEventID, byte aValue) {
        super.receiveClientEvent(aEventID, aValue);
        if (aEventID == GregTechTileClientEvents.CHANGE_CUSTOM_DATA && ((aValue & 0x80) == 0 || aValue == -1)) {
            mTier = aValue;
        }
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_SOLAR_FACTORY_INACTIVE,
            OVERLAY_FRONT_SOLAR_FACTORY_INACTIVE_GLOW,
            OVERLAY_FRONT_SOLAR_FACTORY_ACTIVE,
            OVERLAY_FRONT_SOLAR_FACTORY_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(getIndex(mTier));
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    private String tieredTextLine(String mk1, String mk2, String mk3, String mk4) {
        return GREEN + mk1
            + EnumChatFormatting.GRAY
            + "/"
            + EnumChatFormatting.BLUE
            + mk2
            + EnumChatFormatting.GRAY
            + "/"
            + EnumChatFormatting.LIGHT_PURPLE
            + mk3
            + EnumChatFormatting.GRAY
            + "/"
            + EnumChatFormatting.GOLD
            + mk4
            + EnumChatFormatting.GRAY;
    }
}
