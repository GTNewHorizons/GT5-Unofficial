package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.activeCoils;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTStructureUtility.ofSolenoidCoil;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialThermalCentrifuge extends MTEExtendedPowerMultiBlockBase<MTEIndustrialThermalCentrifuge>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private int casingAmount;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_X = 2;
    private static final int OFFSET_Y = 7;
    private static final int OFFSET_Z = 0;

    private HeatingCoilLevel coilLevel = null;
    private Byte solenoidLevel = null;

    private static final double SPEED_PER_COIL = 0.05;
    private static final int PARALLELS_PER_SOLENOID = 2;
    private static final double HEATING_COIL_EU_MULTIPLIER = 0.95;

    private static final double BASE_SPEED_BONUS = 2.5;
    private static final double BASE_EU_MULTIPLIER = 0.8;
    private static final int BASE_PARALLELS = 8;
    private static IStructureDefinition<MTEIndustrialThermalCentrifuge> STRUCTURE_DEFINITION = null;

    public MTEIndustrialThermalCentrifuge(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialThermalCentrifuge(final String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialThermalCentrifuge(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.thermal_centrifuge"))
            .addMarkdown(
                new ResourceLocation("gregtech", "industrial-thermal-centrifuge"),
                ImmutableMap.<String, Object>builder()
                    .put("parallels", formatNumber(BASE_PARALLELS))
                    .put("parallels_bonus", formatNumber(PARALLELS_PER_SOLENOID))
                    .put("speed", formatNumber(BASE_SPEED_BONUS * 100))
                    .put("speed_bonus", formatNumber(SPEED_PER_COIL * 100))
                    .put("eu_eff", formatNumber(BASE_EU_MULTIPLIER * 100))
                    .put("eu_eff_bonus", formatNumber(HEATING_COIL_EU_MULTIPLIER))
                    .build())
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(5, 8, 6, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("85-92", Casings.ThermalProcessingCasing.getLocalizedName(), false)
            .addCasing("20", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.RedSteel), false)
            .addCasing("16", StatCollector.translateToLocal("GT5U.structure.heating_coil"), true)
            .addCasing("6", StatCollector.translateToLocal("gt.blockcasings.cyclotron_coils.name"), true)
            .addCasing("6", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("4", Casings.HeatProofMachineCasing.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_thermal_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_thermal_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_thermal_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_thermal_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_thermal_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public IStructureDefinition<MTEIndustrialThermalCentrifuge> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialThermalCentrifuge>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    (new String[][] { { " FFF ", " FFF ", "     ", "     ", "     ", "     ", " FFF ", " F~F " },
                        { "FFFFF", "FBDBF", "  D  ", "  E  ", "  E  ", "F D F", "FBDBF", "FFFFF" },
                        { "FFFFF", "FDCDF", "FDCDF", " ECE ", "FECEF", "FDCDF", "FDCDF", "FFFFF" },
                        { "FFFFF", "F D F", "F D F", "F E F", "F E F", "F D F", "F D F", "FFFFF" },
                        { "FFFFF", "EFAFE", "EFAFE", "EFAFE", "EFAFE", "EFAFE", "EFAFE", "FFFFF" },
                        { " FFF ", "     ", "     ", "     ", "     ", "     ", "     ", " FFF " } }))
                .addElement(
                    'F',
                    ofChain(
                        buildHatchAdder(MTEIndustrialThermalCentrifuge.class)
                            .atLeast(InputBus, OutputBus, Maintenance, Energy, Muffler)
                            .casingIndex(Casings.ThermalProcessingCasing.textureId)
                            .hint(1)
                            .build(),
                        onElementPass(x -> ++x.casingAmount, Casings.ThermalProcessingCasing.asElement())))
                .addElement('A', chainAllGlasses())
                .addElement('B', Casings.HeatProofMachineCasing.asElement())
                .addElement(
                    'C',
                    GTStructureChannels.SOLENOID.use(
                        ofSolenoidCoil(
                            MTEIndustrialThermalCentrifuge::setSolenoidLevel,
                            MTEIndustrialThermalCentrifuge::getSolenoidLevel)))
                .addElement(
                    'D',
                    GTStructureChannels.HEATING_COIL.use(
                        activeCoils(
                            ofCoil(
                                MTEIndustrialThermalCentrifuge::setCoilLevel,
                                MTEIndustrialThermalCentrifuge::getCoilLevel))))
                .addElement('E', ofFrame(Materials.RedSteel))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCDIndustrialThermalCentrifuge,
            TexturesGtBlock.oMCDIndustrialThermalCentrifugeGlow,
            TexturesGtBlock.oMCDIndustrialThermalCentrifugeActive,
            TexturesGtBlock.oMCDIndustrialThermalCentrifugeActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.ThermalProcessingCasing.getCasingTexture();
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
        coilLevel = null;
        solenoidLevel = null;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkCasingMin(errors, casingAmount, 85);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.thermalCentrifugeRecipes;
    }

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(Knobs.COIL, () -> coilLevel)
            .add(Knobs.SOLENOID, () -> solenoidLevel == null ? null : solenoidLevel.intValue());
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        final HeatingCoilLevel coil = knobs.get(Knobs.COIL);
        final Integer solenoid = knobs.get(Knobs.SOLENOID);
        final double heatingBonus = coil == null ? 0 : GTUtility.powInt(HEATING_COIL_EU_MULTIPLIER, coil.getTier());
        return super.createCalculator(knobs).setDurationModifier(1.0D / (BASE_SPEED_BONUS + getCoilSpeedBonus(coil)))
            .setEUtDiscount(BASE_EU_MULTIPLIER * heatingBonus)
            .setParallel(
                BASE_PARALLELS * GTUtility.getTier(knobs.maxInputVoltage())
                    + (solenoid == null ? 0 : PARALLELS_PER_SOLENOID * solenoid));
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiIndustrialThermalCentrifuge;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_THERMAL_CENTRIFUGE_LOOP;
    }

    private HeatingCoilLevel getCoilLevel() {
        return coilLevel;
    }

    private void setCoilLevel(HeatingCoilLevel level) {
        coilLevel = level;
    }

    private Byte getSolenoidLevel() {
        return solenoidLevel;
    }

    private void setSolenoidLevel(byte level) {
        solenoidLevel = level;
    }

    public static double getCoilSpeedBonus(@Nullable HeatingCoilLevel coilLevel) {
        return coilLevel == null ? 0 : SPEED_PER_COIL * coilLevel.getTier();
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
}
