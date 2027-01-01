package gregtech.mixin.mixins.late.ic2;

import java.util.ArrayList;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;

import ic2.core.Ic2Items;

@Mixin(ic2.core.block.reactor.block.BlockReactorChamber.class)
public class MixinReactorChamberDrop extends Block {

    protected MixinReactorChamberDrop(Material materialIn) {
        super(materialIn);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int metadata, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<>();
        drops.add(Ic2Items.advancedMachine.copy());
        return drops;
    }
}
