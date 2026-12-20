package tectech.recipe;

import static gregtech.api.recipe.RecipeMaps.assemblylineVisualRecipes;
import static gregtech.api.util.GTRecipeConstants.RESEARCH_STATION_DATA;
import static tectech.recipe.TecTechRecipeMaps.researchStationFakeRecipes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Variants;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.RecipeAdder;
import tectech.TecTech;
import tectech.thing.CustomItemList;

public class TTRecipeAdder extends RecipeAdder {

    @Deprecated
    public static boolean addResearchableAssemblylineRecipe(ItemStack aResearchItem, int totalComputationRequired,
        int computationRequiredPerSec, int researchEUt, int researchAmperage, ItemStack[] aInputs,
        FluidStack[] aFluidInputs, ItemStack aOutput, int assDuration, int assEUt) {
        return addResearchableAssemblylineRecipeLong(
            aResearchItem,
            totalComputationRequired,
            computationRequiredPerSec,
            researchEUt,
            researchAmperage,
            aInputs,
            aFluidInputs,
            aOutput,
            assDuration,
            assEUt);
    }

    @Deprecated
    public static boolean addResearchableAssemblylineRecipe(ItemStack aResearchItem, int totalComputationRequired,
        int computationRequiredPerSec, int researchEUt, int researchAmperage, ItemStack[] aInputs,
        FluidStack[] aFluidInputs, ItemStack aOutput, int assDuration, int assEUt, Variants... variants) {
        if (Variants.checkIfActive(variants)) {
            return false;
        }
        return addResearchableAssemblylineRecipeLong(
            aResearchItem,
            totalComputationRequired,
            computationRequiredPerSec,
            researchEUt,
            researchAmperage,
            aInputs,
            aFluidInputs,
            aOutput,
            assDuration,
            assEUt);
    }

