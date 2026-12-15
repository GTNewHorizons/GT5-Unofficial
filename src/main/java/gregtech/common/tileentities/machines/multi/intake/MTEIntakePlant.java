package gregtech.common.tileentities.machines.multi.intake;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.MultiAmpEnergy;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_AUTOCLAVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_AUTOCLAVE_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_AUTOCLAVE_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_MULTI_AUTOCLAVE_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.List;
import java.util.Optional;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.utils.item.LimitingItemStackHandler;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import galacticgreg.api.enums.DimensionDef;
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
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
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
            .addStaticParallelInfo(BASE_PARALLELS)
            .addMarkdown(
                new ResourceLocation("gregtech", "intakeplant"),
                ImmutableMap.<String, Object>builder()
                    .put("filter_max", FILTER_MAX)
                    .build())
            .addSupportMultiAmp()
            .addSeparator()
            .addInfo(EnumChatFormatting.RED + StatCollector.translateToLocal("gt.mbtt.flavor.intake_plant"))
            .beginStructureBlock(3, 4, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center"))
            .addCasing("10-22", Casings.IntakePlantCasing.getLocalizedName(), false)
            .addCasing("16", Casings.IntakePlantFilterCasing.getLocalizedName(), false)
            .addCasing("6", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("4", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.PolyvinylChloride), false)
            .addCasing("3", Casings.PumpMachineCasing.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_intake_plant_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_intake_plant_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_intake_plant_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_intake_plant_casing"), 1)
            .addOutputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_intake_plant_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.back_center_turbine_casing"), 2)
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
            OVERLAY_FRONT_MULTI_AUTOCLAVE,
            OVERLAY_FRONT_MULTI_AUTOCLAVE_GLOW,
            OVERLAY_FRONT_MULTI_AUTOCLAVE_ACTIVE,
            OVERLAY_FRONT_MULTI_AUTOCLAVE_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(Casings.IntakePlantCasing.textureId);
    }

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int HORIZONTAL_OFFSET = 1;
    private static final int VERTICAL_OFFSET = 3;
    private static final int DEPTH_OFFSET = 0;
    private static final IStructureDefinition<MTEIntakePlant> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEIntakePlant>builder()
        // spotless:off
        .addShape(
            STRUCTURE_PIECE_MAIN,
            transpose(new String[][]{
                {"AAA","AAA","AAA","CCC","CCC"},
                {"AEA","E E","ABA","CBC","CFC"},
                {"AEA","E E","ABA","CCC","CCC"},
                {"A~A","AAA","D D","   ","D D"}}))
        .addElement('A', buildHatchAdder(MTEIntakePlant.class)
            .atLeast(InputBus, InputHatch, OutputHatch, Maintenance, Energy.or(MultiAmpEnergy))
            .casingIndex(Casings.IntakePlantCasing.textureId)
            .hint(1)
            .buildAndChain(onElementPass(MTEIntakePlant::onCasingAdded, Casings.IntakePlantCasing.asElement())))
        .addElement('B',Casings.PumpMachineCasing.asElement())
        .addElement('C', Casings.IntakePlantFilterCasing.asElement())
        .addElement('D', ofFrame(Materials.PolyvinylChloride))
        .addElement('E',chainAllGlasses())
        .addElement('F', Muffler.newAny(Casings.IntakePlantFilterCasing.textureId, 2))
        .build();
    //spotless:on
    @Override
    public IStructureDefinition<MTEIntakePlant> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, HORIZONTAL_OFFSET, VERTICAL_OFFSET, DEPTH_OFFSET);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            HORIZONTAL_OFFSET,
            VERTICAL_OFFSET,
            DEPTH_OFFSET,
            elementBudget,
            env,
            false,
            true);
    }

    private int casingAmount;

    private void onCasingAdded() {
        casingAmount++;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        mEnergyHatches.clear();
        mExoticEnergyHatches.clear();
        if (!checkPiece(STRUCTURE_PIECE_MAIN, HORIZONTAL_OFFSET, VERTICAL_OFFSET, DEPTH_OFFSET, errors)) return;

        if (!mExoticEnergyHatches.isEmpty()) {
            if (!mEnergyHatches.isEmpty()) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
            if (mExoticEnergyHatches.size() != 1) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
        } else {
            checkHasEnergyHatch(errors);
        }
        checkCasingMin(errors, casingAmount, 10);
        checkHasOutputHatch(errors);
        checkHasMaintenanceHatch(errors);
    }

    int dimIndex = 0;
    // the active filter type, these change machine behavior, only one can be active at a time.
    IntakeFilterType activeType = IntakeFilterType.None;
    boolean multiAmpFilter = false;
    boolean hasCausal = false;
    private static final int BASE_PARALLELS = 4;
    private static final float BASE_SPEED = 1f;
    private static final float BASE_EU_EFF = 1f;
    private static final float BASE_OC_FAC = 0;
    int parallels = BASE_PARALLELS;
    double speed = BASE_SPEED;
    double ocFactor = 0;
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

                // active type is None by default and is set to the last behavior-changing filter in the inventory
                if (recipeFilterReq != activeType) {
                    return CheckRecipeResultRegistry.NO_RECIPE;
                }

                // otherwise, good to go.
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @Override
            protected @NotNull OverclockCalculator createOverclockCalculator(@NotNull GTRecipe recipe) {
                return super.createOverclockCalculator(recipe).setDurationDecreasePerOC(2 + ocFactor);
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
        if (filterHolder != null) nbt.setTag("filters", filterHolder.serializeNBT());
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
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
        this.activeType = IntakeFilterType.None;
        this.multiAmpFilter = false;
        this.hasCausal = false;
        this.parallels = BASE_PARALLELS;
        this.speed = BASE_SPEED;
        this.euEfficiency = BASE_EU_EFF;
        this.ocFactor = BASE_OC_FAC;
        for (int i = 0; i < FILTER_MAX; i++) { // 2 slots per tier
            ItemStack stack = filterHolder.getStackInSlot(i);
            if (stack == null) continue;
            IntakeFilterType type = getFilterType(stack);
            type.modifier.accept(this);

            if (type.modifiesOutput) { // only one type that modifies output can be present.
                this.activeType = type;
            }
        }

    }

    private static @NotNull IntakeFilterType getFilterType(ItemStack stack) {
        int meta = stack.getItemDamage() - 32000;
        return switch (meta) {
            case 337 -> IntakeFilterType.Freezing;
            case 338 -> IntakeFilterType.Clean;
            case 339 -> IntakeFilterType.Scope;
            case 340 -> IntakeFilterType.Breadth;
            case 341 -> IntakeFilterType.Causal;
            case 342 -> IntakeFilterType.Voltage;
            case 343 -> IntakeFilterType.Noble;
            default -> IntakeFilterType.None;
        };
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
