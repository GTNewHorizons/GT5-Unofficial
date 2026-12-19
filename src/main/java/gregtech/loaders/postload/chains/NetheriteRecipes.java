package gregtech.loaders.postload.chains;

import static bartworks.API.recipe.BartWorksRecipeMaps.electricImplosionCompressorRecipes;
import static gregtech.api.enums.Mods.Botania;
import static gregtech.api.enums.Mods.EtFuturumRequiem;
import static gregtech.api.enums.Mods.Forestry;
import static gregtech.api.enums.Mods.ThaumicTinkerer;
import static gregtech.api.enums.Mods.VillageNames;
import static gregtech.api.recipe.RecipeMaps.alloyBlastSmelterRecipes;
import static gregtech.api.recipe.RecipeMaps.arcFurnaceRecipes;
import static gregtech.api.recipe.RecipeMaps.assemblerRecipes;
import static gregtech.api.recipe.RecipeMaps.autoclaveRecipes;
import static gregtech.api.recipe.RecipeMaps.blastFurnaceRecipes;
import static gregtech.api.recipe.RecipeMaps.centrifugeNonCellRecipes;
import static gregtech.api.recipe.RecipeMaps.centrifugeRecipes;
import static gregtech.api.recipe.RecipeMaps.chemicalBathRecipes;
import static gregtech.api.recipe.RecipeMaps.chemicalDehydratorNonCellRecipes;
import static gregtech.api.recipe.RecipeMaps.chemicalPlantRecipes;
import static gregtech.api.recipe.RecipeMaps.compressorRecipes;
import static gregtech.api.recipe.RecipeMaps.crackingRecipes;
import static gregtech.api.recipe.RecipeMaps.cutterRecipes;
import static gregtech.api.recipe.RecipeMaps.distillationTowerRecipes;
import static gregtech.api.recipe.RecipeMaps.formingPressRecipes;
import static gregtech.api.recipe.RecipeMaps.hammerRecipes;
import static gregtech.api.recipe.RecipeMaps.laserEngraverRecipes;
import static gregtech.api.recipe.RecipeMaps.maceratorRecipes;
import static gregtech.api.recipe.RecipeMaps.mixerNonCellRecipes;
import static gregtech.api.recipe.RecipeMaps.mixerRecipes;
import static gregtech.api.recipe.RecipeMaps.multiblockChemicalReactorRecipes;
import static gregtech.api.recipe.RecipeMaps.vacuumFreezerRecipes;
import static gregtech.api.recipe.RecipeMaps.vacuumFurnaceRecipes;
import static gregtech.api.util.GTModHandler.getModItem;
import static gregtech.api.util.GTRecipeBuilder.HOURS;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.NUGGETS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.TICKS;
import static gregtech.api.util.GTRecipeConstants.COIL_HEAT;
import static gregtech.api.util.GTRecipeConstants.COMPRESSION_TIER;
import static gregtech.api.util.GTRecipeConstants.DISSOLUTION_TANK_RATIO;
import static gtnhlanth.api.recipe.LanthanidesRecipeMaps.dissolutionTankRecipes;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;
import com.ruling_0.materiallib.api.Shape;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.BlockShapes;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.enums.materials.TEBlockShapes;
import gregtech.api.util.GTUtility;
import gregtech.common.items.CombType;
import gregtech.loaders.misc.GTBees;
import gtPlusPlus.core.fluids.GTPPFluids;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import kekztech.Items;
import kekztech.common.items.MetaItemCraftingComponent;

public class NetheriteRecipes {

    static ItemStack missing = new ItemStack(Blocks.fire);

