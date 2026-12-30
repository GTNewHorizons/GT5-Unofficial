package gregtech.mixin.mixins.late.forestry;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import forestry.core.tiles.IClimatised;
import forestry.farming.multiblock.FarmController;
import forestry.farming.multiblock.FarmHydrationManager;
import gregtech.api.util.WeatherShieldField;

@Mixin(FarmHydrationManager.class)
public abstract class FarmHydrationManagerMixin_WeatherShield {

    @Shadow(remap = false)
    @Final
    private IClimatised climatised;

    @ModifyExpressionValue(
        method = "updateServer",
        remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isRaining()Z", remap = true))
    private boolean gt5u$localRain(boolean raining, World world, BiomeGenBase biome) {
        if (!raining || !(climatised instanceof FarmController farm)) return raining;
        var pos = farm.getCoordinates();
        return !WeatherShieldField.protects(world, pos.posX, pos.posY, pos.posZ);
    }
}
