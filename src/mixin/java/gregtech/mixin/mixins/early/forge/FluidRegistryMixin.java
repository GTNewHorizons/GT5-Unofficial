package gregtech.mixin.mixins.early.forge;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FluidRegistry.class, remap = false)
public class FluidRegistryMixin {

    @Inject(
        method = "getFluid(Ljava/lang/String;)Lnet/minecraftforge/fluids/Fluid;",
        at = @At("HEAD"),
        cancellable = true)
    @SuppressWarnings("unused")
    private static void gt5u$remapLegacyBioMedium(String fluidName, CallbackInfoReturnable<Fluid> cir) {
        // Removed bio growth mediums, redirected to Psycoflux Regenerative Substrate.
        if (!"biomediumraw".equals(fluidName) && !"biohmediumsterilized".equals(fluidName)) return;
        Fluid psycoflux = FluidRegistry.getFluid("psycofluxregenerativesubstrate");
        if (psycoflux != null) cir.setReturnValue(psycoflux);
    }
}
