package gregtech.mixin.mixins.early.minecraft;

import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(EntityPlayer.class)
public class EntityPlayerCapeMixin {

    @ModifyConstant(method = "onUpdate", constant = @Constant(doubleValue = 10.0D))
    private double gt5u$capeResetDistance(double distance) {
        return 64.0D;
    }
}
