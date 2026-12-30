package gregtech.mixin.mixins.late.dsurround;

import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import gregtech.api.util.ClientWeatherShields;

@Pseudo
@Mixin(targets = "org.blockartistry.mod.DynSurround.client.weather.StormSplashRenderer", remap = false)
public abstract class StormSplashRendererMixin {

    @ModifyReturnValue(method = "getPrecipitationHeight", at = @At("RETURN"))
    private int gt5u$shieldHeight(int height, World world, int range, int x, int z) {
        return ClientWeatherShields.get()
            .splashHeight(world, x, z, height);
    }
}
