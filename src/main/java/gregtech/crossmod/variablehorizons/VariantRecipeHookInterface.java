package gregtech.crossmod.variablehorizons;

import gregtech.api.interfaces.IRecipeMap;
import gregtech.api.util.GTRecipeBuilder;

public interface VariantRecipeHookInterface {

    boolean isActive(String variantId);

    void define(String recipeId, GTRecipeBuilder snapshot, IRecipeMap[] maps);
}
