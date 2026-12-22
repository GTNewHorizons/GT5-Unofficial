package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.LARGETURBINE_NEW5;
import static gregtech.api.enums.Textures.BlockIcons.LARGETURBINE_NEW_ACTIVE5;
import static gregtech.api.enums.Textures.BlockIcons.TURBINE_NEW;
import static gregtech.api.enums.Textures.BlockIcons.TURBINE_NEW_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.VOID;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.enums.materials.Materials;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.material.MaterialUtils;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.metadata.CentrifugeRecipeKey;
import gregtech.api.render.RenderOverlay;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GTUtilityClient;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.pollution.PollutionConfig;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialCentrifuge extends MTEExtendedPowerMultiBlockBase<MTEIndustrialCentrifuge>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final String MOMENTUM_NBT = "momentum";
    private static IStructureDefinition<MTEIndustrialCentrifuge> STRUCTURE_DEFINITION = null;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    protected final List<RenderOverlay.OverlayTicket> overlayTickets = new ArrayList<>();

    private static final int OFFSET_X = 2;
    private static final int OFFSET_Y = 2;
    private static final int OFFSET_Z = 1;

    private static final int BASE_PARALLEL_PER_TIER = 4;
    private static final double SPEED = 2.0D;
    private static final double EXTRA_SPEED = 1.0D;
    private static final double EU_EFFICIENCY = 0.9D;

    private static final double MOMENTUM_MAX = 100D;

    private static final int TICKS_FOR_MOMENTUM_DECAY = 5;
    private static final int MOMENTUM_DECAY_AMOUNT = 2;
    private static final float MOMENTUM_DECAY_PER_SEC = ((float) SECONDS / TICKS_FOR_MOMENTUM_DECAY)
        * MOMENTUM_DECAY_AMOUNT;

    private static final int TICKS_FOR_MOMENTUM_GAIN = 10;
    private static final int MOMENTUM_GAIN_AMOUNT = 1;
    private static final float MOMENTUM_GAIN_PER_SEC = ((float) SECONDS / TICKS_FOR_MOMENTUM_GAIN)
        * MOMENTUM_GAIN_AMOUNT;

    private int momentum = 0;
    private int runningTickCounter = 0;

    public MTEIndustrialCentrifuge(final int id, final String name, final String nameRegional) {
        super(id, name, nameRegional);
    }

    public MTEIndustrialCentrifuge(final String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity tileEntity) {
        return new MTEIndustrialCentrifuge(this.mName);
    }

    @Override
    public IStructureDefinition<MTEIndustrialCentrifuge> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialCentrifuge>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    // spotless:off
                    new String[][]{{
                        " CCC ",
                        "C   C",
                        "C   C",
                        "C   C",
                        " CCC "
                    },{
                        " AAA ",
                        "ACCCA",
                        "AC~CA",
                        "ACCCA",
                        " AAA "
                    },{
                        "  C  ",
                        " BBB ",
                        "CBBBC",
                        " BBB ",
                        "  C  "
                    },{
                        "  C  ",
                        " BBB ",
                        "CBBBC",
                        " BBB ",
                        "  C  "
                    },{
                        " AAA ",
                        "ACCCA",
                        "ACCCA",
                        "ACCCA",
                        " AAA "
                    }})
                //spotless:on
                .addElement('A', ofFrame(Materials.EglinSteel))
                .addElement('B', Casings.LargeSieveGrate.asElement())
                .addElement(
                    'C',
                    buildHatchAdder(MTEIndustrialCentrifuge.class)
                        .atLeast(InputBus, OutputBus, Maintenance, Energy, Muffler, InputHatch, OutputHatch)
                        .casingIndex(Casings.CentrifugeCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(
                                MTEIndustrialCentrifuge::onCasingAdded,
                                Casings.CentrifugeCasing.asElement())))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity mte, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            LARGETURBINE_NEW5,
            VOID,
            LARGETURBINE_NEW_ACTIVE5,
            VOID);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.CentrifugeCasing.getCasingTexture();
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.centrifuge"))
            .addMarkdown(
                new ResourceLocation("gregtech", "industrial-centrifuge"),
                ImmutableMap.<String, Object>builder()
                    .put("base_parallels", (int) getParallelsPerTier(0))
                    .put("max_parallels", (int) getParallelsPerTier((int) MOMENTUM_MAX))
                    .put("min_speed", (1.0D / getSpeedWithMomentum(0)) * 100)
                    .put("max_speed", (1.0D / getSpeedWithMomentum((int) MOMENTUM_MAX)) * 100)
                    .put("eu_eff", EU_EFFICIENCY * 100)
                    .put("momentum_max", MOMENTUM_MAX)
                    .put("momentum_gain", MOMENTUM_GAIN_PER_SEC)
                    .put("momentum_decay", MOMENTUM_DECAY_PER_SEC)
                    .build())
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(5, 5, 5, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_3rd_layer"))
            .addCasing("6-32", Casings.CentrifugeCasing.getLocalizedName(), false)
            .addCasing(
                "24",
                OrePrefixes.frameGt.getLocalizedNameForItem(MaterialUtils.internalName(Materials.EglinSteel)),
                false)
            .addCasing("18", Casings.LargeSieveGrate.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addOutputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .toolTipFinisher();
        return tt;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Override
            protected @NotNull CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                // ensures heavy mode recipes cannot run
                if (recipe.getMetadataOrDefault(CentrifugeRecipeKey.INSTANCE, Boolean.FALSE))
                    return CheckRecipeResultRegistry.NO_RECIPE;
                return super.validateRecipe(recipe);
            }
        }.setEuModifier(EU_EFFICIENCY)
            .setSpeedBonusSupplier(this::getSpeedWithMomentum)
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    private double getSpeedWithMomentum() {
        return getSpeedWithMomentum(momentum);
    }

    private static double getSpeedWithMomentum(int momentum) {
        return 1.0D / (SPEED + EXTRA_SPEED * momentum / MOMENTUM_MAX);
    }

    @Override
    public int getMaxParallelRecipes() {
        return (int) (getParallelsPerTier(momentum) * GTUtility.getTier(this.getMaxInputVoltage()));
    }

    public static double getParallelsPerTier(int momentum) {
        return BASE_PARALLEL_PER_TIER + BASE_PARALLEL_PER_TIER * momentum / MOMENTUM_MAX;
    }

    private int casingAmount;

    private void onCasingAdded() {
        casingAmount++;
    }

    @Override
    public void getExtraInfoData(List<IChatComponent> info) {
        info.add(
            new ChatComponentTranslation(
                "GT5U.Centrifuge.momentum",
                new ChatComponentNumber(momentum).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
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

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkCasingMin(errors, casingAmount, 6);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasAnyInput(errors);
        checkHasAnyOutput(errors);
    }

    private void updateTurbineOverlay() {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (tile == null || tile.isServerSide()) return;

        GTUtilityClient.setTurbineOverlay(
            tile.getWorld(),
            tile.getXCoord(),
            tile.getYCoord(),
            tile.getZCoord(),
            getExtendedFacing(),
            getBaseMetaTileEntity().isActive() ? TURBINE_NEW_ACTIVE : TURBINE_NEW,
            overlayTickets);
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        updateTurbineOverlay();
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setInteger(MOMENTUM_NBT, momentum);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        if (nbt.hasKey(MOMENTUM_NBT)) momentum = nbt.getInteger(MOMENTUM_NBT);
    }

    @Override
    public boolean onRunningTick(ItemStack stack) {
        runningTickCounter++;
        if (runningTickCounter % TICKS_FOR_MOMENTUM_GAIN == 0 && momentum < MOMENTUM_MAX) {
            runningTickCounter = 0;
            momentum += MOMENTUM_GAIN_AMOUNT;
        }
        return super.onRunningTick(stack);
    }

    @Override
    public void onPostTick(IGregTechTileEntity baseMetaTileEntity, long tick) {
        super.onPostTick(baseMetaTileEntity, tick);
        if (!baseMetaTileEntity.isServerSide()) return;
        if (mMaxProgresstime == 0 && momentum > 0) {
            if (tick % TICKS_FOR_MOMENTUM_DECAY == 0) {
                momentum = Math.max(momentum - MOMENTUM_DECAY_AMOUNT, 0);
            }
        }
    }

    @Override
    public void onTextureUpdate() {
        updateTurbineOverlay();
    }

    @Override
    public void setExtendedFacing(ExtendedFacing newFacing) {
        boolean changed = newFacing != getExtendedFacing();
        super.setExtendedFacing(newFacing);
        if (changed) updateTurbineOverlay();
    }

    @Override
    public void onRemoval() {
        super.onRemoval();
        if (getBaseMetaTileEntity().isClientSide()) GTUtilityClient.clearTurbineOverlay(overlayTickets);
    }

    @Override
    public int getPollutionPerSecond(final ItemStack stack) {
        return PollutionConfig.pollutionPerSecondMultiIndustrialCentrifuge;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.centrifugeNonCellRecipes;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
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
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setInteger("momentum", momentum);
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        list.add(
            StatCollector
                .translateToLocalFormatted("GT5U.Centrifuge.momentum", formatNumber(tag.getInteger("momentum"))));
    }
}
