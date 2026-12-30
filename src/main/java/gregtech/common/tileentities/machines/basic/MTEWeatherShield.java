package gregtech.common.tileentities.machines.basic;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.enums.GTValues.V;
import static gregtech.api.enums.Textures.BlockIcons.MACHINE_CASINGS;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_WEATHER_SHIELD;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_WEATHER_SHIELD_GLOW;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTETieredMachineBlock;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.WeatherShieldField;
import gregtech.common.gui.modularui.singleblock.MTEWeatherShieldGui;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEWeatherShield extends MTETieredMachineBlock {

    private WeatherShieldField field;
    private boolean resumeExpanded;
    private boolean showWorkArea;
    private long usage;

    @Override
    public String[] getDescription() {
        int base = WeatherShieldField.baseRadius(mTier);
        long cost = WeatherShieldField.consumption(mTier);
        return new String[] { StatCollector.translateToLocal("GT5U.weather_shield.tooltip.protection"),
            StatCollector.translateToLocalFormatted("GT5U.weather_shield.tooltip.radius", base, base * 4),
            StatCollector.translateToLocalFormatted(
                "GT5U.weather_shield.tooltip.energy",
                formatNumber(cost),
                formatNumber(cost * WeatherShieldField.STARTUP_TICKS)),
            StatCollector.translateToLocal("GT5U.weather_shield.tooltip.discharge"),
            StatCollector.translateToLocal("GT5U.weather_shield.tooltip.unload") };
    }

    public boolean isShowWorkArea() {
        return showWorkArea;
    }

    public void setShowWorkArea(boolean show) {
        showWorkArea = show;
        markDirty();
    }

    public long getUsage() {
        return usage;
    }

    public int getRadius() {
        return field == null ? 0 : field.radius();
    }

    public String status(int radius) {
        String state = radius == 0 ? "off" : radius == WeatherShieldField.baseRadius(mTier) ? "base" : "expanded";
        return StatCollector.translateToLocal("GT5U.weather_shield." + state);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity tile, EntityPlayer player) {
        if (tile.isServerSide()) openGui(player);
        return true;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        return new MTEWeatherShieldGui(this).build(data, sync, settings);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        tag.setInteger("shieldRadius", getRadius());
        tag.setLong("shieldUsage", usage);
    }

    @Override
    public void getWailaBody(ItemStack stack, List<String> lines, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(stack, lines, accessor, config);
        NBTTagCompound tag = accessor.getNBTData();
        int radius = tag.getInteger("shieldRadius");
        lines.add(status(radius));
        lines.add(StatCollector.translateToLocalFormatted("GT5U.weather_shield.radius", radius));
        lines.add(StatCollector.translateToLocalFormatted("GT5U.weather_shield.usage", tag.getLong("shieldUsage")));
    }

    public MTEWeatherShield(int id, String name, String regionalName, int tier) {
        super(id, name, regionalName, tier, 0, new String[0]);
    }

    private MTEWeatherShield(MTEWeatherShield prototype) {
        super(prototype.mName, prototype.mTier, 0, prototype.mDescriptionArray, prototype.mTextures);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new MTEWeatherShield(this);
    }

    @Override
    public void onPreTick(IGregTechTileEntity tile, long tick) {
        if (!tile.isServerSide()) return;
        boolean enabled = tile.isAllowedToWork() && !tile.getRedstone();
        if (!enabled && !showWorkArea) {
            if (field != null || tile.isActive()) onDisableWorking();
            return;
        }
        if (field == null) {
            field = new WeatherShieldField(tile.getXCoord(), tile.getYCoord(), tile.getZCoord(), mTier, resumeExpanded);
            field.register(tile.getWorld());
        }
        field.setDisplayState(enabled, showWorkArea);
        if (!enabled) {
            usage = 0;
            if (tile.isActive()) tile.setActive(false);
            return;
        }
        var world = tile.getWorld();
        usage = field.tick(world, tile.getStoredEU(), world.isRaining() && !world.provider.hasNoSky);
        if (usage > 0) tile.decreaseStoredEnergyUnits(usage, false);
        resumeExpanded = field.canResume();
        if (tile.isActive() != field.isExpanded()) tile.setActive(field.isExpanded());
    }

    @Override
    public void onDisableWorking() {
        onUnload();
        getBaseMetaTileEntity().setActive(false);
    }

    @Override
    public void onRemoval() {
        onUnload();
    }

    @Override
    public void onUnload() {
        usage = 0;
        if (field != null) {
            field.remove(getBaseMetaTileEntity().getWorld());
            field = null;
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        tag.setBoolean("resumeExpanded", resumeExpanded);
        tag.setBoolean("showWorkArea", showWorkArea);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        resumeExpanded = tag.getBoolean("resumeExpanded");
        showWorkArea = tag.getBoolean("showWorkArea");
    }

    @Override
    public boolean willExplodeInRain() {
        return false;
    }

    @Override
    public long getMinimumStoredEU() {
        return 0;
    }

    @Override
    public long maxEUStore() {
        return 1200 * WeatherShieldField.consumption(mTier);
    }

    @Override
    public long maxEUInput() {
        return V[mTier];
    }

    @Override
    public long maxAmperesIn() {
        return 2;
    }

    @Override
    public boolean isEnetInput() {
        return true;
    }

    @Override
    public boolean isInputFacing(ForgeDirection side) {
        return true;
    }

    @Override
    public boolean isFacingValid(ForgeDirection side) {
        return true;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity tile, int index, ForgeDirection side, ItemStack stack) {
        return false;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity tile, int index, ForgeDirection side, ItemStack stack) {
        return false;
    }

    @Override
    public ITexture[][][] getTextureSet(ITexture[] textures) {
        return null;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity tile, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        ITexture casing = MACHINE_CASINGS[mTier][color + 1];
        if (side != ForgeDirection.UP) return new ITexture[] { casing };
        ITexture panel = TextureFactory.of(OVERLAY_WEATHER_SHIELD);
        if (!active) return new ITexture[] { casing, panel };
        return new ITexture[] { casing, panel, TextureFactory.builder()
            .addIcon(OVERLAY_WEATHER_SHIELD_GLOW)
            .glow()
            .build() };
    }
}
