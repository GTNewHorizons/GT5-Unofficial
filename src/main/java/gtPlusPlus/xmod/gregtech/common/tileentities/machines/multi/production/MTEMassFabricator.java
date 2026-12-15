package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production;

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
import java.util.stream.Stream;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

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

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TierEU;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.MachineMode;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTEMassFabricator extends MTEExtendedPowerMultiBlockBase<MTEMassFabricator>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final MachineMode MASS_FAB = new MachineMode(
        RecipeMaps.multiblockMassFabricatorRecipes,
        "GT5U.GTPP_MULTI_MASS_FABRICATOR.mode.0",
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_MASS_FABRICATING);
    private static final MachineMode SCRAP = new MachineMode(
        RecipeMaps.recyclerRecipes,
        "GT5U.GTPP_MULTI_MASS_FABRICATOR.mode.1",
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_RECYCLING);
    private static final List<MachineMode> MODES = List.of(MASS_FAB, SCRAP);
    private static final int SCRAP_PARALLELS = 64;
    private static final int SCRAP_DURATION_TICKS = 40;
    private static final int SCRAP_BASE_CHANCE = 1250;
    private static final int UU_PARALLELS_PER_TIER = 8;
    // Chance out of 10000, so 1000 is 10%
    private static final int SCRAP_CHANCE_PER_TIER = 1000;

    private int casingAmount;
    // spotless:off
    private static final String[][] structure = {
        { "CCCCC", "CCCCC", "CCCCC", "CCCCC", "CCCCC" },
        { "CGGGC", "G---G", "G---G", "G---G", "CGGGC" },
        { "CGGGC", "G---G", "G---G", "G---G", "CGGGC" },
        { "CC~CC", "CHHHC", "CHHHC", "CHHHC", "CCCCC" }, };
    // spotless:on
    private static IStructureDefinition<MTEMassFabricator> STRUCTURE_DEFINITION = null;
    private static final String STRUCTURE_PIECE_MAIN = "main";

    public MTEMassFabricator(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEMassFabricator(final String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTEMassFabricator(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.mass_fabricator"))
            .addMarkdown(
                new ResourceLocation("gregtech", "mass-fabricator"),
                ImmutableMap.of(
                    "scrap_parallels",
                    SCRAP_PARALLELS,
                    "uu_parallels",
                    UU_PARALLELS_PER_TIER,
                    "scrap_chance",
                    SCRAP_CHANCE_PER_TIER / 100))
            .addStaticSpeedInfo(1f)
            .addStaticEuEffInfo(0.8f)
            .addPerfectOCInfo()
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(5, 4, 5, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("35-44", Casings.MatterFabricatorCasing.getLocalizedName(), false)
            .addCasing("24", Casings.ContainmentCasing.getLocalizedName(), false)
            .addCasing("9", Casings.MatterGenerationCoil.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_fabricator_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_fabricator_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_fabricator_casing"), 1)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_fabricator_casing"), 1)
            .addInputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_fabricator_casing"), 1)
            .addOutputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_fabricator_casing"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .toolTipFinisher();
        return tt;
    }

    @Override
    public IStructureDefinition<MTEMassFabricator> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEMassFabricator>builder()
                .addShape(STRUCTURE_PIECE_MAIN, transpose(structure))
                .addElement(
                    'C',
                    buildHatchAdder(MTEMassFabricator.class)
                        .atLeast(InputBus, OutputBus, InputHatch, OutputHatch, Maintenance, Energy, Muffler)
                        .casingIndex(Casings.MatterFabricatorCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.MatterFabricatorCasing.asElement())))
                .addElement('G', Casings.ContainmentCasing.asElement())
                .addElement('H', Casings.MatterGenerationCoil.asElement())
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 2, 3, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 2, 3, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 2, 3, 0, errors)) return;
        checkCasingMin(errors, casingAmount, 35);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);

        if (getCurrentMachineMode() == SCRAP) {
            checkHasOutputBus(errors);
        } else {
            checkHasOutputHatch(errors);
        }
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            TexturesGtBlock.Overlay_MatterFab,
            TexturesGtBlock.Overlay_MatterFab_Glow,
            TexturesGtBlock.Overlay_MatterFab_Active,
            TexturesGtBlock.Overlay_MatterFab_Active_Glow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.MatterFabricatorCasing.getCasingTexture();
    }

    @Nonnull
    @Override
    public List<MachineMode> getMachineModes() {
        return MODES;
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        final int uuParallel = UU_PARALLELS_PER_TIER * Math.max(1, GTUtility.getTier(knobs.maxInputVoltage()));
        return super.createCalculator(knobs).setEUtDiscount(0.8D)
            .enablePerfectOC()
            .setParallel(knobs.mode() == SCRAP ? SCRAP_PARALLELS : uuParallel);
    }

    @Override
    public GTRecipe adjustRecipe(KnobValues knobs, GTRecipe recipe) {
        if (knobs.mode() != SCRAP || recipe.mOutputs.length == 0) return recipe;

        final int chance = SCRAP_BASE_CHANCE + GTUtility.getTier(knobs.maxInputVoltage()) * SCRAP_CHANCE_PER_TIER;
        final GTRecipe adjusted = recipe.copy();
        final ItemStack scrap = adjusted.mOutputs[0];
        adjusted.mOutputs = new ItemStack[] { scrap, scrap };
        adjusted.mOutputChances = new int[] { Math.min(chance, 10000), Math.max(chance - 10000, 0) };

        // the recipes of `recyclerRecipes` have the duration and the EU/t of the single-block recycler
        adjusted.mDuration = SCRAP_DURATION_TICKS;
        adjusted.mEUt = (int) TierEU.RECIPE_LV;
        return adjusted;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                if (getCurrentMachineMode() == SCRAP) {
                    if (recipe.mOutputs == null) {
                        return SimpleCheckRecipeResult.ofSuccess("no_scrap");
                    }
                }
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @Nonnull
            @Override
            protected Stream<GTRecipe> findRecipeMatches(@Nullable RecipeMap<?> map) {
                if (getCurrentMachineMode() != SCRAP) {
                    return super.findRecipeMatches(map);
                }
                if (inputItems == null) {
                    return Stream.empty();
                }
                for (ItemStack item : inputItems) {
                    if (item == null || item.stackSize == 0) continue;
                    ItemStack aPotentialOutput = GTModHandler.getRecyclerOutput(GTUtility.copyAmount(1, item), 0);
                    GTRecipe recipe = new GTRecipe(
                        new ItemStack[] { GTUtility.copyAmount(1, item) },
                        aPotentialOutput == null ? null : new ItemStack[] { aPotentialOutput },
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        SCRAP_DURATION_TICKS,
                        (int) TierEU.RECIPE_LV,
                        0);
                    return Stream.of(recipe);
                }
                return Stream.empty();
            }
        };
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiMassFabricator;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        setMachineMode(nextMachineMode());
        GTUtility
            .sendChatTrans(aPlayer, "GT5U.MULTI_MACHINE_CHANGE", new ChatComponentTranslation(getMachineModeKey()));
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setString("mode", getMachineModeName());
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