    public static void run() {

        // Prismatic Acid
        {

            GTValues.RA.stdBuilder() // Leaching
                .itemInputs(getModItem(Botania.ID, "manaResource", 24, 10, missing))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.IndustrialStrengthHydrofluoricAcid, FluidShapes.fluidLiquid, 4000),
                    new FluidStack(GTPPFluids.HydrogenPeroxide, 4000))
                .itemOutputs(MaterialLibAPI.getStack(Materials.CertusQuartz, Shapes.dust, 4))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.PrismarineSolution, FluidShapes.fluidLiquid, 8000))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .metadata(DISSOLUTION_TANK_RATIO, 1)
                .addTo(dissolutionTankRecipes);

            GTValues.RA.stdBuilder() // Looped Leaching
                .itemInputs(getModItem(Botania.ID, "manaResource", 6, 10, missing))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.PrismarineContaminatedHydrogenPeroxide, FluidShapes.fluidLiquid, 6000),
                    new FluidStack(GTPPFluids.HydrogenPeroxide, 2000))
                .itemOutputs(MaterialLibAPI.getStack(Materials.NetherQuartz, Shapes.dust, 1))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.PrismarineSolution, FluidShapes.fluidLiquid, 8000))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .metadata(DISSOLUTION_TANK_RATIO, 3)
                .addTo(dissolutionTankRecipes);

            GTValues.RA.stdBuilder() // Extraction
                .circuit(1)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.PrismarineSolution, FluidShapes.fluidLiquid, 1000),
                    new FluidStack(GTPPFluids.Nitrobenzene, 2000))
                .fluidOutputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.PrismarineContaminatedHydrogenPeroxide, FluidShapes.fluidLiquid, 1000),
                    MaterialLibAPI
                        .getFluidStack(Materials.PrismarineRichNitrobenzeneSolution, FluidShapes.fluidLiquid, 2000))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_EV)
                .addTo(chemicalBathRecipes);

            GTValues.RA.stdBuilder() // Looped Extraction
                .circuit(1)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.PrismarineSolution, FluidShapes.fluidLiquid, 1000),
                    MaterialLibAPI.getFluidStack(
                        Materials.PrismarineContaminatedNitrobenzeneSolution,
                        FluidShapes.fluidLiquid,
                        3000))
                .fluidOutputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.PrismarineContaminatedHydrogenPeroxide, FluidShapes.fluidLiquid, 1000),
                    MaterialLibAPI
                        .getFluidStack(Materials.PrismarineRichNitrobenzeneSolution, FluidShapes.fluidLiquid, 2000))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(chemicalBathRecipes);

            GTValues.RA.stdBuilder() // Strontium Hydroxide
                .itemInputs(MaterialLibAPI.getStack(Materials.Strontium, Shapes.dust, 1))
                .itemOutputs(MaterialLibAPI.getStack(Materials.StrontiumHydroxide, Shapes.dust, 3))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Oxygen, FluidShapes.fluidGas, 1000),
                    MaterialLibAPI.getFluidStack(Materials.Hydrogen, FluidShapes.fluidGas, 1000))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(multiblockChemicalReactorRecipes);

            GTValues.RA.stdBuilder() // Precipitation
                .itemInputs(MaterialLibAPI.getStack(Materials.StrontiumHydroxide, Shapes.dust, 42))
                .itemOutputs(ItemList.Prismarine_Precipitate.get(8))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.PrismarineRichNitrobenzeneSolution, FluidShapes.fluidLiquid, 16000))
                .fluidOutputs(
                    MaterialLibAPI.getFluidStack(
                        Materials.PrismarineContaminatedNitrobenzeneSolution,
                        FluidShapes.fluidLiquid,
                        12000),
                    new FluidStack(GTPPFluids.Nitrobenzene, 4000))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(chemicalPlantRecipes);

            GTValues.RA.stdBuilder() // Crystallization
                .itemInputs(
                    ItemList.Prismarine_Precipitate.get(1),
                    MaterialLibAPI.getStack(Materials.MagnetoResonatic, Shapes.lens, 0))
                .itemOutputs(ItemList.Prismatic_Crystal.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.CrystallineAlloy, FluidShapes.fluidMolten, 72))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Strontium, FluidShapes.fluidMolten, 288))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(laserEngraverRecipes);

            GTValues.RA.stdBuilder() // Gasification
                .itemInputs(ItemList.Prismatic_Crystal.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Boron, FluidShapes.fluidPlasma, 100))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.PrismaticGas, FluidShapes.fluidLiquid, 1000))
                .duration(80 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .metadata(COIL_HEAT, 7200)
                .addTo(vacuumFurnaceRecipes);

            GTValues.RA.stdBuilder() // Reaction
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.PrismaticGas, FluidShapes.fluidLiquid, 4000),
                    MaterialLibAPI.getFluidStack(Materials.LiquidNitrogen, FluidShapes.fluidLiquid, 12000))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.PrismaticAcid, FluidShapes.fluidLiquid, 16000))
                .duration(25 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(vacuumFreezerRecipes);
        }

        // Prismarine Tech Line
        {
            GTValues.RA.stdBuilder() // Dim Prismarine
                .itemInputs(
                    GregtechItemList.RedAlgaeBiomass.get(32),
                    MaterialLibAPI.getStack(Materials.CertusQuartz, Shapes.dust, 32))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Grade1PurifiedWater, FluidShapes.fluidLiquid, 8000))
                .itemOutputs(ItemList.Dim_Prismarine.get(16))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(autoclaveRecipes);

            ItemStack prismarineCrystals = GameRegistry.findItemStack(VillageNames.ID, "prismarine_crystals", 64);
            if (prismarineCrystals != null) {
                GTValues.RA.stdBuilder() // Dim Prismarine + Prismarine Crystal
                    .itemInputs(GregtechItemList.RedAlgaeBiomass.get(32), prismarineCrystals)
                    .fluidInputs(
                        MaterialLibAPI.getFluidStack(Materials.Grade1PurifiedWater, FluidShapes.fluidLiquid, 8000))
                    .itemOutputs(ItemList.Dim_Prismarine.get(32))
                    .duration(15 * SECONDS)
                    .eut(TierEU.RECIPE_IV)
                    .addTo(autoclaveRecipes);

                GTValues.RA.stdBuilder() // Compression
                    .itemInputs(prismarineCrystals)
                    .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PrismaticAcid, FluidShapes.fluidLiquid, 4000))
                    .itemOutputs(ItemList.Dim_Prismarine.get(64))
                    .duration(1 * TICKS)
                    .eut(TierEU.RECIPE_UIV)
                    .addTo(electricImplosionCompressorRecipes);
            }

            GTValues.RA.stdBuilder() // Engraving
                .itemInputs(
                    ItemList.Dim_Prismarine.get(16),
                    MaterialLibAPI.getStack(Materials.InfusedWater, Shapes.lens, 0))
                .circuit(1)
                .itemOutputs(getModItem(Botania.ID, "manaResource", 16, 10, missing))
                .duration(1 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(laserEngraverRecipes);

            if (Forestry.isModLoaded()) {
                GTValues.RA.stdBuilder() // Engraving with Comb
                    .itemInputs(
                        ItemList.Dim_Prismarine.get(16),
                        GTBees.combs.getStackForType(CombType.PRISMATIC, 16),
                        MaterialLibAPI.getStack(Materials.InfusedWater, Shapes.lens, 0))
                    .itemOutputs(getModItem(Botania.ID, "manaResource", 32, 10, missing))
                    .duration(1 * SECONDS)
                    .eut(TierEU.RECIPE_IV)
                    .addTo(laserEngraverRecipes);
            }
        }

        // Naquarite
        {
            GTValues.RA.stdBuilder()
                .itemInputs(MaterialLibAPI.getStack(Materials.NaquadahEnriched, Shapes.dust, 32))
                .circuit(2)
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PrismaticAcid, FluidShapes.fluidLiquid, 8000))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.PrismaticNaquadah, FluidShapes.fluidMolten, 2304))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(alloyBlastSmelterRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MetaItemCraftingComponent.getInstance()
                        .getStackOfAmountFromDamage(Items.YSZCeramicDust.getMetaID(), 4),
                    MaterialLibAPI.getStack(Materials.Mica, Shapes.dust, 32))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PrismaticNaquadah, FluidShapes.fluidMolten, 576))
                .fluidOutputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.PrismaticNaquadahCompositeSlurry, FluidShapes.fluidLiquid, 2000))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(mixerNonCellRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MetaItemCraftingComponent.getInstance()
                        .getStackOfAmountFromDamage(Items.YSZCeramicDust.getMetaID(), 4),
                    MaterialLibAPI.getStack(Materials.RawFluorophlogopite, Shapes.dust, 24))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PrismaticNaquadah, FluidShapes.fluidMolten, 576))
                .fluidOutputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.PrismaticNaquadahCompositeSlurry, FluidShapes.fluidLiquid, 2000))
                .duration(5 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(mixerNonCellRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.TungstenCarbide, Shapes.foil, 16),
                    MaterialLibAPI.getStack(Materials.Lead, Shapes.foil, 16))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.PrismaticNaquadahCompositeSlurry, FluidShapes.fluidLiquid, 8000))
                .itemOutputs(ItemList.Radiation_Proof_Prismatic_Naquadah_Composite_Sheet.get(16))
                .duration(16 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(chemicalDehydratorNonCellRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Netherite, Shapes.foil, 4),
                    ItemList.Radiation_Proof_Prismatic_Naquadah_Composite_Sheet.get(16))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Manyullyn, FluidShapes.fluidMolten, 1152))
                .itemOutputs(ItemList.Naquarite_Universal_Insulator_Foil.get(8))
                .duration(24 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(formingPressRecipes);
        }

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.NetherAir, FluidShapes.fluidLiquid, 10_000))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.NitrogenDioxide, FluidShapes.fluidGas, 1_400),
                MaterialLibAPI.getFluidStack(Materials.SulfurDioxide, FluidShapes.fluidGas, 3_800),
                MaterialLibAPI.getFluidStack(Materials.SulfurTrioxide, FluidShapes.fluidGas, 2_100))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(centrifugeNonCellRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.NetherAir, FluidShapes.fluidLiquid, 1_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.NetherSemiFluid, FluidShapes.fluidLiquid, 100))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(vacuumFreezerRecipes);

        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.NetherSemiFluid, FluidShapes.fluidLiquid, 100_000))
            .itemOutputs(ItemList.Heavy_Hellish_Mud.get(8))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.NefariousGas, FluidShapes.fluidLiquid, 8_000),
                new FluidStack(GTPPFluids.CoalGas, 16_000),
                new FluidStack(GTPPFluids.Anthracene, 66_000),
                MaterialLibAPI.getFluidStack(Materials.SulfurTrioxide, FluidShapes.fluidGas, 210_000),
                MaterialLibAPI.getFluidStack(Materials.SulfurDioxide, FluidShapes.fluidGas, 380_000),
                MaterialLibAPI.getFluidStack(Materials.NitrogenDioxide, FluidShapes.fluidGas, 140_000),
                MaterialLibAPI.getFluidStack(Materials.Neon, FluidShapes.fluidLiquid, 36_000))
            .duration(24 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(distillationTowerRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Grade1PurifiedWater, FluidShapes.fluidLiquid, 4_000),
                MaterialLibAPI.getFluidStack(Materials.NefariousGas, FluidShapes.fluidLiquid, 16_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.NefariousOil, FluidShapes.fluidLiquid, 12_000))
            .duration(26 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(crackingRecipes);

        GTValues.RA.stdBuilder()
            .circuit(1)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Grade2PurifiedWater, FluidShapes.fluidLiquid, 1_000),
                MaterialLibAPI.getFluidStack(Materials.NefariousGas, FluidShapes.fluidLiquid, 16_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.NefariousOil, FluidShapes.fluidLiquid, 18_000))
            .duration(6 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(crackingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Heavy_Hellish_Mud.get(32))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PoorNetherWaste, FluidShapes.fluidLiquid, 16_000))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.RichNetherWaste, FluidShapes.fluidLiquid, 16_000))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(mixerRecipes);

        if (EtFuturumRequiem.isModLoaded()) {
            if (ThaumicTinkerer.isModLoaded()) {
                GTValues.RA.stdBuilder()
                    .itemInputs(
                        GregtechItemList.TripleCompressedNetherrack.get(1),
                        getModItem(ThaumicTinkerer.ID, "kamiResource", 64, 6, missing))
                    .itemOutputs(getModItem(EtFuturumRequiem.ID, "ancient_debris", 1))
                    .duration(1 * TICKS)
                    .eut(TierEU.RECIPE_UEV)
                    .addTo(electricImplosionCompressorRecipes);
            }

            GTValues.RA.stdBuilder()
                .itemInputs(getModItem(EtFuturumRequiem.ID, "netherite_scrap", 3, missing))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.NefariousOil, FluidShapes.fluidLiquid, 16_000))
                .itemOutputs(getModItem(EtFuturumRequiem.ID, "ancient_debris", 1))
                .duration(1 * TICKS)
                .eut(TierEU.RECIPE_UEV)
                .addTo(electricImplosionCompressorRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(getModItem(EtFuturumRequiem.ID, "ancient_debris", 1, missing))
                .itemOutputs(
                    getModItem(EtFuturumRequiem.ID, "netherite_scrap", 1, missing),
                    getModItem(EtFuturumRequiem.ID, "netherite_scrap", 1, missing))
                .outputChances(10000, 2500)
                .duration(27 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(hammerRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(getModItem(EtFuturumRequiem.ID, "netherite_scrap", 1, missing))
                .fluidInputs(GTUtility.getLava(100))
                .itemOutputs(ItemList.Hot_Netherite_Scrap.get(1))
                .duration(25 * SECONDS)
                .eut(TierEU.RECIPE_MV)
                .addTo(chemicalBathRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hot_Netherite_Scrap.get(2))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.RichNetherWaste, FluidShapes.fluidLiquid, 2_000))
                .itemOutputs(
                    ItemList.Netherite_Scrap_Seed.get(1),
                    getModItem(EtFuturumRequiem.ID, "netherite_scrap", 2, missing))
                .outputChances(1000, 10000)
                .duration(60 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(autoclaveRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(ItemList.Hot_Netherite_Scrap.get(16), ItemList.Heavy_Hellish_Mud.get(16))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PoorNetherWaste, FluidShapes.fluidLiquid, 8_000))
                .itemOutputs(
                    ItemList.Brittle_Netherite_Scrap.get(3),
                    getModItem(EtFuturumRequiem.ID, "netherite_scrap", 16, missing))
                .duration(10 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(chemicalBathRecipes);
        }

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Netherite_Scrap_Seed.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.PoorNetherWaste, FluidShapes.fluidLiquid, 16_000))
            .itemOutputs(ItemList.Brittle_Netherite_Scrap.get(3), ItemList.Netherite_Scrap_Seed.get(1))
            .outputChances(5000, 5000)
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(chemicalBathRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Brittle_Netherite_Scrap.get(1))
            .itemOutputs(ItemList.Netherite_Nanoparticles.get(1))
            .duration(16 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(maceratorRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Netherite_Nanoparticles.get(1))
            .circuit(1)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.HellishMetal, FluidShapes.fluidMolten, INGOTS))
            .itemOutputs(ItemList.Intensely_Bonded_Netherite_Nanoparticles.get(1))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Thaumium, FluidShapes.fluidMolten, 2 * NUGGETS))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .metadata(COIL_HEAT, 7500)
            .addTo(blastFurnaceRecipes);

        if (Forestry.isModLoaded()) {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemList.Netherite_Nanoparticles.get(1),
                    GTBees.combs.getStackForType(CombType.NETHERITE, 8))
                .circuit(2)
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.HellishMetal, FluidShapes.fluidMolten, INGOTS))
                .itemOutputs(ItemList.Intensely_Bonded_Netherite_Nanoparticles.get(2))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Thaumium, FluidShapes.fluidMolten, 2 * NUGGETS))
                .duration(15 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .metadata(COIL_HEAT, 7500)
                .addTo(blastFurnaceRecipes);
        }

        NetheriteRecipes.addNetheriteParts();
    }

    private static void addNetheriteParts() {
        addNetheritePartRecipe(Shapes.ingot, 1, 1);
        addNetheritePartRecipe(Shapes.plate, 1, 1);
        addNetheritePartRecipe(Shapes.plateDouble, 1, 2);
        addNetheritePartRecipe(Shapes.plateDense, 1, 9);
        addNetheritePartRecipe(Shapes.stick, 2, 1);
        addNetheritePartRecipe(Shapes.round, 9, 1);
        addNetheritePartRecipe(Shapes.bolt, 8, 1);
        addNetheritePartRecipe(Shapes.screw, 8, 1);
        addNetheritePartRecipe(Shapes.ring, 4, 1);
        addNetheritePartRecipe(Shapes.foil, 4, 1);
        addNetheritePartRecipe(Shapes.itemCasing, 2, 1);
        addNetheritePartRecipe(Shapes.gearGtSmall, 1, 1);
        addNetheritePartRecipe(Shapes.rotor, 1, 5);
        addNetheritePartRecipe(Shapes.stickLong, 1, 1);
        addNetheritePartRecipe(Shapes.gearGt, 1, 4);
        if (EtFuturumRequiem.isModLoaded()) {
            addNetheritePartRecipe(
                MaterialLibAPI.getStack(Materials.InfusedGold, BlockShapes.block, 1),
                getModItem(EtFuturumRequiem.ID, "netherite_block", 1, missing),
                9);
        }

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Netherite, Shapes.stick, 4))
            .circuit(4)
            .itemOutputs(MaterialLibAPI.getStack(Materials.Netherite, TEBlockShapes.frameGt, 1))
            .duration(3 * SECONDS + 4 * TICKS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Netherite, Shapes.plate, 64))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Netherite, Shapes.plateSuperdense, 1))
            .duration(500 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .metadata(COMPRESSION_TIER, 1)
            .addTo(compressorRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Netherite, Shapes.dust, 2))
            .itemOutputs(
                MaterialLibAPI.getStack(Materials.InfusedGold, Shapes.dust, 1),
                ItemList.Netherite_Nanoparticles.get(1))
            .duration(23 * SECONDS + 8 * TICKS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(centrifugeRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(MaterialLibAPI.getStack(Materials.Netherite, Shapes.ingot, 1))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Netherite, Shapes.dust, 1))
            .duration(4 * SECONDS + 18 * TICKS)
            .eut(TierEU.RECIPE_LV)
            .addTo(maceratorRecipes);

        if (EtFuturumRequiem.isModLoaded()) {

            GTValues.RA.stdBuilder()
                .itemInputs(getModItem(EtFuturumRequiem.ID, "netherite_block", 3, missing))
                .itemOutputs(getModItem(EtFuturumRequiem.ID, "netherite_stairs", 4, missing))
                .duration(1 * HOURS)
                .eut(TierEU.RECIPE_IV)
                .addTo(cutterRecipes);
        }

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.InfusedGold, Shapes.plateDense, 8),
                ItemList.Intensely_Bonded_Netherite_Nanoparticles.get(36))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Netherite, Shapes.plateDense, 1))
            .fluidInputs(new FluidStack(GTPPFluids.Pyrotheum, 128_000))
            .duration(180 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .metadata(COIL_HEAT, 7600)
            .addTo(blastFurnaceRecipes);
    }

    private static void addNetheritePartRecipe(Shape shape, int multiplier, int inverseMultiplier) {

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.InfusedGold, shape, multiplier),
                ItemList.Intensely_Bonded_Netherite_Nanoparticles.get(inverseMultiplier))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Netherite, shape, multiplier))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Boron, FluidShapes.fluidPlasma, (int) (2 * inverseMultiplier)))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.Boron, FluidShapes.fluidMolten, (int) (2 * inverseMultiplier)))
            .duration(4 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(arcFurnaceRecipes);

    }

    private static void addNetheritePartRecipe(ItemStack inputStack, ItemStack outputStack, int inverseMultiplier) {

        GTValues.RA.stdBuilder()
            .itemInputs(inputStack, ItemList.Intensely_Bonded_Netherite_Nanoparticles.get(inverseMultiplier))
            .itemOutputs(outputStack)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Boron, FluidShapes.fluidPlasma, (int) (2 * inverseMultiplier)))
            .fluidOutputs(
                MaterialLibAPI.getFluidStack(Materials.Boron, FluidShapes.fluidMolten, (int) (2 * inverseMultiplier)))
            .duration(4 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(arcFurnaceRecipes);

    }
}
