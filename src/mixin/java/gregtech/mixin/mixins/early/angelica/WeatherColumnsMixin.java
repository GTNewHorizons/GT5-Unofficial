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

    @Shadow
    public abstract int heightAt(int x, int z);

    @ModifyReturnValue(method = "revision", at = @At("RETURN"))
    private int gt5u$includeShieldChanges(int revision) {
        return revision + ClientWeatherShields.get()
            .revision();
    }

    @ModifyReturnValue(method = "heightAtSlot", at = @At("RETURN"))
    private int gt5u$rainFloor(int terrain, int slot) {
        return ClientWeatherShields.get()
            .rainFloor(Minecraft.getMinecraft().theWorld, keyX[slot], keyZ[slot], terrain);
    }

    @ModifyReturnValue(method = "strikesLightning", at = @At("RETURN"))
    private boolean gt5u$allowSplash(boolean eligible, int x, int z) {
        return eligible && !ClientWeatherShields.get()
            .protects(Minecraft.getMinecraft().theWorld, x, heightAt(x, z) - 1, z);
    }
}
