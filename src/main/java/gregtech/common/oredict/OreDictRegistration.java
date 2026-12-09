package gregtech.common.oredict;

import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.NotNull;

import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.ShapeBlock;
import com.ruling_0.materiallib.api.ShapeItem;

import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OreDictUtils;
import gregtech.loaders.oreprocessing.ForeignPartRecipes;

/// One buffered oredict registration: the stack, the prefix its name resolved to, and the material its name names
/// (the `NULL` placeholder under a prefix that is not material-based).
///
/// A MaterialLib shape's item, whichever mod registered it with the game, reaches [ForeignPartRecipes#run] only when
/// its ore name is the target of an [OreDictAliases] prefix alias (`plankWood`, ...).
/// [gregtech.loaders.oreprocessing.ShapeRecipeTable] makes the recipes of every MaterialLib shape's item once per
/// (shape, material), but not those under an alias prefix.
final class OreDictRegistration {

    @NotNull
    final String oreName;
    @NotNull
    final ItemStack stack;
    @NotNull
    final OrePrefixes prefix;
    @NotNull
    final Material material;

    OreDictRegistration(@NotNull String oreName, @NotNull ItemStack stack, @NotNull OrePrefixes prefix,
        @NotNull Material material) {
        this.oreName = oreName;
        this.stack = stack;
        this.prefix = prefix;
        this.material = material;
    }

    /// Passes this registration to [ForeignPartRecipes#run], unless the stack has no item, the prefix ignores the
    /// material, the stack is a MaterialLib shape's item outside an alias prefix, or it is a unified copy.
    void registerRecipes() {
        if (stack.getItem() == null || prefix.isIgnored(material)
            || isMaterialLibItem(stack) && !OreDictAliases.isPrefixAlias(oreName)
            || OreDictUtils.isUnifiedCopy(stack)) {
            return;
        }

        // The ore dictionary holds this stack itself, and it can arrive here with another size
        stack.stackSize = 1;
        ForeignPartRecipes.run(prefix, material, oreName, GTUtility.copyAmount(1, stack));
    }

    /// Whether `stack`'s item is a [ShapeItem] or the item of a [ShapeBlock].
    private static boolean isMaterialLibItem(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ShapeItem
            || item instanceof ItemBlock itemBlock && itemBlock.field_150939_a instanceof ShapeBlock;
    }
}
