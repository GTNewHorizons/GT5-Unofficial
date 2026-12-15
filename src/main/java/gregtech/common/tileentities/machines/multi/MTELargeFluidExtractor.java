package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.getCasingTextureForId;
import static gregtech.api.util.GTStructureUtility.activeCoils;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTStructureUtility.ofSolenoidCoil;
import static net.minecraft.util.EnumChatFormatting.RESET;
import static net.minecraft.util.EnumChatFormatting.YELLOW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechDeviceInformation;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.tooltip.TooltipTier;
import gregtech.common.gui.modularui.multiblock.MTELargeFluidExtractorGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTELargeFluidExtractor extends MTEExtendedPowerMultiBlockBase<MTELargeFluidExtractor>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int CASING_INDEX = 48; // Robust Tungstensteel Machine Casing
    private static final int BASE_CASING_COUNT = 24 + 24 + 9;
    private static final int MAX_HATCHES_ALLOWED = 16;

    private static final double BASE_SPEED_BONUS = 1.5;
    private static final double BASE_EU_MULTIPLIER = 0.8;

    private static final double SPEED_PER_COIL = 0.1;
    private static final int PARALLELS_PER_SOLENOID = 8;
    private static final double HEATING_COIL_EU_MULTIPLIER = 0.9;

    // spotless:off
    private static final IStructureDefinition<MTELargeFluidExtractor> STRUCTURE_DEFINITION = StructureDefinition
        .<MTELargeFluidExtractor>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            transpose(
                new String[][] {
                    {"     ", " ccc ", " ccc ", " ccc ", "     "},
                    {"     ", " f f ", "  s  ", " f f ", "     "},
                    {"     ", " f f ", "  s  ", " f f ", "     "},
                    {"     ", " f f ", "  s  ", " f f ", "     "},
                    {"ccccc", "ccccc", "ccscc", "ccccc", "ccccc"},
                    {"fgggf", "ghhhg", "ghshg", "ghhhg", "fgggf"},
                    {"fgggf", "ghhhg", "ghshg", "ghhhg", "fgggf"},
                    {"fgggf", "ghhhg", "ghshg", "ghhhg", "fgggf"},
                    {"cc~cc", "ccccc", "ccccc", "ccccc", "ccccc"},
                }))
        .addElement('c',
            buildHatchAdder(MTELargeFluidExtractor.class)
                .atLeast(InputBus, OutputBus, OutputHatch, Energy, Maintenance)
                .casingIndex(CASING_INDEX) // Robust Tungstensteel Machine Casing
                .hint(1)
                .buildAndChain(
                    onElementPass(
                        MTELargeFluidExtractor::onCasingAdded,
                        ofBlock(GregTechAPI.sBlockCasings4, 0))) // Robust Tungstensteel Machine Casing
        )
        .addElement('g', chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))
        .addElement(
            'h',
            GTStructureChannels.HEATING_COIL.use(
                activeCoils(
                    ofCoil(
                        MTELargeFluidExtractor::setCoilLevel,
                        MTELargeFluidExtractor::getCoilLevel)))
        )
        .addElement(
            's',
            GTStructureChannels.SOLENOID.use(
                ofSolenoidCoil(
                    MTELargeFluidExtractor::setSolenoidLevel,
                    MTELargeFluidExtractor::getSolenoidLevel))
        )
        .addElement(
            'f',
            ofFrame(Materials.BlackSteel)
        )
        .build();
    // spotless:on

    private int glassTier = -1;
    @Nullable
    private HeatingCoilLevel coilLevel = null;
    @Nullable
    private Byte solenoidLevel = null;
    private int casingAmount;
    private boolean structureBadGlassTier = false;

    public boolean getStructureBadCasingCount() {
        return structureBadCasingCount;
    }

    public boolean getStructureBadGlassTier() {
        return structureBadGlassTier;
    }

    public int getGlassTier() {
        return glassTier;
    }

    public int getCasingAmount() {
        return casingAmount;
    }

    private boolean structureBadCasingCount = false;

    public MTELargeFluidExtractor(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTELargeFluidExtractor(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTELargeFluidExtractor> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void clearHatches() {
        super.clearHatches();

        casingAmount = 0;
        structureBadGlassTier = false;
        structureBadCasingCount = false;
        glassTier = -1;
        coilLevel = null;
        solenoidLevel = null;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 2, 8, 0, errors)) return;

        checkCasingMin(errors, casingAmount, BASE_CASING_COUNT - MAX_HATCHES_ALLOWED);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputHatch(errors);
        for (var energyHatch : mEnergyHatches) {
            if (energyHatch.getBaseMetaTileEntity() == null) {
                continue;
            }

            if (energyHatch.getTierForStructure() > glassTier) {
                errors.add(StructureErrors.glassTierNotEnough(energyHatch.getTierForStructure()));
                return;
            }
        }
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 2, 8, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 2, 8, 0, elementBudget, env, false, true);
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
        return super.createCalculator(knobs).setDurationModifier(1.0D / (BASE_SPEED_BONUS + getCoilSpeedBonus(coil)))
            .setEUtDiscount(getEUMultiplier(coil))
            .setParallel(Math.max(1, solenoid == null ? 0 : PARALLELS_PER_SOLENOID * solenoid));
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic().noRecipeCaching();
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTELargeFluidExtractor(this.mName);
    }

    private void onCasingAdded() {
        casingAmount++;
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

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCALargeFluidExtractor,
            TexturesGtBlock.oMCALargeFluidExtractorGlow,
            TexturesGtBlock.oMCALargeFluidExtractorActive,
            TexturesGtBlock.oMCALargeFluidExtractorActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return getCasingTextureForId(CASING_INDEX);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType("Fluid Extractor, LFE")
        .addDynamicParallelInfo(PARALLELS_PER_SOLENOID, TooltipTier.SOLENOID)
        .addMarkdown(
            new ResourceLocation("gregtech", "large-fluid-extractor"),
            ImmutableMap.<String, Object>builder()
                .put("speed", formatNumber(BASE_SPEED_BONUS * 100))
                .put("speed_bonus", formatNumber(SPEED_PER_COIL * 100))
                .put("eu_eff", formatNumber(BASE_EU_MULTIPLIER * 100))
                .put("eu_eff_bonus", formatNumber(HEATING_COIL_EU_MULTIPLIER))
                .build())            
            .beginStructureBlock(5, 9, 5, false)
            .addEnergyHatchGlassTier()
            .addController("Front bottom center")
            .addCasing(BASE_CASING_COUNT - MAX_HATCHES_ALLOWED + "-53", "Robust Tungstensteel Machine Casing", false)
            .addCasing("36", "Any Tiered Glass", true)
            .addCasing("24", "Heating Coil", true)
            .addCasing("24", "Black Steel Frame Box", false)
            .addCasing("7", "Solenoid Superconductor Coil", true)
            .addEnergyHatch("1+", "Any casing", 1)
            .addMaintenanceHatch("1", "Any casing", 1)
            .addInputBus("1+", "Any casing", 1)
            .addOutputBus("0+", "Any casing", 1)
            .addOutputHatch("1+", "Any casing", 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTELargeFluidExtractorGui(this);
    }

    public int getHatchTier() {
        int hatchTier = 0;

        for (var hatch : mEnergyHatches) {
            if (hatch.mTier > hatchTier) hatchTier = hatch.mTier;
        }
        return hatchTier;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.fluidExtractionRecipes;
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
    public String[] getInfoData() {

        ArrayList<String> data = new ArrayList<>(Arrays.asList(super.getInfoData()));

        data.add(
            IGregTechDeviceInformation
                .encode("GT5U.infodata.large_fluid_extractor.max_parallels", YELLOW, getMaxParallelRecipes(), RESET));
        data.add(
            IGregTechDeviceInformation.encode(
                "GT5U.infodata.large_fluid_extractor.heating_coil_speed_bonus",
                YELLOW,
                formatNumber(getCoilSpeedBonus(coilLevel) * 100),
                RESET));
        data.add(
            IGregTechDeviceInformation.encode(
                "GT5U.infodata.large_fluid_extractor.total_speed_multiplier",
                YELLOW,
                formatNumber((BASE_SPEED_BONUS + getCoilSpeedBonus(coilLevel)) * 100),
                RESET));
        data.add(
            IGregTechDeviceInformation.encode(
                "GT5U.infodata.large_fluid_extractor.total_eu_multiplier",
                YELLOW,
                formatNumber(getEUMultiplier(coilLevel) * 100),
                RESET));

        return data.toArray(new String[0]);
    }

    public static double getEUMultiplier(@Nullable HeatingCoilLevel coilLevel) {
        final double heatingBonus = coilLevel == null ? 0
            : GTUtility.powInt(HEATING_COIL_EU_MULTIPLIER, coilLevel.getTier());
        return BASE_EU_MULTIPLIER * heatingBonus;
    }

    public static double getCoilSpeedBonus(@Nullable HeatingCoilLevel coilLevel) {
        return coilLevel == null ? 0 : SPEED_PER_COIL * coilLevel.getTier();
    }
}
