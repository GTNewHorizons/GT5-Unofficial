package gregtech.common.tileentities.machines.multi.drone;

import java.util.ArrayList;
import java.util.Comparator;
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
import gregtech.api.util.GTUtility;
import gregtech.common.entity.EntityDrone;
import gregtech.common.gui.modularui.hatch.MTEHatchDroneDownLinkGui;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

public class MTEHatchDroneDownLink extends MTEHatchMaintenance implements IDataCopyable {

    private Vec3Impl downlinkCoord;
    private MTEDroneCentre centre;
    private String key = "";
    private final List<DroneConnection> connections = new ArrayList<>();
    private final List<MTEMultiBlockBase> unlinkedMachines = new ArrayList<>();
    private boolean useRender = true;

    public static final String COPIED_DATA_IDENTIFIER = "droneDownLink";

    private static final IIconContainer moduleActive = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/OVERLAY_DRONE_MODULE_ACTIVE");

    public MTEHatchDroneDownLink(int aID, String aName, String aNameRegional, int aTier) {
        super(aID, aName, aNameRegional, aTier);
    }

    public MTEHatchDroneDownLink(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aDescription, aTextures, false);
    }

    public void registerMachineController(MTEMultiBlockBase machine) {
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
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide()) {
            // We are not sure centre or downlink will be registered first, so we try to find it on the second tick.
            if (aTick == 2) tryFindDroneCenter();
            // validate that all connections to the center and the machines are still valid every 5s
            if (aTick % 100 == 0) {
                validateConnections();
            }
            // if we don't have a connection to a center, search for one every 10s
            if (aTick % 200 == 0) {
                if (centre == null || !centre.isValid()) {
                    tryFindDroneCenter();
                    if (centre == null) return;
                }
                // In rare cases, this status may not refresh to the connection. Manually refresh it.
                for (DroneConnection conn : connections) {
                    conn.setActive(
                        conn.getLinkedMachine()
                            .isAllowedToWork());
                }
            }

            // Maintain
            if (hasConnection() && centre.getBaseMetaTileEntity() != null
                && centre.getBaseMetaTileEntity()
                    .isActive()) {
                doNormalMaintain();
            }
        }
    }

    private void validateConnections() {
        connections.removeIf(entry -> {
            boolean result = entry.isValid();
            if (!result) {
                unlinkedMachines.add(entry.getLinkedMachine());
                centre.getConnectionList()
                    .remove(entry);
            }
            return !result;
        });
    }

    private void doNormalMaintain() {
        this.mWrench = this.mScrewdriver = this.mSoftMallet = this.mHardHammer = this.mCrowbar = this.mSolderingTool = true;
    }

    @Override
    public void onLeftclick(IGregTechTileEntity igte, EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP)) return;
        ItemStack heldItem = player.getHeldItem();
        if (!ItemList.Tool_DataStick.isStackEqual(heldItem, false, true)) return;
        heldItem.setTagCompound(getCopiedData(player));
        heldItem.setStackDisplayName(StatCollector.translateToLocal("GT5U.gui.text.drone_key") + ": " + this.key);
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

                int level = (centre != null) ? centre.getDroneLevel() : 1;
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
        if (centre == null) return;
        centre.getConnectionList()
            .removeAll(connections);
    }

    @Override
    public void onUnload() {
        if (centre == null) return;
        centre.getConnectionList()
            .removeAll(connections);
    }

    private boolean hasConnection() {
        return !connections.isEmpty();
    }

    /**
     * Find a drone center. If the key is set, traverse T4 map first. Then we can search for all DC in the same
     * dimension and find one in range.
     */
    private void tryFindDroneCenter() {
        centre = null;
        if (!key.isEmpty()) {
            Set<MTEDroneCentre> t4Centres = MTEDroneCentre.getCentreMap()
                .get(Integer.MAX_VALUE);
            if (!t4Centres.isEmpty()) t4Centres.stream()
                .filter(
                    target -> target.getKey()
                        .equals(this.key))
                .findFirst()
                .ifPresent(target -> this.centre = target);
        }
        if (centre == null && MTEDroneCentre.getCentreMap()
            .containsKey(getBaseMetaTileEntity().getWorld().provider.dimensionId)) {
            MTEDroneCentre.getCentreMap()
                .get(getBaseMetaTileEntity().getWorld().provider.dimensionId)
                .stream()
                .filter(
                    target -> target.getCoords()
                        .withinDistance(this.downlinkCoord, target.getRange()))
                .min(
                    Comparator.comparing(
                        target -> target.getKey()
                            .equals(this.key) ? 0 : 1))
                .ifPresent(target -> this.centre = target);
        }
        if (this.centre != null) {
            if (centre.getBaseMetaTileEntity() != null && centre.getBaseMetaTileEntity()
                .isActive()) {
                clearConnections();
                unlinkedMachines.removeIf(this::addConnection);
            }
        }
    }

    private boolean addConnection(MTEMultiBlockBase machine) {
        if (centre == null || findConnection(machine).isPresent()
            || machine.getBaseMetaTileEntity() == null
            || centre.getBaseMetaTileEntity() == null) {
            return false;
        }
        DroneConnection connection = new DroneConnection(machine, centre);
        connections.add(connection);
        centre.getConnectionList()
            .add(connection);
        return true;
    }

    private void clearConnections() {
        connections.removeIf(conn -> {
            unlinkedMachines.add(conn.getLinkedMachine());
            centre.getConnectionList()
                .remove(conn);
            return true;
        });
    }

    public List<DroneConnection> getConnections() {
        return connections;
    }

    public void setConnections(List<DroneConnection> connections) {
        this.connections.clear();
        this.connections.addAll(connections);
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
        return connections.stream()
            .filter(
                connection -> connection.getLinkedMachine()
                    .equals(machine))
            .findFirst();
    }

    public Optional<DroneConnection> findConnection(UUID uuid1) {
        return connections.stream()
            .filter(connection -> connection.uuid.equals(uuid1))
            .findFirst();
    }

    public MTEDroneCentre getCentre() {
        return centre;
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
        if (hasConnection()) {
            tag.setInteger(
                "x",
                centre.getCoords()
                    .get0());
            tag.setInteger(
                "y",
                centre.getCoords()
                    .get1());
            tag.setInteger(
                "z",
                centre.getCoords()
                    .get2());
            // A T4 centre can be linked across dimensions, where the distance between both means nothing
            if (isInSameDimension(centre, world)) {
                tag.setInteger("distance", getDistanceTo(centre, x, y, z));
                tag.setInteger("range", centre.getRange());
                tag.setBoolean("inRange", isInRange(centre, x, y, z));
            }

            int i = 0;
            for (DroneConnection connection : connections) {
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
            MTEDroneCentre nearest = findNearestCentre(world, x, y, z);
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

    /** Nearest loaded centre in the same dimension, ignoring its range. Null when none is loaded. */
    private @Nullable MTEDroneCentre findNearestCentre(World world, int x, int y, int z) {
        return MTEDroneCentre.getCentreMap()
            .get(world.provider.dimensionId)
            .stream()
            .filter(MTEDroneCentre::isValid)
            .min(Comparator.comparingDouble(target -> distanceSqTo(target, x, y, z)))
            .orElse(null);
    }

    private static double distanceSqTo(MTEDroneCentre target, int x, int y, int z) {
        return target.getCoords()
            .distanceSq(x, y, z, false);
    }

    private static int getDistanceTo(MTEDroneCentre target, int x, int y, int z) {
        return (int) Math.sqrt(distanceSqTo(target, x, y, z));
    }

    // Same test as the one deciding whether a centre can be linked, so the tooltip never contradicts it
    private static boolean isInRange(MTEDroneCentre target, int x, int y, int z) {
        int range = target.getRange();
        return distanceSqTo(target, x, y, z) < (double) range * range;
    }

    /** Distance line with the distance itself green when the centre can reach this module and red when it cannot. */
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

    private static boolean isInSameDimension(MTEDroneCentre target, World world) {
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
        if (nbt.hasKey("key")) this.key = nbt.getString("key");
        if (nbt.hasKey("useRender")) this.useRender = nbt.getBoolean("useRender");
        return true;
    }

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return COPIED_DATA_IDENTIFIER;
    }
}
