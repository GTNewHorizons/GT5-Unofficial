package gregtech.loaders.postload.recipes;

import static gregtech.api.recipe.RecipeMaps.airIntakePlantRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import galacticgreg.api.enums.DimensionDef;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.metadata.AirIntakeFilterRecipeKey;
import gregtech.api.recipe.metadata.DimensionRecipeKey;
import gregtech.common.tileentities.machines.multi.intake.IntakeFilterType;

public class AirIntakeRecipes implements Runnable {

    private final static int BASE_RECIPE_TIME = 1 * SECONDS;
    private final static int BASE_RECIPE_AMOUNT = 1000;

    @Override
    public void run() {
        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.Air.getGas(BASE_RECIPE_AMOUNT))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.NetherAir.getFluid(BASE_RECIPE_AMOUNT))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Nether)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.ToxicAir.getGas(BASE_RECIPE_AMOUNT))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Everglades)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.LiquidAir.getFluid(BASE_RECIPE_AMOUNT / 2))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Freezing)
            .duration(BASE_RECIPE_TIME * 2)
            .eut(TierEU.RECIPE_HV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.NetherSemiFluid.getFluid(BASE_RECIPE_AMOUNT / 10))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Nether)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Freezing)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_MV)
            .addTo(airIntakePlantRecipes);
    }
}
