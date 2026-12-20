package goodgenerator.blocks.tileEntity;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.List;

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

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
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
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.MachineMode;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.GregTechTileClientEvents;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tileentities.machines.IDualInputHatch;
import gregtech.crossmod.ae2.PatternTargetKey.MaxSpecialValue;

@IMetaTileEntity.SkipGenerateDescription
public class MTEPreciseAssembler extends MTEExtendedPowerMultiBlockBase<MTEPreciseAssembler>
    implements ISurvivalConstructable {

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
    protected int energyHatchTier;
    private static final int CASING_INDEX = 1541;
    private static final MachineMode PRECISE = new MachineMode(
        GoodGeneratorRecipeMaps.preciseAssemblerRecipes,
        "GT5U.GTPP_MULTI_PRECISE_ASSEMBLER.mode.0",
        GTGuiTextures.OVERLAY_BUTTON_PRECISE_MODE);
    private static final MachineMode ASSEMBLER = new MachineMode(
        RecipeMaps.assemblerRecipes,
        "GT5U.GTPP_MULTI_PRECISE_ASSEMBLER.mode.1",
        GTGuiTextures.OVERLAY_BUTTON_ASSEMBLER_MODE);

    private static final Knob<Integer> CASING_TIER = Knob.ofInt("goodgenerator:precise_assembler_casing_tier", -1, 3)
        .inStructure(
            GTStructureChannels.PRASS_UNIT_CASING,
            tier -> tier < 0 ? new ItemStack(Loaders.impreciseUnitCasing)
                : new ItemStack(Loaders.preciseUnitCasing, 1, tier));
    private static final Knob<Integer> MACHINE_TIER = Knob.ofInt("goodgenerator:precise_assembler_machine_tier", 0, 9)
        .inStructure(
            GTStructureChannels.TIER_MACHINE_CASING,
            tier -> new ItemStack(GregTechAPI.sBlockCasings1, 1, tier));
    private static final Knob<Integer> ENERGY_HATCH_TIER = Knob
        .ofInt("goodgenerator:precise_assembler_hatch_tier", 0, 14);

    public static final MachineSpec<MTEPreciseAssembler> SPEC = MachineSpec.builder(MTEPreciseAssembler.class)
        .modes(PRECISE, ASSEMBLER)
        .knob(CASING_TIER)
        .knob(MACHINE_TIER)
        .knob(ENERGY_HATCH_TIER, machine -> machine.energyHatchTier)
        .voltage(
            "goodgenerator.spec.precise_assembler.voltage_limit",
            (machine, knobs) -> getMachineVoltageLimit(knobs.get(MACHINE_TIER), knobs.get(ENERGY_HATCH_TIER)))
        .noTierSkips()
        .mode(PRECISE, stats -> stats.requiresRecipeTierAtMost((machine, knobs) -> knobs.get(CASING_TIER) + 1))
        .mode(
            ASSEMBLER,
            stats -> stats.speed(2)
                .parallelsDoublingPerTier(CASING_TIER, 16))
        .build();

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
                    buildHatchAdder(MTEPreciseAssembler.class)
                        .atLeast(
                            InputBus,
                            InputHatch,
                            OutputBus,
                            OutputHatch,
                            Maintenance,
                            Muffler,
                            ExoticEnergy.or(Energy))
                        .casingIndex(CASING_INDEX)
                        .hint(1)
                        .buildAndChain(onElementPass(x -> x.casingAmount++, CASING_TIER.element())))
                .addElement('F', ofFrame(Materials.TungstenSteel))
                .addElement('G', Knobs.GLASS.element())
                .addElement('M', MACHINE_TIER.element())
                .build();
        }
        return multiDefinition;
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        if (aNBT.hasKey("RunningMode")) {
            machineMode = aNBT.getInteger("RunningMode");
        }
        super.loadNBTData(aNBT);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
    }

    @Override
    public final void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        setMachineMode(nextMachineMode());
        GTUtility.sendChatTrans(aPlayer, getMachineModeKey());
    }

    @Override
    protected MaxSpecialValue getPatternRecipeFilter() {
        return getCurrentMachineMode() == PRECISE ? new MaxSpecialValue(getKnob(CASING_TIER, -3) + 1) : null;
    }

    private static long getMachineVoltageLimit(int machineTier, int energyHatchTier) {
        if (machineTier < 0) return 0;
        if (machineTier >= 9) return GTValues.V[energyHatchTier];
        else return GTValues.V[Math.min(machineTier, energyHatchTier)];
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
        this.casingAmount = 0;
        this.energyHatchTier = 0;
        if (!checkPiece(mName, 4, 4, 0, errors)) return;
        energyHatchTier = checkEnergyHatchTier();
        if (getKnob(CASING_TIER, -3) >= -1) {
            reUpdate(CASING_INDEX + getKnob(CASING_TIER, -3));
        }
        getBaseMetaTileEntity().sendBlockEvent(GregTechTileClientEvents.CHANGE_CUSTOM_DATA, getUpdateData());
        checkCasingMin(errors, casingAmount, 42);
        checkHasAnyEnergy(errors);
        checkOneMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
        if (getKnob(Knobs.GLASS, -1) < VoltageIndex.EV) {
            errors.add(StructureErrors.glassTierNotEnough(VoltageIndex.EV));
        }
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.precise_assembler"))
            .addMarkdown(new ResourceLocation("gregtech", "precise-assembler"))
            .addSpecLines(describeSpec())
            .addSupportAny()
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
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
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

    @Nullable
    public static Integer getCasingBlockTier(Block block, int meta) {
        if (block == Loaders.impreciseUnitCasing) return -1;
        else if (block == Loaders.preciseUnitCasing) return meta;
        else return null;
    }

    public void reUpdate(int texture) {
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
        // Offset the casing tier by +4 so all valid values (-3..3) map to (1..7), which fits within the 7-bit range
        // preserved by the initial client sync.
        return (byte) (getKnob(CASING_TIER, -3) + 4);
    }

    @Override
    public void receiveClientEvent(byte aEventID, byte aValue) {
        super.receiveClientEvent(aEventID, aValue);
        // Valid encoded range is 1–7 (casing tier -3..3 shifted by +4).
        if (aEventID == GregTechTileClientEvents.CHANGE_CUSTOM_DATA && aValue >= 1 && aValue <= 7) {
            setKnob(CASING_TIER, aValue - 4);
        }
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        int t = Math.max(getKnob(CASING_TIER, -3), -1);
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
    public boolean isInputSeparationEnabled() {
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
                        () -> (getKnob(MACHINE_TIER, -1) > 0 && getKnob(MACHINE_TIER, -1) < 9)
                            ? StatCollector.translateToLocalFormatted(
                                "GT5U.multiblock.preciseassemblercasing",
                                GTUtility.getColoredTierNameFromVoltage(GTValues.V[getKnob(MACHINE_TIER, -1)]))
                            : "")
                    .setTextAlignment(Alignment.CenterLeft)
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setEnabled(ignored -> getKnob(MACHINE_TIER, -1) > 0 && getKnob(MACHINE_TIER, -1) < 9))
            .widget(
                new FakeSyncWidget.IntegerSyncer(() -> getKnob(MACHINE_TIER, -1), tier -> setKnob(MACHINE_TIER, tier)));
        super.drawTexts(screenElements, inventorySlot);
    }

}
