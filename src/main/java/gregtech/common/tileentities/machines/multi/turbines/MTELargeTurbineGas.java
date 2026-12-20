package gregtech.common.tileentities.machines.multi.turbines;

import static gregtech.api.enums.Textures.BlockIcons.LARGETURBINE_NEW5;
import static gregtech.api.enums.Textures.BlockIcons.LARGETURBINE_NEW_ACTIVE5;
import static gregtech.api.enums.Textures.BlockIcons.LARGETURBINE_NEW_EMPTY5;
import static gregtech.api.enums.Textures.BlockIcons.MACHINE_CASINGS;

import java.util.ArrayList;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import gregtech.GTMod;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.TurbineStatCalculator;

@IMetaTileEntity.SkipGenerateDescription
public class MTELargeTurbineGas extends MTELargeTurbineBase {

    public MTELargeTurbineGas(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTELargeTurbineGas(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTELargeTurbineGas(mName);
    }

    @Override
    public Casings getTurbineCasing() {
        return Casings.StainlessSteelTurbineCasing;
    }

    @Override
    public Materials getFrameMaterial() {
        return Materials.StainlessSteel;
    }

    @Override
    public Casings getPipeCasing() {
        return Casings.TinItemPipeCasing;
    }

    @Override
    public boolean requiresOutputHatch() {
        return false;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return new ITexture[] { MACHINE_CASINGS[1][colorIndex + 1],
            aFacing == side ? (aActive ? TextureFactory.builder()
                .addIcon(LARGETURBINE_NEW_ACTIVE5)
                .build()
                : hasTurbine() ? TextureFactory.builder()
                    .addIcon(LARGETURBINE_NEW5)
                    .build()
                    : TextureFactory.builder()
                        .addIcon(LARGETURBINE_NEW_EMPTY5)
                        .build())
                : getTurbineCasing().getCasingTexture() };
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocalFormatted("gt.mbtt.machine_type.gas_turbine", "LGT"))
            .addSpecLines(describeSpec())
            .addMarkdown(new ResourceLocation("gregtech", "large-gas-turbine"))
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(3, 3, 6, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addCasing("14", OrePrefixes.frameGt.getLocalizedNameForItem(getFrameMaterial()), false)
            .addCasing("8-13", getTurbineCasing().getLocalizedName(), false)
            .addCasing("12", getPipeCasing().getLocalizedName(), false)
            .addDynamoHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.back_center_turbine_casing"), 2)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_back_turbine_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_back_turbine_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_back_turbine_casing"), 1)
            .addOutputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_back_turbine_casing"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.area_3x3_in_front_of_controller"))
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("GT5U.MBTT.Structure.DynamoLimit"))
            .toolTipFinisher();
        return tt;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.gasTurbineFuels;
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -1;
    }

    @Override
    protected boolean filtersFluid() {
        return false;
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return GTMod.proxy.mPollutionLargeGasTurbinePerSecond;
    }

    @Override
    public FuelCalculator createFuelCalculator(KnobValues knobs) {
        final TurbineStatCalculator turbine = knobs.get(Knobs.TURBINE_ROTOR)
            .getStats();
        final boolean isLoose = knobs.get(Knobs.LOOSE_FIT);
        final float optimalEUt = turbine.getOptimalGasEUt();
        final float optimalFlow = isLoose ? turbine.getOptimalLooseGasFlow() : turbine.getOptimalGasFlow();
        final float efficiency = isLoose ? turbine.getLooseGasEfficiency() : turbine.getGasEfficiency();
        final int overflow = turbine.getOverflowEfficiency();

        // a rotor that is too weak for the fuel burns 1 L/t
        return new FuelCalculator().setFuelUse(
            fuel -> optimalEUt < fuel.mSpecialValue ? 1 : GTUtility.safeInt((long) (optimalFlow / fuel.mSpecialValue)))
            .setMaxFuelUse(
                (fuel, fuelUse) -> optimalEUt < fuel.mSpecialValue ? 1
                    : GTUtility.safeInt((long) ((int) fuelUse * (1.5f * overflow))))
            .setOutput((fuel, fuelUse, litres) -> {
                if (optimalEUt < fuel.mSpecialValue) return GTUtility.safeInt((long) optimalEUt);
                int fullOutput = GTUtility.safeInt(litres * fuel.mSpecialValue);
                if (litres != fuelUse) fullOutput *= getOverflowEfficiency((int) litres, (int) fuelUse, overflow);
                return GTUtility.safeInt((long) (fullOutput * efficiency));
            });
    }

    @Override
    public int fluidIntoPower(ArrayList<FluidStack> aFluids, TurbineStatCalculator turbine,
        FuelCalculator fuelCalculator) {
        if (aFluids.isEmpty()) return 0;

        FluidStack firstFuelType = new FluidStack(aFluids.get(0), 0);
        GTRecipe recipe = RecipeMaps.gasTurbineFuels.getBackend()
            .findFuel(firstFuelType);
        if (recipe == null || recipe.mSpecialValue <= 0) return 0;

        final FuelCalculator fuel = fuelCalculator.forFuel(recipe);
        this.realOptFlow = fuel.getFuelUse();

        // If the turbine is too weak for the fuel, consume exactly 1L and output
        // the turbine's optimal EU/t directly rather than trying to scale flow
        if (turbine.getOptimalGasEUt() < recipe.mSpecialValue) {
            depleteInput(new FluidStack(firstFuelType, 1));
            this.storedFluid += 1;
            return (int) fuel.computeEUt(1);
        }

        // Allowed up to 450% optimal flow depending on overflowMultiplier:
        // - 150% if overflowMultiplier = 1
        // - 300% if overflowMultiplier = 2
        // - 450% if overflowMultiplier = 3
        int remainingFlow = (int) fuel.getMaxFuelUse();
        int flow = 0;
        int totalFlow = 0;

        storedFluid = 0;
        for (FluidStack aFluid : aFluids) {
            if (aFluid.isFluidEqual(firstFuelType)) {
                flow = Math.min(aFluid.amount, remainingFlow);
                depleteInput(new FluidStack(aFluid, flow));
                this.storedFluid += aFluid.amount;
                remainingFlow -= flow;
                totalFlow += flow;
            }
        }

        return (int) Math.min(fuel.computeEUt(totalFlow), GTUtility.safeInt(getMaximumOutput()));
    }

    @Override
    protected float getOverflowEfficiency(int totalFlow, int actualOptimalFlow, int overflowMultiplier) {
        // Gas is second most efficient after plasma
        // Uses (overflowMultiplier * 3) - 1 vs plasma's * 3 + 1
        float efficiency;
        if (totalFlow > actualOptimalFlow) {
            efficiency = 1.0f - Math.abs((totalFlow - actualOptimalFlow))
                / ((float) actualOptimalFlow * ((overflowMultiplier * 3) - 1));
        } else {
            efficiency = 1.0f - Math.abs((totalFlow - actualOptimalFlow) / (float) actualOptimalFlow);
        }
        return efficiency;
    }
}
