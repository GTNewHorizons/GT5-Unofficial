package goodgenerator.api.recipe;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;

import java.util.Arrays;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizons.modularui.api.math.Pos2d;
import com.ruling_0.materiallib.api.FluidMaterialInfo;
import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.recipe.RecipeMapFrontend;
import gregtech.api.util.MethodsReturnNonnullByDefault;
import gregtech.nei.RecipeDisplayInfo;
import gregtech.nei.formatter.INEISpecialInfoFormatter;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ExtremeHeatExchangerFrontend extends RecipeMapFrontend {

    public ExtremeHeatExchangerFrontend(BasicUIPropertiesBuilder uiPropertiesBuilder,
        NEIRecipePropertiesBuilder neiPropertiesBuilder) {
        super(uiPropertiesBuilder, neiPropertiesBuilder.neiSpecialInfoFormatter(new EHESpecialValueFormatter()));
    }

    @Override
    public List<Pos2d> getFluidInputPositions(int fluidInputCount) {
        return Arrays.asList(new Pos2d(26, 13), new Pos2d(26, 37));
    }

    @Override
    public List<Pos2d> getFluidOutputPositions(int fluidOutputCount) {
        return Arrays.asList(new Pos2d(128, 13), new Pos2d(128, 31), new Pos2d(128, 54));
    }

    private static class EHESpecialValueFormatter implements INEISpecialInfoFormatter {

        @Override
        public List<String> format(RecipeDisplayInfo recipeInfo) {
            FluidStack[] Inputs = recipeInfo.recipe.mFluidInputs;
            int threshold = recipeInfo.recipe.mSpecialValue;
            String[] description = new String[3];
            description[0] = StatCollector.translateToLocalFormatted(
                "value.extreme_heat_exchanger.hot_fluid_input",
                formatFluid(Inputs[0].amount));
            description[1] = StatCollector
                .translateToLocalFormatted("value.extreme_heat_exchanger.water_input", formatFluid(Inputs[1].amount));
            FluidMaterialInfo hotFluid = MaterialLibAPI.lookupFluid(Inputs[0].getFluid());
            boolean plasma = hotFluid != null ? hotFluid.shape() == FluidShapes.fluidPlasma
                : Inputs[0].getUnlocalizedName()
                    .contains("plasma");
            if (!plasma) {
                description[2] = StatCollector
                    .translateToLocalFormatted("value.extreme_heat_exchanger.threshold", formatFluid(threshold));

            }
            return Arrays.asList(description);
        }
    }
}
