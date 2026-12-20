package gregtech.common.tileentities.machines.multi.xlturbines;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.GTLoggers.GT_FML_LOGGER;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.ArrayList;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.maps.FuelBackend;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.misc.GTStructureChannels;
import gtPlusPlus.core.util.math.MathUtils;

@IMetaTileEntity.SkipGenerateDescription
public class MTEXLTurbinePlasma extends MTEXLTurbineBase {

    private static final int DURATION = 20;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_X = 4;
    private static final int OFFSET_Y = 4;
    private static final int OFFSET_Z = 1;
    private static IStructureDefinition<MTEXLTurbineBase> STRUCTURE_DEFINITION = null;

    public MTEXLTurbinePlasma(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEXLTurbinePlasma(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEXLTurbinePlasma(mName);
    }

    @Override
    public IStructureDefinition<MTEXLTurbineBase> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEXLTurbineBase>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    new String[][] {
                        { "         ", "         ", "   GGG   ", "  G   G  ", "  G   G  ", "  G   G  ", "   GGG   ",
                            "         ", "         " },
                        { "         ", "         ", "   GEG   ", "  GEEEG  ", "  EE~EE  ", "  GEEEG  ", "   GEG   ",
                            "         ", "         " },
                        { "         ", "         ", "   GEG   ", "  G C G  ", "  ECFCE  ", "  G C G  ", "   GEG   ",
                            "         ", "         " },
                        { "         ", "         ", "   GEG   ", "  G   G  ", "  E F E  ", "  G   G  ", "   GEG   ",
                            "         ", "         " },
                        { "         ", "         ", "   GGG   ", "  G   G  ", "  G F G  ", "  G   G  ", "   GGG   ",
                            "         ", "         " },
                        { "         ", "         ", "   AAA   ", "  A   A  ", "  A F A  ", "  A   A  ", "   AAA   ",
                            "         ", "         " },
                        { "         ", "         ", "   AAA   ", "  A   A  ", "  A F A  ", "  A   A  ", "   AAA   ",
                            "         ", "         " },
                        { "         ", "         ", "   AAA   ", "  A   A  ", "  A F A  ", "  A   A  ", "   AAA   ",
                            "         ", "         " },
                        { "         ", "         ", "   GGG   ", "  G   G  ", "  G F G  ", "  G   G  ", "   GGG   ",
                            "         ", "         " },
                        { "         ", "    G    ", "  GG GG  ", "  G   G  ", " G  F  G ", "  G   G  ", "  GG GG  ",
                            "    G    ", "         " },
                        { "         ", "    G    ", "  GG GG  ", "  G   G  ", " G  F  G ", "  G   G  ", "  GG GG  ",
                            "    G    ", "         " },
                        { "         ", "   G G   ", "  D D D  ", " G  C  G ", "  DCBCD  ", " G  C  G ", "  D D D  ",
                            "   G G   ", "         " },
                        { "         ", "   G G   ", "  D D D  ", " G     G ", "  D F D  ", " G     G ", "  D D D  ",
                            "   G G   ", "         " },
                        { "    G    ", "  GGGGG  ", " GG   GG ", " G  C  G ", "GG CBC GG", " G  C  G ", " GG   GG ",
                            "  GGGGG  ", "    G    " },
                        { "    G    ", " GGGGGGG ", " GG   GG ", " G     G ", "GG  F  GG", " G     G ", " GG   GG ",
                            " GGGGGGG ", "    G    " },
                        { "   G G   ", " EDGDGDE ", " D     D ", "GG  C  GG", " D CBC D ", "GG  C  GG", " D     D ",
                            " EDGDGDE ", "   G G   " },
                        { "   G G   ", " EDGDGDE ", " D     D ", "GG     GG", " D  F  D ", "GG     GG", " D     D ",
                            " EDGDGDE ", "   G G   " },
                        { "   G G   ", " EDGDGDE ", " D C   D ", "GG  C CGG", " D CBC D ", "GGC C  GG", " D   C D ",
                            " EDGDGDE ", "   G G   " },
                        { "  GGGGG  ", " G     G ", "G       G", "G       G", "G   F   G", "G       G", "G       G",
                            " G     G ", "  GGGGG  " },
                        { "  GGGGG  ", " G     G ", "G    C  G", "G C C   G", "G  CBC  G", "G   C C G", "G  C    G",
                            " G     G ", "  GGGGG  " },
                        { "  DGDGD  ", " D     D ", "D       D", "G       G", "D   F   D", "G       G", "D       D",
                            " D     D ", "  DGDGD  " },
                        { "  DGDGD  ", " DC   CD ", "DCCC  CCD", "G  C CC G", "D   B   D", "G CC C  G", "DCC  CCCD",
                            " DC   CD ", "  DGDGD  " },
                        { "  DGDGD  ", " D     D ", "D       D", "G       G", "D   F   D", "G       G", "D       D",
                            " D     D ", "  DGDGD  " },
                        { "  GGGGG  ", " GC   CG ", "GCC  CCCG", "G CC C  G", "G   B   G", "G  C CC G", "GCCC  CCG",
                            " GC   CG ", "  GGGGG  " },
                        { "  GGGGG  ", " G     G ", "G       G", "G       G", "G   F   G", "G       G", "G       G",
                            " G     G ", "  GGGGG  " },
                        { "    G    ", "  GG GG  ", " G     G ", " G     G ", "G       G", " G     G ", " G     G ",
                            "  GG GG  ", "    G    " } })
                .addElement('A', chainAllGlasses())
                .addElement('B', Casings.SteelGearBoxCasing.asElement())
                .addElement('C', getRotorCasing().asElement())
                .addElement('D', Casings.NaquadahCoilBlock.asElement())
                .addElement('E', ofFrame(getFrameMaterial()))
                .addElement('F', Casings.TurbineShaft.asElement())
                .addElement(
                    'G',
                    lazy(
                        t -> buildHatchAdder(MTEXLTurbineBase.class).atLeastList(t.getAllowedHatches())
                            .casingIndex(t.getCasing().textureId)
                            .hint(1)
                            .buildAndChain(
                                onElementPass(
                                    x -> ++casingAmount,
                                    t.getCasing()
                                        .asElement()))))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected int getStructureOffsetX() {
        return OFFSET_X;
    }

