package gtPlusPlus.xmod.gregtech.common.tileentities.generators;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidTankInfo;

import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.NotNull;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Textures;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gregtech.common.pollution.PollutionConfig;
import gregtech.common.tileentities.boilers.MTEBoiler;
import gtPlusPlus.core.lib.GTPPCore;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateName
public class MTEAdvancedBoilerBase extends MTEBoiler {

    private static final int STEAM_PER_SECOND = 750;
    private final int steamPerSecond;
    private final int tier;

    public MTEAdvancedBoilerBase(int aID, String aNameRegional, int tier) {
        super(
            aID,
            "electricboiler." + tier + ".tier.single",
            aNameRegional,
            "Produces %%%" + formatFluid(STEAM_PER_SECOND * tier) + "%%% of Steam per second");
        this.steamPerSecond = STEAM_PER_SECOND * tier;
        this.tier = tier;
    }

    public MTEAdvancedBoilerBase(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aDescription, aTextures);
        this.steamPerSecond = STEAM_PER_SECOND * aTier;
        this.tier = aTier;
    }

    @Override
    public String getLocalName() {
        if (!hasOwnLocalName()) return super.getLocalName();
        return StatCollector.translateToLocalFormatted(
            "gt.blockmachines.electricboiler.name",
            GTValues.getLocalizedLongVoltageName(tier),
            GTValues.VN[tier]);
    }

    @Override
    public String[] getDescription() {
        return ArrayUtils.addAll(
            this.mDescriptionArray,
            "Produces %%%" + formatNumber(getPollution()) + "%%% pollution/sec",
            "Consumes fuel only when temperature is less than %%%" + formatNumber(100) + "%%%C",
            "Fuel with burn time greater than %%%" + formatNumber(500) + "%%% is more efficient.",
            "Doesn't explode if there's no water",
            GTPPCore.GT_Tooltip.get());
    }

    @Override
    public void addAdditionalTooltipInformation(ItemStack stack, List<String> tooltip) {
        super.addAdditionalTooltipInformation(stack, tooltip);
        tooltip.add(
            StatCollector.translateToLocalFormatted(
                "GT5U.tooltip.electric.tier.s",
                GTUtility.getColoredTierNameFromTier((byte) tier)));
    }

    @Override
    public ITexture[][][] getTextureSet(final ITexture[] aTextures) {
        final ITexture[][][] rTextures = new ITexture[10][17][];
        for (byte i = -1; i < 16; i++) {
            rTextures[0][i + 1] = this.getFront(i);
            rTextures[1][i + 1] = this.getBack(i);
            rTextures[2][i + 1] = this.getBottom(i);
            rTextures[3][i + 1] = this.getTop(i);
            rTextures[4][i + 1] = this.getSides(i);
            rTextures[5][i + 1] = this.getFrontActive(i);
            rTextures[6][i + 1] = this.getBackActive(i);
            rTextures[7][i + 1] = this.getBottomActive(i);
            rTextures[8][i + 1] = this.getTopActive(i);
            rTextures[9][i + 1] = this.getSidesActive(i);
        }
        return rTextures;
    }

    protected ITexture getCasingTexture() {
        if (this.tier == 1) {
            return TextureFactory.of(Textures.BlockIcons.MACHINE_LV_SIDE);
        } else if (this.tier == 2) {
            return TextureFactory.of(Textures.BlockIcons.MACHINE_MV_SIDE);
        } else {
            return TextureFactory.of(Textures.BlockIcons.MACHINE_HV_SIDE);
        }
    }

    @Override
    public ITexture[] getTexture(final IGregTechTileEntity aBaseMetaTileEntity, final ForgeDirection side,
        final ForgeDirection facing, final int aColorIndex, final boolean aActive, final boolean aRedstone) {
        return this.mTextures[(aActive ? 5 : 0) + (side == facing ? 0
            : side == facing.getOpposite() ? 1
                : side == ForgeDirection.DOWN ? 2 : side == ForgeDirection.UP ? 3 : 4)][aColorIndex + 1];
    }

    public ITexture[] getFront(final byte aColor) {
        return new ITexture[] { Textures.BlockIcons.MACHINE_CASINGS[this.tier][aColor + 1], this.getCasingTexture() };
    }

    public ITexture[] getBack(final byte aColor) {
        return this.getSides(aColor);
    }

    public ITexture[] getBottom(final byte aColor) {
        return this.getSides(aColor);
    }

    public ITexture[] getTop(final byte aColor) {
        return this.getSides(aColor);
    }

    public ITexture[] getSides(final byte aColor) {
        return new ITexture[] { Textures.BlockIcons.MACHINE_CASINGS[this.tier][aColor + 1], this.getCasingTexture() };
    }

    public ITexture[] getFrontActive(final byte aColor) {
        return this.getFront(aColor);
    }

    public ITexture[] getBackActive(final byte aColor) {
        return this.getSides(aColor);
    }

    public ITexture[] getBottomActive(final byte aColor) {
        return this.getBottom(aColor);
    }

    public ITexture[] getTopActive(final byte aColor) {
        return this.getTop(aColor);
    }

    public ITexture[] getSidesActive(final byte aColor) {
        return this.getSides(aColor);
    }

    @Override
    public boolean isOutputFacing(final ForgeDirection side) {
        return side != this.getBaseMetaTileEntity()
            .getFrontFacing();
    }

    @Override
    public boolean isFacingValid(final ForgeDirection side) {
        return side.offsetY == 0;
    }

    // Please find out what I do.
    // I do stuff within the GUI.
    // this.mTemperature = Math.min(54, Math.max(0, this.mTemperature * 54 / (this.maxProgresstime() - 10)));
    @Override
    public int maxProgresstime() {
        return 1000 + (250 * tier);
    }

    @Override
    public int getCapacity() {
        return (16000 + (16000 * tier));
    }

    // This type of machine can have different water and steam capacities.
    @Override
    public int getSteamCapacity() {
        return 2 * getCapacity();
    }

    @Override
    protected int getProductionPerSecond() {
        return steamPerSecond;
    }

    @Override
    protected int getMaxTemperature() {
        return maxProgresstime();
    }

    @Override
    protected int getEnergyConsumption() {
        return 2;
    }

    @Override
    protected int getCooldownInterval() {
        return 40;
    }

    @Override
    protected int getHeatUpRate() {
        return 10;
    }

    @Override
    protected void updateFuel(IGregTechTileEntity tile, long ticks) {
        ItemStack fuelStack = this.mInventory[2];
        if (fuelStack == null) return;

        int burnTime = getBurnTime(fuelStack);
        if (burnTime > 0 && this.mTemperature <= 101) {
            consumeFuel(tile, fuelStack, burnTime);

            // Return fuel container, like a bucket
            if (this.mInventory[2] == null) {
                Item item = fuelStack.getItem();
                this.mInventory[2] = item == null ? null : item.getContainerItem(fuelStack);
            }
        }
    }

    @Override
    protected boolean isItemValidFuel(@NotNull ItemStack stack) {
        return getBurnTime(stack) > 0;
    }

    @Override
    // Since this type of machine can have different water and steam capacities, we need to override getTankInfo() to
    // support returning those different capacities.
    public FluidTankInfo[] getTankInfo(ForgeDirection aSide) {
        return new FluidTankInfo[] { new FluidTankInfo(this.mFluid, getCapacity()),
            new FluidTankInfo(this.mSteam, getSteamCapacity()) };
    }

    @Override
    protected boolean isAutomatable() {
        return true;
    }

    @Override
    protected int getPollution() {
        return (int) (PollutionConfig.basePollutionPerSecondBoiler
            * PollutionConfig.pollutionReleasedByTierBoiler[this.tier]);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEAdvancedBoilerBase(this.mName, tier, this.mDescriptionArray, this.mTextures);
    }

    @Override
    protected void onDangerousWaterLack(IGregTechTileEntity tile, long ticks) {
        // Smart boilers don't explode!
    }

    /**
     * Returns burn time if the stack is a valid fuel, otherwise return 0.
     */
    private static int getBurnTime(ItemStack stack) {
        int burnTime = GameRegistry.getFuelValue(stack);
        if (burnTime <= 0) {
            burnTime = TileEntityFurnace.getItemBurnTime(stack);
        }

        return burnTime;
    }

    private void consumeFuel(IGregTechTileEntity tile, ItemStack fuel, int burnTime) {
        addProcessingEnergy(burnTime / 10);
        this.mTemperature += burnTime / 500; // will add bonus temperature points if the burn time is pretty high

        tile.decrStackSize(2, 1);
        if (tile.getRandomNumber(3) == 0) {
            if (fuel.getDisplayName()
                .toLowerCase()
                .contains("charcoal")
                || fuel.getDisplayName()
                    .toLowerCase()
                    .contains("coke")) {
                tile.addStackToSlot(3, MaterialLibAPI.getStack(Materials.Ash, Shapes.dustTiny, 1));
            } else {
                tile.addStackToSlot(3, MaterialLibAPI.getStack(Materials.AshDark, Shapes.dustTiny, 1));
            }
        }
    }

    @Override
    public boolean allowCoverOnSide(ForgeDirection side, ItemStack coverItem) {
        if (side != this.getBaseMetaTileEntity()
            .getFrontFacing()) {
            return true;
        }
        return super.allowCoverOnSide(side, coverItem);
    }

    @Override
    public int getTitleColor() {
        return COLOR_TITLE.get();
    }

    @Override
    protected boolean isProducingSteam() {
        return this.mTemperature > 100 && GTModHandler.isWater(this.mFluid) && this.mFluid.amount > 0;
    }

    @Override
    protected boolean canNotCreateSteam(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aTick % 10L != 0L) {
            return false;
        }

        if (this.mTemperature > 100) {
            if (GTModHandler.isWater(this.mFluid) && this.mFluid.amount > 0) {
                produceSteam(getProductionPerSecond() / 2);
                playBoiling = true;
            }
        } else {
            playBoiling = false;
        }
        return false;
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currenttip, accessor, config);
        final NBTTagCompound tag = accessor.getNBTData();
        boolean isProducingSteam = tag.getBoolean("isProducingSteam");
        int power = tag.getInteger("power");
        if (isProducingSteam) {
            currenttip
                .add(StatCollector.translateToLocalFormatted("GT5U.waila.boiler.steam_producing", formatFluid(power)));
        }
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        tag.setBoolean("isProducingSteam", this.isProducingSteam());
        tag.setInteger("power", this.getProductionPerSecond());
        final int fuel;
        if (this.mProcessingEnergy > 0) {
            fuel = this.mProcessingEnergy;
        } else if (this.mInventory[2] == null || !isItemValidFuel(this.mInventory[2])) {
            fuel = 0;
        } else {
            fuel = -1;
        }
        tag.setInteger("fuel", fuel);
    }

}
