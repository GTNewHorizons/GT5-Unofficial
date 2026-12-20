package gregtech.common.tileentities.machines.multi.nanochip.modules;

import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OPTICAL_ORGANIZER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OPTICAL_ORGANIZER_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OPTICAL_ORGANIZER_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OPTICAL_ORGANIZER_GLOW;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.HatchElement;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.tileentities.machines.multi.nanochip.MTENanochipAssemblyModuleBase;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitCalibration;
import gregtech.common.tileentities.machines.multi.nanochip.util.ModuleStructureDefinition;
import gregtech.common.tileentities.machines.multi.nanochip.util.ModuleTypes;

@IMetaTileEntity.SkipGenerateDescription
public class MTEOpticalOrganizerModule extends MTENanochipAssemblyModuleBase<MTEOpticalOrganizerModule> {

    protected static final int OPTICAL_OFFSET_X = 3;
    protected static final int OPTICAL_OFFSET_Y = 7;
    protected static final int OPTICAL_OFFSET_Z = 0;
    private static final float GRADE_3_WATER_DISCOUNT = 0.8f;
    private static final float GRADE_4_WATER_DISCOUNT = 0.6f;
    private static final float GRADE_5_SPEED_MODIFIER = 0.9f;
    private static final float GRADE_6_SPEED_MODIFIER = 0.7f;
    private static final float GRADE_7_EU_MULTIPLIER = 0.9f;
    private static final float GRADE_8_EU_MULTIPLIER = 0.7f;

    private static final List<BoostingWater> WATER_LIST = ImmutableList.of(
        new BoostingWater(Materials.Grade3PurifiedWater, 1000, GRADE_3_WATER_DISCOUNT, 1, 1),
        new BoostingWater(Materials.Grade4PurifiedWater, 800, GRADE_4_WATER_DISCOUNT, 1, 1),
        new BoostingWater(Materials.Grade5PurifiedWater, 800, 1, GRADE_5_SPEED_MODIFIER, 1),
        new BoostingWater(Materials.Grade6PurifiedWater, 600, 1, GRADE_6_SPEED_MODIFIER, 1),
        new BoostingWater(Materials.Grade7PurifiedWater, 600, 1, 1, GRADE_7_EU_MULTIPLIER),
        new BoostingWater(Materials.Grade8PurifiedWater, 400, 1, 1, GRADE_8_EU_MULTIPLIER));

    private static final Knob<BoostingWater> FIRST_WATER = createWaterKnob("gregtech:optical_organizer_first_water");
    private static final Knob<BoostingWater> SECOND_WATER = createWaterKnob("gregtech:optical_organizer_second_water");
    public static final MachineSpec<MTEOpticalOrganizerModule> SPEC = MachineSpec
        .builder(MTEOpticalOrganizerModule.class, MTENanochipAssemblyModuleBase.SPEC)
        .knob(FIRST_WATER, machine -> machine.firstWater)
        .knob(SECOND_WATER, machine -> machine.secondWater)
        .build();

