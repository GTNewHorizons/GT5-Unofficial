package gregtech.common.tileentities.machines.multi.xlturbines;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gtPlusPlus.core.lib.GTPPCore.RANDOM;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.recipe.maps.FuelBackend;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.common.misc.GTStructureChannels;

@IMetaTileEntity.SkipGenerateDescription
public class MTEXLTurbineGas extends MTEXLTurbineBase {

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_X = 4;
    private static final int OFFSET_Y = 4;
    private static final int OFFSET_Z = 0;
    private static IStructureDefinition<MTEXLTurbineBase> STRUCTURE_DEFINITION = null;
    private static final HashSet<Fluid> BLACKLIST = new HashSet<>();

    static {
        BLACKLIST.add(
            Materials.Benzene.getFluid(0)
                .getFluid());
    }

    public MTEXLTurbineGas(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEXLTurbineGas(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEXLTurbineGas(mName);
    }

    @Override
    public IStructureDefinition<MTEXLTurbineBase> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEXLTurbineBase>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    new String[][] {
                        { "         ", "   GGG   ", "  GEEEG  ", " GEEEEEG ", " GEE~EEG ", " GEEEEEG ", "  GEEEG  ",
                            "   GGG   ", "         " },
                        { "         ", "   GGG   ", "  GD  G  ", " G  D DG ", " G DFD G ", " GD D  G ", "  G  DG  ",
                            "   GGG   ", "         " },
                        { "         ", "    G    ", "   GGG   ", "  G B G  ", " GGBFBGG ", "  G B G  ", "   GGG   ",
                            "    G    ", "         " },
                        { "         ", "         ", "   GGG   ", "  G B G  ", "  GBFBG  ", "  G B G  ", "   GGG   ",
                            "         ", "         " },
                        { "         ", "         ", "   AAA   ", "  A B A  ", "  ABFBA  ", "  A B A  ", "   AAA   ",
                            "         ", "         " },
                        { "         ", "         ", "   AAA   ", "  A   A  ", "  A F A  ", "  A   A  ", "   AAA   ",
                            "         ", "         " },
                        { "         ", "         ", "   AAA   ", "  A B A  ", "  ABFBA  ", "  A B A  ", "   AAA   ",
                            "         ", "         " },
                        { "         ", "         ", "   GGG   ", "  G B G  ", "  GBFBG  ", "  G B G  ", "   GGG   ",
                            "         ", "         " },
                        { "         ", "   GGG   ", "  GGGGG  ", " GG   GG ", " GG F GG ", " GG   GG ", "  GGGGG  ",
                            "   GGG   ", "         " },
                        { "         ", "   G G   ", "  E E E  ", " G     G ", "  E F E  ", " G     G ", "  E E E  ",
                            "   G G   ", "         " },
                        { "         ", "   G G   ", "  E E E  ", " G  D  G ", "  EDCDE  ", " G  D  G ", "  E E E  ",
                            "   G G   ", "         " },
                        { "         ", "   G G   ", "  E E E  ", " G     G ", "  E F E  ", " G     G ", "  E E E  ",
                            "   G G   ", "         " },
                        { "         ", "   GGG   ", "  G   G  ", " G  D  G ", " G DCD G ", " G  D  G ", "  G   G  ",
                            "   GGG   ", "         " },
                        { "   G G   ", "  G G G  ", " G     G ", "G       G", " G  F  G ", "G       G", " G     G ",
                            "  G G G  ", "   G G   " },
                        { "   GGG   ", " GG   GG ", " G     G ", "G   D   G", "G  DCD  G", "G   D   G", " G     G ",
                            " GG   GG ", "   GGG   " },
                        { "  GGGGG  ", " E     E ", "G       G", "G       G", "G   F   G", "G       G", "G       G",
                            " E     E ", "  GGGGG  " },
                        { "  GGAGG  ", " E     E ", "G  D    G", "G   D D G", "A  DCD  A", "G D D   G", "G    D  G",
                            " E     E ", "  GGAGG  " },
                        { "  GAAAG  ", " E     E ", "G       G", "A       A", "A   F   A", "A       A", "G       G",
                            " E     E ", "  GAAAG  " },
                        { "  GAAAG  ", " E     E ", "G    D  G", "A D D   A", "A  DCD  A", "A   D D A", "G  D    G",
                            " E     E ", "  GAAAG  " },
                        { "  GAAAG  ", " E     E ", "G       G", "A       A", "A   F   A", "A       A", "G       G",
                            " E     E ", "  GAAAG  " },
                        { "  GAAAG  ", " ED   DE ", "GDDD  DDG", "A  D DD A", "A   C   A", "A DD D  A", "GDD  DDDG",
                            " ED   DE ", "  GAAAG  " },
                        { "  GAAAG  ", " E     E ", "G       G", "A       A", "A   F   A", "A       A", "G       G",
                            " E     E ", "  GAAAG  " },
                        { "  GGAGG  ", " ED   DE ", "GDD  DDDG", "G DD D  G", "A   C   A", "G  D DD G", "GDDD  DDG",
                            " ED   DE ", "  GGAGG  " },
                        { "  GGGGG  ", " E     E ", "G       G", "G       G", "G   F   G", "G       G", "G       G",
                            " E     E ", "  GGGGG  " },
                        { " GGGGGGG ", "G       G", "G       G", "G       G", "G       G", "G       G", "G       G",
                            "G       G", " GGGGGGG " },
                        { " GGGGGGG ", "G       G", "G       G", "G       G", "G       G", "G       G", "G       G",
                            "G       G", " GGGGGGG " } })
                .addElement('A', chainAllGlasses())
                .addElement('B', Casings.MVSolenoidSuperconductorCoil.asElement())
                .addElement('C', Casings.SteelGearBoxCasing.asElement())
                .addElement('D', getRotorCasing().asElement())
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
        return Casings.ReinforcedGasTurbineCasing;
    }

    @Override
    protected Materials getFrameMaterial() {
        return Materials.StainlessSteel;
    }

    @Override
    public boolean requiresOutputHatch() {
        return false;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocalFormatted("gt.mbtt.machine_type.gas_turbine", "XLGT"))
            .addSpecLines(describeSpec())
            .addMarkdown(new ResourceLocation("gregtech", "xl-gas-turbine"))
            .addSupportAny()
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(9, 9, 26, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_5th_layer"))
            .addCasing(minCasingAmount() + "-345", getCasing().getLocalizedName(), false)
            .addCasing("104", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("80", OrePrefixes.frameGt.getLocalizedNameForItem(getFrameMaterial()), false)
            .addCasing("76", getRotorCasing().getLocalizedName(), false)
            .addCasing("20", Casings.MVSolenoidSuperconductorCoil.getLocalizedName(), false)
            .addCasing("16", Casings.TurbineShaft.getLocalizedName(), false)
            .addCasing("7", Casings.SteelGearBoxCasing.getLocalizedName(), false)
            .addDynamoHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addMufflerHatch("4", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_turbine_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public int minCasingAmount() {
        return 340;
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return 4000;
    }

    @Override
    public RecipeMap<FuelBackend> getRecipeMap() {
        return RecipeMaps.gasTurbineFuels;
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
    public @NotNull CheckRecipeResult checkProcessing() {
        List<FluidStack> fluids = getStoredFluids();
        for (FluidStack fluid : fluids) {
            if (fluid != null && BLACKLIST.contains(fluid.getFluid())) {
                return SimpleCheckRecipeResult.ofFailure("fuel_blacklisted");
            }
        }
        return super.checkProcessing();
    }

    @Override
    public FuelCalculator createFuelCalculator(KnobValues knobs) {
        final TurbineStatCalculator turbine = knobs.get(Knobs.TURBINE_ROTOR)
            .getStats();
        final boolean isLoose = knobs.get(Knobs.LOOSE_FIT);
        final float optimalEUt = turbine.getOptimalGasEUt();
        final float optimalFlow = isLoose ? turbine.getOptimalLooseGasFlow() : turbine.getOptimalGasFlow();
        final float efficiency = isLoose ? turbine.getLooseGasEfficiency() : turbine.getGasEfficiency();

        // a rotor that is too weak for the fuel burns 1 L/t
        return new FuelCalculator()
            .setFuelUse(
                fuel -> optimalEUt < fuel.mSpecialValue ? 1
                    : GTUtility.safeInt((long) (getSpeedMultiplier() * (optimalFlow / fuel.mSpecialValue))))
            .setMaxFuelUse(
                (fuel, fuelUse) -> optimalEUt < fuel.mSpecialValue ? 1
                    : GTUtility.safeInt((long) ((int) fuelUse * MAX_FLOW_RATIO)))
            .setOutput((fuel, fuelUse, litres) -> {
                if (optimalEUt < fuel.mSpecialValue) return GTUtility.safeInt((long) optimalEUt);
                int fullOutput = GTUtility.safeInt(litres * fuel.mSpecialValue);
                if (litres != fuelUse) fullOutput *= computeFlowEfficiency(litres, (float) fuelUse);
                return GTUtility.safeInt((long) (fullOutput * efficiency));
            });
    }

    @Override
    long fluidIntoPower(ArrayList<FluidStack> aFluids, TurbineStatCalculator turbine, FuelCalculator fuelCalculator) {
        if (!aFluids.isEmpty()) {
            FluidStack firstFuelType = new FluidStack(aFluids.get(0), 0); // Identify a SINGLE type of fluid to process.
            // Doesn't matter which one. Ignore the rest!
            GTRecipe recipe = getRecipeMap().getBackend()
                .findFuel(firstFuelType);
            if (recipe == null || recipe.mSpecialValue <= 0) return 0;
            final FuelCalculator fuel = fuelCalculator.forFuel(recipe);
            this.realOptFlow = fuel.getFuelUse();

            if (turbine.getOptimalGasEUt() < recipe.mSpecialValue) {
                // turbine too weak and/or fuel too powerful
                // at least consume 1L
                // wastes the extra fuel and generates aOptFlow directly
                depleteInput(new FluidStack(firstFuelType, 1));
                this.storedFluid += 1;
                return fuel.computeEUt(1);
            }

            // up to 125% of the optimal flow
            int remainingFlow = (int) fuel.getMaxFuelUse();
            int flow = 0;
            int totalFlow = 0;

            storedFluid = 0;
            for (FluidStack aFluid : aFluids) {
                if (aFluid.isFluidEqual(firstFuelType)) {
                    flow = Math.min(aFluid.amount, remainingFlow); // try to use up to 125% of optimal flow
                    depleteInput(new FluidStack(aFluid, flow)); // deplete that amount
                    this.storedFluid += flow;
                    remainingFlow -= flow; // track amount we're allowed to continue depleting from hatches
                    totalFlow += flow; // track total input used
                }
            }
            return fuel.computeEUt(totalFlow);
        }
        return 0;
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        return (RANDOM.nextInt(4) == 0) ? 0 : 1;
    }
}
