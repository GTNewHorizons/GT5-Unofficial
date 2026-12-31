package gregtech.api.recipe.metadata;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import org.jetbrains.annotations.Nullable;

import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.common.tileentities.machines.multi.intake.IntakeFilterType;
import gregtech.nei.RecipeDisplayInfo;

public class AirIntakeFilterRecipeKey extends RecipeMetadataKey<IntakeFilterType> {

    public static final AirIntakeFilterRecipeKey INSTANCE = new AirIntakeFilterRecipeKey();

    private AirIntakeFilterRecipeKey() {
        super(IntakeFilterType.class, "air_filter_key");
    }

    @Override
    public void drawInfo(RecipeDisplayInfo recipeInfo, @Nullable Object value) {
        IntakeFilterType type = cast(value, IntakeFilterType.None);
        recipeInfo.drawText(
            translateToLocalFormatted("GT5U.nei.display.intake_filter_type", translateToLocal(type.getItemKey())));
    }
}
