package gregtech.loaders.postload.recipes;

import static gregtech.api.recipe.RecipeMaps.airIntakePlantRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import galacticgreg.api.enums.DimensionDef;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.metadata.AirIntakePlantRecipeKey;

public class AirIntakeRecipes implements Runnable {

    @Override
    public void run() {
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.IntakePlant_Driver.get(0))
            .fluidOutputs(Materials.Air.getGas(1000))
            .metadata(AirIntakePlantRecipeKey.INSTANCE, DimensionDef.Overworld)
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.IntakePlant_Driver.get(0))
            .fluidOutputs(Materials.NetherAir.getFluid(1000))
            .metadata(AirIntakePlantRecipeKey.INSTANCE, DimensionDef.Nether)
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.IntakePlant_Driver.get(0))
            .fluidOutputs(Materials.ToxicAir.getGas(1000))
            .metadata(AirIntakePlantRecipeKey.INSTANCE, DimensionDef.Everglades)
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);
    }
}
