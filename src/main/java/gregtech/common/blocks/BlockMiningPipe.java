package gregtech.common.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Textures;

/** A mining pipe column has pipe blocks of meta {@link #PIPE} and a tip block of meta {@link #TIP} at the bottom. */
public class BlockMiningPipe extends Block {

    public static final int PIPE = 0;
    public static final int TIP = 1;
    private static final int NOTIFY_NEIGHBOURS_AND_CLIENTS = 3;

    private final String unlocalizedName;

    public BlockMiningPipe() {
        super(Material.iron);
        unlocalizedName = "gt.blockminingpipe";
        setBlockName(unlocalizedName);
        setHardness(6.0F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("wrench", 0);
        setPostBounds();
        GameRegistry.registerBlock(this, ItemBlockMiningPipe.class, getUnlocalizedName());
        ItemList.MiningPipe.set(new ItemStack(this, 1, PIPE));
    }

    public static boolean isMiningPipe(IBlockAccess world, int x, int y, int z) {
        return isMiningPipeOrTip(world, x, y, z) && world.getBlockMetadata(x, y, z) == PIPE;
    }

    public static boolean isMiningPipeTip(IBlockAccess world, int x, int y, int z) {
        return isMiningPipeOrTip(world, x, y, z) && world.getBlockMetadata(x, y, z) == TIP;
    }

    public static boolean isMiningPipeOrTip(IBlockAccess world, int x, int y, int z) {
        return world.getBlock(x, y, z) == GregTechAPI.sBlockMiningPipe;
    }

    public static void placeMiningPipe(World world, int x, int y, int z) {
        world.setBlock(x, y, z, GregTechAPI.sBlockMiningPipe, PIPE, NOTIFY_NEIGHBOURS_AND_CLIENTS);
    }

    public static void placeMiningPipeTip(World world, int x, int y, int z) {
        world.setBlock(x, y, z, GregTechAPI.sBlockMiningPipe, TIP, NOTIFY_NEIGHBOURS_AND_CLIENTS);
    }

    @Override
    public String getUnlocalizedName() {
        return unlocalizedName;
    }

    @Override
    public void registerBlockIcons(IIconRegister iconRegister) {}

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int ordinalSide, int meta) {
        return meta == TIP ? Textures.BlockIcons.BLOCK_MINING_PIPE_TIP.getIcon()
            : Textures.BlockIcons.BLOCK_MINING_PIPE.getIcon();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        if (world.getBlockMetadata(x, y, z) == TIP) setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        else setPostBounds();
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setPostBounds();
    }

    private void setPostBounds() {
        final float POST_MIN = 6 / 16F;
        final float POST_MAX = 10 / 16F;
        setBlockBounds(POST_MIN, 0.0F, POST_MIN, POST_MAX, 1.0F, POST_MAX);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return false;
    }

    @Override
    public int damageDropped(int meta) {
        return PIPE;
    }

    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        list.add(new ItemStack(item, 1, PIPE));
    }

    public static class ItemBlockMiningPipe extends ItemBlock {

        public ItemBlockMiningPipe(Block block) {
            super(block);
            setMaxDamage(0);
            setHasSubtypes(true);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return field_150939_a.getUnlocalizedName() + "." + stack.getItemDamage();
        }

        @Override
        public int getMetadata(int meta) {
            return meta;
        }
    }
}