    @Override
    protected int getStructureOffsetY() {
        return OFFSET_Y;
    }

    @Override
    protected int getStructureOffsetZ() {
        return OFFSET_Z;
    }

    @Override
    protected Casings getCasing() {
        return Casings.ReinforcedPlasmaTurbineCasing;
    }

    @Override
    protected Materials getFrameMaterial() {
        return Materials.TungstenSteel;
    }

    @Override
    protected Casings getRotorCasing() {
        return Casings.TungstensteelPipeCasing;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocalFormatted("gt.mbtt.machine_type.plasma_turbine", "XLPT"))
            .addSpecLines(describeSpec())
            .addMarkdown(new ResourceLocation("gregtech", "xl-plasma-turbine"))
            .addSupportAny()
            .beginStructureBlock(9, 9, 26, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_5th_layer"))
            .addCasing(minCasingAmount() + "-352", getCasing().getLocalizedName(), false)
            .addCasing("100", Casings.NaquadahCoilBlock.getLocalizedName(), false)
            .addCasing("72", getRotorCasing().getLocalizedName(), false)
            .addCasing("36", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("32", OrePrefixes.frameGt.getLocalizedNameForItem(getFrameMaterial()), false)
            .addCasing("16", Casings.TurbineShaft.getLocalizedName(), false)
            .addCasing("7", Casings.SteelGearBoxCasing.getLocalizedName(), false)
            .addDynamoHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addOutputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public RecipeMap<FuelBackend> getRecipeMap() {
        return RecipeMaps.plasmaFuels;
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -20;
    }

    @Override
    protected boolean filtersFluid() {
        return false;
    }

    @Override
    public int minCasingAmount() {
        return 330;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        try {
            if (!validateTurbinesForProcessing()) {
                return CheckRecipeResultRegistry.NO_TURBINE_FOUND;
            }

            ItemStack turbineItem = getPrimaryTurbine();
            if (turbineItem == null) {
                stopMachine(ShutDownReasonRegistry.NO_TURBINE);
                return CheckRecipeResultRegistry.NO_TURBINE_FOUND;
            }
            TurbineStatCalculator turbine = new TurbineStatCalculator(
                (MetaGeneratedTool) turbineItem.getItem(),
                turbineItem);

            ArrayList<FluidStack> tFluids = getStoredFluids();

            if (!tFluids.isEmpty()) {
                if (baseEff == 0 || optFlow == 0
                    || counter >= 512
                    || getBaseMetaTileEntity().hasWorkJustBeenEnabled()
                    || getBaseMetaTileEntity().hasInventoryBeenModified()) {
                    counter = 0;

                    float aTotalBaseEff = turbine.getPlasmaEfficiency() * 10000;
                    float aTotalOptimalFlow = turbine.getOptimalPlasmaFlow() * getSpeedMultiplier();

                    if (aTotalOptimalFlow < 0) {
                        aTotalOptimalFlow = 100;
                    }

                    Materials turbineMaterial = MetaGeneratedTool.getPrimaryMaterial(turbineItem);
                    flowMultipliers[0] = turbineMaterial.mSteamMultiplier;
                    flowMultipliers[1] = turbineMaterial.mGasMultiplier;
                    flowMultipliers[2] = turbineMaterial.mPlasmaMultiplier;
                    baseEff = MathUtils.roundToClosestInt(aTotalBaseEff);
                    optFlow = MathUtils.roundToClosestInt(aTotalOptimalFlow);
                    if (optFlow <= 0 || baseEff <= 0) {
                        stopMachine(ShutDownReasonRegistry.NONE);
                        return CheckRecipeResultRegistry.NO_FUEL_FOUND;
                    }
                } else {
                    counter++;
                }
            }

            long newPower = fluidIntoPower(tFluids, turbine, readFuelCalculator());
            long difference = newPower - lEUt;
            int maxChangeAllowed = Math.max(200, GTUtility.safeInt(Math.abs(difference) / 5));

            if (Math.abs(difference) > maxChangeAllowed) {
                int change = maxChangeAllowed * (difference > 0 ? 1 : -1);
                lEUt += change;
            } else {
                lEUt = newPower;
            }
            if (lEUt <= 0) {
                lEUt = 0;
                mEfficiency = 0;
                return CheckRecipeResultRegistry.NO_FUEL_FOUND;
            } else {
                mMaxProgresstime = DURATION;
                mEfficiencyIncrease = 200;
                return CheckRecipeResultRegistry.GENERATING;
            }
        } catch (Exception t) {
            GT_FML_LOGGER.error("Error while checking XL plasma turbine fuel", t);
            return CheckRecipeResultRegistry.CRASH;
        }
    }

    @Override
    public FuelCalculator createFuelCalculator(KnobValues knobs) {
        final TurbineStatCalculator turbine = knobs.get(Knobs.TURBINE_ROTOR)
            .getStats();
        final boolean isLoose = knobs.get(Knobs.LOOSE_FIT);
        final float optimalFlow = isLoose ? turbine.getOptimalLoosePlasmaFlow() : turbine.getOptimalPlasmaFlow();
        final float efficiency = isLoose ? turbine.getLoosePlasmaEfficiency() : turbine.getPlasmaEfficiency();
        final int euPerTurbine = MathUtils.roundToClosestInt(turbine.getOptimalPlasmaEUt());

        return new FuelCalculator().setDuration(fuel -> DURATION)
            .setFuelUse(
                fuel -> GTUtility
                    .safeInt((long) ((getSpeedMultiplier() * optimalFlow * DURATION) / (double) fuel.mSpecialValue)))
            .setMaxFuelUse((fuel, fuelUse) -> GTUtility.safeInt((long) ((int) fuelUse * MAX_FLOW_RATIO)))
            .setOutput((fuel, fuelUse, litres) -> {
                int fullOutput = GTUtility.safeInt((long) (fuel.mSpecialValue / (double) DURATION * litres));
                if (litres != fuelUse) {
                    fullOutput *= 1.0D - Math.abs((litres - (int) fuelUse) / (float) fuelUse);
                }
                final int turbineOutput = GTUtility.safeInt((long) (efficiency * fullOutput));
                return (long) (turbineOutput * computeFuelEfficiency(fuel.mSpecialValue, euPerTurbine));
            });
    }

    /** A fuel with few EU per litre loses output in a strong rotor. */
    private static float computeFuelEfficiency(int fuelValue, int euPerTurbine) {
        if (euPerTurbine <= 0) return 1;
        final float scaledValue = fuelValue * 0.005f;
        return Math.min(1.0f, scaledValue * scaledValue / euPerTurbine);
    }

    @Override
    long fluidIntoPower(ArrayList<FluidStack> aFluids, TurbineStatCalculator turbine, FuelCalculator fuelCalculator) {
        if (!aFluids.isEmpty()) {
            FluidStack firstFuelType = new FluidStack(aFluids.get(0), 0);
            GTRecipe recipe = getRecipeMap().getBackend()
                .findFuel(firstFuelType);
            if (recipe == null || recipe.mSpecialValue <= 0) return 0;

            final FuelCalculator fuel = fuelCalculator.forFuel(recipe);
            realOptFlow = fuel.getFuelUse();
            int remainingFlow = (int) fuel.getMaxFuelUse();
            int flow = 0;
            int totalFlow = 0;

            storedFluid = 0;
            for (FluidStack aFluid : aFluids) {
                if (aFluid.isFluidEqual(firstFuelType)) {
                    flow = Math.min(aFluid.amount, remainingFlow);
                    depleteInput(new FluidStack(aFluid, flow));
                    storedFluid += flow;
                    remainingFlow -= flow;
                    totalFlow += flow;
                }
            }
            String fn = FluidRegistry.getFluidName(firstFuelType);
            String[] nameSegments = fn.split("\\.", 2);
            if (nameSegments.length == 2) {
                String outputName = nameSegments[1];
                FluidStack output = FluidRegistry.getFluidStack(outputName, totalFlow);
                if (output == null) {
                    output = FluidRegistry.getFluidStack("molten." + outputName, totalFlow);
                }
                if (output != null) {
                    addOutputPartial(output);
                }
            }
            return fuel.computeEUt(totalFlow);
        }
        return 0;
    }
}
