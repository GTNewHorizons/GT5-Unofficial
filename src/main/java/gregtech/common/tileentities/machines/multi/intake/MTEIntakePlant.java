package gregtech.common.tileentities.machines.multi.intake;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.MultiAmpEnergy;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_BREWERY;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_BREWERY_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_BREWERY_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_BREWERY_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.List;
import java.util.Optional;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.utils.item.LimitingItemStackHandler;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import galacticgreg.api.enums.DimensionDef;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.recipe.metadata.AirIntakeFilterRecipeKey;
import gregtech.api.recipe.metadata.DimensionRecipeKey;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.blocks.BlockCasings10;
import gregtech.common.gui.modularui.multiblock.MTEIntakePlantGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.items.MetaGeneratedItem03;
import gregtech.common.misc.GTStructureChannels;
import gtneioreplugin.util.DimensionHelper;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIntakePlant extends MTEExtendedPowerMultiBlockBase<MTEIntakePlant>
    implements ISurvivalConstructable, ICasingTextureProvider {

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.intake_plant"))
            .beginStructureBlock(3, 5, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_3rd_layer"))
            .addCasing("14-22", Casings.ReinforcedWoodenCasing.getLocalizedName(), false)
            .addCasing("6", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("4", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Steel), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addOutputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    public MTEIntakePlant(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIntakePlant(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEIntakePlant(this.mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_MULTI_BREWERY,
            OVERLAY_FRONT_MULTI_BREWERY_GLOW,
            OVERLAY_FRONT_MULTI_BREWERY_ACTIVE,
            OVERLAY_FRONT_MULTI_BREWERY_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons
            .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings10, 15));
    }

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final IStructureDefinition<MTEIntakePlant> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEIntakePlant>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            // spotless:off
            new String[][]{{
                "BBB",
                "BBB",
                "B~B",
                "BBB",
                "C C"
            },{
                "BBB",
                "A A",
                "A A",
                "BBB",
                "   "
            },{
                "BBB",
                "BAB",
                "BAB",
                "BBB",
                "C C"
            }})
        //spotless:on
        .addElement(
            'B',
            buildHatchAdder(MTEIntakePlant.class)
                .atLeast(InputBus, InputHatch, OutputHatch, Maintenance, Energy.or(MultiAmpEnergy))
                .casingIndex(((BlockCasings10) GregTechAPI.sBlockCasings10).getTextureIndex(15))
                .hint(1)
                .buildAndChain(onElementPass(MTEIntakePlant::onCasingAdded, ofBlock(GregTechAPI.sBlockCasings10, 15))))
        .addElement('A', chainAllGlasses())
        .addElement('C', ofFrame(Materials.Steel))
        .build();

    @Override
    public IStructureDefinition<MTEIntakePlant> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 1, 2, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 1, 2, 0, elementBudget, env, false, true);
    }

    private int casingAmount;

    private void onCasingAdded() {
        casingAmount++;
    }

    int tier = 0;

    public int getTier() {
        return tier;
    }

    public void setTier(int tier) {
        this.tier = tier;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        tier = -1;
        mEnergyHatches.clear();
        mExoticEnergyHatches.clear();
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 1, 2, 0, errors)) return;

        tier = 1;
        if (!mExoticEnergyHatches.isEmpty()) {
            if (!mEnergyHatches.isEmpty()) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
            if (mExoticEnergyHatches.size() != 1) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
        } else {
            checkHasEnergyHatch(errors);
        }
        checkHasOutputHatch(errors);
        checkHasMaintenanceHatch(errors);
    }

    int dimIndex = 0;
    boolean cryoFilter = false;
    boolean multiAmpFilter = false;
    private static final int BASE_PARALLELS = 4;
    private static final float BASE_SPEED = 1f;
    private static final float BASE_EU_EFF = 1f;
    int parallels = BASE_PARALLELS;
    double speed = BASE_SPEED;
    double euEfficiency = BASE_EU_EFF;

    public void updateDimension() {
        this.dimIndex = 0;
        World world = this.getBaseMetaTileEntity()
            .getWorld();
        if (world == null) return;
        String dimName = Optional.ofNullable(world.provider)
            .map(WorldProvider::getDimensionName)
            .orElse(null);
        if (dimName == null) return;
        this.dimIndex = DimensionHelper.getIndex(dimName);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.airIntakePlantRecipes;
    }

    @Override
    public void onFirstTick(IGregTechTileEntity base) {
        super.onFirstTick(base);
        // update the machines dimension on the first tick
        if (base.isServerSide()) updateDimension();
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Override
            protected @NotNull CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                // check recipe dimension
                DimensionDef recipeDimDef = recipe
                    .getMetadataOrDefault(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld);
                String recipeName = recipeDimDef.modDimensionDef.getDimensionName();
                DimensionHelper.Dimension recipeDim = DimensionHelper.REGISTRY.get(recipeName);

                // get the machines dimension
                DimensionHelper.Dimension thisDim = DimensionHelper.getByIndex(dimIndex);

                // if either dimension is null, crash
                if (thisDim == null || recipeDim == null) return CheckRecipeResultRegistry.INTERNAL_ERROR;

                // if the names dont match. recipes dont match.
                if (!recipeDim.fullName()
                    .equals(thisDim.fullName())) return CheckRecipeResultRegistry.NO_RECIPE;

                updateFilters(); // refresh filters from held filters

                if (!mExoticEnergyHatches.isEmpty() && !multiAmpFilter) {
                    // if a multiamp is present but filter isn't... fail
                    return SimpleCheckRecipeResult.ofFailure("intake_missing_voltage_filter");
                }
                IntakeFilterType recipeFilterReq = recipe
                    .getMetadataOrDefault(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.None);

                // if the recipe doesn't require any filter...
                if (recipeFilterReq == IntakeFilterType.None) {
                    // if we have any special filter, then we need to get a different recipe instead
                    // this will prevent needing to specify circuit numbers for recipes with 'conflicting' dimensions
                    if (cryoFilter) return CheckRecipeResultRegistry.NO_RECIPE;
                }

                if (recipeFilterReq == IntakeFilterType.Freezing && !cryoFilter)
                    return CheckRecipeResultRegistry.NO_RECIPE;

                // otherwise, good to go.
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }
        }.setSpeedBonusSupplier(() -> 1 / this.speed)
            .setEuModifierSupplier(() -> this.euEfficiency)
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    public int getMaxParallelRecipes() {
        return parallels;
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

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setInteger("tier", this.tier);
        if (filterHolder != null) nbt.setTag("filters", filterHolder.serializeNBT());
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        this.tier = nbt.getInteger("tier");
        if (filterHolder != null) filterHolder.deserializeNBT(nbt.getCompoundTag("filters"));
        if (getBaseMetaTileEntity().isServerSide()) updateDimension(); // this may not be needed ?
    }

    // custom inventory and gui
    private static final int FILTER_MAX = 4;
    public final LimitingItemStackHandler filterHolder = new LimitingItemStackHandler(FILTER_MAX, 1) {

        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            updateFilters();
        }
    };

    private void updateFilters() {
        this.cryoFilter = false;
        this.multiAmpFilter = false;
        this.parallels = BASE_PARALLELS;
        this.speed = BASE_SPEED;
        this.euEfficiency = BASE_EU_EFF;
        for (int i = 0; i < tier * 2; i++) { // 2 slots per tier
            ItemStack stack = filterHolder.getStackInSlot(i);
            if (stack == null) continue;
            int meta = stack.getItemDamage() - 32000;
            IntakeFilterType type = switch (meta) {
                case 337 -> IntakeFilterType.Freezing;
                case 338 -> IntakeFilterType.Clean;
                case 339 -> IntakeFilterType.Scope;
                case 340 -> IntakeFilterType.Breadth;
                case 341 -> IntakeFilterType.Causal;
                case 342 -> IntakeFilterType.Voltage;
                default -> IntakeFilterType.None;
            };

            type.modifier.accept(this);
        }

    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEIntakePlantGui(this);
    }

    public boolean isFilter(ItemStack stack) {
        if (stack == null) return false;
        if (!(stack.getItem() instanceof MetaGeneratedItem03)) return false;
        return stack.getItemDamage() >= 32336 && stack.getItemDamage() <= 32360; // bounds for filters
    }

    @Override
    public void onBlockDestroyed() {

        final IGregTechTileEntity meta = getBaseMetaTileEntity();
        final World w = meta.getWorld();
        final int x = meta.getXCoord(), y = meta.getYCoord(), z = meta.getZCoord();
        for (int i = 0; i < FILTER_MAX; i++) {
            if (filterHolder.getStackInSlot(i) != null) {
                ItemStack item = filterHolder.extractItem(i, 1, false);
                w.spawnEntityInWorld(new EntityItem(w, x, y, z, item));
            }
        }
        super.onBlockDestroyed();
    }

    @Override
    public int getSizeInventory() {
        return 2 + FILTER_MAX;
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack itemStack) {
        if (index < 2) return super.isItemValidForSlot(index, itemStack);
        else return isFilter(itemStack);
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index < 2) super.setInventorySlotContents(index, stack);
        else {
            filterHolder.setStackInSlot(index - 2, stack);
            markDirty();
        }
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        if (index < 2) return super.getStackInSlot(index);
        else return filterHolder.getStackInSlot(index - 2);
    }

}
