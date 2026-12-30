package gregtech.mixin.mixins.early.minecraft;

import java.util.Random;

import net.minecraft.block.BlockFire;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import gregtech.api.util.WeatherShieldField;

@Mixin(BlockFire.class)
public abstract class BlockFireMixin_WeatherShield {

    @ModifyExpressionValue(
        method = "updateTick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isRaining()Z", ordinal = 0))
    private boolean gt5u$allowRainExtinguishing(boolean raining, World world, int x, int y, int z, Random random) {
        return raining && !WeatherShieldField.protects(world, x, y, z);
    }
}
