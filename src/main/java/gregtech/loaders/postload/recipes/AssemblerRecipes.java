package gregtech.loaders.postload.recipes;

import static goodgenerator.loader.Loaders.compactFusionCoil;
import static gregtech.api.enums.Mods.AppliedEnergistics2;
import static gregtech.api.enums.Mods.AvaritiaAddons;
import static gregtech.api.enums.Mods.BuildCraftFactory;
import static gregtech.api.enums.Mods.ExtraUtilities;
import static gregtech.api.enums.Mods.Forestry;
import static gregtech.api.enums.Mods.GalacticraftCore;
import static gregtech.api.enums.Mods.GalacticraftMars;
import static gregtech.api.enums.Mods.IC2NuclearControl;
import static gregtech.api.enums.Mods.IndustrialCraft2;
import static gregtech.api.enums.Mods.IronChests;
import static gregtech.api.enums.Mods.IronTanks;
import static gregtech.api.enums.Mods.NewHorizonsCoreMod;
import static gregtech.api.enums.Mods.OpenComputers;
import static gregtech.api.enums.Mods.Railcraft;
import static gregtech.api.enums.Mods.TwilightForest;
import static gregtech.api.enums.Variants.AlteredPricing;
import static gregtech.api.enums.Variants.WirelessPower;
import static gregtech.api.recipe.RecipeMaps.assemblerRecipes;
import static gregtech.api.util.GTModHandler.getModItem;
import static gregtech.api.util.GTRecipeBuilder.EIGHTH_INGOTS;
import static gregtech.api.util.GTRecipeBuilder.HALF_INGOTS;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.NUGGETS;
import static gregtech.api.util.GTRecipeBuilder.QUARTER_INGOTS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.STACKS;
import static gregtech.api.util.GTRecipeBuilder.TICKS;
import static kekztech.common.Blocks.lscLapotronicEnergyUnit;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import bartworks.common.loaders.ItemRegistry;
import goodgenerator.util.ItemRefer;
import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Circuits;
import gregtech.api.enums.Dyes;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.Variants;
import gregtech.api.enums.materials.BlockShapes;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.enums.materials.TEBlockShapes;
import gregtech.api.enums.materials.Wildcard;
import gregtech.api.material.MaterialData;
import gregtech.api.objects.OreDictItemStack;
import gregtech.api.objects.SubstituteFluidStack;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import tectech.thing.CustomItemList;

@SuppressWarnings({ "PointlessArithmeticExpression" })
public class AssemblerRecipes implements Runnable {

