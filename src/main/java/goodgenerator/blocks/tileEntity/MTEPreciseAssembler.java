package goodgenerator.blocks.tileEntity;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;
import com.gtnewhorizons.modularui.api.math.Alignment;
import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import goodgenerator.api.recipe.GoodGeneratorRecipeMaps;
import goodgenerator.loader.Loaders;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.factory.artificialorganisms.MTEHatchAOInput;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.GregTechTileClientEvents;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.shutdown.SimpleShutDownReason;
import gregtech.api.util.tooltip.TooltipHelper;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tileentities.machines.IDualInputHatch;
import gregtech.crossmod.ae2.PatternTargetKey.MaxSpecialValue;

@IMetaTileEntity.SkipGenerateDescription
public class MTEPreciseAssembler extends MTEExtendedPowerMultiBlockBase<MTEPreciseAssembler>
    implements ISurvivalConstructable, MTEHatchAOInput.BioHatchHolder {

    private static final IIconContainer textureFontOn = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_QTANK");
    private static final IIconContainer textureFontOn_Glow = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_QTANK_GLOW");
    private static final IIconContainer textureFontOff = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_QCHEST");
    private static final IIconContainer textureFontOff_Glow = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_QCHEST_GLOW");

    protected IStructureDefinition<MTEPreciseAssembler> multiDefinition = null;
    protected int casingAmount;
    protected int casingTier;
    protected int machineTier;
    private static final int MACHINEMODE_PRECISE = 0;
    private static final int MACHINEMODE_ASSEMBLER = 1;
    protected int energyHatchTier;
    private static final int CASING_INDEX = 1541;
    private static final int AO_PER_SECOND = 200;
    private static final int AO_PER_TICK = AO_PER_SECOND / 20;
    private int glassTier = -1;
    private MTEHatchAOInput bioHatch;
    private boolean aoParallelActive;

    private enum SpecialHatchElement implements IHatchElement<MTEPreciseAssembler> {

        BioInput(MTEHatchAOInput::addBioHatch, MTEHatchAOInput.class) {

            @Override
            public long count(MTEPreciseAssembler machine) {
                return machine.bioHatch == null ? 0 : 1;
            }
        };

        private final List<Class<? extends IMetaTileEntity>> mteClasses;
        private final IGTHatchAdder<MTEPreciseAssembler> adder;

        @SafeVarargs
        SpecialHatchElement(IGTHatchAdder<MTEPreciseAssembler> adder, Class<? extends IMetaTileEntity>... mteClasses) {
            this.mteClasses = Collections.unmodifiableList(Arrays.asList(mteClasses));
            this.adder = adder;
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return mteClasses;
        }

        @Override
        public IGTHatchAdder<? super MTEPreciseAssembler> adder() {
            return adder;
        }
    }

    public MTEPreciseAssembler(String name) {
        super(name);
    }

    public MTEPreciseAssembler(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
    }

    @Override
    public IStructureDefinition<MTEPreciseAssembler> getStructureDefinition() {
        if (multiDefinition == null) {
            multiDefinition = StructureDefinition.<MTEPreciseAssembler>builder()
                .addShape(
                    mName,
                    transpose(
                        new String[][] { { "CCCCCCCCC", "CCCCCCCCC", "CCCCCCCCC", "CCCCCCCCC", "CCCCCCCCC" },
                            { "F       F", "CGGGGGGGC", "C-------C", "CGGGGGGGC", "F       F" },
                            { "F       F", "CGGGGGGGC", "C-------C", "CGGGGGGGC", "F       F" },
                            { "F       F", "CGGGGGGGC", "C-------C", "CGGGGGGGC", "F       F" },
                            { "CCCC~CCCC", "CMMMMMMMC", "CMMMMMMMC", "CMMMMMMMC", "CCCCCCCCC" } }))
                .addElement(
                    'C',
                    GTStructureChannels.PRASS_UNIT_CASING.use(
                        buildHatchAdder(MTEPreciseAssembler.class)
                            .atLeast(
                                InputBus,
                                InputHatch,
                                OutputBus,
                                OutputHatch,
                                Maintenance,
                                Muffler,
                                ExoticEnergy.or(Energy),
                                SpecialHatchElement.BioInput)
                            .casingIndex(CASING_INDEX)
                            .hint(1)
                            .buildAndChain(
                                onElementPass(
                                    x -> x.casingAmount++,
                                    StructureUtility.ofBlocksTiered(
                                        MTEPreciseAssembler::getCasingBlockTier,
                                        ImmutableList.of(
                                            Pair.of(Loaders.impreciseUnitCasing, 0),
                                            Pair.of(Loaders.preciseUnitCasing, 0),
                                            Pair.of(Loaders.preciseUnitCasing, 1),
                                            Pair.of(Loaders.preciseUnitCasing, 2),
                                            Pair.of(Loaders.preciseUnitCasing, 3)),
                                        -3,
                                        MTEPreciseAssembler::setCasingTier,
                                        MTEPreciseAssembler::getCasingTier)))))
                .addElement('F', ofFrame(Materials.TungstenSteel))
                .addElement('G', chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))
                .addElement(
                    'M',
                    GTStructureChannels.TIER_MACHINE_CASING.use(
                        StructureUtility.ofBlocksTiered(
                            (block, meta) -> (block == GregTechAPI.sBlockCasings1 && meta >= 0 && meta <= 9) ? meta
                                : null,
                            IntStream.range(0, 10)
                                .mapToObj(
                                    meta -> org.apache.commons.lang3.tuple.Pair.of(GregTechAPI.sBlockCasings1, meta))
                                .collect(Collectors.toList()),
                            -1,
                            MTEPreciseAssembler::setMachineTier,
                            MTEPreciseAssembler::getMachineTier)))
                .build();
        }
        return multiDefinition;
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        casingTier = aNBT.getInteger("casingTier");
        machineTier = aNBT.getInteger("machineTier");
        if (aNBT.hasKey("RunningMode")) {
            machineMode = aNBT.getInteger("RunningMode");
        }
        super.loadNBTData(aNBT);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setInteger("casingTier", casingTier);
        aNBT.setInteger("machineTier", machineTier);
        super.saveNBTData(aNBT);
    }

    @Override
    public final void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        setMachineMode(nextMachineMode());
        GTUtility.sendChatTrans(aPlayer, "GT5U.GTPP_MULTI_PRECISE_ASSEMBLER.mode." + machineMode);
    }

    @Override
    protected MaxSpecialValue getPatternRecipeFilter() {
        return machineMode == MACHINEMODE_PRECISE ? new MaxSpecialValue(casingTier + 1) : null;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Nonnull
            @Override
            protected CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
                final MaxSpecialValue filter = getPatternRecipeFilter();
                if (filter != null && !filter.test(recipe)) {
                    return CheckRecipeResultRegistry.insufficientMachineTier(recipe.mSpecialValue);
                }
                aoParallelActive = machineMode == MACHINEMODE_PRECISE && getMaxParallelRecipes() > 1;
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @Nonnull
            @Override
            protected OverclockCalculator createOverclockCalculator(@Nonnull GTRecipe recipe) {
                return super.createOverclockCalculator(recipe)
                    .setDurationModifier(machineMode == MACHINEMODE_PRECISE ? 1 : 0.5);
            }
        }.setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    public int getMaxParallelRecipes() {
        int assemblyParallel = (int) GTUtility.powInt(2, 4 + (casingTier + 1));
        if (machineMode != MACHINEMODE_PRECISE) return assemblyParallel;
        ArtificialOrganism organism = getAO();
        if (organism == null || (!organism.immortal && organism.getCount() <= 0)) return 1;
        return (int) Math.sqrt(assemblyParallel);
    }

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (!super.onRunningTick(aStack)) return false;
        if (aoParallelActive && mMaxProgresstime > 0) {
            ArtificialOrganism organism = getAO();
            if (organism == null || organism.consumeAOs(AO_PER_TICK) < 0) {
                stopMachine(SimpleShutDownReason.ofCritical("insufficient_ao"));
                return false;
            }
        }
        return true;
    }

    private ArtificialOrganism getAO() {
        return bioHatch == null ? null : bioHatch.getAO();
    }

    @Override
    public MTEHatchAOInput getBioHatch() {
        return bioHatch;
    }

    @Override
    public void setBioHatch(MTEHatchAOInput hatch) {
        bioHatch = hatch;
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        boolean useSingleAmp = !debugEnergyPresent && mEnergyHatches.size() == 1 && mExoticEnergyHatches.isEmpty();
        logic.setAvailableVoltage(getMachineVoltageLimit());
        logic.setAvailableAmperage(useSingleAmp ? 1 : getMaxInputAmps());
        logic.setAmperageOC(true);
        logic.setMaxTierSkips(0);
    }

    public long getMachineVoltageLimit() {
        if (machineTier < 0) return 0;
        if (machineTier >= 9) return GTValues.V[energyHatchTier];
        else return GTValues.V[Math.min(machineTier, energyHatchTier)];
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return machineMode == MACHINEMODE_PRECISE ? GoodGeneratorRecipeMaps.preciseAssemblerRecipes
            : RecipeMaps.assemblerRecipes;
    }

    @Nonnull
    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(GoodGeneratorRecipeMaps.preciseAssemblerRecipes, RecipeMaps.assemblerRecipes);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(mName, stackSize, hintsOnly, 4, 4, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(mName, stackSize, 4, 4, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        this.machineTier = -1;
        this.casingAmount = 0;
        this.casingTier = -3;
        this.glassTier = -1;
        this.energyHatchTier = 0;
        this.bioHatch = null;
        if (!checkPiece(mName, 4, 4, 0, errors)) return;
        energyHatchTier = checkEnergyHatchTier();
        if (casingTier >= -1) {
            reUpdate(CASING_INDEX + casingTier);
        }
        getBaseMetaTileEntity().sendBlockEvent(GregTechTileClientEvents.CHANGE_CUSTOM_DATA, getUpdateData());
        checkCasingMin(errors, casingAmount, 42);
        checkHasAnyEnergy(errors);
        checkOneMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
        if (glassTier < VoltageIndex.EV) {
            errors.add(StructureErrors.glassTierNotEnough(VoltageIndex.EV));
        }
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.precise_assembler"))
            .addMarkdown(new ResourceLocation("gregtech", "precise-assembler"), ImmutableMap.of("speed", TooltipHelper.speedText(2f)))
            .addSupportAny()
            .addNoTierSkips()
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(9, 5, 5, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("42-81", StatCollector.translateToLocal("preciseUnitCasing.name"), true)
            .addCasing("42", StatCollector.translateToLocalFormatted("gt.mbtt.structure.min_tiered_glass", GTValues.VN[VoltageIndex.EV]), false)
            .addCasing("21", StatCollector.translateToLocal("GT5U.MBTT.Tiers.MachineCasing"), true)
            .addCasing("12", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.TungstenSteel), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_unit_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_unit_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_unit_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_unit_casing"), 1)
            .addInputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_unit_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_unit_casing"), 1)
            .addMiscHatch("0-1", "AO Receiver Hatch", StatCollector.translateToLocal("gt.mbtt.structure.any_unit_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.PRASS_UNIT_CASING)
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .addSubChannel(GTStructureChannels.TIER_MACHINE_CASING)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return 780;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEPreciseAssembler(this.mName);
    }

    private int checkEnergyHatchTier() {
        int tier = 0;
        for (MTEHatchEnergy tHatch : validMTEList(mEnergyHatches)) {
            tier = Math.max(tHatch.mTier, tier);
        }
        for (MTEHatch tHatch : validMTEList(mExoticEnergyHatches)) {
            tier = Math.max(tHatch.mTier, tier);
        }
        return tier;
    }

    public int getCasingTier() {
        return casingTier;
    }

    public void setCasingTier(int i) {
        casingTier = i;
    }

    public int getMachineTier() {
        return machineTier;
    }

    public void setMachineTier(int i) {
        machineTier = i;
    }

    @Nullable
    public static Integer getCasingBlockTier(Block block, int meta) {
        if (block == Loaders.impreciseUnitCasing) return -1;
        else if (block == Loaders.preciseUnitCasing) return meta;
        else return null;
    }

    public void reUpdate(int texture) {
        if (bioHatch != null) {
            bioHatch.updateTexture(texture);
        }
        for (IDualInputHatch hatch : mDualInputHatches) {
            if (((MetaTileEntity) hatch).isValid()) {
                hatch.updateTexture(texture);
            }
        }
        for (MTEHatch hatch : validMTEList(mInputHatches)) {
            hatch.updateTexture(texture);
        }
        for (MTEHatch hatch : validMTEList(mInputBusses)) {
            hatch.updateTexture(texture);
        }
        for (MTEHatch hatch : validMTEList(mOutputHatches)) {
            hatch.updateTexture(texture);
        }
        for (MTEHatch hatch : validMTEList(mOutputBusses)) {
            hatch.updateTexture(texture);
        }
        for (MTEHatch hatch : validMTEList(mEnergyHatches)) {
            hatch.updateTexture(texture);
        }
        for (MTEHatch hatch : validMTEList(mMaintenanceHatches)) {
            hatch.updateTexture(texture);
        }
        for (MTEHatch hatch : validMTEList(mMufflerHatches)) {
            hatch.updateTexture(texture);
        }
        for (MTEHatch hatch : validMTEList(mExoticEnergyHatches)) {
            hatch.updateTexture(texture);
        }
    }

    @Override
    public byte getUpdateData() {
        // Offset casingTier by +4 so all valid values (-3..3) map to (1..7),
        // which fits within the 7-bit range preserved by the initial client sync.
        return (byte) (casingTier + 4);
    }

    @Override
    public void receiveClientEvent(byte aEventID, byte aValue) {
        super.receiveClientEvent(aEventID, aValue);
        // Valid encoded range is 1–7 (casingTier -3..3 shifted by +4).
        if (aEventID == GregTechTileClientEvents.CHANGE_CUSTOM_DATA && aValue >= 1 && aValue <= 7) {
            casingTier = aValue - 4;
        }
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        int t = Math.max(getCasingTier(), -1);
        if (side == facing) {
            if (aActive) return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(CASING_INDEX + t),
                TextureFactory.builder()
                    .addIcon(textureFontOn)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(textureFontOn_Glow)
                    .extFacing()
                    .glow()
                    .build() };
            else return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(CASING_INDEX + t),
                TextureFactory.builder()
                    .addIcon(textureFontOff)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(textureFontOff_Glow)
                    .extFacing()
                    .glow()
                    .build() };
        } else return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(CASING_INDEX + t) };
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEMultiBlockBaseGui<>(this).withMachineModeIcons(
            GTGuiTextures.OVERLAY_BUTTON_PRECISE_MODE,
            GTGuiTextures.OVERLAY_BUTTON_ASSEMBLER_MODE);
    }

    @Override
    public int nextMachineMode() {
        if (machineMode == MACHINEMODE_ASSEMBLER) return MACHINEMODE_PRECISE;
        return MACHINEMODE_ASSEMBLER;
    }

    @Override
    public boolean isInputSeparationEnabled() {
        return true;
    }

    @Override
    public boolean supportsMachineModeSwitch() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setString("mode", getMachineModeName());
    }

    @Override
    public String getMachineModeKey() {
        return "GT5U.GTPP_MULTI_PRECISE_ASSEMBLER.mode." + machineMode;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_MULTI_PRECISE_LOOP;
    }

    @Override
    protected void drawTexts(DynamicPositionedColumn screenElements, SlotWidget inventorySlot) {
        screenElements
            .widget(
                new TextWidget()
                    .setStringSupplier(
                        () -> (machineTier > 0 && machineTier < 9) ? StatCollector.translateToLocalFormatted(
                            "GT5U.multiblock.preciseassemblercasing",
                            GTUtility.getColoredTierNameFromVoltage(GTValues.V[machineTier])) : "")
                    .setTextAlignment(Alignment.CenterLeft)
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setEnabled(ignored -> machineTier > 0 && machineTier < 9))
            .widget(new FakeSyncWidget.IntegerSyncer(() -> machineTier, tier -> machineTier = tier));
        super.drawTexts(screenElements, inventorySlot);
    }

}
