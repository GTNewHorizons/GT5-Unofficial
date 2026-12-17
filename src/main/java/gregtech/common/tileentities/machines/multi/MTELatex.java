package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.Mods.UniversalSingularities;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_LATEX;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_LATEX_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_LATEX_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_LATEX_GLOW;
import static gregtech.api.util.GTModHandler.getModItem;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.List;
import java.util.stream.Stream;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.GTStructureChannels;

@IMetaTileEntity.SkipGenerateDescription
public class MTELatex extends MTEExtendedPowerMultiBlockBase<MTELatex>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final float RUBBER_DISCOUNT_PER_TIER = 6.25f;
    private static final float SINGULARITY_RUBBER_DISCOUNT = 25f;
    private static final int SINGULARITY_PARALLELS_MULTIPLIER = 2;

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int CASING_INDEX = 176;
    private static final IStructureDefinition<MTELatex> STRUCTURE_DEFINITION = StructureDefinition.<MTELatex>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            // spotless:off
            new String[][]{{
                " CCC ",
                "     ",
                "     ",
                "     ",
                "     ",
                "     ",
                "     ",
                " C~C "
            },{
                "CCCCC",
                " DDD ",
                " AAA ",
                " AAA ",
                " AAA ",
                " AAA ",
                " DDD ",
                "CCCCC"
            },{
                "CCCCC",
                " DBD ",
                " ABA ",
                " ABA ",
                " ABA ",
                " ABA ",
                " DBD ",
                "CCCCC"
            },{
                "CCCCC",
                " DDD ",
                " AAA ",
                " AAA ",
                " AAA ",
                " AAA ",
                " DDD ",
                "CCCCC"
            },{
                " CCC ",
                "     ",
                "     ",
                "     ",
                "     ",
                "     ",
                "     ",
                " CCC "
            }} )
        //spotless:on
        .addElement('A', chainAllGlasses())
        .addElement(
            'B',
            GTStructureChannels.ITEM_PIPE_CASING.use(
                ofBlocksTiered(
                    MTELatex::getItemPipeTierFromMeta,
                    ImmutableList.of(
                        Pair.of(GregTechAPI.sBlockCasings11, 0),
                        Pair.of(GregTechAPI.sBlockCasings11, 1),
                        Pair.of(GregTechAPI.sBlockCasings11, 2),
                        Pair.of(GregTechAPI.sBlockCasings11, 3),
                        Pair.of(GregTechAPI.sBlockCasings11, 4),
                        Pair.of(GregTechAPI.sBlockCasings11, 5),
                        Pair.of(GregTechAPI.sBlockCasings11, 6),
                        Pair.of(GregTechAPI.sBlockCasings11, 7)),
                    -1,
                    MTELatex::setItemPipeTier,
                    MTELatex::getItemPipeTier)))
        .addElement(
            'C',
            buildHatchAdder(MTELatex.class)
                .atLeast(InputBus, InputHatch, OutputBus, Maintenance, Energy.or(ExoticEnergy))
                .casingIndex(CASING_INDEX)
                .hint(1)
                .buildAndChain(onElementPass(MTELatex::onCasingAdded, ofBlock(GregTechAPI.sBlockCasings8, 0))))
        .addElement('D', ofFrame(Materials.PolyvinylChloride))
        .build();

    private int itemPipeTier = -1;
    private static final FluidStack[] valid_rubbers = { Materials.Rubber.getMolten(1L),
        Materials.RubberSilicone.getMolten(1L), Materials.StyreneButadieneRubber.getMolten(1L) };
    private static ItemStack SINGULARITY;

    private static final int PARALLEL_PER_TIER = 8;
    private static final Knob<Boolean> RUBBER_SINGULARITY = Knob.ofBoolean("gregtech:latex_rubber_singularity")
        .inItem("gt.knob.place.controller", isPresent -> isPresent ? getSingularity() : null);

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(Knobs.ITEM_PIPE_CASING, this::getItemPipeTier)
            .add(RUBBER_SINGULARITY, this::hasSingularity);
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        final int singularityMultiplier = knobs.get(RUBBER_SINGULARITY) ? SINGULARITY_PARALLELS_MULTIPLIER : 1;
        final int voltageTier = GTUtility.getTier(knobs.maxInputVoltage());
        return super.createCalculator(knobs).setDurationModifier(1.0D / 2.0D)
            .setEUtDiscount(0.85D)
            .setParallel(PARALLEL_PER_TIER * singularityMultiplier * voltageTier);
    }

    @Override
    public GTRecipe adjustRecipe(KnobValues knobs, GTRecipe recipe) {
        final GTRecipe adjusted = recipe.copy();
        for (FluidStack input : adjusted.mFluidInputs) {
            for (FluidStack rubber : valid_rubbers) {
                if (!input.isFluidEqual(rubber)) continue;
                input.amount = (int) Math.round(input.amount * computeRubberMultiplier(knobs));
                return adjusted;
            }
        }
        return adjusted;
    }

    private static double computeRubberMultiplier(KnobValues knobs) {
        final double pipeDiscount = RUBBER_DISCOUNT_PER_TIER * knobs.get(Knobs.ITEM_PIPE_CASING);
        final double singularityDiscount = knobs.get(RUBBER_SINGULARITY) ? SINGULARITY_RUBBER_DISCOUNT : 0;
        return 1 - (pipeDiscount + singularityDiscount) / 100;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Nonnull
            protected Stream<GTRecipe> findRecipeMatches(@Nullable RecipeMap<?> map) {
                if (map == null) {
                    return Stream.empty();
                }
                return map.findRecipeQuery()
                    .caching(recipeCaching)
                    .items(inputItems)
                    .fluids(fluidsAfterAdjustments(inputFluids))
                    .specialSlot(specialSlotItem)
                    .cachedRecipe(lastRecipe)
                    .findAll();
            }

            private FluidStack[] fluidsAfterAdjustments(FluidStack[] inputFluids) {
                final double rubberMultiplier = computeRubberMultiplier(knobs);
                FluidStack[] copy = new FluidStack[inputFluids.length];

                for (int i = 0; i < inputFluids.length; i++) {
                    if (inputFluids[i] == null) continue;
                    copy[i] = inputFluids[i].copy();
                    copy[i].amount = (int) (Math.ceil((copy[i].amount + 0.5D) / rubberMultiplier) - 1D);
                }

                return copy;
            }
        };
    }

    @Nullable
    private static Integer getItemPipeTierFromMeta(Block block, Integer metaID) {
        if (block != GregTechAPI.sBlockCasings11) return null;
        if (metaID < 0 || metaID > 7) return null;
        return metaID + 1;
    }

    private void setItemPipeTier(int tier) {
        itemPipeTier = tier;
    }

    private int getItemPipeTier() {
        return itemPipeTier;
    }

    private boolean hasSingularity() {
        final ItemStack controllerStack = getControllerSlot();
        return controllerStack != null && controllerStack.isItemEqual(getSingularity());
    }

    private static ItemStack getSingularity() {
        if (!UniversalSingularities.isModLoaded()) return ItemList.Tool_DataStick.get(1);
        if (SINGULARITY == null) {
            SINGULARITY = getModItem(UniversalSingularities.ID, "universal.rubber.singularity", 1L, 5);
        }
        return SINGULARITY;
    }

    public MTELatex(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTELatex(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTELatex> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTELatex(this.mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_MULTI_LATEX,
            OVERLAY_FRONT_MULTI_LATEX_GLOW,
            OVERLAY_FRONT_MULTI_LATEX_ACTIVE,
            OVERLAY_FRONT_MULTI_LATEX_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons
            .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings8, 0));
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.cable_coater"))
            .addInfo(
                EnumChatFormatting.DARK_GRAY + ""
                    + EnumChatFormatting.ITALIC
                    + StatCollector.translateToLocal("gt.mbtt.flavor.latex"))
            .addBulkMachineInfo(8, 2F, 0.85F)
            .addMarkdown(
                new ResourceLocation("gregtech", "latex"),
                ImmutableMap.<String, Object>builder()
                    .put("rubber_discount", RUBBER_DISCOUNT_PER_TIER)
                    .put("singularity_parallels", SINGULARITY_PARALLELS_MULTIPLIER)
                    .put("singularity_discount", SINGULARITY_RUBBER_DISCOUNT)
                    .build())
            .beginStructureBlock(5, 8, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("14-36", Casings.ChemicallyInertMachineCasing.getLocalizedName(), false)
            .addCasing("32", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("16", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.PolyvinylChloride), false)
            .addCasing("6", StatCollector.translateToLocal("GT5U.MBTT.Tiers.ItemPipe"), true)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .addSubChannel(GTStructureChannels.ITEM_PIPE_CASING)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 2, 7, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 2, 7, 0, elementBudget, env, false, true);
    }

    private int mCasingAmount;

    private void onCasingAdded() {
        mCasingAmount++;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        itemPipeTier = -1;
        mCasingAmount = 0;
        clearHatches();
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 2, 7, 0, errors)) return;
        checkHasAnyEnergy(errors);
        checkHasMaintenanceHatch(errors);
        checkHasInputBus(errors);
        checkHasInputHatch(errors);
        checkHasOutputBus(errors);
        if (!mExoticEnergyHatches.isEmpty() && !hasSingularity()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.latex_singularity"));
        }
        checkCasingMin(errors, mCasingAmount, 14);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.cableRecipes;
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
    public boolean supportsInputSeparation() {
        return true;
    }

}
