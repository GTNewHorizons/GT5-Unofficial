package gregtech.loaders.oreprocessing;

import static gregtech.api.recipe.RecipeMaps.alloySmelterRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.WILDCARD;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.util.GTUtility;

/// Reinforced glass recipes for the Mixed Alloy Plate and the Carbon Fiber Plate.
final class AlloyPlateRecipes {

    private AlloyPlateRecipes() {}

    static void register() {
        reinforcedGlass(ItemList.MixedAlloyPlate.get(1));
        reinforcedGlass(ItemList.CarbonFiberPlate.get(1));
    }

    private static void reinforcedGlass(ItemStack plate) {
        if (!GTUtility.isStackValid(plate)) return;
        GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.copyAmount(1, plate), new ItemStack(Blocks.glass, 3, WILDCARD))
            .itemOutputs(ItemList.ReinforcedGlass.get(4L))
            .duration(20 * SECONDS)
            .eut(4)
            .addTo(alloySmelterRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.copyAmount(1, plate), MaterialLibAPI.getStack(Materials.Glass, Shapes.dust, 3))
            .itemOutputs(ItemList.ReinforcedGlass.get(4L))
            .duration(20 * SECONDS)
            .eut(4)
            .addTo(alloySmelterRecipes);
    }
}
