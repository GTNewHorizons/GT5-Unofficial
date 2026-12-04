package gregtech.mixin.mixins.early.minecraft;

import net.minecraft.client.renderer.entity.RenderPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(RenderPlayer.class)
public class RenderPlayerCapeMixin {

    @Unique
    private static final float gt5u$MAX_CAPE_ANGLE = 75.0F;

    @Unique
    private static final float gt5u$MAX_CAPE_TURN = 10.0F;

    @ModifyArg(
        method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", ordinal = 0, remap = false),
        slice = @Slice(
            from = @At(
                value = "INVOKE",
                target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getLocationCape()Lnet/minecraft/util/ResourceLocation;"),
            to = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelBiped;renderCloak(F)V")),
        index = 0)
    private float gt5u$limitCapeAngle(float angle) {
        return Math.min(angle, gt5u$MAX_CAPE_ANGLE);
    }

    @ModifyArg(
        method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", ordinal = 1, remap = false),
        slice = @Slice(
            from = @At(
                value = "INVOKE",
                target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getLocationCape()Lnet/minecraft/util/ResourceLocation;"),
            to = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelBiped;renderCloak(F)V")),
        index = 0)
    private float gt5u$limitCapeRoll(float angle) {
        return Math.max(-gt5u$MAX_CAPE_TURN, Math.min(angle, gt5u$MAX_CAPE_TURN));
    }

    @ModifyArg(
        method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glRotatef(FFFF)V", ordinal = 2, remap = false),
        slice = @Slice(
            from = @At(
                value = "INVOKE",
                target = "Lnet/minecraft/client/entity/AbstractClientPlayer;getLocationCape()Lnet/minecraft/util/ResourceLocation;"),
            to = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelBiped;renderCloak(F)V")),
        index = 0)
    private float gt5u$limitCapeYaw(float angle) {
        return Math.max(-gt5u$MAX_CAPE_TURN, Math.min(angle, gt5u$MAX_CAPE_TURN));
    }
}
