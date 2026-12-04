package gregtech.loaders.postload.postea;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntFunction;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizons.postea.api.BlockReplacementManager;
import com.gtnewhorizons.postea.api.FluidStackReplacementManager;
import com.gtnewhorizons.postea.api.IBlockTransformationHandler;
import com.gtnewhorizons.postea.api.IDExtenderCompat;
import com.gtnewhorizons.postea.api.IItemStackTransformationHandler;
import com.gtnewhorizons.postea.api.ItemStackReplacementManager;
import com.gtnewhorizons.postea.utility.BlockConversionInfo;

/// Each helper that takes a legacy registry name also claims the FML missing mapping of that name.
final class Transformers {

    private static final Set<String> claimedIds = new HashSet<>();

    private Transformers() {}

    static void replaceItem(String legacyId, ItemStack replacement) {
        claim(legacyId);
        ItemStackReplacementManager.addSimpleReplacement(legacyId, requireStack(legacyId, replacement));
    }

    static void replaceItem(String legacyId, int legacyMeta, ItemStack replacement) {
        claim(legacyId);
        requireStack(legacyId, replacement);
        ItemStackReplacementManager
            .addSimpleReplacement(legacyId, legacyMeta, replacement.getItem(), replacement.getItemDamage());
    }

    /// A `meta` of `WILDCARD` keeps the metadata of each placed block.
    static void replaceBlock(String legacyId, Block replacement, int meta) {
        claim(legacyId);
        BlockReplacementManager.addSimpleReplacement(legacyId, replacement, meta);
    }

    static void replaceBlock(String legacyId, int legacyMeta, Block replacement, int meta) {
        claim(legacyId);
        BlockReplacementManager.addSimpleReplacement(legacyId, legacyMeta, replacement, meta);
    }

    /// Like [#replaceBlock(String, Block, int)], without the item replacement that Postea adds to a block replacement.
    static void replacePlacedBlock(String legacyId, Block replacement, int meta) {
        claim(legacyId);
        BlockReplacementManager.addSimpleReplacement(legacyId, replacement, meta, true);
    }

    /// Replaces the block with the block and metadata that `replacement` places.
    static void replaceBlock(String legacyId, int legacyMeta, ItemStack replacement) {
        requireStack(legacyId, replacement);
        replaceBlock(legacyId, legacyMeta, Block.getBlockFromItem(replacement.getItem()), replacement.getItemDamage());
    }

    static void transformItem(String legacyId, IItemStackTransformationHandler handler) {
        claim(legacyId);
        ItemStackReplacementManager.addTransformationHandler(legacyId, handler);
    }

    static void transformBlock(String legacyId, IBlockTransformationHandler handler) {
        claim(legacyId);
        BlockReplacementManager.addTransformationHandler(legacyId, handler);
    }

    /// Converts each saved stack into the stack that `target` returns for the stack's damage, keeping the stack size
    /// and NBT tag. When `target` returns null, the stack isn't changed.
    static void remapItem(String legacyId, IntFunction<ItemStack> target) {
        transformItem(legacyId, (originalId, tag) -> setStack(tag, target.apply(tag.getInteger("Damage"))));
    }

    /// Converts each saved IC2 electric item into `replacement`, moving IC2's `charge` to GT's `GT.ItemCharge`.
    static void replaceElectricItem(String legacyId, ItemStack replacement) {
        requireStack(legacyId, replacement);
        transformItem(legacyId, (originalId, stack) -> {
            setStack(stack, replacement);
            NBTTagCompound tag = stack.getCompoundTag("tag");
            long charge = (long) tag.getDouble("charge");
            tag.removeTag("charge");
            if (charge > 0) tag.setLong("GT.ItemCharge", charge);
            if (tag.hasNoTags()) stack.removeTag("tag");
            else stack.setTag("tag", tag);
            return true;
        });
    }

    /// Converts each saved IC2 fluid container into `replacement`, moving IC2's `Fluid` to GT's `GT.FluidContent`.
    static void replaceFluidContainer(String legacyId, ItemStack replacement) {
        requireStack(legacyId, replacement);
        transformItem(legacyId, (originalId, stack) -> {
            setStack(stack, replacement);
            NBTTagCompound tag = stack.getCompoundTag("tag");
            NBTTagCompound fluid = tag.getCompoundTag("Fluid");
            tag.removeTag("Fluid");
            if (!fluid.hasNoTags()) tag.setTag("GT.FluidContent", fluid);
            if (tag.hasNoTags()) stack.removeTag("tag");
            else stack.setTag("tag", tag);
            return true;
        });
    }

    /// Converts each saved stack into `replacement`, with the NBT tag of `replacement` in place of the saved tag.
    static void replaceItemWithTag(String legacyId, ItemStack replacement) {
        requireStack(legacyId, replacement);
        transformItem(legacyId, (originalId, stack) -> {
            setStack(stack, replacement);
            final NBTTagCompound tag = replacement.getTagCompound();
            if (tag == null) stack.removeTag("tag");
            else stack.setTag("tag", tag.copy());
            return true;
        });
    }

    /// Converts each placed block into the block of the stack that `target` returns for the block's metadata. When
    /// `target` returns null, the block isn't changed.
    static void remapBlock(String legacyId, IntFunction<ItemStack> target) {
        transformBlock(legacyId, info -> setBlock(info, target.apply(info.metadata)));
    }

    static void renameFluid(String oldName, String newName) {
        FluidStackReplacementManager.addSimpleReplacement(oldName, newName);
    }

    private static ItemStack requireStack(String legacyId, @Nullable ItemStack replacement) {
        return Objects.requireNonNull(replacement, () -> "No replacement stack for " + legacyId);
    }

    private static boolean setStack(NBTTagCompound tag, @Nullable ItemStack target) {
        if (target == null) return false;
        IDExtenderCompat.setItemStackID(tag, Item.getIdFromItem(target.getItem()));
        tag.setShort("Damage", (short) target.getItemDamage());
        return true;
    }

    private static boolean setBlock(BlockConversionInfo info, @Nullable ItemStack target) {
        if (target == null) return false;
        info.blockID = Block.getIdFromBlock(Block.getBlockFromItem(target.getItem()));
        info.metadata = target.getItemDamage();
        return true;
    }

    /// Without the claim FML discards the saved id before Postea's chunk and stack passes run.
    /// [BlockReplacementManager#ignoreMissingMapping] and [ItemStackReplacementManager#ignoreMissingMapping] feed one
    /// shared ignore set, so a single call covers both the block and the item leg of a name.
    private static void claim(String legacyId) {
        if (claimedIds.add(legacyId)) BlockReplacementManager.ignoreMissingMapping(legacyId);
    }

    static int countClaimedIds() {
        return claimedIds.size();
    }
}
