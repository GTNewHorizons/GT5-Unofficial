package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.GTValues.VN;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_COMBUSTION_ENGINE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_COMBUSTION_ENGINE_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_COMBUSTION_ENGINE_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_COMBUSTION_ENGINE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.TURBINE_NEW;
import static gregtech.api.enums.Textures.BlockIcons.TURBINE_NEW_ACTIVE;
import static gregtech.api.interfaces.tileentity.IGregTechDeviceInformation.trueFalse;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTUtility.filterValidMTEs;
import static java.lang.Math.max;
import static java.lang.Math.min;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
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
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.ruling_0.materiallib.api.Material;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.IToolStats;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.material.MaterialUtils;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.objects.XSTR;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.RenderOverlay;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GTUtilityClient;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.common.items.MetaGeneratedTool01;
import gregtech.common.pollution.Pollution;

@IMetaTileEntity.SkipGenerateDescription
public abstract class MTEAirFilterBase extends MTEEnhancedMultiBlockBase<MTEAirFilterBase>
    implements ISurvivalConstructable, ICasingTextureProvider {

    // Formerly configurable values
    public static final int POLLUTION_THRESHOLD = 10000;
    public static final int PROGRESS_TIME = 200;
    public static final float BOOST_PER_FILTER = 2.0f;
    public static final float GLOBAL_MULTIPLIER = 30.0f;
    public static final float SCALING_FACTOR = 2.5f;
    public static final int USES_PER_FILTER = 30;
    public static final float MAINTENANCE_PENALTY_PERCENT = 10.0f;

    private static final Random RANDOM = new XSTR();

    protected float baseEff = 0;
    protected int multiTier = 0;
    protected int chunkIndex = 0;
    protected boolean hasPollution = false;
    protected int mode = 0; // 0 for processing chunks in order, 1 for processing chunks randomly
    protected int size; // current working size of the multi, max is 2*multiTier + 1
    protected boolean isFilterLoaded = false;
    protected int filterUsageRemaining = 0;
    protected int tickCounter = 0; // because we can't trust the world tick, it may be in a dim with eternal day, etc
    protected final List<RenderOverlay.OverlayTicket> overlayTickets = new ArrayList<>();
    private boolean mFormed;
    protected static final String STRUCTURE_PIECE_MAIN = "main";
    protected static final ClassValue<IStructureDefinition<MTEAirFilterBase>> STRUCTURE_DEFINITION = new ClassValue<>() {

        @Override
        protected IStructureDefinition<MTEAirFilterBase> computeValue(Class<?> type) {
            return StructureDefinition.<MTEAirFilterBase>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    transpose(
                        new String[][] { { "xxx", "xxx", "xxx" }, { "vmv", "m-m", "vmv" }, { "vmv", "m-m", "vmv" },
                            { "c~c", "ccc", "ccc" }, }))
                .addElement(
                    'c',
                    lazy(
                        x -> ofChain(
                            buildHatchAdder(MTEAirFilterBase.class).atLeast(Maintenance, InputBus, OutputBus, Energy)
                                .hint(1)
                                .casingIndex(x.getCasingIndex())
                                .build(),
                            ofBlock(GregTechAPI.sBlockCasingsNH, x.getCasingMeta()))))
                .addElement('x', lazy(x -> ofBlock(GregTechAPI.sBlockCasingsNH, x.getCasingMeta())))
                .addElement('v', lazy(x -> ofBlock(GregTechAPI.sBlockCasingsNH, x.getPipeMeta())))
                .addElement(
                    'm',
                    lazy(
                        x -> ofChain(
                            buildHatchAdder(MTEAirFilterBase.class).atLeast(Muffler)
                                .hint(2)
                                .casingIndex(x.getCasingIndex())
                                .build(),
                            ofBlock(GregTechAPI.sBlockCasingsNH, x.getCasingMeta()))))
                .build();
        }
    };

    @Override
    public final IStructureDefinition<MTEAirFilterBase> getStructureDefinition() {
        return STRUCTURE_DEFINITION.get(getClass());
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 1, 3, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 1, 3, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 1, 3, 0, errors)) return;
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    public MTEAirFilterBase(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
        usesTurbine = true;
    }

    public MTEAirFilterBase(String aName) {
        super(aName);
        usesTurbine = true;
    }

    public abstract long getEUt();

    public String getCasingString() {
        return switch (getCasingMeta()) {
            case 0 -> Casings.AirFilterTurbineCasing.getLocalizedName();
            case 3 -> Casings.AdvancedAirFilterTurbineCasing.getLocalizedName();
            case 5 -> Casings.SuperAirFilterTurbineCasing.getLocalizedName();
            default -> "fill a ticket on github if you read this";
        };
    }

    public String getPipeString() {
        return switch (getPipeMeta()) {
            case 1 -> Casings.AirFilterVentCasing.getLocalizedName();
            case 4 -> Casings.AdvancedAirFilterVentCasing.getLocalizedName();
            case 6 -> Casings.SuperAirFilterVentCasing.getLocalizedName();
            default -> "fill a ticket on github if you read this";
        };
    }

    private int getChunkSize() {
        return 2 * multiTier + 1;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.air_filter"))
            .addMarkdown(
                new ResourceLocation("gregtech", "air-filter"),
                ImmutableMap.<String, Object>builder()
                    .put("chunk_size", getChunkSize())
                    .put("global_multiplier", GLOBAL_MULTIPLIER)
                    .put("scaling_factor", SCALING_FACTOR)
                    .put("tier_bonus", getBonusByTier())
                    .put("eu_usage", getEUt())
                    .put("filter_lifespan", USES_PER_FILTER * PROGRESS_TIME / 20)
                    .put("boost_per_filter", BOOST_PER_FILTER)
                    .put("maint_penalty", MAINTENANCE_PENALTY_PERCENT)
                    .build())
            .beginStructureBlock(3, 4, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("9-22", getCasingString(), false)
            .addCasing("8", getPipeString(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addMufflerHatch("1-8", StatCollector.translateToLocal("gt.mbtt.structure.any_center_side_casing"), 2)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addOutputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .toolTipFinisher();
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
            OVERLAY_FRONT_COMBUSTION_ENGINE,
            OVERLAY_FRONT_COMBUSTION_ENGINE_GLOW,
            OVERLAY_FRONT_COMBUSTION_ENGINE_ACTIVE,
            OVERLAY_FRONT_COMBUSTION_ENGINE_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(getCasingIndex());
    }

    public abstract float getBonusByTier();

    public abstract int getCasingIndex();

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        if (aStack == null) return false;
        if (!(aStack.getItem() instanceof MetaGeneratedTool01 tool)) return false;
        if (aStack.getItemDamage() < 170 || aStack.getItemDamage() > 179) return false;

        IToolStats stats = tool.getToolStats(aStack);
        if (stats == null || stats.getSpeedMultiplier() <= 0) return false;

        Material material = MetaGeneratedTool.getPrimaryMaterialML(aStack);
        return material != null && MaterialUtils.toolSpeed(material) > 0;
    }

    private float getTurbineDamage(ItemStack aStack) {
        if (aStack == null || !(aStack.getItem() instanceof MetaGeneratedTool tool)) {
            return -1;
        }
        return tool.getToolCombatDamage(aStack);
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        // don't rotate it, it's cursed.
        return (d, r, f) -> d.offsetY == 0 && r.isNotRotated() && !f.isVerticallyFliped();
    }

    public int getPollutionCleaningRatePerTick(float turbineEff, float multiEff, boolean isRateBoosted) {
        return getPollutionCleaningRatePerSecond(turbineEff, multiEff, isRateBoosted) / 20;
    }

    public int getPollutionCleaningRatePerSecond(float turbineEff, float multiEff, boolean isRateBoosted) {
        long tVoltage = getMaxInputVoltage();
        byte tTier = (byte) max(1, GTUtility.getTier(tVoltage));
        int pollutionPerSecond = 0;
        for (MTEHatchMuffler tHatch : filterValidMTEs(mMufflerHatches)) {
            // applying scaling factor
            pollutionPerSecond += (int) GTUtility.powInt(SCALING_FACTOR, min(tTier, tHatch.mTier));
        }
        // apply the boost
        if (isRateBoosted) {
            pollutionPerSecond = (int) (pollutionPerSecond * BOOST_PER_FILTER);
        }
        // apply the rest of the coefs
        pollutionPerSecond = (int) (pollutionPerSecond * turbineEff * multiEff * getBonusByTier() * GLOBAL_MULTIPLIER);
        return pollutionPerSecond;
    }

    @NotNull
    @Override
    public CheckRecipeResult checkProcessing() {
        mEfficiencyIncrease = 10000;
        mEfficiency = 10000 - (getIdealStatus() - getRepairStatus()) * 1000;
        // check pollution for next cycle:
        hasPollution = getTotalPollution() >= POLLUTION_THRESHOLD;
        mMaxProgresstime = PROGRESS_TIME;
        mEUt = (int) -getEUt();
        if (!hasPollution) {
            return CheckRecipeResultRegistry.SUCCESSFUL;
        }

        ItemStack aStack = getControllerSlot();
        if (!isCorrectMachinePart(aStack)) {
            return CheckRecipeResultRegistry.NO_TURBINE_FOUND;
        }

        float damage = getTurbineDamage(aStack);
        if (damage == -1) {
            return CheckRecipeResultRegistry.NO_TURBINE_FOUND;
        }

        TurbineStatCalculator turbine = new TurbineStatCalculator((MetaGeneratedTool) aStack.getItem(), aStack);
        baseEff = turbine.getBaseEfficiency();
        tickCounter = 0; // resetting the counter in case of a power failure, etc

        // scan the inventory to search for filter if none has been loaded previously
        if (!isFilterLoaded) {
            ArrayList<ItemStack> tInputList = getStoredInputs();
            int tInputList_sS = tInputList.size();
            for (int i = 0; i < tInputList_sS - 1; i++) {
                for (int j = i + 1; j < tInputList_sS; j++) {
                    if (GTUtility.areStacksEqual(tInputList.get(i), tInputList.get(j))) {
                        if (tInputList.get(i).stackSize >= tInputList.get(j).stackSize) {
                            tInputList.remove(j--);
                            tInputList_sS = tInputList.size();
                        } else {
                            tInputList.remove(i--);
                            tInputList_sS = tInputList.size();
                            break;
                        }
                    }
                }
            }

            ItemStack[] tInputs = Arrays.copyOfRange(tInputList.toArray(new ItemStack[0]), 0, 2);
            if (!tInputList.isEmpty()) {
                ItemStack cleanFilter = getCleanFilter();
                for (ItemStack input : tInputs) {
                    if (GTUtility.areStacksEqual(input, cleanFilter, true)) {
                        input.stackSize -= 1;
                        updateSlots();
                        filterUsageRemaining = USES_PER_FILTER;
                        isFilterLoaded = true;
                        break;
                    }
                }
            }
        }

        // if a filter is loaded in
        if (isFilterLoaded) {

            // consume one use of the filter
            filterUsageRemaining -= 1;

            // when the filter finished its last usage, we give it back in dirty form.
            if (filterUsageRemaining == 0) {
                mOutputItems = new ItemStack[] { getDirtyFilter() };
                isFilterLoaded = false;
            } else {
                mOutputItems = null; // no return until the filter has been totally consumed
            }
        }

        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    // Cache the lookup, but return clean copies of the stacks each time
    private ItemStack cleanFilter, dirtyFilter;

    private ItemStack getCleanFilter() {
        if (cleanFilter == null) {
            if (Mods.NewHorizonsCoreMod.isModLoaded()) {
                cleanFilter = GTModHandler.getModItem(Mods.NewHorizonsCoreMod.ID, "AdsorptionFilter", 1, 0);
            }
            if (cleanFilter == null) {
                // fallback for dev environment
                cleanFilter = new ItemStack(Blocks.stone);
            }
        }
        return cleanFilter.copy();
    }

    private ItemStack getDirtyFilter() {
        if (dirtyFilter == null) {
            if (Mods.NewHorizonsCoreMod.isModLoaded()) {
                dirtyFilter = GTModHandler.getModItem(Mods.NewHorizonsCoreMod.ID, "AdsorptionFilterDirty", 1, 0);
            }
            if (dirtyFilter == null) {
                // fallback for dev environment
                dirtyFilter = new ItemStack(Blocks.cobblestone);
            }
        }
        return dirtyFilter.copy();
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("mode", mode); // running mode
        aNBT.setInteger("chunkIndex", chunkIndex); // chunk index when running in normal mode
        aNBT.setInteger("size", size); // working area
        aNBT.setBoolean("isFilterLoaded", isFilterLoaded);
        aNBT.setInteger("filterUsageRemaining", filterUsageRemaining);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        mode = aNBT.getInteger("mode");
        chunkIndex = aNBT.getInteger("chunkIndex");
        size = aNBT.getInteger("size");
        isFilterLoaded = aNBT.getBoolean("isFilterLoaded");
        filterUsageRemaining = aNBT.getInteger("filterUsageRemaining");
    }

    public void cleanPollution() {
        int cleaningRate = getPollutionCleaningRatePerSecond(baseEff, mEfficiency / 10000f, isFilterLoaded);
        if (cleaningRate > 0) {
            World world = this.getBaseMetaTileEntity()
                .getWorld();
            if (mode == 0) { // processing chunk normally
                removePollutionFromChunk(cleaningRate, world, chunkIndex);
                chunkIndex += 1;
                if (chunkIndex >= size * size) {
                    chunkIndex = 0;
                }
            } else { // process chunks randomly
                // list all the polluted chunks
                ArrayList<Integer> pollutedChunks = new ArrayList<>();
                for (int index = 0; index < size * size; index++) {
                    if (getPollutionInChunk(world, index) > 0) {
                        pollutedChunks.add(index);
                    }
                }
                // pick the chunk randomly
                if (!pollutedChunks.isEmpty()) {
                    int index = pollutedChunks.get(RANDOM.nextInt(pollutedChunks.size()));
                    removePollutionFromChunk(cleaningRate, world, index);
                }
            }
        }
    }

    protected final int getPollutionInChunk(World world, int chunkIndexIn) {
        final int xCoordMulti = this.getBaseMetaTileEntity()
            .getXCoord();
        final int zCoordMulti = this.getBaseMetaTileEntity()
            .getZCoord();
        final int chunkX = xCoordMulti - 16 * (size / 2 - chunkIndexIn % size) >> 4;
        final int chunkZ = zCoordMulti + 16 * (size / 2 - chunkIndexIn / size) >> 4;
        return Pollution.getPollution(world, chunkX, chunkZ);
    }

    protected final void removePollutionFromChunk(int amount, World world, int chunkIndexIn) {
        final int xCoordMulti = this.getBaseMetaTileEntity()
            .getXCoord();
        final int zCoordMulti = this.getBaseMetaTileEntity()
            .getZCoord();
        final int chunkX = xCoordMulti - 16 * (size / 2 - chunkIndexIn % size) >> 4;
        final int chunkZ = zCoordMulti + 16 * (size / 2 - chunkIndexIn / size) >> 4;
        Pollution.addPollution(world, chunkX, chunkZ, -amount);
    }

    public abstract int getPipeMeta();

    public abstract int getCasingMeta();

    @Override
    public void onPreTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (size == 0) { // here in case it's not set by NBT loading
            size = getChunkSize();
        }
        super.onPreTick(aBaseMetaTileEntity, aTick);
    }

    public int getTotalPollution() {
        int pollutionAmount = 0;
        World world = this.getBaseMetaTileEntity()
            .getWorld();
        for (int i = 0; i < size * size; i++) {
            pollutionAmount += getPollutionInChunk(world, i);

        }
        return pollutionAmount;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aTick % 200L == 0L) {
            // refresh casing on state change
            int Xpos = aBaseMetaTileEntity.getXCoord() + aBaseMetaTileEntity.getBackFacing().offsetX;
            int Ypos = aBaseMetaTileEntity.getYCoord() + 3;
            int Zpos = aBaseMetaTileEntity.getZCoord() + aBaseMetaTileEntity.getBackFacing().offsetZ;
            try {
                aBaseMetaTileEntity.getWorld()
                    .markBlockRangeForRenderUpdate(Xpos - 1, Ypos, Zpos - 1, Xpos + 1, Ypos, Zpos + 1);
            } catch (Exception ignored) {}
        }
        super.onPostTick(aBaseMetaTileEntity, aTick);
    }

    @Override
    public void onValueUpdate(byte aValue) {
        mFormed = aValue == 1;
        setTurbineOverlay();
    }

    @Override
    public void onRemoval() {
        super.onRemoval();
        if (getBaseMetaTileEntity().isClientSide()) GTUtilityClient.clearTurbineOverlay(overlayTickets);
    }

    @Override
    public byte getUpdateData() {
        return (byte) (mMachine ? 1 : 0);
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        setTurbineOverlay();
    }

    protected void setTurbineOverlay() {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (tile.isServerSide()) return;

        IIconContainer[] tTextures = getBaseMetaTileEntity().isActive() ? TURBINE_NEW_ACTIVE : TURBINE_NEW;

        int[] xyz = new int[3];
        ExtendedFacing ext = getExtendedFacing();
        ext.getWorldOffset(new int[] { 0, -3, 1 }, xyz);
        GTUtilityClient.setTurbineOverlay(
            tile.getWorld(),
            xyz[0] + tile.getXCoord(),
            xyz[1] + tile.getYCoord(),
            xyz[2] + tile.getZCoord(),
            getExtendedFacing().with(ForgeDirection.UP),
            tTextures,
            overlayTickets);
    }

    @Override
    public void onTextureUpdate() {
        setTurbineOverlay();
    }

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (tickCounter == 19 && hasPollution) {
            cleanPollution();
            tickCounter = 0;
        } else {
            tickCounter += 1;
        }
        return super.onRunningTick(aStack);
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        try {
            if (isCorrectMachinePart(aStack) && hasPollution) { // no pollution no damage
                return getBaseMetaTileEntity().getRandomNumber(2); // expected to be 0.5 damage in long term
            }
        } catch (Exception e) {
            /**/
        }
        return 0;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (!aPlayer.isSneaking()) { // change mode
            mode = mode == 1 ? 0 : 1;
            if (mode == 0) {
                chunkIndex = 0;
                aPlayer.addChatMessage(new ChatComponentTranslation("GT5U.chat.air_filter.normal"));
            } else {
                aPlayer.addChatMessage(new ChatComponentTranslation("GT5U.chat.air_filter.random"));
            }
        } else { // change radius on sneak
            if (size == 1) {
                size = getChunkSize();
            } else {
                size -= 2; // always get odd number
            }
            chunkIndex = 0;
            aPlayer.addChatMessage(new ChatComponentTranslation("GT5U.chat.air_filter.area", size, size));
        }
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.progress",
                new ChatComponentNumber(mProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(mMaxProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.energy",
                new ChatComponentNumber(getBaseMetaTileEntity().getStoredEU())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(getBaseMetaTileEntity().getEUCapacity())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.probably_uses", // negative EU triggers special EU consumption behavior. however it does
                                               // not produce power.
                new ChatComponentNumber(Math.abs(mEUt))
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.max_energy_income_tier",
                new ChatComponentNumber(getMaxInputVoltage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentText(VN[GTUtility.getTier(getMaxInputVoltage())])
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.problems_efficiency",
                new ChatComponentNumber(getIdealStatus() - getRepairStatus())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)),
                new ChatComponentNumber(mEfficiency / 100.0F).appendText(" %")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.air_filter.pollution_reduction",
                new ChatComponentNumber(getPollutionCleaningRatePerTick(baseEff, mEfficiency / 10000f, isFilterLoaded))
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(new ChatComponentTranslation("GT5U.infodata.air_filter.has_filter", trueFalse(isFilterLoaded)));
        info.add(
            new ChatComponentTranslation(
                "GT5U.infodata.air_filter.remaining_cycles",
                new ChatComponentNumber(filterUsageRemaining)));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.recipesDone.fmt",
                new ChatComponentNumber(recipesDone).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }
}
