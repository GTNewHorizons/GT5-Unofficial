package kubatech.loaders;

import static gregtech.api.enums.Mods.AdvancedSolarPanel;
import static gregtech.api.enums.Mods.DraconicEvolution;
import static gregtech.api.enums.Mods.ElectroMagicTools;
import static gregtech.api.enums.Mods.NewHorizonsCoreMod;
import static gregtech.api.enums.Mods.SuperSolarPanels;
import static gregtech.api.enums.Mods.Witchery;
import static gregtech.api.recipe.RecipeMaps.assemblerRecipes;
import static gregtech.api.recipe.RecipeMaps.mixerRecipes;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.STACKS;
import static gregtech.api.util.GTRecipeConstants.DEFC_CASING_TIER;
import static kubatech.api.gui.KubaTechUITextures.SLOT_FUSION_CRAFTER;

import java.util.Arrays;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Mods;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.enums.materials.TEBlockShapes;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.nei.formatter.SimpleSpecialValueFormatter;
import gtPlusPlus.xmod.forestry.bees.handler.GTPPCombType;

public class DEFCRecipes {

    public static final RecipeMap<RecipeMapBackend> fusionCraftingRecipes = RecipeMapBuilder
        .of("kubatech.defusioncrafter")
        .maxIO(9, 1, 1, 1)
        .minInputs(1, 0)
        .neiSpecialInfoFormatter(new SimpleSpecialValueFormatter("kubatech.defusioncrafter.tier"))
        .slotOverlays((index, isFluid, isOutput, isSpecial) -> !isFluid && !isOutput ? SLOT_FUSION_CRAFTER : null)
        .build();

