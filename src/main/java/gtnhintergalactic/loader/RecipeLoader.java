package gtnhintergalactic.loader;

import gtnhintergalactic.recipe.GasSiphonRecipes;
import gtnhintergalactic.recipe.SpaceMiningRecipes;
import gtnhintergalactic.recipe.SpacePumpingRecipes;

/**
 * Loader for all recipes
 *
 * @author minecraft7771
 */
public final class RecipeLoader {

    private RecipeLoader() {}

    /**
     * Execute the recipe loader
     */
    public static void load() {
        SpaceMiningRecipes.addAsteroids();
        SpacePumpingRecipes.addPumpingRecipes();
        GasSiphonRecipes.addPumpingRecipes();

    }
}
