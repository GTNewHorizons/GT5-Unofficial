package gregtech.api.recipe.metadata;

import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.Nullable;

import galacticgreg.api.enums.DimensionDef;
import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.nei.RecipeDisplayInfo;
import gtneioreplugin.util.DimensionHelper;

public class AirIntakePlantRecipeKey extends RecipeMetadataKey<DimensionDef> {

    public static final AirIntakePlantRecipeKey INSTANCE = new AirIntakePlantRecipeKey();

    private AirIntakePlantRecipeKey() {
        super(DimensionDef.class, "air_intake_plant_dimension");
    }

    @Override
    public void drawInfo(RecipeDisplayInfo recipeInfo, @Nullable Object value) {
        DimensionDef def = cast(value, DimensionDef.Overworld);
        String defName = def.modDimensionDef.getDimensionName();
        DimensionHelper.Dimension dim = DimensionHelper.REGISTRY
            .getOrDefault(defName, DimensionHelper.REGISTRY.get(DimensionDef.Overworld.name()));
        recipeInfo.drawText(
            (StatCollector.translateToLocalFormatted("GT5U.nei.display.air_intake_plant_dim", dim.trimmedName())));
    }
}
