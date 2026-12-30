package gregtech.mixin.mixins.early.minecraft;

import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import gregtech.api.util.ClientWeatherShields;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin_WeatherShield {

    @WrapOperation(
        method = "renderRainSnow",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getPrecipitationHeight(II)I", ordinal = 0),
        require = 0,
        expect = 0)
    private int gt5u$worldShieldHeight(World world, int x, int z, Operation<Integer> original) {
        return ClientWeatherShields.get()
            .rainFloor(world, x, z, original.call(world, x, z));
    }

    @WrapOperation(
        method = "addRainParticles",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getPrecipitationHeight(II)I", ordinal = 0),
        require = 0,
        expect = 0)
    private int gt5u$worldSplashHeight(World world, int x, int z, Operation<Integer> original) {
        return ClientWeatherShields.get()
            .splashHeight(world, x, z, original.call(world, x, z));
    }

    @WrapOperation(
        method = "renderRainSnow",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;getPrecipitationHeight(II)I",
            ordinal = 0,
            remap = true),
        require = 0,
        expect = 0)
    private int gt5u$shieldHeight(WorldClient world, int x, int z, Operation<Integer> original) {
        return ClientWeatherShields.get()
            .rainFloor(world, x, z, original.call(world, x, z));
    }

    @WrapOperation(
        method = "addRainParticles",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;getPrecipitationHeight(II)I",
            ordinal = 0,
            remap = true),
        require = 0,
        expect = 0)
    private int gt5u$splashHeight(WorldClient world, int x, int z, Operation<Integer> original) {
        return ClientWeatherShields.get()
            .splashHeight(world, x, z, original.call(world, x, z));
    }
}
