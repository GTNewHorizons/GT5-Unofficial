package gregtech.mixin.mixins.early.angelica;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import gregtech.api.util.ClientWeatherShields;

@Pseudo
@Mixin(targets = "com.gtnewhorizons.angelica.render.WeatherColumns", remap = false)
public abstract class WeatherColumnsMixin {

    @Shadow
    private int[] keyX;
    @Shadow
    private int[] keyZ;

    @ModifyReturnValue(method = "revision", at = @At("RETURN"))
    private int gt5u$includeShieldChanges(int revision) {
        return revision + ClientWeatherShields.revision();
    }

    @ModifyReturnValue(method = "precipitatesAtSlot", at = @At("RETURN"))
    private boolean gt5u$showPrecipitation(boolean visible, int slot) {
        return visible && !ClientWeatherShields.protects(Minecraft.getMinecraft().theWorld, keyX[slot], keyZ[slot]);
    }

    @ModifyReturnValue(method = "strikesLightning", at = @At("RETURN"))
    private boolean gt5u$allowSplash(boolean eligible, int x, int z) {
        return eligible && !ClientWeatherShields.protects(Minecraft.getMinecraft().theWorld, x, z);
    }
}
