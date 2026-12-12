package gregtech.common.tileentities.machines.multi.drone;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.gtnewhorizon.structurelib.util.Vec3Impl;
import com.gtnewhorizons.modularui.common.internal.network.NetworkUtils;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Mods;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IDataCopyable;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchMaintenance;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.DataStickDisplay;
import gregtech.api.util.GTUtility;
import gregtech.common.entity.EntityDrone;
import gregtech.common.gui.modularui.hatch.MTEHatchDroneDownLinkGui;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

public class MTEHatchDroneDownLink extends MTEHatchMaintenance implements IDataCopyable {

    private Vec3Impl downlinkCoord;
    private MTEDroneCenter center;
    private String key = "";
    private final DroneConnections connections = new DroneConnections();
    private final Set<MTEMultiBlockBase> unlinkedMachines = new HashSet<>();
    private boolean useRender = true;

    public static final String COPIED_DATA_IDENTIFIER = "droneDownLink";

    // a T4 center can link a downlink with a key in any dimension, so the set has the downlinks of every dimension
    private static final Set<MTEHatchDroneDownLink> unlinkedDownlinks = new HashSet<>();

    private static final IIconContainer moduleActive = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_DRONE_MODULE_ACTIVE");

    public MTEHatchDroneDownLink(int aID, String aName, String aNameRegional, int aTier) {
        super(aID, aName, aNameRegional, aTier);
    }

