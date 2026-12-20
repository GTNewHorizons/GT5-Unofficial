package gregtech.nei;

import net.minecraft.item.ItemStack;

import com.ruling_0.materiallib.api.Material;

import codechicken.nei.NEIServerUtils;
import codechicken.nei.api.IRecipeOutputMatcher;
import gregtech.api.enums.materials.Materials;
import gregtech.api.items.MetaGeneratedTool;

public final class GTToolOutputMatcher implements IRecipeOutputMatcher {

    private final ItemStack queryStack;
    private final MetaGeneratedTool tool;
    private final Material primaryMaterial;
    private final double maxCharge;

    private GTToolOutputMatcher(ItemStack queryStack, MetaGeneratedTool tool, Material primaryMaterial,
        double maxCharge) {
        this.queryStack = queryStack;
        this.tool = tool;
        this.primaryMaterial = primaryMaterial;
        this.maxCharge = maxCharge;
    }

    public static IRecipeOutputMatcher create(ItemStack queryStack) {
        if (!(queryStack.getItem() instanceof MetaGeneratedTool tool)) {
            return null;
        }
        Material primary = MetaGeneratedTool.getPrimaryMaterialML(queryStack);
        if (primary == Materials._NULL) {
            return IRecipeOutputMatcher.NONE;
        }
        return new GTToolOutputMatcher(queryStack, tool, primary, tool.getMaxCharge(queryStack));
    }

    // Material first, battery second
    @Override
    public int score(ItemStack recipeOutput) {
        if (!NEIServerUtils.areStacksSameTypeCrafting(recipeOutput, this.queryStack)
            || MetaGeneratedTool.getPrimaryMaterialML(recipeOutput) != this.primaryMaterial) {
            return 0;
        }
        return this.maxCharge > 0 && this.maxCharge == this.tool.getMaxCharge(recipeOutput) ? 2 : 1;
    }

    @Override
    public boolean isFavoriteMismatch(ItemStack favoriteResult) {
        if (!NEIServerUtils.areStacksSameTypeCrafting(favoriteResult, this.queryStack)) {
            return false;
        }
        if (MetaGeneratedTool.getPrimaryMaterialML(favoriteResult) != this.primaryMaterial) {
            return true;
        }
        double favMaxCharge = this.tool.getMaxCharge(favoriteResult);
        return this.maxCharge > 0 && favMaxCharge > 0 && this.maxCharge != favMaxCharge;
    }
}
