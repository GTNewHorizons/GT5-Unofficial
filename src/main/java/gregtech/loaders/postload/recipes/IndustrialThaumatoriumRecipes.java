package gregtech.loaders.postload.recipes;

import static gregtech.api.enums.GTValues.VP;
import static gregtech.api.enums.VoltageIndex.HV;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import goodgenerator.loader.Loaders;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe.GTRecipe_WithAlt;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.MTEEssentiaInputHatch;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.api.research.ResearchPage;
import thaumcraft.common.config.ConfigBlocks;

public class IndustrialThaumatoriumRecipes {

    public static final int BASE_DURATION_TICKS = 120;

    public static final RecipeMap<RecipeMapBackend> thaumatoriumRecipes = RecipeMapBuilder
        .of("gt.recipe.industrial_thaumatorium")
        .maxIO(12, 1, 0, 0)
        .build();

    public static class CrucibleRecipeInfo {

        private ItemStack[] catalysts;
        public int circuitID;
        public AspectList aspects;
        public ItemStack output;
        public String researchKey;

        public boolean matchesCatalyst(ItemStack input) {
            for (ItemStack catalyst : catalysts) {
                if (ThaumcraftApiHelper.itemMatches(catalyst, input, false)) return true;
            }
            return false;
        }

        private boolean sharesCatalyst(CrucibleRecipeInfo other) {
            for (ItemStack catalyst : catalysts) {
                for (ItemStack alternative : other.catalysts) {
                    if (GTUtility.areStacksEqual(catalyst, alternative, true)) return true;
                }
            }
            return false;
        }
    }

    public static final List<CrucibleRecipeInfo> CRUCIBLE_RECIPES = new ArrayList<>();

    public static void init() {
        if (Mods.ThaumicEnergistics.isModLoaded()) {
            thaumicenergistics.api.ThEApi.instance()
                .transportPermissions()
                .addAspectContainerTileToBothPermissions(MTEEssentiaInputHatch.class, MTEEssentiaInputHatch.CAPACITY);
        }
        initMachineRecipes();
    }

    private static void initMachineRecipes() {
        AspectList thaumatoriumAspects = new AspectList().add(Aspect.MECHANISM, 256)
            .add(Aspect.MAGIC, 256)
            .add(Aspect.FIRE, 256)
            .add(Aspect.WATER, 256)
            .add(Aspect.ORDER, 256)
            .add(Aspect.EXCHANGE, 256);

        ItemStack circuitIV = GTOreDictUnificator.get(OrePrefixes.circuit, Materials.IV, 1L);
        ItemStack rotorKnightmetal = GTOreDictUnificator.get(OrePrefixes.rotor, Materials.Knightmetal, 1L);
        ItemStack mnemonicMatrix = new ItemStack(ConfigBlocks.blockMetalDevice, 1, 12);

        ItemStack[] thaumatoriumItems = new ItemStack[] { circuitIV, circuitIV, circuitIV, circuitIV,
            new ItemStack(ConfigBlocks.blockMetalDevice, 1, 0), ItemList.Electric_Pump_IV.get(1), rotorKnightmetal,
            new ItemStack(ConfigBlocks.blockCrystal, 1, 2), new ItemStack(ConfigBlocks.blockStoneDevice, 1, 12),
            mnemonicMatrix, mnemonicMatrix, mnemonicMatrix, mnemonicMatrix };

        InfusionRecipe controllerRecipe = ThaumcraftApi.addInfusionCraftingRecipe(
            "RESEARCH_INDUSTRIAL_THAUMATORIUM",
            ItemList.IndustrialThaumatorium.get(1),
            20,
            thaumatoriumAspects,
            ItemList.Casing_Pipe_TungstenSteel.get(1),
            thaumatoriumItems);

        AspectList hatchAspects = new AspectList().add(Aspect.MECHANISM, 64)
            .add(Aspect.WATER, 128)
            .add(Aspect.VOID, 32)
            .add(Aspect.ORDER, 32);

        ItemStack[] hatchItems = new ItemStack[] { new ItemStack(ConfigBlocks.blockTube, 1, 0),
            new ItemStack(Loaders.magicCasing), new ItemStack(ConfigBlocks.blockTube, 1, 1),
            ItemList.Electric_Pump_HV.get(1) };

        InfusionRecipe hatchRecipe = ThaumcraftApi.addInfusionCraftingRecipe(
            "RESEARCH_INDUSTRIAL_THAUMATORIUM",
            ItemList.EssentiaInputHatch.get(1),
            6,
            hatchAspects,
            ItemList.Hatch_Output_HV.get(1),
            hatchItems);

        AspectList researchAspects = new AspectList().add(Aspect.MECHANISM, 5)
            .add(Aspect.MAGIC, 5)
            .add(Aspect.CRAFT, 4)
            .add(Aspect.WATER, 4)
            .add(Aspect.FIRE, 4)
            .add(Aspect.ORDER, 4);

        ResearchItem thaumatoriumResearch = new ResearchItem(
            "RESEARCH_INDUSTRIAL_THAUMATORIUM",
            "ARTIFICE",
            researchAspects,
            -19,
            3,
            5,
            ItemList.IndustrialThaumatorium.get(1));

        thaumatoriumResearch.setParents("ESSENTIA_SMELTERY");

        thaumatoriumResearch.setPages(
            new ResearchPage("tc.research_page.RESEARCH_INDUSTRIAL_THAUMATORIUM.1"),
            new ResearchPage(controllerRecipe),
            new ResearchPage(hatchRecipe));

        thaumatoriumResearch.registerResearchItem();
    }

