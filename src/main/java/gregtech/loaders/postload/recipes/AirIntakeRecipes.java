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

    @Override
    public void run() {
        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.Air.getGas(1000))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.NetherAir.getFluid(1000))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Nether)
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.ToxicAir.getGas(1000))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Everglades)
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.LiquidAir.getFluid(1000))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Freezing)
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.NetherSemiFluid.getFluid(1000))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Nether)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Freezing)
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);
    }
}
