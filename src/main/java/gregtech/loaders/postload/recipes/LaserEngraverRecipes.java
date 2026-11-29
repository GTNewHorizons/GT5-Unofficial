package gregtech.loaders.postload.recipes;

import static gregtech.api.enums.Mods.AppliedEnergistics2;
import static gregtech.api.enums.Mods.BuildCraftSilicon;
import static gregtech.api.enums.Mods.NewHorizonsCoreMod;
import static gregtech.api.recipe.RecipeMaps.assemblerRecipes;
import static gregtech.api.recipe.RecipeMaps.laserEngraverRecipes;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.TICKS;
import static gregtech.api.util.GTRecipeConstants.WaferEngravingRecipes;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.BlockShapes;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.objects.OreDictItemStack;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipeBuilder;

public class LaserEngraverRecipes implements Runnable {

    @Override
    public void run() {

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DTCC, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTCC, FluidShapes.fluidLiquid, 1_000))
            .requiresCleanRoom()
            .duration(41 * MINUTES + 40 * SECONDS)
            .eut((int) TierEU.RECIPE_ZPM)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DTPC, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTPC, FluidShapes.fluidLiquid, 1_000))
            .requiresCleanRoom()
            .duration(41 * MINUTES + 40 * SECONDS)
            .eut((int) TierEU.RECIPE_UV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DTRC, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTRC, FluidShapes.fluidLiquid, 1_000))
            .requiresCleanRoom()
            .duration(41 * MINUTES + 40 * SECONDS)
            .eut((int) TierEU.RECIPE_UHV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DTEC, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTEC, FluidShapes.fluidLiquid, 1_000))
            .requiresCleanRoom()
            .duration(41 * MINUTES + 40 * SECONDS)
            .eut((int) TierEU.RECIPE_UEV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DTSC, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.ExcitedDTSC, FluidShapes.fluidLiquid, 1_000))
            .requiresCleanRoom()
            .duration(41 * MINUTES + 40 * SECONDS)
            .eut((int) TierEU.RECIPE_UIV)
            .addTo(laserEngraverRecipes);

        // From ProcessingCrafting - craftingQuartz
        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.redstone_torch, 3, GTRecipeBuilder.WILDCARD),
                new OreDictItemStack("craftingQuartz", 1))
            .itemOutputs(new ItemStack(Items.comparator, 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Concrete, FluidShapes.fluidMolten, INGOTS))
            .duration(2 * SECONDS)
            .eut(20)
            .addTo(assemblerRecipes);

        // From ProcessingCrafting - craftingLensBlue
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iron, BlockShapes.block, 1),
                new OreDictItemStack("craftingLensBlue", 0))
            .itemOutputs(GTModHandler.getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 13))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.CastIron, BlockShapes.block, 1),
                new OreDictItemStack("craftingLensBlue", 0))
            .itemOutputs(GTModHandler.getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 13))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.LapotronCrystal.get(1), new OreDictItemStack("craftingLensBlue", 0))
            .itemOutputs(ItemList.Circuit_Parts_Crystal_Chip_Master.get(3L))
            .requiresCleanRoom()
            .duration(45 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Ruby, Shapes.lens, 0), ItemList.EnergyCrystal.get(1))
            .itemOutputs(ItemList.EngravedEnergyChip.get(1))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Jasper, Shapes.lens, 0), ItemList.EnergyCrystal.get(1))
            .itemOutputs(ItemList.EngravedEnergyChip.get(1))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Spinel, Shapes.lens, 0), ItemList.EnergyCrystal.get(1))
            .itemOutputs(ItemList.EngravedEnergyChip.get(1))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.GarnetRed, Shapes.lens, 0), ItemList.EnergyCrystal.get(1))
            .itemOutputs(ItemList.EngravedEnergyChip.get(1))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.InfusedFire, Shapes.lens, 0), ItemList.EnergyCrystal.get(1))
            .itemOutputs(ItemList.EngravedEnergyChip.get(1))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Chip_CrystalCPU.get(1L), new OreDictItemStack("craftingLensBlue", 0))
            .itemOutputs(ItemList.Circuit_Chip_CrystalSoC.get(1))
            .requiresCleanRoom()
            .duration(30 * SECONDS)
            .eut(40000)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer2.get(1), new OreDictItemStack("craftingLensBlue", 0))
            .itemOutputs(ItemList.Circuit_Wafer_PIC.get(1))
            .requiresCleanRoom()
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer3.get(1), new OreDictItemStack("craftingLensBlue", 0))
            .itemOutputs(ItemList.Circuit_Wafer_PIC.get(4))
            .requiresCleanRoom()
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer5.get(1), new OreDictItemStack("craftingLensBlue", 0))
            .itemOutputs(ItemList.Circuit_Wafer_QPIC.get(1))
            .requiresCleanRoom()
            .duration(2 * MINUTES)
            .eut(TierEU.RECIPE_UV)
            .addTo(WaferEngravingRecipes);

        // From ProcessingCrafting - craftingLensYellow
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iron, BlockShapes.block, 1),
                new OreDictItemStack("craftingLensYellow", 0))
            .itemOutputs(GTModHandler.getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 14))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.CastIron, BlockShapes.block, 1),
                new OreDictItemStack("craftingLensYellow", 0))
            .itemOutputs(GTModHandler.getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 14))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer.get(1), new OreDictItemStack("craftingLensYellow", 0))
            .itemOutputs(ItemList.Circuit_Wafer_LPIC.get(1))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer2.get(1), new OreDictItemStack("craftingLensYellow", 0))
            .itemOutputs(ItemList.Circuit_Wafer_LPIC.get(4))
            .requiresCleanRoom()
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer3.get(1), new OreDictItemStack("craftingLensYellow", 0))
            .itemOutputs(ItemList.Circuit_Wafer_SoC.get(1))
            .requiresCleanRoom()
            .duration(45 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer4.get(1), new OreDictItemStack("craftingLensYellow", 0))
            .itemOutputs(ItemList.Circuit_Wafer_SoC.get(4))
            .requiresCleanRoom()
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer5.get(1), new OreDictItemStack("craftingLensYellow", 0))
            .itemOutputs(ItemList.Circuit_Wafer_SoC.get(8))
            .requiresCleanRoom()
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(WaferEngravingRecipes);

        // From ProcessingCrafting - craftingLensOrange
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer.get(1), new OreDictItemStack("craftingLensOrange", 0))
            .itemOutputs(ItemList.Circuit_Wafer_Simple_SoC.get(1))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_MV / 2)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer2.get(1), new OreDictItemStack("craftingLensOrange", 0))
            .itemOutputs(ItemList.Circuit_Wafer_Simple_SoC.get(4))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer3.get(1), new OreDictItemStack("craftingLensOrange", 0))
            .itemOutputs(ItemList.Circuit_Wafer_Simple_SoC.get(16))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_EV / 2)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer4.get(1), new OreDictItemStack("craftingLensOrange", 0))
            .itemOutputs(ItemList.Circuit_Wafer_Simple_SoC.get(64))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_IV / 2)
            .addTo(WaferEngravingRecipes);

        // From ProcessingCrafting - craftingLensCyan
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iron, BlockShapes.block, 1),
                new OreDictItemStack("craftingLensCyan", 0))
            .itemOutputs(GTModHandler.getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 15))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.CastIron, BlockShapes.block, 1),
                new OreDictItemStack("craftingLensCyan", 0))
            .itemOutputs(GTModHandler.getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 15))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer.get(1), new OreDictItemStack("craftingLensCyan", 0))
            .itemOutputs(ItemList.Circuit_Wafer_Ram.get(1))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer2.get(1), new OreDictItemStack("craftingLensCyan", 0))
            .itemOutputs(ItemList.Circuit_Wafer_Ram.get(4))
            .requiresCleanRoom()
            .duration(45 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer3.get(1), new OreDictItemStack("craftingLensCyan", 0))
            .itemOutputs(ItemList.Circuit_Wafer_Ram.get(8))
            .requiresCleanRoom()
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer4.get(1), new OreDictItemStack("craftingLensCyan", 0))
            .itemOutputs(ItemList.Circuit_Wafer_Ram.get(16))
            .requiresCleanRoom()
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer5.get(1), new OreDictItemStack("craftingLensCyan", 0))
            .itemOutputs(ItemList.Circuit_Wafer_Ram.get(32))
            .requiresCleanRoom()
            .duration(7 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(WaferEngravingRecipes);

        // From ProcessingCrafting - craftingLensRed
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Redstone, Shapes.plate, 1),
                new OreDictItemStack("craftingLensRed", 0))
            .itemOutputs(GTModHandler.getModItem(BuildCraftSilicon.ID, "redstoneChipset", 1L, 0))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_MV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.RedAlloy, Shapes.foil, 1),
                new OreDictItemStack("craftingLensRed", 0))
            .itemOutputs(GTModHandler.getModItem(NewHorizonsCoreMod.ID, "EtchedLowVoltageWiring", 1L, 0))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer.get(1), new OreDictItemStack("craftingLensRed", 0))
            .itemOutputs(ItemList.Circuit_Wafer_ILC.get(1))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer2.get(1), new OreDictItemStack("craftingLensRed", 0))
            .itemOutputs(ItemList.Circuit_Wafer_ILC.get(4))
            .requiresCleanRoom()
            .duration(45 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer3.get(1), new OreDictItemStack("craftingLensRed", 0))
            .itemOutputs(ItemList.Circuit_Wafer_ILC.get(8))
            .requiresCleanRoom()
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer4.get(1), new OreDictItemStack("craftingLensRed", 0))
            .itemOutputs(ItemList.Circuit_Wafer_NPIC.get(1))
            .requiresCleanRoom()
            .duration(1 * MINUTES + 30 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer5.get(1), new OreDictItemStack("craftingLensRed", 0))
            .itemOutputs(ItemList.Circuit_Wafer_NPIC.get(4))
            .requiresCleanRoom()
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(WaferEngravingRecipes);

        // From ProcessingCrafting - craftingLensGreen
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Parts_Crystal_Chip_Elite.get(1L), new OreDictItemStack("craftingLensGreen", 0))
            .itemOutputs(ItemList.Circuit_Chip_CrystalCPU.get(1))
            .requiresCleanRoom()
            .duration(30 * SECONDS)
            .eut(10000)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Chip_CrystalSoC.get(1L), new OreDictItemStack("craftingLensGreen", 0))
            .itemOutputs(ItemList.Circuit_Chip_CrystalSoC2.get(1))
            .requiresCleanRoom()
            .duration(60 * SECONDS)
            .eut(80000)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer.get(1), new OreDictItemStack("craftingLensGreen", 0))
            .itemOutputs(ItemList.Circuit_Wafer_ULPIC.get(2))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer2.get(1), new OreDictItemStack("craftingLensGreen", 0))
            .itemOutputs(ItemList.Circuit_Wafer_ULPIC.get(8))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer3.get(1), new OreDictItemStack("craftingLensGreen", 0))
            .itemOutputs(ItemList.Circuit_Wafer_SoC2.get(1))
            .requiresCleanRoom()
            .duration(1 * MINUTES + 30 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer4.get(1), new OreDictItemStack("craftingLensGreen", 0))
            .itemOutputs(ItemList.Circuit_Wafer_SoC2.get(2))
            .requiresCleanRoom()
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer5.get(1), new OreDictItemStack("craftingLensGreen", 0))
            .itemOutputs(ItemList.Circuit_Wafer_SoC2.get(4))
            .requiresCleanRoom()
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(WaferEngravingRecipes);

        // From ProcessingCrafting - craftingLensWhite
        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Iron, BlockShapes.block, 1),
                new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(GTModHandler.getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 19))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.CastIron, BlockShapes.block, 1),
                new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(GTModHandler.getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 19))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.sandstone, 1, 2), new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(new ItemStack(Blocks.sandstone, 1, 1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.stone, 1, 0), new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(new ItemStack(Blocks.stonebrick, 1, 3))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.quartz_block, 1, 0), new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(new ItemStack(Blocks.quartz_block, 1, 1))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                GTModHandler.getModItem(AppliedEnergistics2.ID, "tile.BlockQuartz", 1L),
                new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(GTModHandler.getModItem(AppliedEnergistics2.ID, "tile.BlockQuartzChiseled", 1L))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(laserEngraverRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer.get(1), new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(ItemList.Circuit_Wafer_CPU.get(1))
            .requiresCleanRoom()
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer2.get(1), new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(ItemList.Circuit_Wafer_CPU.get(4))
            .requiresCleanRoom()
            .duration(45 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer3.get(1), new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(ItemList.Circuit_Wafer_CPU.get(8))
            .requiresCleanRoom()
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer4.get(1), new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(ItemList.Circuit_Wafer_CPU.get(16))
            .requiresCleanRoom()
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(WaferEngravingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Circuit_Silicon_Wafer5.get(1), new OreDictItemStack("craftingLensWhite", 0))
            .itemOutputs(ItemList.Circuit_Wafer_CPU.get(32))
            .requiresCleanRoom()
            .duration(7 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(WaferEngravingRecipes);

        for (Block stones : new Block[] { GregTechAPI.sBlockGranites, GregTechAPI.sBlockStones,
            GregTechAPI.sBlockConcretes }) {
            for (int meta : new int[] { 7, 15 }) {
                GTValues.RA.stdBuilder()
                    .itemInputs(new ItemStack(stones, 1, meta), new OreDictItemStack("craftingLensWhite", 0))
                    .itemOutputs(new ItemStack(stones, 1, meta - 1))
                    .duration(2 * SECONDS + 10 * TICKS)
                    .eut(TierEU.RECIPE_LV / 2)
                    .addTo(laserEngraverRecipes);
            }
        }
    }
}
