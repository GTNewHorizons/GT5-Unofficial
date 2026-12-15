package gregtech.loaders.postload.recipes;

import static gregtech.api.recipe.RecipeMaps.airIntakePlantRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import bartworks.system.material.WerkstoffLoader;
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

        // base intake recipes
        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.Air.getGas(BASE_RECIPE_AMOUNT))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidOutputs(Materials.Ozone.getGas(BASE_RECIPE_AMOUNT / 2))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_IV)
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

        // behavior freezing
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

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.ToxicSlurry.getFluid(BASE_RECIPE_AMOUNT / 4))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Everglades)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Freezing)
            .duration(BASE_RECIPE_TIME * 3)
            .eut(TierEU.RECIPE_EV)
            .addTo(airIntakePlantRecipes);

        // behavior Noble
        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidOutputs(Materials.Argon.getGas(BASE_RECIPE_AMOUNT / 10))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Noble)
            .duration(BASE_RECIPE_TIME * 5)
            .eut(TierEU.RECIPE_IV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidOutputs(WerkstoffLoader.Neon.getFluidOrGas(BASE_RECIPE_AMOUNT / 10))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Noble)
            .duration(BASE_RECIPE_TIME * 10)
            .eut(TierEU.RECIPE_LuV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(3)
            .fluidOutputs(WerkstoffLoader.Krypton.getFluidOrGas(BASE_RECIPE_AMOUNT / 25))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Noble)
            .duration(BASE_RECIPE_TIME * 10)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(4)
            .fluidOutputs(WerkstoffLoader.Xenon.getFluidOrGas(BASE_RECIPE_AMOUNT / 100))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Noble)
            .duration(BASE_RECIPE_TIME * 10)
            .eut(TierEU.RECIPE_UV)
            .addTo(airIntakePlantRecipes);
    }
}
