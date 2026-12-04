package gregtech.loaders.postload.recipes;

import static gregtech.api.enums.Mods.AppliedEnergistics2;
import static gregtech.api.enums.Mods.Chisel;
import static gregtech.api.enums.Mods.Railcraft;
import static gregtech.api.recipe.RecipeMaps.autoclaveRecipes;
import static gregtech.api.util.GTModHandler.getModItem;
import static gregtech.api.util.GTRecipeBuilder.EIGHTH_INGOTS;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.QUARTER_INGOTS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.TICKS;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;

@SuppressWarnings({ "PointlessArithmeticExpression" })
public class AutoclaveRecipes implements Runnable {

    @Override
    public void run() {
        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Energium, Shapes.dust, 9))
            .itemOutputs(ItemList.EnergyCrystal.get(1))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.EnergeticAlloy, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Energium, Shapes.dust, 9))
            .itemOutputs(ItemList.EnergyCrystal.get(1))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ConductiveIron, FluidShapes.fluidMolten, 4 * INGOTS))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_HV / 2)
            .addTo(autoclaveRecipes);

        final ItemStack certusQuartzSeed = getModItem(AppliedEnergistics2.ID, "item.ItemCrystalSeed", 1L, 0);
        NBTTagCompound certusQuartzTag = new NBTTagCompound();
        certusQuartzTag.setInteger("progress", 0);
        certusQuartzSeed.setTagCompound(certusQuartzTag);

        final ItemStack netherQuartzSeed = getModItem(AppliedEnergistics2.ID, "item.ItemCrystalSeed", 1L, 600);
        NBTTagCompound netherQuartzTag = new NBTTagCompound();
        netherQuartzTag.setInteger("progress", 600);
        netherQuartzSeed.setTagCompound(netherQuartzTag);

        final ItemStack fluixSeed = getModItem(AppliedEnergistics2.ID, "item.ItemCrystalSeed", 1L, 1200);
        NBTTagCompound fluixTag = new NBTTagCompound();
        fluixTag.setInteger("progress", 1200);
        fluixSeed.setTagCompound(fluixTag);

        GTValues.RA.stdBuilder()
            .itemInputs(certusQuartzSeed)
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 10))
            .outputChances(8000)
            .fluidInputs(GTUtility.getWater(200L))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(netherQuartzSeed)
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 11))
            .outputChances(8000)
            .fluidInputs(GTUtility.getWater(200L))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(fluixSeed)
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 12))
            .outputChances(8000)
            .fluidInputs(GTUtility.getWater(200L))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(certusQuartzSeed)
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 10))
            .outputChances(9000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 100))
            .duration(50 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(netherQuartzSeed)
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 11))
            .outputChances(9000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 100))
            .duration(50 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(fluixSeed)
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 12))
            .outputChances(9000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 100))
            .duration(50 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(certusQuartzSeed)
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 10))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, QUARTER_INGOTS))
            .duration(25 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(netherQuartzSeed)
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 11))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, QUARTER_INGOTS))
            .duration(25 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(fluixSeed)
            .itemOutputs(getModItem(AppliedEnergistics2.ID, "item.ItemMultiMaterial", 1L, 12))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, QUARTER_INGOTS))
            .duration(25 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Carbon, Shapes.dust, 8))
            .itemOutputs(ItemList.RawCarbonFiber.get(16))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 9))
            .duration(1 * SECONDS + 17 * TICKS)
            .eut((int) TierEU.RECIPE_EV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Carbon, Shapes.dust, 4))
            .itemOutputs(ItemList.RawCarbonFiber.get(4))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Epoxid, FluidShapes.fluidMolten, 9))
            .duration(18 * TICKS)
            .eut((int) TierEU.RECIPE_HV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Carbon, Shapes.dust, 4))
            .itemOutputs(ItemList.RawCarbonFiber.get(2))
            .outputChances(10000)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(
                    Materials.Polytetrafluoroethylene,
                    FluidShapes.fluidMolten,
                    (int) (1 * EIGHTH_INGOTS)))
            .duration(1 * SECONDS + 5 * TICKS)
            .eut((int) TierEU.RECIPE_MV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Carbon, Shapes.dust, 4))
            .itemOutputs(ItemList.RawCarbonFiber.get(1))
            .outputChances(10000)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Polyethylene, FluidShapes.fluidMolten, 1 * QUARTER_INGOTS))
            .duration(1 * SECONDS + 17 * TICKS)
            .eut((int) TierEU.RECIPE_LV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.NetherStar, Shapes.dust, 1))
            .itemOutputs(MaterialLibAPI.getStack(Materials.NetherStar, Shapes.gem, 1))
            .outputChances(3333)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.UUMatter, FluidShapes.fluidLiquid, 4 * INGOTS))
            .duration(60 * MINUTES)
            .eut((int) TierEU.RECIPE_HV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.QuantumStar.get(1L))
            .itemOutputs(ItemList.Gravistar.get(1L))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(24 * SECONDS)
            .eut((int) TierEU.RECIPE_IV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Gravistar.get(16L))
            .itemOutputs(ItemList.NuclearStar.get(1L))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 2 * INGOTS))
            .duration(24 * SECONDS)
            .eut(TierEU.RECIPE_UEV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.NetherStar, Shapes.gem, 64))
            .itemOutputs(ItemList.NuclearStar.get(1L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidPlasma, 2 * INGOTS))
            .duration(20 * TICKS)
            .eut(TierEU.RECIPE_UIV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.SiliconDioxide, Shapes.dust, 1))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Quartzite, Shapes.gem, 1))
            .outputChances(750)
            .fluidInputs(GTUtility.getWater(200L))
            .duration(1 * MINUTES + 40 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.SiliconDioxide, Shapes.dust, 1))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Quartzite, Shapes.gem, 1))
            .outputChances(1000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 100))
            .duration(1 * MINUTES + 15 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.SiliconDioxide, Shapes.dust, 1))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Quartzite, Shapes.gem, 1))
            .outputChances(10000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, QUARTER_INGOTS))
            .duration(50 * SECONDS)
            .eut(24)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Silicon, Shapes.dust, 1))
            .circuit(1)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SiliconDioxide, Shapes.dust, 3))
            .outputChances(7500)
            .fluidInputs(GTUtility.getWater(1_000))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Silicon, Shapes.dust, 1))
            .circuit(1)
            .itemOutputs(MaterialLibAPI.getStack(Materials.SiliconDioxide, Shapes.dust, 3))
            .outputChances(9000)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 1_000))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Olivine, Shapes.gem, 15))
            .itemOutputs(
                MaterialLibAPI.getStack(Materials.Asbestos, Shapes.dust, 18),
                MaterialLibAPI.getStack(Materials.Magnetite, Shapes.dust, 7))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 9_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGas, 14_000))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_MV)
            .addTo(autoclaveRecipes);

        // Marble Block
        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Calcite, Shapes.dust, 1))
            .itemOutputs(GTModHandler.getModItem(Chisel.ID, "marble", 1, 0))
            .fluidInputs(GTUtility.getWater(1_000L))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(autoclaveRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Calcite, Shapes.dust, 1))
            .itemOutputs(GTModHandler.getModItem(Railcraft.ID, "cube", 1, 7))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 500))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.nanite, 1),
                MaterialLibAPI.getStack(Materials.Mellion, Shapes.dust, 32))
            .itemOutputs(ItemList.Phononic_Seed_Crystal.get(8L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Grade8PurifiedWater, FluidShapes.fluidLiquid, 32_000))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_UMV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.MagMatter, Shapes.round, 1))
            .itemOutputs(ItemList.Phononic_Seed_Crystal.get(5))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PhononCrystalSolution, FluidShapes.fluidLiquid, 250))
            .duration(2 * SECONDS + 10 * TICKS)
            .eut(TierEU.RECIPE_UXV)
            .addTo(autoclaveRecipes);

        // Exquisite Amalgatite
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTUtility.copyAmount(0, MaterialLibAPI.getStack(Materials.MagMatter, Shapes.nanite, 1)),
                MaterialLibAPI.getStack(Materials.Amalgatite, Shapes.gemFlawless, 3),
                MaterialLibAPI.getStack(Materials.Olenite, Shapes.gemChipped, 64),
                MaterialLibAPI.getStack(Materials.Salt, Shapes.gemChipped, 64),
                MaterialLibAPI.getStack(Materials.Diamond, Shapes.gemChipped, 64),
                MaterialLibAPI.getStack(Materials.VanadioOxyDravite, Shapes.gemChipped, 64))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.ChromaticGlass, FluidShapes.fluidPlasma, 1_000_000))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Amalgatite, Shapes.gemExquisite, 1))
            .duration(100 * SECONDS)
            .eut(TierEU.RECIPE_MAX)
            .addTo(autoclaveRecipes);

    }
}
