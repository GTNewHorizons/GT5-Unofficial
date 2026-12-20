package goodgenerator.blocks.tileEntity.base;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.alignment.enumerable.Rotation.CLOCKWISE;
import static com.gtnewhorizon.structurelib.alignment.enumerable.Rotation.COUNTER_CLOCKWISE;
import static com.gtnewhorizon.structurelib.alignment.enumerable.Rotation.NORMAL;
import static com.gtnewhorizon.structurelib.alignment.enumerable.Rotation.UPSIDE_DOWN;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static gregtech.api.enums.Mods.GregTech;
import static gregtech.api.enums.Textures.BlockIcons.*;
import static gregtech.api.util.GTRecipeConstants.FUSION_THRESHOLD;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.filterByMTETier;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.validMTEList;
import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

import java.awt.Color;
import java.math.BigInteger;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL20;

import com.google.common.collect.ImmutableMap;
import com.google.common.primitives.Ints;
import com.gtnewhorizon.gtnhlib.client.model.wavefront.WavefrontVBOBuilder;
import com.gtnewhorizon.gtnhlib.client.renderer.postprocessing.I3DGeometryRenderer;
import com.gtnewhorizon.gtnhlib.client.renderer.postprocessing.PostProcessingManager;
import com.gtnewhorizon.gtnhlib.client.renderer.postprocessing.shaders.BloomShader;
import com.gtnewhorizon.gtnhlib.client.renderer.shader.ShaderProgram;
import com.gtnewhorizon.gtnhlib.client.renderer.vao.IVertexArrayObject;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.GTLoggers;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechDeviceInformation;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.EnergyHatch;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.HatchElementBuilder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.MTELargeFusionComputerGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.render.IMTERenderer;
import gregtech.common.render.shader.ShaderHandle;
import gregtech.common.render.shader.ShaderRecipe;
import gregtech.common.render.shader.Uniform;
import gregtech.common.render.shader.VertexAttribute;
import gregtech.common.tileentities.machines.IDualInputHatch;
import gregtech.common.tileentities.machines.multi.MTEFusionComputer;
import gregtech.common.tileentities.machines.multi.drone.MTEHatchDroneDownLink;
import io.netty.buffer.ByteBuf;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchWirelessMulti;
import tectech.thing.metaTileEntity.multi.base.INameFunction;
import tectech.thing.metaTileEntity.multi.base.IStatusFunction;
import tectech.thing.metaTileEntity.multi.base.LedStatus;
import tectech.thing.metaTileEntity.multi.base.Parameters;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;

