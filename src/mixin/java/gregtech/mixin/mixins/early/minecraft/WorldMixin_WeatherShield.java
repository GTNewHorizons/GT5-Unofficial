package gregtech.mixin.mixins.early.minecraft;

import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import gregtech.api.util.WeatherShieldField;

@Mixin(World.class)
public abstract class WorldMixin_WeatherShield {

    @ModifyReturnValue(method = "canLightningStrikeAt", at = @At("RETURN"))
    private boolean gt5u$checkWeatherShield(boolean exposed, int x, int y, int z) {
        World world = (World) (Object) this;
        return exposed && !WeatherShieldField.protects(world, x, y, z);
    }
}
