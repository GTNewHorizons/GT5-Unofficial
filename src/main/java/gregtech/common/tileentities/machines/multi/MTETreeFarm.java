package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.MultiAmpEnergy;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.Mods.Forestry;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.validMTEList;
import static gregtech.common.items.IDMetaTool01.BRANCHCUTTER;
import static gregtech.common.items.IDMetaTool01.BUZZSAW_HV;
import static gregtech.common.items.IDMetaTool01.BUZZSAW_LV;
import static gregtech.common.items.IDMetaTool01.BUZZSAW_MV;
import static gregtech.common.items.IDMetaTool01.CHAINSAW_HV;
import static gregtech.common.items.IDMetaTool01.CHAINSAW_LV;
import static gregtech.common.items.IDMetaTool01.CHAINSAW_MV;
import static gregtech.common.items.IDMetaTool01.KNIFE;
import static gregtech.common.items.IDMetaTool01.POCKET_BRANCHCUTTER;
import static gregtech.common.items.IDMetaTool01.POCKET_KNIFE;
import static gregtech.common.items.IDMetaTool01.POCKET_MULTITOOL;
import static gregtech.common.items.IDMetaTool01.POCKET_SAW;
import static gregtech.common.items.IDMetaTool01.POCKET_WIRECUTTER;
import static gregtech.common.items.IDMetaTool01.SAW;
import static gregtech.common.items.IDMetaTool01.WIRECUTTER;
import static gregtech.common.items.IDMetaTool01.WIRECUTTER_HV;
import static gregtech.common.items.IDMetaTool01.WIRECUTTER_LV;
import static gregtech.common.items.IDMetaTool01.WIRECUTTER_MV;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;

import forestry.api.arboriculture.IToolGrafter;
import forestry.api.arboriculture.ITree;
import forestry.api.arboriculture.TreeManager;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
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
import gregtech.api.util.VoidProtectionHelper;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedTool01;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.pollution.PollutionConfig;
import gregtech.common.tileentities.machines.MTEHatchInputBusME;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import gtPlusPlus.xmod.gregtech.loaders.recipe.RecipeLoaderTreeFarm;