    @Deprecated
    public static boolean addResearchableAssemblylineRecipeLong(ItemStack aResearchItem, long totalComputationRequired,
        long computationRequiredPerSec, int researchEUt, int researchAmperage, ItemStack[] aInputs,
        FluidStack[] aFluidInputs, ItemStack aOutput, int assDuration, int assEUt) {
        if (aInputs == null) {
            aInputs = GTValues.emptyItemStackArray;
        }
        if (aFluidInputs == null) {
            aFluidInputs = GTValues.emptyFluidStackArray;
        }
        if (aResearchItem == null || totalComputationRequired <= 0 || aOutput == null || aInputs.length > 16) {
            return false;
        }
        for (ItemStack tItem : aInputs) {
            if (tItem == null) {
                TecTech.LOGGER.error(
                    "addResearchableAssemblingLineRecipe {} --> {} there is some null item in that recipe",
                    aResearchItem.getDisplayName(),
                    aOutput.getUnlocalizedName());
            }
        }
        researchAmperage = GTUtility.clamp(researchAmperage, 1, Short.MAX_VALUE);
        computationRequiredPerSec = GTUtility.clamp(computationRequiredPerSec, 1, (~0L) >>> 16);

        GTRecipe.RecipeAssemblyLine recipeGT = new GTRecipe.RecipeAssemblyLine(
            CustomItemList.UnusedStuff.get(1),
            GTUtility.safeInt(totalComputationRequired / computationRequiredPerSec),
            0,
            aInputs,
            aFluidInputs,
            aOutput,
            assDuration,
            assEUt);
        TecTechRecipeMaps.TTResearchStationALRecipe recipeTT = new TecTechRecipeMaps.TTResearchStationALRecipe(
            aResearchItem,
            GTUtility.safeInt(totalComputationRequired / computationRequiredPerSec),
            0,
            aInputs,
            aFluidInputs,
            aOutput,
            assDuration,
            researchEUt,
            totalComputationRequired,
            researchAmperage,
            computationRequiredPerSec);
        GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes.add(recipeGT);
        TecTechRecipeMaps.researchableALRecipeList.add(recipeTT);

        GTValues.RA.stdBuilder()
            .itemInputs(aResearchItem)
            .itemOutputs(GTUtility.copyAmount(1, aOutput))
            .special(recipeGT.newDataStickForNEI("Writes Research result", 1))
            .duration(totalComputationRequired)
            .eut(researchEUt)
            .metadata(RESEARCH_STATION_DATA, researchAmperage | computationRequiredPerSec << 16)
            .ignoreCollision()
            .fake()
            .addTo(researchStationFakeRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(aInputs)
            .itemOutputs(aOutput)
            .fluidInputs(aFluidInputs)
            .special(recipeGT.newDataStickForNEI("Reads Research result", 0))
            .duration(assDuration)
            .eut(assEUt)
            .ignoreCollision()
            .fake()
            .addTo(assemblylineVisualRecipes);
        return true;
    }

    @Deprecated
    public static boolean addResearchableAssemblylineRecipe(ItemStack aResearchItem, int totalComputationRequired,
        int computationRequiredPerSec, int researchEUt, int researchAmperage, Object[] aInputs,
        FluidStack[] aFluidInputs, ItemStack aOutput, int assDuration, int assEUt) {
        return addResearchableAssemblylineRecipeLong(
            aResearchItem,
            totalComputationRequired,
            computationRequiredPerSec,
            researchEUt,
            researchAmperage,
            aInputs,
            aFluidInputs,
            aOutput,
            assDuration,
            assEUt);
    }

    @Deprecated
    public static boolean addResearchableAssemblylineRecipe(ItemStack aResearchItem, int totalComputationRequired,
        int computationRequiredPerSec, int researchEUt, int researchAmperage, Object[] aInputs,
        FluidStack[] aFluidInputs, ItemStack aOutput, int assDuration, int assEUt, Variants... variants) {
        if (Variants.checkIfActive(variants)) {
            return false;
        }

        return addResearchableAssemblylineRecipeLong(
            aResearchItem,
            totalComputationRequired,
            computationRequiredPerSec,
            researchEUt,
            researchAmperage,
            aInputs,
            aFluidInputs,
            aOutput,
            assDuration,
            assEUt);
    }

    @Deprecated
    public static boolean addResearchableAssemblylineRecipeLong(ItemStack aResearchItem, long totalComputationRequired,
        long computationRequiredPerSec, int researchEUt, int researchAmperage, Object[] aInputs,
        FluidStack[] aFluidInputs, ItemStack aOutput, int assDuration, int assEUt) {
        if (aInputs == null) {
            aInputs = GTValues.emptyItemStackArray;
        }
        if (aFluidInputs == null) {
            aFluidInputs = GTValues.emptyFluidStackArray;
        }
        if (aResearchItem == null || totalComputationRequired <= 0
            || aOutput == null
            || aInputs.length > 16
            || aFluidInputs.length > 4
            || assDuration <= 0
            || assEUt <= 0) {
            return false;
        }

        ItemStack[] tInputs = new ItemStack[aInputs.length];
        ItemStack[][] tAlts = new ItemStack[aInputs.length][];
        int tPersistentHash = 1;
        for (int i = 0; i < aInputs.length; i++) {
            Object obj = aInputs[i];
            if (obj instanceof ItemStack) {
                tInputs[i] = (ItemStack) obj;
                tAlts[i] = null;
                tPersistentHash = tPersistentHash * 31 + GTUtility.persistentHash(tInputs[i], true, false);
                continue;
            } else if (obj instanceof ItemStack[]aStacks) {
                if (aStacks.length > 0) {
                    tInputs[i] = aStacks[0];
                    tAlts[i] = Arrays.copyOf(aStacks, aStacks.length);
                    for (ItemStack tAlt : tAlts[i]) {
                        tPersistentHash = tPersistentHash * 31 + GTUtility.persistentHash(tAlt, true, false);
                    }
                    tPersistentHash *= 31;
                    continue;
                }
            } else if (obj instanceof Object[]objs) {
                List<ItemStack> tList;
                if (objs.length >= 2
                    && !(tList = new ArrayList<>(OreDictionary.getOres(objs[0].toString()))).isEmpty()) {
                    try {
                        // sort the output, so the hash code is stable across launches
                        tList.sort(
                            Comparator
                                .<ItemStack, String>comparing(
                                    s -> GameRegistry.findUniqueIdentifierFor(s.getItem()).modId)
                                .thenComparing(s -> GameRegistry.findUniqueIdentifierFor(s.getItem()).modId)
                                .thenComparingInt(Items.feather::getDamage)
                                .thenComparingInt(s -> s.stackSize));
                        int tAmount = ((Number) objs[1]).intValue();
                        List<ItemStack> uList = new ArrayList<>();
                        for (ItemStack tStack : tList) {
                            ItemStack uStack = GTUtility.copyAmount(tAmount, tStack);
                            if (GTUtility.isStackValid(uStack)) {
                                uList.add(uStack);
                                if (tInputs[i] == null) tInputs[i] = uStack;
                            }
                        }
                        tAlts[i] = uList.toArray(new ItemStack[0]);
                        tPersistentHash = tPersistentHash * 31 + (objs[0] == null ? "" : objs[0].toString()).hashCode();
                        tPersistentHash = tPersistentHash * 31 + tAmount;
                        continue;
                    } catch (Exception t) {
                        TecTech.LOGGER.error(
                            "addAssemblingLineRecipe {} --> there is some ... in that recipe",
                            aResearchItem.getDisplayName());
                    }
                }
            }
            TecTech.LOGGER.error(
                "addAssemblingLineRecipe {} --> {} there is some null item in that recipe",
                aResearchItem.getDisplayName(),
                aOutput.getUnlocalizedName());
        }
        tPersistentHash = tPersistentHash * 31 + GTUtility.persistentHash(aResearchItem, true, false);
        tPersistentHash = tPersistentHash * 31 + GTUtility.persistentHash(aOutput, true, false);
        for (FluidStack tFluidInput : aFluidInputs) {
            if (tFluidInput == null) continue;
            tPersistentHash = tPersistentHash * 31 + GTUtility.persistentHash(tFluidInput, true, false);
        }
        researchAmperage = GTUtility.clamp(researchAmperage, 1, Short.MAX_VALUE);
        computationRequiredPerSec = GTUtility.clamp(computationRequiredPerSec, 1, (~0L) >>> 16);
        tPersistentHash = (int) (tPersistentHash * 31L + totalComputationRequired);
        tPersistentHash = (int) (tPersistentHash * 31L + computationRequiredPerSec);
        tPersistentHash = tPersistentHash * 31 + researchAmperage;
        tPersistentHash = tPersistentHash * 31 + researchEUt;
        tPersistentHash = tPersistentHash * 31 + assDuration;
        tPersistentHash = tPersistentHash * 31 + assEUt;

        GTRecipe.RecipeAssemblyLine recipeGT = new GTRecipe.RecipeAssemblyLine(
            CustomItemList.UnusedStuff.get(1),
            GTUtility.safeInt(totalComputationRequired / computationRequiredPerSec),
            0,
            tInputs,
            aFluidInputs,
            aOutput,
            assDuration,
            assEUt,
            tAlts);
        recipeGT.setPersistentHash(tPersistentHash);
        GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes.add(recipeGT);
        TecTechRecipeMaps.TTResearchStationALRecipe recipeTT = new TecTechRecipeMaps.TTResearchStationALRecipe(
            aResearchItem,
            GTUtility.safeInt(totalComputationRequired / computationRequiredPerSec),
            0,
            tInputs,
            aFluidInputs,
            aOutput,
            assDuration,
            researchEUt,
            tAlts,
            totalComputationRequired,
            researchAmperage,
            computationRequiredPerSec);
        recipeTT.setPersistentHash(tPersistentHash);
        TecTechRecipeMaps.researchableALRecipeList.add(recipeTT);

        GTValues.RA.stdBuilder()
            .itemInputs(aResearchItem)
            .itemOutputs(GTUtility.copyAmount(1, aOutput))
            .special(recipeGT.newDataStickForNEI("Writes Research result", 1))
            .duration(totalComputationRequired)
            .eut(researchEUt)
            .metadata(RESEARCH_STATION_DATA, researchAmperage | computationRequiredPerSec << 16)
            .ignoreCollision()
            .fake()
            .addTo(researchStationFakeRecipes);

        assemblylineVisualRecipes.addFakeRecipe(
            false,
            tInputs,
            new ItemStack[] { aOutput },
            new ItemStack[] { recipeGT.newDataStickForNEI("Reads Research result", 0) },
            aFluidInputs,
            null,
            assDuration,
            assEUt,
            0,
            tAlts,
            null,
            false);
        return true;
    }
}
