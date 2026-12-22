package gregtech.loaders.postload.recipes;

import static gregtech.api.enums.Mods.NewHorizonsCoreMod;
import static gregtech.api.recipe.RecipeMaps.layeringMachineRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.util.GTModHandler;

public class LayeringMachineRecipes implements Runnable {

    @Override
    public void run() {
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.WovenKevlar.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PolyurethaneResin, FluidShapes.fluidGt, 1000))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Kevlar, Shapes.plate, 1))
            .circuit(1)
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_UEV)
            .addTo(layeringMachineRecipes);

        // Heavy duty alloy ingot T5
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyPlateTier4", 1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "QuantinumCompressedPlate", 8),
                MaterialLibAPI.getStack(Materials.Europium, Shapes.bolt, 8))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 72))
            .itemOutputs(GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyAlloyIngotT5", 1))
            .eut(TierEU.RECIPE_ZPM)
            .duration(15 * SECONDS)
            .addTo(layeringMachineRecipes);

        // Heavy duty alloy ingot T6
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyPlateTier5", 1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "LeadOriharukonPlate", 8),
                MaterialLibAPI.getStack(Materials.Tritanium, Shapes.bolt, 8))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 144))
            .itemOutputs(GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyAlloyIngotT6", 1))
            .eut(TierEU.RECIPE_UV)
            .duration(15 * SECONDS)
            .addTo(layeringMachineRecipes);

        // Heavy duty alloy ingot T7
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyPlateTier6", 1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "MysteriousCrystalCompressedPlate", 12),
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.bolt, 10))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 288))
            .itemOutputs(GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyAlloyIngotT7", 1))
            .eut(TierEU.RECIPE_UHV)
            .duration(15 * SECONDS)
            .addTo(layeringMachineRecipes);

        // Heavy duty alloy ingot T8

        GTValues.RA.stdBuilder()
            .itemInputs(
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyPlateTier7", 1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "BlackPlutoniumCompressedPlate", 14),
                MaterialLibAPI.getStack(Materials.BlackPlutonium, Shapes.bolt, 12))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 576))
            .itemOutputs(GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyAlloyIngotT8", 1))
            .eut(TierEU.RECIPE_UEV)
            .duration(15 * SECONDS)
            .addTo(layeringMachineRecipes);

    }
}
