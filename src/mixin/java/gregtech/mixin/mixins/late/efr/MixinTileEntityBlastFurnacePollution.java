package gregtech.mixin.mixins.late.efr;

import static gregtech.common.pollution.PollutionHelper.furnaceAddPollutionOnUpdate;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.tileentities.TileEntityBlastFurnace;
import gregtech.common.pollution.FurnacePollution;

@Mixin(value = TileEntityBlastFurnace.class, remap = false)
public abstract class MixinTileEntityBlastFurnacePollution extends TileEntity {

    @Inject(method = "updateEntity", at = @At("RETURN"), remap = true)
    private void gt5u$addPollution(CallbackInfo ci) {
        if (gt5u$isBurning()) {
            furnaceAddPollutionOnUpdate(
                this.worldObj,
                this.xCoord,
                this.zCoord,
                FurnacePollution.BLAST_FURNACE.getPollution());
        }
    }

    // Newer EFR versions extend the vanilla furnace and have no isBurning of their own
    @Unique
    private boolean gt5u$isBurning() {
        return (Object) this instanceof TileEntityFurnace furnace ? furnace.isBurning()
            : ((TileEntityBlastFurnace) (Object) this).isBurning();
    }
}
