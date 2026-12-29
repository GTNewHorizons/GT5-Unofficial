package gregtech.loaders.postload.recipes;

import static gregtech.api.enums.Mods.Avaritia;
import static gregtech.api.enums.Mods.DraconicEvolution;
import static gregtech.api.enums.Mods.EtFuturumRequiem;
import static gregtech.api.enums.Mods.NewHorizonsCoreMod;
import static gregtech.api.enums.Mods.Witchery;
import static gregtech.api.enums.TierEU.*;
import static gregtech.api.recipe.RecipeMaps.*;
import static gregtech.api.recipe.RecipeMaps.assemblerRecipes;
import static gregtech.api.util.GTModHandler.getDistilledWater;
import static gregtech.api.util.GTModHandler.getModItem;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeConstants.AO_DATA;
import static gregtech.api.util.GTRecipeConstants.PRECISE_ASSEMBLER_CASING_TIER;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import goodgenerator.api.recipe.GoodGeneratorRecipeMaps;
import goodgenerator.items.GGMaterial;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.recipe.AORecipeData;
import gtPlusPlus.core.material.MaterialMisc;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.core.material.MaterialsElements;
import tectech.recipe.TTRecipeAdder;

public class BioRecipes implements Runnable {

    @Override
    public void run() {
        // Xenoxene Medium
        GTValues.RA.stdBuilder()
            .itemInputs(Materials.Osmium.getDust(1))
            .fluidInputs(Materials.Oil.getFluid(1_000))
            .fluidOutputs(Materials.XenoxeneMedium.getFluid(1_000))
            .duration(20 * SECONDS)
            .eut(RECIPE_HV)
            .addTo(mixerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(Materials.Osmium.getDust(1))
            .fluidInputs(Materials.OilExtraHeavy.getFluid(1_000))
            .fluidOutputs(Materials.XenoxeneMedium.getFluid(2_000))
            .duration(20 * SECONDS)
            .eut(RECIPE_HV)
            .addTo(mixerRecipes);

        // Osmium Tetroxide
        GTValues.RA.stdBuilder()
            .itemInputs(Materials.Osmium.getDust(1))
            .fluidInputs(Materials.Oxygen.getGas(2_000))
            .itemOutputs(Materials.OsmiumTetroxide.getDust(5))
            .duration(20 * SECONDS)
            .eut(RECIPE_IV)
            .addTo(multiblockChemicalReactorRecipes);

        // Xenoxene from Xenoxene Stemcells
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Xenoxene_Stemcell.get(64), Materials.OsmiumTetroxide.getDust(1))
            .fluidInputs(GGMaterial.acidNaquadahEmulsion.getFluidOrGas(500))
            .fluidOutputs(Materials.Xenoxene.getFluid(1_000))
            .duration(20 * SECONDS)
            .eut(RECIPE_UEV)
            .addTo(multiblockChemicalReactorRecipes);

        // Hazard-Shielded Casing
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Casing_CleanStainlessSteel.get(64),
                ItemList.Electric_Pump_UV.get(1),
                GTOreDictUnificator.get(OrePrefixes.gearGt, Materials.Neutronium, 4),
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.SuperconductorUVBase, 16))
            .fluidInputs(
                Materials.GrowthMediumSterilized.getFluid(2_000),
                MaterialsAlloy.INDALLOY_140.getFluidStack(2_304))
            .itemOutputs(ItemList.Casing_Vat_T1.get(16))
            .duration(60 * SECONDS)
            .eut(RECIPE_UV)
            .metadata(PRECISE_ASSEMBLER_CASING_TIER, 2)
            .addTo(GoodGeneratorRecipeMaps.preciseAssemblerRecipes);

        // Dynamic Bio-Regulation Casing
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Casing_Vat_T1.get(16),
                ItemList.Electric_Pump_UHV.get(1),
                GTOreDictUnificator.get(OrePrefixes.gearGt, Materials.CosmicNeutronium, 4),
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.SuperconductorUHVBase, 16))
            .fluidInputs(
                Materials.GrowthMediumSterilized.getFluid(8_000),
                MaterialsAlloy.INDALLOY_140.getFluidStack(9_216))
            .itemOutputs(ItemList.Casing_Vat_T2.get(16))
            .duration(60 * SECONDS)
            .eut(RECIPE_UHV)
            .metadata(PRECISE_ASSEMBLER_CASING_TIER, 3)
            .addTo(GoodGeneratorRecipeMaps.preciseAssemblerRecipes);

        // Symbiotic Vat Casing
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Casing_Vat_T2.get(16),
                ItemList.Electric_Pump_UEV.get(1),
                MaterialsAlloy.QUANTUM.getGear(4),
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.SuperconductorUEVBase, 16))
            .fluidInputs(
                Materials.PsycofluxSubstrate.getFluid(8_000),
                MaterialMisc.MUTATED_LIVING_SOLDER.getFluidStack(9_216))
            .itemOutputs(ItemList.Casing_Vat_T3.get(16))
            .duration(60 * SECONDS)
            .eut(RECIPE_UEV)
            .metadata(PRECISE_ASSEMBLER_CASING_TIER, 4)
            .addTo(GoodGeneratorRecipeMaps.preciseAssemblerRecipes);

        // Sterile Bio Pipe
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Naquarite_Universal_Insulator_Foil.get(4),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Naquadria, 16),
                GTOreDictUnificator.get(OrePrefixes.pipeMedium, Materials.MysteriousCrystal, 1))
            .fluidInputs(Materials.GrowthMediumSterilized.getFluid(250))
            .itemOutputs(ItemList.Bio_Pipe.get(1))
            .duration(5 * SECONDS)
            .eut(RECIPE_UV)
            .addTo(assemblerRecipes);

        // Artificial Organism Receiver
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Hatch_Input_UV.get(1), ItemList.Bio_Pipe.get(4), ItemList.Sensor_UV.get(1))
            .fluidInputs(Materials.GrowthMediumSterilized.getFluid(1_000))
            .itemOutputs(ItemList.Bio_Hatch_Input.get(1))
            .duration(10 * SECONDS)
            .eut(RECIPE_UV)
            .addTo(assemblerRecipes);

        // Artificial Organism Transmission
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Hatch_Output_UV.get(1), ItemList.Bio_Pipe.get(4), ItemList.Emitter_UV.get(1))
            .fluidInputs(Materials.GrowthMediumSterilized.getFluid(1_000))
            .itemOutputs(ItemList.Bio_Hatch_Output.get(1))
            .duration(10 * SECONDS)
            .eut(RECIPE_UV)
            .addTo(assemblerRecipes);

        // Wireless Artificial Organism Receiver
        TTRecipeAdder.addResearchableAssemblylineRecipe(
            ItemList.Bio_Hatch_Input.get(1),
            4_194_304,
            512,
            (int) RECIPE_UEV,
            1,
            new ItemStack[] { ItemList.Bio_Hatch_Input.get(4), ItemList.Hatch_CraftingInput_Bus_Slave.get(1),
                ItemList.Sensor_UEV.get(4), ItemList.Infinite_Evolution_Matrix.get(4),
                GTOreDictUnificator.get(OrePrefixes.wireGt02, Materials.Infinity, 16), ItemList.Bio_Pipe.get(64) },
            new FluidStack[] { Materials.PsycofluxSubstrate.getFluid(32_000),
                MaterialMisc.MUTATED_LIVING_SOLDER.getFluidStack(9_216) },
            ItemList.Bio_Hatch_Wireless_Input.get(1),
            100 * SECONDS,
            (int) RECIPE_UIV);

        // MIXER

        // Neural Differentiation Agent
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.RubberSilicone, 64),
                ItemList.Circuit_Parts_Crystal_Chip_Master.get(64),
                GGMaterial.signalium.get(OrePrefixes.dust, 64))
            .itemOutputs(ItemList.Neural_Differentiation_Agent.get(1))
            .duration(5 * SECONDS)
            .eut(RECIPE_UV)
            .addTo(mixerRecipes);

        // Muscle Differentiation Agent
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Carbon_Nanotube.get(64),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.InfinityCatalyst, 64),
                GTOreDictUnificator.get(OrePrefixes.spring, Materials.NiobiumTitanium, 64))
            .fluidInputs(Materials.PsycofluxSubstrate.getFluid(1000))
            .itemOutputs(ItemList.Muscle_Differentiation_Agent.get(1))
            .duration(5 * SECONDS)
            .eut(RECIPE_UV)
            .addTo(mixerRecipes);

        // Fibroblast Differentiation Agent
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.Osmiridium, 16),
                Materials.Adamantium.getDust(64),
                ItemList.WovenKevlar.get(64))
            .fluidInputs(Materials.PsycofluxSubstrate.getFluid(1000))
            .itemOutputs(ItemList.Fibroblast_Differentiation_Agent.get(1))
            .duration(5 * SECONDS)
            .eut(RECIPE_UV)
            .addTo(mixerRecipes);

        // Glial Differentiation Agent
        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(EtFuturumRequiem.ID, "slime", 64, 0),
                getModItem(NewHorizonsCoreMod.ID, "TCetiESeaweedExtract", 64, 0))
            .fluidInputs(Materials.PsycofluxSubstrate.getFluid(1000), MaterialsAlloy.INDALLOY_140.getFluidStack(1440))
            .itemOutputs(ItemList.Glial_Differentiation_Agent.get(1))
            .duration(5 * SECONDS)
            .eut(RECIPE_UV)
            .addTo(mixerNonCellRecipes);

        // Chemical Reactor

        // Sterilization Fluid
        GTValues.RA.stdBuilder()
            .itemInputs(Materials.SodiumHydroxide.getDust(1))
            .fluidInputs(Materials.HypochlorousAcid.getFluid(1000))
            .fluidOutputs(Materials.SterilizationFluid.getFluid(1000))
            .duration(10 * SECONDS)
            .eut(RECIPE_LV)
            .addTo(multiblockChemicalReactorRecipes);

        // Psycoflux Substrate: the substitue to Sterilized Bio Catalyst
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Neuron_Cell_Cluster.get(32),
                getModItem(NewHorizonsCoreMod.ID, "TCetiESeaweedExtract", 4))
            .fluidInputs(Materials.BioGrowthMediumBase.getFluid(4000), getDistilledWater(4000))
            .fluidOutputs(Materials.PsycofluxSubstrate.getFluid(8000))
            .duration(60 * SECONDS)
            .eut(RECIPE_UHV)
            .addTo(multiblockChemicalReactorRecipes);

        // PROGRAMMER

        // Neuro CPU
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Circuit_Board_Wetware_Extreme.get(4),
                ItemList.Circuit_Chip_Stemcell.get(64),
                getModItem(NewHorizonsCoreMod.ID, "ReinforcedGlassPlate", 32L, 0),
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.NaquadahEnriched, 8),
                GTOreDictUnificator.get(OrePrefixes.stick, Materials.VanadiumGallium, 8))
            .fluidInputs(
                Materials.GrowthMediumSterilized.getFluid(1000),
                new FluidStack(FluidRegistry.getFluid("ic2coolant"), 4000))
            .itemOutputs(ItemList.Circuit_Chip_NeuroCPU.get(4))
            .eut(RECIPE_UV)
            .duration(5 * SECONDS)
            .metadata(AO_DATA, new AORecipeData(8, 100))
            .addTo(bioProgrammerRecipes);

        // Bio-Computing core
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Circuit_Board_Bio_Ultra.get(1),
                ItemList.Neuron_Cell_Cluster.get(32),
                ItemList.WovenKevlar.get(1),
                ItemList.Glial_Cell.get(16),
                GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.ElectrumFlux, 64),
                ItemList.Circuit_Chip_CrystalSoC2.get(1))
            .fluidInputs(Materials.PsycofluxSubstrate.getFluid(1000))
            .itemOutputs(ItemList.Bio_Computing_Core.get(1))
            .duration(2 * SECONDS)
            .eut(RECIPE_UHV)
            .metadata(AO_DATA, new AORecipeData(15, 160))
            .addTo(bioProgrammerRecipes);

        // Artificial Heart - Dragon Heart
        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(DraconicEvolution.ID, "dragonHeart", 0, 0),
                ItemList.Fibroblast_Cell_Cluster.get(64),
                ItemList.Muscle_Cell_Cluster.get(64),
                ItemList.Electric_Pump_LuV.get(1),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.HSSS, 64))
            .fluidInputs(Materials.PsycofluxSubstrate.getFluid(8000))
            .itemOutputs(ItemList.Artificial_Heart.get(6))
            .duration(10 * SECONDS)
            .eut(RECIPE_UHV)
            .metadata(AO_DATA, new AORecipeData(9, 1500))
            .addTo(bioProgrammerRecipes);

        // Artificial Heart - Demon Heart
        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(Witchery.ID, "ingredient", 1, 23),
                ItemList.Fibroblast_Cell_Cluster.get(64),
                ItemList.Muscle_Cell_Cluster.get(64),
                ItemList.Electric_Pump_LuV.get(1),
                GTOreDictUnificator.get(OrePrefixes.foil, Materials.HSSS, 64))
            .fluidInputs(Materials.PsycofluxSubstrate.getFluid(8000))
            .itemOutputs(ItemList.Artificial_Heart.get(8))
            .duration(8 * SECONDS)
            .eut(RECIPE_UHV)
            .metadata(AO_DATA, new AORecipeData(9, 1200))
            .addTo(bioProgrammerRecipes);

        // Axon Bus
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Neuron_Cell_Cluster.get(16),
                getModItem(Avaritia.ID, "Resource", 1, 0),
                ItemList.Carbon_Nanotube.get(8),
                ItemList.Glial_Cell.get(16))
            .fluidInputs(Materials.PsycofluxSubstrate.getFluid(1000))
            .itemOutputs(ItemList.Axon_Bus.get(1))
            .duration(1 * SECONDS)
            .eut(RECIPE_UHV)
            .metadata(AO_DATA, new AORecipeData(9, 160))
            .addTo(bioProgrammerRecipes);

        // Immortal Cell
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Circuit_Chip_Stemcell.get(64),
                ItemList.Neuron_Cell_Cluster.get(64),
                ItemList.Muscle_Cell_Cluster.get(64),
                ItemList.Fibroblast_Cell_Cluster.get(64),
                ItemList.Glial_Cell.get(64))
            .fluidInputs(MaterialsElements.STANDALONE.HYPOGEN.getFluidStack(1 * INGOTS))
            .itemOutputs(ItemList.Immortal_Cell.get(1))
            .duration(5 * SECONDS)
            .eut(RECIPE_UEV)
            .metadata(AO_DATA, new AORecipeData(20, 500000))
            .addTo(bioProgrammerRecipes);

        // Asssembler Recipes

        // Living Bio Wafer
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Infinite_Evolution_Matrix.get(1), ItemList.Circuit_Silicon_Wafer6.get(4))
            .fluidInputs(Materials.PsycofluxSubstrate.getFluid(4000))
            .itemOutputs(ItemList.Circuit_Wafer_Bioware.get(4))
            .duration(5 * SECONDS)
            .eut(RECIPE_UEV)
            .metadata(PRECISE_ASSEMBLER_CASING_TIER, 3)
            .addTo(GoodGeneratorRecipeMaps.preciseAssemblerRecipes);

        // Infinite Evolution Matrix
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Immortal_Cell.get(1), ItemList.Tesseract.get(1), ItemList.NuclearStar.get(1))
            .fluidInputs(MaterialMisc.MUTATED_LIVING_SOLDER.getFluidStack(4 * INGOTS))
            .itemOutputs(ItemList.Infinite_Evolution_Matrix.get(1))
            .duration(10 * SECONDS)
            .eut(RECIPE_UEV)
            .addTo(assemblerRecipes);

    }
}
