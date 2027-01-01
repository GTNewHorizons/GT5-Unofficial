package gregtech.common.blocks;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.GameRegistry;
import goodgenerator.blocks.regularBlock.BlockTEContainer;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Mods;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.MTEEssentiaInputHatch;

public class BlockEssentiaInputHatch extends BlockTEContainer {

    public BlockEssentiaInputHatch() {
        super(
            "essentiaInputHatch",
            new String[] { Mods.ModIDs.GREG_TECH + ":essentiaInputHatch" },
            GregTechAPI.TAB_GREGTECH);
        setCreativeTab(GregTechAPI.TAB_GREGTECH);
        GameRegistry.registerBlock(this, "essentiaInputHatch");
        GameRegistry.registerTileEntity(MTEEssentiaInputHatch.class, "EssentiaInputHatch");
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return new MTEEssentiaInputHatch();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!player.isSneaking() || player.getHeldItem() != null) return false;
        if (!(world.getTileEntity(x, y, z) instanceof MTEEssentiaInputHatch hatch)) return false;
        if (!world.isRemote) {
            hatch.clear();
            GTUtility.sendChatTrans(player, "essentiaoutputhatch.chat.0");
        }
        return true;
    }
}
