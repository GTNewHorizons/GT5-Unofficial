package gregtech.common.tileentities.machines.multi.artificialorganisms;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.item.ItemStackNBT;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.factory.artificialorganisms.AOFactoryElement;
import gregtech.api.factory.artificialorganisms.IAOStorageComponent;
import gregtech.api.factory.artificialorganisms.MTEHatchAOInput;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.render.TextureFactory;
import it.unimi.dsi.fastutil.Pair;

/**
 * AO receiver hatch that pulls its species from a Data Stick linked Evolution Chamber instead of a physical pipe
 * network.
 */
@IMetaTileEntity.SkipGenerateName
public class MTEHatchAOWirelessInput extends MTEHatchAOInput implements IAOStorageComponent {

    // Blank placeholder; renders invisible until the texture is added.
    public static final IIconContainer BIO_HATCH_WIRELESS = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/BIOHATCH_WIRELESS");

    private int controllerX, controllerY, controllerZ;
    private boolean controllerSet;
    private transient MTEEvolutionChamber controller;

    public MTEHatchAOWirelessInput(int aID, String aName, String aNameRegional, int aTier) {
        super(aID, aName, aNameRegional, aTier);
    }

    public MTEHatchAOWirelessInput(MTEHatchAOWirelessInput prototype) {
        super(prototype);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEHatchAOWirelessInput(this);
    }

    // Wireless hatches never join the physical AO network: the singleton network only carries this storage component.
    @Override
    public boolean canConnectOnSide(ForgeDirection side) {
        return false;
    }

    @Override
    public void getNeighbours(Collection<AOFactoryElement> neighbours) {}

    @Override
    public List<Pair<Class<?>, Object>> getComponents() {
        return Collections.singletonList(Pair.of(IAOStorageComponent.class, this));
    }

    @Override
    public ArtificialOrganism getAO() {
        MTEEvolutionChamber chamber = getController();
        return chamber == null ? null : chamber.currentSpecies;
    }

    private MTEEvolutionChamber getController() {
        if (!controllerSet || controller == null) return null;
        if (controller.getBaseMetaTileEntity() == null) return null;
        return controller;
    }

    private void resolveController() {
        controller = null;
        World world = getBaseMetaTileEntity().getWorld();
        TileEntity tile = world.getTileEntity(controllerX, controllerY, controllerZ);
        if (tile instanceof IGregTechTileEntity gtTile
            && gtTile.getMetaTileEntity() instanceof MTEEvolutionChamber chamber) {
            controller = chamber;
        }
    }

    private boolean tryLinkDataStick(EntityPlayer aPlayer) {
        ItemStack dataStick = aPlayer.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(dataStick, false, true)) return false;
        if (!"EvolutionChamber".equals(ItemStackNBT.getString(dataStick, "type"))) return false;

        NBTTagCompound tag = dataStick.stackTagCompound;
        int x = tag.getInteger("x");
        int y = tag.getInteger("y");
        int z = tag.getInteger("z");

        TileEntity tile = getBaseMetaTileEntity().getWorld()
            .getTileEntity(x, y, z);
        if (!(tile instanceof IGregTechTileEntity gtTile)
            || !(gtTile.getMetaTileEntity() instanceof MTEEvolutionChamber chamber)) {
            aPlayer.addChatMessage(new ChatComponentTranslation("GT5U.chat.link.no_evolution_chamber"));
            return true;
        }

        controllerX = x;
        controllerY = y;
        controllerZ = z;
        controllerSet = true;
        controller = chamber;
        aPlayer.addChatMessage(new ChatComponentTranslation("GT5U.chat.link.success"));
        return true;
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        if (aBaseMetaTileEntity.getWorld().isRemote) return true;
        if (tryLinkDataStick(aPlayer)) return true;
        return super.onRightclick(aBaseMetaTileEntity, aPlayer);
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide() && aTick % 100 == 5 && controllerSet && getController() == null) {
            resolveController();
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        if (controllerSet) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("x", controllerX);
            tag.setInteger("y", controllerY);
            tag.setInteger("z", controllerZ);
            aNBT.setTag("controller", tag);
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        if (aNBT.hasKey("controller")) {
            NBTTagCompound tag = aNBT.getCompoundTag("controller");
            controllerX = tag.getInteger("x");
            controllerY = tag.getInteger("y");
            controllerZ = tag.getInteger("z");
            controllerSet = true;
        }
    }

    @Override
    public ITexture[] getTexturesActive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(BIO_HATCH_WIRELESS) };
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(BIO_HATCH_WIRELESS) };
    }

    @Override
    public String getLocalName() {
        return StatCollector.translateToLocal("gt.blockmachines.hatch.biowirelessinput.name");
    }

    @Override
    public String[] getDescription() {
        return new String[] { "Receives Artificial Organisms wirelessly",
            "Left-click the HMC controller with a Data Stick, then right-click this hatch" };
    }
}
