package gregtech.mixin.mixins.late.forestry;

import net.minecraft.tileentity.TileEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import forestry.factory.tiles.TileRaintank;
import gregtech.api.util.WeatherShieldField;

@Mixin(TileRaintank.class)
public abstract class TileRaintankMixin_WeatherShield {

    @ModifyExpressionValue(
        method = "updateServerSide",
        remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isRaining()Z", remap = true))
    private boolean gt5u$localRain(boolean raining) {
        TileEntity tile = (TileEntity) (Object) this;
        return raining && !WeatherShieldField.protects(tile.getWorldObj(), tile.xCoord, tile.yCoord, tile.zCoord);
    }
}