@IMetaTileEntity.SkipGenerateDescription
public class MTETreeFarm extends MTEExtendedPowerMultiBlockBase<MTETreeFarm>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final int TICKS_PER_OPERATION = 100;
    private static final int TOOL_DAMAGE_PER_OPERATION = 1;
    private static final int TOOL_CHARGE_PER_OPERATION = 32;

    public static final int TOOL_MULTIPLIER_LOGS_SAW = 1;
    public static final int TOOL_MULTIPLIER_LOGS_BUZZSAW = 2;
    public static final int TOOL_MULTIPLIER_LOGS_CHAINSAW = 4;

    public static final int TOOL_MULTIPLIER_SAPLINGS_BRANCH_CUTTER = 1;
    public static final int TOOL_MULTIPLIER_SAPLINGS_GRAFTER = 4;

    public static final int TOOL_MULTIPLIER_LEAVES_SHEAR = 1;
    public static final int TOOL_MULTIPLIER_LEAVES_WIRE_CUTTER = 2;
    public static final int TOOL_MULTIPLIER_LEAVES_ELECTRIC_WIRE_CUTTER = 4;

    public static final int TOOL_MULTIPLIER_FRUIT_KNIFE = 1;

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_X = 3;
    private static final int OFFSET_Y = 6;
    private static final int OFFSET_Z = 0;
    private int casingAmount;
    private static IStructureDefinition<MTETreeFarm> STRUCTURE_DEFINITION = null;
    private static final String[][] shape = {
        { "       ", "  AAA  ", " ABBBA ", "CABBBAC", "CABBBAC", "CABBBAC", "CCC~CCC" },
        { "  AAA  ", " A   A ", "A     A", "A     A", "A     A", "ADDDDDA", "CCCCCCC" },
        { " ABBBA ", "A     A", "B  F  B", "B     B", "B     B", "BDDDDDB", "CCCCCCC" },
        { " ABBBA ", "A  F  A", "B FGF B", "B  G  B", "B  G  B", "BDDDDDB", "CCCCCCC" },
        { " ABBBA ", "A     A", "B  F  B", "B     B", "B     B", "BDDDDDB", "CCCCCCC" },
        { "  AAA  ", " A   A ", "A     A", "A     A", "A     A", "ADDDDDA", "CCCCCCC" },
        { "       ", "  AAA  ", " ABBBA ", "CABBBAC", "CABBBAC", "CABBBAC", "CCCCCCC" } };

    public MTETreeFarm(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTETreeFarm(final String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTETreeFarm(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.tree_farm"))
            .addMarkdown(
                new ResourceLocation("gregtech", "tree-farm"),
                ImmutableMap.<String, Object>builder()
                    .put("tool_multiplier_logs_saw", TOOL_MULTIPLIER_LOGS_SAW)
                    .put("tool_multiplier_logs_buzzsaw", TOOL_MULTIPLIER_LOGS_BUZZSAW)
                    .put("tool_multiplier_logs_chainsaw", TOOL_MULTIPLIER_LOGS_CHAINSAW)
                    .put("tool_multiplier_saplings_branch_cutter", TOOL_MULTIPLIER_SAPLINGS_BRANCH_CUTTER)
                    .put("tool_multiplier_saplings_grafter", TOOL_MULTIPLIER_SAPLINGS_GRAFTER)
                    .put("tool_multiplier_leaves_shear", TOOL_MULTIPLIER_LEAVES_SHEAR)
                    .put("tool_multiplier_leaves_wire_cutter", TOOL_MULTIPLIER_LEAVES_WIRE_CUTTER)
                    .put("tool_multiplier_leaves_electric_wire_cutter", TOOL_MULTIPLIER_LEAVES_ELECTRIC_WIRE_CUTTER)
                    .put("tool_multiplier_fruit_knife", TOOL_MULTIPLIER_FRUIT_KNIFE)
                    .put("ticks_per_operation", GTUtility.formatTime(TICKS_PER_OPERATION))
                    .build())
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(7, 7, 7, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("60", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Steel), false)
            .addCasing("57", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("45-55", Casings.SterileFarmCasing.getLocalizedName(), false)
            .addCasing("25", StatCollector.translateToLocalFormatted("gt.mbtt.structure.either_block", Blocks.dirt.getLocalizedName(), Blocks.grass.getLocalizedName()), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addOutputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior_center_column"))
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCATreeFarm,
            TexturesGtBlock.oMCATreeFarmGlow,
            TexturesGtBlock.oMCATreeFarmActive,
            TexturesGtBlock.oMCATreeFarmActive);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.SterileFarmCasing.getCasingTexture();
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkCasingMin(errors, casingAmount, 8);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (!aBaseMetaTileEntity.isServerSide() || !mMachine || aTick % 20 != 0) {
            return;
        }

        for (int sliceZ = 0; sliceZ < shape.length; sliceZ++) {
            String[] layers = shape[sliceZ];
            for (int layerY = 0; layerY < layers.length; layerY++) {
                String row = layers[layerY];
                for (int charX = 0; charX < row.length(); charX++) {
                    char marker = row.charAt(charX);
                    if (marker != 'D' && marker != 'F' && marker != 'G') {
                        continue;
                    }

                    int[] abc = new int[] { charX - OFFSET_X, layerY - OFFSET_Y, sliceZ - OFFSET_Z };
                    int[] xyz = new int[] { 0, 0, 0 };
                    getExtendedFacing().getWorldOffset(abc, xyz);

                    int wx = aBaseMetaTileEntity.getXCoord() + xyz[0];
                    int wy = aBaseMetaTileEntity.getYCoord() + xyz[1];
                    int wz = aBaseMetaTileEntity.getZCoord() + xyz[2];

                    World world = aBaseMetaTileEntity.getWorld();

                    switch (marker) {
                        case 'D' -> {
                            if (world.getBlock(wx, wy, wz) == Blocks.dirt) {
                                world.setBlock(wx, wy, wz, Blocks.grass, 0, 3);
                            }
                        }
                        case 'F' -> {
                            if (world.isAirBlock(wx, wy, wz)) {
                                world.setBlock(wx, wy, wz, Blocks.leaves, 0, 3);
                            }
                        }
                        case 'G' -> {
                            if (world.isAirBlock(wx, wy, wz)) {
                                world.setBlock(wx, wy, wz, Blocks.log, 0, 3);
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public boolean addInputBusToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        // Tools from a stocking inout bus cannot be damaged, this would cause an infinite durability exploit.
        // Therefore disallow ME input bus.
        if (aTileEntity == null) return false;
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;
        if (aMetaTileEntity instanceof MTEHatchInputBusME) return false;
        return super.addInputBusToMachineList(aTileEntity, aBaseCasingIndex);
    }

    @Override
    public boolean supportsCraftingMEBuffer() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        // Batch mode would not do anything, processing time is fixed at 100 ticks.
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean isBatchModeEnabled() {
        return false;
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiTreeFarm;
    }

    @Override
    public IStructureDefinition<MTETreeFarm> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTETreeFarm>builder()
                .addShape(STRUCTURE_PIECE_MAIN, shape)
                .addElement('A', ofFrame(Materials.Steel))
                .addElement('B', chainAllGlasses())
                .addElement(
                    'C',
                    buildHatchAdder(MTETreeFarm.class)
                        .atLeast(InputBus, OutputBus, Maintenance, Energy.or(MultiAmpEnergy), Muffler)
                        .casingIndex(Casings.SterileFarmCasing.textureId)
                        .hint(1)
                        .buildAndChain(onElementPass(x -> ++x.casingAmount, Casings.SterileFarmCasing.asElement())))
                .addElement('D', ofChain(ofBlock(Blocks.dirt, 0), ofBlock(Blocks.grass, 0)))
                .addElement('F', ofChain(StructureUtility.isAir(), ofBlock(Blocks.leaves, 0)))
                .addElement('G', ofChain(StructureUtility.isAir(), ofBlock(Blocks.log, 0)))
                .build();
        }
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

    /* Processing logic. */

    @Override
    public boolean isCorrectMachinePart(final ItemStack aStack) {
        if (aStack == null) return false;
        if (isValidSapling(aStack)) return true;
        /*
         * In previous versions, a saw used to go in the controller slot. We do not want an update to stop processing of
         * a machine set up like this. Instead, a sapling is placed in this slot at the start of the next operation.
         */
        return aStack.getItem() instanceof MetaGeneratedTool01;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        // Only for NEI, not used in processing logic.
        return RecipeMaps.treeGrowthSimulatorFakeRecipes;
    }

    /**
     * Valid processing modes (types of output) for the Tree Growth Simulator.
     */
    public enum Mode {

        LOG,
        SAPLING,
        LEAVES,
        FRUIT;

        public static final Mode[] VALUES = values();
    }

    /**
     * Edit this to change relative yields for different modes. For example, logs are output at 5 times the rate of
     * saplings.
     */
    private static final EnumMap<Mode, Integer> modeMultiplier = new EnumMap<>(Mode.class);
    static {
        modeMultiplier.put(Mode.LOG, 5);
        modeMultiplier.put(Mode.SAPLING, 5);
        modeMultiplier.put(Mode.LEAVES, 2);
        modeMultiplier.put(Mode.FRUIT, 1);
    }

    /**
     * Return the output multiplier for a given power tier.
     *
     * @param tier Power tier the machine runs on.
     * @return Factor to multiply all outputs by.
     */
    private static int getTierMultiplier(int tier) {
        /*
         * Where does this formula come from? [12:57 AM] boubou_19: i did. Basically Pandoro measured the output of a
         * WA-ed farming station for each tier of WA, then i computed the Lagrange interpolating polynomial of his
         * dataset, which gave this
         */
        return (2 * (tier * tier)) - (2 * tier) + 5;
    }

    /**
     * Key of this map is the registry name of the sapling, followed by ":", and the sapling's metadata value.
     * <p>
     * The value of the map is a list of products by {@link Mode}. Products for some modes can be null if the tree does
     * not produce anything in that mode (for example, it has no fruit).
     */
    public static final HashMap<String, EnumMap<Mode, ItemStack>> treeProductsMap = new HashMap<>();

    @Override
    public ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Override
            @Nonnull
            public CheckRecipeResult process() {
                if (inputItems == null) {
                    inputItems = GTValues.emptyItemStackArray;
                }
                if (inputFluids == null) {
                    inputFluids = GTValues.emptyFluidStackArray;
                }

                ItemStack sapling = findSapling();
                if (sapling == null) return SimpleCheckRecipeResult.ofFailure("no_sapling");

                EnumMap<Mode, ItemStack> outputPerMode = getOutputsForSapling(sapling);
                if (outputPerMode == null) {
                    // This should usually not be possible, outputs for all valid saplings should be defined.
                    return SimpleCheckRecipeResult.ofFailure("no_output_for_sapling");
                }

                int tier = Math.max(1, GTUtility.getTierExtended(availableVoltage * availableAmperage));
                int tierMultiplier = getTierMultiplier(tier);

                List<ItemStack> outputs = new ArrayList<>();
                final Mode[] MODE_VALUES = Mode.values();
                for (Mode mode : MODE_VALUES) {
                    ItemStack output = outputPerMode.get(mode);
                    if (output == null) continue; // This sapling has no output in this mode.

                    // Find a tool to use in this mode.
                    int toolMultiplier = useToolForMode(mode, false);
                    if (toolMultiplier < 0) continue; // No valid tool for this mode found.

                    // Increase output by the relevant multipliers.
                    ItemStack out = output.copy();
                    out.stackSize *= tierMultiplier * modeMultiplier.get(mode) * toolMultiplier;
                    outputs.add(out);
                }

                if (outputs.isEmpty()) {
                    // No outputs can be produced using the tools we have available.
                    return SimpleCheckRecipeResult.ofFailure("no_tools");
                }

                outputItems = outputs.toArray(new ItemStack[0]);

                VoidProtectionHelper voidProtection = new VoidProtectionHelper().setMachine(machine)
                    .setItemOutputs(outputItems)
                    .build();
                if (voidProtection.isItemFull()) {
                    return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
                }

                duration = TICKS_PER_OPERATION;
                calculatedEut = GTValues.VP[tier];

                for (Mode mode : MODE_VALUES) {
                    if (outputPerMode.get(mode) != null) {
                        useToolForMode(mode, true);
                    }
                }

                return SimpleCheckRecipeResult.ofSuccess("growing_trees");
            }
        };
    }

    /**
     * Attempts to find a tool appropriate for the given mode, and damage/discharge it by one use.
     *
     * @param mode         The mode to use. This specifies which tools are valid.
     * @param shouldDamage if true, then the tool will have reduced durability/charge
     */

    private int useToolForMode(Mode mode, boolean shouldDamage) {
        final ArrayList<ItemStack> inputs = getStoredInputs();
        final int inputsSize = inputs.size();
        for (int i = inputsSize - 1; i >= 0; i--) {
            ItemStack stack = inputs.get(i);

            int toolMultiplier = getToolMultiplier(stack, mode);
            if (toolMultiplier < 0) {
                continue;
            }
            boolean canDamage = shouldDamage
                ? GTModHandler.damageOrDechargeItem(stack, TOOL_DAMAGE_PER_OPERATION, TOOL_CHARGE_PER_OPERATION, null)
                : GTModHandler.damageOrDechargeItem(stack, 0, 0, null);
            if (shouldDamage) {
                if (!canDamage || GTModHandler.isElectricItem(stack)
                    && !GTModHandler.canUseElectricItem(stack, TOOL_CHARGE_PER_OPERATION)) {
                    if (addOutputAtomic(stack)) {
                        depleteInput(stack);
                    }
                }
            }
            if (canDamage) {
                return toolMultiplier;
            }
        }
        return -1;
    }

    /**
     * Calculate output multiplier for a given tool and mode.
     *
     * @param toolStack The tool to use.
     * @param mode      The mode to use.
     * @return Output multiplier for the given tool used in the given mode. If the tool is not appropriate for this
     *         mode, returns -1.
     */
    public static int getToolMultiplier(ItemStack toolStack, Mode mode) {
        Item tool = toolStack.getItem();
        int damage = toolStack.getItemDamage();
        switch (mode) {
            case LOG:
                if (tool instanceof MetaGeneratedTool01) {

                    if (damage == SAW.ID || damage == POCKET_SAW.ID || damage == POCKET_MULTITOOL.ID) {
                        return TOOL_MULTIPLIER_LOGS_SAW;
                    }

                    if (damage == BUZZSAW_LV.ID || damage == BUZZSAW_MV.ID || damage == BUZZSAW_HV.ID) {
                        return TOOL_MULTIPLIER_LOGS_BUZZSAW;
                    }

                    if (damage == CHAINSAW_LV.ID || damage == CHAINSAW_MV.ID || damage == CHAINSAW_HV.ID) {
                        return TOOL_MULTIPLIER_LOGS_CHAINSAW;
                    }
                }
                break;

            case SAPLING:
                if (tool instanceof MetaGeneratedTool01
                    && (damage == BRANCHCUTTER.ID || damage == POCKET_BRANCHCUTTER.ID
                        || damage == POCKET_MULTITOOL.ID)) {
                    return TOOL_MULTIPLIER_SAPLINGS_BRANCH_CUTTER;
                }
                if (Forestry.isModLoaded() && tool instanceof IToolGrafter && tool.isDamageable()) {
                    return TOOL_MULTIPLIER_SAPLINGS_GRAFTER;
                }
                break;

            case LEAVES:
                // Do not allow unbreakable tools. Operation should have a running cost.
                if (tool instanceof ItemShears && tool.isDamageable()) {
                    return TOOL_MULTIPLIER_LEAVES_SHEAR;
                }
                if (tool instanceof MetaGeneratedTool01) {
                    if (damage == POCKET_MULTITOOL.ID) {
                        return TOOL_MULTIPLIER_LEAVES_SHEAR;
                    }
                    if (damage == WIRECUTTER.ID || damage == POCKET_WIRECUTTER.ID) {
                        return TOOL_MULTIPLIER_LEAVES_WIRE_CUTTER;
                    }
                    if (damage == WIRECUTTER_LV.ID || damage == WIRECUTTER_MV.ID || damage == WIRECUTTER_HV.ID) {
                        return TOOL_MULTIPLIER_LEAVES_ELECTRIC_WIRE_CUTTER;
                    }
                }
                break;

            case FRUIT:
                if (tool instanceof MetaGeneratedTool01
                    && (damage == KNIFE.ID || damage == POCKET_KNIFE.ID || damage == POCKET_MULTITOOL.ID)) {
                    return TOOL_MULTIPLIER_FRUIT_KNIFE;
                }
                break;
        }

        // No valid tool was found.
        return -1;
    }

    /* Handling saplings. */

    /**
     * Finds a valid sapling from input buses, and places it into the controller slot.
     *
     * @return The sapling that was found (now in the controller slot).
     */
    private ItemStack findSapling() {
        ItemStack controllerSlot = getControllerSlot();

        if (isValidSapling(controllerSlot)) {
            return controllerSlot;
        }

        if (controllerSlot != null) {
            // Non-sapling item in controller slot. This could be a saw from an older version of the TGS.
            // We first try to swap it with a sapling from an input bus to not interrupt existing setups.
            if (!legacyToolSwap()) {
                // Swap failed, output whatever is blocking the slot.
                if (addOutputAtomic(controllerSlot)) {
                    mInventory[1] = null;
                } else {
                    return null;
                }
            }
        }

        // Here controller slot is empty, find a valid sapling to use.
        for (ItemStack stack : getStoredInputs()) {
            if (isValidSapling(stack)) {
                mInventory[1] = stack.splitStack(1);
                return mInventory[1];
            }
        }

        // No saplings were found.
        return null;
    }

    /**
     * In previous versions, the saw used to be placed in the controller slot and the sapling into an input bus. We do
     * not want to break existing setups like this, so we attempt to swap the two if possible.
     *
     * @return True on success, false otherwise.
     */
    private boolean legacyToolSwap() {
        ItemStack controllerSlot = getControllerSlot();
        if (controllerSlot == null || !(controllerSlot.getItem() instanceof MetaGeneratedTool01)) return false;

        for (MTEHatchInputBus inputBus : validMTEList(mInputBusses)) {
            ItemStack[] inventory = inputBus.getRealInventory();
            for (int slot = 0; slot < inventory.length; ++slot) {
                if (isValidSapling(inventory[slot])) {
                    // Do the swap.
                    mInventory[1] = inventory[slot];
                    inventory[slot] = controllerSlot;
                    inputBus.updateSlots();
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Check if an ItemStack is a sapling that can be farmed.
     *
     * @param stack An ItemStack.
     * @return True if stack is a valid sapling that can be farmed.
     */
    private boolean isValidSapling(ItemStack stack) {
        if (stack == null) return false;
        String registryName = Item.itemRegistry.getNameForObject(stack.getItem());
        return treeProductsMap.containsKey(registryName + ":" + stack.getItemDamage())
            || "Forestry:sapling".equals(registryName);
    }

    /**
     * Get a list of possible outputs for a sapling, for each mode. This is either recovered from
     * {@link #treeProductsMap}, or generated from stats of Forestry saplings.
     *
     * @param sapling A sapling to farm.
     * @return A map of outputs for each mode. Outputs for some modes might be null.
     */
    private static EnumMap<Mode, ItemStack> getOutputsForSapling(ItemStack sapling) {
        String registryName = Item.itemRegistry.getNameForObject(sapling.getItem());
        if (Forestry.isModLoaded() && "Forestry:sapling".equals(registryName)) {
            return getOutputsForForestrySapling(sapling);
        } else {
            return treeProductsMap.get(registryName + ":" + sapling.getItemDamage());
        }
    }

    /**
     * Calculate outputs for Forestry saplings. Default amounts stored in {@link #treeProductsMap} are adjusted based
     * the genetics of the input sapling.
     * <p>
     * Relevant stats:
     * <ul>
     * <li>height, girth: Affects log output.</li>
     * <li>fertility (called Saplings in game): Affects sapling output.</li>
     * <li>yield: Affects fruit output.</li>
     * </ul>
     * See {@link forestry.core.genetics.alleles.EnumAllele} for detailed numeric values for each allele.
     *
     * @param sapling A sapling to farm. Must be a Forestry sapling with a valid genome.
     * @return A map of outputs for each mode. Outputs for some modes might be null.
     */
    private static EnumMap<Mode, ItemStack> getOutputsForForestrySapling(ItemStack sapling) {
        ITree tree = TreeManager.treeRoot.getMember(sapling);
        if (tree == null) return null;

        String speciesUUID = tree.getIdent();

        EnumMap<Mode, ItemStack> defaultMap = treeProductsMap.get("Forestry:sapling:" + speciesUUID);
        if (defaultMap == null) return null;

        // We need to make a new map so that we don't modify the stored amounts of outputs.
        EnumMap<Mode, ItemStack> adjustedMap = new EnumMap<>(Mode.class);

        ItemStack log = defaultMap.get(Mode.LOG);
        if (log != null) {
            double height = Math.max(
                3 * (tree.getGenome()
                    .getHeight() - 1),
                0) + 1;
            double girth = tree.getGenome()
                .getGirth();

            log = log.copy();
            log.stackSize = (int) (log.stackSize * height * girth);
            adjustedMap.put(Mode.LOG, log);
        }

        ItemStack saplingOut = defaultMap.get(Mode.SAPLING);
        if (saplingOut != null) {
            // Lowest = 0.01 ... Average = 0.05 ... Highest = 0.3
            double fertility = tree.getGenome()
                .getFertility() * 10;

            // Return a copy of the *input* sapling, retaining its genetics.
            int stackSize = Math.max(1, (int) (saplingOut.stackSize * fertility));
            saplingOut = sapling.copy();
            saplingOut.stackSize = stackSize;
            adjustedMap.put(Mode.SAPLING, saplingOut);
        }

        ItemStack leaves = defaultMap.get(Mode.LEAVES);
        if (leaves != null) {
            adjustedMap.put(Mode.LEAVES, leaves.copy());
        }

        ItemStack fruit = defaultMap.get(Mode.FRUIT);
        if (fruit != null) {
            // Lowest = 0.025 ... Average = 0.2 ... Highest = 0.4
            double yield = tree.getGenome()
                .getYield() * 10;

            fruit = fruit.copy();
            fruit.stackSize = Math.max(1, (int) (fruit.stackSize * yield));
            adjustedMap.put(Mode.FRUIT, fruit);
        }

        return adjustedMap;
    }

    /* Recipe registration. */

    /**
     * Registers outputs for a sapling. This method assumes that output in mode SAPLING is the same as the input
     * sapling. Output amount is further modified by mode, machine tier, and tool used. Recipes are added in
     * {@link RecipeLoaderTreeFarm}.
     *
     * @param sapling The input sapling to farm, and also the output in mode SAPLING.
     * @param log     ItemStack to output in mode LOG.
     * @param leaves  ItemStack to output in mode LEAVES.
     * @param fruit   ItemStack to output in mode FRUIT.
     */
    public static void registerTreeProducts(ItemStack sapling, ItemStack log, ItemStack leaves, ItemStack fruit) {
        registerTreeProducts(sapling, log, sapling, leaves, fruit);
    }

    /**
     * Registers outputs for a sapling. Output amount is further modified by mode, machine tier, and tool used. Recipes
     * are added in {@link RecipeLoaderTreeFarm}.
     *
     * @param saplingIn  The input sapling to farm.
     * @param log        ItemStack to output in mode LOG.
     * @param saplingOut ItemStack to output in mode SAPLING.
     * @param leaves     ItemStack to output in mode LEAVES.
     * @param fruit      ItemStack to output in mode FRUIT.
     */
    public static void registerTreeProducts(ItemStack saplingIn, ItemStack log, ItemStack saplingOut, ItemStack leaves,
        ItemStack fruit) {
        if (saplingIn == null) {
            return;
        }
        String key = Item.itemRegistry.getNameForObject(saplingIn.getItem()) + ":" + saplingIn.getItemDamage();
        EnumMap<Mode, ItemStack> map = new EnumMap<>(Mode.class);
        if (log != null) map.put(Mode.LOG, log);
        if (saplingOut != null) map.put(Mode.SAPLING, saplingOut);
        if (leaves != null) map.put(Mode.LEAVES, leaves);
        if (fruit != null) map.put(Mode.FRUIT, fruit);
        treeProductsMap.put(key, map);
        addFakeRecipeToNEI(saplingIn, log, saplingOut, leaves, fruit);
    }

    /**
     * For Forestry trees, the output amounts depend on the genetics of the sapling. Here we register only the types of
     * items to output. In {@link #getOutputsForForestrySapling(ItemStack)} these outputs are then multiplied according
     * to the stats of the real sapling that is in the controller slot.
     */
    public static void registerForestryTree(String speciesUID, ItemStack sapling, ItemStack log, ItemStack leaves,
        ItemStack fruit) {
        String key = "Forestry:sapling:" + speciesUID;
        EnumMap<Mode, ItemStack> map = new EnumMap<>(Mode.class);
        if (log != null) map.put(Mode.LOG, log);
        if (sapling != null) map.put(Mode.SAPLING, sapling);
        if (leaves != null) map.put(Mode.LEAVES, leaves);
        if (fruit != null) map.put(Mode.FRUIT, fruit);
        treeProductsMap.put(key, map);

        // In the NEI recipe we want to display outputs adjusted for the default genetics of this tree type.
        // To do this we use the same method as when calculating real outputs.
        map = getOutputsForForestrySapling(sapling);
        if (map == null) {
            return;
        }
        addFakeRecipeToNEI(
            sapling,
            map.get(Mode.LOG),
            map.get(Mode.SAPLING),
            map.get(Mode.LEAVES),
            map.get(Mode.FRUIT));
    }

    /**
     * This array is used to get the rotating display of items in NEI showing all possible tools for a given mode.
     */
    private static final ItemStack[][] altToolsForNEI;
    static {
        MetaGeneratedTool toolInstance = MetaGeneratedTool01.INSTANCE;

        // Set up Mode.SAPLING tools here so grafter can be excluded when Forestry isn't loaded
        List<ItemStack> saplingTools = new ArrayList<>();
        saplingTools.add(toolInstance.getToolWithStats(IDMetaTool01.BRANCHCUTTER.ID, 1, null, null, null));
        saplingTools.add(toolInstance.getToolWithStats(IDMetaTool01.POCKET_BRANCHCUTTER.ID, 1, null, null, null));
        if (Forestry.isModLoaded()) {
            ItemStack grafter = GTModHandler.getModItem(Forestry.ID, "grafter", 1, 0);
            if (GTUtility.isStackValid(grafter)) saplingTools.add(grafter);
        }

        altToolsForNEI = new ItemStack[][] {
            // Mode.LOG
            { toolInstance.getToolWithStats(SAW.ID, 1, null, null, null),
                toolInstance.getToolWithStats(POCKET_SAW.ID, 1, null, null, null),
                toolInstance.getToolWithStats(IDMetaTool01.BUZZSAW_LV.ID, 1, null, null, null),
                toolInstance.getToolWithStats(CHAINSAW_LV.ID, 1, null, null, null),
                toolInstance.getToolWithStats(IDMetaTool01.BUZZSAW_MV.ID, 1, null, null, null),
                toolInstance.getToolWithStats(CHAINSAW_MV.ID, 1, null, null, null),
                toolInstance.getToolWithStats(IDMetaTool01.BUZZSAW_HV.ID, 1, null, null, null),
                toolInstance.getToolWithStats(CHAINSAW_HV.ID, 1, null, null, null), },
            // Mode.SAPLING
            saplingTools.toArray(new ItemStack[0]),
            // Mode.LEAVES
            { new ItemStack(Items.shears),
                toolInstance.getToolWithStats(IDMetaTool01.WIRECUTTER.ID, 1, null, null, null),
                toolInstance.getToolWithStats(IDMetaTool01.WIRECUTTER_LV.ID, 1, null, null, null),
                toolInstance.getToolWithStats(IDMetaTool01.WIRECUTTER_MV.ID, 1, null, null, null),
                toolInstance.getToolWithStats(IDMetaTool01.WIRECUTTER_HV.ID, 1, null, null, null),
                toolInstance.getToolWithStats(IDMetaTool01.POCKET_WIRECUTTER.ID, 1, null, null, null), },
            // Mode.FRUIT
            { toolInstance.getToolWithStats(IDMetaTool01.KNIFE.ID, 1, null, null, null),
                toolInstance.getToolWithStats(IDMetaTool01.POCKET_KNIFE.ID, 1, null, null, null), } };
    }

    /**
     * Add a recipe for this tree to NEI. These recipes are only used in NEI, they are never used for processing logic.
     *
     * @return True if the recipe was added successfully.
     */
    public static boolean addFakeRecipeToNEI(ItemStack saplingIn, ItemStack log, ItemStack saplingOut, ItemStack leaves,
        ItemStack fruit) {
        int recipeCount = RecipeMaps.treeGrowthSimulatorFakeRecipes.getAllRecipes()
            .size();

        // Sapling goes into the "special" slot.
        ItemStack specialStack = saplingIn.copy();
        specialStack.stackSize = 0;

        /*
         * Calculate the correct amount of outputs for each mode. The amount displayed in NEI should take into account
         * the mode multiplier, but not tool/tier multipliers as those can change dynamically. If the sapling has an
         * output in this mode, also add the tools usable for this mode as inputs.
         */

        ItemStack[][] inputStacks = new ItemStack[Mode.VALUES.length][];
        ItemStack[] outputStacks = new ItemStack[Mode.VALUES.length];

        for (Mode mode : Mode.VALUES) {
            ItemStack output = switch (mode) {
                case LOG -> log;
                case SAPLING -> saplingOut;
                case LEAVES -> leaves;
                case FRUIT -> fruit;
            };
            if (output != null) {
                int ordinal = mode.ordinal();
                inputStacks[ordinal] = altToolsForNEI[ordinal];
                outputStacks[ordinal] = output.copy();
                outputStacks[ordinal].stackSize *= modeMultiplier.get(mode);
            }
        }

        RecipeMaps.treeGrowthSimulatorFakeRecipes.addFakeRecipe(
            false,
            new GTRecipe.GTRecipe_WithAlt(
                false,
                null, // All inputs are taken from aAtl argument.
                outputStacks,
                specialStack,
                null,
                null,
                null,
                null,
                null,
                null,
                TICKS_PER_OPERATION,
                0,
                recipeCount, // special value, also sorts recipes correctly in order of addition.
                inputStacks,
                null));

        return RecipeMaps.treeGrowthSimulatorFakeRecipes.getAllRecipes()
            .size() > recipeCount;
    }
}