    @Override
    public void run() {

        this.withBartWorks();
        this.withGalacticraftMars();
        this.withRailcraft();
        this.withGTNHLanthAndGTPP();
        this.loadInputBusesRecipes();
        this.loadInputHatchesRecipes();
        this.loadOutputBusesRecipes();
        this.loadOutputHatchesRecipes();
        this.loadWirelessEnergyRecipes();
        this.withIC2NuclearControl();
        this.withBEC();

        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), ItemList.Cover_SolarPanel.get(1))
                .itemOutputs(ItemList.Machine_ULV_SolarPanel.get(1))
                .fluidInputs(SubstituteFluidStack.soldering(QUARTER_INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(MaterialLibAPI.getStack(Materials.Redstone, Shapes.dust, 1), GTUtility.getEmptyCell(1L))
                .circuit(1)
                .itemOutputs(ItemList.Spray_Empty.get(1L))
                .duration(40 * SECONDS)
                .eut(1)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plateDouble, 1),
                    MaterialLibAPI.getStack(Materials.Aluminium, Shapes.ring, 2))
                .circuit(1)
                .itemOutputs(ItemList.ThermosCan_Empty.get(1L))
                .duration(40 * SECONDS)
                .eut(1)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.plateDouble, 4),
                    MaterialLibAPI.getStack(Materials.Bronze, Shapes.ring, 4))
                .circuit(1)
                .itemOutputs(ItemList.Large_Fluid_Cell_Steel.get(1L))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plateDouble, 4),
                    MaterialLibAPI.getStack(Materials.Platinum, Shapes.ring, 4))
                .circuit(1)
                .itemOutputs(ItemList.Large_Fluid_Cell_TungstenSteel.get(1L))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plateDouble, 4),
                    MaterialLibAPI.getStack(Materials.Silver, Shapes.ring, 4))
                .circuit(1)
                .itemOutputs(ItemList.Large_Fluid_Cell_Aluminium.get(1L))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plateDouble, 4),
                    MaterialLibAPI.getStack(Materials.Electrum, Shapes.ring, 4))
                .circuit(1)
                .itemOutputs(ItemList.Large_Fluid_Cell_StainlessSteel.get(1L))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.plateDouble, 4),
                    MaterialLibAPI.getStack(Materials.RoseGold, Shapes.ring, 4))
                .circuit(1)
                .itemOutputs(ItemList.Large_Fluid_Cell_Titanium.get(1L))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.RhodiumPlatedPalladium, Shapes.plateDouble, 4),
                    MaterialLibAPI.getStack(Materials.Palladium, Shapes.ring, 4))
                .circuit(1)
                .itemOutputs(ItemList.Large_Fluid_Cell_Chrome.get(1L))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_EV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.plateDouble, 4),
                    MaterialLibAPI.getStack(Materials.Naquadah, Shapes.ring, 4))
                .circuit(1)
                .itemOutputs(ItemList.Large_Fluid_Cell_Iridium.get(1L))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.plateDouble, 4),
                    MaterialLibAPI.getStack(Materials.ElectrumFlux, Shapes.ring, 4))
                .circuit(1)
                .itemOutputs(ItemList.Large_Fluid_Cell_Osmium.get(1L))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_IV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plateDouble, 4),
                    MaterialLibAPI.getStack(Materials.Draconium, Shapes.ring, 4))
                .circuit(1)
                .itemOutputs(ItemList.Large_Fluid_Cell_Neutronium.get(1L))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Redstone, Shapes.dust, 1),
                    ItemList.Large_Fluid_Cell_Aluminium.get(1))
                .circuit(1)
                .itemOutputs(ItemList.Spray_Color_Remover_Empty.get(1L))
                .duration(40 * SECONDS)
                .eut(1)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Wood, Shapes.bolt, 1),
                    MaterialLibAPI.getStack(Materials.Phosphorus, Shapes.dustSmall, 1))
                .circuit(1)
                .itemOutputs(ItemList.Tool_Matches.get(1L))
                .duration(16 * TICKS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Wood, Shapes.bolt, 1),
                    MaterialLibAPI.getStack(Materials.TricalciumPhosphate, Shapes.dustSmall, 1))
                .circuit(1)
                .itemOutputs(ItemList.Tool_Matches.get(1L))
                .duration(16 * TICKS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Wood, Shapes.bolt, 4),
                    MaterialLibAPI.getStack(Materials.Phosphorus, Shapes.dust, 1))
                .circuit(1)
                .itemOutputs(ItemList.Tool_Matches.get(4L))
                .duration(3 * SECONDS + 4 * TICKS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Wood, Shapes.bolt, 4),
                    MaterialLibAPI.getStack(Materials.TricalciumPhosphate, Shapes.dust, 1))
                .circuit(1)
                .itemOutputs(ItemList.Tool_Matches.get(4L))
                .duration(3 * SECONDS + 4 * TICKS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(MaterialLibAPI.getStack(Materials.Invar, Shapes.plate, 2), new ItemStack(Items.flint, 1))
                .circuit(1)
                .itemOutputs(ItemList.Tool_Lighter_Invar_Empty.get(1L))
                .duration(12 * SECONDS + 16 * TICKS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(MaterialLibAPI.getStack(Materials.Platinum, Shapes.plate, 2), new ItemStack(Items.flint, 1))
                .circuit(1)
                .itemOutputs(ItemList.Tool_Lighter_Platinum_Empty.get(1L))
                .duration(12 * SECONDS + 16 * TICKS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 1),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(ItemList.Upgrade_Lock.get(1L))
                .duration(5 * MINUTES + 20 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 1),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(ItemList.Upgrade_Lock.get(1L))
                .duration(5 * MINUTES + 20 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.CastIron, Shapes.plate, 1),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(ItemList.Upgrade_Lock.get(1L))
                .duration(5 * MINUTES + 20 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Sensor_EV.get(1L), MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(ItemList.Cover_PlayerDetector.get(1L))
                .duration(2 * MINUTES + 40 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 1), ItemList.Cover_Drain.get(1L))
                .circuit(1)
                .itemOutputs(ItemList.Cover_Shutter.get(1L))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 1), ItemList.Cover_Drain.get(1L))
                .circuit(1)
                .itemOutputs(ItemList.Cover_Shutter.get(1L))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(MaterialLibAPI.getStack(Materials.CastIron, Shapes.plate, 1), ItemList.Cover_Drain.get(1L))
                .circuit(1)
                .itemOutputs(ItemList.Cover_Shutter.get(1L))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 2),
                    new ItemStack(Blocks.iron_bars, 2))
                .circuit(1)
                .itemOutputs(ItemList.Cover_Drain.get(1L))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 2),
                    new ItemStack(Blocks.iron_bars, 2))
                .circuit(1)
                .itemOutputs(ItemList.Cover_Drain.get(1L))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.CastIron, Shapes.plate, 2),
                    new ItemStack(Blocks.iron_bars, 2))
                .circuit(1)
                .itemOutputs(ItemList.Cover_Drain.get(1L))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 1),
                    new ItemStack(Blocks.crafting_table, 1))
                .circuit(1)
                .itemOutputs(ItemList.Cover_Crafting.get(1L))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 1),
                    new ItemStack(Blocks.crafting_table, 1))
                .circuit(1)
                .itemOutputs(ItemList.Cover_Crafting.get(1L))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.CastIron, Shapes.plate, 1),
                    new ItemStack(Blocks.crafting_table, 1))
                .circuit(1)
                .itemOutputs(ItemList.Cover_Crafting.get(1L))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Cover_Screen.get(1L), ItemList.Cover_FluidDetector.get(1L))
                .circuit(1)
                .itemOutputs(ItemList.Cover_FluidStorageMonitor.get(1L))
                .duration(40 * SECONDS)
                .eut(4)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Sensor_LV.get(1L), ItemList.Emitter_LV.get(1L))
                .circuit(1)
                .itemOutputs(ItemList.NC_SensorKit.get(1L))
                .duration(1 * MINUTES + 20 * SECONDS)
                .eut(2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Emitter_EV.get(1L),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(ItemList.Cover_RedstoneTransmitter.get(1L))
                .duration(2 * MINUTES + 40 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Sensor_EV.get(1L),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(ItemList.Cover_RedstoneReceiver.get(1L))
                .duration(2 * MINUTES + 40 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Emitter_MV.get(1L), MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(ItemList.Cover_NeedsMaintainance.get(1L))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Tin, Shapes.plate, 2),
                    ItemList.Component_Filter.get(1L),
                    ItemList.Conveyor_Module_LV.get(1L))
                .circuit(1)
                .itemOutputs(ItemList.ItemFilter_Export.get(1L))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Tin, Shapes.plate, 2),
                    ItemList.Component_Filter.get(1L),
                    ItemList.Conveyor_Module_LV.get(1L))
                .circuit(2)
                .itemOutputs(ItemList.ItemFilter_Import.get(1L))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Aluminium, TEBlockShapes.cableGt01, 2),
                    MaterialLibAPI.getStack(Materials.BlueSteel, Shapes.plate, 2))
                .itemOutputs(ItemList.BatteryHull_EV.get(1L))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Platinum, TEBlockShapes.cableGt01, 2),
                    MaterialLibAPI.getStack(Materials.RoseGold, Shapes.plate, 6))
                .itemOutputs(ItemList.BatteryHull_IV.get(1L))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.cableGt01, 2),
                    MaterialLibAPI.getStack(Materials.RedSteel, Shapes.plate, 18))
                .itemOutputs(ItemList.BatteryHull_LuV.get(1L))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt01, 2),
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.plate, 6))
                .itemOutputs(ItemList.BatteryHull_ZPM.get(1L))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.ElectrumFlux, TEBlockShapes.cableGt01, 2),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.plate, 18))
                .itemOutputs(ItemList.BatteryHull_UV.get(1L))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.ElectrumFlux, TEBlockShapes.cableGt02, 2),
                    MaterialLibAPI.getStack(Materials.Naquadah, Shapes.plate, 24))
                .itemOutputs(ItemList.BatteryHull_UHV.get(1L))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_UV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.ElectrumFlux, TEBlockShapes.cableGt04, 2),
                    MaterialLibAPI.getStack(Materials.NaquadahEnriched, Shapes.plate, 36))
                .itemOutputs(ItemList.BatteryHull_UEV.get(1L))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.ElectrumFlux, TEBlockShapes.cableGt08, 2),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plate, 48))
                .itemOutputs(ItemList.BatteryHull_UIV.get(1L))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 32 * INGOTS))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.SuperconductorUHV, TEBlockShapes.wireGt16, 2),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 56))
                .itemOutputs(ItemList.BatteryHull_UMV.get(1L))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * STACKS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.SuperconductorUHV, TEBlockShapes.wireGt16, 2),
                    MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.plate, 64))
                .itemOutputs(ItemList.BatteryHull_UxV.get(1L))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 18432))
                .duration(60 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(assemblerRecipes);
            if (!Variants.checkIfActive(WirelessPower)) {
                for (int i = 0; i < ItemList.WIRELESS_ENERGY_COVERS.length; i++) {
                    GTValues.RA.stdBuilder()
                        .itemInputs(
                            MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plateDense, 4),
                            CustomItemList.Machine_Multi_Transformer.get(1),
                            MaterialLibAPI.getStack(Materials.Infinity, TEBlockShapes.wireGt01, 2),
                            ItemList.WIRELESS_ENERGY_HATCHES[i + 1].get(1))
                        .itemOutputs(ItemList.WIRELESS_ENERGY_COVERS[i].get(1L))
                        .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTEC, FluidShapes.fluidGt, 32_000))
                        .duration(10 * SECONDS)
                        .eut(TierEU.RECIPE_UMV)
                        .addTo(assemblerRecipes);
                }
            }

            // Plasma Collider Casing
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Duranium, TEBlockShapes.frameGt, 1),
                    MaterialLibAPI.getStack(Materials.Runite, Shapes.plateDouble, 4),
                    getModItem(IndustrialCraft2.ID, "reactorReflector", 1, 1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 576))
                .itemOutputs(ItemList.CasingPlasmaCollider.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(assemblerRecipes);

        }

        // If Cleanroom is enabled, add an assembler recipe
        if (GTMod.proxy.mEnableCleanroom) {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Hull_HV.get(1L),
                    ItemList.Component_Filter.get(3L),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.rotor, 1),
                    ItemList.Electric_Motor_HV.get(2L),
                    Circuits.HV.get(1))
                .circuit(1)
                .itemOutputs(ItemList.Machine_Multi_Cleanroom.get(1L))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.StainlessSteel, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(60 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);
        }

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Cover_Shutter.get(1L), Circuits.LV.get(1))
            .circuit(1)
            .itemOutputs(ItemList.FluidFilter.get(1L))
            .duration(40 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Cover_Shutter.get(1L), Circuits.LV.get(1), ItemList.Component_Filter.get(1L))
            .circuit(2)
            .itemOutputs(ItemList.ItemFilterCover.get(1L))
            .duration(40 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("stickWood", 1))
            .circuit(2)
            .itemOutputs(ItemList.FR_Stick.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SeedOil, FluidShapes.fluidGt, 50))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("logWood", 8))
            .circuit(8)
            .itemOutputs(ItemList.FR_Casing_Impregnated.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SeedOil, FluidShapes.fluidGt, 250))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.BlackSteel, TEBlockShapes.frameGt, 1),
                MaterialLibAPI.getStack(Materials.Polyethylene, Shapes.dust, 1))
            .itemOutputs(ItemList.Block_Plascrete.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Concrete, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(10 * SECONDS)
            .eut(48)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plateDense, 16),
                Circuits.EV.get(4),
                ItemList.Electric_Motor_IV.get(16),
                ItemList.Emitter_EV.get(4),
                ItemList.Duct_Tape.get(64),
                ItemList.Energy_LapotronicOrb.get(1))
            .circuit(4)
            .itemOutputs(ItemList.TierdDrone0.get(4))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.GlueAdvanced, FluidShapes.fluidGt, 1 * INGOTS))
            .duration(10 * SECONDS)
            .eut(48)
            .addTo(assemblerRecipes);

        // Drone Centre
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Casing_Assembler.get(1),
                ItemList.Cover_SolarPanel_HV.get(4),
                ItemList.Conveyor_Module_IV.get(2),
                ItemList.Robot_Arm_IV.get(2),
                ItemList.Sensor_IV.get(2),
                ItemList.Energy_LapotronicOrb.get(4),
                ItemList.Cover_WirelessNeedsMaintainance.get(1),
                GalacticraftCore.isModLoaded() ? GTModHandler.getModItem(GalacticraftCore.ID, "item.basicItem", 1, 19)
                    : ItemList.Sensor_EV.get(4))
            .itemOutputs(ItemList.DroneCentre.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.GlueAdvanced, FluidShapes.fluidGt, 8_000))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        // Drone down link hatch
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hatch_Maintenance.get(1),
                ItemList.Sensor_IV.get(1),
                new ItemStack(GregTechAPI.sBlockReinforced, 2, 9),
                ItemList.Conveyor_Module_EV.get(1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_DroneDownLink.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.GlueAdvanced, FluidShapes.fluidGt, 1_000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        for (Dyes dye : Dyes.VALUES) {
            for (Fluid dyeFluid : dye.getFluidDyes()) {
                GTValues.RA.stdBuilder()
                    .itemInputs(new ItemStack(Items.string, 3))
                    .circuit(3)
                    .itemOutputs(new ItemStack(Blocks.carpet, 2, Dyes.transformDyeIndex(dye.mIndex)))
                    .fluidInputs(new FluidStack(dyeFluid, 24))
                    .duration(6 * SECONDS + 8 * TICKS)
                    .eut(5)
                    .addTo(assemblerRecipes);
            }
        }

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.PolyvinylChloride, Shapes.foil, 1),
                ItemList.Paper_Printed_Pages.get(1))
            .itemOutputs(new ItemStack(Items.written_book, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 20))
            .duration(1 * SECONDS + 12 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.PolyvinylChloride, Shapes.foil, 1),
                MaterialLibAPI.getStack(Materials.Paper, Shapes.plate, 3))
            .itemOutputs(new ItemStack(Items.book, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 20))
            .duration(20 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                GTModHandler.getIC2Item("carbonMesh", 4),
                MaterialLibAPI.getStack(Materials.Zinc, Shapes.foil, 16))
            .circuit(1)
            .itemOutputs(ItemList.Component_Filter.get(1))
            .duration(1 * MINUTES + 20 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.wireFine, 64),
                MaterialLibAPI.getStack(Materials.Zinc, Shapes.foil, 16))
            .circuit(1)
            .itemOutputs(ItemList.Component_Filter.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(1 * MINUTES + 20 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Graphite, Shapes.dust, 64),
                ItemList.Circuit_Silicon_Wafer2.get(32))
            .circuit(1)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Graphene, Shapes.dust, 64))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.GlueAdvanced, FluidShapes.fluidGt, 500))
            .duration(2 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Graphite, Shapes.dust, 64),
                ItemList.Circuit_Silicon_Wafer3.get(8))
            .circuit(1)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Graphene, Shapes.dust, 64))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.GlueAdvanced, FluidShapes.fluidGt, 250))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_LV.get(1), Circuits.LV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_LV.get(1))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_MV.get(1), Circuits.MV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_MV.get(1))
            .duration(17 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_HV.get(1), Circuits.HV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_HV.get(1))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_EV.get(1), Circuits.EV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_EV.get(1))
            .duration(12 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_IV.get(1), Circuits.IV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_IV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_LuV.get(1), Circuits.LuV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_LuV.get(1))
            .duration(7 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_ZPM.get(1), Circuits.ZPM.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_ZPM.get(1))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_UV.get(1), Circuits.UV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_UV.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_UV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_UHV.get(1), Circuits.UHV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_UHV.get(1))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_UHV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_UEV.get(1), Circuits.UEV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_UEV.get(1))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_UEV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_UIV.get(1), Circuits.UIV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_UIV.get(1))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_UIV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_UMV.get(1), Circuits.UMV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_UMV.get(1))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_UMV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Electric_Pump_UXV.get(1), Circuits.UXV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.FluidRegulator_UXV.get(1))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Steam_Valve_LV.get(1), Circuits.LV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.Steam_Regulator_LV.get(1))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Steam_Valve_MV.get(1), Circuits.MV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.Steam_Regulator_MV.get(1))
            .duration(17 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Steam_Valve_HV.get(1), Circuits.HV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.Steam_Regulator_HV.get(1))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Steam_Valve_EV.get(1), Circuits.EV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.Steam_Regulator_EV.get(1))
            .duration(12 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Steam_Valve_IV.get(1), Circuits.IV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.Steam_Regulator_IV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Electric_Pump_LV.get(1),
                ItemList.Electric_Motor_LV.get(1),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.gearGt, 2))
            .circuit(5)
            .itemOutputs(ItemList.Steam_Valve_LV.get(1))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Electric_Pump_MV.get(1),
                ItemList.Electric_Motor_MV.get(1),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.gearGt, 2))
            .circuit(5)
            .itemOutputs(ItemList.Steam_Valve_MV.get(1))
            .duration(17 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Electric_Pump_HV.get(1),
                ItemList.Electric_Motor_HV.get(1),
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.gearGt, 2))
            .circuit(5)
            .itemOutputs(ItemList.Steam_Valve_HV.get(1))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Electric_Pump_EV.get(1),
                ItemList.Electric_Motor_EV.get(1),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.gearGt, 2))
            .circuit(5)
            .itemOutputs(ItemList.Steam_Valve_EV.get(1))
            .duration(12 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Electric_Pump_IV.get(1),
                ItemList.Electric_Motor_IV.get(1),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.gearGt, 2))
            .circuit(5)
            .itemOutputs(ItemList.Steam_Valve_IV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 4), Circuits.LV.get(4))
            .circuit(3)
            .itemOutputs(ItemList.Schematic.get(1L))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 3), Circuits.MV.get(2))
            .circuit(3)
            .itemOutputs(ItemList.Schematic.get(1L))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plate, 2), Circuits.HV.get(1))
            .circuit(3)
            .itemOutputs(ItemList.Schematic.get(1L))
            .duration(7 * SECONDS + 10 * TICKS)
            .eut(48)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_HV.get(1L),
                MaterialLibAPI.getStack(Materials.Gold, TEBlockShapes.cableGt01, 1),
                ItemList.Circuit_Chip_LPIC.get(2L),
                ItemList.HV_Coil.get(2L),
                ItemList.Reactor_Coolant_He_1.get(1L),
                ItemList.Electric_Pump_HV.get(1L))
            .itemOutputs(ItemList.Hatch_Energy_HV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_EV.get(1L),
                MaterialLibAPI.getStack(Materials.Aluminium, TEBlockShapes.cableGt01, 1),
                ItemList.Circuit_Chip_PIC.get(2L),
                ItemList.EV_Coil.get(2L),
                ItemList.Reactor_Coolant_He_1.get(1L),
                ItemList.Electric_Pump_EV.get(1L))
            .itemOutputs(ItemList.Hatch_Energy_EV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_IV.get(1L),
                MaterialLibAPI.getStack(Materials.SuperconductorIV, TEBlockShapes.wireGt01, 1),
                ItemList.Circuit_Chip_HPIC.get(2L),
                ItemList.IV_Coil.get(2L),
                ItemList.Reactor_Coolant_He_3.get(1L),
                ItemList.Electric_Pump_IV.get(1L))
            .itemOutputs(ItemList.Hatch_Energy_IV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_HV.get(1L),
                MaterialLibAPI.getStack(Materials.Gold, TEBlockShapes.cableGt01, 1),
                ItemList.Circuit_Chip_LPIC.get(2L),
                ItemList.HV_Coil.get(2L),
                ItemList.Reactor_Coolant_NaK_1.get(1L),
                ItemList.Electric_Pump_HV.get(1L))
            .itemOutputs(ItemList.Hatch_Energy_HV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_EV.get(1L),
                MaterialLibAPI.getStack(Materials.Aluminium, TEBlockShapes.cableGt01, 1),
                ItemList.Circuit_Chip_PIC.get(2L),
                ItemList.EV_Coil.get(2L),
                ItemList.Reactor_Coolant_NaK_1.get(1L),
                ItemList.Electric_Pump_EV.get(1L))
            .itemOutputs(ItemList.Hatch_Energy_EV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_IV.get(1L),
                MaterialLibAPI.getStack(Materials.SuperconductorIV, TEBlockShapes.wireGt01, 1),
                ItemList.Circuit_Chip_HPIC.get(2L),
                ItemList.IV_Coil.get(2L),
                ItemList.Reactor_Coolant_NaK_3.get(1L),
                ItemList.Electric_Pump_IV.get(1L))
            .itemOutputs(ItemList.Hatch_Energy_IV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_HV.get(1L),
                MaterialLibAPI.getStack(Materials.Gold, Shapes.spring, 1),
                ItemList.Circuit_Chip_LPIC.get(2L),
                ItemList.HV_Coil.get(2L),
                ItemList.Reactor_Coolant_He_1.get(1L),
                ItemList.Electric_Pump_HV.get(1L))
            .itemOutputs(ItemList.Hatch_Dynamo_HV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_EV.get(1L),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.spring, 1),
                ItemList.Circuit_Chip_PIC.get(2L),
                ItemList.EV_Coil.get(2L),
                ItemList.Reactor_Coolant_He_1.get(1L),
                ItemList.Electric_Pump_EV.get(1L))
            .itemOutputs(ItemList.Hatch_Dynamo_EV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_IV.get(1L),
                MaterialLibAPI.getStack(Materials.SuperconductorIVBase, Shapes.spring, 1),
                ItemList.Circuit_Chip_HPIC.get(2L),
                ItemList.IV_Coil.get(2L),
                ItemList.Reactor_Coolant_He_3.get(1L),
                ItemList.Electric_Pump_IV.get(1L))
            .itemOutputs(ItemList.Hatch_Dynamo_IV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_HV.get(1L),
                MaterialLibAPI.getStack(Materials.Gold, Shapes.spring, 1),
                ItemList.Circuit_Chip_LPIC.get(2L),
                ItemList.HV_Coil.get(2L),
                ItemList.Reactor_Coolant_NaK_1.get(1L),
                ItemList.Electric_Pump_HV.get(1L))
            .itemOutputs(ItemList.Hatch_Dynamo_HV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_EV.get(1L),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.spring, 1),
                ItemList.Circuit_Chip_PIC.get(2L),
                ItemList.EV_Coil.get(2L),
                ItemList.Reactor_Coolant_NaK_1.get(1L),
                ItemList.Electric_Pump_EV.get(1L))
            .itemOutputs(ItemList.Hatch_Dynamo_EV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_IV.get(1L),
                MaterialLibAPI.getStack(Materials.SuperconductorIVBase, Shapes.spring, 1),
                ItemList.Circuit_Chip_HPIC.get(2L),
                ItemList.IV_Coil.get(2L),
                ItemList.Reactor_Coolant_NaK_3.get(1L),
                ItemList.Electric_Pump_IV.get(1L))
            .itemOutputs(ItemList.Hatch_Dynamo_IV.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.pipeHuge, 2),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.gearGt, 2))
            .circuit(2)
            .itemOutputs(ItemList.Long_Distance_Pipeline_Fluid.get(2L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Tin, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Tin, TEBlockShapes.itemPipeHuge, 2),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.gearGt, 2))
            .circuit(2)
            .itemOutputs(ItemList.Long_Distance_Pipeline_Item.get(2L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Tin, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.pipeLarge, 2),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 9))
            .circuit(24)
            .itemOutputs(ItemList.Long_Distance_Pipeline_Fluid_Pipe.get(64L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Tin, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Tin, TEBlockShapes.itemPipeLarge, 2),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 9))
            .circuit(24)
            .itemOutputs(ItemList.Long_Distance_Pipeline_Item_Pipe.get(64L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Tin, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.StainlessSteel, TEBlockShapes.pipeQuadruple, 1),
                ItemList.Hull_EV.get(1L))
            .circuit(4)
            .itemOutputs(ItemList.Hatch_Input_Multi_2x2_EV.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glass, FluidShapes.fluidMolten, 16 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.pipeQuadruple, 1),
                ItemList.Hull_IV.get(1L))
            .circuit(4)
            .itemOutputs(ItemList.Hatch_Input_Multi_2x2_IV.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glass, FluidShapes.fluidMolten, 16 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.pipeQuadruple, 1),
                ItemList.Hull_LuV.get(1L))
            .circuit(4)
            .itemOutputs(ItemList.Hatch_Input_Multi_2x2_LuV.get(1L))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 16 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.NiobiumTitanium, TEBlockShapes.pipeQuadruple, 1),
                ItemList.Hull_ZPM.get(1L))
            .circuit(4)
            .itemOutputs(ItemList.Hatch_Input_Multi_2x2_ZPM.get(1L))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 16 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.MysteriousCrystal, TEBlockShapes.pipeQuadruple, 1),
                ItemList.Hull_UV.get(1L))
            .circuit(4)
            .itemOutputs(ItemList.Hatch_Input_Multi_2x2_UV.get(1L))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 16 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.pipeQuadruple, 1),
                ItemList.Hull_UHV.get(1L))
            .circuit(4)
            .itemOutputs(ItemList.Hatch_Input_Multi_2x2_UHV.get(1L))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 16 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UHV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 4),
                MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.frameGt, 1),
                ItemList.Robot_Arm_IV.get(2L))
            .circuit(3)
            .itemOutputs(ItemList.Casing_Gearbox_TungstenSteel.get(1L))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        { // limiting lifetime of the variables
            ItemStack flask = ItemList.VOLUMETRIC_FLASK.get(1);
            NBTTagCompound nbtFlask = new NBTTagCompound();
            int[] capacities = new int[] { 1 * INGOTS, 2 * INGOTS, 4 * INGOTS, 5 * INGOTS, 6 * INGOTS, 1 * HALF_INGOTS,
                7 * HALF_INGOTS, 13 * HALF_INGOTS, 250, 500, 1000 };
            int[] circuitConfigurations = new int[] { 1, 2, 3, 4, 5, 6, 7, 8, 10, 11, 24 };
            for (int i = 0; i < capacities.length; i++) {
                nbtFlask.setInteger("Capacity", capacities[i]);
                flask.setTagCompound(nbtFlask);

                GTValues.RA.stdBuilder()
                    .itemInputs(ItemList.VOLUMETRIC_FLASK.get(1))
                    .circuit(circuitConfigurations[i])
                    .itemOutputs(flask)
                    .duration(10 * TICKS)
                    .eut(TierEU.RECIPE_LV)
                    .addTo(assemblerRecipes);
            }
        }

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_LV.get(1),
                MaterialLibAPI.getStack(Materials.Bronze, TEBlockShapes.pipeMedium, 1),
                MaterialLibAPI.getStack(Materials.Bronze, Shapes.rotor, 1),
                ItemList.Electric_Motor_LV.get(1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_Muffler_LV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_MV.get(1),
                MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.pipeMedium, 1),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.rotor, 1),
                ItemList.Electric_Motor_MV.get(1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_Muffler_MV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_HV.get(1),
                MaterialLibAPI.getStack(Materials.StainlessSteel, TEBlockShapes.pipeLarge, 1),
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.rotor, 1),
                ItemList.Electric_Motor_HV.get(1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_Muffler_HV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_EV.get(1),
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.pipeLarge, 1),
                ItemList.Electric_Motor_EV.get(1),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.rotor, 1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_Muffler_EV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_IV.get(1),
                MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.pipeLarge, 1),
                ItemList.Electric_Motor_IV.get(1),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.rotor, 1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_Muffler_IV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_LuV.get(1),
                MaterialLibAPI.getStack(Materials.Enderium, TEBlockShapes.pipeLarge, 1),
                ItemList.Electric_Motor_LuV.get(1),
                MaterialLibAPI.getStack(Materials.Enderium, Shapes.rotor, 1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_Muffler_LuV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_ZPM.get(1),
                MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.pipeLarge, 1),
                ItemList.Electric_Motor_ZPM.get(1),
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.rotor, 1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_Muffler_ZPM.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_UV.get(1),
                MaterialLibAPI.getStack(Materials.NetherStar, TEBlockShapes.pipeLarge, 1),
                ItemList.Electric_Motor_UV.get(1),
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.rotor, 1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_Muffler_UV.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_UHV.get(1),
                MaterialLibAPI.getStack(Materials.MysteriousCrystal, TEBlockShapes.pipeLarge, 1),
                ItemList.Electric_Motor_UHV.get(1),
                MaterialLibAPI.getStack(Materials.CosmicNeutronium, Shapes.rotor, 1))
            .circuit(3)
            .itemOutputs(ItemList.Hatch_Muffler_MAX.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_UHV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.redstone_torch, 2, 32767),
                MaterialLibAPI.getStack(Materials.Redstone, Shapes.dust, 1))
            .itemOutputs(new ItemStack(Items.repeater, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Concrete, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(4 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("leather", 1), new ItemStack(Items.lead, 1, 32767))
            .itemOutputs(new ItemStack(Items.name_tag, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 1 * HALF_INGOTS))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Paper, Shapes.plate, 8),
                new ItemStack(Items.compass, 1, 32767))
            .itemOutputs(new ItemStack(Items.map, 1, 0))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Tantalum, Shapes.dust, 1),
                MaterialLibAPI.getStack(Materials.Manganese, Shapes.foil, 1))
            .itemOutputs(ItemList.Battery_RE_ULV_Tantalum.get(8))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(TwilightForest.ID, "item.charmOfLife1", 4L, 0))
            .circuit(4)
            .itemOutputs(getModItem(TwilightForest.ID, "item.charmOfLife2", 1L, 0))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(TwilightForest.ID, "item.charmOfKeeping1", 4L, 0))
            .circuit(4)
            .itemOutputs(getModItem(TwilightForest.ID, "item.charmOfKeeping2", 1L, 0))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(TwilightForest.ID, "item.charmOfKeeping2", 4L, 0))
            .circuit(4)
            .itemOutputs(getModItem(TwilightForest.ID, "item.charmOfKeeping3", 1L, 0))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(TwilightForest.ID, "item.charmOfLife2", 1L, 0))
            .circuit(1)
            .itemOutputs(getModItem(TwilightForest.ID, "item.charmOfLife1", 4L, 0))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(TwilightForest.ID, "item.charmOfKeeping2", 1L, 0))
            .circuit(1)
            .itemOutputs(getModItem(TwilightForest.ID, "item.charmOfKeeping1", 4L, 0))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(TwilightForest.ID, "item.charmOfKeeping3", 1L, 0))
            .circuit(1)
            .itemOutputs(getModItem(TwilightForest.ID, "item.charmOfKeeping2", 4L, 0))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 16),
                getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 20))
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 23))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Redstone, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 17),
                getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 20))
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 24))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Redstone, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 18),
                getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 20))
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 22))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Redstone, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        final ItemStack certusQuartzSeed = getModItem(AppliedEnergistics2.ID, "item.ItemCrystalSeed", 2L, 0);
        NBTTagCompound certusQuartzTag = new NBTTagCompound();
        certusQuartzTag.setInteger("progress", 0);
        certusQuartzSeed.setTagCompound(certusQuartzTag);
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.CertusQuartz, Shapes.dust, 1),
                new ItemStack(Blocks.sand, 1, 32767))
            .itemOutputs(certusQuartzSeed)
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        final ItemStack netherQuartzSeed = getModItem(AppliedEnergistics2.ID, "item.ItemCrystalSeed", 2L, 600);
        NBTTagCompound netherQuartzTag = new NBTTagCompound();
        netherQuartzTag.setInteger("progress", 600);
        netherQuartzSeed.setTagCompound(netherQuartzTag);
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.NetherQuartz, Shapes.dust, 1),
                new ItemStack(Blocks.sand, 1, 32767))
            .itemOutputs(netherQuartzSeed)
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        final ItemStack fluixSeed = getModItem(AppliedEnergistics2.ID, "item.ItemCrystalSeed", 2L, 1200);
        NBTTagCompound fluixTag = new NBTTagCompound();
        fluixTag.setInteger("progress", 1200);
        fluixSeed.setTagCompound(fluixTag);
        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 8),
                new ItemStack(Blocks.sand, 1, 32767))
            .itemOutputs(fluixSeed)
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.FR_Wax.get(6), new ItemStack(Items.string, 1, 32767))
            .itemOutputs(getModItem(Forestry.ID, "candle", 24L, 0))
            .fluidInputs(GTUtility.getWater(600))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.FR_Wax.get(2), ItemList.FR_Silk.get(1))
            .itemOutputs(getModItem(Forestry.ID, "candle", 8L, 0))
            .fluidInputs(GTUtility.getWater(200))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.FR_Silk.get(9))
            .circuit(9)
            .itemOutputs(getModItem(Forestry.ID, "craftingMaterial", 1L, 3))
            .fluidInputs(GTUtility.getWater(500))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(Forestry.ID, "propolis", 5L, 2))
            .circuit(5)
            .itemOutputs(getModItem(Forestry.ID, "craftingMaterial", 1L, 1))
            .duration(16 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1), new ItemStack(Blocks.wool, 1, 32767))
            .itemOutputs(new ItemStack(Blocks.torch, 6, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Creosote, FluidShapes.fluidGt, 1_000))
            .duration(2 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(Forestry.ID, "craftingMaterial", 5L, 1))
            .circuit(5)
            .itemOutputs(MaterialLibAPI.getStack(Materials.EnderPearl, Shapes.gem, 1))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.piston, 1, 32767), new ItemStack(Items.slime_ball, 1, 32767))
            .itemOutputs(new ItemStack(Blocks.sticky_piston, 1, 0))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.piston, 1, 32767), ItemList.IC2_Resin.get(1))
            .itemOutputs(new ItemStack(Blocks.sticky_piston, 1, 0))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.piston, 1, 32767))
            .circuit(1)
            .itemOutputs(new ItemStack(Blocks.sticky_piston, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 100))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Rubber, Shapes.plate, 3),
                GTModHandler.getIC2Item("carbonMesh", 3))
            .circuit(1)
            .itemOutputs(ItemList.Duct_Tape.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 300))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.StyreneButadieneRubber, Shapes.plate, 2),
                GTModHandler.getIC2Item("carbonMesh", 2))
            .circuit(2)
            .itemOutputs(ItemList.Duct_Tape.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 200))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.RubberSilicone, Shapes.plate, 1),
                GTModHandler.getIC2Item("carbonMesh", 1))
            .circuit(3)
            .itemOutputs(ItemList.Duct_Tape.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 100))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        // Maintenance Hatch Recipes Using BrainTech + Refined Glue. Info: One BrainTech Recipe Is In GT+ü Originally.
        // The Maintenance Hatch Recipe using SuperGlue is there.

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Hull_LV.get(1), ItemList.Duct_Tape.get(2))
            .circuit(2)
            .itemOutputs(ItemList.Hatch_Maintenance.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 1_000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Paper, Shapes.plate, 3), new OreDictItemStack("leather", 1))
            .itemOutputs(new ItemStack(Items.book, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 20))
            .duration(1 * SECONDS + 12 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Paper, Shapes.plate, 3),
                MaterialLibAPI.getStack(Materials.Paper, Shapes.plateQuadruple, 1))
            .itemOutputs(new ItemStack(Items.book, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 20))
            .duration(1 * SECONDS + 12 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Paper_Printed_Pages.get(1), new OreDictItemStack("leather", 1))
            .itemOutputs(new ItemStack(Items.written_book, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 20))
            .duration(1 * SECONDS + 12 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Baked_Cake.get(1), new ItemStack(Items.egg, 1, 0))
            .itemOutputs(new ItemStack(Items.cake, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Milk, FluidShapes.fluidGt, 3_000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Bun.get(2))
            .circuit(2)
            .itemOutputs(ItemList.Food_Sliced_Buns.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Bread.get(2))
            .circuit(2)
            .itemOutputs(ItemList.Food_Sliced_Breads.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Baguette.get(2))
            .circuit(2)
            .itemOutputs(ItemList.Food_Sliced_Baguettes.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Buns.get(1))
            .circuit(1)
            .itemOutputs(ItemList.Food_Sliced_Bun.get(2))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Breads.get(1))
            .circuit(1)
            .itemOutputs(ItemList.Food_Sliced_Bread.get(2))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Baguettes.get(1))
            .circuit(1)
            .itemOutputs(ItemList.Food_Sliced_Baguette.get(2))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Bun.get(2), MaterialLibAPI.getStack(Materials.MeatCooked, Shapes.dust, 1))
            .itemOutputs(ItemList.Food_Burger_Meat.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Buns.get(1), MaterialLibAPI.getStack(Materials.MeatCooked, Shapes.dust, 1))
            .itemOutputs(ItemList.Food_Burger_Meat.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Bun.get(2), ItemList.Food_Chum.get(1))
            .itemOutputs(ItemList.Food_Burger_Chum.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Buns.get(1), ItemList.Food_Chum.get(1))
            .itemOutputs(ItemList.Food_Burger_Chum.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Bun.get(2), ItemList.Food_Sliced_Cheese.get(3))
            .itemOutputs(ItemList.Food_Burger_Cheese.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Sliced_Buns.get(1), ItemList.Food_Sliced_Cheese.get(3))
            .itemOutputs(ItemList.Food_Burger_Cheese.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Flat_Dough.get(1), MaterialLibAPI.getStack(Materials.MeatCooked, Shapes.dust, 1))
            .itemOutputs(ItemList.Food_Raw_Pizza_Meat.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Food_Flat_Dough.get(1), ItemList.Food_Sliced_Cheese.get(3))
            .itemOutputs(ItemList.Food_Raw_Pizza_Cheese.get(1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        // SC craft

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/mv_superconductor_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorMVBase, TEBlockShapes.wireGt01, 3),
                MaterialLibAPI.getStack(Materials.StainlessSteel, TEBlockShapes.pipeTiny, 2),
                ItemList.Electric_Pump_MV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorMV, TEBlockShapes.wireGt01, 3))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 2_000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/hv_superconductor_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorHVBase, TEBlockShapes.wireGt01, 6),
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.pipeTiny, 4),
                ItemList.Electric_Pump_HV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorHV, TEBlockShapes.wireGt01, 6))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 4_000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/ev_superconductor_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorEVBase, TEBlockShapes.wireGt01, 9),
                MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.pipeTiny, 6),
                ItemList.Electric_Pump_EV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorEV, TEBlockShapes.wireGt01, 9))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 6_000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/iv_superconductor_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorIVBase, TEBlockShapes.wireGt01, 12),
                MaterialLibAPI.getStack(Materials.NiobiumTitanium, TEBlockShapes.pipeTiny, 8),
                ItemList.Electric_Pump_IV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorIV, TEBlockShapes.wireGt01, 12))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 8_000))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/luv_superconductor_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorLuVBase, TEBlockShapes.wireGt01, 15),
                MaterialLibAPI.getStack(Materials.Enderium, TEBlockShapes.pipeTiny, 10),
                ItemList.Electric_Pump_LuV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorLuV, TEBlockShapes.wireGt01, 15))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 12_000))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/zpm_superconductor_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorZPMBase, TEBlockShapes.wireGt01, 18),
                MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.pipeTiny, 12),
                ItemList.Electric_Pump_ZPM.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorZPM, TEBlockShapes.wireGt01, 18))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 16_000))
            .duration(1 * MINUTES + 20 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uv_superconductor_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUVBase, TEBlockShapes.wireGt01, 21),
                MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.pipeTiny, 14),
                ItemList.Electric_Pump_UV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUV, TEBlockShapes.wireGt01, 21))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 20_000))
            .duration(1 * MINUTES + 20 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uhv_superconductor_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUHVBase, TEBlockShapes.wireGt01, 24),
                MaterialLibAPI.getStack(Materials.Bedrockium, TEBlockShapes.itemPipeTiny, 16),
                ItemList.Electric_Pump_UHV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUHV, TEBlockShapes.wireGt01, 24))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGt, 24000))
            .duration(2 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_UHV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/mv_superconductor_liquid_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorMVBase, TEBlockShapes.wireGt01, 3),
                MaterialLibAPI.getStack(Materials.StainlessSteel, TEBlockShapes.pipeTiny, 2),
                ItemList.Electric_Pump_MV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorMV, TEBlockShapes.wireGt01, 3))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidHelium, FluidShapes.fluidGt, 2_000))
            .duration(16 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/hv_superconductor_liquid_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorHVBase, TEBlockShapes.wireGt01, 6),
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.pipeTiny, 4),
                ItemList.Electric_Pump_HV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorHV, TEBlockShapes.wireGt01, 6))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidHelium, FluidShapes.fluidGt, 4_000))
            .duration(16 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/ev_superconductor_liquid_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorEVBase, TEBlockShapes.wireGt01, 9),
                MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.pipeTiny, 6),
                ItemList.Electric_Pump_EV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorEV, TEBlockShapes.wireGt01, 9))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidHelium, FluidShapes.fluidGt, 6000))
            .duration(16 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/iv_superconductor_liquid_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorIVBase, TEBlockShapes.wireGt01, 12),
                MaterialLibAPI.getStack(Materials.NiobiumTitanium, TEBlockShapes.pipeTiny, 8),
                ItemList.Electric_Pump_IV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorIV, TEBlockShapes.wireGt01, 12))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidHelium, FluidShapes.fluidGt, 8_000))
            .duration(32 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/luv_superconductor_liquid_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorLuVBase, TEBlockShapes.wireGt01, 15),
                MaterialLibAPI.getStack(Materials.Enderium, TEBlockShapes.pipeTiny, 10),
                ItemList.Electric_Pump_LuV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorLuV, TEBlockShapes.wireGt01, 15))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidHelium, FluidShapes.fluidGt, 12000))
            .duration(32 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/zpm_superconductor_liquid_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorZPMBase, TEBlockShapes.wireGt01, 18),
                MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.pipeTiny, 12),
                ItemList.Electric_Pump_ZPM.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorZPM, TEBlockShapes.wireGt01, 18))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidHelium, FluidShapes.fluidGt, 16000))
            .duration(1 * MINUTES + 4 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uv_superconductor_liquid_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUVBase, TEBlockShapes.wireGt01, 21),
                MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.pipeTiny, 14),
                ItemList.Electric_Pump_UV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUV, TEBlockShapes.wireGt01, 21))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidHelium, FluidShapes.fluidGt, 20000))
            .duration(1 * MINUTES + 4 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uhv_superconductor_liquid_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUHVBase, TEBlockShapes.wireGt01, 24),
                MaterialLibAPI.getStack(Materials.Bedrockium, TEBlockShapes.itemPipeTiny, 16),
                ItemList.Electric_Pump_UHV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUHV, TEBlockShapes.wireGt01, 24))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidHelium, FluidShapes.fluidGt, 24000))
            .duration(2 * MINUTES + 8 * SECONDS)
            .eut(TierEU.RECIPE_UHV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uev_superconductor_liquid_helium")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUEVBase, TEBlockShapes.wireGt01, 27),
                MaterialLibAPI.getStack(Materials.Infinity, TEBlockShapes.pipeTiny, 18),
                ItemList.Electric_Pump_UEV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUEV, TEBlockShapes.wireGt01, 27))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidHelium, FluidShapes.fluidGt, 28000))
            .duration(2 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_UEV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/mv_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorMVBase, TEBlockShapes.wireGt01, 3),
                MaterialLibAPI.getStack(Materials.StainlessSteel, TEBlockShapes.pipeTiny, 2),
                ItemList.Electric_Pump_MV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorMV, TEBlockShapes.wireGt01, 3))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 4))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/hv_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorHVBase, TEBlockShapes.wireGt01, 6),
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.pipeTiny, 4),
                ItemList.Electric_Pump_HV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorHV, TEBlockShapes.wireGt01, 6))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 8))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/ev_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorEVBase, TEBlockShapes.wireGt01, 9),
                MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.pipeTiny, 6),
                ItemList.Electric_Pump_EV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorEV, TEBlockShapes.wireGt01, 9))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 12))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/iv_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorIVBase, TEBlockShapes.wireGt01, 12),
                MaterialLibAPI.getStack(Materials.NiobiumTitanium, TEBlockShapes.pipeTiny, 8),
                ItemList.Electric_Pump_IV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorIV, TEBlockShapes.wireGt01, 12))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 1 * NUGGETS))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/luv_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorLuVBase, TEBlockShapes.wireGt01, 15),
                MaterialLibAPI.getStack(Materials.Enderium, TEBlockShapes.pipeTiny, 10),
                ItemList.Electric_Pump_LuV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorLuV, TEBlockShapes.wireGt01, 15))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 24))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/zpm_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorZPMBase, TEBlockShapes.wireGt01, 18),
                MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.pipeTiny, 12),
                ItemList.Electric_Pump_ZPM.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorZPM, TEBlockShapes.wireGt01, 18))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 2 * NUGGETS))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uv_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUVBase, TEBlockShapes.wireGt01, 21),
                MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.pipeTiny, 14),
                ItemList.Electric_Pump_UV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUV, TEBlockShapes.wireGt01, 21))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 40))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uhv_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUHVBase, TEBlockShapes.wireGt01, 24),
                MaterialLibAPI.getStack(Materials.Bedrockium, TEBlockShapes.itemPipeTiny, 16),
                ItemList.Electric_Pump_UHV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUHV, TEBlockShapes.wireGt01, 24))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 3 * NUGGETS))
            .duration(1 * MINUTES + 20 * SECONDS)
            .eut(TierEU.RECIPE_UHV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uev_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUEVBase, TEBlockShapes.wireGt01, 27),
                MaterialLibAPI.getStack(Materials.Infinity, TEBlockShapes.pipeTiny, 18),
                ItemList.Electric_Pump_UEV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUEV, TEBlockShapes.wireGt01, 27))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 56))
            .duration(1 * MINUTES + 20 * SECONDS)
            .eut(TierEU.RECIPE_UEV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uiv_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUIVBase, TEBlockShapes.wireGt01, 30),
                MaterialLibAPI.getStack(Materials.TranscendentMetal, TEBlockShapes.pipeTiny, 20),
                ItemList.Electric_Pump_UIV.get(1L))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUIV, TEBlockShapes.wireGt01, 30))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 68))
            .duration(1 * MINUTES + 20 * SECONDS)
            .eut(TierEU.RECIPE_UIV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/umv_superconductor_spacetime")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUMVBase, TEBlockShapes.wireGt01, 33),
                MaterialLibAPI.getStack(Materials.SpaceTime, TEBlockShapes.pipeTiny, 22),
                ItemList.Electric_Pump_UMV.get(1))
            .circuit(9)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SuperconductorUMV, TEBlockShapes.wireGt01, 33))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
            .duration(2 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_UMV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.IronMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Lead, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.ULV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.IronMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.LV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SteelMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.MV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SteelMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.EnergeticAlloy, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.HV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.NeodymiumMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.EV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.NeodymiumMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Iridium, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.IV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SamariumMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Ruridit, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.LuV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SamariumMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Europium, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.ZPM_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SamariumMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.ElectrumFlux, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.UV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SamariumMagnetic, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Tritanium, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.UHV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_UHV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TengamAttuned, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.CelestialTungsten, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.UEV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_UEV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TengamAttuned, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Rhugnor, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.UIV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_UIV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TengamAttuned, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Dragonblood, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.UMV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_UMV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.MagMatter, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Universium, Shapes.wireFine, 16))
            .circuit(1)
            .itemOutputs(ItemList.UXV_Coil.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Wood, Shapes.plate, 6))
            .circuit(2)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Wood, TEBlockShapes.pipeLarge, 2))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 10))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Wood, Shapes.plate, 3))
            .circuit(4)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Wood, TEBlockShapes.pipeMedium, 4))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 20))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Wood, Shapes.plate, 1))
            .circuit(12)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Wood, TEBlockShapes.pipeSmall, 6))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 60))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iridium, Shapes.plate, 4),
                getModItem(IndustrialCraft2.ID, "itemPartAlloy", 4, 0),
                MaterialLibAPI.getStack(Materials.Diamond, Shapes.gemExquisite, 1))
            .circuit(2)
            .itemOutputs(ItemList.Ingot_IridiumAlloy.get(1))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.frameGt, 1),
                ItemList.Electric_Motor_MV.get(1),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.rotor, 1),
                new ItemStack(Blocks.iron_bars, 6))
            .circuit(1)
            .itemOutputs(ItemList.Casing_Grate.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iridium, TEBlockShapes.frameGt, 1),
                ItemList.Electric_Motor_UV.get(1),
                MaterialLibAPI.getStack(Materials.Iridium, Shapes.rotor, 1),
                ItemList.Component_Filter.get(8),
                MaterialLibAPI.getStack(Materials.Iridium, Shapes.stickLong, 8))
            .itemOutputs(ItemList.Casing_Vent_T2.get(1))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1), new ItemStack(Items.coal, 1, 32767))
            .itemOutputs(new ItemStack(Blocks.torch, 4))
            .duration(2 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Gold, Shapes.plate, 2),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.spring, 1))
            .itemOutputs(new ItemStack(Blocks.light_weighted_pressure_plate, 1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 2),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.spring, 1))
            .itemOutputs(new ItemStack(Blocks.heavy_weighted_pressure_plate, 1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("plateAnyIron", 7))
            .circuit(7)
            .itemOutputs(new ItemStack(Items.cauldron, 1))
            .duration(35 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(Wildcard.AnyIron.input(OrePrefixes.stick, 1))
            .circuit(1)
            .itemOutputs(ItemList.FenceIron.get(1L))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("stickAnyIron", 3))
            .circuit(3)
            .itemOutputs(new ItemStack(Blocks.iron_bars, 4))
            .duration(15 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 3))
            .circuit(3)
            .itemOutputs(new ItemStack(Blocks.fence, 1))
            .duration(15 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 2),
                new OreDictItemStack("ringAnyIron", 2))
            .itemOutputs(new ItemStack(Blocks.tripwire_hook, 1))
            .duration(20 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 3), new ItemStack(Items.string, 3, 32767))
            .itemOutputs(new ItemStack(Items.bow, 1))
            .duration(20 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("plateAnyIron", 3), ItemList.Component_Minecart_Wheels_Iron.get(2))
            .itemOutputs(new ItemStack(Items.minecart, 1))
            .duration(5 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 3),
                ItemList.Component_Minecart_Wheels_Steel.get(2))
            .itemOutputs(new ItemStack(Items.minecart, 1))
            .duration(5 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iron, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Iron, Shapes.ring, 2))
            .itemOutputs(ItemList.Component_Minecart_Wheels_Iron.get(1))
            .duration(5 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.CastIron, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.CastIron, Shapes.ring, 2))
            .itemOutputs(ItemList.Component_Minecart_Wheels_Iron.get(1))
            .duration(4 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.ring, 2))
            .itemOutputs(ItemList.Component_Minecart_Wheels_Steel.get(1))
            .duration(3 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Items.minecart, 1), new ItemStack(Blocks.hopper, 1, 32767))
            .itemOutputs(new ItemStack(Items.hopper_minecart, 1))
            .duration(20 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Items.minecart, 1), new ItemStack(Blocks.tnt, 1, 32767))
            .itemOutputs(new ItemStack(Items.tnt_minecart, 1))
            .duration(20 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Items.minecart, 1), new OreDictItemStack("craftingChest", 1))
            .itemOutputs(new ItemStack(Items.chest_minecart, 1))
            .duration(20 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Items.minecart, 1), new ItemStack(Blocks.furnace, 1, 32767))
            .itemOutputs(new ItemStack(Items.furnace_minecart, 1))
            .duration(20 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.tripwire_hook, 1), new ItemStack(Blocks.chest, 1, 32767))
            .itemOutputs(new ItemStack(Blocks.trapped_chest, 1))
            .duration(10 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.stone, 1, 0))
            .circuit(4)
            .itemOutputs(new ItemStack(Blocks.stonebrick, 1, 0))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.sandstone, 1, 0))
            .circuit(23)
            .itemOutputs(new ItemStack(Blocks.sandstone, 1, 2))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.sandstone, 1, 1))
            .circuit(1)
            .itemOutputs(new ItemStack(Blocks.sandstone, 1, 0))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.sandstone, 1, 2))
            .circuit(1)
            .itemOutputs(new ItemStack(Blocks.sandstone, 1, 0))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/ulv_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.CastIron, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_ULV.get(1))
            .duration(1 * SECONDS + 5 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/lv_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_LV.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/mv_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_MV.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/hv_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_HV.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/ev_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_EV.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/iv_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_IV.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/luv_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.RhodiumPlatedPalladium, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_LuV.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/zpm_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.Iridium, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_ZPM.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uv_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.Osmium, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_UV.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uhv_casing")
            .itemInputs(MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 8))
            .circuit(8)
            .itemOutputs(ItemList.Casing_UHV.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Invar, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Invar, TEBlockShapes.frameGt, 1))
            .itemOutputs(ItemList.Casing_HeatProof.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.frameGt, 1))
            .circuit(1)
            .itemOutputs(ItemList.Casing_SolidSteel.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Aluminium, TEBlockShapes.frameGt, 1))
            .circuit(1)
            .itemOutputs(ItemList.Casing_FrostProof.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.frameGt, 1))
            .circuit(1)
            .itemOutputs(ItemList.Casing_RobustTungstenSteel.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.StainlessSteel, TEBlockShapes.frameGt, 1))
            .circuit(1)
            .itemOutputs(ItemList.Casing_CleanStainlessSteel.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plate, 4),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 2),
                MaterialLibAPI.getStack(Materials.StainlessSteel, TEBlockShapes.frameGt, 1))
            .circuit(2)
            .itemOutputs(ItemList.FormingCore.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.frameGt, 1))
            .circuit(1)
            .itemOutputs(ItemList.Casing_StableTitanium.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Osmiridium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Osmiridium, TEBlockShapes.frameGt, 1))
            .circuit(1)
            .itemOutputs(ItemList.Casing_MiningOsmiridium.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.frameGt, 1))
            .circuit(1)
            .itemOutputs(ItemList.Casing_MiningNeutronium.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.BlackPlutonium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.BlackPlutonium, TEBlockShapes.frameGt, 1))
            .circuit(1)
            .itemOutputs(ItemList.Casing_MiningBlackPlutonium.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Netherite, Shapes.plate, 1),
                MaterialLibAPI.getStack(Materials.HSSS, Shapes.plate, 4),
                ItemList.Casing_LuV.get(1))
            .itemOutputs(ItemList.Casing_Fusion.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.HSSG, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.WovenKevlar.get(4),
                MaterialLibAPI.getStack(Materials.Americium, Shapes.plate, 4),
                ItemList.Casing_Fusion.get(1))
            .itemOutputs(ItemList.Casing_Fusion2.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Magnalium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.BlueSteel, TEBlockShapes.frameGt, 1))
            .itemOutputs(ItemList.Casing_Turbine.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Copper, TEBlockShapes.cableGt01, 16),
                ItemList.DYE_ONLY_ITEMS[1].get(1),
                ItemList.DYE_ONLY_ITEMS[2].get(1),
                ItemList.DYE_ONLY_ITEMS[4].get(1))
            .itemOutputs(ItemList.Casing_Cable.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plate, 6),
                ItemList.Casing_Turbine.get(1))
            .itemOutputs(ItemList.Casing_Turbine1.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 6), ItemList.Casing_Turbine.get(1))
            .itemOutputs(ItemList.Casing_Turbine2.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plate, 6),
                ItemList.Casing_Turbine.get(1))
            .itemOutputs(ItemList.Casing_Turbine3.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Casing_SolidSteel.get(1))
            .circuit(6)
            .itemOutputs(ItemList.Casing_Chemically_Inert.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 216))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iridium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Iridium, TEBlockShapes.frameGt, 1))
            .itemOutputs(ItemList.Casing_Advanced_Iridium.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/ulv_hull")
            .itemInputs(MaterialLibAPI.getStack(Materials.Lead, TEBlockShapes.cableGt01, 2), ItemList.Casing_ULV.get(1))
            .itemOutputs(ItemList.Hull_ULV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(1 * SECONDS + 5 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/lv_hull")
            .itemInputs(MaterialLibAPI.getStack(Materials.Tin, TEBlockShapes.cableGt01, 2), ItemList.Casing_LV.get(1))
            .itemOutputs(ItemList.Hull_LV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/mv_hull")
            .itemInputs(new OreDictItemStack("cableGt01AnyCopper", 2), ItemList.Casing_MV.get(1))
            .itemOutputs(ItemList.Hull_MV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/hv_hull")
            .itemInputs(MaterialLibAPI.getStack(Materials.Gold, TEBlockShapes.cableGt01, 2), ItemList.Casing_HV.get(1))
            .itemOutputs(ItemList.Hull_HV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/ev_hull")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Aluminium, TEBlockShapes.cableGt01, 2),
                ItemList.Casing_EV.get(1))
            .itemOutputs(ItemList.Hull_EV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/iv_hull")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Tungsten, TEBlockShapes.cableGt01, 2),
                ItemList.Casing_IV.get(1))
            .itemOutputs(ItemList.Hull_IV.get(1))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/luv_hull")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.cableGt01, 2),
                ItemList.Casing_LuV.get(1))
            .itemOutputs(ItemList.Hull_LuV.get(1))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/zpm_hull")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.cableGt01, 2),
                ItemList.Casing_ZPM.get(1))
            .itemOutputs(ItemList.Hull_ZPM.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uv_hull")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt04, 2),
                ItemList.Casing_UV.get(1))
            .itemOutputs(ItemList.Hull_UV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("assembler/uhv_hull")
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SuperconductorUV, TEBlockShapes.wireGt04, 2),
                ItemList.Casing_UHV.get(1))
            .itemOutputs(ItemList.Hull_UHV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Tin, TEBlockShapes.cableGt01, 1),
                MaterialLibAPI.getStack(Materials.BatteryAlloy, Shapes.plate, 1))
            .itemOutputs(ItemList.Battery_Hull_LV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(4 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                new OreDictItemStack("cableGt01AnyCopper", 2),
                MaterialLibAPI.getStack(Materials.BatteryAlloy, Shapes.plate, 3))
            .itemOutputs(ItemList.Battery_Hull_MV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 3 * INGOTS))
            .duration(16 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Gold, TEBlockShapes.cableGt01, 4),
                MaterialLibAPI.getStack(Materials.BatteryAlloy, Shapes.plate, 9))
            .itemOutputs(ItemList.Battery_Hull_HV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 9 * INGOTS))
            .duration(1 * MINUTES + 4 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Items.string, 4, 32767), new ItemStack(Items.slime_ball, 1, 32767))
            .itemOutputs(new ItemStack(Items.lead, 2))
            .duration(2 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(GTModHandler.getIC2Item("batPack", 1L, 32767))
            .circuit(1)
            .itemOutputs(ItemList.IC2_ReBattery.get(6))
            .duration(40 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(GTModHandler.getIC2Item("carbonFiber", 2))
            .circuit(2)
            .itemOutputs(GTModHandler.getIC2Item("carbonMesh", 1))
            .duration(8 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("cobblestone", 8))
            .circuit(8)
            .itemOutputs(new ItemStack(Blocks.furnace, 1))
            .duration(20 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("plankWood", 8))
            .circuit(8)
            .itemOutputs(new ItemStack(Blocks.chest, 1))
            .duration(40 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("plateAnyIron", 5), new OreDictItemStack("craftingChest", 1))
            .itemOutputs(new ItemStack(Blocks.hopper))
            .duration(8 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.CobaltBrass, Shapes.gearGt, 1),
                MaterialLibAPI.getStack(Materials.Diamond, Shapes.dust, 1))
            .itemOutputs(ItemList.Component_Sawblade_Diamond.get(1))
            .duration(16 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Redstone, Shapes.dust, 1),
                MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1))
            .itemOutputs(new ItemStack(Blocks.redstone_torch, 1))
            .duration(1 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Sulfur, Shapes.dust, 1))
            .itemOutputs(new ItemStack(Blocks.torch, 2))
            .duration(2 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.TricalciumPhosphate, Shapes.dust, 1))
            .itemOutputs(new ItemStack(Blocks.torch, 6))
            .duration(2 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1), ItemList.IC2_Resin.get(1))
            .itemOutputs(new ItemStack(Blocks.torch, 6))
            .duration(2 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plateDense, 8),
                MaterialLibAPI.getStack(Materials.Netherite, Shapes.stickLong, 4))
            .itemOutputs(ItemList.neutroniumHeatCapacitor.get(1))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.PrismaticNaquadah, TEBlockShapes.frameGt, 1),
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plate, 12),
                MaterialLibAPI.getStack(Materials.PrismaticNaquadah, Shapes.screw, 4))
            .itemOutputs(ItemList.RadiantNaquadahAlloyCasing.get(4))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 9 * INGOTS))
            .duration(10 * TICKS)
            .eut(TierEU.RECIPE_UV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 1),
                ItemList.NC_SensorKit.get(1),
                ItemList.Emitter_EV.get(1),
                getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1, 28))
            .circuit(2)
            .itemOutputs(ItemList.Cover_Metrics_Transmitter.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SolderingAlloy, FluidShapes.fluidMolten, INGOTS))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        ItemStack[] plates = new ItemStack[] { MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 1),
            MaterialLibAPI.getStack(Materials.CastIron, Shapes.plate, 1),
            MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 1) };

        for (ItemStack tPlate : plates) {
            GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(Blocks.lever, 1, 32767), tPlate)
                .circuit(1)
                .itemOutputs(ItemList.Cover_Controller.get(1))
                .fluidInputs(SubstituteFluidStack.soldering(1 * HALF_INGOTS))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(Blocks.redstone_torch, 1, 32767), tPlate)
                .circuit(1)
                .itemOutputs(ItemList.Cover_ActivityDetector.get(1))
                .fluidInputs(SubstituteFluidStack.soldering(1 * HALF_INGOTS))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(Blocks.heavy_weighted_pressure_plate, 1, 32767), tPlate)
                .circuit(1)
                .itemOutputs(ItemList.Cover_FluidDetector.get(1))
                .fluidInputs(SubstituteFluidStack.soldering(1 * HALF_INGOTS))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(Blocks.light_weighted_pressure_plate, 1, 32767), tPlate)
                .circuit(1)
                .itemOutputs(ItemList.Cover_ItemDetector.get(1))
                .fluidInputs(SubstituteFluidStack.soldering(1 * HALF_INGOTS))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(GTModHandler.getIC2Item("ecMeter", 1), tPlate)
                .circuit(1)
                .itemOutputs(ItemList.Cover_EnergyDetector.get(1))
                .fluidInputs(SubstituteFluidStack.soldering(1 * HALF_INGOTS))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);
        }

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TranscendentMetal, TEBlockShapes.pipeHuge, 1),
                MaterialLibAPI.getStack(Materials.SuperconductorUIVBase, Shapes.foil, 64),
                MaterialLibAPI.getStack(Materials.Netherite, Shapes.plate, 32),
                ItemList.Electric_Pump_UIV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PhononMedium, FluidShapes.fluidGt, 100))
            .itemOutputs(ItemList.Thermal_Superconductor.get(1))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_UIV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Thermal_Superconductor.get(2),
                ItemList.Naquarite_Universal_Insulator_Foil.get(16),
                MaterialLibAPI.getStack(Materials.SuperconductorUIVBase, Shapes.plate, 8),
                MaterialLibAPI.getStack(Materials.SixPhasedCopper, Shapes.rotor, 3),
                ItemList.Field_Generator_UEV.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PhononMedium, FluidShapes.fluidGt, 500))
            .itemOutputs(ItemList.Relativistic_Heat_Capacitor.get(1))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_UIV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_UV.get(1),
                MaterialLibAPI.getStack(Materials.Americium, Shapes.stick, 2),
                ItemList.Field_Generator_UV.get(2),
                MaterialLibAPI.getStack(Materials.SuperconductorUHV, TEBlockShapes.wireGt12, 2),
                Circuits.UV.get(2))
            .itemOutputs(ItemList.Generator_Plasma_UV.get(1))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_UHV.get(1),
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 4),
                MaterialLibAPI.getStack(Materials.Bedrockium, TEBlockShapes.wireGt16, 4))
            .itemOutputs(ItemRegistry.energyDistributor[9])
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_UIV.get(1),
                MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plate, 4),
                MaterialLibAPI.getStack(Materials.NetherStar, TEBlockShapes.wireGt16, 4))
            .itemOutputs(ItemRegistry.energyDistributor[11])
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_UMV.get(1),
                MaterialLibAPI.getStack(Materials.SpaceTime, Shapes.plate, 4),
                MaterialLibAPI.getStack(Materials.Quantium, TEBlockShapes.wireGt16, 4))
            .itemOutputs(ItemRegistry.energyDistributor[12])
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(AppliedEnergistics2.ID, "tile.BlockInterface", 8, 0),
                getModItem(AppliedEnergistics2.ID, "tile.BlockMolecularAssembler", 8, 0),
                ItemList.Emitter_IV.get(4L),
                ItemList.Casing_RobustTungstenSteel.get(1L))
            .itemOutputs(ItemList.LargeMolecularAssembler.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 9 * INGOTS))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.GlassQuarkContainment.get(16L),
                MaterialLibAPI.getStack(Materials.Flerovium, Shapes.stickLong, 64),
                ItemList.Field_Generator_UMV.get(1L))
            .itemOutputs(ItemList.NaniteShieldingGlass.get(4L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Universium, FluidShapes.fluidMolten, 16))
            .duration(16 * SECONDS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.MagneticAnchorCasing.get(1L),
                ItemRefer.Field_Restriction_Coil_T4.get(1),
                ItemList.NaquadriaSupersolid.get(16L),
                MaterialLibAPI.getStack(Materials.PrismaticNaquadah, Shapes.plateSuperdense, 2))
            .itemOutputs(ItemList.FieldEnergyAbsorberCasing.get(2L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTSC, FluidShapes.fluidGt, 16_000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.SpaceTime, TEBlockShapes.frameGt, 1),
                GTUtility.copyAmount(8, ItemRegistry.energyDistributor[12]),
                new ItemStack(lscLapotronicEnergyUnit, 1, 5),
                MaterialLibAPI.getStack(Materials.MagMatter, Shapes.plate, 6),
                Circuits.UXV.get(1))
            .itemOutputs(ItemList.LoadbearingDistributionCasing.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.CosmicNeutronium, FluidShapes.fluidPlasma, 1 * STACKS))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.glass, 3),
                MaterialLibAPI.getStack(Materials.Silver, Shapes.plateDouble, 3),
                MaterialLibAPI.getStack(Materials.Bronze, TEBlockShapes.pipeSmall, 1),
                ItemList.Hull_Bronze_Bricks.get(1L))
            .itemOutputs(ItemList.Machine_Bronze_Boiler_Solar.get(1L))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        MaterialData.addFromInputs(
            ItemList.Machine_Bronze_Boiler_Solar.get(1L),
            new ItemStack(Blocks.glass, 1),
            new ItemStack(Blocks.glass, 1),
            new ItemStack(Blocks.glass, 1),
            MaterialLibAPI.getStack(Materials.Silver, Shapes.plateDouble, 1),
            MaterialLibAPI.getStack(Materials.Silver, Shapes.plateDouble, 1),
            MaterialLibAPI.getStack(Materials.Silver, Shapes.plateDouble, 1),
            MaterialLibAPI.getStack(Materials.Bronze, TEBlockShapes.pipeSmall, 1),
            ItemList.Hull_Bronze_Bricks.get(1L));

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.ReinforcedGlass.get(3L),
                MaterialLibAPI.getStack(Materials.Silver, Shapes.plateTriple, 1),
                MaterialLibAPI.getStack(Materials.CastIron, Shapes.plate, 2),
                MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.pipeSmall, 1),
                ItemList.Machine_Bronze_Boiler_Solar.get(1L))
            .itemOutputs(ItemList.Machine_HP_Solar.get(1L))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.itemCasing, 10),
                MaterialLibAPI.getStack(Materials.Iron, Shapes.stick, 2),
                new ItemStack(Blocks.chest, 1),
                new OreDictItemStack("dyeRed", 4),
                new OreDictItemStack("dyeOrange", 1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 4 * INGOTS))
            .itemOutputs(ItemList.ToolBox.get(1L))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        MaterialData.addFromInputs(
            ItemList.Machine_HP_Solar.get(1L),
            ItemList.ReinforcedGlass.get(1L),
            ItemList.ReinforcedGlass.get(1L),
            ItemList.ReinforcedGlass.get(1L),
            MaterialLibAPI.getStack(Materials.Silver, Shapes.plateTriple, 1),
            MaterialLibAPI.getStack(Materials.CastIron, Shapes.plate, 1),
            MaterialLibAPI.getStack(Materials.CastIron, Shapes.plate, 1),
            MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.pipeSmall, 1),
            ItemList.Machine_Bronze_Boiler_Solar.get(1L));
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Platinum, Shapes.plate, 2),
                ItemList.Casing_Chemically_Inert.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 144))
            .itemOutputs(ItemList.Casing_Strengthened_Inanimate.get(1L))
            .circuit(1)
            .eut(TierEU.RECIPE_LV / 2)
            .duration(50 * TICKS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iridium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Osmium, Shapes.plate, 2),
                ItemList.Casing_Chemically_Inert.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Naquadah, FluidShapes.fluidMolten, 9))
            .itemOutputs(ItemList.Casing_Precise_Stationary.get(1L))
            .circuit(1)
            .eut(TierEU.RECIPE_LV / 2)
            .duration(50 * TICKS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Naquadah, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.Netherite, Shapes.plate, 2),
                ItemList.Casing_Chemically_Inert.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 144))
            .itemOutputs(ItemList.Casing_Ultimately_Static.get(1L))
            .circuit(1)
            .eut(TierEU.RECIPE_LV / 2)
            .duration(50 * TICKS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.FluidRegulator_EV.get(2L),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 4),
                ItemRegistry.acidGens[2],
                Circuits.IV.get(2))
            .itemOutputs(ItemList.Machine_Multi_Large_Neutralization_Engine.get(1L))
            .eut(TierEU.RECIPE_LV / 2)
            .duration(50 * TICKS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                Circuits.IV.get(4),
                ItemList.Casing_IV.get(1L),
                ItemList.Sensor_EV.get(2L),
                ItemList.Casing_Strengthened_Inanimate.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SolderingAlloy, FluidShapes.fluidMolten, 8 * INGOTS))
            .itemOutputs(ItemList.Hatch_ToxicResidueSensor.get(1L))
            .eut(TierEU.RECIPE_LV / 2)
            .duration(50 * TICKS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                Circuits.IV.get(4),
                ItemList.Casing_ZPM.get(1L),
                ItemList.Sensor_LuV.get(2L),
                ItemList.Casing_Secure_Rhodium_Palladium.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SolderingAlloy, FluidShapes.fluidMolten, 8 * INGOTS))
            .itemOutputs(ItemList.Hatch_LayerSignal.get(1L))
            .eut(TierEU.RECIPE_LV / 2)
            .duration(50 * TICKS)
            .addTo(assemblerRecipes);

        // Naquadah Reinforced Distillation Casing

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Casing_CleanStainlessSteel.get(4),
                MaterialLibAPI.getStack(Materials.Naquadah, Shapes.stick, 4),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.itemCasing, 4),
                new Object[] { Circuits.IV.getIngredient(), 1 })
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SolderingAlloy, FluidShapes.fluidMolten, 16 * INGOTS))
            .itemOutputs(ItemList.CasingNaquadahReinforcedDistillation.get(4))
            .duration(2 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Diamond, Shapes.plate, 2))
            .itemOutputs(new ItemStack(Items.diamond_sword))
            .circuit(17)
            .duration(4 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Gold, Shapes.plate, 2))
            .itemOutputs(new ItemStack(Items.golden_sword))
            .circuit(17)
            .duration(4 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1),
                MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 2))
            .itemOutputs(new ItemStack(Items.iron_sword))
            .circuit(17)
            .duration(4 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Wood, Shapes.stick, 1), new OreDictItemStack("plankWood", 2))
            .itemOutputs(new ItemStack(Items.wooden_sword))
            .circuit(17)
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LV / 4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Cover_Screen.get(1),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.screw, 2),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 1),
                ItemList.Sensor_EV.get(2),
                ItemList.Emitter_EV.get(2))
            .itemOutputs(ItemList.Item_Redstone_Sniffer.get(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);
    }

    /**
     * Adds recipes for input buses from ULV to UHV
     */
    public void loadInputBusesRecipes() {
        // ULV input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), getModItem(NewHorizonsCoreMod.ID, "BabyChest", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_ULV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), getModItem(NewHorizonsCoreMod.ID, "BabyChest", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_ULV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), getModItem(NewHorizonsCoreMod.ID, "BabyChest", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_ULV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * EIGHTH_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), getModItem(NewHorizonsCoreMod.ID, "BabyChest", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_ULV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 4))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);
        }

        // LV input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), new ItemStack(Blocks.chest))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 5 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), new ItemStack(Blocks.chest))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), new ItemStack(Blocks.chest))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_LV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), new ItemStack(Blocks.chest))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 9))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }

        // MV input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 3))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_MV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 3))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_MV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 3))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_MV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * EIGHTH_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);
        }

        // HV input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 0))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_HV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 3 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 0))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_HV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 0))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_HV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * QUARTER_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }

        // EV input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_EV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 4))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_EV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_EV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 4))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_EV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);
        }

        // IV input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_IV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_IV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_IV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_IV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);
        }

        // LuV input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LuV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 2))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LuV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 2))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(assemblerRecipes);
        }

        // ZPM input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ZPM.get(1), getModItem(IronChests.ID, "BlockIronChest", 2, 5))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_ZPM.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(assemblerRecipes);
        }

        // UV input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_UV.get(1), getModItem(IronChests.ID, "BlockIronChest", 2, 6))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_UV)
                .addTo(assemblerRecipes);
        }

        // UHV input bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_UHV.get(1), getModItem(AvaritiaAddons.ID, "CompressedChest", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_Bus_MAX.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(assemblerRecipes);
        }
    }

    /**
     * Adds recipes for output buses from ULV to UHV
     */
    public void loadOutputBusesRecipes() {

        /*
         * those early exits prevents further hatches recipes from being registered, but it's probably fine, as that
         * means we aren't in full pack
         */

        if (!NewHorizonsCoreMod.isModLoaded()) {
            return;
        }

        // ULV output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), getModItem(NewHorizonsCoreMod.ID, "BabyChest", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_ULV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), getModItem(NewHorizonsCoreMod.ID, "BabyChest", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_ULV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), getModItem(NewHorizonsCoreMod.ID, "BabyChest", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_ULV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * EIGHTH_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), getModItem(NewHorizonsCoreMod.ID, "BabyChest", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_ULV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 4))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);
        }

        // LV output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), new ItemStack(Blocks.chest))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 5 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), new ItemStack(Blocks.chest))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), new ItemStack(Blocks.chest))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_LV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), new ItemStack(Blocks.chest))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 9))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }

        if (!IronChests.isModLoaded()) {
            return;
        }

        // MV output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 3))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_MV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 3))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_MV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 3))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_MV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * EIGHTH_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);
        }

        // HV output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 0))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_HV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 3 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 0))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_HV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 0))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_HV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * QUARTER_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }

        // EV output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_EV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 4))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_EV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_EV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 4))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_EV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);
        }

        // IV output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_IV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_IV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_IV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_IV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);
        }

        // LuV output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LuV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 2))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LuV.get(1), getModItem(IronChests.ID, "BlockIronChest", 1, 2))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(assemblerRecipes);
        }

        // ZPM output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ZPM.get(1), getModItem(IronChests.ID, "BlockIronChest", 2, 5))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_ZPM.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(assemblerRecipes);
        }

        // UV output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_UV.get(1), getModItem(IronChests.ID, "BlockIronChest", 2, 6))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_UV)
                .addTo(assemblerRecipes);
        }

        if (!AvaritiaAddons.isModLoaded()) {
            return;
        }

        // UHV output bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_UHV.get(1), getModItem(AvaritiaAddons.ID, "CompressedChest", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_Bus_MAX.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(assemblerRecipes);
        }

        if (!ExtraUtilities.isModLoaded()) {
            return;
        }

        // Void bus
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hatch_Output_Bus_LV.get(1), getModItem(ExtraUtilities.ID, "trashcan", 1L, 0))
                .itemOutputs(ItemList.Hatch_Void_Bus.get(1))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }

        // Spikes
        {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Diamond, BlockShapes.block, 1),
                    MaterialLibAPI.getStack(Materials.Diamond, Shapes.plate, 3),
                    MaterialLibAPI.getStack(Materials.Diamond, Shapes.screw, 2),
                    new ItemStack(Items.diamond_sword, 1))
                .circuit(1)
                .itemOutputs(getModItem(ExtraUtilities.ID, "spike_base_diamond", 2L, 0))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Gold, BlockShapes.block, 1),
                    MaterialLibAPI.getStack(Materials.Gold, Shapes.plate, 3),
                    MaterialLibAPI.getStack(Materials.Gold, Shapes.screw, 2),
                    new ItemStack(Items.golden_sword, 1))
                .circuit(1)
                .itemOutputs(getModItem(ExtraUtilities.ID, "spike_base_gold", 2L, 0))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Iron, BlockShapes.block, 1),
                    MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 3),
                    MaterialLibAPI.getStack(Materials.Iron, Shapes.screw, 2),
                    new ItemStack(Items.iron_sword, 1))
                .circuit(1)
                .itemOutputs(getModItem(ExtraUtilities.ID, "spike_base", 2L, 0))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new OreDictItemStack("logWood", 1),
                    MaterialLibAPI.getStack(Materials.Wood, Shapes.plate, 3),
                    MaterialLibAPI.getStack(Materials.Wood, Shapes.screw, 2),
                    new ItemStack(Items.wooden_sword, 1))
                .circuit(1)
                .itemOutputs(getModItem(ExtraUtilities.ID, "spike_base_wood", 2L, 0))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }
    }

    /**
     * Adds recipes for input hatches from ULV to UHV
     */
    public void loadInputHatchesRecipes() {
        // ULV input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), GTUtility.getEmptyCell(1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_ULV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), GTUtility.getEmptyCell(1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_ULV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), GTUtility.getEmptyCell(1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_ULV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * EIGHTH_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), GTUtility.getEmptyCell(1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_ULV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 4))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);
        }

        /*
         * those early exits prevents further hatches recipes from being registered, but it's probably fine, as that
         * means we aren't in full pack
         */

        if (!BuildCraftFactory.isModLoaded()) {
            return;
        }

        // LV input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), getModItem(BuildCraftFactory.ID, "tankBlock", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 5 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), getModItem(BuildCraftFactory.ID, "tankBlock", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), getModItem(BuildCraftFactory.ID, "tankBlock", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_LV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), getModItem(BuildCraftFactory.ID, "tankBlock", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 9))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }

        if (!IronTanks.isModLoaded()) {
            return;
        }

        // MV input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronTanks.ID, "copperTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_MV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronTanks.ID, "copperTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_MV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronTanks.ID, "copperTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_MV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * EIGHTH_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);
        }

        // HV input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronTanks.ID, "ironTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_HV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 3 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronTanks.ID, "ironTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_HV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronTanks.ID, "ironTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_HV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * QUARTER_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }

        // EV input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_EV.get(1), getModItem(IronTanks.ID, "silverTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_EV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_EV.get(1), getModItem(IronTanks.ID, "silverTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_EV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);
        }

        // IV input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_IV.get(1), getModItem(IronTanks.ID, "goldTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_IV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_IV.get(1), getModItem(IronTanks.ID, "goldTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_IV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);
        }

        // LuV input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LuV.get(1), getModItem(IronTanks.ID, "diamondTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LuV.get(1), getModItem(IronTanks.ID, "diamondTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(assemblerRecipes);
        }

        // ZPM input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ZPM.get(1), getModItem(IronTanks.ID, "obsidianTank", 1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_ZPM.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(assemblerRecipes);
        }

        // UV input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_UV.get(1), ItemList.Super_Tank_LV.get(1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_UV)
                .addTo(assemblerRecipes);
        }

        // UHV input hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_UHV.get(1), ItemList.Super_Tank_MV.get(1))
                .circuit(1)
                .itemOutputs(ItemList.Hatch_Input_UHV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(assemblerRecipes);
        }
    }

    /**
     * Adds recipes for output hatches from ULV to UHV
     */
    public void loadOutputHatchesRecipes() {
        // ULV output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), GTUtility.getEmptyCell(1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_ULV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), GTUtility.getEmptyCell(1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_ULV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), GTUtility.getEmptyCell(1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_ULV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * EIGHTH_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ULV.get(1), GTUtility.getEmptyCell(1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_ULV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 4))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);
        }

        /*
         * those early exits prevents further hatches recipes from being registered, but it's probably fine, as that
         * means we aren't in full pack
         */

        if (!BuildCraftFactory.isModLoaded()) {
            return;
        }

        // LV output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), getModItem(BuildCraftFactory.ID, "tankBlock", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Glue, FluidShapes.fluidGt, 5 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), getModItem(BuildCraftFactory.ID, "tankBlock", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), getModItem(BuildCraftFactory.ID, "tankBlock", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_LV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LV.get(1), getModItem(BuildCraftFactory.ID, "tankBlock", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_LV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 9))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }

        if (!IronTanks.isModLoaded()) {
            return;
        }

        // MV output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronTanks.ID, "copperTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_MV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronTanks.ID, "copperTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_MV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_MV.get(1), getModItem(IronTanks.ID, "copperTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_MV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * EIGHTH_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);
        }

        // HV output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronTanks.ID, "ironTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_HV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 3 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronTanks.ID, "ironTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_HV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_HV.get(1), getModItem(IronTanks.ID, "ironTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_HV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * QUARTER_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }

        // EV output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_EV.get(1), getModItem(IronTanks.ID, "silverTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_EV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_EV.get(1), getModItem(IronTanks.ID, "silverTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_EV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(assemblerRecipes);
        }

        // IV output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_IV.get(1), getModItem(IronTanks.ID, "goldTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_IV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_IV.get(1), getModItem(IronTanks.ID, "goldTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_IV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 1 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(assemblerRecipes);
        }

        // LuV output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LuV.get(1), getModItem(IronTanks.ID, "diamondTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_LuV.get(1), getModItem(IronTanks.ID, "diamondTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 2 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(assemblerRecipes);
        }

        // ZPM output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_ZPM.get(1), getModItem(IronTanks.ID, "obsidianTank", 1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_ZPM.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(assemblerRecipes);
        }

        // UV output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_UV.get(1), ItemList.Super_Tank_LV.get(1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_UV)
                .addTo(assemblerRecipes);
        }

        // UHV output hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hull_UHV.get(1), ItemList.Super_Tank_MV.get(1))
                .circuit(2)
                .itemOutputs(ItemList.Hatch_Output_UHV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(assemblerRecipes);
        }

        if (!ExtraUtilities.isModLoaded()) {
            return;
        }

        // Void hatch
        {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hatch_Output_LV.get(1), getModItem(ExtraUtilities.ID, "trashcan", 1L, 1))
                .itemOutputs(ItemList.Hatch_Void.get(1))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }
    }

    // Pipe Casings
    {
        // Fluid Pipe
        {
            // Bronze
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_bronze")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Bronze, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Bronze, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Bronze, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_Bronze.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Steel
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_steel")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_Steel.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Titanium
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_titanium")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_Titanium.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // TungstenSteel
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_tungstensteel")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_TungstenSteel.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // PTFE
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_ptfe")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Polytetrafluoroethylene, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Polytetrafluoroethylene, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Polytetrafluoroethylene, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_Polytetrafluoroethylene.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // PBI
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_pbi")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Polybenzimidazole, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Polybenzimidazole, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Polybenzimidazole, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_Polybenzimidazole.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Niobium-Titanium
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_niobium_titanium")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.NiobiumTitanium, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.NiobiumTitanium, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.NiobiumTitanium, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_NiobiumTitanium.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Mysterious Crystal
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_mysterious_crystal")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.MysteriousCrystal, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.MysteriousCrystal, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.MysteriousCrystal, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_MysteriousCrystal.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Neutronium
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_neutronium")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_Neutronium.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Infinity
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_infinity")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Infinity, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Infinity, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Infinity, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_Infinity.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Transcendent Metal
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_transcendent_metal")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.TranscendentMetal, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.TranscendentMetal, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_TranscendentMetal.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // SpaceTime
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_spacetime")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.SpaceTime, TEBlockShapes.pipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.SpaceTime, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.SpaceTime, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Pipe_SpaceTime.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }
        // Item Pipe
        {
            // Tin
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_tin")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Tin, TEBlockShapes.itemPipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Tin, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Tin, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Item_Pipe_Tin.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Brass
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_brass")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Brass, TEBlockShapes.itemPipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Brass, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Brass, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Item_Pipe_Brass.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Electrum
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_electrum")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Electrum, TEBlockShapes.itemPipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Electrum, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Electrum, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Item_Pipe_Electrum.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Platinum
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_platinum")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Platinum, TEBlockShapes.itemPipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Platinum, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Platinum, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Item_Pipe_Platinum.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Osmium
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_osmium")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Osmium, TEBlockShapes.itemPipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Osmium, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Item_Pipe_Osmium.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // Quantium
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_quantium")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Quantium, TEBlockShapes.itemPipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.Quantium, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.Quantium, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Item_Pipe_Quantium.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // FluxedElectrum
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_fluxed_electrum")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.ElectrumFlux, TEBlockShapes.itemPipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.ElectrumFlux, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.ElectrumFlux, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Item_Pipe_Fluxed_Electrum.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
            // BlackPlutonium
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assembler/pipe_casing_black_plutonium")
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.BlackPlutonium, TEBlockShapes.itemPipeMedium, 4),
                    MaterialLibAPI.getStack(Materials.BlackPlutonium, Shapes.plate, 4),
                    MaterialLibAPI.getStack(Materials.BlackPlutonium, TEBlockShapes.frameGt, 1))
                .circuit(12)
                .itemOutputs(ItemList.Casing_Item_Pipe_Black_Plutonium.get(1))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }
    }

    /**
     * BEC block assembler recipes.
     */
    private void withBEC() {
        // Conduit
        GTValues.RA.stdBuilder()
            .itemInputs(CustomItemList.LASERpipe.get(1), ItemList.Naquarite_Universal_Insulator_Foil.get(4))
            .itemOutputs(CustomItemList.Pipe_BEC.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ChromaticGlass, FluidShapes.fluidMolten, INGOTS))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_UEV)
            .addTo(assemblerRecipes);

        // Conduit Casing
        GTValues.RA.stdBuilder()
            .itemInputs(CustomItemList.Pipe_BEC.get(1), ItemList.Casing_UV.get(1))
            .itemOutputs(CustomItemList.Pipe_BEC_Block.get(1))
            .duration(1 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(assemblerRecipes);
    }

    /**
     * Load all Railcraft recipes for GT Machines
     */
    private void withRailcraft() {
        if (!Railcraft.isModLoaded()) return;

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.stone_slab, 1, 0), ItemList.RC_Rebar.get(1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Tie_Stone.get(1))
            .duration(6 * SECONDS + 8 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.stone_slab, 1, 7), ItemList.RC_Rebar.get(1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Tie_Stone.get(1))
            .duration(6 * SECONDS + 8 * TICKS)
            .eut(TierEU.RECIPE_ULV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.stick, 3),
                MaterialLibAPI.getStack(Materials.Electrum, Shapes.stick, 3))
            .circuit(8)
            .itemOutputs(ItemList.RC_Rail_HS.get(16))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Blaze, FluidShapes.fluidMolten, 216))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.stick, 3),
                MaterialLibAPI.getStack(Materials.Electrum, Shapes.stick, 3))
            .circuit(9)
            .itemOutputs(ItemList.RC_Rail_HS.get(8))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ConductiveIron, FluidShapes.fluidMolten, 3 * INGOTS))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.stick, 3),
                MaterialLibAPI.getStack(Materials.Electrum, Shapes.stick, 3))
            .circuit(9)
            .itemOutputs(ItemList.RC_Rail_HS.get(32))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.VibrantAlloy, FluidShapes.fluidMolten, 216))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, Shapes.stick, 3),
                MaterialLibAPI.getStack(Materials.Electrum, Shapes.stick, 3))
            .circuit(9)
            .itemOutputs(ItemList.RC_Rail_HS.get(64))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.CrystallineAlloy, FluidShapes.fluidMolten, 216))
            .duration(5 * SECONDS)
            .eut(48)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Rail_Standard.get(3), MaterialLibAPI.getStack(Materials.Electrum, Shapes.stick, 3))
            .circuit(8)
            .itemOutputs(ItemList.RC_Rail_Adv.get(8))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Redstone, FluidShapes.fluidMolten, 216))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Rail_Standard.get(3), MaterialLibAPI.getStack(Materials.Electrum, Shapes.stick, 3))
            .circuit(8)
            .itemOutputs(ItemList.RC_Rail_Adv.get(16))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.RedAlloy, FluidShapes.fluidMolten, 216))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Rail_Standard.get(3), MaterialLibAPI.getStack(Materials.Electrum, Shapes.stick, 3))
            .circuit(8)
            .itemOutputs(ItemList.RC_Rail_Adv.get(32))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ConductiveIron, FluidShapes.fluidMolten, 216))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Rail_Standard.get(3), MaterialLibAPI.getStack(Materials.Electrum, Shapes.stick, 3))
            .circuit(8)
            .itemOutputs(ItemList.RC_Rail_Adv.get(64))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.VibrantAlloy, FluidShapes.fluidMolten, 216))
            .duration(5 * SECONDS)
            .eut(48)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.RC_Rail_Standard.get(1),
                MaterialLibAPI.getStack(Materials.Copper, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Rail_Electric.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.RC_Rail_Standard.get(1),
                MaterialLibAPI.getStack(Materials.AnnealedCopper, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Rail_Electric.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.RC_Rail_Standard.get(1),
                MaterialLibAPI.getStack(Materials.Gold, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Rail_Electric.get(2))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.RC_Rail_Standard.get(1),
                MaterialLibAPI.getStack(Materials.Electrum, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Rail_Electric.get(4))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.RC_Rail_Standard.get(1),
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Rail_Electric.get(8))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.RC_Rail_Standard.get(1),
                MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Rail_Electric.get(16))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(48)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.RC_Rail_Standard.get(1),
                MaterialLibAPI.getStack(Materials.HSSG, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Rail_Electric.get(32))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.RC_Rail_Standard.get(1),
                MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_Rail_Electric.get(64))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(96)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Tie_Wood.get(1), MaterialLibAPI.getStack(Materials.Iron, Shapes.stick, 1))
            .circuit(10)
            .itemOutputs(ItemList.RC_Rail_Wooden.get(8))
            .duration(6 * SECONDS + 13 * TICKS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Tie_Wood.get(1), MaterialLibAPI.getStack(Materials.CastIron, Shapes.stick, 1))
            .circuit(11)
            .itemOutputs(ItemList.RC_Rail_Wooden.get(8))
            .duration(6 * SECONDS + 13 * TICKS)
            .eut(4)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Tie_Wood.get(1), MaterialLibAPI.getStack(Materials.Steel, Shapes.stick, 1))
            .circuit(11)
            .itemOutputs(ItemList.RC_Rail_Wooden.get(16))
            .duration(6 * SECONDS + 13 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Tie_Wood.get(1), MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.stick, 1))
            .circuit(11)
            .itemOutputs(ItemList.RC_Rail_Wooden.get(32))
            .duration(6 * SECONDS + 13 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Tie_Wood.get(1), MaterialLibAPI.getStack(Materials.Titanium, Shapes.stick, 1))
            .circuit(11)
            .itemOutputs(ItemList.RC_Rail_Wooden.get(64))
            .duration(6 * SECONDS + 13 * TICKS)
            .eut(48)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Tie_Wood.get(32))
            .circuit(20)
            .itemOutputs(ItemList.RC_Bed_Wood.get(24))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Tie_Wood.get(64))
            .circuit(24)
            .itemOutputs(ItemList.RC_Bed_Wood.get(48))
            .duration(10 * SECONDS)
            .eut(48)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Tie_Stone.get(32))
            .circuit(20)
            .itemOutputs(ItemList.RC_Bed_Stone.get(24))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Tie_Stone.get(64))
            .circuit(24)
            .itemOutputs(ItemList.RC_Bed_Stone.get(48))
            .duration(10 * SECONDS)
            .eut(48)
            .addTo(assemblerRecipes);

        ItemStack tRailWood = getModItem(Railcraft.ID, "track", 64, 736);
        if (tRailWood != null) {
            NBTTagCompound tTagWood = new NBTTagCompound();
            tTagWood.setString("track", "railcraft:track.slow");
            tRailWood.stackTagCompound = tTagWood;

            ItemStack tRailWoodB = getModItem(Railcraft.ID, "track.slow", 16);
            NBTTagCompound tTagWoodB = new NBTTagCompound();
            tTagWoodB.setString("track", "railcraft:track.slow.boost");
            tRailWoodB.stackTagCompound = tTagWoodB;

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.RC_Bed_Wood.get(1), ItemList.RC_Rail_Wooden.get(6))
                .circuit(21)
                .itemOutputs(tRailWood)
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.RedAlloy, Shapes.plate, 1))
                .circuit(22)
                .itemOutputs(tRailWoodB)
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }
        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.rail, 1, 0),
                ItemList.RC_Rail_Adv.get(2),
                MaterialLibAPI.getStack(Materials.RedAlloy, Shapes.plate, 1))
            .circuit(22)
            .itemOutputs(new ItemStack(Blocks.golden_rail, 16, 0))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Bed_Wood.get(1), ItemList.RC_Rail_Standard.get(6))
            .circuit(21)
            .itemOutputs(new ItemStack(Blocks.rail, 64, 0))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        ItemStack tRailRe = getModItem(Railcraft.ID, "track", 64);
        NBTTagCompound tTagRe = new NBTTagCompound();
        tTagRe.setString("track", "railcraft:track.reinforced");
        tRailRe.stackTagCompound = tTagRe;

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Bed_Stone.get(1), ItemList.RC_Rail_Reinforced.get(6))
            .circuit(21)
            .itemOutputs(tRailRe)
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        ItemStack tRailReB = getModItem(Railcraft.ID, "track.reinforced", 16);
        NBTTagCompound tTagReB = new NBTTagCompound();
        tTagReB.setString("track", "railcraft:track.reinforced.boost");
        tRailReB.stackTagCompound = tTagReB;

        GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.copyAmount(2, tRailRe), MaterialLibAPI.getStack(Materials.RedAlloy, Shapes.plate, 1))
            .circuit(22)
            .itemOutputs(tRailReB)
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        ItemStack tRailEl = getModItem(Railcraft.ID, "track", 64);
        NBTTagCompound tTagEl = new NBTTagCompound();
        tTagEl.setString("track", "railcraft:track.electric");
        tRailEl.stackTagCompound = tTagEl;

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.RC_Bed_Stone.get(1), ItemList.RC_Rail_Electric.get(6))
            .circuit(21)
            .itemOutputs(tRailEl)
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        ItemStack tRailHs = getModItem(Railcraft.ID, "track", 64, 816);
        if (tRailHs != null) {
            NBTTagCompound tTagHs = new NBTTagCompound();
            tTagHs.setString("track", "railcraft:track.speed");
            tRailHs.stackTagCompound = tTagHs;

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.RC_Bed_Stone.get(1), ItemList.RC_Rail_HS.get(6))
                .circuit(21)
                .itemOutputs(tRailHs)
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);
        }
        ItemStack tRailHsB = getModItem(Railcraft.ID, "track.speed", 16);
        NBTTagCompound tTagHsB = new NBTTagCompound();
        tTagHsB.setString("track", "railcraft:track.speed.boost");
        tRailHsB.stackTagCompound = tTagHsB;

        GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.copyAmount(2, tRailHs), MaterialLibAPI.getStack(Materials.RedAlloy, Shapes.plate, 1))
            .circuit(22)
            .itemOutputs(tRailHsB)
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        // --- Wooden Switch Track ---
        ItemStack tRailSS = getModItem(Railcraft.ID, "track.slow", 1, 19986);
        if (tRailSS != null) {
            NBTTagCompound tTagSS = new NBTTagCompound();
            tTagSS.setString("track", "railcraft:track.slow.switch");
            tRailSS.stackTagCompound = tTagSS;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Iron, Shapes.springSmall, 4))
                .circuit(1)
                .itemOutputs(tRailSS)
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.springSmall, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailSS))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailSS))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailSS))
                .duration(5 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailSS))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailSS))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailSS))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);
        }
        // --- Wooden Wye Track ---
        ItemStack tRailSW = getModItem(Railcraft.ID, "track.slow", 1);
        if (tRailSW != null) {
            NBTTagCompound tTagSW = new NBTTagCompound();
            tTagSW.setString("track", "railcraft:track.slow.wye");
            tRailSW.stackTagCompound = tTagSW;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Iron, Shapes.gearGtSmall, 4))
                .circuit(1)
                .itemOutputs(tRailSW)
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.gearGtSmall, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailSW))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailSW))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailSW))
                .duration(5 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailSW))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailSW))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailSW))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);
        }
        // --- Wooden Junction Tack ---
        ItemStack tRailSJ = getModItem(Railcraft.ID, "track.slow", 1);
        if (tRailSJ != null) {
            NBTTagCompound tTagSJ = new NBTTagCompound();
            tTagSJ.setString("track", "railcraft:track.slow.junction");
            tRailSJ.stackTagCompound = tTagSJ;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Iron, Shapes.screw, 4))
                .circuit(1)
                .itemOutputs(tRailSJ)
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_ULV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.screw, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailSJ))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailSJ))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailSJ))
                .duration(5 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailSJ))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailSJ))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailWood),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailSJ))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);
        }
        // --- Switch Tack ---
        ItemStack tRailNS = getModItem(Railcraft.ID, "track", 1, 4767);
        if (tRailNS != null) {
            NBTTagCompound tTagNS = new NBTTagCompound();
            tTagNS.setString("track", "railcraft:track.switch");
            tRailNS.stackTagCompound = tTagNS;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.springSmall, 4))
                .circuit(1)
                .itemOutputs(tRailNS)
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.springSmall, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailNS))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailNS))
                .duration(10 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailNS))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailNS))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailNS))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailNS))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);

        }
        // --- Wye Tack ---
        ItemStack tRailNW = getModItem(Railcraft.ID, "track", 1, 2144);
        if (tRailNW != null) {
            NBTTagCompound tTagNW = new NBTTagCompound();
            tTagNW.setString("track", "railcraft:track.wye");
            tRailNW.stackTagCompound = tTagNW;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.gearGtSmall, 4))
                .circuit(1)
                .itemOutputs(tRailNW)
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.gearGtSmall, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailNW))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailNW))
                .duration(10 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailNW))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailNW))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailNW))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailNW))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- Junction Tack ---
        ItemStack tRailNJ = getModItem(Railcraft.ID, "track", 1);
        if (tRailNJ != null) {
            NBTTagCompound tTagNJ = new NBTTagCompound();
            tTagNJ.setString("track", "railcraft:track.junction");
            tRailNJ.stackTagCompound = tTagNJ;

            GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(Blocks.rail, 2, 0), MaterialLibAPI.getStack(Materials.Steel, Shapes.screw, 4))
                .circuit(1)
                .itemOutputs(tRailNJ)
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.screw, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailNJ))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailNJ))
                .duration(10 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailNJ))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailNJ))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailNJ))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Blocks.rail, 2, 0),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailNJ))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- Reinforced Switch Track ---
        ItemStack tRailRS = getModItem(Railcraft.ID, "track.reinforced", 1);
        if (tRailRS != null) {
            NBTTagCompound tTagRS = new NBTTagCompound();
            tTagRS.setString("track", "railcraft:track.reinforced.switch");
            tRailRS.stackTagCompound = tTagRS;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.springSmall, 4))
                .circuit(1)
                .itemOutputs(tRailRS)
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.springSmall, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailRS))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailRS))
                .duration(15 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailRS))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailRS))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailRS))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailRS))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- Reinforced Wye Track ---
        ItemStack tRailRW = getModItem(Railcraft.ID, "track.reinforced", 1);
        if (tRailRW != null) {
            NBTTagCompound tTagRW = new NBTTagCompound();
            tTagRW.setString("track", "railcraft:track.reinforced.wye");
            tRailRW.stackTagCompound = tTagRW;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.gearGtSmall, 4))
                .circuit(1)
                .itemOutputs(tRailRW)
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.gearGtSmall, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailRW))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailRW))
                .duration(15 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailRW))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailRW))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailRW))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailRW))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- Reinforced Junction Track ---
        ItemStack tRailRJ = getModItem(Railcraft.ID, "track.reinforced", 1, 764);
        if (tRailRJ != null) {
            NBTTagCompound tTagRJ = new NBTTagCompound();
            tTagRJ.setString("track", "railcraft:track.reinforced.junction");
            tRailRJ.stackTagCompound = tTagRJ;

            GTValues.RA.stdBuilder()
                .itemInputs(GTUtility.copyAmount(2, tRailRe), MaterialLibAPI.getStack(Materials.Steel, Shapes.screw, 4))
                .circuit(1)
                .itemOutputs(tRailRJ)
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.screw, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailRJ))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailRJ))
                .duration(15 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailRJ))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailRJ))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailRJ))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailRe),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.screw, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailRJ))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- H.S. Switch Track ---
        ItemStack tRailSSw = getModItem(Railcraft.ID, "track.speed", 1, 7916);
        if (tRailSSw != null) {
            NBTTagCompound tTagRSSw = new NBTTagCompound();
            tTagRSSw.setString("track", "railcraft:track.speed.switch");
            tRailSSw.stackTagCompound = tTagRSSw;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.springSmall, 4))
                .circuit(1)
                .itemOutputs(tRailSSw)
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.springSmall, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailSSw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailSSw))
                .duration(20 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailSSw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailSSw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailSSw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.springSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailSSw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- H.S. Wye Track ---
        ItemStack tRailSWy = getModItem(Railcraft.ID, "track.speed", 1);
        if (tRailSWy != null) {
            NBTTagCompound tTagRSWy = new NBTTagCompound();
            tTagRSWy.setString("track", "railcraft:track.speed.wye");
            tRailSWy.stackTagCompound = tTagRSWy;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.gearGtSmall, 4))
                .circuit(1)
                .itemOutputs(tRailSWy)
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.gearGtSmall, 2))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(2, tRailSWy))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailSWy))
                .duration(20 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailSWy))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailSWy))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailSWy))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.gearGtSmall, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailSWy))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- H.S. Transition Track ---
        ItemStack tRailSTt = getModItem(Railcraft.ID, "track.speed", 1, 26865);
        if (tRailSTt != null) {
            NBTTagCompound tTagRSTt = new NBTTagCompound();
            tTagRSTt.setString("track", "railcraft:track.speed.transition");
            tRailSTt.stackTagCompound = tTagRSTt;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    ItemList.RC_Bed_Stone.get(1),
                    MaterialLibAPI.getStack(Materials.RedAlloy, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(4, tRailSTt))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    ItemList.RC_Bed_Stone.get(1),
                    MaterialLibAPI.getStack(Materials.ConductiveIron, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(8, tRailSTt))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    ItemList.RC_Bed_Stone.get(1),
                    MaterialLibAPI.getStack(Materials.VibrantAlloy, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(16, tRailSTt))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    ItemList.RC_Bed_Stone.get(1),
                    MaterialLibAPI.getStack(Materials.CrystallineAlloy, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(32, tRailSTt))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailHs),
                    ItemList.RC_Bed_Stone.get(1),
                    MaterialLibAPI.getStack(Materials.MelodicAlloy, Shapes.plate, 1))
                .circuit(1)
                .itemOutputs(GTUtility.copyAmount(64, tRailSTt))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- Electric Switch Track ---
        ItemStack tRailES = getModItem(Railcraft.ID, "track.electric", 1, 10488);
        if (tRailES != null) {
            NBTTagCompound tTagES = new NBTTagCompound();
            tTagES.setString("track", "railcraft:track.electric.switch");
            tRailES.stackTagCompound = tTagES;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Copper, Shapes.springSmall, 4))
                .circuit(17)
                .itemOutputs(tRailES)
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Gold, Shapes.springSmall, 2))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(2, tRailES))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Electrum, Shapes.springSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(4, tRailES))
                .duration(20 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.springSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(8, tRailES))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Platinum, Shapes.springSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(16, tRailES))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, Shapes.springSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(32, tRailES))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Naquadah, Shapes.springSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(64, tRailES))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- Electric Wye Track ---
        ItemStack tRailEw = getModItem(Railcraft.ID, "track.electric", 1);
        if (tRailEw != null) {
            NBTTagCompound tTagEw = new NBTTagCompound();
            tTagEw.setString("track", "railcraft:track.electric.wye");
            tRailEw.stackTagCompound = tTagEw;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Copper, Shapes.gearGtSmall, 4))
                .circuit(17)
                .itemOutputs(tRailEw)
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Gold, Shapes.gearGtSmall, 2))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(2, tRailEw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Electrum, Shapes.gearGtSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(4, tRailEw))
                .duration(20 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.gearGtSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(8, tRailEw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Platinum, Shapes.gearGtSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(16, tRailEw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, Shapes.gearGtSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(32, tRailEw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Naquadah, Shapes.gearGtSmall, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(64, tRailEw))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // --- Electric Junction Track ---
        ItemStack tRailEJ = getModItem(Railcraft.ID, "track.electric", 1);
        if (tRailEJ != null) {
            NBTTagCompound tTagREJ = new NBTTagCompound();
            tTagREJ.setString("track", "railcraft:track.electric.junction");
            tRailEJ.stackTagCompound = tTagREJ;

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Copper, Shapes.screw, 4))
                .circuit(17)
                .itemOutputs(tRailEJ)
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(GTUtility.copyAmount(2, tRailEl), MaterialLibAPI.getStack(Materials.Gold, Shapes.screw, 2))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(2, tRailEJ))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Electrum, Shapes.screw, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(4, tRailEJ))
                .duration(20 * SECONDS)
                .eut(48)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Titanium, Shapes.screw, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(8, tRailEJ))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Platinum, Shapes.screw, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(16, tRailEJ))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, Shapes.screw, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(32, tRailEJ))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV / 2)
                .addTo(assemblerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTUtility.copyAmount(2, tRailEl),
                    MaterialLibAPI.getStack(Materials.Naquadah, Shapes.screw, 1))
                .circuit(17)
                .itemOutputs(GTUtility.copyAmount(64, tRailEJ))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_HV)
                .addTo(assemblerRecipes);
        }
        // Shunting Wire

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Copper, TEBlockShapes.wireGt01, 1),
                MaterialLibAPI.getStack(Materials.Lead, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_ShuntingWire.get(1))
            .fluidInputs(SubstituteFluidStack.soldering(1 * NUGGETS / 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.AnnealedCopper, TEBlockShapes.wireGt01, 1),
                MaterialLibAPI.getStack(Materials.Lead, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_ShuntingWire.get(1))
            .fluidInputs(SubstituteFluidStack.soldering(1 * NUGGETS / 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Gold, TEBlockShapes.wireGt01, 1),
                MaterialLibAPI.getStack(Materials.Lead, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_ShuntingWire.get(4))
            .fluidInputs(SubstituteFluidStack.soldering(1 * NUGGETS / 2))
            .duration(10 * SECONDS)
            .eut(24)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Electrum, TEBlockShapes.wireGt01, 1),
                MaterialLibAPI.getStack(Materials.Gold, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_ShuntingWire.get(8))
            .fluidInputs(SubstituteFluidStack.soldering(1 * NUGGETS / 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.wireGt01, 1),
                MaterialLibAPI.getStack(Materials.Electrum, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_ShuntingWire.get(16))
            .fluidInputs(SubstituteFluidStack.soldering(1 * NUGGETS / 2))
            .duration(10 * SECONDS)
            .eut(48)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Platinum, TEBlockShapes.wireGt01, 1),
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_ShuntingWire.get(32))
            .fluidInputs(SubstituteFluidStack.soldering(1 * NUGGETS / 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.wireGt01, 1),
                MaterialLibAPI.getStack(Materials.Platinum, TEBlockShapes.wireGt01, 1))
            .circuit(1)
            .itemOutputs(ItemList.RC_ShuntingWire.get(64))
            .fluidInputs(SubstituteFluidStack.soldering(1 * NUGGETS / 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        // chunkloader upgrade OC

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Circuit_Board_Plastic_Advanced.get(1),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.itemCasing, 2),
                getModItem(Railcraft.ID, "machine.alpha", 1L, 0),
                getModItem(OpenComputers.ID, "item", 1L, 26))
            .circuit(1)
            .itemOutputs(getModItem(OpenComputers.ID, "item", 1L, 62))
            .fluidInputs(SubstituteFluidStack.soldering(1 * HALF_INGOTS))
            .duration(12 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.piston, 1, 0),
                ItemList.FR_Casing_Sturdy.get(1),
                MaterialLibAPI.getStack(Materials.Lapis, Shapes.plate, 1))
            .circuit(1)
            .itemOutputs(getModItem(NewHorizonsCoreMod.ID, "EngineCore", 1L, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SeedOil, FluidShapes.fluidGt, 250))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.piston, 1, 0),
                ItemList.FR_Casing_Sturdy.get(1),
                MaterialLibAPI.getStack(Materials.Lapis, Shapes.plate, 1))
            .circuit(1)
            .itemOutputs(getModItem(NewHorizonsCoreMod.ID, "EngineCore", 1L, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 125))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(ExtraUtilities.ID, "trashcan", 1L, 0),
                MaterialLibAPI.getStack(Materials.Obsidian, Shapes.plate, 4))
            .circuit(1)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 11))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(NewHorizonsCoreMod.ID, "EngineCore", 1),
                MaterialLibAPI.getStack(Materials.Copper, Shapes.plate, 10))
            .circuit(10)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 7))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(NewHorizonsCoreMod.ID, "EngineCore", 1),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 10))
            .circuit(10)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 8))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(NewHorizonsCoreMod.ID, "EngineCore", 1),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 10))
            .circuit(10)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 9))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Gold, Shapes.plateDouble, 2),
                MaterialLibAPI.getStack(Materials.Diamond, Shapes.plate, 4),
                MaterialLibAPI.getStack(Materials.EnderPearl, Shapes.gem, 1),
                getModItem(IndustrialCraft2.ID, "itemDensePlates", 2, 7))
            .circuit(1)
            .itemOutputs(getModItem(Railcraft.ID, "machine.alpha", 1, 0))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        // RC Tank Gauges, Valves and Walls
        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 0))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Iron, Shapes.plate, 2), new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 2L, 1))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Bronze, TEBlockShapes.pipeLarge, 2),
                new ItemStack(Blocks.iron_bars, 2, 0))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 2))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 13))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Steel, Shapes.plate, 2), new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 2L, 14))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Steel, TEBlockShapes.pipeLarge, 2),
                getModItem(NewHorizonsCoreMod.ID, "SteelBars", 2))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 15))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 0))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plate, 2),
                new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 2L, 1))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Polyethylene, TEBlockShapes.pipeLarge, 2),
                getModItem(NewHorizonsCoreMod.ID, "AluminiumBars", 2))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 2))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 3))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plate, 2),
                new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 2L, 4))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.StainlessSteel, TEBlockShapes.pipeLarge, 2),
                getModItem(NewHorizonsCoreMod.ID, "StainlessSteelBars", 2))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 5))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 6))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.plate, 2),
                new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 2L, 7))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Titanium, TEBlockShapes.pipeLarge, 2),
                getModItem(NewHorizonsCoreMod.ID, "TitaniumBars", 2))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 8))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 9))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plate, 2),
                new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 2L, 10))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TungstenSteel, TEBlockShapes.pipeLarge, 2),
                getModItem(NewHorizonsCoreMod.ID, "TungstenSteelBars", 2))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 11))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Palladium, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 12))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Palladium, Shapes.plate, 2),
                new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 2L, 13))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.NiobiumTitanium, TEBlockShapes.pipeLarge, 2),
                getModItem(NewHorizonsCoreMod.ID, "ChromeBars", 2))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.zeta", 1L, 14))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Iridium, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.eta", 1L, 0))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_IV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iridium, Shapes.plate, 2),
                new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.eta", 2L, 1))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_IV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Enderium, TEBlockShapes.pipeLarge, 2),
                getModItem(NewHorizonsCoreMod.ID, "IridiumBars", 2))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.eta", 1L, 2))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_IV / 2)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Osmium, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.eta", 1L, 3))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Osmium, Shapes.plate, 2),
                new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.eta", 2L, 4))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.pipeLarge, 2),
                getModItem(NewHorizonsCoreMod.ID, "OsmiumBars", 2))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.eta", 1L, 5))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 2))
            .circuit(20)
            .itemOutputs(getModItem(Railcraft.ID, "machine.eta", 1L, 6))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 2),
                new OreDictItemStack("paneGlass", 2))
            .circuit(21)
            .itemOutputs(getModItem(Railcraft.ID, "machine.eta", 2L, 7))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.pipeLarge, 2),
                getModItem(NewHorizonsCoreMod.ID, "NeutroniumBars", 2))
            .circuit(22)
            .itemOutputs(getModItem(Railcraft.ID, "machine.eta", 1L, 8))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(assemblerRecipes);

        // Steam Boilers

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Iron, Shapes.itemCasing, 6))
            .circuit(6)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 3))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Steel, Shapes.itemCasing, 6))
            .circuit(6)
            .itemOutputs(getModItem(Railcraft.ID, "machine.beta", 1L, 4))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(assemblerRecipes);
    }

    public void withBartWorks() {

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.RhodiumPlatedPalladium, Shapes.plate, 6),
                MaterialLibAPI.getStack(Materials.RhodiumPlatedPalladium, TEBlockShapes.frameGt, 1))
            .itemOutputs(ItemList.Casing_Secure_Rhodium_Palladium.get(1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(assemblerRecipes);

    }

    public void withGalacticraftMars() {
        if (!GalacticraftMars.isModLoaded()) {
            return;
        }

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(GalacticraftCore.ID, "item.basicItem", 1, 10),
                getModItem(GalacticraftCore.ID, "item.basicItem", 1, 8),
                getModItem(GalacticraftCore.ID, "item.basicItem", 1, 9))
            .circuit(1)
            .itemOutputs(ItemList.Ingot_Heavy1.get(1))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.StainlessSteel, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(GalacticraftCore.ID, "item.heavyPlating", 1),
                MaterialLibAPI.getStack(Materials.MeteoricIron, Shapes.plate, 2))
            .circuit(1)
            .itemOutputs(ItemList.Ingot_Heavy2.get(1))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.TungstenSteel, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                getModItem(GalacticraftMars.ID, "item.null", 1L, 3),
                MaterialLibAPI.getStack(Materials.Desh, Shapes.plate, 4))
            .circuit(1)
            .itemOutputs(ItemList.Ingot_Heavy3.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Platinum, FluidShapes.fluidMolten, 1 * HALF_INGOTS))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(assemblerRecipes);
    }

    public void withGTNHLanthAndGTPP() {

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Electric_Pump_EV.get(4),
                ItemList.Field_Generator_EV.get(4),
                MaterialLibAPI.getStack(Materials.Inconel690, Shapes.plate, 4),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.screw, 16),
                MaterialLibAPI.getStack(Materials.BorosilicateGlass, Shapes.ring, 16),
                MaterialLibAPI.getStack(Materials.Aluminium, TEBlockShapes.cableGt01, 2),
                MaterialLibAPI.getStack(Materials.Polytetrafluoroethylene, TEBlockShapes.pipeTiny, 4),
                Circuits.EV.get(4),
                ItemList.Shape_Extruder_Rod.get(16))
            .itemOutputs(ItemList.Spinneret.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SolderingAlloy, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(2 * MINUTES)
            .eut(TierEU.RECIPE_EV)
            .addTo(assemblerRecipes);
    }

    public void withIC2NuclearControl() {
        if (!IC2NuclearControl.isModLoaded()) { // Card recycling recipes
            return;
        }

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "ItemVanillaMachineCard", 1L, 0))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "ItemInventoryScannerCard", 1L, 0))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "ItemEnergySensorLocationCard", 1L, 0))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "RFSensorCard", 1L, 0))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "ItemMultipleSensorLocationCard", 1L, 0))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        // counter

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "ItemMultipleSensorLocationCard", 1L, 1))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        // liquid

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "ItemMultipleSensorLocationCard", 1L, 2))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        // generator

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "ItemLiquidArrayLocationCard", 1L, 0))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        // 2-6 liquid

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "ItemEnergyArrayLocationCard", 1L, 0))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        // 2-6 energy

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "ItemSensorLocationCard", 1L, 0))
            .circuit(1)
            .itemOutputs(Circuits.MV.get(2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        // non-fluid nuke

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "Item55ReactorCard", 1L, 0))
            .circuit(1)
            .itemOutputs(Circuits.MV.get(2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(getModItem(IC2NuclearControl.ID, "CardAppeng", 1L, 0))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 2))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.NC_SensorCard.get(1))
            .circuit(1)
            .itemOutputs(GTModHandler.getIC2Item("electronicCircuit", 3))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(assemblerRecipes);

        // From ProcessingStone - stone (NULL) to comparator
        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("stone", 3), new ItemStack(Blocks.redstone_torch, 2))
            .itemOutputs(new ItemStack(Items.comparator, 1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Redstone, FluidShapes.fluidMolten, 1 * INGOTS))
            .duration(5 * SECONDS)
            .eut(48)
            .addTo(assemblerRecipes);

        // From ProcessingStone - NetherBrick to nether brick fence
        GTValues.RA.stdBuilder()
            .itemInputs(new OreDictItemStack("stoneNetherBrick", 1))
            .circuit(1)
            .itemOutputs(new ItemStack(Blocks.nether_brick_fence, 1))
            .duration(5 * SECONDS)
            .eut(4)
            .addTo(assemblerRecipes);
    }

    /**
     * ULV - UV wireless energy hatches
     * {@link tectech.loader.recipe.ResearchStationAssemblyLine#addWirelessEnergyRecipes()} for UHV+
     */
    private void loadWirelessEnergyRecipes() {
        ItemStack[] hatchBase = { ItemList.Hatch_Energy_ULV.get(1), ItemList.Hatch_Energy_LV.get(1),
            ItemList.Hatch_Energy_MV.get(1), ItemList.Hatch_Energy_HV.get(1), ItemList.Hatch_Energy_EV.get(1),
            ItemList.Hatch_Energy_IV.get(1), ItemList.Hatch_Energy_LuV.get(1), ItemList.Hatch_Energy_ZPM.get(1),
            ItemList.Hatch_Energy_UV.get(1) };
        ItemStack[] hatch4A = { CustomItemList.eM_energyMulti4_EV.get(1), CustomItemList.eM_energyMulti4_IV.get(1),
            CustomItemList.eM_energyMulti4_LuV.get(1), CustomItemList.eM_energyMulti4_ZPM.get(1),
            CustomItemList.eM_energyMulti4_UV.get(1) };
        ItemStack[] hatch16A = { CustomItemList.eM_energyMulti16_EV.get(1), CustomItemList.eM_energyMulti16_IV.get(1),
            CustomItemList.eM_energyMulti16_LuV.get(1), CustomItemList.eM_energyMulti16_ZPM.get(1),
            CustomItemList.eM_energyMulti16_UV.get(1) };
        ItemStack[] hatch64A = { CustomItemList.eM_energyMulti64_EV.get(1), CustomItemList.eM_energyMulti64_IV.get(1),
            CustomItemList.eM_energyMulti64_LuV.get(1), CustomItemList.eM_energyMulti64_ZPM.get(1),
            CustomItemList.eM_energyMulti64_UV.get(1) };

        ItemStack[] wirelessHatchBase = { ItemList.Wireless_Hatch_Energy_ULV.get(1),
            ItemList.Wireless_Hatch_Energy_LV.get(1), ItemList.Wireless_Hatch_Energy_MV.get(1),
            ItemList.Wireless_Hatch_Energy_HV.get(1), ItemList.Wireless_Hatch_Energy_EV.get(1),
            ItemList.Wireless_Hatch_Energy_IV.get(1), ItemList.Wireless_Hatch_Energy_LuV.get(1),
            ItemList.Wireless_Hatch_Energy_ZPM.get(1), ItemList.Wireless_Hatch_Energy_UV.get(1) };

        ItemStack[] wirelessHatch4A = { CustomItemList.eM_energyWirelessMulti4_EV.get(1),
            CustomItemList.eM_energyWirelessMulti4_IV.get(1), CustomItemList.eM_energyWirelessMulti4_LuV.get(1),
            CustomItemList.eM_energyWirelessMulti4_ZPM.get(1), CustomItemList.eM_energyWirelessMulti4_UV.get(1) };

        ItemStack[] wirelessHatch16A = { CustomItemList.eM_energyWirelessMulti16_EV.get(1),
            CustomItemList.eM_energyWirelessMulti16_IV.get(1), CustomItemList.eM_energyWirelessMulti16_LuV.get(1),
            CustomItemList.eM_energyWirelessMulti16_ZPM.get(1), CustomItemList.eM_energyWirelessMulti16_UV.get(1) };

        ItemStack[] wirelessHatch64A = { CustomItemList.eM_energyWirelessMulti64_EV.get(1),
            CustomItemList.eM_energyWirelessMulti64_IV.get(1), CustomItemList.eM_energyWirelessMulti64_LuV.get(1),
            CustomItemList.eM_energyWirelessMulti64_ZPM.get(1), CustomItemList.eM_energyWirelessMulti64_UV.get(1) };

        ItemStack[] circuits = { Circuits.LV.get(4), Circuits.MV.get(4), Circuits.HV.get(4), Circuits.EV.get(4),
            Circuits.IV.get(4), Circuits.LuV.get(4), Circuits.ZPM.get(4), Circuits.UV.get(4), Circuits.UHV.get(4) };

        // ------------------------ Wireless EU hatches ------------------------
        if (!Variants.checkIfActive(WirelessPower)) {
            for (int i = 0; i < wirelessHatchBase.length; i++) {
                GTValues.RA.stdBuilder()
                    .itemInputs(
                        hatchBase[i],
                        new ItemStack(compactFusionCoil, 1),
                        MaterialLibAPI.getStack(Materials.SpaceTime, TEBlockShapes.wireGt01, 2),
                        MaterialLibAPI.getStack(Materials.Infinity, Shapes.plateDense, 1),
                        circuits[i],
                        ItemList.EnergisedTesseract.get(1))
                    .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTEC, FluidShapes.fluidGt, 500))
                    .circuit(3)
                    .itemOutputs(wirelessHatchBase[i])
                    .duration(30 * SECONDS)
                    .eut(TierEU.RECIPE_UIV)
                    .addTo(assemblerRecipes);

            }

            // ------------------------ 4A Wireless EU hatches ------------------------
            for (int i = 0; i < wirelessHatch4A.length; i++) {
                GTValues.RA.stdBuilder()
                    .itemInputs(
                        hatch4A[i],
                        new ItemStack(compactFusionCoil, 1, 1),
                        MaterialLibAPI.getStack(Materials.SpaceTime, TEBlockShapes.wireGt01, 4),
                        MaterialLibAPI.getStack(Materials.Shirabon, Shapes.plateTriple, 4),
                        MaterialLibAPI.getStack(Materials.Flerovium, Shapes.plateDense, 4),
                        circuits[i + 4],
                        ItemList.EnergisedTesseract.get(1))
                    .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTEC, FluidShapes.fluidGt, 2000))
                    .circuit(3)
                    .itemOutputs(wirelessHatch4A[i])
                    .duration(30 * SECONDS)
                    .eut(TierEU.RECIPE_UIV)
                    .addTo(assemblerRecipes);
            }

            // ------------------------ 16A Wireless EU hatches ------------------------
            for (int i = 0; i < wirelessHatch16A.length; i++) {

                GTValues.RA.stdBuilder()
                    .itemInputs(
                        hatch16A[i],
                        new ItemStack(compactFusionCoil, 1, 2),
                        MaterialLibAPI.getStack(Materials.SpaceTime, TEBlockShapes.wireGt01, 16),
                        MaterialLibAPI.getStack(Materials.Shirabon, Shapes.plateTriple, 16),
                        MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plateDense, 4),
                        circuits[i + 4],
                        ItemList.EnergisedTesseract.get(1))
                    .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTEC, FluidShapes.fluidGt, 8000))
                    .circuit(3)
                    .itemOutputs(wirelessHatch16A[i])
                    .duration(30 * SECONDS)
                    .eut(TierEU.RECIPE_UIV)
                    .addTo(assemblerRecipes);
            }

            // ------------------------ 64A Wireless EU hatches ------------------------
            for (int i = 0; i < wirelessHatch64A.length; i++) {
                GTValues.RA.stdBuilder()
                    .itemInputs(
                        hatch64A[i],
                        new ItemStack(compactFusionCoil, 1, 3),
                        MaterialLibAPI.getStack(Materials.SpaceTime, TEBlockShapes.wireGt01, 64),
                        MaterialLibAPI.getStack(Materials.Shirabon, Shapes.plateTriple, 64),
                        MaterialLibAPI.getStack(Materials.MetastableOganesson, Shapes.plateDense, 4),
                        circuits[i + 4],
                        ItemList.EnergisedTesseract.get(1))
                    .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTEC, FluidShapes.fluidGt, 32000))
                    .circuit(3)
                    .itemOutputs(wirelessHatch64A[i])
                    .duration(30 * SECONDS)
                    .eut(TierEU.RECIPE_UIV)
                    .addTo(assemblerRecipes);
            }

        }
    }
}
