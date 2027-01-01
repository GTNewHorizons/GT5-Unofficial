package gregtech.loaders.postload.recipes;

import static gregtech.api.recipe.RecipeMaps.packagerRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.TICKS;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.util.GTOreDictUnificator;

public final class PackagerRecipes {

    private PackagerRecipes() {}

    public static void load() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Tool_Matches.get(16L),
                GTOreDictUnificator.get(OrePrefixes.plateDouble, Materials.Paper, 1L))
            .itemOutputs(ItemList.Tool_MatchBox_Full.get(1L))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(packagerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Scrap.get(9), ItemList.Schematic_3by3.get(0))
            .itemOutputs(ItemList.Scrapbox.get(1))
            .duration(16 * TICKS)
            .eut(1)
            .addTo(packagerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Food_Fries.get(1),
                GTOreDictUnificator.get(OrePrefixes.plateDouble, Materials.Paper, 1))
            .itemOutputs(ItemList.Food_Packaged_Fries.get(1))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(packagerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Food_PotatoChips.get(1),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Aluminium, 1))
            .itemOutputs(ItemList.Food_Packaged_PotatoChips.get(1))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(packagerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Food_ChiliChips.get(1),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Aluminium, 1))
            .itemOutputs(ItemList.Food_Packaged_ChiliChips.get(1))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(packagerRecipes);
    }
}
