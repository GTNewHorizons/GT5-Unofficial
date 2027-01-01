package gregtech.mixin.mixins.early.angelica;

import net.minecraft.client.multiplayer.WorldClient;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import gregtech.api.util.ClientWeatherShields;

@Pseudo
@Mixin(targets = "com.gtnewhorizons.angelica.render.WeatherRenderer", remap = false)
public abstract class WeatherRendererMixin {

    @WrapOperation(
        method = "spawnRainParticles",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;getPrecipitationHeight(II)I",
            ordinal = 0,
            remap = true),
        require = 0)
    private static int gt5u$shieldHeight(WorldClient world, int x, int z, Operation<Integer> original) {
        return ClientWeatherShields.get()
            .splashHeight(world, x, z, original.call(world, x, z));
    }
}
