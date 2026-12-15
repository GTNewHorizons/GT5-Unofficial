package gregtech.common.tileentities.machines.multi.nanochip.modules;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_MATRIX;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_MATRIX_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_MATRIX_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_MATRIX_GLOW;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTStructureUtility.ofSheetMetal;
import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import goodgenerator.loader.Loaders;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.metadata.NanochipAssemblyMatrixTierKey;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.tooltip.TooltipTier;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tileentities.machines.multi.nanochip.MTENanochipAssemblyModuleBase;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitCalibration;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent;
import gregtech.common.tileentities.machines.multi.nanochip.util.ModuleStructureDefinition;
import gregtech.common.tileentities.machines.multi.nanochip.util.ModuleTypes;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEAssemblyMatrixModule extends MTENanochipAssemblyModuleBase<MTEAssemblyMatrixModule> {

    private static final Knob<Integer> CASING_TIER = Knob.ofInt("gregtech:assembly_matrix_casing_tier", 1, 14)
        .inStructure(
            GTStructureChannels.COMPONENT_ASSEMBLYLINE_CASING,
            tier -> new ItemStack(Loaders.componentAssemblylineCasing, 1, tier - 1));

    protected static final int ASSEMBLY_OFFSET_X = 3;
    protected static final int ASSEMBLY_OFFSET_Y = 4;
    protected static final int ASSEMBLY_OFFSET_Z = 0;
    private static final double EU_DISCOUNT_PER_TIER = 0.95;

    @Override
    public int structureOffsetX() {
        return ASSEMBLY_OFFSET_X;
    }

    @Override
    public int structureOffsetY() {
        return ASSEMBLY_OFFSET_Y;
    }

    @Override
    public int structureOffsetZ() {
        return ASSEMBLY_OFFSET_Z;
    }

    protected static final String[][] ASSEMBLY_STRING = new String[][] { { "       ", "  BFB  ", " DDFDD ", "  BFB  " },
        { "  CFC  ", " D   D ", "DB   BD", " DEEED " }, { " CFFFC ", "B     B", "D     D", "BE   EB" },
        { " FFDFF ", "F  G  F", "F  G  F", "FE G EF" }, { " CFFFC ", "B     B", "D     D", "BE   EB" },
        { "  CFC  ", " D   D ", "DB   BD", " DEEED " }, { "       ", "  BFB  ", " DDFDD ", "  BFB  " } };
    private int machineTier = -1;
    public static final IStructureDefinition<MTEAssemblyMatrixModule> STRUCTURE_DEFINITION = ModuleStructureDefinition
        .<MTEAssemblyMatrixModule>builder()
        .addShape(STRUCTURE_PIECE_MAIN, ASSEMBLY_STRING)
        // CoAL casing
        .addElement(
            'B',
            GTStructureChannels.COMPONENT_ASSEMBLYLINE_CASING.use(
                ofBlocksTiered(
                    (block, meta) -> block == Loaders.componentAssemblylineCasing ? meta + 1 : null,
                    IntStream.range(0, 14)
                        .mapToObj(i -> Pair.of(Loaders.componentAssemblylineCasing, i))
                        .collect(Collectors.toList()),
                    -1,
                    MTEAssemblyMatrixModule::setCasingTier,
                    MTEAssemblyMatrixModule::getCasingTier)))
        // Nanochip Mesh Interface Casing
        .addElement('C', Casings.NanochipMeshInterfaceCasing.asElement())
        // Nanochip Reinforcement Casing
        .addElement('D', Casings.NanochipReinforcementCasing.asElement())
        // Naquadah Alloy Frame Box
        .addElement('E', ofFrame(Materials.NaquadahAlloy))
        // Nanochip Glass
        .addElement('F', Casings.NanochipComplexGlass.asElement())
        .addElement('G', ofSheetMetal(Materials.NaquadahAlloy))

        .build();

    private void setCasingTier(int tier) {
        this.machineTier = tier;
    }

    private int getCasingTier() {
        return this.machineTier;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return createNanochipModuleTextures(
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_ASSEMBLY_MATRIX,
            OVERLAY_FRONT_ASSEMBLY_MATRIX_GLOW,
            OVERLAY_FRONT_ASSEMBLY_MATRIX_ACTIVE,
            OVERLAY_FRONT_ASSEMBLY_MATRIX_ACTIVE_GLOW);
    }

    /**
     * Create new nanochip assembly module
     *
     * @param aID           ID of this module
     * @param aName         Name of this module
     * @param aNameRegional Localized name of this module
     */
    public MTEAssemblyMatrixModule(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    protected MTEAssemblyMatrixModule(String aName) {
        super(aName);
    }

    @Override
    public ModuleTypes getModuleType() {
        return ModuleTypes.AssemblyMatrix;
    }

    @Override
    public IStructureDefinition<MTEAssemblyMatrixModule> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        this.machineTier = -1;
        super.checkMachine(aBaseMetaTileEntity, aStack, errors);
        if (!errors.isEmpty()) return;
        checkHasInputHatch(errors);
    }

    @Override
    public boolean addItemOutputs(ItemStack[] outputItems) {
        for (ItemStack stack : outputItems) {
            CircuitComponent circuitComponent = CircuitComponent.tryGetFromFakeStack(stack);
            if (circuitComponent != null && baseMulti != null) {
                baseMulti.addToHistory(
                    circuitComponent.circuitType,
                    (int) Math.max(1, stack.stackSize * circuitComponent.weight));
            }
        }
        return super.addItemOutputs(outputItems);
    }

    @Override
    public GTRecipe transformRecipe(GTRecipe recipe) {
        final CircuitCalibration.CalibrationThreshold threshold = baseMulti.currentThreshold;
        ItemStack output = recipe.mOutputs[0];
        CircuitComponent cc = CircuitComponent.tryGetFromFakeStack(output);
        if (cc == null || cc.circuitType != CircuitCalibration.PRIMITIVE) return recipe;
        if (threshold == null || threshold.calibrationType != CircuitCalibration.PRIMITIVE) return recipe;

        // 10% chance to set recipe duration to 10 ticks flat
        if (random.nextFloat() <= 0.1) {
            recipe.setDuration(10);
        }

        if (cc == CircuitComponent.PrimedUnattunedCircuitry) return recipe;

        // 5% chance to double circuit output T2 calibration
        // 10% chance instead at T3
        if (threshold != CircuitCalibration.PRIMITIVE.tier1) {
            double chance = 0.05;
            if (threshold == CircuitCalibration.PRIMITIVE.tier3) {
                chance += 0.05;
            }
            if (random.nextFloat() <= chance) {
                recipe.setOutputs(output, output.copy());
            }
        }

        return recipe;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        // spotless:off
        return new MultiblockTooltipBuilder().addMachineType(getModuleType().getMachineModeText())
            .addMarkdown(
                new ResourceLocation("gregtech", "nanochip-assembly-matrix"),
                ImmutableMap.of(
                    "casing", TooltipTier.COMPONENT_ASSEMBLY_LINE_CASING.getValue(),
                    "discount", Math.round((1 - EU_DISCOUNT_PER_TIER) * 100)))
            .beginStructureBlock(7, 7, 7, false)
            .addController(translateToLocal("GT5U.tooltip.nac.interface.structure.module_controller"))
            // Nanochip Reinforcement Casing
            .addCasing("25", translateToLocal("gt.blockcasings12.2.name"), false)
            // Nanochip Complex Glass
            .addCasing("24", translateToLocal("gt.blockglass1.8.name"), false)
            // Component Assembly Line Casing
            .addCasing("20", translateToLocal("componentAssemblyLineCasing.name"), true)
            // Naquadah Alloy Frame Box
            .addCasing("12", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.NaquadahAlloy), false)
            // Nanochip Mesh Interface Casing
            .addCasing("8", translateToLocal("gt.blockcasings12.1.name"), false)
            // Naquadah Alloy Sheetmetal
            .addCasing("3", OrePrefixes.sheetmetal.getLocalizedNameForItem(Materials.NaquadahAlloy), false)
            .addInputHatch("1+", translateToLocal("GT5U.tooltip.nac.interface.structure.module_hatches"), 3)
            .addMiscHatch("0+", TOOLTIP_VCI_LONG, translateToLocal("GT5U.tooltip.nac.interface.structure.module_hatches"), 3)
            .addMiscHatch("0+", TOOLTIP_VCO_LONG, translateToLocal("GT5U.tooltip.nac.interface.structure.module_hatches"), 3)
            .addStructureInfo("")
            .addStructureFooter(translateToLocal("GT5U.tooltip.nac.interface.structure.module_cost"))
            .addStructureFooter(translateToLocal("GT5U.tooltip.nac.interface.structure.module_power"))
            .toolTipFinisher();
        // spotless:on
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEAssemblyMatrixModule(this.mName);
    }

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(CASING_TIER, () -> machineTier);
    }

    @Override
    public int getRecipeTier(GTRecipe recipe) {
        return recipe.getMetadataOrDefault(NanochipAssemblyMatrixTierKey.INSTANCE, 1);
    }

    @Override
    public @NotNull CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
        int recipeTier = recipe.getMetadataOrDefault(NanochipAssemblyMatrixTierKey.INSTANCE, 1);
        int machineTier = getCasingTier();
        if (machineTier >= recipeTier) return CheckRecipeResultRegistry.SUCCESSFUL;
        return CheckRecipeResultRegistry.insufficientMachineTier(recipeTier);
    }

    @Override
    protected float getEUDiscountModifier(KnobValues knobs, GTRecipe recipe) {
        // assumes machine tier is always >= recipe tier as that is done in validateRecipe
        int recipeTier = recipe.getMetadataOrDefault(NanochipAssemblyMatrixTierKey.INSTANCE, 1);
        return (float) Math.pow(EU_DISCOUNT_PER_TIER, knobs.get(CASING_TIER) - recipeTier);
    }

    @Override
    protected boolean supportsXOROutput() {
        return true;
    }

    @Override
    public boolean getDefaultInputSeparationMode() {
        return false;
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setInteger("tier", machineTier);
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        list.add(
            translateToLocal("GT5U.machines.tier") + ": "
                + EnumChatFormatting.WHITE
                + tag.getInteger("tier")
                + EnumChatFormatting.RESET);
    }

    @Override
    public String[] getInfoData() {
        String[] origin = super.getInfoData();
        String[] ret = new String[origin.length + 1];
        System.arraycopy(origin, 0, ret, 0, origin.length);
        ret[origin.length] = translateToLocalFormatted(
            "scanner.info.CASS.tier",
            (machineTier >= 0 ? GTValues.VN[machineTier] : translateToLocal("scanner.info.CASS.tier.none")));
        return ret;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("machineTier", machineTier);
    }

    @Override
    public void loadNBTData(final NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        machineTier = aNBT.getInteger("machineTier");
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.nanochipAssemblyMatrixRecipes;
    }
}