    public MTEHatchDroneDownLink(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aDescription, aTextures, false);
    }

    public void registerMachineController(MTEMultiBlockBase machine) {
        if (findConnection(machine).isPresent()) return;
        if (!addConnection(machine)) unlinkedMachines.add(machine);
    }

    @Override
    public String[] getDescription() {
        return new String[] { "Built-in powerful navigation beacon!" };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        super.registerIcons(aBlockIconRegister);
    }

    @Override
    public ITexture[] getTexturesActive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.builder()
            .addIcon(moduleActive)
            .extFacing()
            .build() };
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.builder()
            .addIcon(moduleActive)
            .extFacing()
            .build() };
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEHatchDroneDownLink(this.mName, this.mTier, this.mDescriptionArray, this.mTextures);
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        downlinkCoord = new Vec3Impl(
            aBaseMetaTileEntity.getXCoord(),
            aBaseMetaTileEntity.getYCoord(),
            aBaseMetaTileEntity.getZCoord());
        // when no center is found, `linkUnlinkedDownlinks()` retries the search later
        if (aBaseMetaTileEntity.isServerSide()) tryFindDroneCenter();
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide() && aTick % 20 == 0) aBaseMetaTileEntity.tryDisableTicking();
    }

    @Override
    public void onRepairNeeded() {
        if (hasConnection() && center != null
            && center.getBaseMetaTileEntity() != null
            && center.getBaseMetaTileEntity()
                .isActive()) {
            doNormalMaintain();
        }
    }

    void validateConnections() {
        connections.removeIf(entry -> {
            boolean result = entry.isValid();
            if (!result) center.removeConnection(this, entry);
            return !result;
        });
        unlinkedMachines.removeIf(machine -> !machine.isValid());
    }

    private void doNormalMaintain() {
        this.mWrench = this.mScrewdriver = this.mSoftMallet = this.mHardHammer = this.mCrowbar = this.mSolderingTool = true;
    }

    @Override
    public void onLeftclick(IGregTechTileEntity igte, EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP)) return;
        ItemStack heldItem = player.getHeldItem();
        if (!ItemList.Tool_DataStick.isStackEqual(heldItem, false, true)) return;
        DataStickDisplay.write(heldItem, getCopiedData(player), "drone_key", this.key);
        player.addChatComponentMessage(new ChatComponentTranslation("GT5U.machines.controller_hatch.saved"));
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer, ForgeDirection side,
        float aX, float aY, float aZ) {
        if (aBaseMetaTileEntity.isClientSide()) return true;
        ItemStack heldItem = aPlayer.inventory.getCurrentItem();
        ForgeDirection frontFacing = aBaseMetaTileEntity.getFrontFacing();

        if (ItemList.Tool_DataStick.isStackEqual(heldItem, false, true)) {
            if (!pasteCopiedData(aPlayer, heldItem.stackTagCompound)) return false;
            aPlayer.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("GT5U.gui.text.drone_key") + ": " + this.key));
            return true;
        }

        if (side != frontFacing || aPlayer instanceof FakePlayer
            || GTUtility.isStackInList(heldItem, GregTechAPI.sWrenchList)) {
            return false;
        }

        openGui(aPlayer);
        return true;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        super.onScrewdriverRightClick(side, aPlayer, aX, aY, aZ, aTool);
        useRender = !useRender;
        GTUtility.sendChatTrans(aPlayer, "GT5U.machines.dronecentre." + (useRender ? "enableRender" : "disableRender"));
    }

    @Override
    public void onMaintenancePerformed(MTEMultiBlockBase aMaintenanceTarget) {
        if (mMaintenanceSound == null) {
            setMaintenanceSound(SoundResource.GT_MAINTENANCE_DRONE_DOWNLINK_HATCH, 1.0F, 1.0F);
        }

        super.onMaintenancePerformed(aMaintenanceTarget);
        if (!useRender) return;
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base != null && !base.getWorld().isRemote) {
            World world = base.getWorld();
            int hX = base.getXCoord();
            int hY = base.getYCoord();
            int hZ = base.getZCoord();

            ForgeDirection facing = base.getFrontFacing();
            int spawnX = hX + facing.offsetX;
            int spawnY = hY + facing.offsetY;
            int spawnZ = hZ + facing.offsetZ;

            IGregTechTileEntity targetBase = aMaintenanceTarget.getBaseMetaTileEntity();
            if (targetBase != null) {
                int cX = targetBase.getXCoord();
                int cY = targetBase.getYCoord();
                int cZ = targetBase.getZCoord();

                int level = (center != null) ? center.getDroneLevel() : 1;
                if (level <= 0) level = 1;

                EntityDrone drone = new EntityDrone(world);
                drone.initAutoFlight(spawnX, spawnY, spawnZ, cX, cY, cZ, level);
                world.spawnEntityInWorld(drone);
            }
        }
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

    @Override
    public void onRemoval() {
        leaveNetwork();
    }

    @Override
    public void onUnload() {
        leaveNetwork();
    }

    private void leaveNetwork() {
        unlinkedDownlinks.remove(this);
        if (center == null) return;
        connections.removeIf(connection -> {
            center.removeConnection(this, connection);
            return true;
        });
        center.removeDownlink(this);
    }

    void releaseCenter() {
        clearConnections();
        center = null;
        unlinkedDownlinks.add(this);
    }

    static void linkUnlinkedDownlinks() {
        if (unlinkedDownlinks.isEmpty()) return;
        for (MTEHatchDroneDownLink downlink : new ArrayList<>(unlinkedDownlinks)) {
            downlink.tryFindDroneCenter();
        }
    }

    public static void clearUnlinkedDownlinks() {
        unlinkedDownlinks.clear();
    }

    private boolean hasConnection() {
        return !connections.isEmpty();
    }

    /**
     * Find a drone center. If the key is set, traverse T4 map first. Then we can search for all DC in the same
     * dimension and find one in range.
     */
    private void tryFindDroneCenter() {
        if (center != null) center.removeDownlink(this);
        center = null;
        if (!key.isEmpty()) {
            Set<MTEDroneCenter> t4Centers = MTEDroneCenter.getCenterMap()
                .get(Integer.MAX_VALUE);
            if (!t4Centers.isEmpty()) t4Centers.stream()
                .filter(
                    target -> target.getKey()
                        .equals(this.key))
                .findFirst()
                .ifPresent(target -> this.center = target);
        }
        if (center == null && MTEDroneCenter.getCenterMap()
            .containsKey(getBaseMetaTileEntity().getWorld().provider.dimensionId)) {
            MTEDroneCenter.getCenterMap()
                .get(getBaseMetaTileEntity().getWorld().provider.dimensionId)
                .stream()
                .filter(
                    target -> target.getCoords()
                        .withinDistance(this.downlinkCoord, target.getRange()))
                .min(
                    Comparator.comparing(
                        target -> target.getKey()
                            .equals(this.key) ? 0 : 1))
                .ifPresent(target -> this.center = target);
        }
        if (center == null) {
            unlinkedDownlinks.add(this);
            return;
        }
        unlinkedDownlinks.remove(this);
        center.addDownlink(this);
        clearConnections();
        unlinkedMachines.removeIf(machine -> !machine.isValid() || addConnection(machine));
    }

    private boolean addConnection(MTEMultiBlockBase machine) {
        if (center == null || !machine.isValid()
            || findConnection(machine).isPresent()
            || center.getBaseMetaTileEntity() == null) {
            return false;
        }
        UUID uuid = DroneConnection.computeUuid(machine);
        // a connection with this UUID and another machine is from a controller that was broken and placed again
        DroneConnection staleConnection = connections.get(uuid);
        if (staleConnection != null) connections.remove(staleConnection);
        DroneConnection connection = center.getConnections()
            .get(uuid);
        if (connection == null || connection.getLinkedMachine() != machine) {
            if (connection != null) center.getConnections()
                .remove(connection);
            connection = new DroneConnection(machine, center);
            center.getConnections()
                .add(connection);
        }
        connections.add(connection);
        return true;
    }

    private void clearConnections() {
        connections.removeIf(conn -> {
            MTEMultiBlockBase machine = conn.getLinkedMachine();
            if (machine.isValid()) unlinkedMachines.add(machine);
            if (center != null) center.removeConnection(this, conn);
            return true;
        });
    }

    public DroneConnections getConnections() {
        return connections;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        if (!key.equals(this.key)) {
            this.key = key;
            if (!NetworkUtils.isClient()) {
                clearConnections();
                tryFindDroneCenter();
            }
        }

    }

    public Optional<DroneConnection> findConnection(MTEMultiBlockBase machine) {
        // a controller that was broken and placed again has the UUID of the old controller. Match the machine too
        return findConnection(DroneConnection.computeUuid(machine))
            .filter(connection -> connection.getLinkedMachine() == machine);
    }

    public Optional<DroneConnection> findConnection(UUID uuid1) {
        return Optional.ofNullable(connections.get(uuid1));
    }

    public MTEDroneCenter getCenter() {
        return center;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEHatchDroneDownLinkGui(this).build(data, syncManager, uiSettings);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        key = aNBT.getString("key");
        if (aNBT.hasKey("useRender")) {
            useRender = aNBT.getBoolean("useRender");
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setString("key", key);
        aNBT.setBoolean("useRender", useRender);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);

        tag.setBoolean("connected", hasConnection());
        if (hasConnection() && center != null) {
            tag.setInteger(
                "x",
                center.getCoords()
                    .get0());
            tag.setInteger(
                "y",
                center.getCoords()
                    .get1());
            tag.setInteger(
                "z",
                center.getCoords()
                    .get2());
            // A T4 center can be linked across dimensions, where the distance between both means nothing
            if (isInSameDimension(center, world)) {
                tag.setInteger("distance", getDistanceTo(center, x, y, z));
                tag.setInteger("range", center.getRange());
                tag.setBoolean("inRange", isInRange(center, x, y, z));
            }

            int i = 0;
            for (DroneConnection connection : connections.values()) {
                // Send the lang key for unnamed machines so the client localizes it
                if (connection.hasCustomName()) {
                    tag.setString("name" + i, connection.getCustomName());
                } else {
                    tag.setString("name" + i, connection.getUnlocalizedName());
                    tag.setBoolean("localize" + i, true);
                }
                i++;
            }
        } else {
            MTEDroneCenter nearest = findNearestCenter(world, x, y, z);
            if (nearest != null) {
                tag.setInteger(
                    "nearestX",
                    nearest.getCoords()
                        .get0());
                tag.setInteger(
                    "nearestY",
                    nearest.getCoords()
                        .get1());
                tag.setInteger(
                    "nearestZ",
                    nearest.getCoords()
                        .get2());
                tag.setInteger("nearestDistance", getDistanceTo(nearest, x, y, z));
                tag.setInteger("nearestRange", nearest.getRange());
                tag.setBoolean("nearestInRange", isInRange(nearest, x, y, z));
            }
        }
    }

    /** Nearest loaded center in the same dimension, ignoring its range. Null when none is loaded. */
    private @Nullable MTEDroneCenter findNearestCenter(World world, int x, int y, int z) {
        return MTEDroneCenter.getCenterMap()
            .get(world.provider.dimensionId)
            .stream()
            .filter(MTEDroneCenter::isValid)
            .min(Comparator.comparingDouble(target -> distanceSqTo(target, x, y, z)))
            .orElse(null);
    }

    private static double distanceSqTo(MTEDroneCenter target, int x, int y, int z) {
        return target.getCoords()
            .distanceSq(x, y, z, false);
    }

    private static int getDistanceTo(MTEDroneCenter target, int x, int y, int z) {
        return (int) Math.sqrt(distanceSqTo(target, x, y, z));
    }

    // Same test as the one deciding whether a center can be linked, so the tooltip never contradicts it
    private static boolean isInRange(MTEDroneCenter target, int x, int y, int z) {
        int range = target.getRange();
        return distanceSqTo(target, x, y, z) < (double) range * range;
    }

    /** Distance line with the distance itself green when the center can reach this module and red when it cannot. */
    private static String formatDistance(NBTTagCompound tag, String distanceKey, String rangeKey, String inRangeKey) {
        EnumChatFormatting distanceColor = tag.getBoolean(inRangeKey) ? EnumChatFormatting.GREEN
            : EnumChatFormatting.RED;
        return StatCollector.translateToLocalFormatted(
            "GT5U.waila.drone_downlink.distance",
            colored(distanceColor, tag.getInteger(distanceKey)),
            colored(EnumChatFormatting.YELLOW, tag.getInteger(rangeKey)));
    }

    private static String colored(EnumChatFormatting color, int value) {
        return color + String.valueOf(value) + EnumChatFormatting.RESET;
    }

    private static boolean isInSameDimension(MTEDroneCenter target, World world) {
        IGregTechTileEntity base = target.getBaseMetaTileEntity();
        return base != null && base.getWorld().provider.dimensionId == world.provider.dimensionId;
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        NBTTagCompound tag = accessor.getNBTData();
        if (tag.getBoolean("connected")) {
            currenttip.add(
                EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                    "GT5U.waila.drone_downlink.connection",
                    tag.getInteger("x"),
                    tag.getInteger("y"),
                    tag.getInteger("z")));
            if (tag.hasKey("distance")) currenttip.add(formatDistance(tag, "distance", "range", "inRange"));

            if (tag.hasKey("name0")) {
                int i = 0;
                while (tag.hasKey("name" + i)) {
                    String name = tag.getString("name" + i);
                    if (tag.getBoolean("localize" + i)) name = StatCollector.translateToLocal(name);
                    currenttip.add(EnumChatFormatting.YELLOW + name);
                    i++;
                }
            }
        } else {
            currenttip
                .add(EnumChatFormatting.RED + StatCollector.translateToLocal("GT5U.waila.drone_downlink.noConnection"));
            if (tag.hasKey("nearestDistance")) {
                currenttip.add(
                    StatCollector.translateToLocalFormatted(
                        "GT5U.waila.drone_downlink.nearestCentre",
                        colored(EnumChatFormatting.YELLOW, tag.getInteger("nearestX")),
                        colored(EnumChatFormatting.YELLOW, tag.getInteger("nearestY")),
                        colored(EnumChatFormatting.YELLOW, tag.getInteger("nearestZ"))));
                if (tag.getInteger("nearestRange") == 0) {
                    currenttip.add(StatCollector.translateToLocal("GT5U.waila.drone_downlink.nearestCentreNoDrone"));
                } else {
                    currenttip.add(formatDistance(tag, "nearestDistance", "nearestRange", "nearestInRange"));
                }
            } else {
                currenttip.add(StatCollector.translateToLocal("GT5U.waila.drone_downlink.noCentreLoaded"));
            }
        }
        super.getWailaBody(itemStack, currenttip, accessor, config);
    }

    @Override
    public @Nullable NBTTagCompound getCopiedData(EntityPlayer player) {
        final NBTTagCompound nbt = new NBTTagCompound();
        nbt.setString("type", COPIED_DATA_IDENTIFIER);
        nbt.setString("key", key);
        nbt.setBoolean("useRender", useRender);
        return nbt;
    }

    @Override
    public boolean pasteCopiedData(EntityPlayer player, @Nullable NBTTagCompound nbt) {
        if (nbt == null || !nbt.hasKey("type") || !COPIED_DATA_IDENTIFIER.equals(nbt.getString("type"))) return false;
        if (nbt.hasKey("key")) setKey(nbt.getString("key"));
        if (nbt.hasKey("useRender")) this.useRender = nbt.getBoolean("useRender");
        return true;
    }

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return COPIED_DATA_IDENTIFIER;
    }
}
