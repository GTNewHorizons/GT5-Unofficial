package gregtech.loaders.postload.chains;

import static goodgenerator.api.recipe.GoodGeneratorRecipeMaps.preciseAssemblerRecipes;
import static gregtech.api.recipe.RecipeMaps.chemicalBathRecipes;
import static gregtech.api.recipe.RecipeMaps.chemicalPlantRecipes;
import static gregtech.api.recipe.RecipeMaps.distillationTowerRecipes;
import static gregtech.api.recipe.RecipeMaps.fluidHeaterRecipes;
import static gregtech.api.recipe.RecipeMaps.fluidSolidifierRecipes;
import static gregtech.api.recipe.RecipeMaps.mixerNonCellRecipes;
import static gregtech.api.recipe.RecipeMaps.multiblockChemicalReactorRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeConstants.CHEMPLANT_CASING_TIER;
import static gregtech.api.util.GTRecipeConstants.PRECISE_ASSEMBLER_CASING_TIER;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Mods;
import gregtech.api.enums.TCAspects;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.common.items.CombType;
import gregtech.loaders.misc.GTBees;
import gtPlusPlus.core.fluids.GTPPFluids;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.config.ConfigItems;

public class KevlarRecipes {

    public static void run() {

        // Part 1

        // Terephthalic Acid
        GTValues.RA.stdBuilder()
            .itemInputs(GregtechItemList.BlueMetalCatalyst.get(0))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Dimethylbenzene, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.Oxygen, FluidShapes.fluidGt, 6000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.TerephthalicAcid, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.Water, FluidShapes.fluidGt, 2000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .metadata(CHEMPLANT_CASING_TIER, 3)
            .addTo(chemicalPlantRecipes);

        // Hexachloroxylene
        GTValues.RA.stdBuilder()
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Chlorine, FluidShapes.fluidGt, 12000),
                MaterialLibAPI.getFluidStack(Materials.IVDimethylbenzene, FluidShapes.fluidGt, 1000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.Hexachloroxylene, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.HydrochloricAcid, FluidShapes.fluidGt, 6000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(multiblockChemicalReactorRecipes);

        // TerephthaloylChloride
        GTValues.RA.stdBuilder()
            .itemInputs(GregtechItemList.RedMetalCatalyst.get(0))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Hexachloroxylene, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.TerephthalicAcid, FluidShapes.fluidGt, 1000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.TerephthaloylChloride, FluidShapes.fluidGt, 2000),
                MaterialLibAPI.getFluidStack(Materials.HydrochloricAcid, FluidShapes.fluidGt, 2000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .metadata(CHEMPLANT_CASING_TIER, 3)
            .addTo(chemicalPlantRecipes);

        // Nitroaniline
        GTValues.RA.stdBuilder()
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Nitrochlorobenzene, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.Ammonia, FluidShapes.fluidGt, 2000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.IVNitroaniline, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.AmmoniumChloride, FluidShapes.fluidGt, 1000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(multiblockChemicalReactorRecipes);

        // Paraphenylene Diamine
        GTValues.RA.stdBuilder()
            .itemInputs(
                GregtechItemList.PinkMetalCatalyst.get(0),
                MaterialLibAPI.getStack(Materials.Iron, Shapes.dust, 1))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGt, 6000),
                MaterialLibAPI.getFluidStack(Materials.IVNitroaniline, FluidShapes.fluidGt, 1000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.ParaPhenylenediamine, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.Water, FluidShapes.fluidGt, 2000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .metadata(CHEMPLANT_CASING_TIER, 3)
            .addTo(chemicalPlantRecipes);

        // Liquid Crystal Kevlar
        GTValues.RA.stdBuilder()
            .circuit(24)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.ParaPhenylenediamine, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.TerephthaloylChloride, FluidShapes.fluidGt, 1000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.LiquidCrystalKevlar, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.HydrochloricAcid, FluidShapes.fluidGt, 2000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(multiblockChemicalReactorRecipes);

        // Part 2

        // Phosgenated MDI Mixture
        GTValues.RA.stdBuilder()
            .fluidInputs(
                new FluidStack(GTPPFluids.Aniline, 2000),
                new FluidStack(GTPPFluids.Formaldehyde, 1000),
                MaterialLibAPI.getFluidStack(Materials.HydrochloricAcid, FluidShapes.fluidGt, 1000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.PhosgenatedMDIMixture, FluidShapes.fluidGt, 4000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(multiblockChemicalReactorRecipes);

        // Methylene Diphenyl Diisocyanate
        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PhosgenatedMDIMixture, FluidShapes.fluidGt, 1000))
            .itemOutputs(MaterialLibAPI.getStack(Materials.MethyleneDiphenylDiisocyanate, Shapes.dust, 1))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.HydrochloricAcid, FluidShapes.fluidGt, 250))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(distillationTowerRecipes);

        // Polyurethane Resin
        GTValues.RA.stdBuilder()
            .circuit(24)
            .itemInputs(MaterialLibAPI.getStack(Materials.MethyleneDiphenylDiisocyanate, Shapes.dust, 1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Ethyleneglycol, FluidShapes.fluidGt, 1000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.PolyurethaneResin, FluidShapes.fluidGt, 1000))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_UHV)
            .addTo(multiblockChemicalReactorRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Ethylene, FluidShapes.fluidGt, 1000),
                MaterialLibAPI.getFluidStack(Materials.Water, FluidShapes.fluidGt, 1000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Ethyleneglycol, FluidShapes.fluidGt, 1000))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(mixerNonCellRecipes);

        // Drawn Kevlar Fiber
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Spinneret.get(0L))
            .itemOutputs(ItemList.DrawnKevlarFiber.get(8L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.LiquidCrystalKevlar, FluidShapes.fluidGt, 500))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(fluidSolidifierRecipes);

        // Fiber bath recipes
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.DrawnKevlarFiber.get(8))
            .itemOutputs(ItemList.SpunKevlarFiber.get(8))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Grade3PurifiedWater, FluidShapes.fluidGt, 1_000))
            .duration(120 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(chemicalBathRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.DrawnKevlarFiber.get(8))
            .itemOutputs(ItemList.SpunKevlarFiber.get(8))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Grade4PurifiedWater, FluidShapes.fluidGt, 1_000))
            .duration(90 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(chemicalBathRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.DrawnKevlarFiber.get(8))
            .itemOutputs(ItemList.SpunKevlarFiber.get(8))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Grade5PurifiedWater, FluidShapes.fluidGt, 1_000))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(chemicalBathRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.DrawnKevlarFiber.get(8))
            .itemOutputs(ItemList.SpunKevlarFiber.get(8))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Grade6PurifiedWater, FluidShapes.fluidGt, 1_000))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(chemicalBathRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.DrawnKevlarFiber.get(16))
            .itemOutputs(ItemList.SpunKevlarFiber.get(16))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Grade7PurifiedWater, FluidShapes.fluidGt, 1_000))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(chemicalBathRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.DrawnKevlarFiber.get(32))
            .itemOutputs(ItemList.SpunKevlarFiber.get(32))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Grade8PurifiedWater, FluidShapes.fluidGt, 1_000))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(chemicalBathRecipes);

        // Woven Kevlar
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.SpunKevlarFiber.get(24))
            .circuit(24)
            .itemOutputs(ItemList.WovenKevlar.get(1))
            .duration(5 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .metadata(PRECISE_ASSEMBLER_CASING_TIER, 2)
            .addTo(preciseAssemblerRecipes);

        // Byproduct Super Glue

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.MethyleneDiphenylDiisocyanate, Shapes.dust, 1))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.EthylCyanoacrylateSuperGlue, FluidShapes.fluidGt, 1_000))
            .duration(4 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(fluidHeaterRecipes);

        // Improved/Boosted recipes
        // Bees
        if (Mods.Forestry.isModLoaded()) {
            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.SpunKevlarFiber.get(24), GTBees.combs.getStackForType(CombType.KEVLAR, 48))
                .circuit(23)
                .itemOutputs(ItemList.WovenKevlar.get(2))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .metadata(PRECISE_ASSEMBLER_CASING_TIER, 2)
                .addTo(preciseAssemblerRecipes);

            GTValues.RA.stdBuilder()
                .circuit(23)
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.MethyleneDiphenylDiisocyanate, Shapes.dust, 1),
                    GTBees.combs.getStackForType(CombType.KEVLAR, 16))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Ethyleneglycol, FluidShapes.fluidGt, 1000))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.PolyurethaneResin, FluidShapes.fluidGt, 2000))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(multiblockChemicalReactorRecipes);
        }
        // Magic
        if (Mods.Thaumcraft.isModLoaded()) {
            final ItemStack crystalGelum = new ItemStack(ConfigItems.itemCrystalEssence, 8, 0);
            NBTTagCompound nbt = crystalGelum.getTagCompound();
            if (nbt == null) {
                nbt = new NBTTagCompound();
            }
            AspectList aspectGelum = new AspectList().add(TCAspects.GELUM.getAspect(), 1);
            aspectGelum.writeToNBT(nbt);
            crystalGelum.setTagCompound(nbt);

            GTValues.RA.stdBuilder()
                .circuit(23)
                .itemInputs(crystalGelum)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.ParaPhenylenediamine, FluidShapes.fluidGt, 1000),
                    MaterialLibAPI.getFluidStack(Materials.TerephthaloylChloride, FluidShapes.fluidGt, 1000))
                .fluidOutputs(
                    MaterialLibAPI.getFluidStack(Materials.LiquidCrystalKevlar, FluidShapes.fluidGt, 2000),
                    MaterialLibAPI.getFluidStack(Materials.HydrochloricAcid, FluidShapes.fluidGt, 2000))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(multiblockChemicalReactorRecipes);
        }
    }

}
