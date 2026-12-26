package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.advanced;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.HatchElement.PyrotheumHatch;
import static gregtech.api.util.GTStructureUtility.activeCoils;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.List;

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
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.pollution.ExhaustMix;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.pollution.PollutionConfig;
import gregtech.crossmod.ae2.PatternTargetKey.MaxSpecialValue;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTEHatchCustomFluidBase;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import gtPlusPlus.xmod.thermalfoundation.fluid.TFFluids;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEAdvEBF extends MTEExtendedPowerMultiBlockBase<MTEAdvEBF>
    implements ISurvivalConstructable, ICasingTextureProvider {

    /** Pyrotheum drained every second while running */
    private static final int PYROTHEUM_PER_SECOND = 10;

    private static IStructureDefinition<MTEAdvEBF> STRUCTURE_DEFINITION = null;
    // spotless:off
    private static final String[][] structure = {
        { "CCC", "CCC", "CCC" },
        { "HHH", "H-H", "HHH" },
        { "HHH", "H-H", "HHH" },
        { "C~C", "CCC", "CCC" }, };
    // spotless:on
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private int casingAmount;

    private HeatingCoilLevel coilLevel = HeatingCoilLevel.None;

    public MTEAdvEBF(int id, String langKey, String regionalName) {
        super(id, langKey, regionalName);
    }

    public MTEAdvEBF(String langKey) {
        super(langKey);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity igte) {
        return new MTEAdvEBF(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.blast_furnace_volcanus"))
            .addStaticParallelInfo(8)
            .addStaticSpeedInfo(2.2f)
            .addStaticEuEffInfo(0.9f)
            .addMarkdown(
                new ResourceLocation("gregtech", "volcanus"),
                ImmutableMap.of(
                    "pyrotheum", formatNumber(PYROTHEUM_PER_SECOND),
                    "discount_heat", formatNumber(OverclockCalculator.HEAT_DISCOUNT_THRESHOLD),
                    "perfect_oc_heat", formatNumber(OverclockCalculator.HEAT_OVERCLOCK_THRESHOLD)))
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(3, 4, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("16", StatCollector.translateToLocal("GT5U.structure.heating_coil"), true)
            .addCasing("6-13", Casings.VolcanusCasing.getLocalizedName(), false)
            .addMiscHatch("1", GregtechItemList.Hatch_Input_Pyrotheum.getDisplayName(), StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addOutputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.HEATING_COIL)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public IStructureDefinition<MTEAdvEBF> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEAdvEBF>builder()
                .addShape(STRUCTURE_PIECE_MAIN, transpose(structure))
                .addElement(
                    'C',
                    ofChain(
                        buildHatchAdder(MTEAdvEBF.class)
                            .atLeast(
                                PyrotheumHatch,
                                InputBus,
                                OutputBus,
                                Maintenance,
                                Energy,
                                Muffler,
                                InputHatch,
                                OutputHatch)
                            .casingIndex(Casings.VolcanusCasing.textureId)
                            .hint(1)
                            .build(),
                        onElementPass(x -> ++x.casingAmount, Casings.VolcanusCasing.asElement())))
                .addElement(
                    'H',
                    GTStructureChannels.HEATING_COIL
                        .use(activeCoils(ofCoil(MTEAdvEBF::setCoilLevel, MTEAdvEBF::getCoilLevel))))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 1, 3, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 1, 3, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity igte, ItemStack stack, List<StructureError> errors) {
        casingAmount = 0;
        setCoilLevel(HeatingCoilLevel.None);
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 1, 3, 0, errors)) return;
        checkCasingMin(errors, casingAmount, 6);

        if (getCoilLevel() == HeatingCoilLevel.None) {
            errors.add(StructureErrorRegistry.COIL_LEVEL_NOT_ENOUGH);
        }

        checkHatchMin(errors, PyrotheumHatch, 1);

        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasAnyInput(errors);
        checkHasAnyOutput(errors);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            TexturesGtBlock.oMCAAdvancedEBF,
            TexturesGtBlock.oMCAAdvancedEBFGlow,
            TexturesGtBlock.oMCAAdvancedEBFActive,
            TexturesGtBlock.oMCAAdvancedEBFActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.VolcanusCasing.getCasingTexture();
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.blastFurnaceRecipes;
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -1;
    }

    @Override
    protected MaxSpecialValue getPatternRecipeFilter() {
        return new MaxSpecialValue(getCoilLevel().getHeat());
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                return getPatternRecipeFilter().test(recipe) ? CheckRecipeResultRegistry.SUCCESSFUL
                    : CheckRecipeResultRegistry.insufficientHeat(recipe.mSpecialValue);
            }

            @NotNull
            @Override
            protected OverclockCalculator createOverclockCalculator(@NotNull GTRecipe recipe) {
                return super.createOverclockCalculator(recipe).setHeatOC(true)
                    .setHeatDiscount(true)
                    .setRecipeHeat(recipe.mSpecialValue)
                    .setMachineHeat((int) getCoilLevel().getHeat());
            }
        }.setSpeedBonus(1.0D / 2.2D)
            .setEuModifier(0.9D)
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    protected ExhaustMix getExhaustMix() {
        return ExhaustMix.BLAST_FURNACE;
    }

    @Override
    public int getPollutionPerSecond(ItemStack stack) {
        return PollutionConfig.pollutionPerSecondMultiAdvEBF;
    }

    @Override
    public void onPostTick(IGregTechTileEntity igte, long tick) {
        super.onPostTick(igte, tick);
        // Try dry Pyrotheum after all other logic
        if (this.mStartUpCheck < 0) {
            if (this.mMaxProgresstime > 0 && this.mProgresstime != 0 || this.getBaseMetaTileEntity()
                .hasWorkJustBeenEnabled()) {
                if (tick % 20 == 0 || this.getBaseMetaTileEntity()
                    .hasWorkJustBeenEnabled()) {
                    if (!drainPyrotheum()) {
                        this.causeMaintenanceIssue();
                        this.stopMachine(
                            ShutDownReasonRegistry
                                .outOfFluid(new FluidStack(TFFluids.fluidPyrotheum, PYROTHEUM_PER_SECOND)));
                    }
                }
            }
        }
    }

    private boolean drainPyrotheum() {
        FluidStack toDrain = new FluidStack(TFFluids.fluidPyrotheum, PYROTHEUM_PER_SECOND);
        for (MTEHatch hatch : validMTEList(mPyrotheumHatches)) {
            if (!(hatch instanceof MTEHatchCustomFluidBase pyroHatch)) continue;
            if (pyroHatch.getBaseMetaTileEntity() == null) continue;
            FluidStack drained = pyroHatch.drain(ForgeDirection.UNKNOWN, toDrain, true);
            if (drained != null && drained.amount >= PYROTHEUM_PER_SECOND) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getMaxParallelRecipes() {
        return 8;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer player, float X, float Y, float Z,
        ItemStack screwdriver) {
        inputSeparation = !inputSeparation;
        player.addChatMessage(
            new ChatComponentTranslation(
                inputSeparation ? "interaction.separateBuses.enabled" : "interaction.separateBuses.disabled"));
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        if (!nbt.hasKey(INPUT_SEPARATION_NBT_KEY)) {
            inputSeparation = nbt.getBoolean("isBussesSeparate");
        }
    }

    public HeatingCoilLevel getCoilLevel() {
        return coilLevel;
    }

    public void setCoilLevel(HeatingCoilLevel coilLevel) {
        this.coilLevel = coilLevel;
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_ADV_EBF_LOOP;
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setInteger("heatingCapacity", (int) coilLevel.getHeat());
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        list.add(
            StatCollector
                .translateToLocalFormatted("GT5U.multiblock.heat", formatNumber(tag.getInteger("heatingCapacity"))));
    }
}
