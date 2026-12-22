package gregtech.common.tileentities.machines.multi;

import static gregtech.GTLoggers.GT_FML_LOGGER;
import static gregtech.api.enums.GTValues.VN;
import static gregtech.api.enums.GTValues.debugDriller;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_DRILL;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_DRILL_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_DRILL_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_DRILL_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.getCasingTextureForId;
import static gregtech.common.UndergroundOil.undergroundOil;
import static gregtech.common.UndergroundOil.undergroundOilReadInformation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import javax.annotation.Nonnegative;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.github.bsideup.jabel.Desugar;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluid;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluidName;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizons.modularui.api.NumberFormatMUI;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.metatileentity.IMetricsExporter;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.material.MaterialUtils;
import gregtech.api.objects.GTChunkManager;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.ValidationResult;
import gregtech.api.util.ValidationType;
import gregtech.api.util.scanner.ChatComponentFluidUnit;
import gregtech.common.gui.modularui.multiblock.MTEOilDrillBaseGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.WorkAreaChunk;
import gregtech.common.misc.workarea.IWorkAreaProvider;
import gregtech.common.misc.workarea.WorkAreaProviderRegistry;
import io.netty.buffer.ByteBuf;

@IMetaTileEntity.SkipGenerateDescription
public abstract class MTEOilDrillBase extends MTEDrillerBase implements IMetricsExporter, IWorkAreaProvider {

    protected int batchMultiplier = 1;
    protected static final NumberFormatMUI numberFormat = new NumberFormatMUI();

    private static final String NBT_SHOW_WORK_AREA = "showWorkArea";
    private static final String NBT_CHUNK_RANGE_CONFIG = "chunkRangeConfig";

    private final ArrayList<ChunkCoordIntPair> mOilFieldChunks = new ArrayList<>();
    private final Set<Long> activeOilFieldChunkKeys = new HashSet<>();
    private Fluid mOil = null;
    private int mOilFlow = 0;
    private @NotNull String clientFluidType = "";
    private int clientFlowPerTick = 0;
    private int clientFlowPerOperation = 0;

    private int chunkRangeConfig = getRangeInChunks();
    private boolean showWorkArea = false;

    private @Nullable WorkAreaBounds cachedBounds = null;
    private int cachedBoundsXDrill = Integer.MIN_VALUE;
    private int cachedBoundsZDrill = Integer.MIN_VALUE;
    private int cachedBoundsRange = Integer.MIN_VALUE;

    private @Nullable WorkAreaBounds cachedWorkAreaBounds = null;
    private List<WorkAreaChunk> cachedWorkAreaChunks = Collections.emptyList();

