package gregtech.common.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.common.render.GTRendererBlock;
import gregtech.common.tileentities.machines.basic.MTEModificationTable;

public class BlockModificationTableTop extends Block {

    public BlockModificationTableTop() {
        super(new MaterialMachines());
        setBlockName("gt.blockmodificationtabletop");
        setHardness(1.0F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
        setLightOpacity(0);
        GameRegistry.registerBlock(this, null, "gt.blockmodificationtabletop");
    }

    private static boolean hasTable(IBlockAccess world, int x, int y, int z) {
        return world.getTileEntity(x, y - 1, z) instanceof IGregTechTileEntity base
            && base.getMetaTileEntity() instanceof MTEModificationTable;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (!world.isRemote && !hasTable(world, x, y, z)) world.setBlockToAir(x, y, z);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        return GregTechAPI.sBlockMachines.onBlockActivated(world, x, y - 1, z, player, side, hitX, hitY, hitZ);
    }

    @Override
    public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player) {
        GregTechAPI.sBlockMachines.onBlockClicked(world, x, y - 1, z, player);
    }

    @Override
    public String getHarvestTool(int meta) {
        return GregTechAPI.sBlockMachines.getHarvestTool(meta);
    }

    @Override
    public int getHarvestLevel(int meta) {
        return GregTechAPI.sBlockMachines.getHarvestLevel(meta);
    }

    @Override
    public float getPlayerRelativeBlockHardness(EntityPlayer player, World world, int x, int y, int z) {
        if (!hasTable(world, x, y, z)) return super.getPlayerRelativeBlockHardness(player, world, x, y, z);
        return GregTechAPI.sBlockMachines.getPlayerRelativeBlockHardness(player, world, x, y - 1, z);
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        if (!hasTable(world, x, y, z)) return super.removedByPlayer(world, player, x, y, z, willHarvest);
        return GregTechAPI.sBlockMachines.removedByPlayer(world, player, x, y - 1, z, willHarvest);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        if (!hasTable(world, x, y, z)) return;
        GregTechAPI.sBlockMachines.harvestBlock(world, player, x, y - 1, z, world.getBlockMetadata(x, y - 1, z));
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z) {
        if (!hasTable(world, x, y, z)) return null;
        return GregTechAPI.sBlockMachines.getPickBlock(target, world, x, y - 1, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x, y - 1, z, x + 1, y + 1, z + 1);
    }

    @Override
    public boolean canBeReplacedByLeaves(IBlockAccess world, int x, int y, int z) {
        return false;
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
    public int getRenderType() {
        return GTRendererBlock.RENDER_ID;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister iconRegister) {}

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return GregTechAPI.sBlockMachines.getIcon(side, meta);
    }
}
