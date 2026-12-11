package gregtech.api.factory.artificialorganisms;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.render.TextureFactory;
import it.unimi.dsi.fastutil.Pair;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import tectech.thing.metaTileEntity.hatch.MTEBaseFactoryHatch;

public class MTEHatchAOOutput extends MTEBaseFactoryHatch implements AOFactoryElement, IAOStorageComponent {

    // Blank placeholder; renders invisible until the texture is added.
    public static final IIconContainer BIO_HATCH_OUTPUT = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/BIOHATCH_OUTPUT");

    protected ArtificialOrganism currentSpecies;
    private AOFactoryNetwork network;

    public MTEHatchAOOutput(int aID, String aName, String aNameRegional, int aTier) {
        super(aID, aName, aTier, new String[] { "Distributes Artificial Organisms" });
    }

    public MTEHatchAOOutput(MTEHatchAOOutput prototype) {
        super(prototype);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        ArtificialOrganism AO = network.getAO();

        tag.setString("species", AO != null ? AO.toString() : "INVALID");
        tag.setString("network", network == null ? "null" : network.toString());
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currenttip, accessor, config);
        currenttip.add(
            "Species: " + accessor.getNBTData()
                .getString("species"));
        currenttip.add(
            "Network: " + accessor.getNBTData()
                .getString("network"));
    }

    @Override
    public ITexture[] getTexturesActive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(BIO_HATCH_OUTPUT) };
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(BIO_HATCH_OUTPUT) };
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEHatchAOOutput(this);
    }

    @Override
    public ConnectionType getConnectionType() {
        return ConnectionType.BIO;
    }

    @Override
    public boolean canConnectOnSide(ForgeDirection side) {
        return side == getBaseMetaTileEntity().getFrontFacing();
    }

    public void setSpecies(ArtificialOrganism species) {
        currentSpecies = species;
    }

    @Override
    public List<Pair<Class<?>, Object>> getComponents() {
        return Collections.singletonList(Pair.of(IAOStorageComponent.class, this));
    }

    @Override
    public ArtificialOrganism getAO() {
        return currentSpecies;
    }

    // Hatches only have one connectable face, so this will just check that face
    @Override
    public void getNeighbours(Collection<AOFactoryElement> neighbours) {
        IGregTechTileEntity base = getBaseMetaTileEntity();

        if (base == null || base.isDead()) return;
        ForgeDirection dir = base.getFrontFacing();
        if (base.getTileEntityAtSide(dir) instanceof IGregTechTileEntity igte
            && igte.getMetaTileEntity() instanceof AOFactoryElement element
            && element.canConnectOnSide(dir.getOpposite())) {
            neighbours.add(element);
        }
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
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);

        AOFactoryGrid.INSTANCE.updateElement(this);
    }

    @Override
    public void onRemoval() {
        super.onRemoval();

        AOFactoryGrid.INSTANCE.removeElement(this);
    }

    @Override
    public void onFacingChange() {
        super.onFacingChange();

        AOFactoryGrid.INSTANCE.updateElement(this);
    }
}
