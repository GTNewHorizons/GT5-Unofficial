package gregtech.loaders.postload.recipes;

import static gregtech.api.enums.Mods.NewHorizonsCoreMod;
import static gregtech.api.enums.Mods.OpenBlocks;
import static gregtech.api.recipe.RecipeMaps.airIntakePlantRecipes;
import static gregtech.api.recipe.RecipeMaps.assemblerRecipes;
import static gregtech.api.util.GTModHandler.getModItem;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import bartworks.system.material.WerkstoffLoader;
import galacticgreg.api.enums.DimensionDef;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.metadata.AirIntakeFilterRecipeKey;
import gregtech.api.recipe.metadata.DimensionRecipeKey;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.tileentities.machines.multi.intake.IntakeFilterType;
import gtPlusPlus.core.material.MaterialsAlloy;

public class AirIntakeRecipes implements Runnable {

    private final static int BASE_RECIPE_TIME = 1 * SECONDS;
    private final static int BASE_RECIPE_AMOUNT = 1000;

    @Override
    public void run() {

        registerItemRecipes();
        // base intake recipes
        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.Air.getGas(BASE_RECIPE_AMOUNT))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidOutputs(Materials.Ozone.getGas(BASE_RECIPE_AMOUNT / 2))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_IV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.NetherAir.getFluid(BASE_RECIPE_AMOUNT))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Nether)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.ToxicAir.getGas(BASE_RECIPE_AMOUNT))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Everglades)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_LV)
            .addTo(airIntakePlantRecipes);

        // behavior freezing
        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.LiquidAir.getFluid(BASE_RECIPE_AMOUNT / 2))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Freezing)
            .duration(BASE_RECIPE_TIME * 2)
            .eut(TierEU.RECIPE_HV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.NetherSemiFluid.getFluid(BASE_RECIPE_AMOUNT / 10))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Nether)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Freezing)
            .duration(BASE_RECIPE_TIME)
            .eut(TierEU.RECIPE_MV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(0)
            .fluidOutputs(Materials.ToxicSlurry.getFluid(BASE_RECIPE_AMOUNT / 4))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Everglades)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Freezing)
            .duration(BASE_RECIPE_TIME * 3)
            .eut(TierEU.RECIPE_EV)
            .addTo(airIntakePlantRecipes);

        // behavior Noble
        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidOutputs(Materials.Argon.getGas(BASE_RECIPE_AMOUNT / 10))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Noble)
            .duration(BASE_RECIPE_TIME * 5)
            .eut(TierEU.RECIPE_IV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(2)
            .fluidOutputs(Materials.Radon.getGas(BASE_RECIPE_AMOUNT / 40))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Noble)
            .duration(BASE_RECIPE_TIME * 30)
            .eut(TierEU.RECIPE_IV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(3)
            .fluidOutputs(WerkstoffLoader.Neon.getFluidOrGas(BASE_RECIPE_AMOUNT / 10))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Noble)
            .duration(BASE_RECIPE_TIME * 10)
            .eut(TierEU.RECIPE_LuV)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(4)
            .fluidOutputs(WerkstoffLoader.Krypton.getFluidOrGas(BASE_RECIPE_AMOUNT / 25))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Noble)
            .duration(BASE_RECIPE_TIME * 10)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(airIntakePlantRecipes);

        GTValues.RA.stdBuilder()
            .circuit(5)
            .fluidOutputs(WerkstoffLoader.Xenon.getFluidOrGas(BASE_RECIPE_AMOUNT / 100))
            .metadata(DimensionRecipeKey.INSTANCE, DimensionDef.Overworld)
            .metadata(AirIntakeFilterRecipeKey.INSTANCE, IntakeFilterType.Noble)
            .duration(BASE_RECIPE_TIME * 10)
            .eut(TierEU.RECIPE_UV)
            .addTo(airIntakePlantRecipes);
    }

    // Intake Plant and Filter Recipes
    public void registerItemRecipes() {

        // Filter Base
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.stick, Materials.StainlessSteel, 4),
                GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.Electrum, 16),
                ItemList.FluidRegulator_HV.get(1))
            .itemOutputs(ItemList.IntakePlant_Filter_Base.get(1L))
            .fluidInputs(Materials.Silver.getMolten(4 * INGOTS))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        // Freezing Filter - HV/EV
        GTModHandler.addCraftingRecipe(
            ItemList.IntakePlant_Filter_Freezing.get(1),
            GTModHandler.RecipeBits.BITS | GTModHandler.RecipeBits.DO_NOT_CHECK_FOR_COLLISIONS,
            new Object[] { "MMM", "FCF", "III", 'M', GTOreDictUnificator.get(OrePrefixes.cell, Materials.LiquidAir, 1L),
                'F', ItemList.Machine_Multi_VacuumFreezer.get(1), 'C', ItemList.IntakePlant_Filter_Base.get(1), 'I',
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.Aluminium, 1L) });

        // Noble Filter - EV/IV
        GTModHandler.addCraftingRecipe(
            ItemList.IntakePlant_Filter_Noble.get(1),
            GTModHandler.RecipeBits.BITS | GTModHandler.RecipeBits.DO_NOT_CHECK_FOR_COLLISIONS,
            new Object[] { "MMM", "FCF", "III", 'M',
                GTOreDictUnificator.get(OrePrefixes.cell, Materials.NobleGases, 1L), 'F',
                ItemList.IndustrialCentrifuge.get(1), 'C', ItemList.IntakePlant_Filter_Base.get(1), 'I',
                OrePrefixes.circuit.get(Materials.IV) });

        // Voltage Filter - ZPM
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.WetTransformer_UV_ZPM.get(1),
                ItemList.IntakePlant.get(4),
                new Object[] { OrePrefixes.circuit.get(Materials.UV), 4 },
                ItemList.IntakePlant_Filter_Base.get(4),
                ItemList.IntakePlant_Filter_Clean.get(4))
            .itemOutputs(ItemList.IntakePlant_Filter_Voltage.get(1L))
            .fluidInputs(Materials.Naquadah.getMolten(8 * INGOTS))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        // Causal Filter - UHV
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hatch_Input_UHV.get(1),
                ItemList.IntakePlant.get(16),
                new Object[] { OrePrefixes.circuit.get(Materials.UHV), 4 },
                ItemList.FluidRegulator_UHV.get(1),
                ItemList.IntakePlant_Filter_Breadth.get(8),
                ItemList.IntakePlant_Filter_Clean.get(8),
                ItemList.IntakePlant_Filter_Scope.get(8))
            .itemOutputs(ItemList.IntakePlant_Filter_Causal.get(1L))
            .fluidInputs(MaterialsAlloy.OCTIRON.getFluidStack(8 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UHV)
            .addTo(assemblerRecipes);

        // Breadth Filter - HV/EV
        GTModHandler.addCraftingRecipe(
            ItemList.IntakePlant_Filter_Breadth.get(1),
            GTModHandler.RecipeBits.BITS | GTModHandler.RecipeBits.DO_NOT_CHECK_FOR_COLLISIONS,
            new Object[] { "VXV", "GFG", "VXV", 'V',
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.VibrantAlloy, 1L), 'F',
                ItemList.IntakePlant_Filter_Base.get(1), 'X',
                GTOreDictUnificator.get(OrePrefixes.stick, Materials.Steel, 1L), 'G',
                GTOreDictUnificator.get(OrePrefixes.rotor, Materials.DarkSteel, 1L), });

        // Clean Filter - HV/EV
        GTModHandler.addCraftingRecipe(
            ItemList.IntakePlant_Filter_Clean.get(1),
            GTModHandler.RecipeBits.BITS | GTModHandler.RecipeBits.DO_NOT_CHECK_FOR_COLLISIONS,
            new Object[] { "VXV", "GFG", "VXV", 'V', GTOreDictUnificator.get(OrePrefixes.plate, Materials.Platinum, 1L),
                'F', ItemList.IntakePlant_Filter_Base.get(1), 'X',
                GTOreDictUnificator.get(OrePrefixes.rotor, Materials.StainlessSteel, 1L), 'G',
                GTOreDictUnificator.get(OrePrefixes.stick, Materials.Polytetrafluoroethylene, 1) });

        // Scope Filter - IV
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Machine_HV_Replicator.get(1),
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.Polybenzimidazole, 4),
                ItemList.IntakePlant_Filter_Base.get(2),
                ItemList.IntakePlant_Filter_Clean.get(1))
            .itemOutputs(ItemList.IntakePlant_Filter_Scope.get(1L))
            .fluidInputs(Materials.UUMatter.getFluid(100))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        // Intake Plant
        GTModHandler.addCraftingRecipe(
            ItemList.IntakePlant.get(1),
            GTModHandler.RecipeBits.BITS | GTModHandler.RecipeBits.DO_NOT_CHECK_FOR_COLLISIONS,
            new Object[] { "SPS", "CMC", "DPD", 'S',
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.PolyvinylChloride, 1L), 'P',
                ItemList.FluidRegulator_HV.get(1L), 'C', OrePrefixes.circuit.get(Materials.EV), 'M',
                ItemList.Hatch_Input_HV.get(1), 'D', ItemList.IntakePlantFilterCasing.get(1) });

        // Intake Casing
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Casing_AirFilter_Turbine_T1.get(1),
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.StainlessSteel, 2),
                GTOreDictUnificator.get(OrePrefixes.screw, Materials.Polyethylene, 4))
            .itemOutputs(ItemList.IntakePlantCasing.get(1L))
            .fluidInputs(Materials.PolyvinylChloride.getMolten(2 * INGOTS))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        // Intake Filter Casing
        if (Mods.OpenBlocks.isModLoaded() && Mods.NewHorizonsCoreMod.isModLoaded()) {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Casing_AirFilter_Vent_T1.get(1),
                    getModItem(OpenBlocks.ID, "fan", 1),
                    getModItem(NewHorizonsCoreMod.ID, "StainlessSteelBars", 4))
                .itemOutputs(ItemList.IntakePlantFilterCasing.get(1L))
                .fluidInputs(Materials.PolyvinylChloride.getMolten(4 * INGOTS))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
    }
}
