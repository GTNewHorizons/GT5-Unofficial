package gregtech.common.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;

/** An iron door with high hardness and blast resistance. Redstone opens it, and a hand click doesn't. */
public class BlockReinforcedDoor extends BlockDoor {

    private final String unlocalizedName;

    public BlockReinforcedDoor() {
        super(Material.iron);
        unlocalizedName = "gt.blockreinforceddoor";
        setBlockName(unlocalizedName);
        // `BlockDoor.registerBlockIcons()` appends `_upper` and `_lower` to this name for the two halves
        setBlockTextureName("gregtech:iconsets/REINFORCED_DOOR");
        setHardness(50.0F);
        setResistance(150.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 2);
        disableStats();
        GameRegistry.registerBlock(this, null, unlocalizedName);
        ItemList.ReinforcedDoor.set(new ItemReinforcedDoor(this));
    }

    @Override
    public String getUnlocalizedName() {
        return unlocalizedName;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        final int UPPER_HALF = 8;
        return (meta & UPPER_HALF) == 0 ? ItemList.ReinforcedDoor.getItem() : null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z) {
        return ItemList.ReinforcedDoor.getItem();
    }

    public static class ItemReinforcedDoor extends ItemDoor {

        private final Block door;

        public ItemReinforcedDoor(Block door) {
            super(Material.iron);
            this.door = door;
            setUnlocalizedName("gt.reinforceddoor");
            setTextureName("gregtech:gt.reinforceddoor");
            setMaxStackSize(8);
            setCreativeTab(GregTechAPI.TAB_GREGTECH);
            GameRegistry.registerItem(this, "gt.reinforceddoor");
        }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int ordinalSide, float hitX, float hitY, float hitZ) {
            if (ordinalSide != ForgeDirection.UP.ordinal()) return false;
            final int doorY = y + 1;
            if (!(player.canPlayerEdit(x, doorY, z, ordinalSide, stack)
                && player.canPlayerEdit(x, doorY + 1, z, ordinalSide, stack)
                && door.canPlaceBlockAt(world, x, doorY, z))) return false;

            // the facing that `ItemDoor.onItemUse()` computes from the player's yaw
            final int facing = MathHelper.floor_double((player.rotationYaw + 180.0F) * 4.0F / 360.0F - 0.5D) & 3;
            placeDoorBlock(world, x, doorY, z, facing, door);
            stack.stackSize--;
            return true;
        }
    }
}
