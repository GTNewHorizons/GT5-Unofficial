package gregtech.loaders.postload.recipes;

import static gregtech.api.recipe.RecipeMaps.assemblerRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.TierEU;
import gregtech.api.objects.OreDictItemStack;
import gregtech.api.util.GTModHandler;

public class MixedAlloyIngotRecipes implements Runnable {

    @Override
    public void run() {
        GTModHandler.removeRecipeByOutputDelayed(GTModHandler.getIC2Item("mixedMetalIngot", 1L));

        addMixedAlloyIngotRecipes("plateAnyIron", "plateBronze", "plateZinc", 1);
        addMixedAlloyIngotRecipes("plateAnyIron", "plateBronze", "plateTin", 1);
        addMixedAlloyIngotRecipes("plateAnyIron", "plateBronze", "plateAluminium", 1);
        addMixedAlloyIngotRecipes("plateAnyIron", "plateBrass", "plateZinc", 1);
        addMixedAlloyIngotRecipes("plateAnyIron", "plateBrass", "plateTin", 1);
        addMixedAlloyIngotRecipes("plateAnyIron", "plateBrass", "plateAluminium", 1);
        addMixedAlloyIngotRecipes("plateNickel", "plateBronze", "plateZinc", 1);
        addMixedAlloyIngotRecipes("plateNickel", "plateBronze", "plateTin", 1);
        addMixedAlloyIngotRecipes("plateNickel", "plateBronze", "plateAluminium", 1);
        addMixedAlloyIngotRecipes("plateNickel", "plateBrass", "plateZinc", 1);
        addMixedAlloyIngotRecipes("plateNickel", "plateBrass", "plateTin", 1);
        addMixedAlloyIngotRecipes("plateNickel", "plateBrass", "plateAluminium", 1);
        addMixedAlloyIngotRecipes("plateInvar", "plateBronze", "plateZinc", 2);
        addMixedAlloyIngotRecipes("plateInvar", "plateBronze", "plateTin", 2);
        addMixedAlloyIngotRecipes("plateInvar", "plateBrass", "plateZinc", 2);
        addMixedAlloyIngotRecipes("plateInvar", "plateBrass", "plateTin", 2);
        addMixedAlloyIngotRecipes("plateSteel", "plateBronze", "plateZinc", 2);
        addMixedAlloyIngotRecipes("plateSteel", "plateBronze", "plateTin", 2);
        addMixedAlloyIngotRecipes("plateSteel", "plateBrass", "plateZinc", 2);
        addMixedAlloyIngotRecipes("plateSteel", "plateBrass", "plateTin", 2);
        addMixedAlloyIngotRecipes("plateInvar", "plateBronze", "plateAluminium", 3);
        addMixedAlloyIngotRecipes("plateInvar", "plateBrass", "plateAluminium", 3);
        addMixedAlloyIngotRecipes("plateSteel", "plateBronze", "plateAluminium", 3);
        addMixedAlloyIngotRecipes("plateSteel", "plateBrass", "plateAluminium", 3);
        addMixedAlloyIngotRecipes("plateStainlessSteel", "plateBronze", "plateZinc", 3);
        addMixedAlloyIngotRecipes("plateStainlessSteel", "plateBronze", "plateTin", 3);
        addMixedAlloyIngotRecipes("plateStainlessSteel", "plateBrass", "plateZinc", 3);
        addMixedAlloyIngotRecipes("plateStainlessSteel", "plateBrass", "plateTin", 3);
        addMixedAlloyIngotRecipes("plateTitanium", "plateBronze", "plateZinc", 3);
        addMixedAlloyIngotRecipes("plateTitanium", "plateBronze", "plateTin", 3);
        addMixedAlloyIngotRecipes("plateTitanium", "plateBrass", "plateZinc", 3);
        addMixedAlloyIngotRecipes("plateTitanium", "plateBrass", "plateTin", 3);
        addMixedAlloyIngotRecipes("plateTungsten", "plateBronze", "plateZinc", 3);
        addMixedAlloyIngotRecipes("plateTungsten", "plateBronze", "plateTin", 3);
        addMixedAlloyIngotRecipes("plateTungsten", "plateBrass", "plateZinc", 3);
        addMixedAlloyIngotRecipes("plateTungsten", "plateBrass", "plateTin", 3);
        addMixedAlloyIngotRecipes("plateStainlessSteel", "plateBronze", "plateAluminium", 4);
        addMixedAlloyIngotRecipes("plateStainlessSteel", "plateBrass", "plateAluminium", 4);
        addMixedAlloyIngotRecipes("plateTitanium", "plateBronze", "plateAluminium", 4);
        addMixedAlloyIngotRecipes("plateTitanium", "plateBrass", "plateAluminium", 4);
        addMixedAlloyIngotRecipes("plateTungsten", "plateBronze", "plateAluminium", 4);
        addMixedAlloyIngotRecipes("plateTungsten", "plateBrass", "plateAluminium", 4);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateBronze", "plateZinc", 5);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateBronze", "plateTin", 5);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateBrass", "plateZinc", 5);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateBrass", "plateTin", 5);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateBronze", "plateAluminium", 6);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateBrass", "plateAluminium", 6);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateChrome", "plateZinc", 8);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateChrome", "plateTin", 8);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateChrome", "plateAluminium", 8);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateStainlessSteel", "plateZinc", 10);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateStainlessSteel", "plateTin", 10);
        addMixedAlloyIngotRecipes("plateTungstenSteel", "plateStainlessSteel", "plateAluminium", 10);
        addMixedAlloyIngotRecipes("plateIridium", "plateChrome", "plateAnnealedCopper", 12);
        addMixedAlloyIngotRecipes("plateIridium", "plateChrome", "plateRoseGold", 12);
        addMixedAlloyIngotRecipes("plateIridium", "plateChrome", "plateAstralSilver", 12);
        addMixedAlloyIngotRecipes("plateIridium", "plateStainlessSteel", "plateAnnealedCopper", 14);
        addMixedAlloyIngotRecipes("plateIridium", "plateStainlessSteel", "plateRoseGold", 14);
        addMixedAlloyIngotRecipes("plateIridium", "plateStainlessSteel", "plateAstralSilver", 14);
        addMixedAlloyIngotRecipes("plateHSSG", "plateStainlessSteel", "plateAnnealedCopper", 16);
        addMixedAlloyIngotRecipes("plateHSSG", "plateStainlessSteel", "plateRoseGold", 16);
        addMixedAlloyIngotRecipes("plateHSSG", "plateStainlessSteel", "plateAstralSilver", 16);
        addMixedAlloyIngotRecipes("plateHSSE", "plateChrome", "plateAnnealedCopper", 18);
        addMixedAlloyIngotRecipes("plateHSSE", "plateChrome", "plateRoseGold", 18);
        addMixedAlloyIngotRecipes("plateHSSE", "plateChrome", "plateAstralSilver", 18);
        addMixedAlloyIngotRecipes("plateHSSS", "plateTungstenSteel", "plateAnnealedCopper", 20);
        addMixedAlloyIngotRecipes("plateHSSS", "plateTungstenSteel", "plateRoseGold", 20);
        addMixedAlloyIngotRecipes("plateHSSS", "plateTungstenSteel", "plateAstralSilver", 20);
        addMixedAlloyIngotRecipes("plateNaquadah", "plateIridium", "plateHSSG", 22);
        addMixedAlloyIngotRecipes("plateNaquadah", "plateIridium", "plateHSSE", 24);
        addMixedAlloyIngotRecipes("plateNaquadah", "plateIridium", "plateHSSS", 26);
        addMixedAlloyIngotRecipes("plateNaquadahAlloy", "plateOsmiridium", "plateHSSG", 28);
        addMixedAlloyIngotRecipes("plateNaquadahAlloy", "plateOsmiridium", "plateHSSE", 30);
        addMixedAlloyIngotRecipes("plateNaquadahAlloy", "plateOsmiridium", "plateHSSS", 32);
        addMixedAlloyIngotRecipes("plateNeutronium", "plateEnergeticAlloy", "plateNaquadah", 34);
        addMixedAlloyIngotRecipes("plateNeutronium", "plateEnergeticAlloy", "plateNaquadahAlloy", 36);
        addMixedAlloyIngotRecipes("plateNeutronium", "plateEnergeticAlloy", "plateDraconium", 38);
        addMixedAlloyIngotRecipes("plateBlackPlutonium", "plateSunnarium", "plateNaquadah", 40);
        addMixedAlloyIngotRecipes("plateBlackPlutonium", "plateSunnarium", "plateNaquadahAlloy", 42);
        addMixedAlloyIngotRecipes("plateBlackPlutonium", "plateSunnarium", "plateDraconium", 44);
        addMixedAlloyIngotRecipes("plateDraconiumAwakened", "plateNeutronium", "plateHSSS", 48);
        addMixedAlloyIngotRecipes("plateDraconiumAwakened", "plateNeutronium", "plateNaquadah", 52);
        addMixedAlloyIngotRecipes("plateDraconiumAwakened", "plateNeutronium", "plateNaquadahAlloy", 56);
        addMixedAlloyIngotRecipes("plateDraconiumAwakened", "plateNeutronium", "plateBlackPlutonium", 64);
    }

    private static void addMixedAlloyIngotRecipes(String top, String middle, String bottom, int ingots) {
        GTModHandler.addCraftingRecipe(
            ItemList.MixedAlloyIngot.get(ingots),
            GTModHandler.RecipeBits.NOT_REMOVABLE | GTModHandler.RecipeBits.BUFFERED
                | GTModHandler.RecipeBits.DO_NOT_CHECK_FOR_COLLISIONS,
            new Object[] { "X", "Y", "Z", 'X', top, 'Y', middle, 'Z', bottom });

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack(top, 1), new OreDictItemStack(middle, 1), new OreDictItemStack(bottom, 1))
            .circuit(3)
            .itemOutputs(ItemList.MixedAlloyIngot.get(ingots))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);
    }
}
