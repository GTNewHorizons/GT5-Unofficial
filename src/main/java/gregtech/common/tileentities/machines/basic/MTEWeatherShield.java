package gregtech.common.tileentities.machines.basic;

import static gregtech.api.enums.GTValues.V;
import static gregtech.api.enums.Textures.BlockIcons.MACHINE_CASINGS;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_TELEPORTER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_TELEPORTER_ACTIVE;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTETieredMachineBlock;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.WeatherShieldField;

public class MTEWeatherShield extends MTETieredMachineBlock {

    private WeatherShieldField field;
    private boolean resumeExpanded;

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
        if (!enabled) {
            if (field != null || tile.isActive()) onDisableWorking();
            return;
        }
        if (field == null) {
            field = new WeatherShieldField(tile.getXCoord(), tile.getZCoord(), mTier, resumeExpanded);
            field.register(tile.getWorld());
        }
        var world = tile.getWorld();
        long usage = field.tick(world, tile.getStoredEU(), world.isRaining() && !world.provider.hasNoSky);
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
        if (field != null) {
            field.remove(getBaseMetaTileEntity().getWorld());
            field = null;
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        tag.setBoolean("resumeExpanded", resumeExpanded);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        resumeExpanded = tag.getBoolean("resumeExpanded");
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
        return new ITexture[] { casing, TextureFactory.of(active ? OVERLAY_TELEPORTER_ACTIVE : OVERLAY_TELEPORTER) };
    }
}
