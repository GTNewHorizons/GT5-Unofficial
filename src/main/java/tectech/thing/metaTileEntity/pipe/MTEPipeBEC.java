package tectech.thing.metaTileEntity.pipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;

import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.ArrayUtils;

import com.gtnewhorizon.gtnhlib.color.ImmutableColor;
import com.gtnewhorizon.gtnhlib.color.RGBColor;
import com.gtnewhorizon.gtnhlib.util.data.Lazy;

import gregtech.api.enums.Dyes;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Mods;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTUtility;
import gregtech.api.util.tooltip.MarkdownTooltipLoader;
import tectech.mechanics.boseEinsteinCondensate.BECFactoryElement;
import tectech.mechanics.boseEinsteinCondensate.BECFactoryGrid;
import tectech.mechanics.boseEinsteinCondensate.BECFactoryNetwork;

@IMetaTileEntity.SkipGenerateDescription
public class MTEPipeBEC extends MTEBaseFactoryPipe implements BECFactoryElement {

    private BECFactoryNetwork network;
    private int oldColour;

    private Lazy<List<String>> tooltip = null;

    public MTEPipeBEC(int aID, String aName) {
        super(aID, aName);
        mThickness = 3f / 4f;
    }

    public MTEPipeBEC(MTEPipeBEC prototype) {
        super(prototype);

        tooltip = prototype.tooltip;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
        return new MTEPipeBEC(this);
    }

    @Override
    public String[] getDescription() {
        if (tooltip == null) {
            tooltip = new Lazy<>(
                () -> MarkdownTooltipLoader.STANDARD
                    .loadStandardPath(new ResourceLocation(Mods.ModIDs.GREG_TECH, "bec/pipe"), new HashMap<>()));
        }
        return ArrayUtils.addAll(
            super.getDescription(),
            tooltip.get()
                .toArray(GTValues.emptyStringArray));
    }

    private static final ImmutableColor BACKGROUND = RGBColor.fromRGB(0x26252e);
    private static final ImmutableColor BASE_FG = RGBColor.fromRGB(0xdee6e6);

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, int aConnections, int colorIndex,
        boolean aConnected, boolean aRedstone) {

        List<ITexture> textures = new ArrayList<>(2);

        textures.add(
            TextureFactory.builder()
                .addIcon(EM_PIPE)
                .setRGBA(BACKGROUND.toShorts())
                .build());

        textures.add(
            TextureFactory.builder()
                .addIcon(getActive() ? EM_BAR_ACTIVE : EM_BAR)
                .setRGBA(Dyes.getModulation(colorIndex, BASE_FG.toShorts()))
                .build());

        return textures.toArray(new ITexture[0]);
    }

    @Override
    public ConnectionType getConnectionOnSide(ForgeDirection side) {
        return ConnectionType.CONNECTABLE;
    }

    @Override
    public void getNeighbours(Collection<BECFactoryElement> neighbours) {
        IGregTechTileEntity base = getBaseMetaTileEntity();

        if (base == null || base.isDead()) return;

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (this.getConnectionOnSide(dir) != ConnectionType.CONNECTABLE) continue;

            if (!(base.getTileEntityAtSide(dir) instanceof IGregTechTileEntity igte)) continue;

            if (igte.getColorization() != base.getColorization()) continue;

            if (!(igte.getMetaTileEntity() instanceof BECFactoryElement element)) continue;

            if (element.getConnectionOnSide(dir.getOpposite()) != ConnectionType.CONNECTABLE) continue;

            neighbours.add(element);
        }
    }

    @Override
    public void onAdjacentBlockChange(int x, int y, int z) {
        setCheckConnections();
    }

    @Override
    public void onEdgeChanged(BECFactoryElement adjacent) {
        setCheckConnections();
    }

    @Override
    public void checkConnections() {
        mCheckConnections = false;
        mConnections = 0;

        IGregTechTileEntity base = getBaseMetaTileEntity();

        if (base == null || base.isDead()) return;

        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (base.getTileEntityAtSide(side) instanceof IGregTechTileEntity igte) {
                if (igte.getColorization() == base.getColorization()) {
                    if (igte.getMetaTileEntity() instanceof BECFactoryElement element) {
                        if (element.getConnectionOnSide(side.getOpposite()) != ConnectionType.NONE) {
                            mConnections |= side.flag;
                        }
                    }
                }
            }
        }

        if (base instanceof BaseMetaPipeEntity pipe) {
            pipe.updateConnections();
            pipe.syncConnectionToClient();
        }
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
        oldColour = aBaseMetaTileEntity.getColorization();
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
    public void onColorChangeServer(byte aColor) {
        super.onColorChangeServer(aColor);

        IGregTechTileEntity base = getBaseMetaTileEntity();

        if (base == null || base.getTimer() == 0) return;

        if (oldColour == aColor) return;
        oldColour = aColor;

        if (GTUtility.isServer()) {
            BECFactoryGrid.INSTANCE.updateElement(this);
        }
    }
}
