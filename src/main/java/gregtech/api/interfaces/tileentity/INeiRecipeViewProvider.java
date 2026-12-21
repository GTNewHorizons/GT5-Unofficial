package gregtech.api.interfaces.tileentity;

import javax.annotation.Nullable;

import gregtech.api.recipe.NeiRecipeView;

/** `GTNEIDefaultHandler` lists each recipe of the recipe map when {@link #getNeiRecipeView} returns {@code null}. */
public interface INeiRecipeViewProvider {

    @Nullable
    NeiRecipeView getNeiRecipeView();
}
