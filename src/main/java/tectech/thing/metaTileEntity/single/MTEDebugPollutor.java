package tectech.thing.metaTileEntity.single;

import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TickTime;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTETieredMachineBlock;
import gregtech.api.pollution.FieldPollutionType;
import gregtech.api.pollution.LegacyChunkPollutionType;
import gregtech.api.pollution.PollutionType;
import gregtech.api.pollution.PollutionTypes;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTUtility;
import tectech.TecTech;
import tectech.thing.gui.MTEDebugPollutorGui;

/**
 * Created by Tec on 23.03.2017.
 */
public class MTEDebugPollutor extends MTETieredMachineBlock {

    private static final int EMIT_INTERVAL_TICKS = TickTime.SECOND;
    private static final int DEFAULT_RADIUS = 16;
    private static final String NBT_EMISSIONS = "emissions";
    private static final String NBT_AMOUNT = "amount";
    private static final String NBT_RADIUS = "radius";
    private static final String NBT_LEGACY_POLLUTION_PER_TICK = "ePollution";
    private static final String NBT_LEGACY_POLLUTING = "eConsuming";

    private static ITexture POLLUTOR;
    private final Map<String, Emission> emissions = new LinkedHashMap<>();

    public MTEDebugPollutor(int aID, String aName, String aNameRegional, int aTier) {
        super(
            aID,
            aName,
            aNameRegional,
            aTier,
            0,
            new String[] { translateToLocal("gt.blockmachines.debug.tt.pollutor.desc.0"),
                EnumChatFormatting.BLUE + translateToLocal("gt.blockmachines.debug.tt.pollutor.desc.1"),
                EnumChatFormatting.BLUE + translateToLocal("gt.blockmachines.debug.tt.pollutor.desc.2") });
    }

    public MTEDebugPollutor(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, 0, aDescription, aTextures);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEDebugPollutor(mName, mTier, mDescriptionArray, mTextures);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        super.registerIcons(aBlockIconRegister);
        POLLUTOR = TextureFactory.of(Textures.BlockIcons.custom(Mods.GregTech.resourceDomain, "iconsets/POLLUTOR"));
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        return new ITexture[] { Textures.BlockIcons.MACHINE_CASINGS[mTier][colorIndex + 1],
            (side == facing) ? POLLUTOR
                : aActive ? Textures.BlockIcons.OVERLAYS_ENERGY_OUT_MULTI_LASER[mTier + 1]
                    : Textures.BlockIcons.OVERLAYS_ENERGY_IN_MULTI_LASER[mTier + 1] };
    }

    @Override
    public ITexture[][][] getTextureSet(ITexture[] aTextures) {
        return null;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity iGregTechTileEntity, int i, ForgeDirection side,
        ItemStack itemStack) {
        return false;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity iGregTechTileEntity, int i, ForgeDirection side,
        ItemStack itemStack) {
        return false;
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        NBTTagCompound tag = new NBTTagCompound();
        for (Map.Entry<String, Emission> entry : emissions.entrySet()) {
            Emission emission = entry.getValue();
            if (emission.amount == 0 && emission.radius == DEFAULT_RADIUS) continue;
            NBTTagCompound emissionTag = new NBTTagCompound();
            emissionTag.setDouble(NBT_AMOUNT, emission.amount);
            emissionTag.setInteger(NBT_RADIUS, emission.radius);
            tag.setTag(entry.getKey(), emissionTag);
        }
        aNBT.setTag(NBT_EMISSIONS, tag);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        emissions.clear();
        if (aNBT.hasKey(NBT_LEGACY_POLLUTION_PER_TICK)) {
            double perSecond = (double) aNBT.getInteger(NBT_LEGACY_POLLUTION_PER_TICK) * EMIT_INTERVAL_TICKS;
            emission(PollutionTypes.AIR).amount = aNBT.getBoolean(NBT_LEGACY_POLLUTING) ? perSecond : -perSecond;
            return;
        }
        NBTTagCompound tag = aNBT.getCompoundTag(NBT_EMISSIONS);
        for (PollutionType type : PollutionTypes.all()) {
            if (!tag.hasKey(type.getId())) continue;
            NBTTagCompound emissionTag = tag.getCompoundTag(type.getId());
            setAmount(type, emissionTag.getDouble(NBT_AMOUNT));
            setRadius(type, emissionTag.getInteger(NBT_RADIUS));
        }
    }

    private int particleCooldown = 10;

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide()) {
            aBaseMetaTileEntity.setActive(isEmitting());
            if (aBaseMetaTileEntity.isAllowedToWork() && aTick % EMIT_INTERVAL_TICKS == 0) emit(aBaseMetaTileEntity);
        } else if (aBaseMetaTileEntity.isAllowedToWork() && aBaseMetaTileEntity.isActive() && particleCooldown-- < 0) {
            particleCooldown = 10; // the effects are overwhelming without a cooldown
            for (final ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                if (side != aBaseMetaTileEntity.getFrontFacing()) {
                    TecTech.proxy.em_particle(aBaseMetaTileEntity, side);
                    TecTech.proxy.pollutor_particle(aBaseMetaTileEntity, side);
                }
            }
        }
    }

    private void emit(IGregTechTileEntity base) {
        World world = base.getWorld();
        BlockPos pos = base.getBlockPos();
        for (PollutionType type : PollutionTypes.all()) {
            Emission emission = emission(type);
            if (emission.amount == 0) continue;
            if (type instanceof FieldPollutionType field) {
                field.emit(world, pos, emission.amount, emission.radius);
            } else if (type instanceof LegacyChunkPollutionType chunkType) {
                chunkType.add(world, pos.getX() >> 4, pos.getZ() >> 4, GTUtility.safeInt(Math.round(emission.amount)));
            }
        }
    }

    public static boolean isSupported(PollutionType type) {
        return type instanceof FieldPollutionType || type instanceof LegacyChunkPollutionType;
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        openGui(aPlayer);
        return true;
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return true;
    }

    @Override
    public boolean isElectric() {
        return false;
    }

    public double getAmount(PollutionType type) {
        return emission(type).amount;
    }

    public void setAmount(PollutionType type, double amount) {
        if (Double.isFinite(amount)) emission(type).amount = amount;
    }

    public int getRadius(PollutionType type) {
        return emission(type).radius;
    }

    public void setRadius(PollutionType type, int radius) {
        int maxRadius = type instanceof FieldPollutionType field ? field.getMaxRadius() : Integer.MAX_VALUE;
        emission(type).radius = Math.max(1, Math.min(radius, maxRadius));
    }

    private boolean isEmitting() {
        for (Emission emission : emissions.values()) {
            if (emission.amount != 0) return true;
        }
        return false;
    }

    private Emission emission(PollutionType type) {
        return emissions.computeIfAbsent(type.getId(), id -> new Emission());
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEDebugPollutorGui(this).build(data, syncManager, uiSettings);
    }

    private static final class Emission {

        private double amount;
        private int radius = DEFAULT_RADIUS;
    }
}
