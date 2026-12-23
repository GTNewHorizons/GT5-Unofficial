package gregtech.loaders.postload.recipes;

import static gregtech.api.enums.Mods.TinkerConstruct;
import static gregtech.api.recipe.RecipeMaps.distillationTowerRecipes;
import static gregtech.api.recipe.RecipeMaps.distilleryRecipes;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.TICKS;
import static net.minecraftforge.fluids.FluidRegistry.getFluidStack;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Mods;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;

@SuppressWarnings({ "PointlessArithmeticExpression" })
public class DistilleryRecipes implements Runnable {

    @Override
    public void run() {

        distillationTowerRecipes();
        universalDistillationTowerRecipes();

        GTValues.RA.stdBuilder()
            .circuit(24)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Creosote, FluidShapes.fluidGt, 25))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 8))
            .duration(3 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(24)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SeedOil, FluidShapes.fluidGt, 8))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 2))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(24)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FishOil, FluidShapes.fluidGt, 8))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 2))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(24)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Oil, FluidShapes.fluidGt, 12))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 6))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(24)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.OilLight, FluidShapes.fluidGt, 12))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 3))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(24)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.OilMedium, FluidShapes.fluidGt, 12))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 6))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(24)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.OilHeavy, FluidShapes.fluidGt, 12))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 9))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(5)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Biomass, FluidShapes.fluidGt, 40))
            .fluidOutputs(GTUtility.getWater(12))
            .duration(16 * TICKS)
            .eut(24)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(GTUtility.getWater(10))
            .fluidOutputs(GTModHandler.getDistilledWater(10))
            .duration(1 * SECONDS + 5 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(getFluidStack("potion.potatojuice", 2))
            .fluidOutputs(getFluidStack("potion.vodka", 1))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(getFluidStack("potion.lemonade", 2))
            .fluidOutputs(getFluidStack("potion.alcopops", 1))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SluiceSand, Shapes.dust, 1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SluiceJuice, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(GTUtility.getWater(500))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(6)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 200))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.IIIDimethylbenzene, FluidShapes.fluidGt, 30))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(6)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.CharcoalByproducts, FluidShapes.fluidGt, 200))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.IIIDimethylbenzene, FluidShapes.fluidGt, 20))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(7)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 200))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.IVDimethylbenzene, FluidShapes.fluidGt, 30))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(7)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.CharcoalByproducts, FluidShapes.fluidGt, 200))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.IVDimethylbenzene, FluidShapes.fluidGt, 20))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(distilleryRecipes);

        // (NaCl·H2O) = NaCl + H2O

        GTValues.RA.stdBuilder()
            .circuit(1)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Salt, Shapes.dust, 2))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SaltWater, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(GTModHandler.getDistilledWater(1_000))
            .duration(1 * MINUTES + 20 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(distilleryRecipes);

        ItemStack[] fertOutput = Mods.CropsNH.isModLoaded()
            ? new ItemStack[] { GTModHandler.getModItem(Mods.CropsNH.ID, "fertilizer", 1L) }
            : GTValues.emptyItemStackArray;
        GTValues.RA.stdBuilder()
            .circuit(1)
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FermentedBiomass, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.AceticAcid, FluidShapes.fluidGt, 25))
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FermentedBiomass, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(GTUtility.getWater(375))
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(3)
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FermentedBiomass, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Ethanol, FluidShapes.fluidGt, 150))
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(4)
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FermentedBiomass, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Methanol, FluidShapes.fluidGt, 150))
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(5)
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FermentedBiomass, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Ammonia, FluidShapes.fluidGt, 100))
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(6)
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FermentedBiomass, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.CarbonDioxide, FluidShapes.fluidGt, 400))
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(7)
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FermentedBiomass, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 600))
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(17)
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FermentedBiomass, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Biogas, FluidShapes.fluidGt, 1_800))
            .duration(1 * MINUTES + 20 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 100))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Biogas, FluidShapes.fluidGt, 300))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidGt, 100))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 40))
            .duration(8 * SECONDS)
            .eut(24)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(3)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidGt, 100))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Phenol, FluidShapes.fluidGt, 25))
            .duration(8 * SECONDS)
            .eut(24)
            .addTo(distilleryRecipes);
        // Dimethylbenzene

        GTValues.RA.stdBuilder()
            .circuit(5)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.CharcoalByproducts, FluidShapes.fluidGt, 200))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dimethylbenzene, FluidShapes.fluidGt, 20))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(new FluidStack(ItemList.sOilExtraHeavy, 10))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.OilHeavy, FluidShapes.fluidGt, 15))
            .duration(16 * TICKS)
            .eut(24)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidGt, 10))
            .fluidOutputs(new FluidStack(ItemList.sToluene, 4))
            .duration(16 * TICKS)
            .eut(24)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(new FluidStack(ItemList.sToluene, 30))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 30))
            .duration(16 * TICKS)
            .eut(24)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Biomass, FluidShapes.fluidGt, 40))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Ethanol, FluidShapes.fluidGt, 20))
            .duration(16 * TICKS)
            .eut(24)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Biomass, FluidShapes.fluidGt, 20))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Biogas, FluidShapes.fluidGt, 32))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(getFluidStack("potion.wheatyjuice", 75))
            .fluidOutputs(getFluidStack("potion.scotch", 1))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distilleryRecipes);

        if (TinkerConstruct.isModLoaded()) {

            GTValues.RA.stdBuilder()
                .circuit(1)
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 8))
                .fluidOutputs(getFluidStack("glue", 8))
                .duration(1 * TICKS)
                .eut(24)
                .addTo(distilleryRecipes);

            GTValues.RA.stdBuilder()
                .circuit(1)
                .fluidInputs(getFluidStack("glue", 8))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 4))
                .duration(1 * TICKS)
                .eut(24)
                .addTo(distilleryRecipes);

        }
    }

    public void distillationTowerRecipes() {
        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Creosote, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 500))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SeedOil, FluidShapes.fluidGt, 1_400))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 500))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FishOil, FluidShapes.fluidGt, 1_200))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 500))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(GTUtility.getWater(1_000))
            .fluidOutputs(GTModHandler.getDistilledWater(1_000))
            .duration(1 * SECONDS + 12 * TICKS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Oil, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 500))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.OilLight, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 250))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.OilMedium, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 500))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.OilHeavy, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 750))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        // C15H10N2O2(5HCl) = C15H10N2O2 + 5HCl

        GTValues.RA.stdBuilder()
            .itemOutputs(MaterialLibAPI.getStack(Materials.DiphenylmethaneDiisocyanate, Shapes.dust, 29))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.DiphenylmethaneDiisocyanateMixture, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.HydrochloricAcid, FluidShapes.fluidGt, 5_000))
            .duration(2 * MINUTES + 5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Charcoal, Shapes.dustSmall, 1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.CharcoalByproducts, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.WoodVinegar, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.WoodGas, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.IIIDimethylbenzene, FluidShapes.fluidGt, 100))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.Creosote, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Phenol, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.IIIDimethylbenzene, FluidShapes.fluidGt, 150))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(3)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.Creosote, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Phenol, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.IVDimethylbenzene, FluidShapes.fluidGt, 150))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(3)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Charcoal, Shapes.dustSmall, 1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.CharcoalByproducts, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.WoodVinegar, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.WoodGas, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.IVDimethylbenzene, FluidShapes.fluidGt, 100))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(4)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Charcoal, Shapes.dustSmall, 1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.CharcoalByproducts, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.WoodVinegar, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.WoodGas, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Dimethylbenzene, FluidShapes.fluidGt, 20),
                MaterialLibAPI.getFluidStack(Materials.IIIDimethylbenzene, FluidShapes.fluidGt, 60),
                MaterialLibAPI.getFluidStack(Materials.IVDimethylbenzene, FluidShapes.fluidGt, 20))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(4)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.Creosote, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Phenol, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Dimethylbenzene, FluidShapes.fluidGt, 30),
                MaterialLibAPI.getFluidStack(Materials.IIIDimethylbenzene, FluidShapes.fluidGt, 90),
                MaterialLibAPI.getFluidStack(Materials.IVDimethylbenzene, FluidShapes.fluidGt, 30))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(9)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.OilLight, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.SulfuricHeavyFuel, FluidShapes.fluidGt, 70),
                MaterialLibAPI.getFluidStack(Materials.SulfuricLightFuel, FluidShapes.fluidGt, 130),
                MaterialLibAPI.getFluidStack(Materials.SulfuricNaphtha, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.NaphthenicAcid, FluidShapes.fluidGt, 15),
                MaterialLibAPI.getFluidStack(Materials.SulfuricGas, FluidShapes.fluidGt, 1600))
            .duration(1 * SECONDS + 1 * TICKS)
            .eut(TierEU.RECIPE_HV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(9)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.OilMedium, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.SulfuricHeavyFuel, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.SulfuricLightFuel, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.SulfuricNaphtha, FluidShapes.fluidGt, 1_500),
                MaterialLibAPI.getFluidStack(Materials.NaphthenicAcid, FluidShapes.fluidGt, 25),
                MaterialLibAPI.getFluidStack(Materials.SulfuricGas, FluidShapes.fluidGt, 600))
            .duration(1 * SECONDS + 12 * TICKS)
            .eut(TierEU.RECIPE_HV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(9)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Oil, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.SulfuricHeavyFuel, FluidShapes.fluidGt, 300),
                MaterialLibAPI.getFluidStack(Materials.SulfuricLightFuel, FluidShapes.fluidGt, 1_000),
                MaterialLibAPI.getFluidStack(Materials.SulfuricNaphtha, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.NaphthenicAcid, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.SulfuricGas, FluidShapes.fluidGt, 1_200))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_HV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(9)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.OilHeavy, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.SulfuricHeavyFuel, FluidShapes.fluidGt, 1_000),
                MaterialLibAPI.getFluidStack(Materials.SulfuricLightFuel, FluidShapes.fluidGt, 450),
                MaterialLibAPI.getFluidStack(Materials.SulfuricNaphtha, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.NaphthenicAcid, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.SulfuricGas, FluidShapes.fluidGt, 600))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(distillationTowerRecipes);

        // 9C5H12O = 4C6H14O + 5CH4O + 4C4H8

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.MTBEMixture, FluidShapes.fluidGt, 900))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.AntiKnock, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Methanol, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 400))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.MTBEMixtureAlt, FluidShapes.fluidGt, 900))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.AntiKnock, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Methanol, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 400))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        ItemStack[] fertOutput = Mods.CropsNH.isModLoaded()
            ? new ItemStack[] { GTModHandler.getModItem(Mods.CropsNH.ID, "fertilizer", 1L) }
            : GTValues.emptyItemStackArray;
        GTValues.RA.stdBuilder()
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.FermentedBiomass, FluidShapes.fluidGt, 1_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.AceticAcid, FluidShapes.fluidGt, 25),
                GTUtility.getWater(375),
                MaterialLibAPI.getFluidStack(Materials.Ethanol, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Methanol, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Ammonia, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.CarbonDioxide, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 600))
            .duration(3 * SECONDS + 15 * TICKS)
            .eut(TierEU.RECIPE_MV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .itemOutputs(fertOutput)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Biomass, FluidShapes.fluidGt, 3_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.Ethanol, FluidShapes.fluidGt, 1_800),
                MaterialLibAPI.getFluidStack(Materials.Biogas, FluidShapes.fluidGt, 8_000),
                GTUtility.getWater(125))
            .duration(12 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_HV)
            .addTo(distillationTowerRecipes);
        GTValues.RA.stdBuilder()
            .fluidInputs(new FluidStack(ItemList.sOilExtraHeavy, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.OilHeavy, FluidShapes.fluidGt, 1_500))
            .duration(16 * TICKS)
            .eut(2400)
            .addTo(distillationTowerRecipes);
    }

    public void universalDistillationTowerRecipes() {
        addUniversalDistillationRecipewithCircuit(
            MaterialLibAPI.getFluidStack(Materials.CharcoalByproducts, FluidShapes.fluidGt, 1_000),
            1,
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.WoodVinegar, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.WoodGas, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Dimethylbenzene, FluidShapes.fluidGt, 100) },
            MaterialLibAPI.getStack(Materials.Charcoal, Shapes.dustSmall, 1),
            40,
            256);

        addUniversalDistillationRecipewithCircuit(
            MaterialLibAPI.getFluidStack(Materials.WoodGas, FluidShapes.fluidGt, 1_000),
            1,
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.CarbonDioxide, FluidShapes.fluidGt, 390),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 120),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 130),
                MaterialLibAPI.getFluidStack(Materials.CarbonMonoxide, FluidShapes.fluidGt, 240),
                MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGt, 120) },
            GTValues.NI,
            40,
            256);
        addUniversalDistillationRecipewithCircuit(
            MaterialLibAPI.getFluidStack(Materials.WoodVinegar, FluidShapes.fluidGt, 1_000),
            1,
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.AceticAcid, FluidShapes.fluidGt, 100),
                GTUtility.getWater(500), MaterialLibAPI.getFluidStack(Materials.Ethanol, FluidShapes.fluidGt, 10),
                MaterialLibAPI.getFluidStack(Materials.Methanol, FluidShapes.fluidGt, 300),
                MaterialLibAPI.getFluidStack(Materials.Acetone, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.MethylAcetate, FluidShapes.fluidGt, 10) },
            GTValues.NI,
            40,
            256);
        addUniversalDistillationRecipewithCircuit(
            MaterialLibAPI.getFluidStack(Materials.WoodTar, FluidShapes.fluidGt, 1_000),
            1,
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Creosote, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Phenol, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Dimethylbenzene, FluidShapes.fluidGt, 150) },
            GTValues.NI,
            40,
            256);

        addUniversalDistillationRecipewithCircuit(
            MaterialLibAPI.getFluidStack(Materials.OilLight, FluidShapes.fluidGt, 100),
            1,
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.SulfuricHeavyFuel, FluidShapes.fluidGt, 7),
                MaterialLibAPI.getFluidStack(Materials.SulfuricLightFuel, FluidShapes.fluidGt, 13),
                MaterialLibAPI.getFluidStack(Materials.SulfuricNaphtha, FluidShapes.fluidGt, 20),
                MaterialLibAPI.getFluidStack(Materials.SulfuricGas, FluidShapes.fluidGt, 160) },
            null,
            10,
            96);
        addUniversalDistillationRecipewithCircuit(
            MaterialLibAPI.getFluidStack(Materials.OilMedium, FluidShapes.fluidGt, 100),
            1,
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.SulfuricHeavyFuel, FluidShapes.fluidGt, 10),
                MaterialLibAPI.getFluidStack(Materials.SulfuricLightFuel, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.SulfuricNaphtha, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.SulfuricGas, FluidShapes.fluidGt, 60) },
            null,
            20,
            96);
        addUniversalDistillationRecipewithCircuit(
            MaterialLibAPI.getFluidStack(Materials.Oil, FluidShapes.fluidGt, 100),
            1,
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.SulfuricHeavyFuel, FluidShapes.fluidGt, 30),
                MaterialLibAPI.getFluidStack(Materials.SulfuricLightFuel, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.SulfuricNaphtha, FluidShapes.fluidGt, 40),
                MaterialLibAPI.getFluidStack(Materials.SulfuricGas, FluidShapes.fluidGt, 120) },
            null,
            30,
            96);
        addUniversalDistillationRecipewithCircuit(
            MaterialLibAPI.getFluidStack(Materials.OilHeavy, FluidShapes.fluidGt, 100),
            1,
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.SulfuricHeavyFuel, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.SulfuricLightFuel, FluidShapes.fluidGt, 45),
                MaterialLibAPI.getFluidStack(Materials.SulfuricNaphtha, FluidShapes.fluidGt, 15),
                MaterialLibAPI.getFluidStack(Materials.SulfuricGas, FluidShapes.fluidGt, 60) },
            null,
            40,
            288);

        // 2 0.5HCl(Diluted) = HCl + H2O
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.DilutedHydrochloricAcid, FluidShapes.fluidGt, 2_000),
            new FluidStack[] { GTUtility.getWater(1_000),
                MaterialLibAPI.getFluidStack(Materials.HydrochloricAcid, FluidShapes.fluidGt, 1_000) },
            GTValues.NI,
            600,
            64);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Vinegar, FluidShapes.fluidGt, 40),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.AceticAcid, FluidShapes.fluidGt, 5),
                GTUtility.getWater(35) },
            GTValues.NI,
            20,
            64);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.CalciumAcetateSolution, FluidShapes.fluidGt, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Acetone, FluidShapes.fluidGt, 1_000),
                MaterialLibAPI.getFluidStack(Materials.CarbonDioxide, FluidShapes.fluidGt, 1_000) },
            MaterialLibAPI.getStack(Materials.Quicklime, Shapes.dust, 2),
            80,
            480);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.DilutedSulfuricAcid, FluidShapes.fluidGt, 3_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.SulfuricAcid, FluidShapes.fluidGt, 2_000),
                GTUtility.getWater(1_000) },
            GTValues.NI,
            600,
            120);

        // C3H6O = C2H2O + CH4
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Acetone, FluidShapes.fluidGt, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethenone, FluidShapes.fluidGt, 1_000),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_000) },
            GTValues.NI,
            80,
            640);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Gas, FluidShapes.fluidGt, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 60),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 70),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 750),
                MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 20) },
            GTValues.NI,
            240,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 1_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 2_000) },
            null,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 2_000),
                MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGt, 2_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_000) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dust, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_000) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dust, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_000) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dust, 1),
            120,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 2_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 2_000),
                MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGt, 2_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 2_000),
                MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGt, 4_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_250) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_375) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 6),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_500) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 2),
            120,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 500) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 1_000),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 3_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 1_000),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 500) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 2),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 750),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 750) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 3),
            180,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_500) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 6),
            180,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 1_000),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 3_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 3_000),
                MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGt, 2_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 750),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_250) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 2),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_500) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_750) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 4),
            120,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 667),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 667) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 223),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 223),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 445),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 223) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 260),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 926),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 389),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 2_667) },
            GTValues.NI,
            112,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 750),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 188),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 188) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 3),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 1_125),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 188) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 3),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 188),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_125) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dust, 1),
            120,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 334),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 334),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 334),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 334),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 334) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 389),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 556),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 334),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_056) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 1_000),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 2_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 750),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 250) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 1_300),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 400) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 1),
            192,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 313),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_500) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustSmall, 6),
            120,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 667),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 667),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 667) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 1_000),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 2_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_000) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 750),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_063) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 2),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 750),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 750),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 438) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 2),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 2_000) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 11),
            120,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Gas, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_300),
                MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGt, 1_500),
                MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 100) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Gas, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_400),
                MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGt, 3_000),
                MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 150) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Gas, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_500),
                MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGt, 4_000),
                MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 200) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Gas, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 10),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 50) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Gas, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 10),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 600),
                MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 70) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Gas, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 10),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 10),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 300),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 700),
                MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 100) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 1),
            120,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 800),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 300),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 250) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 1_100),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 400) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 1_500),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_500) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidGt, 75),
                MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 40),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 80),
                MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 15),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 35),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 200) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 30),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 65),
                MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 30),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 350),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 350) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 2),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidGt, 25),
                MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 20),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 15),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 300),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 65),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 500) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 3),
            120,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 800),
                MaterialLibAPI.getFluidStack(Materials.Octane, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 125) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 500),
                MaterialLibAPI.getFluidStack(Materials.Octane, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 1_100),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 400) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Octane, FluidShapes.fluidGt, 20),
                MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 1_500),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 1_500) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 40),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 75),
                MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidGt, 60),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 20),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 10),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 50) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 300),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 90),
                MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidGt, 75),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 35),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 30),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 150) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 2),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 30),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 65),
                MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 250) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 3),
            120,
            120);

        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidHydroCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 600),
                MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 75),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 75) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidHydroCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 100) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidHydroCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 250),
                MaterialLibAPI.getFluidStack(Materials.Butane, FluidShapes.fluidGt, 300),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 300),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 175),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 175) },
            GTValues.NI,
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidSteamCracked1, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 300),
                MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 25),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 25),
                MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidGt, 15),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 3),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 30),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 5),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 50) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 1),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidSteamCracked2, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 40),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 200),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 40),
                MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidGt, 25),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 5),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 7),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 75),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 75) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 2),
            120,
            120);
        addUniversalDistillationRecipe(
            MaterialLibAPI.getFluidStack(Materials.HeavyFuel, FluidShapes.fluidSteamCracked3, 1_000),
            new FluidStack[] { MaterialLibAPI.getFluidStack(Materials.LightFuel, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Naphtha, FluidShapes.fluidGt, 125),
                MaterialLibAPI.getFluidStack(Materials.Toluene, FluidShapes.fluidGt, 80),
                MaterialLibAPI.getFluidStack(Materials.Benzene, FluidShapes.fluidGt, 400),
                MaterialLibAPI.getFluidStack(Materials.Butene, FluidShapes.fluidGt, 80),
                MaterialLibAPI.getFluidStack(Materials.Butadiene, FluidShapes.fluidGt, 50),
                MaterialLibAPI.getFluidStack(Materials.Propane, FluidShapes.fluidGt, 10),
                MaterialLibAPI.getFluidStack(Materials.Propene, FluidShapes.fluidGt, 100),
                MaterialLibAPI.getFluidStack(Materials.Ethane, FluidShapes.fluidGt, 15),
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 150),
                MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGt, 150) },
            MaterialLibAPI.getStack(Materials.Carbon, Shapes.dustTiny, 3),
            120,
            120);
    }

    public void addUniversalDistillationRecipewithCircuit(FluidStack aInput, int aCircuit, FluidStack[] aOutputs,
        ItemStack aOutput2, int aDuration, int aEUt) {
        GTRecipeBuilder buildDT = GTValues.RA.stdBuilder()
            .circuit(aCircuit);
        if (aOutput2 != GTValues.NI) {
            buildDT.itemOutputs(aOutput2);
        }
        buildDT.fluidInputs(aInput)
            .fluidOutputs(aOutputs)
            .duration(aDuration)
            .eut(aEUt)
            .addTo(distillationTowerRecipes);

        for (int i = 0; i < Math.min(aOutputs.length, 11); i++) {
            GTRecipeBuilder buildDistillation = GTValues.RA.stdBuilder()
                .circuit(i + 1);
            int ratio = getRatioForDistillery(aInput, aOutputs[i], aOutput2);

            FluidStack aInputDivided = new FluidStack(aInput, Math.max(1, aInput.amount / ratio));
            FluidStack aOutputDivided = new FluidStack(aOutputs[i], Math.max(1, aOutputs[i].amount / ratio));
            ItemStack aOutput2Divided;
            aOutput2Divided = aOutput2;

            if (aOutput2Divided != GTValues.NI) {
                aOutput2Divided.stackSize /= ratio;
                buildDistillation.itemOutputs(aOutput2Divided);
            }

            buildDistillation.fluidInputs(aInputDivided)
                .fluidOutputs(aOutputDivided)
                .duration(2 * aDuration / ratio)
                .eut(aEUt / 4)
                .addTo(distilleryRecipes);
        }
    }

    public void addUniversalDistillationRecipe(FluidStack aInput, FluidStack[] aOutputs, ItemStack aOutput2,
        int aDuration, int aEUt) {
        GTRecipeBuilder buildDT = GTValues.RA.stdBuilder();
        if (aOutput2 != GTValues.NI) {
            buildDT.itemOutputs(aOutput2);
        }
        buildDT.fluidInputs(aInput)
            .fluidOutputs(aOutputs)
            .duration(aDuration)
            .eut(aEUt)
            .addTo(distillationTowerRecipes);

        for (int i = 0; i < Math.min(aOutputs.length, 11); i++) {
            GTRecipeBuilder buildDistillation = GTValues.RA.stdBuilder()
                .circuit(i + 1);
            int ratio = getRatioForDistillery(aInput, aOutputs[i], aOutput2);

            FluidStack aInputDivided = new FluidStack(aInput, Math.max(1, aInput.amount / ratio));
            FluidStack aOutputDivided = new FluidStack(aOutputs[i], Math.max(1, aOutputs[i].amount / ratio));
            ItemStack aOutput2Divided;
            aOutput2Divided = aOutput2;

            if (aOutput2Divided != GTValues.NI) {
                aOutput2Divided.stackSize /= ratio;
                buildDistillation.itemOutputs(aOutput2Divided);
            }

            buildDistillation.fluidInputs(aInputDivided)
                .fluidOutputs(aOutputDivided)
                .duration(2 * aDuration / ratio)
                .eut(aEUt / 4)
                .addTo(distilleryRecipes);
        }
    }

    private static int getRatioForDistillery(FluidStack aInput, FluidStack aOutput, ItemStack aOutput2) {
        int[] divisors = new int[] { 2, 5, 10, 25, 50 };
        int ratio = -1;

        for (int divisor : divisors) {

            if (!isFluidStackDivisibleForDistillery(aInput, divisor)) continue;

            if (!isFluidStackDivisibleForDistillery(aOutput, divisor)) continue;

            if (aOutput2 != null && aOutput2.stackSize % divisor != 0) continue;

            ratio = divisor;
        }

        return Math.max(1, ratio);
    }

    private static boolean isFluidStackDivisibleForDistillery(FluidStack fluidStack, int divisor) {
        return fluidStack.amount % divisor == 0 && fluidStack.amount / divisor >= 25;
    }
}