    public static void loadRecipesFromThaumcraft() {
        CRUCIBLE_RECIPES.clear();
        ItemStack aspectItem = null;
        if (Mods.AspectRecipeIndex.isModLoaded()) {
            aspectItem = GTModHandler.getModItem(Mods.AspectRecipeIndex.ID, "itemAspect", 1);
            if (aspectItem == null) aspectItem = GTModHandler.getModItem(Mods.AspectRecipeIndex.ID, "aspect", 1);
        }

        for (Object obj : ThaumcraftApi.getCraftingRecipes()) {
            if (!(obj instanceof CrucibleRecipe recipe) || recipe.getRecipeOutput() == null) {
                continue;
            }

            List<ItemStack> catalysts = new ArrayList<>();
            if (recipe.catalyst instanceof ItemStack catalyst) {
                catalysts.add(catalyst.copy());
            } else if (recipe.catalyst instanceof List<?>alternatives) {
                for (Object alternative : alternatives) {
                    if (alternative instanceof ItemStack catalyst) catalysts.add(catalyst.copy());
                }
            }
            if (catalysts.isEmpty()) continue;

            CrucibleRecipeInfo info = new CrucibleRecipeInfo();
            info.catalysts = catalysts.toArray(new ItemStack[0]);
            info.aspects = recipe.aspects.copy();
            info.output = recipe.getRecipeOutput()
                .copy();
            info.researchKey = recipe.key;
            CRUCIBLE_RECIPES.add(info);
        }

        for (CrucibleRecipeInfo info : CRUCIBLE_RECIPES) {
            BitSet circuits = new BitSet();
            boolean sharesCatalyst = false;
            for (CrucibleRecipeInfo other : CRUCIBLE_RECIPES) {
                if (other == info || !info.sharesCatalyst(other)) continue;
                sharesCatalyst = true;
                circuits.set(other.circuitID);
            }
            int circuitID = sharesCatalyst ? circuits.nextClearBit(1) : 0;
            info.circuitID = circuitID;

            List<ItemStack> neiInputs = new ArrayList<>();
            neiInputs.add(info.catalysts[0].copy());
            if (circuitID > 0) neiInputs.add(GTUtility.getIntegratedCircuit(circuitID));

            for (Map.Entry<Aspect, Integer> entry : info.aspects.aspects.entrySet()) {
                if (aspectItem != null && entry.getKey() != null) {
                    ItemStack s = new ItemStack(aspectItem.getItem(), entry.getValue(), 0);
                    NBTTagCompound nbt = new NBTTagCompound();
                    nbt.setString(
                        "Aspect",
                        entry.getKey()
                            .getTag());
                    s.setTagCompound(nbt);
                    neiInputs.add(s);
                }
            }
            ItemStack[][] alternatives = new ItemStack[neiInputs.size()][];
            alternatives[0] = info.catalysts;
            thaumatoriumRecipes.addRecipe(
                new GTRecipe_WithAlt(
                    false,
                    neiInputs.toArray(new ItemStack[0]),
                    new ItemStack[] { info.output },
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    BASE_DURATION_TICKS,
                    (int) VP[HV],
                    0,
                    alternatives,
                    null));
        }
    }
}
