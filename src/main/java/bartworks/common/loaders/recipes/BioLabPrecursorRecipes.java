package bartworks.common.loaders.recipes;

import static gregtech.api.recipe.RecipeMaps.autoclaveRecipes;
import static gregtech.api.recipe.RecipeMaps.centrifugeNonCellRecipes;
import static gregtech.api.recipe.RecipeMaps.chemicalReactorRecipes;
import static gregtech.api.recipe.RecipeMaps.distilleryRecipes;
import static gregtech.api.recipe.RecipeMaps.mixerRecipes;
import static gregtech.api.recipe.RecipeMaps.multiblockChemicalReactorRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import bartworks.API.enums.BioCultureEnum;
import bartworks.API.enums.BioDataEnum;
import bartworks.common.loaders.BioCultureLoader;
import bartworks.common.loaders.FluidLoader;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.TierEU;
import gregtech.api.util.GTRecipeBuilder;
import gtPlusPlus.core.material.MaterialMisc;

public class BioLabPrecursorRecipes implements Runnable {

    private record DNAPurification(Object source, Fluid lysate, ItemStack dnaFlask) {}

    @Override
    public void run() {
        GTValues.RA.stdBuilder()
            .itemInputs(Materials.Chrome.getDust(1))
            .fluidInputs(Materials.SeedOil.getFluid(1_000), Materials.Hydrogen.getGas(6_000))
            .fluidOutputs(Materials.Glycerol.getFluid(1_000), Materials.FattyAlcoholMixture.getFluid(2_000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(multiblockChemicalReactorRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(Materials.FattyAlcoholMixture.getFluid(1_000))
            .fluidOutputs(Materials.LaurylAlcohol.getFluid(500))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(distilleryRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(Materials.LaurylAlcohol.getFluid(1_000), Materials.SulfurTrioxide.getGas(1_000))
            .itemOutputs(Materials.SDS.getDust(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(multiblockChemicalReactorRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(Materials.EthyleneOxide.getGas(1_000), MaterialMisc.HYDROGEN_CYANIDE.getFluidStack(1_000))
            .fluidOutputs(Materials.Hydroxypropionitrile.getFluid(1_000))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(multiblockChemicalReactorRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(
                Materials.Acetone.getFluid(2_000),
                Materials.Ammonia.getGas(1_000),
                Materials.Hydrogen.getGas(1_000))
            .fluidOutputs(Materials.Diisopropylamine.getFluid(1_000), Materials.Water.getFluid(2_000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(multiblockChemicalReactorRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(
                Materials.PhosphorusTrichloride.getFluid(1_000),
                Materials.Diisopropylamine.getFluid(2_000),
                Materials.Hydroxypropionitrile.getFluid(1_000),
                new FluidStack(FluidLoader.Mononucleotides, 1_000))
            .fluidOutputs(new FluidStack(FluidLoader.DMTMononucleotides, 1_000))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(multiblockChemicalReactorRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(Materials.Benzene.getFluid(1_000), Materials.SulfuricAcid.getFluid(1_000))
            .fluidOutputs(new FluidStack(FluidLoader.BenzenesulfonicAcid, 1_000))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(multiblockChemicalReactorRecipes);

        List<DNAPurification> purifications = List.of(
            new DNAPurification(
                BioCultureLoader.Penicillium.getFluid(),
                FluidLoader.PenicilliumLysate,
                BioDataEnum.PenicilliumChrysogenum.DNASampleFlask.get(1)),
            new DNAPurification(
                BioCultureLoader.rottenFleshBacteria.getFluid(),
                FluidLoader.EscherichiaCadaverLysate,
                BioDataEnum.EscherichiaCadaver.DNASampleFlask.get(1)),
            new DNAPurification(
                BioCultureLoader.eColi.getFluid(),
                FluidLoader.EcoliLysate,
                BioDataEnum.EscherichiaKoli.DNASampleFlask.get(1)),
            new DNAPurification(
                ItemList.Fibroblast_Cell_Cluster.get(1),
                FluidLoader.FibroblastLysate,
                BioDataEnum.MammalianGenome.DNASampleFlask.get(1)),
            new DNAPurification(
                BioCultureEnum.BarnadafisArboriatoris.bioCulture.getFluid(),
                FluidLoader.BarnadafisLysate,
                BioDataEnum.BarnadafisArboriatoris.DNASampleFlask.get(1)),
            new DNAPurification(
                BioCultureEnum.TcetieisFucusSerratus.bioCulture.getFluid(),
                FluidLoader.TcetieLysate,
                BioDataEnum.TcetieisFucusSerratus.DNASampleFlask.get(1)));
        for (DNAPurification purification : purifications) {
            GTRecipeBuilder lysis = GTValues.RA.stdBuilder()
                .itemInputs(
                    purification.source instanceof ItemStack sourceItem
                        ? new ItemStack[] { sourceItem, Materials.SDS.getDust(1), Materials.SodiumHydroxide.getDust(1) }
                        : new ItemStack[] { Materials.SDS.getDust(1), Materials.SodiumHydroxide.getDust(1) })
                .fluidOutputs(new FluidStack(purification.lysate, 1_000))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_EV);
            if (purification.source instanceof Fluid sourceFluid) {
                lysis.fluidInputs(new FluidStack(sourceFluid, 1_000));
            }
            lysis.addTo(chemicalReactorRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(Materials.RockSalt.getDust(1), ItemList.EmptyDNAFlask.get(1))
                .fluidInputs(
                    new FluidStack(purification.lysate, 1_000),
                    Materials.AceticAcid.getFluid(1_000),
                    Materials.Ethanol.getFluid(1_000))
                .itemOutputs(purification.dnaFlask)
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(centrifugeNonCellRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(purification.dnaFlask.copy())
                .fluidInputs(new FluidStack(FluidLoader.DNAExonuclease, 1_000))
                .fluidOutputs(new FluidStack(FluidLoader.Mononucleotides, 1_000))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(multiblockChemicalReactorRecipes);
        }

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(new FluidStack(BioCultureLoader.CommonYeast.getFluid(), 1_000))
            .itemOutputs(Materials.Dextran.getDust(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(autoclaveRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(Materials.Dextran.getDust(1), Materials.SodiumHydroxide.getDust(1))
            .fluidInputs(Materials.Epichlorohydrin.getFluid(1_000))
            .itemOutputs(Materials.Sephadex.getDust(1))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(chemicalReactorRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(Materials.Ice.getDust(1))
            .fluidInputs(new FluidStack(BioCultureLoader.eColi.getFluid(), 1_000))
            .fluidOutputs(new FluidStack(FluidLoader.EcoliProteinExtract, 1_000))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(mixerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(Materials.Sephadex.getDust(1))
            .fluidInputs(new FluidStack(FluidLoader.EcoliProteinExtract, 1_000))
            .fluidOutputs(
                new FluidStack(FluidLoader.BioLabFluidMaterials[1], 250),
                new FluidStack(FluidLoader.RestrictionEndonuclease, 250),
                new FluidStack(FluidLoader.DNALigase, 250),
                new FluidStack(FluidLoader.DNAExonuclease, 250))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(centrifugeNonCellRecipes);
    }
}
