package gregtech.api.factory.artificialorganisms;

import java.util.Collection;
import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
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
    private static IIconContainer pipeTextureRuined;

    private AOFactoryNetwork network;
    boolean isRuined = false;
    boolean queuedHavoc = false;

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
        ArtificialOrganism AO = network.getAO();

        tag.setBoolean("ruined", isRuined);
        tag.setString("species", AO != null ? AO.toString() : "INVALID");
        tag.setString("network", network == null ? "null" : network.toString());
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currenttip, accessor, config);
        NBTTagCompound tag = accessor.getNBTData();
        if (!tag.getBoolean("ruined")) {
            currenttip.add("Species: " + tag.getString("species"));
            currenttip.add("Network: " + tag.getString("network"));
        } else {
            currenttip.add(EnumChatFormatting.RED + "DESTROYED");
            currenttip.add("Connections broken...");
        }
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        getNetwork().initiateHavoc();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        pipeTexture = Textures.BlockIcons.custom("iconsets/BIOPIPE");
        pipeTextureRuined = Textures.BlockIcons.custom("iconsets/BIOPIPE_RUINED");
        super.registerIcons(aBlockIconRegister);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, int aConnections,
        int colorIndex, boolean aConnected, boolean aRedstone) {
        return new ITexture[] { TextureFactory.of(isRuined ? pipeTextureRuined : pipeTexture) };
    }

    // TODO: uncomment when dropped item pr merges

    /*
     * @Override
     * public ArrayList<ItemStack> getDroppedItem() {
     * if (!isRuined) return null;
     * ArrayList<ItemStack> drops = new ArrayList<>();
     * drops.add(Gangue.get(OrePrefixes.dust, 8));
     * drops.add(GTOreDictUnificator.get(OrePrefixes.dust, Materials.Iron, 2));
     * return drops;
     * }
     */

    @Override
    public void onValueUpdate(byte aValue) {
        boolean oldValue = isRuined;
        isRuined = (aValue & 1) == 1;
        if (oldValue != isRuined) getBaseMetaTileEntity().issueTextureUpdate();
    }

    @Override
    public byte getUpdateData() {
        return (byte) (isRuined ? 1 : 0);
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
    public void sentienceEvent() {
        queuedHavoc = true;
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
    public void onPostTick(IGregTechTileEntity base, long aTick) {
        super.onPostTick(base, aTick);
        if (queuedHavoc) {
            isRuined = true;
        }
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

    @Override
    public void saveNBTData(NBTTagCompound nbtTagCompound) {
        super.saveNBTData(nbtTagCompound);
        nbtTagCompound.setBoolean("isRuined", isRuined);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbtTagCompound) {
        super.loadNBTData(nbtTagCompound);
        isRuined = nbtTagCompound.getBoolean("isRuined");
    }
}
