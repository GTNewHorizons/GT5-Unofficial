package gtPlusPlus.xmod.pamsharvest.fishtrap;

import static gregtech.api.recipe.RecipeMaps.centrifugeRecipes;
import static gregtech.api.recipe.RecipeMaps.fluidExtractionRecipes;
import static gregtech.api.recipe.RecipeMaps.maceratorRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.TICKS;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gtPlusPlus.core.util.minecraft.ItemUtils;

public class FishTrapHandler {

    static final String prefix = "food";
    static final String suffix = "raw";
    static final String cookedSuffix = "cooked";
    static final String greenheartFish = "foodGreenheartfish";
    private static final String[] harvestcraftFish = { "Anchovy", "Bass", "Calamari", "Carp", "Catfish", "Charr",
        "Clam", "Crab", "Crayfish", "Eel", "Frog", "Grouper", "Herring", "Jellyfish", "Mudfish", "Octopus", "Perch",
        "Scallop", "Shrimp", "Snail", "Snapper", "Tilapia", "Trout", "Tuna", "Turtle", "Walley" };

    public static void pamsHarvestCraftCompat() {
        for (String fish : harvestcraftFish) {
            final String itemName = prefix + fish + suffix;
            if (ItemUtils.getItemStackOfAmountFromOreDictNoBroken(itemName, 1) != null) {
                GTValues.RA.stdBuilder()
                    .itemInputs(ItemUtils.getItemStackOfAmountFromOreDict(itemName, 1))
                    .itemOutputs(
                        MaterialLibAPI.getStack(Materials.MeatRaw, Shapes.dust, 1),
                        MaterialLibAPI.getStack(Materials.Bone, Shapes.dustTiny, 1))
                    .outputChances(10000, 1000)
                    .duration(20 * SECONDS)
                    .eut(2)
                    .addTo(maceratorRecipes);
                GTValues.RA.stdBuilder()
                    .itemInputs(ItemUtils.getItemStackOfAmountFromOreDict(itemName, 1))
                    .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGas, 48))
                    .duration(19 * SECONDS + 4 * TICKS)
                    .eut(5)
                    .addTo(centrifugeRecipes);
                GTValues.RA.stdBuilder()
                    .itemInputs(ItemUtils.getItemStackOfAmountFromOreDict(itemName, 1))
                    .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.FishOil, FluidShapes.fluidLiquid, 50))
                    .duration(16 * TICKS)
                    .eut(4)
                    .addTo(fluidExtractionRecipes);
            }
            final String cookedItemName = prefix + fish + cookedSuffix;
            if (ItemUtils.getItemStackOfAmountFromOreDictNoBroken(cookedItemName, 1) != null) {
                GTValues.RA.stdBuilder()
                    .itemInputs(ItemUtils.getItemStackOfAmountFromOreDict(cookedItemName, 1))
                    .itemOutputs(
                        MaterialLibAPI.getStack(Materials.MeatCooked, Shapes.dust, 1),
                        MaterialLibAPI.getStack(Materials.Bone, Shapes.dustTiny, 1))
                    .outputChances(10000, 1000)
                    .duration(20 * SECONDS)
                    .eut(2)
                    .addTo(maceratorRecipes);
            }
        }
        if (ItemUtils.getItemStackOfAmountFromOreDictNoBroken(greenheartFish, 1) != null) {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemUtils.getItemStackOfAmountFromOreDict(greenheartFish, 1))
                .itemOutputs(
                    MaterialLibAPI.getStack(Materials.MeatRaw, Shapes.dust, 1),
                    MaterialLibAPI.getStack(Materials.Bone, Shapes.dustTiny, 1))
                .outputChances(10000, 1000)
                .duration(20 * SECONDS)
                .eut(2)
                .addTo(maceratorRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(ItemUtils.getItemStackOfAmountFromOreDict(greenheartFish, 1))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Methane, FluidShapes.fluidGas, 48))
                .duration(19 * SECONDS + 4 * TICKS)
                .eut(5)
                .addTo(centrifugeRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(ItemUtils.getItemStackOfAmountFromOreDict(greenheartFish, 1))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.FishOil, FluidShapes.fluidLiquid, 50))
                .duration(16 * TICKS)
                .eut(4)
                .addTo(fluidExtractionRecipes);
        }
    }
}
