package gregtech.api.metatileentity.implementations;

import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TickTime;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.AveragePerTickCounter;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.visnet.VisNetHandler;

@IMetaTileEntity.SkipGenerateDescription
public class MTEMagicalMaintenanceHatch extends MTEHatchMaintenance {

    private static IIconContainer face;

    private int airBuffer = 0;
    private int earthBuffer = 0;
    private int fireBuffer = 0;
    private int waterBuffer = 0;
    private int orderBuffer = 0;
    private int entropyBuffer = 0;

    // centi-vis drained per aspect, to show whether the hatch gets vis
    private final AveragePerTickCounter[] drainedVis = newDrainCounters();

    private static final int centiVisCap = 5000;
    private static final int centiVisCost = 2500;
    private static final int drainAveragePeriod = TickTime.SECOND;

    private static final Aspect[] ASPECTS = { Aspect.AIR, Aspect.EARTH, Aspect.FIRE, Aspect.WATER, Aspect.ORDER,
        Aspect.ENTROPY };
    private static final EnumChatFormatting[] ASPECT_COLORS = { EnumChatFormatting.YELLOW, EnumChatFormatting.GREEN,
        EnumChatFormatting.RED, EnumChatFormatting.BLUE, EnumChatFormatting.WHITE, EnumChatFormatting.DARK_GRAY };

    private static final ResourceLocation focusMaintenanceSound = new ResourceLocation(
        "emt",
        "maintenance.MaintenanceWandFocus");

    public MTEMagicalMaintenanceHatch(int aID, String aName, String aNameRegional, int aTier) {
        super(aID, aName, aNameRegional, aTier);
    }

