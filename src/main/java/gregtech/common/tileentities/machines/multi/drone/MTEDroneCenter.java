package gregtech.common.tileentities.machines.multi.drone;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlockAnyMeta;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.objects.XSTR.XSTR_INSTANCE;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTStructureUtility.ofSheetMetal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.common.collect.HashMultimap;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.util.Vec3Impl;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.GTMod;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.covers.CoverControlsWork;
import gregtech.common.covers.conditions.RedstoneCondition;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.gui.modularui.multiblock.dronecenter.DroneCenterGuiUtil;
import gregtech.common.gui.modularui.multiblock.dronecenter.MTEDroneCenterGui;
import gregtech.common.items.ItemTierDrone;
import gregtech.common.render.DroneRender;
import gregtech.common.render.IMTERenderer;
import gregtech.common.tileentities.machines.multi.drone.production.ProductionRecord;
import io.netty.buffer.ByteBuf;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEDroneCenter extends MTEExtendedPowerMultiBlockBase<MTEDroneCenter>
    implements ISurvivalConstructable, IMTERenderer, ICasingTextureProvider {

    private static final IIconContainer ACTIVE = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/DRONE_CENTRE_ACTIVE");
    private static final IIconContainer FACE = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/DRONE_CENTRE_FACE");
    private static final IIconContainer INACTIVE = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/DRONE_CENTRE_INACTIVE");
    private static final int CASINGS_MIN = 20;
    private static final int OFFSET_X = 5;
    private static final int OFFSET_Y = 3;
    private static final int OFFSET_Z = 0;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final String STRUCTURE_PIECE_MAIN_LEGACY = "main_legacy";

    public static final int MAX_GROUPS = 64;

    private int casingAmount = 0;
    private Vec3Impl centerCoord;
    private int droneLevel = 0;
    private boolean usingLegacyStructure = true;

    private int selectedTime = 10;
    private int activeGroup = 0;
    private String searchFilter = "";
    private String productionSearchFilter = "";
    private boolean useRender = true;
    private boolean renderActive = false;
    private boolean searchOriginalName;
    private boolean editMode;
    private boolean autoUpdate = true;
    private DroneCenterGuiUtil.SortMode sortMode = DroneCenterGuiUtil.SortMode.NAME;
    private String key = "";

    public List<String> group = IntStream.rangeClosed(0, 7)
        .mapToObj(String::valueOf)
        .collect(Collectors.toCollection(ArrayList::new));
    private final HashMap<UUID, String> connectionNames = new HashMap<>();
    private final HashMap<UUID, Long> connectionGroups = new HashMap<>();
    private boolean renamingActiveGroup = false;
    public ProductionRecord productionDataRecorder = new ProductionRecord();
    private final DroneConnections connections = new DroneConnections();
    private final Set<MTEHatchDroneDownLink> downlinks = new HashSet<>();

    // Save center by dimID
    private static final HashMultimap<Integer, MTEDroneCenter> droneMap = HashMultimap.create();
    private static IStructureDefinition<MTEDroneCenter> STRUCTURE_DEFINITION = null;

    public MTEDroneCenter(String name) {
        super(name);
    }

    public MTEDroneCenter(int ID, String Name, String NameRegional) {
        super(ID, Name, NameRegional);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEDroneCenter(super.mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        if (side == aFacing) {
            if (aActive) {
                return new ITexture[] { getCasingTexture(), TextureFactory.builder()
                    .addIcon(ACTIVE)
                    .extFacing()
                    .build() };
            } else {
                return new ITexture[] { getCasingTexture(), TextureFactory.builder()
                    .addIcon(INACTIVE)
                    .extFacing()
                    .build() };
            }
        } else if (side == aFacing.getOpposite()) {
            return new ITexture[] { getCasingTexture(), TextureFactory.builder()
                .addIcon(FACE)
                .extFacing()
                .build() };
        }
        return new ITexture[] { getCasingTexture() };
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.SolidSteelMachineCasing.getCasingTexture();
    }

    @Override
    public IStructureDefinition<MTEDroneCenter> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEDroneCenter>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN_LEGACY,
                    transpose(
                        new String[][] {
                            { "     ", "     ", "     ", "     ", "HHHHH", "HHHHH", "HHHHH", "HHHHH", "HHHHH" },
                            { "HH~HH", "H   H", "H   H", "H   H", "HFFFH", "HHHHH", "HFFFH", "H   H", "HHHHH" },
                            { "HHHHH", "HGGGH", "HGIGH", "HGGGH", "HHHHH", "HHHHH", "HHHHH", "HHHHH", "HHHHH" },
                            { "H   H", "     ", "     ", "     ", "     ", "     ", "     ", "     ", "H   H" } }))
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    new String[][] { { "    CCC    ", "           ", "           ", "    A~A    " },
                        { "  CC   CC  ", "     D     ", "    D D    ", "  AABBBAA  " },
                        { " C       C ", "   DDEDD   ", "  D DDD D  ", " ABBBBBBBA " },
                        { " C       C ", "  DEEEEED  ", "   D   D   ", " ABBBBBBBA " },
                        { "C         C", "  DEEEEED  ", " DD     DD ", "ABBBBBBBBBA" },
                        { "C         C", " DEEEEEEED ", "  D     D  ", "ABBBBBBBBBA" },
                        { "C         C", "  DEEEEED  ", " DD     DD ", "ABBBBBBBBBA" },
                        { " C       C ", "  DEEEEED  ", "   D   D   ", " ABBBBBBBA " },
                        { " C       C ", "   DDEDD   ", "  D DDD D  ", " ABBBBBBBA " },
                        { "  CC   CC  ", "     D     ", "    D D    ", "  AABBBAA  " },
                        { "    CCC    ", "           ", "           ", "    AAA    " } })
                .addElement(
                    'A',
                    buildHatchAdder(MTEDroneCenter.class).atLeast(InputBus)
                        .casingIndex(Casings.SolidSteelMachineCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(t -> t.casingAmount++, Casings.SolidSteelMachineCasing.asElement())))
                .addElement('B', Casings.SteelPipeCasing.asElement())
                .addElement('C', ofFrame(Materials.Iron))
                .addElement('D', ofFrame(Materials.Steel))
                .addElement('E', lazy(t -> {
                    if (Mods.Chisel.isModLoaded()) {
                        Block hempcrete = GameRegistry.findBlock(Mods.Chisel.ID, "hempcrete");
                        return ofBlockAnyMeta(hempcrete, 15);
                    } else {
                        return ofSheetMetal(Materials.Steel);
                    }
                }))
                .addElement(
                    'H',
                    buildHatchAdder(MTEDroneCenter.class).atLeast(InputBus)
                        .casingIndex(Casings.StableTitaniumMachineCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(t -> t.casingAmount++, Casings.StableTitaniumMachineCasing.asElement())))
                .addElement('F', chainAllGlasses())
                .addElement('G', Casings.HeatProofMachineCasing.asElement())
                .addElement('I', Casings.RobustTungstenSteelMachineCasing.asElement())
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.drone_centre"))
            .addMarkdown(new ResourceLocation("gregtech", "drone-centre"))
            .beginStructureBlock(11, 4, 11, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("61", Casings.SteelPipeCasing.getLocalizedName(), false)
            .addCasing("47", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Steel), false)
            .addCasing("29", StatCollector.translateToLocal("gt.mbtt.structure.hempcrete_any_color"), false)
            .addCasing("28", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Iron), false)
            .addCasing(CASINGS_MIN + "-26", Casings.SolidSteelMachineCasing.getLocalizedName(), false)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_machine_casing"), 1)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, OFFSET_X, OFFSET_Y, OFFSET_Z);
    }

    @Override
    public int survivalConstruct(ItemStack stack, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stack,
            OFFSET_X,
            OFFSET_Y,
            OFFSET_Z,
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        // I don't think a drone can take off HORIZONTALLY!
        return (d, r, f) -> (d.flag & (ForgeDirection.UP.flag | ForgeDirection.DOWN.flag)) == 0 && r.isNotRotated()
            && !f.isVerticallyFliped();
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        if (checkPiece(STRUCTURE_PIECE_MAIN_LEGACY, 2, 1, 0, null)) {
            usingLegacyStructure = true;
            checkCasingMin(errors, casingAmount, 85);
            checkHasInputBus(errors);
            return;
        }
        clearHatches();
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        usingLegacyStructure = false;
        checkCasingMin(errors, casingAmount, CASINGS_MIN);
        checkHasInputBus(errors);
    }

    @Override
    public final void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        super.onScrewdriverRightClick(side, aPlayer, aX, aY, aZ, aTool);
        renderActive = useRender = !useRender;
        aPlayer.addChatComponentMessage(
            new ChatComponentTranslation(
                "GT5U.machines.dronecentre." + (useRender ? "enableRender" : "disableRender")));
        issueTileUpdate();
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        renderActive = false;
        issueTileUpdate();
        super.stopMachine(reason);
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide()) {
            if (aBaseMetaTileEntity.isActive() && aTick % 20 == 0) {
                if (switch (droneLevel) {
                    case 1 -> aBaseMetaTileEntity.getRandomNumber(28800);
                    case 2 -> aBaseMetaTileEntity.getRandomNumber(172800);
                    default -> 1;
                } == 0) {
                    droneLevel = 0;
                    startRecipeProcessing();
                    if (!tryConsumeDrone()) stopMachine(ShutDownReasonRegistry.outOfStuff("Any Drone", 1));
                    endRecipeProcessing();
                    issueTileUpdate();
                }
            }
            if (aTick % 200 == 0) {
                productionDataRecorder.update();
                for (MTEHatchDroneDownLink downlink : downlinks) downlink.validateConnections();
                // In rare cases, invalid connection may stay on the list, so we need to a check here too.
                connections.removeIf(connection -> !connection.isValid());
                // In rare cases, this status may not refresh to the connection. Manually refresh it.
                for (DroneConnection connection : connections.values()) {
                    connection.setActive(
                        connection.getLinkedMachine()
                            .isAllowedToWork());
                }
            }
        }
        if (mMaxProgresstime > 0 && mMaxProgresstime - mProgresstime == 1) {
            renderActive = false;
            issueTileUpdate();
        }
        super.onPostTick(aBaseMetaTileEntity, aTick);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        droneLevel = aNBT.getInteger("drone");
        useRender = aNBT.getBoolean("useRender");
        sortMode = DroneCenterGuiUtil.SortMode.fromName(aNBT.getString("sort"));
        productionDataRecorder.readFromNBT(aNBT.getCompoundTag("productionData"));
        NBTTagCompound GroupNBT = aNBT.getCompoundTag("Group");
        int size = GroupNBT.getInteger("size");
        if (size == 0) {
            size = 8;
        }
        group.clear();
        for (int i = 0; i < size; i++) {
            String name = GroupNBT.getString(String.valueOf(i));
            if (name.isEmpty()) {
                name = String.valueOf(i);
            }
            group.add(name);
        }
        activeGroup = aNBT.getInteger("activeGroup");
        autoUpdate = aNBT.getBoolean("dynamicUpdate");
        key = aNBT.getString("key");

        NBTTagList connNamesList = aNBT.getTagList("connectionNames", 10);
        connectionNames.clear();
        for (int i = 0; i < connNamesList.tagCount(); i++) {
            NBTTagCompound entry = connNamesList.getCompoundTagAt(i);
            connectionNames.put(new UUID(entry.getLong("m"), entry.getLong("l")), entry.getString("n"));
        }
        NBTTagList connGroupsList = aNBT.getTagList("connectionGroups", 10);
        connectionGroups.clear();
        for (int i = 0; i < connGroupsList.tagCount(); i++) {
            NBTTagCompound entry = connGroupsList.getCompoundTagAt(i);
            connectionGroups.put(new UUID(entry.getLong("m"), entry.getLong("l")), entry.getLong("g"));
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("drone", droneLevel);
        aNBT.setBoolean("useRender", useRender);
        aNBT.setString("sort", sortMode.toString());
        aNBT.setTag("productionData", productionDataRecorder.writeToNBT());
        NBTTagCompound GroupNBT = new NBTTagCompound();
        GroupNBT.setInteger("size", group.size());
        for (int i = 0; i < group.size(); i++) GroupNBT.setString(String.valueOf(i), group.get(i));
        aNBT.setTag("Group", GroupNBT);
        aNBT.setInteger("activeGroup", activeGroup);
        aNBT.setBoolean("dynamicUpdate", autoUpdate);
        aNBT.setString("key", key);

        NBTTagList connNamesList = new NBTTagList();
        connectionNames.forEach((uuid, name) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("m", uuid.getMostSignificantBits());
            entry.setLong("l", uuid.getLeastSignificantBits());
            entry.setString("n", name);
            connNamesList.appendTag(entry);
        });
        aNBT.setTag("connectionNames", connNamesList);

        NBTTagList connGroupsList = new NBTTagList();
        connectionGroups.forEach((uuid, mask) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("m", uuid.getMostSignificantBits());
            entry.setLong("l", uuid.getLeastSignificantBits());
            entry.setLong("g", mask);
            connGroupsList.appendTag(entry);
        });
        aNBT.setTag("connectionGroups", connGroupsList);
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setInteger("connectionCount", connections.size());
        if (droneLevel != 0) {
            tag.setInteger("droneLevel", droneLevel);
        }
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        list.add(
            EnumChatFormatting.AQUA + StatCollector
                .translateToLocalFormatted("GT5U.waila.drone_downlink.droneLevel", tag.getInteger("droneLevel")));
        list.add(
            StatCollector.translateToLocalFormatted(
                "GT5U.waila.drone_downlink.connectionCount",
                tag.getInteger("connectionCount")));
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        if (droneLevel == 0) {
            if (!tryConsumeDrone()) return SimpleCheckRecipeResult.ofFailure("drone_noDrone");
        }
        if (droneLevel < 4) tryUpdateDrone();
        mMaxProgresstime = 200 * droneLevel;
        renderActive = true;
        return SimpleCheckRecipeResult.ofSuccess("drone_operating");
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        if (aBaseMetaTileEntity.isServerSide()) {
            if (droneMap.containsValue(this)) return;
            centerCoord = new Vec3Impl(
                aBaseMetaTileEntity.getXCoord(),
                aBaseMetaTileEntity.getYCoord(),
                aBaseMetaTileEntity.getZCoord());
            droneMap.put(aBaseMetaTileEntity.getWorld().provider.dimensionId, this);
            if (droneLevel == 4) droneMap.put(Integer.MAX_VALUE, this);
            MTEHatchDroneDownLink.linkUnlinkedDownlinks();
        }
    }

    @Override
    public void onBlockDestroyed() {
        connections.clear();
        if (droneLevel != 0) spawnDroneItem();
        super.onBlockDestroyed();
    }

    private void spawnDroneItem() {
        ItemStack insideDrone = new ItemStack(switch (droneLevel) {
            case 1 -> ItemList.TierdDrone0.getItem();
            case 2 -> ItemList.TierdDrone1.getItem();
            case 3 -> ItemList.TierdDrone2.getItem();
            case 4 -> ItemList.TierdDrone3.getItem();
            default -> null;
        }, 1);
        final EntityItem tItemEntity = new EntityItem(
            getBaseMetaTileEntity().getWorld(),
            getBaseMetaTileEntity().getXCoord() + XSTR_INSTANCE.nextFloat() * 0.8F + 0.1F,
            getBaseMetaTileEntity().getYCoord() + XSTR_INSTANCE.nextFloat() * 0.8F + 0.1F,
            getBaseMetaTileEntity().getZCoord() + XSTR_INSTANCE.nextFloat() * 0.8F + 0.1F,
            insideDrone);
        tItemEntity.motionX = (XSTR_INSTANCE.nextGaussian() * 0.05D);
        tItemEntity.motionY = (XSTR_INSTANCE.nextGaussian() * 0.25D);
        tItemEntity.motionZ = (XSTR_INSTANCE.nextGaussian() * 0.05D);
        getBaseMetaTileEntity().getWorld()
            .spawnEntityInWorld(tItemEntity);
    }

    @Override
    public void onRemoval() {
        droneMap.remove(getBaseMetaTileEntity().getWorld().provider.dimensionId, this);
        if (droneLevel == 4) droneMap.remove(Integer.MAX_VALUE, this);
        releaseDownlinks();
    }

    @Override
    public void onUnload() {
        droneMap.remove(getBaseMetaTileEntity().getWorld().provider.dimensionId, this);
        if (droneLevel == 4) droneMap.remove(Integer.MAX_VALUE, this);
        releaseDownlinks();
    }

    private void releaseDownlinks() {
        for (MTEHatchDroneDownLink downlink : downlinks) downlink.releaseCenter();
        downlinks.clear();
        MTEHatchDroneDownLink.linkUnlinkedDownlinks();
    }

    void addDownlink(MTEHatchDroneDownLink downlink) {
        downlinks.add(downlink);
    }

    void removeDownlink(MTEHatchDroneDownLink downlink) {
        downlinks.remove(downlink);
    }

    void removeConnection(MTEHatchDroneDownLink downlink, DroneConnection connection) {
        if (connection.hasOwnerOtherThan(connections, downlink.getConnections())) return;
        connections.remove(connection);
    }

    public int getRange() {
        return switch (droneLevel) {
            case 1 -> 128;
            case 2 -> 512;
            case 3, 4 -> 4096;
            default -> 0;
        };
    }

    public int getDroneLevel() {
        return droneLevel;
    }

    public Vec3Impl getCoords() {
        return centerCoord;
    }

    private boolean tryConsumeDrone() {
        List<ItemStack> inputs = getStoredInputs();
        if (inputs.isEmpty()) return false;
        for (ItemStack item : inputs) {
            if (item != null && item.getItem() instanceof ItemTierDrone drone) {
                this.droneLevel = drone.getLevel();
                item.stackSize--;
                updateSlots();
                if (this.droneLevel == 4) {
                    droneMap.put(Integer.MAX_VALUE, this);
                }
                MTEHatchDroneDownLink.linkUnlinkedDownlinks();
                issueTileUpdate();
                return true;
            }
        }
        return false;
    }

    private void tryUpdateDrone() {
        List<ItemStack> inputs = getStoredInputs();
        if (inputs.isEmpty()) return;
        for (ItemStack item : inputs) {
            if (item != null && item.getItem() instanceof ItemTierDrone drone) {
                if (drone.getLevel() <= this.droneLevel) continue;
                this.droneLevel = drone.getLevel();
                issueTileUpdate();
                item.stackSize--;
                updateSlots();
                if (droneLevel == 4) {
                    droneMap.put(Integer.MAX_VALUE, this);
                }
                MTEHatchDroneDownLink.linkUnlinkedDownlinks();
                return;
            }
        }
    }

    public void turnOnAll() {
        for (DroneConnection droneConnection : connections.values()) {
            if (droneConnection.isValid()
                && (activeGroup == 0 || (droneConnection.getGroupMask() & (1L << activeGroup)) != 0)) {
                MTEMultiBlockBase linkedMachine = droneConnection.getLinkedMachine();
                if (linkedMachine != null) {
                    IGregTechTileEntity igte = linkedMachine.getBaseMetaTileEntity();
                    if (igte != null && igte.getLastShutDownReason() == ShutDownReasonRegistry.POWER_LOSS) {
                        GTMod.proxy.powerfailTracker.removePowerfailEvents(igte);
                    }
                    linkedMachine.enableWorking();
                }
            }
        }
    }

    public void turnOffAll(boolean force) {
        for (DroneConnection droneConnection : connections.values()) {
            if (droneConnection.isValid()
                && (activeGroup == 0 || (droneConnection.getGroupMask() & (1L << activeGroup)) != 0)) {
                MTEMultiBlockBase linkedMachine = droneConnection.getLinkedMachine();
                if (linkedMachine != null) {
                    linkedMachine.disableWorking();
                    if (force && linkedMachine.getBaseMetaTileEntity() != null) {
                        for (int i = 0; i < 6; i++) {
                            if (linkedMachine.getBaseMetaTileEntity()
                                .hasCoverAtSide(ForgeDirection.getOrientation(i))
                                && linkedMachine.getBaseMetaTileEntity()
                                    .getCoverAtSide(
                                        ForgeDirection.getOrientation(i)) instanceof CoverControlsWork cover) {
                                cover.setRedstoneCondition(RedstoneCondition.DISABLE);
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void writeToStream(ByteBuf buffer) {
        super.writeToStream(buffer);
        buffer.writeBoolean(usingLegacyStructure);
        buffer.writeBoolean(useRender);
        buffer.writeBoolean(renderActive);
        buffer.writeInt(droneLevel);
    }

    @Override
    public void readFromStream(ByteBuf buffer) {
        super.readFromStream(buffer);
        usingLegacyStructure = buffer.readBoolean();
        useRender = buffer.readBoolean();
        renderActive = buffer.readBoolean();
        droneLevel = buffer.readInt();
    }

    private void issueTileUpdate() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base != null && !base.isClientSide()) {
            base.issueTileUpdate();
        }
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEDroneCenterGui(this);
    }

    public static HashMultimap<Integer, MTEDroneCenter> getCenterMap() {
        return droneMap;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    public DroneConnections getConnections() {
        return connections;
    }

    public Optional<MTEMultiBlockBase> findConnection(UUID uuid) {
        return Optional.ofNullable(connections.get(uuid))
            .map(DroneConnection::getLinkedMachine);
    }

    public DroneCenterGuiUtil.SortMode getSortMode() {
        return sortMode;
    }

    public void setSortMode(DroneCenterGuiUtil.SortMode sortMode) {
        this.sortMode = sortMode;
    }

    public String getSearchBarText() {
        return searchFilter;
    }

    public void setSearchBarText(String text) {
        searchFilter = text;
    }

    public String getProductionSearchFilter() {
        return productionSearchFilter;
    }

    public void setProductionSearchFilter(String productionSearchFilter) {
        this.productionSearchFilter = productionSearchFilter;
    }

    public void setConnectionName(UUID uuid, String name) {
        connectionNames.put(uuid, name);
    }

    public String getConnectionName(UUID uuid, String defaultName) {
        return connectionNames.getOrDefault(uuid, defaultName);
    }

    public void setConnectionGroups(UUID uuid, long mask) {
        connectionGroups.put(uuid, mask);
    }

    public long getConnectionGroups(UUID uuid) {
        return connectionGroups.getOrDefault(uuid, 0L);
    }

    public boolean getRenamingActiveGroup() {
        return renamingActiveGroup;
    }

    public void setRenamingActiveGroup(boolean renamingActiveGroup) {
        this.renamingActiveGroup = renamingActiveGroup;
    }

    public void addNewGroup() {
        if (group.size() < MAX_GROUPS) {
            group.add(String.valueOf(group.size()));
        }
    }

    public void deleteGroup(int index) {
        if (index > 0 && index < group.size()) {
            group.remove(index);
            HashMap<UUID, Long> updatedGroups = new HashMap<>();
            connectionGroups.forEach((uuid, mask) -> {
                long lowerBits = mask & ((1L << index) - 1);
                long upperBits = (mask >> 1) & -(1L << index);
                updatedGroups.put(uuid, lowerBits | upperBits);
            });
            connectionGroups.clear();
            connectionGroups.putAll(updatedGroups);
            // `setGroupMask()` writes to `connectionGroups`. Copy the masks of `connections` from the shifted map
            for (DroneConnection conn : connections.values()) {
                conn.setGroupMask(getConnectionGroups(conn.uuid));
            }
        }
    }

    public boolean getSearchOriginalName() {
        return searchOriginalName;
    }

    public void setSearchOriginalName(boolean searchOriginalName) {
        this.searchOriginalName = searchOriginalName;
    }

    public boolean getEditMode() {
        return editMode;
    }

    public void setEditMode(boolean editMode) {
        this.editMode = editMode;
    }

    public boolean shouldUpdate() {
        return autoUpdate;
    }

    public void setUpdate(boolean dynamicUpdate) {
        this.autoUpdate = dynamicUpdate;
    }

    public int getSelectedTime() {
        return selectedTime;
    }

    public void setSelectedTime(int selectedTime) {
        this.selectedTime = selectedTime;
    }

    public int getActiveGroup() {
        return activeGroup;
    }

    public void setActiveGroup(int activeGroup) {
        this.activeGroup = activeGroup;
    }

    public String getKey() {
        return key;
    }

    public void setKey(@Nullable String key) {
        if (key == null || key.equals(this.key)) return;
        this.key = key;
        if (getBaseMetaTileEntity().isServerSide()) MTEHatchDroneDownLink.linkUnlinkedDownlinks();
    }

    @Override
    public void renderTESR(double x, double y, double z, float timeSinceLastTick) {
        if (!useRender || !renderActive) return;
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) return;
        ForgeDirection back = getExtendedFacing().getRelativeBackInWorld();
        int offset = usingLegacyStructure ? 2 : 5;
        x += offset * back.offsetX;
        y += (usingLegacyStructure ? 0 : 3);
        z += offset * back.offsetZ;
        DroneRender.renderDrone(x, y, z, timeSinceLastTick, droneLevel);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        return IMTERenderer.super.getRenderBoundingBox(x, y, z).expand(6, 4, 6);
    }
}
