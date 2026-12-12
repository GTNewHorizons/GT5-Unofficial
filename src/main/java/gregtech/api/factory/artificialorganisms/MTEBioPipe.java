package gregtech.api.factory.artificialorganisms;

import java.util.Collection;
import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.render.TextureFactory;
import gregtech.common.covers.Cover;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import tectech.thing.metaTileEntity.pipe.MTEBaseFactoryPipe;

public class MTEBioPipe extends MTEBaseFactoryPipe implements AOFactoryElement {

    private static IIconContainer pipeTexture;

    private AOFactoryNetwork network;

    public MTEBioPipe(int aID, String aName) {
        super(aID, aName);
    }

    public MTEBioPipe(MTEBioPipe prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
        return new MTEBioPipe(this);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        ArtificialOrganism AO = network == null ? null : network.getAO();

        tag.setString("species", AO != null ? AO.toString() : "INVALID");
        tag.setString("network", network == null ? "null" : network.toString());
        tag.setString("link", network == null ? "Not connected" : network.getLinkState());
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currenttip, accessor, config);
        NBTTagCompound tag = accessor.getNBTData();
        currenttip.add("Species: " + tag.getString("species"));
        currenttip.add("Network: " + tag.getString("network"));
        currenttip.add("Link: " + tag.getString("link"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        pipeTexture = Textures.BlockIcons.custom("iconsets/BIOPIPE");
        super.registerIcons(aBlockIconRegister);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, int aConnections,
        int colorIndex, boolean aConnected, boolean aRedstone) {
        return new ITexture[] { TextureFactory.of(pipeTexture) };
    }

    @Override
    public String[] getDescription() {
        return new String[] { StatCollector.translateToLocal("GT5U.pipe.bio.desc.0"),
            StatCollector.translateToLocal("GT5U.pipe.bio.desc.1"),
            StatCollector.translateToLocal("GT5U.pipe.bio.desc.2") };
    }

    @Override
    public boolean letsIn(Cover cover) {
        return true;
    }

    @Override
    public boolean letsOut(Cover cover) {
        return true;
    }

    @Override
    public boolean allowCoverOnSide(ForgeDirection side, ItemStack coverItem) {
        return false;
    }

    @Override
    public boolean canConnectOnSide(ForgeDirection side) {
        return true;
    }

    @Override
    public void checkConnections() {
        mCheckConnections = false;
        mConnections = 0;

        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null || base.isDead()) return;

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (!(base.getTileEntityAtSide(dir) instanceof IGregTechTileEntity igte)) continue;
            if (!(igte.getMetaTileEntity() instanceof AOFactoryElement element)) continue;
            if (!canConnectOnSide(dir) || !element.canConnectOnSide(dir.getOpposite())) continue;
            mConnections |= dir.flag;
        }

        if (base instanceof BaseMetaPipeEntity pipe) {
            pipe.updateConnections();
            pipe.syncConnectionToClient();
        }
    }

    @Override
    public void onAdjacentBlockChange(int x, int y, int z) {
        setCheckConnections();
    }

    @Override
    public void onEdgeChanged(AOFactoryElement adjacent) {
        setCheckConnections();
    }

    @Override
    public void getNeighbours(Collection<AOFactoryElement> neighbours) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null || base.isDead()) return;

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (!(base.getTileEntityAtSide(dir) instanceof IGregTechTileEntity igte)) continue;
            if (!(igte.getMetaTileEntity() instanceof AOFactoryElement element)) continue;
            if (!canConnectOnSide(dir) || !element.canConnectOnSide(dir.getOpposite())) continue;
            neighbours.add(element);
        }
    }

    @Override
    public void onBlockDestroyed() {
        super.onBlockDestroyed();
    }

    @Override
    public AOFactoryNetwork getNetwork() {
        return network;
    }

    @Override
    public void setNetwork(AOFactoryNetwork network) {
        this.network = network;
    }

    @Override
    public void onFirstTick(IGregTechTileEntity base) {
        super.onFirstTick(base);

        AOFactoryGrid.INSTANCE.updateElement(this);
    }

    @Override
    public void onRemoval() {
        super.onRemoval();

        AOFactoryGrid.INSTANCE.removeElement(this);
    }
}