    protected static final String[][] OPTICAL_STRING = new String[][] {
        { "       ", " BBCBB ", " AACAA ", "   C   ", "   C   ", "   C   ", " AACAA " },
        { " AAAAA ", "BBBCBBB", "ABD DBA", " BD DB ", " BD DB ", " BD DB ", "ABD DBA" },
        { " A   A ", "BBCCCBB", "AD   DA", " DCCCD ", " D   D ", " DCCCD ", "AD   DA" },
        { " A   A ", "CCCBCCC", "C  C  C", "C CCC C", "C     C", "C CCC C", "C  C  C" },
        { " A   A ", "BBCCCBB", "AD   DA", " DCCCD ", " D   D ", " DCCCD ", "AD   DA" },
        { " AAAAA ", "BBBCBBB", "ABD DBA", " BD DB ", " BD DB ", " BD DB ", "ABD DBA" },
        { "       ", " BBCBB ", " AACAA ", "   C   ", "   C   ", "   C   ", " AACAA " } };
    public static final IStructureDefinition<MTEOpticalOrganizerModule> STRUCTURE_DEFINITION = ModuleStructureDefinition
        .<MTEOpticalOrganizerModule>builder()
        .addShape(STRUCTURE_PIECE_MAIN, OPTICAL_STRING)
        // Awakened Draconium Frame Box
        .addElement('A', ofFrame(Materials.DraconiumAwakened))
        // Nanochip Mesh Interface Casing
        .addElement('B', Casings.NanochipMeshInterfaceCasing.asElement())
        // Nanochip Reinforcement Casing
        .addElement('C', Casings.NanochipReinforcementCasing.asElement())
        // Nanochip Glass
        .addElement('D', Casings.NanochipComplexGlass.asElement())
        .build();

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return createNanochipModuleTextures(
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_OPTICAL_ORGANIZER,
            OVERLAY_FRONT_OPTICAL_ORGANIZER_GLOW,
            OVERLAY_FRONT_OPTICAL_ORGANIZER_ACTIVE,
            OVERLAY_FRONT_OPTICAL_ORGANIZER_ACTIVE_GLOW);
    }

    public MTEOpticalOrganizerModule(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    protected MTEOpticalOrganizerModule(String aName) {
        super(aName);
    }

    @Override
    public ModuleTypes getModuleType() {
        return ModuleTypes.OpticalOrganizer;
    }

    @Override
    public IStructureDefinition<MTEOpticalOrganizerModule> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public int structureOffsetX() {
        return OPTICAL_OFFSET_X;
    }

    @Override
    public int structureOffsetY() {
        return OPTICAL_OFFSET_Y;
    }

    @Override
    public int structureOffsetZ() {
        return OPTICAL_OFFSET_Z;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        super.checkMachine(aBaseMetaTileEntity, aStack, errors);
        if (!errors.isEmpty()) return;
        checkHasInputHatch(errors);
        checkHatchMax(errors, HatchElement.InputHatch, 2);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        // spotless:off
        return new MultiblockTooltipBuilder().addMachineType(getModuleType().getMachineModeText())
            .addSpecLines(describeSpec())
            .addMarkdown(
                new ResourceLocation("gregtech", "nanochip-optical-organizer"),
                ImmutableMap.<String, Object>builder()
                    .put("amount3", WATER_LIST.get(0).amount)
                    .put("amount4", WATER_LIST.get(1).amount)
                    .put("amount5", WATER_LIST.get(2).amount)
                    .put("amount6", WATER_LIST.get(3).amount)
                    .put("amount7", WATER_LIST.get(4).amount)
                    .put("amount8", WATER_LIST.get(5).amount)
                    .put("bonus3", GRADE_3_WATER_DISCOUNT)
                    .put("bonus4", GRADE_4_WATER_DISCOUNT)
                    .put("bonus5", GRADE_5_SPEED_MODIFIER)
                    .put("bonus6", GRADE_6_SPEED_MODIFIER)
                    .put("bonus7", GRADE_7_EU_MULTIPLIER)
                    .put("bonus8", GRADE_8_EU_MULTIPLIER)
                    .build())
            .beginStructureBlock(7, 10, 7, false)
            .addController(translateToLocal("GT5U.tooltip.nac.interface.structure.module_controller"))
            // Nanochip Reinforcement Casing
            .addCasing("56", translateToLocal("gt.blockcasings12.2.name"), false)
            // Nanochip Mesh Interface Casing
            .addCasing("49", translateToLocal("gt.blockcasings12.1.name"), false)
            // Awakened Draconium Frame Box
            .addCasing("48", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.DraconiumAwakened), false)
            // Nanochip Complex Glass
            .addCasing("40", translateToLocal("gt.blockglass1.8.name"), false)
            .addInputHatch("1-2", translateToLocal("GT5U.tooltip.nac.interface.structure.module_hatches"), 3)
            .addMiscHatch("0+", TOOLTIP_VCI_LONG, translateToLocal("GT5U.tooltip.nac.interface.structure.module_hatches"), 3)
            .addMiscHatch("0+", TOOLTIP_VCO_LONG, translateToLocal("GT5U.tooltip.nac.interface.structure.module_hatches"), 3)
            .addStructureInfo("")
            .addStructureFooter(translateToLocal("GT5U.tooltip.nac.interface.structure.module_cost"))
            .addStructureFooter(translateToLocal("GT5U.tooltip.nac.interface.structure.module_power"))
            .toolTipFinisher();
        // spotless:on
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEOpticalOrganizerModule(this.mName);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.nanochipOpticalOrganizer;
    }

    private float waterDiscount = 1;

    @Override
    protected float getModuleDurationModifier(KnobValues knobs) {
        final BoostingWater first = knobs.get(FIRST_WATER);
        final BoostingWater second = knobs.get(SECOND_WATER);
        return multiplyBoosts(first.speedModifier, second.speedModifier, knobs.get(CALIBRATION));
    }

    @Override
    protected float getEUDiscountModifier(KnobValues knobs, GTRecipe recipe) {
        final BoostingWater first = knobs.get(FIRST_WATER);
        final BoostingWater second = knobs.get(SECOND_WATER);
        return multiplyBoosts(first.euMultiplier, second.euMultiplier, knobs.get(CALIBRATION));
    }

    // the highest optical calibration doubles the effect of each water
    private static float multiplyBoosts(float first, float second,
        @Nullable CircuitCalibration.CalibrationThreshold threshold) {
        final float boost = first * second;
        return threshold == CircuitCalibration.OPTICAL.tier3 ? boost * first * second : boost;
    }

    BoostingWater firstWater = null;
    BoostingWater secondWater = null;

    @Override
    public @NotNull CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
        firstWater = null;
        secondWater = null;

        for (MTEHatchInput hatch : mInputHatches) {
            if (firstWater != null && secondWater != null) break;

            final List<BoostingWater> fluid = WATER_LIST.stream()
                .filter(candidate -> drain(hatch, candidate.water.getFluid(candidate.amount), false))
                .toList();

            if (fluid.size() >= 2) {
                firstWater = fluid.get(0);
                secondWater = fluid.get(1);
            } else if (fluid.size() == 1) {
                if (firstWater == null) {
                    firstWater = fluid.get(0);
                } else {
                    secondWater = fluid.get(0);
                }
            }
        }
        if (firstWater == null || secondWater == null || (firstWater.water == secondWater.water)) {
            return CheckRecipeResultRegistry.NAC_OPTICAL_MISSING_WATER;
        }
        waterDiscount = multiplyBoosts(firstWater.waterDiscount, secondWater.waterDiscount, baseMulti.currentThreshold);
        return super.validateRecipe(recipe);
    }

    @Override
    protected void runMachine(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.runMachine(aBaseMetaTileEntity, aTick);
        if (mMaxProgresstime > 0 && aTick % 20 == 0) {
            if (this.firstWater != null) {
                FluidStack firstStack = firstWater.getStack(waterDiscount);
                if (!this.depleteInput(firstStack)) stopMachine(ShutDownReasonRegistry.outOfFluid(firstStack));
            }
            if (this.secondWater != null) {
                FluidStack secondStack = secondWater.getStack(waterDiscount);
                if (!this.depleteInput(secondStack)) stopMachine(ShutDownReasonRegistry.outOfFluid(secondStack));
            }
        }
    }

    private static Knob<BoostingWater> createWaterKnob(String id) {
        return Knob.ofValues(id, WATER_LIST, boostingWater -> boostingWater.water.getLocalizedName())
            .inItem(
                "gt.knob.place.input_hatch",
                boostingWater -> GTUtility.getFluidDisplayStack(boostingWater.getStack(1), true));
    }

    private record BoostingWater(Materials water, int amount, float waterDiscount, float speedModifier,
        float euMultiplier) {

        public FluidStack getStack(float waterDiscount) {
            return this.water.getFluid((long) (waterDiscount * this.amount));
        }
    }
}
