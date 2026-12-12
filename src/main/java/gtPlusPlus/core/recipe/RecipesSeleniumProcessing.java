package gtPlusPlus.core.recipe;

import static gregtech.api.recipe.RecipeMaps.alloyBlastSmelterRecipes;
import static gregtech.api.recipe.RecipeMaps.chemicalDehydratorRecipes;
import static gregtech.api.recipe.RecipeMaps.industrialCokeOvenRecipes;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.QUARTER_INGOTS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gtPlusPlus.core.util.minecraft.ItemUtils;

public class RecipesSeleniumProcessing {

    public static void init() {

        // Makes Selenium Dioxide
        processCopperRecipes();

        // Liquify the Dried Dioxide
        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.SeleniumDioxide, Shapes.dust, 1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Steam, FluidShapes.fluidGas, 500))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.SeleniumDioxide, FluidShapes.fluidLiquid, 1_000))
            .duration(24 * SECONDS)
            .eut(TierEU.RECIPE_EV / 2)
            .addTo(industrialCokeOvenRecipes);

        // Produce Selenious Acid
        GTValues.RA.stdBuilder()
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 4_000),
                MaterialLibAPI.getFluidStack(Materials.SeleniumDioxide, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.SeleniousAcid, FluidShapes.fluidLiquid, 1_000))
            .duration(24 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(industrialCokeOvenRecipes);

        // Make Selenium
        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Carbon, Shapes.dust, 16))
            .circuit(14)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.SeleniousAcid, FluidShapes.fluidLiquid, 750),
                MaterialLibAPI.getFluidStack(Materials.SulfuricAcid, FluidShapes.fluidLiquid, 8_000))
            .fluidOutputs(
                MaterialLibAPI
                    .getFluidStack(Materials.Selenium, FluidShapes.fluidMolten, 2 * INGOTS + 1 * QUARTER_INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DilutedSulfuricAcid, FluidShapes.fluidLiquid, 12_000))
            .eut(TierEU.RECIPE_IV)
            .duration(5 * MINUTES)
            .addTo(alloyBlastSmelterRecipes);
    }

    public static void processCopperRecipes() {

        // Copper
        GTValues.RA.stdBuilder()
            .itemInputs(ItemUtils.getOrePrefixStack(OrePrefixes.crushedPurified, Materials.Copper, 1))
            .itemOutputs(
                ItemUtils.getOrePrefixStack(OrePrefixes.crushedCentrifuged, Materials.Copper, 1),
                MaterialLibAPI.getStack(Materials.SeleniumDioxide, Shapes.dust, 1))
            .outputChances(100_00, 3_00)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.SeleniumDioxide, FluidShapes.fluidLiquid, 20))
            .eut(TierEU.RECIPE_EV / 2)
            .duration(40 * SECONDS)
            .addTo(chemicalDehydratorRecipes);

        // Tetra
        GTValues.RA.stdBuilder()
            .itemInputs(ItemUtils.getOrePrefixStack(OrePrefixes.crushedPurified, Materials.Tetrahedrite, 1))
            .itemOutputs(
                ItemUtils.getOrePrefixStack(OrePrefixes.crushedCentrifuged, Materials.Tetrahedrite, 1),
                MaterialLibAPI.getStack(Materials.SeleniumDioxide, Shapes.dust, 1))
            .outputChances(100_00, 2_50)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.SeleniumDioxide, FluidShapes.fluidLiquid, 10))
            .eut(TierEU.RECIPE_EV / 2)
            .duration(40 * SECONDS)
            .addTo(chemicalDehydratorRecipes);

        // Chalco
        GTValues.RA.stdBuilder()
            .itemInputs(ItemUtils.getOrePrefixStack(OrePrefixes.crushedPurified, Materials.Chalcopyrite, 1))
            .itemOutputs(
                ItemUtils.getOrePrefixStack(OrePrefixes.crushedCentrifuged, Materials.Chalcopyrite, 1),
                MaterialLibAPI.getStack(Materials.SeleniumDioxide, Shapes.dust, 1))
            .outputChances(100_00, 2_50)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.SeleniumDioxide, FluidShapes.fluidLiquid, 10))
            .eut(TierEU.RECIPE_EV / 2)
            .duration(40 * SECONDS)
            .addTo(chemicalDehydratorRecipes);

        // Malachite
        GTValues.RA.stdBuilder()
            .itemInputs(ItemUtils.getOrePrefixStack(OrePrefixes.crushedPurified, Materials.Malachite, 1))
            .itemOutputs(
                ItemUtils.getOrePrefixStack(OrePrefixes.crushedCentrifuged, Materials.Malachite, 1),
                MaterialLibAPI.getStack(Materials.SeleniumDioxide, Shapes.dust, 1))
            .outputChances(100_00, 2_50)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.SeleniumDioxide, FluidShapes.fluidLiquid, 10))
            .eut(TierEU.RECIPE_EV / 2)
            .duration(40 * SECONDS)
            .addTo(chemicalDehydratorRecipes);
    }
}