    public static void addRecipes() {

        // Dragonblood recipe for magics haters
        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.dragon_egg, 1),
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64),
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Radon, FluidShapes.fluidPlasma, INGOTS))
            .itemOutputs(MaterialLibAPI.getStack(Materials.Ash, Shapes.dust, 8))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dragonblood, FluidShapes.fluidMolten, 288))
            .eut(TierEU.RECIPE_UHV)
            .duration(2100 * SECONDS)
            .addTo(mixerRecipes);

        // Casings

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.frameGt, 6),
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plateDense, 6))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, 8 * INGOTS))
            .itemOutputs(kubatech.api.enums.ItemList.DEFCCasingBase.get(1))
            .eut(TierEU.RECIPE_UV)
            .duration(30 * SECONDS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "BloodyIchorium", 1, 0),
                MaterialLibAPI.getStack(Materials.Osmiridium, Shapes.plateDense, 6))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, 8 * INGOTS))
            .itemOutputs(kubatech.api.enums.ItemList.DEFCCasingT1.get(1))
            .eut(TierEU.RECIPE_UV)
            .duration(30 * SECONDS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                kubatech.api.enums.ItemList.DEFCCasingT1.get(1),
                MaterialLibAPI.getStack(Materials.Draconium, Shapes.plateDense, 6),
                GTModHandler.getModItem(DraconicEvolution.ID, "draconicCore", 1, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, 16 * INGOTS))
            .itemOutputs(kubatech.api.enums.ItemList.DEFCCasingT2.get(1))
            .eut(TierEU.RECIPE_UV)
            .duration(30 * SECONDS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                kubatech.api.enums.ItemList.DEFCCasingT2.get(1),
                MaterialLibAPI.getStack(Materials.CosmicNeutronium, Shapes.plateDense, 6),
                GTModHandler.getModItem(DraconicEvolution.ID, "wyvernCore", 2, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, 32 * INGOTS))
            .itemOutputs(kubatech.api.enums.ItemList.DEFCCasingT3.get(1))
            .eut(TierEU.RECIPE_UHV)
            .duration(30 * SECONDS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                kubatech.api.enums.ItemList.DEFCCasingT3.get(1),
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.plateDense, 6),
                GTModHandler.getModItem(DraconicEvolution.ID, "awakenedCore", 3, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, STACKS))
            .itemOutputs(kubatech.api.enums.ItemList.DEFCCasingT4.get(1))
            .eut(TierEU.RECIPE_UEV)
            .duration(30 * SECONDS)
            .addTo(assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(
                kubatech.api.enums.ItemList.DEFCCasingT4.get(1),
                MaterialLibAPI.getStack(Materials.Infinity, Shapes.plateDense, 6),
                GTModHandler.getModItem(DraconicEvolution.ID, "chaoticCore", 4, 0))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Void, FluidShapes.fluidMolten, 18432))
            .itemOutputs(kubatech.api.enums.ItemList.DEFCCasingT5.get(1))
            .eut(TierEU.RECIPE_UIV)
            .duration(30 * SECONDS)
            .addTo(assemblerRecipes);

        fusionRecipes();
        conversionRecipes();
    }

    private static final Item EMTItems = GameRegistry.findItem(ElectroMagicTools.ID, "EMTItems");

    private static void addOldHiddenRecipe(GTRecipe recipe) {
        if (!ElectroMagicTools.isModLoaded()) return;
        recipe = recipe.copy();
        recipe.mInputs = Arrays.stream(recipe.mInputs)
            .map(i -> {
                if (i != null && i.getItem() == ItemLoader.kubaitems) {
                    return new ItemStack(
                        EMTItems,
                        0,
                        16 + (i.getItemDamage() - kubatech.api.enums.ItemList.DEFCDraconicSchematic.get(1)
                            .getItemDamage()));
                } else return i;
            })
            .toArray(ItemStack[]::new);
        recipe.mHidden = true;
        fusionCraftingRecipes.add(recipe);
    }

    private static void conversionRecipes() {
        if (!ElectroMagicTools.isModLoaded()) return;
        GameRegistry.addShapelessRecipe(
            kubatech.api.enums.ItemList.DEFCDraconicSchematic.get(1),
            new ItemStack(EMTItems, 1, 16));
        GameRegistry
            .addShapelessRecipe(kubatech.api.enums.ItemList.DEFCWyvernSchematic.get(1), new ItemStack(EMTItems, 1, 17));
        GameRegistry.addShapelessRecipe(
            kubatech.api.enums.ItemList.DEFCAwakenedSchematic.get(1),
            new ItemStack(EMTItems, 1, 18));
        GameRegistry.addShapelessRecipe(
            kubatech.api.enums.ItemList.DEFCChaoticSchematic.get(1),
            new ItemStack(EMTItems, 1, 19));
    }

    private static void fusionRecipes() {
        // CORES

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Osmiridium, Shapes.plate, 4),
                MaterialLibAPI.getStack(Materials.Ichorium, Shapes.plate, 1),
                ItemList.QuantumEye.get(1L),
                kubatech.api.enums.ItemList.DEFCDraconicSchematic.get(0L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Sunnarium, FluidShapes.fluidMolten, 10 * INGOTS))
            .itemOutputs(GTModHandler.getModItem(DraconicEvolution.ID, "draconicCore", 1, 0))
            .eut(TierEU.RECIPE_UV)
            .duration(400)
            .metadata(DEFC_CASING_TIER, 1)
            .addTo(fusionCraftingRecipes)
            .forEach(DEFCRecipes::addOldHiddenRecipe);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Draconium, Shapes.plate, 8),
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 4),
                GTModHandler.getModItem(DraconicEvolution.ID, "draconicCore", 4, 0),
                ItemList.QuantumStar.get(1L),
                kubatech.api.enums.ItemList.DEFCWyvernSchematic.get(0L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 10 * INGOTS))
            .itemOutputs(GTModHandler.getModItem(DraconicEvolution.ID, "wyvernCore", 1, 0))
            .eut(TierEU.RECIPE_UHV)
            .duration(800)
            .metadata(DEFC_CASING_TIER, 2)
            .addTo(fusionCraftingRecipes)
            .forEach(DEFCRecipes::addOldHiddenRecipe);

        if (Mods.SuperSolarPanels.isModLoaded()) {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.plate, 12),
                    MaterialLibAPI.getStack(Materials.Draconium, Shapes.plate, 4),
                    GTModHandler.getModItem(DraconicEvolution.ID, "wyvernCore", 4, 0),
                    GTModHandler.getModItem(SuperSolarPanels.ID, "enderquantumcomponent", 1, 0),
                    kubatech.api.enums.ItemList.DEFCAwakenedSchematic.get(0L))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 10 * INGOTS))
                .itemOutputs(GTModHandler.getModItem(DraconicEvolution.ID, "awakenedCore", 1, 0))
                .eut(TierEU.RECIPE_UEV)
                .duration(1600)
                .metadata(DEFC_CASING_TIER, 3)
                .addTo(fusionCraftingRecipes)
                .forEach(DEFCRecipes::addOldHiddenRecipe);
        } else {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.plate, 12),
                    MaterialLibAPI.getStack(Materials.Draconium, Shapes.plate, 4),
                    GTModHandler.getModItem(DraconicEvolution.ID, "wyvernCore", 4, 0),
                    GTModHandler.getModItem(NewHorizonsCoreMod.ID, "ManyullynCrystal", 1, 0),
                    kubatech.api.enums.ItemList.DEFCAwakenedSchematic.get(0L))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 10 * INGOTS))
                .itemOutputs(GTModHandler.getModItem(DraconicEvolution.ID, "awakenedCore", 1, 0))
                .eut(TierEU.RECIPE_UEV)
                .duration(1600)
                .metadata(DEFC_CASING_TIER, 3)
                .addTo(fusionCraftingRecipes)
                .forEach(DEFCRecipes::addOldHiddenRecipe);
        }

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.plate, 16),
                MaterialLibAPI.getStack(Materials.BlackPlutonium, Shapes.plate, 4),
                GTModHandler.getModItem(DraconicEvolution.ID, "awakenedCore", 4, 0),
                GTModHandler.getModItem(DraconicEvolution.ID, "chaosFragment", 2, 2),
                kubatech.api.enums.ItemList.DEFCChaoticSchematic.get(0L))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 10 * INGOTS))
            .itemOutputs(GTModHandler.getModItem(DraconicEvolution.ID, "chaoticCore", 1, 0))
            .eut(24_000_000)
            .duration(3200)
            .metadata(DEFC_CASING_TIER, 4)
            .addTo(fusionCraftingRecipes)
            .forEach(DEFCRecipes::addOldHiddenRecipe);

        // ENERGY CORES

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.Draconium, Shapes.plate, 8),
                MaterialLibAPI.getStack(Materials.StellarAlloy, Shapes.plate, 4),
                GTModHandler.getModItem(AdvancedSolarPanel.ID, "asp_crafting_items", 4, 1),
                GTModHandler.getModItem(DraconicEvolution.ID, "draconicCore", 1, 0),
                kubatech.api.enums.ItemList.DEFCWyvernSchematic.get(0L))
            .itemOutputs(GTModHandler.getModItem(DraconicEvolution.ID, "draconiumEnergyCore", 1, 0))
            .eut(TierEU.RECIPE_UV)
            .duration(1000)
            .metadata(DEFC_CASING_TIER, 2)
            .addTo(fusionCraftingRecipes)
            .forEach(DEFCRecipes::addOldHiddenRecipe);

        GTValues.RA.stdBuilder()
            .itemInputs(
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.plate, 8),
                GTModHandler.getModItem(DraconicEvolution.ID, "draconiumEnergyCore", 4, 0),
                GTModHandler.getModItem(AdvancedSolarPanel.ID, "asp_crafting_items", 4, 4),
                GTModHandler.getModItem(DraconicEvolution.ID, "wyvernCore", 1, 0),
                kubatech.api.enums.ItemList.DEFCAwakenedSchematic.get(0L))
            .itemOutputs(GTModHandler.getModItem(DraconicEvolution.ID, "draconiumEnergyCore", 1, 1))
            .eut(TierEU.RECIPE_UHV)
            .duration(2000)
            .metadata(DEFC_CASING_TIER, 3)
            .addTo(fusionCraftingRecipes)
            .forEach(DEFCRecipes::addOldHiddenRecipe);

        // Dragon Blood
        // radon plasma
        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.dragon_egg, 0),
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64))
            .circuit(1)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Radon, FluidShapes.fluidPlasma, INGOTS))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dragonblood, FluidShapes.fluidMolten, 288))
            .eut(TierEU.RECIPE_UHV)
            .duration(210 * SECONDS)
            .metadata(DEFC_CASING_TIER, 2)
            .addTo(fusionCraftingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.dragon_egg, 0),
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64),
                GTPPCombType.DRAGONBLOOD.getStackForType(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Radon, FluidShapes.fluidPlasma, 216))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dragonblood, FluidShapes.fluidMolten, 432))
            .eut(TierEU.RECIPE_UHV)
            .duration(140 * SECONDS)
            .metadata(DEFC_CASING_TIER, 2)
            .addTo(fusionCraftingRecipes);

        // orikalkum plasma
        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.dragon_egg, 0),
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64))
            .circuit(1)
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Orikalkum, FluidShapes.fluidPlasma, INGOTS))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dragonblood, FluidShapes.fluidMolten, 288))
            .eut(TierEU.RECIPE_UHV)
            .duration(150 * SECONDS)
            .metadata(DEFC_CASING_TIER, 2)
            .addTo(fusionCraftingRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.dragon_egg, 0),
                MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64),
                GTPPCombType.DRAGONBLOOD.getStackForType(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Orikalkum, FluidShapes.fluidPlasma, 216))
            .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dragonblood, FluidShapes.fluidMolten, 432))
            .eut(TierEU.RECIPE_UHV)
            .duration(100 * SECONDS)
            .metadata(DEFC_CASING_TIER, 2)
            .addTo(fusionCraftingRecipes);

        if (Witchery.isModLoaded()) {
            // radon plasma
            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTModHandler.getModItem(Witchery.ID, "infinityegg", 0),
                    MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64))
                .circuit(1)
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Radon, FluidShapes.fluidPlasma, 72))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dragonblood, FluidShapes.fluidMolten, 432))
                .eut(TierEU.RECIPE_UHV)
                .duration(180 * SECONDS)
                .metadata(DEFC_CASING_TIER, 2)
                .addTo(fusionCraftingRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTModHandler.getModItem(Witchery.ID, "infinityegg", 0),
                    MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64),
                    GTPPCombType.DRAGONBLOOD.getStackForType(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Radon, FluidShapes.fluidPlasma, 108))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dragonblood, FluidShapes.fluidMolten, 648))
                .eut(TierEU.RECIPE_UHV)
                .duration(120 * SECONDS)
                .metadata(DEFC_CASING_TIER, 2)
                .addTo(fusionCraftingRecipes);

            // orikalkum plasma
            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTModHandler.getModItem(Witchery.ID, "infinityegg", 0),
                    MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64))
                .circuit(1)
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Orikalkum, FluidShapes.fluidPlasma, 72))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dragonblood, FluidShapes.fluidMolten, 432))
                .eut(TierEU.RECIPE_UHV)
                .duration(125 * SECONDS)
                .metadata(DEFC_CASING_TIER, 2)
                .addTo(fusionCraftingRecipes);

            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTModHandler.getModItem(Witchery.ID, "infinityegg", 0),
                    MaterialLibAPI.getStack(Materials.DraconiumAwakened, Shapes.dust, 64),
                    GTPPCombType.DRAGONBLOOD.getStackForType(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Orikalkum, FluidShapes.fluidPlasma, 108))
                .fluidOutputs(MaterialLibAPI.getFluidStack(Materials.Dragonblood, FluidShapes.fluidMolten, 648))
                .eut(TierEU.RECIPE_UHV)
                .duration(85 * SECONDS)
                .metadata(DEFC_CASING_TIER, 2)
                .addTo(fusionCraftingRecipes);

        }
    }
}