    @Desugar
    private record WorkAreaBounds(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {}

    public MTEOilDrillBase(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEOilDrillBase(String aName) {
        super(aName);
    }

    @Override
    protected void setElectricityStats() {
        // for a 6.4 second beautiful batch
        batchMultiplier = (batchMode && (!requiresMiningPipes() || reachingVoidOrBedrock())) ? 128 : 1;
        this.mEfficiency = getCurrentEfficiency(null);
        this.mEfficiencyIncrease = 10000;
        int tier = Math.max(0, GTUtility.getTier(getMaxInputVoltage()));
        this.mEUt = -7 << (tier << 1); // (1/4) A of current tier when at bottom (7/8) A of current tier while mining
        this.mMaxProgresstime = calculateMaxProgressTime(tier);
    }

    @Override
    public int calculateMaxProgressTime(int tier, boolean simulateWorking) {
        return (int) Math.max(
            1,
            (workState == WorkState.AT_BOTTOM || simulateWorking
                ? (64 * (chunkRangeConfig * chunkRangeConfig)) >> (getMinTier() - 1)
                : 120) / GTUtility.powInt(2, tier))
            * batchMultiplier;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        if (side == aFacing) {
            if (aActive) return new ITexture[] { getCasingTextureForId(casingTextureIndex), TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_OIL_DRILL_ACTIVE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_OIL_DRILL_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] { getCasingTextureForId(casingTextureIndex), TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_OIL_DRILL)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_OIL_DRILL_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { getCasingTextureForId(casingTextureIndex) };
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);

        aNBT.setInteger(NBT_CHUNK_RANGE_CONFIG, chunkRangeConfig);
        aNBT.setBoolean(NBT_SHOW_WORK_AREA, showWorkArea);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);

        if (aNBT.hasKey(NBT_CHUNK_RANGE_CONFIG)) {
            chunkRangeConfig = aNBT.getInteger(NBT_CHUNK_RANGE_CONFIG);
        }

        if (aNBT.hasKey(NBT_SHOW_WORK_AREA)) {
            showWorkArea = aNBT.getBoolean(NBT_SHOW_WORK_AREA);
        }
    }

    @Override
    protected void checkHatches(List<StructureError> errors) {
        checkOneEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasOutputHatch(errors);
    }

    @Override
    public void writeToStream(ByteBuf buffer) {
        super.writeToStream(buffer);
        buffer.writeInt(chunkRangeConfig);
        buffer.writeBoolean(showWorkArea);
        buffer.writeInt(activeOilFieldChunkKeys.size());
        for (long chunkKey : activeOilFieldChunkKeys) {
            buffer.writeLong(chunkKey);
        }
    }

    @Override
    public void readFromStream(ByteBuf buffer) {
        super.readFromStream(buffer);
        chunkRangeConfig = buffer.readInt();
        invalidateWorkAreaCache();

        showWorkArea = buffer.readBoolean();

        int size = buffer.readInt();
        activeOilFieldChunkKeys.clear();
        for (int i = 0; i < size; i++) {
            activeOilFieldChunkKeys.add(buffer.readLong());
        }
        updateWorkAreaRendererRegistration();
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEOilDrillBaseGui(this);
    }

    @Override
    protected List<IHatchElement<? super MTEDrillerBase>> getAllowedHatches() {
        return ImmutableList.of(InputBus, OutputHatch, Maintenance, Energy);
    }

    @Override
    protected boolean workingAtBottom(ItemStack aStack, int xDrill, int yDrill, int zDrill, int xPipe, int zPipe,
        int yHead, int oldYHead) {
        if (requiresMiningPipes()) {
            switch (tryLowerPipeState(true)) {
                case SUCCESS -> {
                    workState = WorkState.DOWNWARD;
                    setElectricityStats();
                    return true;
                }
                case CANCELED -> {
                    workState = WorkState.UPWARD;
                    return true;
                }
            }
        }

        if ((!requiresMiningPipes() || reachingVoidOrBedrock()) && tryFillChunkList()) {
            if (mWorkChunkNeedsReload) {
                mCurrentChunk = new ChunkCoordIntPair(xDrill >> 4, zDrill >> 4);
                GTChunkManager.requestChunkLoad((TileEntity) getBaseMetaTileEntity(), null);
                mWorkChunkNeedsReload = false;
            }
            float speed = computeSpeed();
            ValidationResult<FluidStack> pumpResult = tryPumpOil(speed);
            if (pumpResult.getType() != ValidationType.VALID) {
                mEUt = 0;
                mMaxProgresstime = 0;
                setRuntimeFailureReason(CheckRecipeResultRegistry.FLUID_OUTPUT_FULL);
                return false;
            }
            FluidStack tFluid = pumpResult.getResult();
            if (tFluid != null && tFluid.amount > getTotalConfigValue()) {
                this.mOutputFluids = new FluidStack[] { tFluid };
                return true;
            }
        }
        GTChunkManager.releaseTicket((TileEntity) getBaseMetaTileEntity());
        workState = WorkState.UPWARD;
        setShutdownReason("GT5U.gui.text.drill_exhausted");
        return true;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        String casings = getCasingBlockItem().get(0)
            .getDisplayName();
        final int baseCycleTime = calculateMaxProgressTime(getMinTier(), true);
        String cycleTimeDisplay = GTUtility.formatTime(baseCycleTime);

        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.fluid_drilling_rig"))
            .addMarkdown(
                new ResourceLocation("gregtech", "fluid-drilling-rig"),
                ImmutableMap.<String, Object>builder()
                    .put("range", getRangeInChunks())
                    .put("cycle_time", cycleTimeDisplay)
                    .build())
            .beginStructureBlock(3, 7, 3, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("15", OrePrefixes.frameGt.getLocalizedNameForItem(MaterialUtils.internalName(getFrameMaterial())), false)
            .addCasing("7-8", casings, false)
            .addEnergyHatch("1", StatCollector.translateToLocalFormatted("gt.mbtt.structure.any_bottom_casing_min_tier", VN[getMinTier()]), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addInputBus("0-1", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addOutputHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("GT5U.MBTT.Structure.Rain"))
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        super.onScrewdriverRightClick(side, aPlayer, aX, aY, aZ, aTool);
        IGregTechTileEntity base = getBaseMetaTileEntity();

        if (base == null || base.isActive()) {
            GTUtility.sendChatTrans(aPlayer, "GT5U.machines.workarea_fail");
        } else {
            adjustChunkRange(!aPlayer.isSneaking());

            GTUtility.sendChatTrans(aPlayer, "GT5U.machines.workareaset.chunks", chunkRangeConfig, chunkRangeConfig);
        }
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        info.add(new ChatComponentTranslation("GT5U.infodata.oil_drill.title"));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.oil_drill.work_area",
                new ChatComponentNumber(chunkRangeConfig)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(chunkRangeConfig)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.oil_drill.drilling_fluid",
                getFluidNameComponent().setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.oil_drill.drilling_flow",
                ChatComponentFluidUnit.amount(getFlowRatePerTick(), EnumChatFormatting.GREEN)));
        super.getInfoData(info);
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    protected SoundResource getProcessStartSound() {
        return SoundResource.GTCEU_LOOP_PUMP;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_OIL_DRILL_LOOP;
    }

    /********************************************************
     * Implemented IMetricsExporter
     *******************************************************/
    @Override
    public @NotNull List<IChatComponent> reportMetrics() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) {
            return ImmutableList.of();
        }

        final IChatComponent failureReason = getFailureReason()
            .map(reason -> new ChatComponentTranslation("GT5U.gui.text.drill_offline_reason", reason))
            .orElse(new ChatComponentTranslation("GT5U.gui.text.drill_offline_generic"));

        if (workState == WorkState.AT_BOTTOM) {
            final ImmutableList.Builder<IChatComponent> builder = ImmutableList.builder();
            builder.add(
                new ChatComponentTranslation(
                    "GT5U.gui.text.pump_fluid_type",
                    getFluidNameComponent().setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));

            if (base.isActive()) {
                builder.add(
                    new ChatComponentTranslation(
                        "GT5U.gui.text.pump_rate",
                        new ChatComponentFluid(getFlowRatePerTick())
                            .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.AQUA))),
                    new ChatComponentTranslation(
                        "GT5U.gui.text.pump_recovery",
                        new ChatComponentFluid(mOilFlow)
                            .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.AQUA))));
            } else {
                builder.add(failureReason);
            }

            return builder.build();
        }

        if (base.isActive()) {
            return switch (workState) {
                case DOWNWARD -> ImmutableList.of(new ChatComponentTranslation("GT5U.gui.text.deploying_pipe"));
                case UPWARD, ABORT -> ImmutableList.of(new ChatComponentTranslation("GT5U.gui.text.retracting_pipe"));
                default -> ImmutableList.of();
            };
        }

        return ImmutableList.of(failureReason);
    }

    /********************************************************
     * Implemented IWorkAreaProvider
     *******************************************************/
    @Override
    public @Nullable World getWorkAreaWorld() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        return base == null ? null : base.getWorld();
    }

    @Override
    public boolean isWorkAreaShown() {
        return showWorkArea;
    }

    @Override
    public int getCurrentWorkAreaOrder() {
        return 0;
    }

    @Override
    public @Nullable AxisAlignedBB getWorkAreaAABB() {
        WorkAreaBounds bounds = getWorkAreaBounds();
        if (bounds == null) {
            return null;
        }

        return AxisAlignedBB.getBoundingBox(
            bounds.minChunkX() << 4,
            0,
            bounds.minChunkZ() << 4,
            bounds.maxChunkX() << 4,
            256,
            bounds.maxChunkZ() << 4);
    }

    @Override
    public List<WorkAreaChunk> getWorkAreaChunksInWorkOrder() {
        WorkAreaBounds bounds = getWorkAreaBounds();
        if (bounds == null) {
            return Collections.emptyList();
        }

        if (bounds.equals(cachedWorkAreaBounds)) {
            return cachedWorkAreaChunks;
        }

        cachedWorkAreaBounds = bounds;
        cachedWorkAreaChunks = Collections.unmodifiableList(buildWorkAreaChunksInWorkOrder(bounds));

        return cachedWorkAreaChunks;
    }

    @Override
    public WorkAreaChunkState getWorkAreaChunkState(@NotNull WorkAreaChunk chunk) {
        long key = packChunkKey(chunk.chunkX(), chunk.chunkZ());

        if (activeOilFieldChunkKeys.contains(key)) {
            return WorkAreaChunkState.ACTIVE;
        }

        return WorkAreaChunkState.INACTIVE;
    }

    /********************************************************
     * Protected helpers
     *******************************************************/
    protected abstract int getRangeInChunks();

    protected float computeSpeed() {
        return .5F + (GTUtility.getTier(getMaxInputVoltage()) - getMinTier()) * .25F;
    }

    protected FluidStack adjustPumpedOil(FluidStack pumpedOil) {
        return pumpedOil;
    }

    /**
     * Pump the oil. Takes batch mode into account.
     *
     * @param speed    Speed to pump oil
     * @param simulate If true, it actually does not consume vein
     * @return Fluid pumped
     */
    protected FluidStack pumpOil(@Nonnegative float speed, boolean simulate) {
        if (speed < 0) {
            throw new IllegalArgumentException("Don't pass negative speed");
        }

        FluidStack returnOil = new FluidStack(mOil, 0);
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) {
            return returnOil;
        }

        World world = base.getWorld();
        final float coefficient = (simulate ? -speed : speed) * batchMultiplier;

        boolean workAreaChanged = false;

        for (Iterator<ChunkCoordIntPair> iterator = mOilFieldChunks.iterator(); iterator.hasNext();) {
            ChunkCoordIntPair tChunk = iterator.next();
            FluidStack pumped = undergroundOil(world, tChunk.chunkXPos, tChunk.chunkZPos, coefficient);
            if (debugDriller) {
                GT_FML_LOGGER.debug(" chunkX = {} chunkZ = {}", tChunk.chunkXPos, tChunk.chunkZPos);
                if (pumped != null) {
                    GT_FML_LOGGER.debug("     Fluid pumped = {}", pumped.amount);
                } else {
                    GT_FML_LOGGER.debug("     No fluid pumped ");
                }
            }
            if (pumped == null || pumped.amount < 1) {
                iterator.remove();
                activeOilFieldChunkKeys.remove(packChunkKey(tChunk.chunkXPos, tChunk.chunkZPos));
                workAreaChanged = true;
                continue;
            }
            if (returnOil.isFluidEqual(pumped)) {
                returnOil.amount += pumped.amount;
            }
        }

        if (workAreaChanged) {
            syncWorkAreaData();
        }

        return returnOil;
    }

    /********************************************************
     * Getters and setters
     *******************************************************/
    public int getFlowRatePerTick() {
        return this.mMaxProgresstime > 0 ? (mOilFlow / this.mMaxProgresstime) : 0;
    }

    public int getOilFlow() {
        return mOilFlow;
    }

    public int getChunkRangeConfig() {
        return chunkRangeConfig;
    }

    public void setChunkRangeConfig(int val) {
        if (chunkRangeConfig != val) {
            chunkRangeConfig = val;
            invalidateWorkAreaCache();
        }
    }

    public boolean isShowWorkArea() {
        return showWorkArea;
    }

    public void setShowWorkArea(boolean val) {
        showWorkArea = val;
        updateWorkAreaRendererRegistration();
    }

    public void setClientFluidType(@NotNull String val) {
        clientFluidType = val;
    }

    public void setClientFlowPerTick(int val) {
        clientFlowPerTick = val;
    }

    public void setClientFlowPerOperation(int val) {
        clientFlowPerOperation = val;
    }

    private @Nullable WorkAreaBounds getWorkAreaBounds() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) {
            return null;
        }

        int xDrill = base.getXCoord();
        int zDrill = base.getZCoord();
        int range = Math.max(1, chunkRangeConfig);

        if (cachedBounds != null && cachedBoundsXDrill == xDrill
            && cachedBoundsZDrill == zDrill
            && cachedBoundsRange == range) {
            return cachedBounds;
        }

        int controllerChunkX = xDrill >> 4;
        int controllerChunkZ = zDrill >> 4;

        int minChunkX = Math.floorDiv(controllerChunkX, range) * range;
        int minChunkZ = Math.floorDiv(controllerChunkZ, range) * range;
        int maxChunkX = minChunkX + range;
        int maxChunkZ = minChunkZ + range;

        cachedBoundsXDrill = xDrill;
        cachedBoundsZDrill = zDrill;
        cachedBoundsRange = range;
        cachedBounds = new WorkAreaBounds(minChunkX, minChunkZ, maxChunkX, maxChunkZ);

        return cachedBounds;
    }

    private @NotNull List<WorkAreaChunk> buildWorkAreaChunksInWorkOrder(@NotNull WorkAreaBounds bounds) {
        int totalChunkCount = getTotalWorkAreaChunkCount(bounds);
        List<WorkAreaChunk> chunks = new ArrayList<>(totalChunkCount);

        int order = 1;

        for (int chunkX = bounds.minChunkX(); chunkX < bounds.maxChunkX(); chunkX++) {
            for (int chunkZ = bounds.minChunkZ(); chunkZ < bounds.maxChunkZ(); chunkZ++) {
                chunks.add(new WorkAreaChunk(chunkX, chunkZ, order++));
            }
        }

        return chunks;
    }

    public @NotNull String getFluidName() {
        if (mOil != null) {
            return mOil.getLocalizedName(new FluidStack(mOil, 0));
        }
        return "None";
    }

    private @NotNull IChatComponent getFluidNameComponent() {
        if (mOil != null) {
            return new ChatComponentFluidName(new FluidStack(mOil, 0));
        }
        return new ChatComponentTranslation("GT5U.gui.text.nil");
    }

    private int getTotalWorkAreaChunkCount(@NotNull WorkAreaBounds bounds) {
        return (bounds.maxChunkX() - bounds.minChunkX()) * (bounds.maxChunkZ() - bounds.minChunkZ());
    }

    private static long packChunkKey(int chunkX, int chunkZ) {
        return (((long) chunkX) << 32) ^ (chunkZ & 0xffffffffL);
    }

    private boolean tryFillChunkList() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) {
            return false;
        }

        FluidStack tFluid, tOil;
        if (mOil == null) {
            tFluid = undergroundOilReadInformation(base);
            if (tFluid == null) return false;
            mOil = tFluid.getFluid();
        }
        if (debugDriller) {
            GT_FML_LOGGER.debug(mOil == null ? null : " Driller on  fluid = " + mOil.getName());
        }

        tOil = new FluidStack(mOil, 0);

        if (mOilFieldChunks.isEmpty()) {
            ChunkCoordIntPair tChunk = new ChunkCoordIntPair(base.getXCoord() >> 4, base.getZCoord() >> 4);
            int range = chunkRangeConfig;
            int xChunk = Math.floorDiv(tChunk.chunkXPos, range) * range; // For negative values, / returns rounded
            // towards zero.
            int zChunk = Math.floorDiv(tChunk.chunkZPos, range) * range;
            if (debugDriller) {
                GT_FML_LOGGER.debug(
                    "tChunk.chunkXPos = {} tChunk.chunkZPos = {} xChunk = {} zChunk = {}",
                    tChunk.chunkXPos,
                    tChunk.chunkZPos,
                    xChunk,
                    zChunk);
            }

            for (int i = 0; i < range; i++) {
                for (int j = 0; j < range; j++) {
                    if (debugDriller) {
                        GT_FML_LOGGER.debug(" getChunkX = {} getChunkZ = {}", xChunk + i, zChunk + j);
                    }
                    tChunk = new ChunkCoordIntPair(xChunk + i, zChunk + j);
                    tFluid = undergroundOil(base.getWorld(), xChunk + i, zChunk + j, -1);
                    if (debugDriller) {
                        String fluidName = tFluid != null ? tFluid.getFluid()
                            .getName() : null;
                        GT_FML_LOGGER.debug(" Fluid in chunk = {}", fluidName);
                    }
                    if (tFluid != null && tOil.isFluidEqual(tFluid) && tFluid.amount > 0) {
                        mOilFieldChunks.add(tChunk);
                        activeOilFieldChunkKeys.add(packChunkKey(tChunk.chunkXPos, tChunk.chunkZPos));
                        if (debugDriller) {
                            GT_FML_LOGGER.debug(" Matching fluid, quantity = {}", tFluid.amount);
                        }
                    }
                }
            }
        }

        if (debugDriller) {
            GT_FML_LOGGER.debug("mOilFieldChunks.size = {}", mOilFieldChunks.size());
        }

        return !mOilFieldChunks.isEmpty();
    }

    /**
     * Tries to pump oil, accounting for output space if void protection is enabled.
     * <p>
     * If pumped fluid will not fit in output hatches, it returns a result with INVALID.
     * <p>
     * If vein is depleted, it returns a result with VALID and null fluid.
     */
    private @NotNull ValidationResult<FluidStack> tryPumpOil(float speed) {
        if (mOil == null) {
            return ValidationResult.of(ValidationType.VALID, null);
        }

        if (debugDriller) {
            GT_FML_LOGGER.debug(" pump speed = {}", speed);
        }

        // Even though it works fine without this check,
        // it can save tiny amount of CPU time when void protection is disabled
        if (protectsExcessFluid()) {
            FluidStack simulatedOil = pumpOil(speed, true);
            simulatedOil = adjustPumpedOil(simulatedOil);
            if (!canOutputAll(new FluidStack[] { simulatedOil })) {
                return ValidationResult.of(ValidationType.INVALID, null);
            }
        }

        FluidStack pumpedOil = pumpOil(speed, false);
        pumpedOil = adjustPumpedOil(pumpedOil);
        mOilFlow = pumpedOil.amount;
        // Multiblock base already includes 1 parallel
        recipesDone += batchMultiplier - 1;

        return ValidationResult.of(ValidationType.VALID, pumpedOil.amount == 0 ? null : pumpedOil);
    }

    /********************************************************
     * Helpers
     *******************************************************/
    public void adjustChunkRange(boolean increase) {
        int oldChunkRange = chunkRangeConfig;

        if (increase) {
            if (chunkRangeConfig <= getRangeInChunks()) {
                chunkRangeConfig++;
            }

            if (chunkRangeConfig > getRangeInChunks()) {
                chunkRangeConfig = 1;
            }
        } else {
            if (chunkRangeConfig > 0) {
                chunkRangeConfig--;
            }

            if (chunkRangeConfig == 0) {
                chunkRangeConfig = getRangeInChunks();
            }
        }

        if (oldChunkRange != chunkRangeConfig) {
            mOilFieldChunks.clear();

            activeOilFieldChunkKeys.clear();

            invalidateWorkAreaCache();
            syncWorkAreaData();
        }
    }

    public void toggleWorkArea() {
        showWorkArea = !showWorkArea;
        updateWorkAreaRendererRegistration();
        syncWorkAreaData();
    }

    public void syncWorkAreaData() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) {
            return;
        }

        TileEntity tile = (TileEntity) base;

        if (!tile.getWorldObj().isRemote) {
            tile.markDirty();
            base.issueTileUpdate();
        }
    }

    public void invalidateWorkAreaCache() {
        cachedBounds = null;
        cachedBoundsXDrill = Integer.MIN_VALUE;
        cachedBoundsZDrill = Integer.MIN_VALUE;
        cachedBoundsRange = Integer.MIN_VALUE;

        cachedWorkAreaBounds = null;
        cachedWorkAreaChunks = Collections.emptyList();
    }

    public void updateWorkAreaRendererRegistration() {
        WorkAreaProviderRegistry.setActive(this, showWorkArea);
    }
}
