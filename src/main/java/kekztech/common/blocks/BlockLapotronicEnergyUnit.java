package kekztech.common.blocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTUtility;
import gregtech.common.misc.GTStructureChannels;
import kekztech.common.itemBlocks.ItemBlockLapotronicEnergyUnit;
import kekztech.common.tileentities.TileEntityLSCOrientation;

public class BlockLapotronicEnergyUnit extends BaseGTUpdateableBlock {

    private static final BlockLapotronicEnergyUnit INSTANCE = new BlockLapotronicEnergyUnit();
    private static int renderId;

    public enum IconBaseSide implements IIconContainer {

        INSTANCE;

        @Override
        public IIcon getIcon() {
            return BlockLapotronicEnergyUnit.INSTANCE.iconBaseSide;
        }

        @Override
        public IIcon getOverlayIcon() {
            return null;
        }

        @Override
        public ResourceLocation getTextureFile() {
            return TextureMap.locationBlocksTexture;
        }
    }

    static {
        // technically, this page is owned by me, glee8e, however, I'm kind enough to spare 1 for kekztech since
        // this is basically abandon ware by now.
        GTUtility.addTexturePage((byte) 42);
        Textures.BlockIcons.setCasingTexture((byte) 42, (byte) 127, TextureFactory.of(IconBaseSide.INSTANCE));
    }

    private IIcon iconBaseSide;
    private IIcon iconBaseTop;
    private IIcon iconLapoEmptySide;
    private IIcon iconLapoEmptyTop;
    private IIcon iconLapoEVSide;
    private IIcon iconLapoEVTop;
    private IIcon iconLapoIVSide;
    private IIcon iconLapoIVTop;
    private IIcon iconLapoLuVSide;
    private IIcon iconLapoLuVTop;
    private IIcon iconLapoZPMSide;
    private IIcon iconLapoZPMTop;
    private IIcon iconLapoUVSide;
    private IIcon iconLapoUVTop;
    private IIcon iconUltimateSide;
    private IIcon iconUltimateTop;
    private IIcon iconUltimateExtremeSide;
    private IIcon iconUltimateExtremeTop;
    private IIcon iconUltimateInsaneSide;
    private IIcon iconUltimateInsaneTop;
    private IIcon iconUltimateMegaSide;
    private IIcon iconUltimateMegaTop;

    private BlockLapotronicEnergyUnit() {
        super(Material.iron);
    }

