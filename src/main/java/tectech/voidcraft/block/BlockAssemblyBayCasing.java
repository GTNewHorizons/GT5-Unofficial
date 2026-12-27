package tectech.voidcraft.block;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.IBlockAccess;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.blocks.BlockCasingsAbstract;
import gregtech.common.blocks.ItemCasings;
import gregtech.common.blocks.MaterialCasings;

/**
 * The Assembly Bay Casing — the structure blocks of the Voidcraft and Voidbase assemblers' bays and control rooms
 * (see {@code AssemblyBayLayout}): white hull plating, deck plating, black frame, a light-blue light strip and the
 * hologram projector. Casing texture ids {@link #TEXTURE_ID_BASE} + meta (TecTech's texture page 7, slots 80+).
 */
public class BlockAssemblyBayCasing extends BlockCasingsAbstract {

    public static final int HULL = 0;
    public static final int DECK = 1;
    public static final int FRAME = 2;
    public static final int LIGHT = 3;
    public static final int PROJECTOR = 4;

    /** The number of metas. */
    public static final int METAS = 5;

    /** The casing texture id of meta 0 (texture page 7, slot 80). Hatches on the white hull use this id. */
    public static final int TEXTURE_ID_BASE = 7 * 128 + 80;

    public static BlockAssemblyBayCasing INSTANCE;

    private IIcon hull;
    private IIcon deck;
    private IIcon frame;
    private IIcon light;
    private IIcon projector;

    public BlockAssemblyBayCasing() {
        super(ItemCasings.class, "gt.voidcraft_bay_casing", MaterialCasings.INSTANCE, METAS);
    }

    /** Create and register the block (call once, in the load phase, before the assemblers are constructed). */
    public static void run() {
        if (INSTANCE == null) {
            INSTANCE = new BlockAssemblyBayCasing();
        }
    }

    @Override
    public int getTextureIndex(int aMeta) {
        return TEXTURE_ID_BASE + Math.max(0, Math.min(METAS - 1, aMeta));
    }

    /** No machine-metal tint: the hull is meant to read pure white. */
    @Override
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return 0xFFFFFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        hull = register.registerIcon("gregtech:iconsets/VOIDCRAFT_BAY_HULL");
        deck = register.registerIcon("gregtech:iconsets/VOIDCRAFT_BAY_DECK");
        frame = register.registerIcon("gregtech:iconsets/VOIDCRAFT_BAY_FRAME");
        light = register.registerIcon("gregtech:iconsets/VOIDCRAFT_BAY_LIGHT");
        projector = register.registerIcon("gregtech:iconsets/VOIDCRAFT_BAY_PROJECTOR");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        switch (meta) {
            case DECK:
                return deck;
            case FRAME:
                return frame;
            case LIGHT:
                return light;
            case PROJECTOR:
                return side == 1 ? projector : frame; // the emitter lens faces up
            default:
                return hull;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        return getIcon(side, world.getBlockMetadata(x, y, z));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int i = 0; i < METAS; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("gt.voidcraft_bay_casing.tooltip"));
    }
}
