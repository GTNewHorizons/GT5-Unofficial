package gregtech.api.recipe.maps;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.StatCollector;

import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.MethodsReturnNonnullByDefault;
import gregtech.nei.RecipeDisplayInfo;
import gregtech.nei.formatter.INEISpecialInfoFormatter;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class AirIntakeFrontend extends FluidOnlyFrontend {

    public AirIntakeFrontend(BasicUIPropertiesBuilder uiPropertiesBuilder,
        NEIRecipePropertiesBuilder neiPropertiesBuilder) {
        super(uiPropertiesBuilder, neiPropertiesBuilder.neiSpecialInfoFormatter(new AirIntakeSpecialInfoFormatter()));
    }

    @Override
    protected void drawEnergyInfo(RecipeDisplayInfo recipeInfo) {}

    private static class AirIntakeSpecialInfoFormatter implements INEISpecialInfoFormatter {

        @Override
        public List<String> format(RecipeDisplayInfo recipeInfo) {
            List<String> info = new ArrayList<>();
            String dimensionKey = recipeInfo.recipe.getMetadata(GTRecipeConstants.AIR_INTAKE_DIMENSION);
            if (dimensionKey != null) {
                info.add(
                    StatCollector.translateToLocalFormatted(
                        "gt.nei.air_intake.dimension",
                        StatCollector.translateToLocal(dimensionKey)));
            }
            info.add(StatCollector.translateToLocal("gt.nei.air_intake.unobstructed"));
            info.add(StatCollector.translateToLocal("gt.nei.air_intake.tier_scaling"));
            return info;
        }
    }
}