    public static Block registerBlock() {
        final String blockName = "kekztech_lapotronicenergyunit_block";
        INSTANCE.setBlockName(blockName);
        INSTANCE.setCreativeTab(CreativeTabs.tabMisc);
        INSTANCE.setHardness(5.0f);
        INSTANCE.setResistance(6.0f);
        GameRegistry.registerBlock(INSTANCE, ItemBlockLapotronicEnergyUnit.class, blockName);
        GameRegistry.registerTileEntity(TileEntityLSCOrientation.class, "kekztech:LSCOrientation");

        int value = 1;
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 6), value++);
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 7), value++);
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 1), value++);
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 2), value++);
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 3), value++);
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 4), value++);
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 5), value++);
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 8), value++);
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 9), value++);
        GTStructureChannels.LSC_CAPACITOR.registerAsIndicator(new ItemStack(INSTANCE, 1, 10), value++);

        return INSTANCE;
    }

    public static void setRenderId(int id) {
        renderId = id;
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new TileEntityLSCOrientation();
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int metadata) {
        super.breakBlock(world, x, y, z, block, metadata);
        world.removeTileEntity(x, y, z);
    }

    public static ExtendedFacing getFacing(IBlockAccess world, int x, int y, int z) {
        return world.getTileEntity(x, y, z) instanceof TileEntityLSCOrientation orientation ? orientation.getFacing()
            : null;
    }

    @Override
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        int meta = world.getBlockMetadata(x, y, z);
        ExtendedFacing facing = getFacing(world, x, y, z);
        return facing == null ? getIcon(side, meta) : getOrientedIcon(side, meta, facing.getRelativeUpInWorld());
    }

    public IIcon getOrientedIcon(int side, int meta, ForgeDirection up) {
        ForgeDirection face = ForgeDirection.getOrientation(side);
        return getIcon(face == up || face == up.getOpposite() ? 1 : 2, meta);
    }

    @Override
    public void registerBlockIcons(IIconRegister ir) {
        iconBaseSide = ir.registerIcon("kekztech:LSCBase_side");
        iconBaseTop = ir.registerIcon("kekztech:LSCBase_top");
        iconLapoEmptySide = ir.registerIcon("kekztech:LapotronicEnergyUnit6_side");
        iconLapoEmptyTop = ir.registerIcon("kekztech:LapotronicEnergyUnit6_top");
        iconLapoEVSide = ir.registerIcon("kekztech:LapotronicEnergyUnit7_side");
        iconLapoEVTop = ir.registerIcon("kekztech:LapotronicEnergyUnit7_top");
        iconLapoIVSide = ir.registerIcon("kekztech:LapotronicEnergyUnit1_side");
        iconLapoIVTop = ir.registerIcon("kekztech:LapotronicEnergyUnit1_top");
        iconLapoLuVSide = ir.registerIcon("kekztech:LapotronicEnergyUnit2_side");
        iconLapoLuVTop = ir.registerIcon("kekztech:LapotronicEnergyUnit2_top");
        iconLapoZPMSide = ir.registerIcon("kekztech:LapotronicEnergyUnit3_side");
        iconLapoZPMTop = ir.registerIcon("kekztech:LapotronicEnergyUnit3_top");
        iconLapoUVSide = ir.registerIcon("kekztech:LapotronicEnergyUnit4_side");
        iconLapoUVTop = ir.registerIcon("kekztech:LapotronicEnergyUnit4_top");
        iconUltimateSide = ir.registerIcon("kekztech:UltimateEnergyUnit_side");
        iconUltimateTop = ir.registerIcon("kekztech:UltimateEnergyUnit_top");
        iconUltimateExtremeSide = ir.registerIcon("kekztech:ReallyUltimateEnergyUnit_side");
        iconUltimateExtremeTop = ir.registerIcon("kekztech:ReallyUltimateEnergyUnit_top");
        iconUltimateInsaneSide = ir.registerIcon("kekztech:InsanelyUltimateEnergyUnit_side");
        iconUltimateInsaneTop = ir.registerIcon("kekztech:InsanelyUltimateEnergyUnit_top");
        iconUltimateMegaSide = ir.registerIcon("kekztech:MegaUltimateEnergyUnit_side");
        iconUltimateMegaTop = ir.registerIcon("kekztech:MegaUltimateEnergyUnit_top");
    }

    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        // Multi casing
        list.add(new ItemStack(item, 1, 0));
        // Empty capacitor
        list.add(new ItemStack(item, 1, 6));
        // Lapo capacitors EV - UV
        list.add(new ItemStack(item, 1, 7));
        list.add(new ItemStack(item, 1, 1));
        list.add(new ItemStack(item, 1, 2));
        list.add(new ItemStack(item, 1, 3));
        list.add(new ItemStack(item, 1, 4));
        // Ultimate battery
        list.add(new ItemStack(item, 1, 5));
        // UEV Cap
        list.add(new ItemStack(item, 1, 8));
        // UIV Cap
        list.add(new ItemStack(item, 1, 9));
        // UMV Cap
        list.add(new ItemStack(item, 1, 10));
    }

    @Override
    public IIcon getIcon(int side, int meta) {
        switch (meta) {
            case 0:
                return (side < 2) ? iconBaseTop : iconBaseSide;
            case 1:
                return (side < 2) ? iconLapoIVTop : iconLapoIVSide;
            case 2:
                return (side < 2) ? iconLapoLuVTop : iconLapoLuVSide;
            case 3:
                return (side < 2) ? iconLapoZPMTop : iconLapoZPMSide;
            case 4:
                return (side < 2) ? iconLapoUVTop : iconLapoUVSide;
            case 5:
                return (side < 2) ? iconUltimateTop : iconUltimateSide;
            case 6:
                return (side < 2) ? iconLapoEmptyTop : iconLapoEmptySide;
            case 7:
                return (side < 2) ? iconLapoEVTop : iconLapoEVSide;
            case 8:
                return (side < 2) ? iconUltimateExtremeTop : iconUltimateExtremeSide;
            case 9:
                return (side < 2) ? iconUltimateInsaneTop : iconUltimateInsaneSide;
            case 10:
                return (side < 2) ? iconUltimateMegaTop : iconUltimateMegaSide;
            default:
                return iconUltimateTop;
        }
    }
}
