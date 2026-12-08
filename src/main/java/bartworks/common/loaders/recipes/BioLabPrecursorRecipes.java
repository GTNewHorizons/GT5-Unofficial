package bartworks.common.loaders.recipes;

import static gregtech.api.recipe.RecipeMaps.autoclaveRecipes;
import static gregtech.api.recipe.RecipeMaps.centrifugeNonCellRecipes;
import static gregtech.api.recipe.RecipeMaps.multiblockChemicalReactorRecipes;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import java.util.ArrayList;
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
import gtPlusPlus.core.fluids.GTPPFluids;

public class BioLabPrecursorRecipes implements Runnable {

    private record DNAPurification(Object source, ItemStack dnaFlask) {}

    @Override
    public void run() {
        GTValues.RA.stdBuilder()
            .fluidInputs(Materials.Acetone.getFluid(1_000), Materials.Chlorine.getGas(6_000))
            .fluidOutputs(
                new FluidStack(FluidLoader.Hexachloroacetone, 1_000),
                Materials.HydrochloricAcid.getFluid(6_000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(multiblockChemicalReactorRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(
                new FluidStack(FluidLoader.Hexachloroacetone, 1_000),
                Materials.PhosphorusTrichloride.getFluid(1_000),
                Materials.HydrofluoricAcid.getFluid(6_000),
                new FluidStack(FluidLoader.Mononucleotides, 1_000))
            .fluidOutputs(
                new FluidStack(FluidLoader.ProtectedMononucleotides, 1_000),
                Materials.HydrochloricAcid.getFluid(9_000))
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
                BioDataEnum.PenicilliumChrysogenum.DNASampleFlask.get(1)),
            new DNAPurification(
                BioCultureLoader.rottenFleshBacteria.getFluid(),
                BioDataEnum.EscherichiaCadaver.DNASampleFlask.get(1)),
            new DNAPurification(BioCultureLoader.eColi.getFluid(), BioDataEnum.EscherichiaKoli.DNASampleFlask.get(1)),
            new DNAPurification(
                ItemList.Fibroblast_Cell_Cluster.get(1),
                BioDataEnum.MammalianGenome.DNASampleFlask.get(1)),
            new DNAPurification(
                BioCultureEnum.BarnadafisArboriatoris.bioCulture.getFluid(),
                BioDataEnum.BarnadafisArboriatoris.DNASampleFlask.get(1)),
            new DNAPurification(
                BioCultureEnum.TcetieisFucusSerratus.bioCulture.getFluid(),
                BioDataEnum.TcetieisFucusSerratus.DNASampleFlask.get(1)));
        for (DNAPurification purification : purifications) {
            List<ItemStack> itemInputs = new ArrayList<>();
            itemInputs.add(ItemList.EmptyDNAFlask.get(1));
            List<FluidStack> fluidInputs = new ArrayList<>();
            if (purification.source instanceof ItemStack sourceItem) {
                itemInputs.add(sourceItem);
            } else if (purification.source instanceof Fluid sourceFluid) {
                fluidInputs.add(new FluidStack(sourceFluid, 1_000));
            }
            fluidInputs.add(Materials.Phenol.getFluid(1_000));
            fluidInputs.add(Materials.Chloroform.getFluid(1_000));
            fluidInputs.add(Materials.Ethanol.getFluid(1_000));
            fluidInputs.add(new FluidStack(GTPPFluids.Urea, 1_000));

            GTValues.RA.stdBuilder()
                .itemInputs(itemInputs.toArray(new ItemStack[0]))
                .fluidInputs(fluidInputs.toArray(new FluidStack[0]))
                .itemOutputs(purification.dnaFlask)
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(multiblockChemicalReactorRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(purification.dnaFlask.copy())
                .fluidInputs(new FluidStack(FluidLoader.DNAExonuclease, 1_000))
                .itemOutputs(ItemList.EmptyDNAFlask.get(1))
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
            .addTo(multiblockChemicalReactorRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(Materials.Sephadex.getDust(1), Materials.Ice.getDust(1))
            .fluidInputs(new FluidStack(BioCultureLoader.eColi.getFluid(), 1_000))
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
