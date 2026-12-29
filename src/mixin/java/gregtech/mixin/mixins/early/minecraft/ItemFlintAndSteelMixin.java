package gregtech.mixin.mixins.early.minecraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFlintAndSteel;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import gregtech.GTMod;

@Mixin(ItemFlintAndSteel.class)
public class ItemFlintAndSteelMixin {

    // Here instead of in a click event, so it can't refuse clicks on chests, doors and the like
    @ModifyExpressionValue(
        method = "onItemUse",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isAirBlock(III)Z"))
    private boolean gt5u$rollFlintChance(boolean canLight, @Local(argsOnly = true) ItemStack stack,
        @Local(argsOnly = true) EntityPlayer player, @Local(argsOnly = true) World world) {
        // Other mods extend this class for their own lighters
        if (!canLight || world.isRemote
            || player.capabilities.isCreativeMode
            || stack.getItem() != Items.flint_and_steel) return canLight;
        return world.rand.nextInt(100) < GTMod.proxy.mFlintChance;
    }
}
