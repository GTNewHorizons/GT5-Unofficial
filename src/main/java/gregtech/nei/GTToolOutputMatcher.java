package gregtech.nei;

import net.minecraft.item.ItemStack;

import codechicken.nei.NEIServerUtils;
import codechicken.nei.api.IRecipeOutputMatcher;
import gregtech.api.enums.Materials;
import gregtech.api.items.MetaGeneratedTool;

public final class GTToolOutputMatcher implements IRecipeOutputMatcher {

    private final ItemStack queryStack;
    private final MetaGeneratedTool tool;
    private final Materials primaryMaterial;
    private final long maxCharge;

    private GTToolOutputMatcher(ItemStack queryStack, MetaGeneratedTool tool, Materials primaryMaterial,
        long maxCharge) {
        this.queryStack = queryStack;
        this.tool = tool;
        this.primaryMaterial = primaryMaterial;
        this.maxCharge = maxCharge;
    }

    public static IRecipeOutputMatcher create(ItemStack queryStack) {
        if (!(queryStack.getItem() instanceof MetaGeneratedTool tool)) {
            return null;
        }
        Materials primary = MetaGeneratedTool.getPrimaryMaterial(queryStack);
        if (primary == Materials._NULL) {
            return IRecipeOutputMatcher.NONE;
        }
        return new GTToolOutputMatcher(queryStack, tool, primary, getMaxCharge(tool, queryStack));
    }

    // Material first, battery second
    @Override
    public int score(ItemStack recipeOutput) {
        if (!NEIServerUtils.areStacksSameTypeCrafting(recipeOutput, this.queryStack)
            || MetaGeneratedTool.getPrimaryMaterial(recipeOutput) != this.primaryMaterial) {
            return 0;
        }
        return this.maxCharge > 0 && this.maxCharge == getMaxCharge(this.tool, recipeOutput) ? 2 : 1;
    }

    @Override
    public boolean isFavoriteMismatch(ItemStack favoriteResult) {
        if (!NEIServerUtils.areStacksSameTypeCrafting(favoriteResult, this.queryStack)) {
            return false;
        }
        if (MetaGeneratedTool.getPrimaryMaterial(favoriteResult) != this.primaryMaterial) {
            return true;
        }
        long favMaxCharge = getMaxCharge(this.tool, favoriteResult);
        return this.maxCharge > 0 && favMaxCharge > 0 && this.maxCharge != favMaxCharge;
    }

    private static long getMaxCharge(MetaGeneratedTool tool, ItemStack stack) {
        Long[] electricStats = tool.getElectricStats(stack);
        return electricStats != null ? Math.abs(electricStats[0]) : 0L;
    }
}
