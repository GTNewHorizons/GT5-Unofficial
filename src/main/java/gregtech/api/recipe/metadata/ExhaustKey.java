package gregtech.api.recipe.metadata;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.StatCollector;

import gregtech.api.pollution.Exhaust;
import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.api.util.MethodsReturnNonnullByDefault;
import gregtech.nei.RecipeDisplayInfo;

/**
 * Gas one run of the recipe vents through the machine's mufflers instead of outputting it.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ExhaustKey extends RecipeMetadataKey<Exhaust> {

    public static final ExhaustKey INSTANCE = new ExhaustKey();

    private ExhaustKey() {
        super(Exhaust.class, "exhaust");
    }

    @Override
    public void drawInfo(RecipeDisplayInfo recipeInfo, @Nullable Object value) {
        Exhaust exhaust = cast(value, Exhaust.NONE);
        exhaust.forEach(
            (gas, micromoles) -> recipeInfo.drawText(
                StatCollector.translateToLocalFormatted(
                    "GT5U.nei.exhaust",
                    formatNumber(Exhaust.toLiters(micromoles)),
                    gas.getLocalizedName())));
    }
}
