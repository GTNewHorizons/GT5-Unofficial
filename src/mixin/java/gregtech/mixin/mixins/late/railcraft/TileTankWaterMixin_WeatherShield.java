package gregtech.mixin.mixins.late.railcraft;

import net.minecraft.tileentity.TileEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import gregtech.api.util.WeatherShieldField;
import mods.railcraft.common.blocks.machine.alpha.TileTankWater;

@Mixin(TileTankWater.class)
public abstract class TileTankWaterMixin_WeatherShield {

    @ModifyExpressionValue(
        method = "updateEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isRaining()Z", remap = true))
    private boolean gt5u$localRain(boolean raining) {
        TileEntity tile = (TileEntity) (Object) this;
        return raining && !WeatherShieldField.protects(tile.getWorldObj(), tile.xCoord, tile.yCoord, tile.zCoord);
    }
}
