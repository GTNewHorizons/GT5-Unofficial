package gregtech.common.tileentities.machines.multi.turbines;

import static gregtech.api.enums.Textures.BlockIcons.LARGETURBINE_NEW5;
import static gregtech.api.enums.Textures.BlockIcons.LARGETURBINE_NEW_ACTIVE5;
import static gregtech.api.enums.Textures.BlockIcons.LARGETURBINE_NEW_EMPTY5;
import static gregtech.api.enums.Textures.BlockIcons.MACHINE_CASINGS;

import java.util.List;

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
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;

@IMetaTileEntity.SkipGenerateDescription
public class MTELargeTurbineGas extends MTELargeTurbineBase {

    public static final MachineSpec<MTELargeTurbineGas> SPEC = MachineSpec
        .generatorBuilder(MTELargeTurbineGas.class, MTELargeTurbineBase.SPEC)
        .add(new TurbineOutput(TurbineFuel.GAS, overflow -> 1.5 * overflow, overflow -> 3 * overflow - 1))
        .build();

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
    public long fluidIntoPower(List<FluidStack> aFluids, FuelCalculator fuelCalculator) {
        if (aFluids.isEmpty()) return 0;

        FluidStack firstFuelType = new FluidStack(aFluids.get(0), 0);
        GTRecipe recipe = RecipeMaps.gasTurbineFuels.getBackend()
            .findFuel(firstFuelType);
        if (recipe == null || recipe.mSpecialValue <= 0) return 0;

        final FuelCalculator fuel = fuelCalculator.forFuel(recipe);
        this.realOptFlow = fuel.getFuelUse();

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

        return fuel.computeEUt(totalFlow);
    }
}
