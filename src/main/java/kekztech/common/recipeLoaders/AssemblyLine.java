package kekztech.common.recipeLoaders;

import static goodgenerator.loader.Loaders.huiCircuit;
import static gregtech.api.enums.Mods.EnderIO;
import static gregtech.api.enums.Mods.EternalSingularity;
import static gregtech.api.enums.Mods.NewHorizonsCoreMod;
import static gregtech.api.enums.Mods.UniversalSingularities;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeConstants.AssemblyLine;
import static gregtech.api.util.GTRecipeConstants.RESEARCH_ITEM;
import static gregtech.api.util.GTRecipeConstants.SCANNING;

import net.minecraft.item.ItemStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.Circuits;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.enums.materials.TEBlockShapes;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.recipe.Scanning;
import kekztech.common.Blocks;

public class AssemblyLine implements Runnable {

    @Override
    public void run() {

        // TFFTStorageField6
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, new ItemStack(Blocks.tfftStorageField, 1, 5))
            .metadata(SCANNING, new Scanning(1 * MINUTES + 30 * SECONDS, TierEU.RECIPE_IV))
            .itemInputs(
                ItemList.Casing_Tank_7.get(4),
                MaterialLibAPI.getStack(Materials.CrystallinePinkSlime, Shapes.plateQuadruple, 6),
                MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.pipeNonuple, 3),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "ChromeBars", 6),
                MaterialLibAPI.getStack(Materials.Quantium, Shapes.rotor, 6),
                ItemList.Field_Generator_EV.get(8),
                ItemList.FluidRegulator_LuV.get(1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "EngineeringProcessorFluidEmeraldCore", 4))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Enderium, FluidShapes.fluidMolten, 10 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 11 * INGOTS))
            .itemOutputs(new ItemStack(Blocks.tfftStorageField, 1, 6))
            .eut(TierEU.RECIPE_LuV)
            .duration(30 * SECONDS)
            .addTo(AssemblyLine);

        // TFFTStorageField7
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, new ItemStack(Blocks.tfftStorageField, 1, 6))
            .metadata(SCANNING, new Scanning(1 * MINUTES + 30 * SECONDS, TierEU.RECIPE_ZPM))
            .itemInputs(
                ItemList.Casing_Tank_10.get(16),
                MaterialLibAPI.getStack(Materials.MelodicAlloy, Shapes.plateQuadruple, 6),
                MaterialLibAPI.getStack(Materials.NetherStar, TEBlockShapes.pipeNonuple, 3),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "OsmiumBars", 6),
                MaterialLibAPI.getStack(Materials.MysteriousCrystal, Shapes.rotor, 6),
                ItemList.Field_Generator_IV.get(16),
                ItemList.Field_Generator_LuV.get(4),
                ItemList.FluidRegulator_UV.get(1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "EngineeringProcessorFluidEmeraldCore", 16))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.CrystallineAlloy, FluidShapes.fluidMolten, 20 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 14 * INGOTS))
            .itemOutputs(new ItemStack(Blocks.tfftStorageField, 1, 7))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(AssemblyLine);

        // TFFTStorageField8
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, new ItemStack(Blocks.tfftStorageField, 1, 7))
            .metadata(SCANNING, new Scanning(1 * MINUTES + 30 * SECONDS, TierEU.RECIPE_ZPM))
            .itemInputs(
                ItemList.Quantum_Tank_IV.get(1),
                ItemList.Machine_Multi_NeutroniumCompressor.get(1),
                MaterialLibAPI.getStack(Materials.StellarAlloy, Shapes.plateDense, 12),
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, TEBlockShapes.pipeNonuple, 3),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "NeutroniumBars", 6),
                MaterialLibAPI.getStack(Materials.InfinityCatalyst, Shapes.rotor, 6),
                ItemList.Field_Generator_ZPM.get(16),
                ItemList.Field_Generator_UV.get(4),
                new ItemStack(huiCircuit, 4, 2),
                GTModHandler.getModItem(UniversalSingularities.ID, "universal.tinkersConstruct.singularity", 1, 4))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.CrystallinePinkSlime, FluidShapes.fluidMolten, 30 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.RadoxPolymer, FluidShapes.fluidMolten, 20 * INGOTS))
            .itemOutputs(new ItemStack(Blocks.tfftStorageField, 1, 8))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UEV)
            .addTo(AssemblyLine);

        // TFFTStorageField9
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, new ItemStack(Blocks.tfftStorageField, 1, 8))
            .metadata(SCANNING, new Scanning(1 * MINUTES + 30 * SECONDS, TierEU.RECIPE_UHV))
            .itemInputs(
                ItemList.Quantum_Tank_IV.get(4),
                ItemList.Machine_Multi_NeutroniumCompressor.get(2),
                MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plateDense, 6),
                MaterialLibAPI.getStack(Materials.ProtoHalkonite, Shapes.plateDense, 6),
                MaterialLibAPI.getStack(Materials.Infinity, TEBlockShapes.pipeNonuple, 3),
                ItemList.EnergisedTesseract.get(1),
                MaterialLibAPI.getStack(Materials.Hypogen, Shapes.rotor, 6),
                ItemList.Field_Generator_UHV.get(16),
                ItemList.Field_Generator_UEV.get(4),
                new ItemStack(huiCircuit, 4, 3),
                GTModHandler.getModItem(UniversalSingularities.ID, "universal.tinkersConstruct.singularity", 1, 4))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MelodicAlloy, FluidShapes.fluidMolten, 40 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.RadoxPolymer, FluidShapes.fluidMolten, 24 * INGOTS))
            .itemOutputs(new ItemStack(Blocks.tfftStorageField, 1, 9))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UMV)
            .addTo(AssemblyLine);

        // TFFTStorageField10
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, new ItemStack(Blocks.tfftStorageField, 1, 9))
            .metadata(SCANNING, new Scanning(1 * MINUTES + 30 * SECONDS, TierEU.RECIPE_UIV))
            .itemInputs(
                ItemList.Quantum_Tank_IV.get(16),
                ItemList.Machine_Multi_NeutroniumCompressor.get(4),
                MaterialLibAPI.getStack(Materials.SpaceTime, Shapes.plateDense, 12),
                MaterialLibAPI.getStack(Materials.SpaceTime, TEBlockShapes.pipeNonuple, 3),
                ItemList.EnergisedTesseract.get(6),
                MaterialLibAPI.getStack(Materials.SpaceTime, Shapes.rotor, 6),
                ItemList.Field_Generator_UEV.get(16),
                ItemList.Field_Generator_UIV.get(4),
                new ItemStack(huiCircuit, 8, 4),
                GTModHandler.getModItem(EnderIO.ID, "itemBasicCapacitor", 64, 5),
                GTModHandler.getModItem(EternalSingularity.ID, "eternal_singularity", 1))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.StellarAlloy, FluidShapes.fluidMolten, 50 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.RadoxPolymer, FluidShapes.fluidMolten, 32 * INGOTS))
            .itemOutputs(new ItemStack(Blocks.tfftStorageField, 1, 10))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(AssemblyLine);

        // LuV Capacitor
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 1))
            .metadata(SCANNING, new Scanning(40 * SECONDS, TierEU.RECIPE_IV))
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Osmiridium, TEBlockShapes.frameGt, 4),
                MaterialLibAPI.getStack(Materials.Osmiridium, Shapes.screw, 24),
                ItemList.Circuit_Board_Elite.get(1),
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.foil, 64),
                new Object[] { Circuits.LuV.getIngredient(), 4 },
                ItemList.Circuit_Parts_Crystal_Chip_Master.get(36),
                ItemList.Circuit_Parts_Crystal_Chip_Master.get(36),
                ItemList.Circuit_Chip_HPIC.get(64),
                ItemList.Circuit_Parts_DiodeASMD.get(8),
                ItemList.Circuit_Parts_CapacitorASMD.get(8),
                ItemList.Circuit_Parts_ResistorASMD.get(8),
                ItemList.Circuit_Parts_TransistorASMD.get(8),
                MaterialLibAPI.getStack(Materials.Platinum, Shapes.wireFine, 64))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 5 * INGOTS))
            .itemOutputs(new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 2))
            .duration(50 * SECONDS)
            .eut(80_000)
            .addTo(AssemblyLine);

        // ZPM Capacitor
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 2))
            .metadata(SCANNING, new Scanning(40 * SECONDS, TierEU.RECIPE_LuV))
            .itemInputs(
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.frameGt, 4),
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.screw, 24),
                MaterialLibAPI.getStack(Materials.Europium, Shapes.plate, 16),
                new Object[] { Circuits.ZPM.getIngredient(), 1 },
                new Object[] { Circuits.ZPM.getIngredient(), 1 },
                new Object[] { Circuits.ZPM.getIngredient(), 1 },
                new Object[] { Circuits.ZPM.getIngredient(), 1 },
                ItemList.Energy_LapotronicOrb2.get(8L),
                ItemList.Field_Generator_LuV.get(2),
                ItemList.Circuit_Wafer_SoC2.get(64),
                ItemList.Circuit_Wafer_SoC2.get(64),
                ItemList.Circuit_Parts_DiodeASMD.get(8),
                MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.cableGt01, 32))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Coolant, FluidShapes.fluidLiquid, 16_000))
            .itemOutputs(new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 3))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(100_000)
            .addTo(AssemblyLine);

        // UV Capacitor
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 3))
            .metadata(SCANNING, new Scanning(40 * SECONDS, TierEU.RECIPE_ZPM))
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.frameGt, 4),
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.screw, 24),
                MaterialLibAPI.getStack(Materials.Americium, Shapes.plate, 32),
                new Object[] { Circuits.UV.getIngredient(), 1 },
                new Object[] { Circuits.UV.getIngredient(), 1 },
                new Object[] { Circuits.UV.getIngredient(), 1 },
                new Object[] { Circuits.UV.getIngredient(), 1 },
                ItemList.Energy_Module.get(8L),
                ItemList.Field_Generator_ZPM.get(2),
                ItemList.Circuit_Wafer_HPIC.get(64),
                ItemList.Circuit_Wafer_HPIC.get(64),
                ItemList.Circuit_Parts_DiodeASMD.get(16),
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt01, 32))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Coolant, FluidShapes.fluidLiquid, 16_000))
            .itemOutputs(new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 4))
            .eut(200_000)
            .duration(1 * MINUTES + 40 * SECONDS)
            .addTo(AssemblyLine);
    }
}