    public MTEMagicalMaintenanceHatch(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aDescription, aTextures, false);
    }

    @Override
    public String[] getDescription() {
        return new String[] { translateToLocal("gt.blockmachines.magical.maintenance.desc.0"),
            translateToLocal("gt.blockmachines.magical.maintenance.desc.1"),
            translateToLocal("gt.blockmachines.magical.maintenance.desc.2") };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        super.registerIcons(aBlockIconRegister);
        face = Textures.BlockIcons.custom(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_MAGICALMAINTENANCE");
    }

    @Override
    public ITexture[] getTexturesActive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(face) };
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(face) };
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEMagicalMaintenanceHatch(this.mName, this.mTier, this.mDescriptionArray, this.mTextures);
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setInteger("airBuffer", this.airBuffer);
        nbt.setInteger("earthBuffer", this.earthBuffer);
        nbt.setInteger("fireBuffer", this.fireBuffer);
        nbt.setInteger("waterBuffer", this.waterBuffer);
        nbt.setInteger("orderBuffer", this.orderBuffer);
        nbt.setInteger("entropyBuffer", this.entropyBuffer);

        nbt.setBoolean("wrench", this.mWrench);
        nbt.setBoolean("screwdriver", this.mScrewdriver);
        nbt.setBoolean("softMallet", this.mSoftMallet);
        nbt.setBoolean("hardHammer", this.mHardHammer);
        nbt.setBoolean("solderingTool", this.mSolderingTool);
        nbt.setBoolean("crowbar", this.mCrowbar);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        this.airBuffer = nbt.getInteger("airBuffer");
        this.earthBuffer = nbt.getInteger("earthBuffer");
        this.fireBuffer = nbt.getInteger("fireBuffer");
        this.waterBuffer = nbt.getInteger("waterBuffer");
        this.orderBuffer = nbt.getInteger("orderBuffer");
        this.entropyBuffer = nbt.getInteger("entropyBuffer");

        this.mWrench = nbt.getBoolean("wrench");
        this.mScrewdriver = nbt.getBoolean("screwdriver");
        this.mSoftMallet = nbt.getBoolean("softMallet");
        this.mHardHammer = nbt.getBoolean("hardHammer");
        this.mSolderingTool = nbt.getBoolean("solderingTool");
        this.mCrowbar = nbt.getBoolean("crowbar");
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide()) {
            performMaintenance();
        }
    }

    private void performMaintenance() {
        // Internal Buffer, Caps at 5000 vis
        airBuffer = fillIfBelowCap(airBuffer, Aspect.AIR);
        earthBuffer = fillIfBelowCap(earthBuffer, Aspect.EARTH);
        fireBuffer = fillIfBelowCap(fireBuffer, Aspect.FIRE);
        waterBuffer = fillIfBelowCap(waterBuffer, Aspect.WATER);
        orderBuffer = fillIfBelowCap(orderBuffer, Aspect.ORDER);
        entropyBuffer = fillIfBelowCap(entropyBuffer, Aspect.ENTROPY);

        boolean shouldRepair = !this.mWrench || !this.mScrewdriver
            || !this.mSolderingTool
            || !this.mCrowbar
            || !this.mSoftMallet
            || !this.mHardHammer;

        boolean canRepair = airBuffer >= centiVisCost && earthBuffer >= centiVisCost
            && fireBuffer >= centiVisCost
            && waterBuffer >= centiVisCost
            && orderBuffer >= centiVisCost
            && entropyBuffer >= centiVisCost;

        // Repair if needed + Drain
        if (canRepair && shouldRepair) {
            this.mWrench = this.mScrewdriver = this.mSolderingTool = this.mCrowbar = this.mSoftMallet = this.mHardHammer = true;
            airBuffer -= centiVisCost;
            earthBuffer -= centiVisCost;
            fireBuffer -= centiVisCost;
            waterBuffer -= centiVisCost;
            orderBuffer -= centiVisCost;
            entropyBuffer -= centiVisCost;
        }
    }

    private int fillIfBelowCap(int buffer, Aspect aspect) {
        if (buffer >= centiVisCap) return buffer;

        int space = centiVisCap - buffer;
        int drained = VisNetHandler.drainVis(
            getBaseMetaTileEntity().getWorld(),
            getBaseMetaTileEntity().getXCoord(),
            getBaseMetaTileEntity().getYCoord(),
            getBaseMetaTileEntity().getZCoord(),
            aspect,
            Math.min(space, 5));

        if (drained > 0) drainedVis[aspectIndex(aspect)].addValue(drained);
        return buffer + drained;
    }

    private static int aspectIndex(Aspect aspect) {
        for (int i = 0; i < ASPECTS.length; i++) {
            if (ASPECTS[i] == aspect) return i;
        }
        throw new IllegalArgumentException(aspect.getTag());
    }

    private int getBuffer(int aspectIndex) {
        return switch (aspectIndex) {
            case 0 -> airBuffer;
            case 1 -> earthBuffer;
            case 2 -> fireBuffer;
            case 3 -> waterBuffer;
            case 4 -> orderBuffer;
            case 5 -> entropyBuffer;
            default -> throw new IllegalArgumentException(String.valueOf(aspectIndex));
        };
    }

    private static AveragePerTickCounter[] newDrainCounters() {
        final AveragePerTickCounter[] counters = new AveragePerTickCounter[ASPECTS.length];
        for (int i = 0; i < counters.length; i++) {
            counters[i] = new AveragePerTickCounter(drainAveragePeriod);
        }
        return counters;
    }

    private int getDrainedPerSecond(int aspectIndex) {
        return (int) Math.round(drainedVis[aspectIndex].getAverage() * TickTime.SECOND);
    }

    private static IChatComponent visLine(int aspectIndex, int buffer, int drainedPerSecond) {
        return new ChatComponentTranslation(
            "GT5U.infodata.hatch.magical_maintenance.vis",
            new ChatComponentText(ASPECTS[aspectIndex].getName())
                .setChatStyle(new ChatStyle().setColor(ASPECT_COLORS[aspectIndex])),
            new ChatComponentNumber(buffer / 100.0),
            new ChatComponentNumber(centiVisCap / 100),
            visRate(buffer, drainedPerSecond));
    }

    private static IChatComponent visRate(int buffer, int drainedPerSecond) {
        if (buffer >= centiVisCap) {
            return new ChatComponentTranslation("GT5U.infodata.hatch.magical_maintenance.full")
                .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN));
        }
        final IChatComponent rate = new ChatComponentTranslation(
            "GT5U.infodata.hatch.magical_maintenance.rate",
            new ChatComponentNumber(drainedPerSecond / 100.0));
        return rate.setChatStyle(
            new ChatStyle().setColor(drainedPerSecond > 0 ? EnumChatFormatting.GREEN : EnumChatFormatting.RED));
    }

    @Override
    public boolean isGivingInformation() {
        return true;
    }

    @Override
    public String[] getInfoData() {
        String[] info = new String[ASPECTS.length + 1];
        for (int i = 0; i < ASPECTS.length; i++) {
            info[i] = visLine(i, getBuffer(i), getDrainedPerSecond(i)).getFormattedText();
        }
        info[ASPECTS.length] = new ChatComponentTranslation(
            "GT5U.infodata.hatch.magical_maintenance.cost",
            new ChatComponentNumber(centiVisCost / 100)).getFormattedText();
        return info;
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        final int[] buffers = new int[ASPECTS.length];
        final int[] drained = new int[ASPECTS.length];
        for (int i = 0; i < ASPECTS.length; i++) {
            buffers[i] = getBuffer(i);
            drained[i] = getDrainedPerSecond(i);
        }
        tag.setIntArray("visBuffers", buffers);
        tag.setIntArray("visDrained", drained);
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currenttip, accessor, config);

        final NBTTagCompound tag = accessor.getNBTData();
        final int[] buffers = tag.getIntArray("visBuffers");
        final int[] drained = tag.getIntArray("visDrained");

        if (buffers.length != ASPECTS.length || drained.length != ASPECTS.length) return;

        for (int i = 0; i < ASPECTS.length; i++) {
            currenttip.add(visLine(i, buffers[i], drained[i]).getFormattedText());
        }
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer, ForgeDirection side,
        float aX, float aY, float aZ) {
        return false;
    }

    @Override
    public void onMaintenancePerformed(MTEMultiBlockBase aMaintenanceTarget) {
        setMaintenanceSound(focusMaintenanceSound, 1.0F, 1.0F);
        super.onMaintenancePerformed(aMaintenanceTarget);
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }
}
