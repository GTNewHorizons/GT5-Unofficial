package gregtech.mixin.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import gregtech.api.util.WeatherShieldField;

@Mixin(WorldServer.class)
public abstract class WorldServerMixin_WeatherShield {

    @WrapOperation(
        method = "func_147456_g",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;func_147478_e(IIIZ)Z"))
    private boolean gt5u$allowSnow(WorldServer world, int x, int y, int z, boolean checkLight,
        Operation<Boolean> original) {
        return !WeatherShieldField.protects(world, x, y, z) && original.call(world, x, y, z, checkLight);
    }

    @WrapWithCondition(
        method = "func_147456_g",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;fillWithRain(Lnet/minecraft/world/World;III)V"))
    private boolean gt5u$allowRainCollection(Block block, World world, int x, int y, int z) {
        return !WeatherShieldField.protects(world, x, y, z);
    }
}
