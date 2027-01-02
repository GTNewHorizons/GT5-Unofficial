package gregtech.api.recipe.maps;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.cricketcraft.chisel.api.carving.CarvingUtils;
import com.cricketcraft.chisel.api.carving.ICarvingGroup;
import com.cricketcraft.chisel.api.carving.ICarvingVariation;

import cpw.mods.fml.common.registry.GameRegistry;
import gcewing.architecture.common.item.ArchitectureItemBlock;
import gcewing.architecture.common.shape.Shape;
import gregtech.api.enums.Mods;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeCategory;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBackendPropertiesBuilder;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MethodsReturnNonnullByDefault;
import team.chisel.carving.Carving;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ChiselBackend extends RecipeMapBackend {

    private static final int MAX_CIRCUIT_CONFIGURATION = 24;

    private Collection<GTRecipe> neiRecipes;

    public ChiselBackend(RecipeMapBackendPropertiesBuilder propertiesBuilder) {
        super(propertiesBuilder);
    }

    @Override
    public boolean doesOverwriteFindRecipe() {
        return true;
    }

    @Nullable
    @Override
    protected GTRecipe overwriteFindRecipe(ItemStack[] items, FluidStack[] fluids, @Nullable ItemStack specialSlot,
        @Nullable GTRecipe cachedRecipe) {
        int circuitConfiguration = getCircuitConfiguration(items);

        // Circuit mode: use circuit number to pick variant
        if (circuitConfiguration >= 1) {
            for (ItemStack item : items) {
                if (item == null || GTUtility.isAnyIntegratedCircuit(item) || isArchitectureTarget(item)) continue;
                GTRecipe recipe = generateChiselRecipe(item, circuitConfiguration);
                if (recipe != null) return recipe;
            }
            return null;
        }

        // Target block mode: transform input into the same chisel group as target
        GTRecipe chiselTargetRecipe = generateChiselTargetRecipe(items, specialSlot);
        if (chiselTargetRecipe != null) return chiselTargetRecipe;

        // Architecture mode
        GTRecipe architectureRecipe = generateArchitectureRecipe(items, specialSlot);
        if (architectureRecipe != null) return architectureRecipe;

        // Default recipe: only when no circuit is set, circuit greater than number of targets will fail
        if (circuitConfiguration == 0 && specialSlot == null) {
            for (ItemStack item : items) {
                if (item == null || isArchitectureTarget(item)) continue;
                GTRecipe recipe = generateDefaultChiselRecipe(item, circuitConfiguration);
                if (recipe != null) return recipe;
            }
        }

        return null;
    }

    @Nullable
    private static GTRecipe generateChiselTargetRecipe(ItemStack[] items, @Nullable ItemStack specialSlot) {
        if (!hasChiselResults(specialSlot)) return null;

        for (ItemStack input : items) {
            if (input == null || GTUtility.isAnyIntegratedCircuit(input)) continue;
            GTRecipe recipe = generateChiselToTargetRecipe(input, specialSlot);
            if (recipe != null) return recipe;
        }
        return null;
    }

    @Nullable
    private static GTRecipe generateChiselToTargetRecipe(ItemStack input, ItemStack target) {
        List<ItemStack> results = getItemsForChiseling(input);
        for (int i = 0; i < results.size(); i++) {
            if (GTUtility.areStacksEqual(results.get(i), target, true)) {
                return GTRecipeBuilder.builder()
                    .itemInputs(GTUtility.copyAmount(1, input))
                    .itemOutputs(GTUtility.copyAmount(1, target))
                    .duration(20)
                    .eut(TierEU.RECIPE_LV / 2)
                    .specialValue(0)
                    .noBuffer()
                    .build()
                    .orElse(null);
            }
        }
        return null;
    }

    @Override
    public boolean containsInput(ItemStack item) {
        return item != null
            && (GTUtility.isAnyIntegratedCircuit(item) || hasChiselResults(item) || isArchitectureTarget(item));
    }

    @Override
    public Collection<GTRecipe> getAllRecipes() {
        return getNEIRecipes();
    }

    @Override
    public Collection<GTRecipe> getRecipesByCategory(RecipeCategory recipeCategory) {
        return getNEIRecipes();
    }

    @Override
    public Map<RecipeCategory, Collection<GTRecipe>> getRecipeCategoryMap() {
        return Collections.emptyMap();
    }

    private static boolean hasChiselResults(@Nullable ItemStack stack) {
        return stack != null && !getItemsForChiseling(stack).isEmpty();
    }

    private static List<ItemStack> getItemsForChiseling(ItemStack stack) {
        return Carving.chisel.getItemsForChiseling(stack);
    }

    @Nullable
    private static GTRecipe generateArchitectureRecipe(ItemStack[] items, @Nullable ItemStack specialSlot) {
        if (!Mods.ArchitectureCraft.isModLoaded()) return null;
        if (!isArchitectureTarget(specialSlot)) return null;

        for (ItemStack input : items) {
            if (input == null || GTUtility.isAnyIntegratedCircuit(input) || isArchitectureTarget(input)) continue;
            GTRecipe recipe = generateArchitectureRecipe(input, specialSlot);
            if (recipe != null) return recipe;
        }
        return null;
    }

    private static boolean isArchitectureTarget(@Nullable ItemStack stack) {
        return Mods.ArchitectureCraft.isModLoaded() && stack != null
            && stack.getItem() instanceof ArchitectureItemBlock;
    }

    @Nullable
    private static GTRecipe generateArchitectureRecipe(ItemStack input, ItemStack target) {
        ItemStack output = getArchitectureOutput(input, target);
        if (output == null || output.getTagCompound() == null) return null;

        Shape shape = Shape.forId(
            output.getTagCompound()
                .getInteger("Shape"));
        if (shape == null) return null;

        return GTRecipeBuilder.builder()
            .itemInputs(GTUtility.copyAmount(shape.materialUsed, input))
            .itemOutputs(GTUtility.copyAmount(shape.itemsProduced, output))
            .outputChances(10000)
            .duration(20)
            .eut(TierEU.RECIPE_LV / 2)
            .specialValue(0)
            .noBuffer()
            .build()
            .orElse(null);
    }

    @Nullable
    private static ItemStack getArchitectureOutput(ItemStack input, ItemStack target) {
        if (!(input.getItem() instanceof ItemBlock) || input.getItem() instanceof ArchitectureItemBlock) return null;

        Block block = Block.getBlockFromItem(input.getItem());
        if (block == Blocks.air) return null;
        if (block != Blocks.glass && block != Blocks.stained_glass
            && (!block.renderAsNormalBlock() || block.hasTileEntity())) {
            return null;
        }

        NBTTagCompound tag = target.getTagCompound();
        if (tag == null) return null;

        int inputDamage = input.getItemDamage();
        if (inputDamage < 0 || inputDamage > 15) return null;

        GameRegistry.UniqueIdentifier inputId = GameRegistry.findUniqueIdentifierFor(block);
        if (inputId == null) return null;

        String outputBaseName = inputId.toString();
        int outputBaseData = inputDamage;

        String targetBaseName = tag.getString("BaseName");
        int targetBaseData = tag.getInteger("BaseData");
        if (!targetBaseName.isEmpty()) {
            ItemStack targetBaseStack = findBlockStack(targetBaseName, targetBaseData);
            if (targetBaseStack != null && areInSameChiselGroup(input, targetBaseStack)) {
                outputBaseName = targetBaseName;
                outputBaseData = targetBaseData;
            }
        }

        ItemStack output = target.copy();
        NBTTagCompound outputTag = (NBTTagCompound) tag.copy();
        outputTag.setInteger("BaseData", outputBaseData);
        outputTag.setInteger("Shape", tag.getInteger("Shape"));
        outputTag.setString("BaseName", outputBaseName);
        output.setTagCompound(outputTag);
        return output;
    }

    @Nullable
    private static ItemStack findBlockStack(String baseName, int baseData) {
        String[] parts = baseName.split(":");
        if (parts.length != 2) return null;
        Block block = GameRegistry.findBlock(parts[0], parts[1]);
        if (block == null || block == Blocks.air) return null;
        return new ItemStack(block, 1, baseData);
    }

    private static boolean areInSameChiselGroup(ItemStack a, ItemStack b) {
        List<ItemStack> variants = getItemsForChiseling(a);
        for (ItemStack variant : variants) {
            if (GTUtility.areStacksEqual(variant, b, true)) return true;
        }
        return false;
    }

    @Nullable
    private static GTRecipe generateChiselRecipe(ItemStack input, int circuitConfiguration) {
        if (input == null || circuitConfiguration < 1 || circuitConfiguration > MAX_CIRCUIT_CONFIGURATION) {
            return null;
        }
        List<ItemStack> results = getItemsForChiseling(input);
        if (circuitConfiguration > results.size()) return null;
        return buildChiselRecipe(input, results.get(circuitConfiguration - 1), circuitConfiguration);
    }

    @Nullable
    private static GTRecipe generateDefaultChiselRecipe(ItemStack input, int circuitConfiguration) {
        if (input == null || circuitConfiguration != 0) {
            return null;
        }
        List<ItemStack> results = getItemsForChiseling(input);
        if (results.isEmpty()) return null;
        int nextIndex = (results.indexOf(input) + 1) % results.size();
        return buildChiselRecipe(input, results.get(nextIndex), circuitConfiguration);
    }

    @Nullable
    private static GTRecipe buildChiselRecipe(ItemStack input, ItemStack output, int circuitConfiguration) {
        if (input == null || output == null) return null;

        var builder = GTRecipeBuilder.builder()
            .itemInputs(GTUtility.copyAmount(1, input));

        if (circuitConfiguration > 0) {
            builder.circuit(circuitConfiguration);
        }

        return builder.itemOutputs(GTUtility.copyAmount(1, output))
            .duration(20)
            .eut(TierEU.RECIPE_LV / 2)
            .specialValue(circuitConfiguration)
            .noBuffer()
            .build()
            .orElse(null);
    }

    @Nullable
    private static GTRecipe buildChiselNEIRecipe(ItemStack[] inputAlternatives, ItemStack output,
        int circuitConfiguration) {
        if (inputAlternatives.length == 0 || output == null) return null;
        GTRecipeBuilder builder = GTRecipeBuilder.builder()
            .itemInputs((Object) inputAlternatives);

        if (circuitConfiguration > 0) {
            builder.circuit(circuitConfiguration);
        }

        return builder.itemOutputs(GTUtility.copyAmount(1, output))
            .duration(20)
            .eut(TierEU.RECIPE_LV / 2)
            .specialValue(circuitConfiguration)
            .fake()
            .noBuffer()
            .buildWithAlt()
            .orElse(null);
    }

    private static int getCircuitConfiguration(ItemStack[] items) {
        for (ItemStack item : items) {
            if (GTUtility.isAnyIntegratedCircuit(item)) {
                return item.getItemDamage();
            }
        }
        return 0;
    }

    private static List<ItemStack> getVariationStacks(ICarvingGroup group) {
        List<ItemStack> stacks = new ArrayList<>();
        for (ICarvingVariation variation : group.getVariations()) {
            stacks.add(CarvingUtils.getStack(variation));
        }
        String oreName = group.getOreName();
        if (oreName != null) {
            check: for (ItemStack ore : OreDictionary.getOres(oreName)) {
                for (ItemStack stack : stacks) {
                    if (GTUtility.areStacksEqual(stack, ore, true)) continue check;
                }
                stacks.add(ore.copy());
            }
        }
        return stacks;
    }

    private Collection<GTRecipe> getNEIRecipes() {
        if (neiRecipes == null) {
            neiRecipes = buildNEIRecipes();
        }
        return neiRecipes;
    }

    private static List<GTRecipe> buildNEIRecipes() {
        List<GTRecipe> recipes = new ArrayList<>();
        for (String name : Carving.chisel.getSortedGroupNames()) {
            ICarvingGroup group = Carving.chisel.getGroup(name);
            if (group == null || group.getVariations()
                .isEmpty()) {
                continue;
            }

            List<ItemStack> variations = getVariationStacks(group);
            for (ItemStack input : variations) {
                GTRecipe defaultRecipe = generateDefaultChiselRecipe(input, 0);
                if (defaultRecipe == null) continue;

                GTRecipe neiRecipe = buildChiselNEIRecipe(
                    new ItemStack[] { GTUtility.copyAmount(1, input) },
                    defaultRecipe.mOutputs[0],
                    0);

                if (neiRecipe != null) recipes.add(neiRecipe);
            }

            ItemStack[] inputAlternatives = variations.stream()
                .map(stack -> GTUtility.copyAmount(1, stack))
                .toArray(ItemStack[]::new);
            int circuitCount = Math.min(variations.size(), MAX_CIRCUIT_CONFIGURATION);
            for (int circuit = 1; circuit <= circuitCount; circuit++) {
                GTRecipe recipe = buildChiselNEIRecipe(inputAlternatives, variations.get(circuit - 1), circuit);
                if (recipe != null) recipes.add(recipe);
            }
        }
        return recipes;
    }
}
