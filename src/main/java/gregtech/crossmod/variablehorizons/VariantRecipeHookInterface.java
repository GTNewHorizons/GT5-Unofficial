package gregtech.crossmod.variablehorizons;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.interfaces.IRecipeMap;
import gregtech.api.util.GTRecipeBuilder;

public interface VariantRecipeHookInterface {

    boolean isActive(String variantId);

    void define(String recipeId, GTRecipeBuilder snapshot, IRecipeMap[] maps);

    void defineAssline(String recipeId, ItemStack researchItem, long totalComputationRequired,
        long computationRequiredPerSec, int researchEUt, int researchAmperage, Object[] inputs,
        FluidStack[] fluidInputs, ItemStack output, int assDuration, int assEUt);

}
