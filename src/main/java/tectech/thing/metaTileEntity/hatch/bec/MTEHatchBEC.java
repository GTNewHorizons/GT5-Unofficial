package tectech.thing.metaTileEntity.hatch.bec;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.ArrayUtils;

import com.gtnewhorizon.gtnhlib.util.data.Lazy;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Mods;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.util.GTUtility;
import gregtech.api.util.tooltip.MarkdownTooltipLoader;
import tectech.mechanics.boseEinsteinCondensate.BECFactoryElement;
import tectech.mechanics.boseEinsteinCondensate.BECFactoryGrid;
import tectech.mechanics.boseEinsteinCondensate.BECFactoryNetwork;
import tectech.thing.metaTileEntity.hatch.MTEBaseFactoryHatch;
import tectech.thing.metaTileEntity.multi.base.MTEBECMultiblockBase;

@IMetaTileEntity.SkipGenerateDescription
public class MTEHatchBEC extends MTEBaseFactoryHatch implements BECFactoryElement {

    private BECFactoryNetwork network;
    private Lazy<List<String>> tooltip = null;

    private final HashSet<MTEBECMultiblockBase<?>> controllers = new HashSet<>();

    protected MTEHatchBEC(MTEHatchBEC prototype) {
        super(prototype);
    }

    public MTEHatchBEC(int aID, String aName, int aTier) {
        super(aID, aName, aTier, null);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity igte) {
        return new MTEHatchBEC(this);
    }

    @Override
    public boolean isGivingInformation() {
        return true;
    }

    @Override
    public void getInfoData(List<IChatComponent> data) {
        super.getInfoData(data);

        data.add(
            new ChatComponentTranslation(
                "tt.infodata.bec.network",
                network == null ? new ChatComponentTranslation("GT5U.infodata.none") : network.id));
    }

    @Override
    public BECFactoryElement.ConnectionType getConnectionOnSide(ForgeDirection side) {
        return side == getBaseMetaTileEntity().getFrontFacing() ? BECFactoryElement.ConnectionType.CONNECTABLE
            : BECFactoryElement.ConnectionType.NONE;
    }

    @Override
    public void getNeighbours(Collection<BECFactoryElement> neighbours) {
        IGregTechTileEntity base = getBaseMetaTileEntity();

        if (base == null || base.isDead()) return;

        if (base.getTileEntityAtSide(base.getFrontFacing()) instanceof IGregTechTileEntity igte) {
            if (igte.getColorization() == base.getColorization()) {
                if (igte.getMetaTileEntity() instanceof BECFactoryElement element) {
                    neighbours.add(element);
                }
            }
        }

        neighbours.addAll(controllers);
    }

    @Override
    public String[] getDescription() {
        if (tooltip == null) {
            tooltip = new Lazy<>(
                () -> MarkdownTooltipLoader.STANDARD
                    .loadStandardPath(new ResourceLocation(Mods.ModIDs.GREG_TECH, "bec/hatch"), new HashMap<>()));
        }
        return ArrayUtils.addAll(
            super.getDescription(),
            tooltip.get()
                .toArray(GTValues.emptyStringArray));
    }

    @Override
    public BECFactoryNetwork getNetwork() {
        return network;
    }

    @Override
    public void setNetwork(BECFactoryNetwork network) {
        this.network = network;
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);

        if (GTUtility.isServer()) {
            BECFactoryGrid.INSTANCE.updateElement(this);
        }
    }

    @Override
    public void onRemoval() {
        super.onRemoval();

        if (GTUtility.isServer()) {
            BECFactoryGrid.INSTANCE.removeElement(this);
        }
    }

    @Override
    public void onUnload() {
        super.onUnload();

        if (GTUtility.isServer()) {
            BECFactoryGrid.INSTANCE.removeElement(this);
        }
    }

    @Override
    public void onFacingChange() {
        super.onFacingChange();

        if (GTUtility.isServer()) {
            BECFactoryGrid.INSTANCE.updateElement(this);
        }
    }

    @Override
    public void onColorChangeServer(byte aColor) {
        if (GTUtility.isServer()) {
            BECFactoryGrid.INSTANCE.updateElement(this);
        }
    }

    public void addController(MTEBECMultiblockBase<?> controller) {
        controllers.add(controller);
        // multiblock is responsible for updating the network
    }

    public void removeController(MTEBECMultiblockBase<?> controller) {
        controllers.remove(controller);
        // multiblock is responsible for updating the network
    }
}
