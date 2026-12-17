package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.MultiAmpEnergy;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.Mods.GregTech;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTStructureUtility.ofSheetMetal;

import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;
import org.joml.Math;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.pollution.PollutionConfig;
import gregtech.common.render.IMTERenderer;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import io.netty.buffer.ByteBuf;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialCuttingMachine extends MTEExtendedPowerMultiBlockBase<MTEIndustrialCuttingMachine>
    implements ISurvivalConstructable, IMTERenderer, ICasingTextureProvider {

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_X = 2;
    private static final int OFFSET_Y = 2;
    private static final int OFFSET_Z = 0;
    private static final double RENDER_OFFSET_RIGHT = 2.5D;
    private static final double RENDER_OFFSET_UP = -0.5D;
    private static final double RENDER_OFFSET_BACK = 1.0D;
    private static final double BLADE_WIDTH = 3.0D;
    private static final double BLADE_HEIGHT = 3.0D;
    private static final double BLADE_PADDING = 0.25D;
    private static final float BLADE_THICKNESS = 1.0F / 16.0F;
    private static final int BLADE_TEXTURE_FRAME_SIZE = 48;
    private static final float BLADE_ROTATION_SPEED = 64.72132F;
    private static final int BLADE_SPINUP_TICKS = 30;
    private static final double BLADE_CLIP_BOTTOM = 1.0D;
    @SideOnly(Side.CLIENT)
    private static DoubleBuffer CLIP_PLANE_BUFFER;
    @SideOnly(Side.CLIENT)
    private static FloatBuffer BLADE_TRANSFORM_BUFFER;
    private static final ResourceLocation[] BLADE_TEXTURES = new ResourceLocation[] {
        new ResourceLocation(GregTech.resourceDomain, "textures/model/cutter_t1.png"),
        new ResourceLocation(GregTech.resourceDomain, "textures/model/cutter_t2.png"),
        new ResourceLocation(GregTech.resourceDomain, "textures/model/cutter_t3.png"),
        new ResourceLocation(GregTech.resourceDomain, "textures/model/cutter_t4.png") };
    private int casingAmount;
    private boolean stopAllRendering;
    private int renderSawbladeTier = -1;
    private int activeTicks;
    private double bladeRotation;
    private double bladeSpeedOffset;
    private boolean wasActive = false;
    private ExtendedFacing cachedBladeRenderFacing;
    private final BladeRenderContext bladeRenderContext = new BladeRenderContext();

    public enum SawbladeTiers {

        TungstenTitaniumCarbide(2, 2.5D, 0.9D, VoltageIndex.LuV, false),
        MysteriousCrystal(3, 3.0D, 0.8D, VoltageIndex.UV, false),
        Neutronium(4, 3.5D, 0.7D, VoltageIndex.UEV, false),
        TranscendentMetal(6, 4.5D, 0.6D, Integer.MAX_VALUE, true);

        final int parallelPerVoltageTier;
        final double speedBoost, euModifier;
        final int maxAllowedEnergyHatchTier;
        final boolean supportsExotic;

        SawbladeTiers(int parallelPerVoltageTier, double speedBoost, double euModifier, int maxAllowedEnergyHatchTier,
            boolean supportsExotic) {
            this.parallelPerVoltageTier = parallelPerVoltageTier;
            this.speedBoost = 1.0D / speedBoost;
            this.euModifier = euModifier;
            this.maxAllowedEnergyHatchTier = maxAllowedEnergyHatchTier;
            this.supportsExotic = supportsExotic;
        }

        public static String buildSawbladeTooltip(SawbladeTiers sawblade) {
            String hatchTierLimit = sawblade.maxAllowedEnergyHatchTier == Integer.MAX_VALUE
                ? StatCollector.translateToLocal("gt.sawblade.tooltip.hatch_tier_unlimited")
                : StatCollector.translateToLocalFormatted(
                    "gt.sawblade.tooltip.hatch_tier_limit",
                    GTUtility.getColoredTierNameFromTier((byte) sawblade.maxAllowedEnergyHatchTier));
            String tooltip = StatCollector.translateToLocalFormatted(
                "gt.sawblade.tooltip.base",
                hatchTierLimit,
                sawblade.parallelPerVoltageTier,
                Math.round(1.0D / sawblade.speedBoost * 100D),
                Math.round(sawblade.euModifier * 100D));

            if (sawblade.supportsExotic) {
                tooltip = tooltip + "\\n" + StatCollector.translateToLocal("gt.sawblade.tooltip.exotic");
            }

            return tooltip;
        }
    }

    private static IStructureDefinition<MTEIndustrialCuttingMachine> STRUCTURE_DEFINITION = null;

    public MTEIndustrialCuttingMachine(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialCuttingMachine(final String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialCuttingMachine(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.cutting_machine"))
            .addMarkdown(new ResourceLocation("gregtech", "industrial-cutting-machine"))
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(9, 4, 3, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_left_2nd_layer"))
            .addCasing("10-29", Casings.CuttingFactoryFrame.getLocalizedName(), false)
            .addCasing("18", OrePrefixes.frameGt.getLocalizedNameForItem(MaterialsAlloy.TANTALUM_CARBIDE), false)
            .addCasing("16", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("13", OrePrefixes.sheetmetal.getLocalizedNameForItem(Materials.BlackSteel), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_cutting_factory_frame"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_cutting_factory_frame"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_cutting_factory_frame"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_cutting_factory_frame"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_cutting_factory_frame"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_cutting_factory_frame"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public IStructureDefinition<MTEIndustrialCuttingMachine> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialCuttingMachine>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    new String[][] { { "  DBBBBB ", " DDAAAADB", " D~AAAADB", " DDDDDDDB" },
                        { "BCCDDDDD ", "CD     C ", "CDB    C ", "CDCCCCCC " },
                        { "  DBBBBB ", " DDAAAADB", " DDAAAADB", " DDDDDDDB" } })
                .addElement('A', chainAllGlasses())
                .addElement('B', ofFrame(MaterialsAlloy.TANTALUM_CARBIDE))
                .addElement('C', ofSheetMetal(Materials.BlackSteel))
                .addElement(
                    'D',
                    buildHatchAdder(MTEIndustrialCuttingMachine.class)
                        .atLeast(InputBus, InputHatch, OutputBus, Maintenance, Energy.or(MultiAmpEnergy), Muffler)
                        .casingIndex(Casings.CuttingFactoryFrame.textureId)
                        .hint(1)
                        .buildAndChain(onElementPass(x -> ++x.casingAmount, Casings.CuttingFactoryFrame.asElement())))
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

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkCasingMin(errors, casingAmount, 10);
        if (!mExoticEnergyHatches.isEmpty()) {
            if (!mEnergyHatches.isEmpty()) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
            if (mExoticEnergyHatches.size() != 1) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
        } else {
            checkHasEnergyHatch(errors);
        }
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasInputHatch(errors);
        checkHasOutputBus(errors);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCDIndustrialCuttingMachine,
            TexturesGtBlock.oMCDIndustrialCuttingMachineGlow,
            TexturesGtBlock.oMCDIndustrialCuttingMachineActive,
            TexturesGtBlock.oMCDIndustrialCuttingMachineActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.CuttingFactoryFrame.getCasingTexture();
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.cutterRecipes;
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -1;
    }

    private static final Knob<SawbladeTiers> SAWBLADE = Knob
        .ofValues("gregtech:sawblade", Arrays.asList(SawbladeTiers.values()), SawbladeTiers::name);

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(SAWBLADE, () -> getSawbladeTier(getControllerSlot()));
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        final SawbladeTiers sawblade = knobs.get(SAWBLADE);
        final OverclockCalculator calculator = super.createCalculator(knobs);
        if (sawblade == null) return calculator.setParallel(0);

        final int parallel = sawblade.parallelPerVoltageTier * GTUtility.getTier(knobs.maxInputVoltage());
        return calculator.setDurationModifier(sawblade.speedBoost)
            .setEUtDiscount(sawblade.euModifier)
            .setParallel(parallel);
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        SawbladeTiers sawbladeTier = getSawbladeTier(getControllerSlot());
        updateSawbladeRenderTier();
        if (sawbladeTier == null) {
            return SimpleCheckRecipeResult.ofFailure("sawblade_missing");
        }
        if (!canSawbladeAcceptEnergyHatches(sawbladeTier)) {
            return SimpleCheckRecipeResult.ofFailure("sawblade_tier_not_high_enough");
        }
        return super.checkProcessing();
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        return isValidSawblade(aStack);
    }

    @Override
    protected boolean canUseControllerSlotForRecipe() {
        return false;
    }

    private static SawbladeTiers getSawbladeTier(ItemStack stack) {
        if (ItemList.T1Sawblade.isStackEqual(stack, false, true)) return SawbladeTiers.TungstenTitaniumCarbide;
        if (ItemList.T2Sawblade.isStackEqual(stack, false, true)) return SawbladeTiers.MysteriousCrystal;
        if (ItemList.T3Sawblade.isStackEqual(stack, false, true)) return SawbladeTiers.Neutronium;
        if (ItemList.T4Sawblade.isStackEqual(stack, false, true)) return SawbladeTiers.TranscendentMetal;
        return null;
    }

    public static boolean isValidSawblade(ItemStack stack) {
        return getSawbladeTier(stack) != null;
    }

    private boolean canSawbladeAcceptEnergyHatches(SawbladeTiers sawbladeTier) {
        if (!mExoticEnergyHatches.isEmpty()) return sawbladeTier.supportsExotic;

        for (MTEHatchEnergy hatch : mEnergyHatches) {
            if (hatch.getTierForStructure() > sawbladeTier.maxAllowedEnergyHatchTier) return false;
        }
        return true;
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiIndustrialCuttingMachine;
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

    @Override
    public boolean needsClientTick() {
        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long aTick) {
        super.onPostTick(base, aTick);
        if (!base.isServerSide()) {
            if (!stopAllRendering) {
                boolean active = base.isActive();
                activeTicks += active ? 1 : -1;
                activeTicks = Math.clamp(0, BLADE_SPINUP_TICKS, activeTicks);

                // Attempts to have the blade finish at a 90-degree angle
                if (active != wasActive) {
                    wasActive = active;
                    bladeSpeedOffset = 0;
                    if (!active && activeTicks > 0) {
                        double finalRotation = bladeRotation;
                        for (int i = 1; i <= activeTicks; i++) {
                            finalRotation += Math.lerp(0, BLADE_ROTATION_SPEED, i / (double) BLADE_SPINUP_TICKS);
                        }
                        finalRotation %= 90;
                        finalRotation = 90 - finalRotation;
                        bladeSpeedOffset = finalRotation / activeTicks;

                        // The blade will not be able to smoothly finish at a 90-degree angle so give up
                        // Only a possibility if the blade wasn't already at full speed
                        if (Math.abs(bladeSpeedOffset) > 5.0) {
                            bladeSpeedOffset = 0;
                        }
                    }
                }

                if (activeTicks > 0) {
                    bladeRotation += Math.lerp(0, BLADE_ROTATION_SPEED, activeTicks / (double) BLADE_SPINUP_TICKS)
                        + bladeSpeedOffset;
                    bladeRotation %= 360;
                }
            }
            return;
        }
        if (aTick % 100 != 0) return;
        updateSawbladeRenderTier();
    }

    private void updateSawbladeRenderTier() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null || !base.isServerSide()) return;

        SawbladeTiers sawbladeTier = getSawbladeTier(getControllerSlot());
        int sawbladeTierIndex = sawbladeTier == null ? -1 : sawbladeTier.ordinal();
        if (renderSawbladeTier == sawbladeTierIndex) return;

        renderSawbladeTier = sawbladeTierIndex;
        base.issueTileUpdate();
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        stopAllRendering = !stopAllRendering;
        GTUtility.sendChatTrans(aPlayer, stopAllRendering ? "GT5U.chat.rendering.off" : "GT5U.chat.rendering.on");
        getBaseMetaTileEntity().issueTileUpdate();
        getBaseMetaTileEntity().markDirty();
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setBoolean("stopAllRendering", stopAllRendering);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        stopAllRendering = aNBT.getBoolean("stopAllRendering");
    }

    @Override
    public void writeToStream(ByteBuf buffer) {
        super.writeToStream(buffer);
        SawbladeTiers sawbladeTier = getSawbladeTier(getControllerSlot());
        buffer.writeBoolean(stopAllRendering);
        buffer.writeBoolean(mMachine);
        buffer.writeInt(sawbladeTier == null ? -1 : sawbladeTier.ordinal());
    }

    @Override
    public void readFromStream(ByteBuf buffer) {
        super.readFromStream(buffer);
        stopAllRendering = buffer.readBoolean();
        mMachine = buffer.readBoolean();
        renderSawbladeTier = buffer.readInt();
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_CUTTING_MACHINE_LOOP;
    }

    @Override
    public void renderTESR(double x, double y, double z, float timeSinceLastTick) {

        if (CLIP_PLANE_BUFFER == null) {
            CLIP_PLANE_BUFFER = BufferUtils.createDoubleBuffer(4);
            BLADE_TRANSFORM_BUFFER = BufferUtils.createFloatBuffer(16);
        }

        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null || stopAllRendering
            || !mMachine
            || renderSawbladeTier < 0
            || renderSawbladeTier >= BLADE_TEXTURES.length) {
            return;
        }

        BladeRenderContext context = getBladeRenderContext();

        float angle = (float) getRenderBladeRotation(timeSinceLastTick);

        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TRANSFORM_BIT
                | GL11.GL_TEXTURE_BIT);

        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        int blurAmount;
        if (activeTicks == BLADE_SPINUP_TICKS) {
            blurAmount = 3;
        } else if (activeTicks > BLADE_SPINUP_TICKS * 0.66) {
            blurAmount = 2;
        } else if (activeTicks > BLADE_SPINUP_TICKS * 0.33) {
            blurAmount = 1;
        } else {
            blurAmount = 0;
        }
        Minecraft.getMinecraft().renderEngine.bindTexture(BLADE_TEXTURES[renderSawbladeTier]);

        GL11.glTranslated(x + context.centerX, y + context.centerY, z + context.centerZ);

        double clipD = BLADE_HEIGHT / 2.0 - BLADE_CLIP_BOTTOM;
        CLIP_PLANE_BUFFER.clear();
        CLIP_PLANE_BUFFER.put(context.verticalX)
            .put(context.verticalY)
            .put(context.verticalZ)
            .put(clipD);
        CLIP_PLANE_BUFFER.flip();
        GL11.glClipPlane(GL11.GL_CLIP_PLANE0, CLIP_PLANE_BUFFER);
        GL11.glEnable(GL11.GL_CLIP_PLANE0);

        GL11.glRotatef(-angle, context.depthX, context.depthY, context.depthZ);

        renderBlade(context, blurAmount);

        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private double getRenderBladeRotation(float timeSinceLastTick) {
        if (activeTicks == 0) return bladeRotation;
        double offset = Math.lerp(0, BLADE_ROTATION_SPEED, activeTicks / (double) BLADE_SPINUP_TICKS)
            + bladeSpeedOffset;
        return bladeRotation + (offset * timeSinceLastTick);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        BladeRenderContext context = getBladeRenderContext();

        return AxisAlignedBB.getBoundingBox(
            x + context.centerX - context.halfX,
            y + context.centerY - context.halfY,
            z + context.centerZ - context.halfZ,
            x + context.centerX + context.halfX,
            y + context.centerY + context.halfY,
            z + context.centerZ + context.halfZ);
    }

    private void renderBlade(BladeRenderContext context, int blurAmount) {
        float halfWidth = (float) (BLADE_WIDTH / 2.0D);
        float halfHeight = (float) (BLADE_HEIGHT / 2.0D);
        float halfThickness = BLADE_THICKNESS / 2.0F;

        BLADE_TRANSFORM_BUFFER.clear();
        BLADE_TRANSFORM_BUFFER.put((float) (context.horizontalX * BLADE_WIDTH))
            .put((float) (context.horizontalY * BLADE_WIDTH))
            .put((float) (context.horizontalZ * BLADE_WIDTH))
            .put(0.0F);
        BLADE_TRANSFORM_BUFFER.put((float) (context.verticalX * BLADE_HEIGHT))
            .put((float) (context.verticalY * BLADE_HEIGHT))
            .put((float) (context.verticalZ * BLADE_HEIGHT))
            .put(0.0F);
        BLADE_TRANSFORM_BUFFER.put(context.depthX)
            .put(context.depthY)
            .put(context.depthZ)
            .put(0.0F);
        BLADE_TRANSFORM_BUFFER
            .put(-halfWidth * context.horizontalX - halfHeight * context.verticalX + halfThickness * context.depthX)
            .put(-halfWidth * context.horizontalY - halfHeight * context.verticalY + halfThickness * context.depthY)
            .put(-halfWidth * context.horizontalZ - halfHeight * context.verticalZ + halfThickness * context.depthZ)
            .put(1.0F);
        BLADE_TRANSFORM_BUFFER.flip();
        GL11.glMultMatrix(BLADE_TRANSFORM_BUFFER);

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        float vMin = blurAmount / 4.0F;
        float vMax = (blurAmount + 1) / 4.0F;
        ItemRenderer.renderItemIn2D(
            Tessellator.instance,
            0.0F,
            vMin,
            1.0F,
            vMax,
            BLADE_TEXTURE_FRAME_SIZE,
            BLADE_TEXTURE_FRAME_SIZE,
            BLADE_THICKNESS);
    }

    private BladeRenderContext getBladeRenderContext() {
        ExtendedFacing facing = getExtendedFacing();
        if (cachedBladeRenderFacing != facing) {
            cachedBladeRenderFacing = facing;
            bladeRenderContext.update(facing);
        }
        return bladeRenderContext;
    }

    private static double getRenderCenterCoordinate(int horizontalOffset, int verticalOffset, int depthOffset) {
        return 0.5D + RENDER_OFFSET_RIGHT * horizontalOffset
            + RENDER_OFFSET_UP * verticalOffset
            + RENDER_OFFSET_BACK * depthOffset;
    }

    private static double getHalfExtent(int horizontalOffset, int verticalOffset, int depthOffset, double halfWidth,
        double halfHeight, double halfDepth) {
        return Math.abs(horizontalOffset) * halfWidth + Math.abs(verticalOffset) * halfHeight
            + Math.abs(depthOffset) * halfDepth;
    }

    private static final class BladeRenderContext {

        private double centerX;
        private double centerY;
        private double centerZ;
        private double halfX;
        private double halfY;
        private double halfZ;
        private int horizontalX;
        private int horizontalY;
        private int horizontalZ;
        private int verticalX;
        private int verticalY;
        private int verticalZ;
        private int depthX;
        private int depthY;
        private int depthZ;

        private void update(ExtendedFacing facing) {
            ForgeDirection horizontal = facing.getRelativeRightInWorld();
            ForgeDirection vertical = facing.getRelativeUpInWorld();
            ForgeDirection depth = facing.getRelativeBackInWorld();
            ForgeDirection centerHorizontal = facing.getRelativeLeftInWorld();
            double halfWidth = BLADE_WIDTH / 2.0D + BLADE_PADDING;
            double halfHeight = BLADE_HEIGHT / 2.0D + BLADE_PADDING;
            double halfDepth = BLADE_PADDING;

            horizontalX = horizontal.offsetX;
            horizontalY = horizontal.offsetY;
            horizontalZ = horizontal.offsetZ;
            verticalX = vertical.offsetX;
            verticalY = vertical.offsetY;
            verticalZ = vertical.offsetZ;
            depthX = depth.offsetX;
            depthY = depth.offsetY;
            depthZ = depth.offsetZ;
            centerX = getRenderCenterCoordinate(centerHorizontal.offsetX, vertical.offsetX, depth.offsetX);
            centerY = getRenderCenterCoordinate(centerHorizontal.offsetY, vertical.offsetY, depth.offsetY);
            centerZ = getRenderCenterCoordinate(centerHorizontal.offsetZ, vertical.offsetZ, depth.offsetZ);
            halfX = getHalfExtent(
                horizontal.offsetX,
                vertical.offsetX,
                depth.offsetX,
                halfWidth,
                halfHeight,
                halfDepth);
            halfY = getHalfExtent(
                horizontal.offsetY,
                vertical.offsetY,
                depth.offsetY,
                halfWidth,
                halfHeight,
                halfDepth);
            halfZ = getHalfExtent(
                horizontal.offsetZ,
                vertical.offsetZ,
                depth.offsetZ,
                halfWidth,
                halfHeight,
                halfDepth);
        }
    }
}
