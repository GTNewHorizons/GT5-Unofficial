package gregtech.common.tileentities.machines.multi.turbines;

import java.util.ArrayList;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.objects.XSTR;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.TurbineStatCalculator;

@IMetaTileEntity.SkipGenerateDescription
public class MTELargeTurbineSCSteam extends MTELargeTurbineBase {

    private static final IIconContainer[] TURBINE_ON = {
        Textures.BlockIcons.custom(Mods.GregTech.resourceDomain, "icons/turbines/TURBINE_05") };
    private static final IIconContainer[] TURBINE_OFF = {
        Textures.BlockIcons.custom(Mods.GregTech.resourceDomain, "icons/turbines/TURBINE_15") };
    private static final IIconContainer[] TURBINE_EMPTY = {
        Textures.BlockIcons.custom(Mods.GregTech.resourceDomain, "icons/turbines/TURBINE_25") };

    public MTELargeTurbineSCSteam(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTELargeTurbineSCSteam(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTELargeTurbineSCSteam(mName);
    }

    @Override
    protected boolean useLegacyEfficiencyScaling() {
        return true;
    }

    @Override
    public Casings getTurbineCasing() {
        return Casings.SCTurbineCasing;
    }

    @Override
    public Materials getFrameMaterial() {
        return Materials.Polybenzimidazole;
    }

    @Override
    public Casings getPipeCasing() {
        return Casings.PBIPipeCasing;
    }

    @Override
    public FuelCalculator createFuelCalculator(KnobValues knobs) {
        final TurbineStatCalculator turbine = knobs.get(Knobs.TURBINE_ROTOR)
            .getStats();
        final boolean isLoose = knobs.get(Knobs.LOOSE_FIT);
        final float optimalFlow = isLoose ? turbine.getOptimalLooseSteamFlow() : turbine.getOptimalSteamFlow();
        final float efficiency = isLoose ? turbine.getLooseSteamEfficiency() : turbine.getSteamEfficiency();

        return new FuelCalculator().setFuelUse(fuel -> optimalFlow)
            .setMaxFuelUse((fuel, fuelUse) -> GTUtility.safeInt((long) (fuelUse * 1.25f)))
            .setOutput((fuel, fuelUse, litres) -> {
                if (litres == fuelUse) return GTUtility.safeInt((long) (litres * efficiency));
                final float lossFactor = 1.0f - Math.abs((litres - (float) fuelUse) / (float) fuelUse);
                return Math.max(1, GTUtility.safeInt((long) (litres * lossFactor * efficiency)));
            });
    }

    @Override
    public int fluidIntoPower(ArrayList<FluidStack> aFluids, TurbineStatCalculator turbine,
        FuelCalculator fuelCalculator) {
        int totalFlow = 0;

        realOptFlow = fuelCalculator.getFuelUse();

        int remainingFlow = (int) fuelCalculator.getMaxFuelUse();
        storedFluid = 0;

        FluidStack tSCSteam = FluidRegistry.getFluidStack("supercriticalsteam", 1);
        if (tSCSteam == null) return 0;

        for (int i = 0; i < aFluids.size() && remainingFlow > 0; i++) {
            FluidStack aFluidStack = aFluids.get(i);
            if (aFluidStack == null) continue;

            if (tSCSteam.isFluidEqual(aFluidStack)) {
                int flow = Math.min(aFluidStack.amount, remainingFlow);
                depleteInput(new FluidStack(aFluidStack, flow));

                storedFluid += aFluidStack.amount;
                remainingFlow -= flow;
                totalFlow += flow;
            } else if (GTModHandler.isAnySteam(aFluidStack)) {
                depleteInput(new FluidStack(aFluidStack, aFluidStack.amount));
            }
        }

        if (totalFlow <= 0) return 0;

        addOutputPartial(FluidRegistry.getFluidStack("ic2superheatedsteam", totalFlow));

        return (int) Math.min(fuelCalculator.computeEUt(totalFlow), GTUtility.safeInt(maxPower));
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        return looseFit ? (XSTR.XSTR_INSTANCE.nextInt(2) == 0 ? 0 : 1) : 2;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return new ITexture[] { getTurbineCasing().getCasingTexture(),
            aFacing == side ? (aActive ? TextureFactory.builder()
                .addIcon(TURBINE_ON[0])
                .build()
                : hasTurbine() ? TextureFactory.builder()
                    .addIcon(TURBINE_OFF[0])
                    .build()
                    : TextureFactory.builder()
                        .addIcon(TURBINE_EMPTY[0])
                        .build())
                : getTurbineCasing().getCasingTexture() };
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        return new MultiblockTooltipBuilder()
            .addMachineType(StatCollector.translateToLocalFormatted("gt.mbtt.machine_type.steam_turbine", "LST-SC"))
            .addSpecLines(describeSpec())
            .addMarkdown(new ResourceLocation("gregtech", "large-sc-steam-turbine"))
            .beginStructureBlock(3, 3, 6, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addCasing("14", OrePrefixes.frameGt.getLocalizedNameForItem(getFrameMaterial()), false)
            .addCasing("8-14", getTurbineCasing().getLocalizedName(), false)
            .addCasing("12", getPipeCasing().getLocalizedName(), false)
            .addDynamoHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.back_center_turbine_casing"), 2)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_back_turbine_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_back_turbine_casing"), 1)
            .addOutputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_back_turbine_casing"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.area_3x3_in_front_of_controller"))
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("GT5U.MBTT.Structure.DynamoLimit"))
            .toolTipFinisher();
    }
}