public abstract class MTELargeFusionComputer extends TTMultiblockBase
    implements ISurvivalConstructable, IMTERenderer, I3DGeometryRenderer {

    // TODO remove after 2.9
    public Parameters.Group.ParameterIn batchSetting;

    /** Name of the batch setting */
    public static final INameFunction<MTELargeFusionComputer> BATCH_SETTING_NAME = (base,
        p) -> translateToLocal("batch_mode.cfgi.0"); // Batch size
    /** Status of the batch setting */
    public static final IStatusFunction<MTELargeFusionComputer> BATCH_STATUS = (base, p) -> LedStatus
        .fromLimitsInclusiveOuterBoundary(p.get(), 1, 0, 32, 128);

    public static final String MAIN_NAME = "largeFusion";
    public static final int M = 1_000_000;
    private static final int MAX_ENERGY_HATCHES = 32;
    private static final Knob<Integer> ENERGY_HATCH_COUNT = Knob
        .ofInt(Knobs.ENERGY_HATCH_COUNT.id, 1, MAX_ENERGY_HATCHES)
        .countOf(Knobs.ENERGY_HATCH);
    public GTRecipe lastRecipe;
    public int para;
    /** The parent spec of the large fusion computers. Each child spec adds the overclock factors. */
    protected static final MachineSpec<MTELargeFusionComputer> PARENT_SPEC = MachineSpec
        .builder(MTELargeFusionComputer.class)
        .withoutEnergyHatches()
        .knob(Knobs.ENERGY_HATCH, MTELargeFusionComputer::getBestEnergyHatch)
        .knob(ENERGY_HATCH_COUNT, MTELargeFusionComputer::countEnergyHatches)
        .knob(MTEFusionComputer.RUNNING_ON_LOAD, machine -> machine.mRunningOnLoad)
        .voltage("gregtech.spec.fusion.voltage", (machine, knobs) -> GTValues.V[machine.tier()])
        .amperage((machine, knobs) -> machine.getSingleHatchPower() * MAX_ENERGY_HATCHES / GTValues.V[machine.tier()])
        .unlimitedTierSkips()
        .pinParallelBudget()
        .recipeRule("gregtech.spec.fusion.max_overclocks", (machine, knobs, calculator, recipe) -> {
            // the overclock of the Mark V runs at the largest int EU/t, which is below the UEV voltage
            final OverclockCalculator overclock = calculator.setEUt(Ints.saturatedCast(GTValues.V[machine.tier()]));
            return MTEFusionComputer.limitOverclocksToFusionTier(machine.tier(), overclock, recipe);
        })
        .recipeRule(
            "goodgenerator.spec.large_fusion.parallels",
            (machine, knobs, calculator, recipe) -> calculator.setParallel(
                machine.getMaxPara() * machine.extraPara(recipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L))))
        .when(
            MTEFusionComputer.RUNNING_ON_LOAD,
            false,
            stats -> stats.requires("gregtech.spec.fusion.startup", MTELargeFusionComputer::checkStartupPower))
        .requires(
            "goodgenerator.spec.large_fusion.recipe_voltage",
            (machine, knobs, recipe) -> recipe.mEUt > GTValues.V[machine.tier()]
                ? CheckRecipeResultRegistry.insufficientPower(recipe.mEUt)
                : CheckRecipeResultRegistry.SUCCESSFUL)
        .catalyst(
            MTELargeFusionComputer::createCatalystKnobs,
            machine -> MTEFusionComputer.getFusionTierLabel(machine.tier()))
        .buildParent();
    public static final MachineSpec<MTELargeFusionComputer> SPEC = MachineSpec
        .builder(MTELargeFusionComputer.class, PARENT_SPEC)
        .overclockFactors(2, 2)
        .build();
    private static final ClassValue<IStructureDefinition<MTELargeFusionComputer>> STRUCTURE_DEFINITION = new ClassValue<>() {

        @Override
        protected IStructureDefinition<MTELargeFusionComputer> computeValue(Class<?> type) {
            return StructureDefinition.<MTELargeFusionComputer>builder()
                .addShape(MAIN_NAME, transpose(new String[][] { L0, L1, L2, L3, L2, L1, L0 }))
                .addElement('H', lazy(x -> ofBlock(x.getCoilBlock(), x.getCoilMeta())))
                .addElement('C', lazy(x -> ofBlock(x.getCasingBlock(), x.getCasingMeta())))
                .addElement('B', lazy(MTELargeFusionComputer::glassElement))
                .addElement(
                    'I',
                    lazy(
                        x -> HatchElementBuilder.<MTELargeFusionComputer>builder()
                            .atLeast(
                                gregtech.api.enums.HatchElement.InputHatch
                                    // Input Bus for crib support
                                    .or(gregtech.api.enums.HatchElement.InputBus),
                                gregtech.api.enums.HatchElement.OutputHatch)
                            .casingIndex(x.textureIndex())
                            .hint(1)
                            .buildAndChain(x.glassElement())))
                .addElement(
                    'E',
                    lazy(
                        x -> HatchElementBuilder.<MTELargeFusionComputer>builder()
                            .anyOf(
                                gregtech.api.enums.HatchElement.MultiAmpEnergy
                                    .or(gregtech.api.enums.HatchElement.Energy))
                            .adder(MTELargeFusionComputer::addEnergyInjector)
                            .casingIndex(x.textureIndex())
                            .hatchItemFilterAnd(x2 -> filterByMTETier(x2.tier(), Integer.MAX_VALUE))
                            .hint(2)
                            .buildAndChain(ofBlock(x.getCasingBlock(), x.getCasingMeta()))))
                .addElement('F', lazy(x -> ofFrame(x.getFrameBox())))
                .addElement(
                    'D',
                    lazy(
                        x -> buildHatchAdder(MTELargeFusionComputer.class).adder(MTELargeFusionComputer::addDroneHatch)
                            .hatchId(9401)
                            .casingIndex(x.textureIndex())
                            .hint(3)
                            .buildAndChain(ofBlock(x.getCasingBlock(), x.getCasingMeta()))))
                .build();
        }
    };

    static {
        setCasingTextureForId(
            52,
            TextureFactory.of(
                TextureFactory.builder()
                    .addIcon(MACHINE_CASING_FUSION_GLASS_YELLOW)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(MACHINE_CASING_FUSION_GLASS_YELLOW_GLOW)
                    .extFacing()
                    .glow()
                    .build()));
    }

    public MTELargeFusionComputer(String name) {
        super(name);
        useLongPower = true;
    }

    public MTELargeFusionComputer(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
        useLongPower = true;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        final OverclockCalculator catalystCalculator = createCalculator(createCatalystKnobs());
        // spotless:off
        tt.addMachineType(translateToLocal("gt.mbtt.machine_type.fusion_reactor"))
            .addMarkdown(
                new ResourceLocation("gregtech", "large-fusion-computer"),
                ImmutableMap.<String, Object>builder()
                    .put("power", getSingleHatchPower())
                    .put("capacity", capableStartupCanonical() / MAX_ENERGY_HATCHES)
                    .put("tier", tier())
                    .put("base_para", getMaxPara())
                    .put("per_tier_para", getMaxPara())
                    .put("eu_per_oc", catalystCalculator.getEUtIncreasePerOC())
                    .put("time_per_oc", catalystCalculator.getDurationDecreasePerOC())
                    .build())
            .addSupportMultiAmp()
            .beginStructureBlock(47, 7, 47, false)
            .addController(translateToLocal("gt.mbtt.structure.middle_center_4th_layer"))
            .addCasing("1662-1695", new ItemStack(getCasingBlock(), 1, getCasingMeta()).getDisplayName(), false)
            .addCasing("560", new ItemStack(getCoilBlock(), 1, getCoilMeta()).getDisplayName(), false)
            .addCasing("128", OrePrefixes.frameGt.getLocalizedNameForItem(getFrameBox()), false)
            .addCasing("63-93", new ItemStack(getGlassBlock(), 1, getGlassMeta()).getDisplayName(), false)
            .addEnergyHatch("1-32", StatCollector.translateToLocalFormatted("gt.mbtt.structure.specific_casings_on_each_curve", GTValues.VN[tier()]), 2)
            .addInputHatch("1+", translateToLocal("gt.mbtt.structure.specific_glass_on_each_side"), 1)
            .addOutputHatch("1+", translateToLocal("gt.mbtt.structure.specific_glass_on_each_side"), 1)
            .addStructureInfo("")
            .addStructureFooter(translateToLocal("gt.mbtt.structure.supports_crafting_input_buffers"))
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    /**
     * Sets the tier of the fusion reactor and the required (energy) hatch tier
     */
    private KnobValues createCatalystKnobs() {
        final EnergyHatch hatch = Knobs.ENERGY_HATCH.values()
            .stream()
            .filter(registered -> registered.tier() == tier() && !registered.isExotic())
            .findFirst()
            .orElseThrow();
        return new KnobValues().with(Knobs.ENERGY_HATCH, hatch)
            .with(ENERGY_HATCH_COUNT, MAX_ENERGY_HATCHES)
            .with(MTEFusionComputer.RUNNING_ON_LOAD, false);
    }

    private static CheckRecipeResult checkStartupPower(MTELargeFusionComputer machine, KnobValues knobs,
        GTRecipe recipe) {
        final long startupPower = recipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L);
        return startupPower > machine.computeEUCapacity(knobs.get(ENERGY_HATCH_COUNT))
            ? CheckRecipeResultRegistry.insufficientStartupPower(BigInteger.valueOf(startupPower))
            : CheckRecipeResultRegistry.SUCCESSFUL;
    }

    public abstract int tier();

    @Override
    public long maxEUStore() {
        return computeEUCapacity(mEnergyHatches.size() + eEnergyMulti.size());
    }

    private long computeEUCapacity(int energyHatches) {
        return capableStartupCanonical() * Math.min(MAX_ENERGY_HATCHES, energyHatches) / MAX_ENERGY_HATCHES;
    }

    /**
     * Unlike {@link #maxEUStore()}, this provides theoretical limit of startup EU, without considering the amount of
     * hatches nor the room for extra energy. Intended for simulation.
     */
    public abstract long capableStartupCanonical();

    public abstract Block getCasingBlock();

    public abstract int getCasingMeta();

    public abstract Block getCoilBlock();

    public abstract int getCoilMeta();

    public abstract Block getGlassBlock();

    public abstract int getGlassMeta();

    public Block getGlassBlock2() {
        return null;
    }

    public int getGlassMeta2() {
        return 0;
    }

    private IStructureElement<MTELargeFusionComputer> glassElement() {
        Block glass = getGlassBlock();
        Block glass2 = getGlassBlock2();
        if (glass2 != null) {
            return ofChain(ofBlock(glass, getGlassMeta()), ofBlock(glass2, getGlassMeta2()));
        }
        return ofBlock(glass, getGlassMeta());
    }

    public abstract Materials getFrameBox();

    public int getMaxPara() {
        return 64;
    }

    public abstract int extraPara(long startEnergy);

    public int textureIndex() {
        return 53;
    }

    public abstract ITexture getTextureOverlay();

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        shouldRender = !aNBT.hasKey("shouldRender") || aNBT.getBoolean("shouldRender");
        // Migration code
        if (lEUt > 0) {
            lEUt = -lEUt;
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setBoolean("shouldRender", shouldRender);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        this.eEnergyMulti.clear();
        if (!checkPiece(MAIN_NAME, 23, 3, 40, errors)) return;
        checkHasInputHatch(errors);
        checkHasOutputHatch(errors);
        checkHasAnyEnergy(errors);
    }

    @Override
    public boolean onWireCutterRightClick(ForgeDirection side, ForgeDirection wrenchingSide, EntityPlayer aPlayer,
        float aX, float aY, float aZ, ItemStack aTool) {
        if (getMaxBatchSize() == 1) {
            parametrization.trySetParameters(batchSetting.hatchId(), batchSetting.parameterId(), 128);
            GTUtility.sendChatTrans(aPlayer, "GT5U.chat.machine.batch_mode.enable");
        } else {
            parametrization.trySetParameters(batchSetting.hatchId(), batchSetting.parameterId(), 1);
            GTUtility.sendChatTrans(aPlayer, "GT5U.chat.machine.batch_mode.disable");
        }
        return true;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        shouldRender = !shouldRender;
        getBaseMetaTileEntity().issueTileUpdate();
        GTUtility.sendChatTrans(aPlayer, "GT5U.machines.animations." + (shouldRender ? "enabled" : "disabled"));
    }

    @Override
    public void construct(ItemStack itemStack, boolean b) {
        buildPiece(MAIN_NAME, itemStack, b, 23, 3, 40);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);
        return survivalBuildPiece(MAIN_NAME, stackSize, 23, 3, 40, realBudget, env, false, true);
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide()) {
            mTotalRunTime++;
            if (mEfficiency < 0) mEfficiency = 0;
            if (mRunningOnLoad && checkStructure(true, aBaseMetaTileEntity)) {
                checkRecipe();
            }
            if (mUpdated) {
                mUpdate = 50;
                mUpdated = false;
            }
            if (--mUpdate == 0 || --mStartUpCheck == 0
                || cyclicUpdate_EM()
                || aBaseMetaTileEntity.hasWorkJustBeenEnabled()) {
                if (mUpdate <= -1000) {
                    mUpdate = 5000;
                }
                checkStructure(true, aBaseMetaTileEntity);
            }
            if (mStartUpCheck < 0) {
                if (mMachine) {
                    if (aBaseMetaTileEntity.getStoredEU() <= 0 && mMaxProgresstime > 0) {
                        stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                    }

                    long energyLimit = getSingleHatchPower();
                    List<MTEHatch> hatches = getExoticAndNormalEnergyHatchList();
                    for (MTEHatch hatch : validMTEList(hatches)) {
                        long consumableEnergy = Math.min(hatch.getEUVar(), energyLimit);
                        long receivedEnergy = Math
                            .min(consumableEnergy, maxEUStore() - aBaseMetaTileEntity.getStoredEU());
                        if (receivedEnergy > 0) {
                            hatch.getBaseMetaTileEntity()
                                .decreaseStoredEnergyUnits(receivedEnergy, false);
                            aBaseMetaTileEntity.increaseStoredEnergyUnits(receivedEnergy, true);
                        }
                    }

                    if (mMaxProgresstime > 0) {
                        this.getBaseMetaTileEntity()
                            .decreaseStoredEnergyUnits(-lEUt, true);
                        if (mMaxProgresstime > 0 && ++mProgresstime >= mMaxProgresstime) {
                            if (mOutputItems != null) addItemOutputs(mOutputItems);
                            if (mOutputFluids != null)
                                for (FluidStack tStack : mOutputFluids) if (tStack != null) addOutput(tStack);
                            mEfficiency = Math
                                .max(0, Math.min(mEfficiency + mEfficiencyIncrease, getMaxEfficiency(mInventory[1])));
                            mOutputItems = null;
                            mOutputFluids = null;
                            mProgresstime = 0;
                            mMaxProgresstime = 0;
                            mEfficiencyIncrease = 0;
                            recipesDone += Math.max(processingLogic.getCurrentParallels(), lastParallel);
                            mLastWorkingTick = mTotalRunTime;
                            para = 0;
                            if (aBaseMetaTileEntity.isAllowedToWork()) checkRecipe();
                        }
                    } else {
                        if (aTick % 100 == 0 || aBaseMetaTileEntity.hasWorkJustBeenEnabled()
                            || aBaseMetaTileEntity.hasInventoryBeenModified()) {
                            turnCasingActive(mMaxProgresstime > 0);
                            if (aBaseMetaTileEntity.isAllowedToWork()) {
                                if (checkRecipe()) {
                                    if (aBaseMetaTileEntity.getStoredEU()
                                        < this.lastRecipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L) + this.lEUt) {
                                        mMaxProgresstime = 0;
                                        turnCasingActive(false);
                                        stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                                    }
                                    getBaseMetaTileEntity().decreaseStoredEnergyUnits(
                                        this.lastRecipe.getMetadataOrDefault(FUSION_THRESHOLD, 0L) + this.lEUt,
                                        false);
                                }
                            }
                            if (mMaxProgresstime <= 0) mEfficiency = Math.max(0, mEfficiency - 1000);
                        }
                    }
                } else if (aBaseMetaTileEntity.isAllowedToWork()) {
                    turnCasingActive(false);
                    this.lastRecipe = null;
                    stopMachine(ShutDownReasonRegistry.STRUCTURE_INCOMPLETE);
                }
            }
            setErrorDisplayID((getErrorDisplayID() & ~127) | (mMachine ? 0 : 64));
            aBaseMetaTileEntity.setActive(mMaxProgresstime > 0);
        }
    }

    @Override
    public void onClientSoundStateChanged() {
        doActivitySound(getActivitySoundLoop());
    }

    /**
     * @return The power one hatch can deliver to the reactor
     */
    protected long getSingleHatchPower() {
        return GTValues.V[tier()] * getMaxPara() * extraPara(100) / MAX_ENERGY_HATCHES;
    }

    public boolean turnCasingActive(boolean status) {
        if (this.mEnergyHatches != null) {
            for (MTEHatchEnergy hatch : this.mEnergyHatches) {
                hatch.updateTexture(status ? 52 : 53);
            }
        }
        if (this.eEnergyMulti != null) {
            for (MTEHatchEnergyMulti hatch : this.eEnergyMulti) {
                hatch.updateTexture(status ? 52 : 53);
            }
        }
        if (this.mOutputHatches != null) {
            for (MTEHatchOutput hatch : this.mOutputHatches) {
                hatch.updateTexture(status ? 52 : 53);
            }
        }
        if (this.mInputHatches != null) {
            for (MTEHatchInput hatch : this.mInputHatches) {
                hatch.updateTexture(status ? 52 : 53);
            }
        }
        if (this.mDualInputHatches != null) {
            for (IDualInputHatch hatch : this.mDualInputHatches) {
                hatch.updateTexture(status ? 52 : 53);
            }
        }
        return true;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) return new ITexture[] { TextureFactory.builder()
            .addIcon(MACHINE_CASING_FUSION_GLASS)
            .extFacing()
            .build(), getTextureOverlay() };
        if (aActive) return new ITexture[] { getCasingTextureForId(52) };
        return new ITexture[] { TextureFactory.builder()
            .addIcon(MACHINE_CASING_FUSION_GLASS)
            .extFacing()
            .build() };
    }

    @Override
    public void onMachineBlockUpdate() {
        mUpdate = 100;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.fusionRecipes;
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -2;
    }

    // `powerPanelMaxParallel` doesn't apply to the fusion reactor
    @Override
    protected int getPowerPanelParallelLimit() {
        return Integer.MAX_VALUE;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected ParallelHelper createParallelHelper(@NotNull GTRecipe recipe) {
                // When the fusion first loads and is still processing, it does the recipe check without consuming.
                return super.createParallelHelper(recipe).setConsumption(!mRunningOnLoad);
            }

            @NotNull
            @Override
            public CheckRecipeResult process() {
                CheckRecipeResult result = super.process();
                if (mRunningOnLoad) mRunningOnLoad = false;
                turnCasingActive(result.wasSuccessful());
                if (result.wasSuccessful()) {
                    MTELargeFusionComputer.this.lastRecipe = lastRecipe;
                } else {
                    MTELargeFusionComputer.this.lastRecipe = null;
                }
                para = getCurrentParallels();
                return result;
            }
        };
    }

    public int getChunkX() {
        return getBaseMetaTileEntity().getXCoord() >> 4;
    }

    public int getChunkZ() {
        return getBaseMetaTileEntity().getZCoord() >> 4;
    }

    private boolean addEnergyInjector(IGregTechTileEntity aBaseMetaTileEntity, int aBaseCasingIndex) {
        IMetaTileEntity aMetaTileEntity = aBaseMetaTileEntity.getMetaTileEntity();
        switch (aMetaTileEntity) {
            case null -> {
                return false;
            }
            case MTEHatchEnergy tHatch -> {
                if (tHatch.getTierForStructure() < tier()) return false;
                tHatch.updateTexture(aBaseCasingIndex);
                return mEnergyHatches.add(tHatch);
            }
            case MTEHatchEnergyMulti tHatch -> {
                if (tHatch.getClass() != MTEHatchEnergyMulti.class
                    && !(tHatch instanceof MTEHatchWirelessMulti)) {
                    return false;
                }
                if (tHatch.getTierForStructure() < tier()) return false;
                tHatch.updateTexture(aBaseCasingIndex);
                return eEnergyMulti.add(tHatch);
            }
            default -> {
            }
        }
        return false;
    }

    private boolean addDroneHatch(IGregTechTileEntity aBaseMetaTileEntity, int aBaseCasingIndex) {
        if (aBaseMetaTileEntity == null) return false;
        IMetaTileEntity aMetaTileEntity = aBaseMetaTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;
        if (!(aMetaTileEntity instanceof MTEHatchDroneDownLink tHatch)) return false;
        tHatch.updateTexture(aBaseCasingIndex);
        return addToMachineList(aBaseMetaTileEntity, aBaseCasingIndex);
    }

    @Override
    public IStructureDefinition<MTELargeFusionComputer> getStructure_EM() {
        return STRUCTURE_DEFINITION.get(getClass());
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_FUSION_LOOP;
    }

    @Override
    public String[] getInfoData() {
        IGregTechTileEntity baseMetaTileEntity = getBaseMetaTileEntity();
        String tier = switch (tier()) {
            case 6 -> EnumChatFormatting.RED + "I" + EnumChatFormatting.RESET;
            case 7 -> EnumChatFormatting.RED + "II" + EnumChatFormatting.RESET;
            case 8 -> EnumChatFormatting.RED + "III" + EnumChatFormatting.RESET;
            case 9 -> EnumChatFormatting.RED + "IV" + EnumChatFormatting.RESET;
            default -> EnumChatFormatting.GOLD + "V" + EnumChatFormatting.RESET;
        };
        double plasmaOut = 0;
        if (mMaxProgresstime > 0) plasmaOut = (double) mOutputFluids[0].amount / mMaxProgresstime;

        return new String[] { IGregTechDeviceInformation.encode("gg.infodata.fusion.header", tier),
            IGregTechDeviceInformation.encode("gg.infodata.fusion.parallel", formatNumber(this.para)),
            IGregTechDeviceInformation.encode("gg.infodata.fusion.req", formatNumber(-lEUt)),
            IGregTechDeviceInformation.encode(
                "GT5U.multiblock.energy.fmt",
                formatNumber(baseMetaTileEntity != null ? baseMetaTileEntity.getStoredEU() : 0),
                formatNumber(maxEUStore())),
            IGregTechDeviceInformation.encode("gg.infodata.fusion.plasma", formatNumber(plasmaOut)),
            IGregTechDeviceInformation.encode("GT5U.multiblock.recipesDone.fmt", formatNumber(recipesDone)) };
    }

    @Override
    protected void parametersInstantiation_EM() {
        batchSetting = parametrization.getGroup(9, false)
            .makeInParameter(1, 1, BATCH_SETTING_NAME, BATCH_STATUS);
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public boolean getDefaultBatchMode() {
        return true;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    private boolean shouldRender = true;
    private static boolean renderInitialized;
    private static IVertexArrayObject ring;

    private static ShaderHandle ringShader;

    private static final Matrix4f ringMatrix = new Matrix4f();

    private static final ShaderRecipe FUSION = ShaderRecipe.of(GregTech.resourceDomain, "foundry")
        .required("u_Color")
        .modelUniform("u_ModelMatrix")
        .attribute("a_Position", VertexAttribute.POSITION);

    private static final Uniform RING_COLOR = FUSION.uniform("u_Color");

    private static final Color color = new Color(132, 255, 255);
    private static final float hdrMultiplier = 12 / 255f;

    private ExtendedFacing cachedRingRenderFacing;

    public static void reloadRender() {
        renderInitialized = false;
        releaseRender();
        // spotless:off
        ringShader = FUSION.bake();
        if (!ringShader.isValid()) {
            GTLoggers.GT_FML_LOGGER.error("Failed to initialize compact fusion shader");
            releaseRender();
            return;
        }

        try {
            final ResourceLocation model = new ResourceLocation(
                GregTech.resourceDomain,
                "textures/model/compact_fusion_ring.obj"
            );
            ring = WavefrontVBOBuilder.compileToVBO(model, ringShader.vertexFormat());
        } catch (RuntimeException e) {
            GTLoggers.GT_FML_LOGGER.error("Failed to load compact fusion ring model", e);
            releaseRender();
            return;
        }

        renderInitialized = true;
        // spotless:on
    }

    private static void releaseRender() {
        if (ringShader != null) {
            ringShader.release();
            ringShader = null;
        }
        if (ring != null) {
            ring.delete();
            ring = null;
        }
    }

    @Override
    public void renderTESR(double x, double y, double z, float timeSinceLastTick) {
        if (!shouldRender || !getBaseMetaTileEntity().isActive()) {
            cachedRingRenderFacing = null;
            return;
        }

        if (!renderInitialized) return;

        ExtendedFacing facing = getExtendedFacing();
        if (cachedRingRenderFacing == null) cachedRingRenderFacing = facing;
        if (cachedRingRenderFacing != facing) return;

        ForgeDirection dir = getDirection();
        PostProcessingManager.getInstance()
            .addDelayedRenderer(
                this,
                x + 0.5f + dir.offsetX * 17,
                y + 0.5f + dir.offsetY * 17,
                z + 0.5f + dir.offsetZ * 17);
    }

    @Override
    public void render(Object none) {
        renderRing(false);

        BloomShader.getInstance()
            .bindFramebuffer();

        renderRing(true);

        BloomShader.unbind();
        ShaderProgram.clear();
    }

    private void renderRing(boolean bloom) {
        if (bloom) {
            renderStandardRing(
                color.getRed() * hdrMultiplier,
                color.getGreen() * hdrMultiplier,
                color.getBlue() * hdrMultiplier);
        } else {
            renderStandardRing(0, 0, 0);
        }
    }

    private void renderStandardRing(float red, float green, float blue) {
        ForgeDirection dir = getDirection();
        Rotation rot = getRotation();
        ringShader.use();
        GL20.glUniform3f(ringShader.loc(RING_COLOR), red, green, blue);
        ringMatrix.identity();
        if ((dir == UP && (rot == NORMAL || rot == UPSIDE_DOWN))
            || (dir == DOWN && (rot == NORMAL || rot == UPSIDE_DOWN))
            || (dir == WEST && (rot == COUNTER_CLOCKWISE || rot == CLOCKWISE))
            || (dir == EAST && (rot == COUNTER_CLOCKWISE || rot == CLOCKWISE)))
            ringMatrix.rotateX((float) Math.toRadians(90));
        if ((dir == UP && (rot == COUNTER_CLOCKWISE || rot == CLOCKWISE))
            || (dir == DOWN && (rot == COUNTER_CLOCKWISE || rot == CLOCKWISE))
            || (dir == NORTH && (rot == COUNTER_CLOCKWISE || rot == CLOCKWISE))
            || (dir == SOUTH && (rot == COUNTER_CLOCKWISE || rot == CLOCKWISE)))
            ringMatrix.rotateZ((float) Math.toRadians(90));
        ringShader.uploadModel(ringMatrix);
        ring.render();
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        ForgeDirection dir = getDirection();
        int cx = x + dir.offsetX * 17, cy = y + dir.offsetY * 17, cz = z + dir.offsetZ * 17;
        return AxisAlignedBB.getBoundingBox(cx - 23, cy - 23, cz - 23, cx + 24, cy + 24, cz + 24);
    }

    @Override
    public double getMaxRenderDistanceSquared() {
        return 16384.0D;
    }

    @Override
    public void writeToStream(ByteBuf buffer) {
        super.writeToStream(buffer);
        buffer.writeBoolean(shouldRender);
    }

    @Override
    public void readFromStream(ByteBuf buffer) {
        super.readFromStream(buffer);
        shouldRender = buffer.readBoolean();
    }

    public static final String[] L0 = { "                                               ",
        "                                               ", "                    FCCCCCF                    ",
        "                    FCIBICF                    ", "                    FCCCCCF                    ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "  FFF                                     FFF  ",
        "  CCC                                     CCC  ", "  CIC                                     CIC  ",
        "  CBC                                     CBC  ", "  CIC                                     CIC  ",
        "  CCC                                     CCC  ", "  FFF                                     FFF  ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                                               ",
        "                                               ", "                    FCCCCCF                    ",
        "                    FCIBICF                    ", "                    FCCCCCF                    ",
        "                                               ", "                                               ", };

    public static final String[] L1 = { "                                               ",
        "                    FCBBBCF                    ", "                   CC     CC                   ",
        "                CCCCC     CCCCC                ", "              CCCCCCC     CCCCCCC              ",
        "            CCCCCCC FCBBBCF CCCCCCC            ", "           CCCCC               CCCCC           ",
        "          CCCC                   CCCC          ", "         CCC                       CCC         ",
        "        CCC                         CCC        ", "       CCC                           CCC       ",
        "      CCC                             CCC      ", "     CCC                               CCC     ",
        "     CCC                               CCC     ", "    CCC                                 CCC    ",
        "    CCC                                 CCC    ", "   CCC                                   CCC   ",
        "   CCC                                   CCC   ", "   CCC                                   CCC   ",
        "  CCC                                     CCC  ", " FCCCF                                   FCCCF ",
        " C   C                                   C   C ", " B   B                                   B   B ",
        " B   B                                   B   B ", " B   B                                   B   B ",
        " C   C                                   C   C ", " FCCCF                                   FCCCF ",
        "  CCC                                     CCC  ", "   CCC                                   CCC   ",
        "   CCC                                   CCC   ", "   CCC                                   CCC   ",
        "    CCC                                 CCC    ", "    CCC                                 CCC    ",
        "     CCC                               CCC     ", "     CCC                               CCC     ",
        "      CCC                             CCC      ", "       CCC                           CCC       ",
        "        CCC                         CCC        ", "         CCC                       CCC         ",
        "          CCCC                   CCCC          ", "           CCCCC               CCCCC           ",
        "            CCCCCCC FCBBBCF CCCCCCC            ", "              CCCCCCC     CCCCCCC              ",
        "                CCCCC     CCCCC                ", "                   CC     CC                   ",
        "                    FCBBBCF                    ", "                                               ", };

    public static final String[] L2 = { "                    FCCCCCF                    ",
        "                   CC     CC                   ", "                CCCCC     CCCCC                ",
        "              CCCCCHHHHHHHHHCCCCC              ", "            CCCCHHHCC     CCHHHCCCC            ",
        "           CCCHHCCCCC     CCCCCHHCCC           ", "          ECHHCCCCC FCCCCCF CCCCCHHCE          ",
        "         CCHCCCC               CCCCHCC         ", "        CCHCCC                   CCCHCC        ",
        "       CCHCE                       ECHCC       ", "      ECHCC                         CCHCE      ",
        "     CCHCE                           ECHCC     ", "    CCHCC                             CCHCC    ",
        "    CCHCC                             CCHCC    ", "   CCHCC                               CCHCC   ",
        "   CCHCC                               CCHCC   ", "  CCHCC                                 CCHCC  ",
        "  CCHCC                                 CCHCC  ", "  CCHCC                                 CCHCC  ",
        " CCHCC                                   CCHCC ", "FCCHCCF                                 FCCHCCF",
        "C  H  C                                 C  H  C", "C  H  C                                 C  H  C",
        "C  H  C                                 C  H  C", "C  H  C                                 C  H  C",
        "C  H  C                                 C  H  C", "FCCHCCF                                 FCCHCCF",
        " CCHCC                                   CCHCC ", "  CCHCC                                 CCHCC  ",
        "  CCHCC                                 CCHCC  ", "  CCHCC                                 CCHCC  ",
        "   CCHCC                               CCHCC   ", "   CCHCC                               CCHCC   ",
        "    CCHCC                             CCHCC    ", "    CCHCC                             CCHCC    ",
        "     CCHCE                           ECHCC     ", "      ECHCC                         CCHCE      ",
        "       CCHCE                       ECHCC       ", "        CCHCCC                   CCCHCC        ",
        "         CCHCCCC               CCCCHCC         ", "          ECHHCCCCC FCCDCCF CCCCCHHCE          ",
        "           CCCHHCCCCC     CCCCCHHCCC           ", "            CCCCHHHCC     CCHHHCCCC            ",
        "              CCCCCHHHHHHHHHCCCCC              ", "                CCCCC     CCCCC                ",
        "                   CC     CC                   ", "                    FCCCCCF                    ", };

    public static final String[] L3 = { "                    FCIBICF                    ",
        "                   CC     CC                   ", "                CCCHHHHHHHHHCCC                ",
        "              CCHHHHHHHHHHHHHHHCC              ", "            CCHHHHHHHHHHHHHHHHHHHCC            ",
        "           CHHHHHHHCC     CCHHHHHHHC           ", "          CHHHHHCCC FCIBICF CCCHHHHHC          ",
        "         CHHHHCC               CCHHHHC         ", "        CHHHCC                   CCHHHC        ",
        "       CHHHC                       CHHHC       ", "      CHHHC                         CHHHC      ",
        "     CHHHC                           CHHHC     ", "    CHHHC                             CHHHC    ",
        "    CHHHC                             CHHHC    ", "   CHHHC                               CHHHC   ",
        "   CHHHC                               CHHHC   ", "  CHHHC                                 CHHHC  ",
        "  CHHHC                                 CHHHC  ", "  CHHHC                                 CHHHC  ",
        " CHHHC                                   CHHHC ", "FCHHHCF                                 FCHHHCF",
        "C HHH C                                 C HHH C", "I HHH I                                 I HHH I",
        "B HHH B                                 B HHH B", "I HHH I                                 I HHH I",
        "C HHH C                                 C HHH C", "FCHHHCF                                 FCHHHCF",
        " CHHHC                                   CHHHC ", "  CHHHC                                 CHHHC  ",
        "  CHHHC                                 CHHHC  ", "  CHHHC                                 CHHHC  ",
        "   CHHHC                               CHHHC   ", "   CHHHC                               CHHHC   ",
        "    CHHHC                             CHHHC    ", "    CHHHC                             CHHHC    ",
        "     CHHHC                           CHHHC     ", "      CHHHC                         CHHHC      ",
        "       CHHHC                       CHHHC       ", "        CHHHCC                   CCHHHC        ",
        "         CHHHHCC               CCHHHHC         ", "          CHHHHHCCC FCI~ICF CCCHHHHHC          ",
        "           CHHHHHHHCC     CCHHHHHHHC           ", "            CCHHHHHHHHHHHHHHHHHHHCC            ",
        "              CCHHHHHHHHHHHHHHHCC              ", "                CCCHHHHHHHHHCCC                ",
        "                   CC     CC                   ", "                    FCIBICF                    ", };

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTELargeFusionComputerGui(this);
    }
}
