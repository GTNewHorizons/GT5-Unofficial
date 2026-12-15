package gregtech.mixin.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCompressed;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import gregtech.api.GregTechAPI;

@Mixin(Block.class)
public class BlockMixin {

    @Inject(method = "onBlockAdded", at = @At("HEAD"), require = 1)
    private void gt5u$onBlockAdded(World worldIn, int x, int y, int z, CallbackInfo ci) {
        if ((Object) this instanceof BlockCompressed && worldIn != null) {
            GregTechAPI.causeMachineUpdateIfRegistered(
                (Block) (Object) this,
                worldIn,
                x,
                y,
                z,
                worldIn.getBlockMetadata(x, y, z));
        }
    }

    @Inject(method = "breakBlock", at = @At("HEAD"), require = 1)
    private void gt5u$breakBlock(World worldIn, int x, int y, int z, Block blockBroken, int meta, CallbackInfo ci) {
        if ((Object) this instanceof BlockCompressed) {
            GregTechAPI.causeMachineUpdateIfRegistered((Block) (Object) this, worldIn, x, y, z, meta);
        }
    }
}
