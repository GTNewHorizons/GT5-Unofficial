package tectech.voidcraft.uss;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import javax.annotation.Nonnull;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.common.collect.ImmutableList;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.ErrorType;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.scanner.ChatComponentFluidUnit;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tileentities.machines.MTEHatchInputBusME;
import gregtech.common.tileentities.machines.MTEHatchInputME;
import gtPlusPlus.core.util.minecraft.ItemUtils;
import tectech.thing.casing.BlockGTCasingsTT;
import tectech.thing.casing.TTCasingsContainer;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;
import tectech.voidcraft.VoidcraftLog;
import tectech.voidcraft.debug.VoidcraftDebugEffectRegistry;
import tectech.voidcraft.item.ItemUSSController;
import tectech.voidcraft.machine.MTEVoidcraftStorageBay;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * Unstable Solar System is an EoH rework machine in the Phase 2 vertical slice.
 *
 * <p>
 * The machine is a new parallel to the legacy Eye of Harmony, and the legacy code stays untouched. The shell is the
 * legacy sphere scaled two times about the sphere center, with the same casings, field generators, hatch rules, and
 * per-type block counts. The anchor is at the scaled controller slot. An <em>ignitable star</em> is hosted by the
 * machine instead of planet mining for star matter:
 * <ul>
 * <li>COLD until a {@link ItemUSSController} is inserted into the controller slot.</li>
 * <li>IGNITED: the star burns, the render block is placed, and the lifespan from {@link USSConstants} is counted down
 * every machine tick. The spacetime compression field tier is used for the star rendering size and miner ore band, and
 * the controller item is used for the star class.</li>
 * <li>When the lifespan reaches zero, the expiry pipeline through {@link #starExpires()} is used to pay out the
 * Spacetime yield and Universium, evolve the star with auto-ignition on the upgraded controller, or terminate the
 * system by consuming the controller and returning the state to COLD.</li>
 * </ul>
 *
 * <p>
 * This slice has placeholder energy and recipe behavior. The placeholder energy table is
 * {@link USSConstants#starDrawEUt(int)}, and {@link #checkProcessing_EM()} returns NO_RECIPE because this is a state
 * machine. The global energy model is planned for Phase 6. The legacy EoH remains unchanged in the same world.
 *
 * @see VoidcraftUSS
 * @see USSConstants
 * @see ItemUSSController
 * @see docs/Voidcraft_Implementation_Plan.md
 *
 *      <p>
 *      <b>Layout.</b> The machine state is stored in this class, including the star model, fleet, sites, and
 *      registries, and
 *      the lifecycle is handled through structure, ignition, burn, expiry, evolution, and saving. The state is read and
 *      written by collaborator classes:
 *      <ul>
 *      <li>{@link USSFleet}: launches, the per-tick ship loop, game seams, completions, losses, Voidbase sites, and
 *      stations.</li>
 *      <li>{@link USSShipActions}: construction, ship-to-ship cargo transfer, REPAIR, and STABILIZE.</li>
 *      <li>{@link USSInfrastructureTicker}: the Dyson Swarm, Stellar Injector, and infrastructure builders.</li>
 *      <li>{@link USSRenderSync}: the star render block and fleet render anchor.</li>
 *      <li>{@link USSModules}: docked gateways, Storage Bays, and the star-expiry yield.</li>
 *      <li>{@link USSDebugTools}: creative debug item hooks.</li>
 *      <li>{@link USSStructureShape}: the structure shape.</li>
 *      </ul>
 */
@SuppressWarnings("SpellCheckingInspection")
@IMetaTileEntity.SkipGenerateDescription
public class MTEUnstableSolarSystem extends TTMultiblockBase implements ISurvivalConstructable, USSPilotWorld {

    /** See {@link USSFleet}. */
    final USSFleet fleet = new USSFleet(this);

    /** See {@link USSRenderSync}. */
    final USSRenderSync renderSync = new USSRenderSync(this);

    /** See {@link USSModules}. */
    final USSModules modules = new USSModules(this);

    /** See {@link USSInfrastructureTicker}. */
    final USSInfrastructureTicker infrastructure = new USSInfrastructureTicker(this);

    /** See {@link USSDebugTools}. */
    final USSDebugTools debugTools = new USSDebugTools(this);

    /** See {@link USSShipActions}. */
    final USSShipActions shipActions = new USSShipActions(this);

    /** The structure piece name is the same as the legacy EoH because the shell is identical. */
    protected static final String STRUCTURE_PIECE_MAIN = "main";

    // Region variables use the same field names as the legacy EoH, and the structure callbacks below provide the
    // values.
    private static IIconContainer ScreenOFF;
    private static IIconContainer ScreenON;

    int spacetimeCompressionFieldMetadata = -1;
    private int timeAccelerationFieldMetadata = -1;
    private int stabilisationFieldMetadata = -1;

    /** The render-block animation is toggled by the screwdriver and persisted in NBT. */
    boolean animationsEnabled = true;

    /** The star lifecycle model is persisted in NBT so the state remains after chunk and world reloads. */
    VoidcraftUSS uss = VoidcraftUSS.cold();

    /** The controller lock is suspended to allow inventory teardown while the lit star controller slot is locked. */
    private boolean controllerLockSuspended;

    /**
     * Voidbase construction sites use one site per anchor. A Constructor CONSTRUCT leg creates or fills the site, and
     * the base is spawned by a completed site before the site is removed. The sites persist in NBT and are discarded on
     * burnout or teardown like the ships.
     */
    final List<USSBaseSite> baseSites = new ArrayList<USSBaseSite>();

    /**
     * The fleet render signature last pushed to the fleet anchor is a hash of the fleet count, entity integrity, and
     * site progress. The fleet tick resyncs the anchor when integrity decay, repair, or site fill changes the
     * signature, so the client tint and fill follow the server without per-tick packets.
     */
    long lastFleetRenderSignature = -1L;

    /**
     * The system gateways are registered by {@code MTEVoidcraftGateway} machines that locked onto this USS, and each
     * gateway re-registers on the gateway launch-target scan. The map is keyed by world-block coordinates and stores
     * the same coordinates as values. This is the server-side source of the gateway list rendered by the fleet anchor
     * as a permanent part of the system view, even with an empty fleet. Destroyed gateways are pruned through
     * {@link #pruneGateways(int[])}. The map is in memory, and the gateway launch-target scans and re-registration are
     * repeated after a world reload.
     */
    final Map<String, int[]> gatewayBlocks = new LinkedHashMap<String, int[]>();
    /** The star-expiry yield is waiting for a docked Storage Bay and is saved with the machine. */
    final USSYieldBuffer expiryYield = new USSYieldBuffer();

    /** The Storage Bays docked on the faces of this structure register themselves like the gateways. */
    final Map<String, int[]> bayBlocks = new LinkedHashMap<String, int[]>();

    /**
     * The ticks elapsed since the last stellar-acceleration drain are server bookkeeping and are not persisted. A
     * reload resumes the cycle.
     */
    private long accelerationTicks = 0L;

    /**
     * The ticks elapsed since the last Stellar Injector size step are server bookkeeping and are not persisted. A
     * reload resumes the cycle.
     */
    long injectorStepTicks = 0L;

    /**
     * The Tachyon Rich Temporal Fluid drained by the last completed second is measured in mB. While the value is
     * greater than 0, the virtual orbit clock advances at the proportional rate for the rest of that second. The value
     * is zero after star death or machine stop.
     */
    private long lastAccelerationSecondMB = 0L;

    /**
     * The orbit-clock phase of the current acceleration window is used for the start and end smoothing of the virtual
     * orbit clock, with ramp up on the first acceleration second and ramp down on the last. The phase is server
     * bookkeeping and is not persisted. A reload resumes the cycle.
     */
    private USSStellarEvolution.AccelerationPhase accelPhase = USSStellarEvolution.AccelerationPhase.IDLE;

    /**
     * Whether an acceleration second has completed since ignition is true for the first acceleration second, which
     * ramps up, and false for the middle seconds. The flag is server bookkeeping and is not persisted.
     */
    private boolean accelerationActive = false;

    /**
     * The sub-tick remainder of the virtual orbit clock advance is fractional while the acceleration start and end
     * ramps run. The whole part goes into the clock, and the remainder remains for the next tick. The accumulator is
     * server bookkeeping and is not persisted.
     */
    private double orbitFractionalAccumulator = 0.0;

    // Region mining mission uses Phase 4 pass 5 with up to USSConstants.MAX_SHIPS_PER_USS ships in flight per USS. A
    // large fleet is rendered by one fleet anchor block rather than one block per ship.

    /**
     * The fleet entities include every in-flight ship and every anchored Voidbase. A non-null anchor on the entity is
     * the base indicator. The list index is the entity slot, with ships in launch order and bases joining the tail.
     * Each entity has cargo and, for a ship, return targets captured at launch, so a mission from any gateway or bay
     * pair is routed back to the launchers for that mission.
     */
    final List<VoidcraftActiveShip> activeShips = new ArrayList<>();

    /**
     * The pilots are one per fleet entity and index-parallel to {@link #activeShips}. Each pilot runs the entity
     * program, which is the controller instruction list, against this MTE through the {@link USSPilotWorld} game seam.
     * The pilot leg decisions are made by the pilot, and the entities themselves are passive leg drivers.
     */
    final List<USSShipPilot> pilots = new ArrayList<>();

    /**
     * In-flight SEND and TAKE transfers use one session per source ship, keyed by the source ship flight id. Every
     * fleet session map below and every {@code targetUuid} is keyed by
     * {@link VoidcraftActiveShip#getFlightId() flight ids} rather than item uuids, because copies of one ship item
     * share that uuid and would otherwise share sessions. The sessions are transient bookkeeping and are not persisted.
     * A mid-transfer disappears after a chunk reload, and DONE is reported by the source ship command after a false
     * tick. The units already moved stay moved.
     */
    final Map<String, USSCargoTransferState> cargoTransfers = new HashMap<String, USSCargoTransferState>();

    /**
     * One in-flight transfer has the paced leg and the target ship identity, which is re-resolved by uuid every tick.
     */
    static final class USSCargoTransferState {

        USSCargoTransfer leg;
        String targetUuid;
        String targetName;

        /** The target is the star Stellar Injector cargo buffer for the SEND and TAKE star pass. */
        boolean starTarget;
    }

    /**
     * In-flight REPAIR sessions are keyed by the executing entity uuid: one anchored station repairing itself or a
     * co-located fleet member. The sessions are persisted so the executor command resumes its poll after a reload.
     */
    final Map<String, USSRepairState> repairs = new HashMap<String, USSRepairState>();

    /**
     * One in-flight repair has the pacing countdown and the target entity identity, which is re-resolved by uuid every
     * tick.
     */
    static final class USSRepairState {

        /** The ticks until the next integrity step are one game second. */
        int ticks;
        /** The target entity uuid is the identifier for the entity being repaired. */
        String targetUuid;
    }

    /**
     * In-flight STABILIZE windows use the matrix activation command and are keyed by the executing base uuid, with one
     * window per base. A base program re-arms the window per program loop. The windows are persisted so the executor
     * command resumes its poll after a reload, and the live sessions are queried for the expiry weight read.
     */
    final Map<String, USSStabilize.Session> stabilizes = new HashMap<String, USSStabilize.Session>();

    /**
     * The state id last pushed to each slot ship render tile entity is used to reduce per-tick description packets. The
     * array starts at -1, meaning the initial state is unset. During NBT load, each entry is set to the restored ship
     * current state because the slot render tile entity already has that state in a separate NBT.
     */
    final int[] lastPushedShipStates = initLastPushedShipStates();

    private static int[] initLastPushedShipStates() {
        int[] states = new int[USSConstants.MAX_SHIPS_PER_USS];
        Arrays.fill(states, -1);
        return states;
    }

    /**
     * The leg id last pushed to each slot ship render tile entity is part of the Phase C programming framework. The leg
     * ID through {@link VoidcraftActiveShip#getLegId()} is pushed alongside the state so a leg of the same state as the
     * previous one still animates from the leg start. The leg-progress phase is reset by the client when the leg id
     * changes.
     */
    final int[] lastPushedLegIds = initLastPushedLegIds();

    private static int[] initLastPushedLegIds() {
        int[] ids = new int[USSConstants.MAX_SHIPS_PER_USS];
        Arrays.fill(ids, -1);
        return ids;
    }

    /**
     * The fleet anchor dirty flag is set when any ship state changes during a tick. The whole fleet is pushed to its
     * one render block at most once per tick, and a full-fleet description packet is used instead of per-ship packets
     * once the fleet has dozens or hundreds of ships.
     */
    boolean fleetDirty;

    /**
     * The legacy ship render cleanup runs once per MTE lifetime as an in-memory idempotent check through
     * {@link #cleanupLegacyShipRender()}.
     */
    boolean legacyShipRenderCleaned;

    /**
     * The plain log4j logger at INFO is used instead of {@code GTLog.conditionalLogger}, which forces Level.OFF, so the
     * mission lifecycle reaches the game log.
     */
    static final Logger LOGGER = LogManager.getLogger("Voidcraft USS");

    /**
     * The interval in MTE ticks between per-ship progress heartbeats keeps the game log informative by limiting each
     * in-flight ship line to one per interval and avoiding per-tick spam.
     */
    static final long PROGRESS_LOG_INTERVAL = 100L;

    /**
     * The ticks since the last progress heartbeat are kept by {@link #tickShips()}. The counter advances once per
     * machine tick while at least one ship is in flight and resets while the fleet is empty. The heartbeat occurs when
     * the counter reaches {@link #PROGRESS_LOG_INTERVAL}.
     */
    long progressLogTicks = 0L;

    /**
     * The per-base launch countdown maps ship UUID to machine ticks until the next Satellite Rail Launcher launch. It
     * is kept by {@link #tickSatelliteLauncher(VoidcraftActiveShip)} and cleared when the star burns out, which loses
     * every mission in flight.
     */
    final java.util.Map<String, Long> satelliteLaunchCountdowns = new java.util.HashMap<>();

    /**
     * The per-base infrastructure-builder countdown maps ship UUID, hash, and type to machine ticks until the base next
     * structure unit. It is kept by {@link #tickInfrastructureBuilder(VoidcraftActiveShip)} and cleared with the fleet.
     */
    final java.util.Map<String, Long> infraBuildCountdowns = new java.util.HashMap<>();

    // endregion

    // NBT tag names use the voidcraft "vc_" naming convention.
    private static final String USS_NBT_TAG = "vc_uss";
    private static final String ANIMATIONS_ENABLED_NBT_TAG = "vc_animations_enabled";
    /**
     * Phase 4 pass 4 stores an NBTTagList of in-flight ships in slot order, and the render anchors are derived rather
     * than stored.
     */
    private static final String ACTIVE_SHIPS_NBT_TAG = "vc_active_ships";
    /** The NBTTagList contains Voidbase construction sites with anchor and per-part delivered counts. */
    private static final String BASE_SITES_NBT_TAG = "vc_uss_base_sites";
    /**
     * The NBTTagList contains in-flight SEND and TAKE transfers. Each entry has the source ship uuid, target ship uuid
     * and name, and the transfer state through {@link USSCargoTransfer#writeToNBT}.
     */
    private static final String CARGO_TRANSFERS_NBT_TAG = "vc_cargo_transfers";
    private static final String CARGO_TRANSFER_SRC_UUID_NBT_TAG = "vc_tr_src_uuid";
    private static final String CARGO_TRANSFER_TGT_UUID_NBT_TAG = "vc_tr_tgt_uuid";
    private static final String CARGO_TRANSFER_TGT_NAME_NBT_TAG = "vc_tr_tgt_name";
    private static final String CARGO_TRANSFER_LEG_NBT_TAG = "vc_tr_leg";
    private static final String CARGO_TRANSFER_STAR_NBT_TAG = "vc_tr_star";
    /**
     * The NBTTagList contains in-flight REPAIR sessions. Each entry has the source entity uuid, target entity uuid, and
     * pacing countdown.
     */
    private static final String REPAIRS_NBT_TAG = "vc_uss_repairs";
    private static final String REPAIR_SRC_UUID_NBT_TAG = "vc_rp_src_uuid";
    private static final String REPAIR_TGT_UUID_NBT_TAG = "vc_rp_tgt_uuid";
    private static final String REPAIR_TICKS_NBT_TAG = "vc_rp_ticks";
    /**
     * The NBTTagList contains in-flight STABILIZE windows. Each entry has the source base uuid, remaining duration,
     * Field Generator countdown, and last consumed Field Generator tier as the window weight.
     */
    private static final String STABILIZES_NBT_TAG = "vc_uss_stabilizes";
    private static final String STABILIZE_SRC_UUID_NBT_TAG = "vc_st_src_uuid";
    private static final String STABILIZE_TICKS_NBT_TAG = "vc_st_ticks";
    private static final String STABILIZE_FIELD_GENERATOR_TICKS_NBT_TAG = "vc_st_fieldgen_ticks";
    private static final String STABILIZE_WEIGHT_NBT_TAG = "vc_st_weight";

    // Multiblock structure.

    /**
     * The Voidcraft structure is the legacy sphere scaled two times about the sphere center with the gaps closed. Every
     * cell between two, four, or eight legacy blocks is filled, so lines stay lines, panels stay solid, and the whole
     * structure stays one face-connected piece through {@link USSStructureShape#scale2x}. The {@code ~} controller slot
     * lands at the anchor position.
     */
    private static final String[][] STRUCTURE_SHAPE = USSStructureShape.VOIDCRAFT;

    private static final IStructureDefinition<MTEUnstableSolarSystem> STRUCTURE_DEFINITION = IStructureDefinition
        .<MTEUnstableSolarSystem>builder()
        .addShape(STRUCTURE_PIECE_MAIN, STRUCTURE_SHAPE)
        .addElement(
            'A',
            GTStructureChannels.EOH_COMPRESSION.use(
                ofBlocksTiered(
                    (block, meta) -> block == TTCasingsContainer.SpacetimeCompressionFieldGenerators ? meta : null,
                    ImmutableList.of(
                        Pair.of(TTCasingsContainer.SpacetimeCompressionFieldGenerators, 0),
                        Pair.of(TTCasingsContainer.SpacetimeCompressionFieldGenerators, 1),
                        Pair.of(TTCasingsContainer.SpacetimeCompressionFieldGenerators, 2),
                        Pair.of(TTCasingsContainer.SpacetimeCompressionFieldGenerators, 3),
                        Pair.of(TTCasingsContainer.SpacetimeCompressionFieldGenerators, 4),
                        Pair.of(TTCasingsContainer.SpacetimeCompressionFieldGenerators, 5),
                        Pair.of(TTCasingsContainer.SpacetimeCompressionFieldGenerators, 6),
                        Pair.of(TTCasingsContainer.SpacetimeCompressionFieldGenerators, 7),
                        Pair.of(TTCasingsContainer.SpacetimeCompressionFieldGenerators, 8)),
                    -1,
                    (t, meta) -> t.spacetimeCompressionFieldMetadata = meta,
                    t -> t.spacetimeCompressionFieldMetadata)))
        .addElement(
            'S',
            GTStructureChannels.EOH_STABILISATION.use(
                ofBlocksTiered(
                    (block, meta) -> block == TTCasingsContainer.StabilisationFieldGenerators ? meta : null,
                    ImmutableList.of(
                        Pair.of(TTCasingsContainer.StabilisationFieldGenerators, 0),
                        Pair.of(TTCasingsContainer.StabilisationFieldGenerators, 1),
                        Pair.of(TTCasingsContainer.StabilisationFieldGenerators, 2),
                        Pair.of(TTCasingsContainer.StabilisationFieldGenerators, 3),
                        Pair.of(TTCasingsContainer.StabilisationFieldGenerators, 4),
                        Pair.of(TTCasingsContainer.StabilisationFieldGenerators, 5),
                        Pair.of(TTCasingsContainer.StabilisationFieldGenerators, 6),
                        Pair.of(TTCasingsContainer.StabilisationFieldGenerators, 7),
                        Pair.of(TTCasingsContainer.StabilisationFieldGenerators, 8)),
                    -1,
                    (t, meta) -> t.stabilisationFieldMetadata = meta,
                    t -> t.stabilisationFieldMetadata)))
        .addElement('C', ofBlock(TTCasingsContainer.sBlockCasingsBA0, 11))
        .addElement('D', ofBlock(TTCasingsContainer.sBlockCasingsBA0, 10))
        .addElement(
            'H',
            buildHatchAdder(MTEUnstableSolarSystem.class)
                .atLeast(InputBus, InputHatch, InputHatch, OutputBus, OutputHatch)
                .casingIndex(Casings.InfiniteSpacetimeEnergyBoundaryCasing.getTextureId())
                .hint(1)
                .buildAndChain(Casings.InfiniteSpacetimeEnergyBoundaryCasing.asElement()))
        .addElement(
            'E',
            GTStructureChannels.EOH_DILATION.use(
                ofBlocksTiered(
                    (block, meta) -> block == TTCasingsContainer.TimeAccelerationFieldGenerator ? meta : null,
                    ImmutableList.of(
                        Pair.of(TTCasingsContainer.TimeAccelerationFieldGenerator, 0),
                        Pair.of(TTCasingsContainer.TimeAccelerationFieldGenerator, 1),
                        Pair.of(TTCasingsContainer.TimeAccelerationFieldGenerator, 2),
                        Pair.of(TTCasingsContainer.TimeAccelerationFieldGenerator, 3),
                        Pair.of(TTCasingsContainer.TimeAccelerationFieldGenerator, 4),
                        Pair.of(TTCasingsContainer.TimeAccelerationFieldGenerator, 5),
                        Pair.of(TTCasingsContainer.TimeAccelerationFieldGenerator, 6),
                        Pair.of(TTCasingsContainer.TimeAccelerationFieldGenerator, 7),
                        Pair.of(TTCasingsContainer.TimeAccelerationFieldGenerator, 8)),
                    -1,
                    (t, meta) -> t.timeAccelerationFieldMetadata = meta,
                    t -> t.timeAccelerationFieldMetadata)))
        .build();

    // Machine logic and tick handling are in this region.

    @Override
    public IStructureDefinition<MTEUnstableSolarSystem> getStructure_EM() {
        return STRUCTURE_DEFINITION;
    }

    public MTEUnstableSolarSystem(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEUnstableSolarSystem(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEUnstableSolarSystem(mName);
    }

    /**
     * The structural rules match the legacy EoH, with the anchor at the scaled position, no CRIb, no energy hatches,
     * exactly one non-stocking input bus, two non-stocking input hatches, one output bus, and one output hatch.
     */
    @Override
    public void checkMachine(IGregTechTileEntity iGregTechTileEntity, ItemStack itemStack,
        List<StructureError> errors) {
        spacetimeCompressionFieldMetadata = -1;
        timeAccelerationFieldMetadata = -1;
        stabilisationFieldMetadata = -1;

        // Check the multiblock structure.
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 32, 32, 0, errors)) return;

        // Reject Crafting Input Buffers, Buses, and Slaves.
        if (!mDualInputHatches.isEmpty()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.crib_not_allowed"));
        }

        // Reject energy hatches because the Phase 6 energy model uses the global energy map.
        if (!mEnergyHatches.isEmpty() || !mExoticEnergyHatches.isEmpty()) {
            errors.add(StructureErrorRegistry.NO_ENERGY_HATCH_NEEDED);
        }

        // Check that there is one input bus and that the bus is not a stocking input bus.
        {
            if (mInputBusses.size() != 1) {
                errors.add(StructureErrors.hatchCount(ErrorType.NOT_MATCH, InputBus, mInputBusses.size(), 1));
            } else if (mInputBusses.get(0) instanceof MTEHatchInputBusME) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.stocking_input_bus_not_allowed"));
            }
        }

        if (mInputHatches.size() != 2) {
            errors.add(StructureErrors.hatchCount(ErrorType.NOT_MATCH, InputHatch, mInputHatches.size(), 2));
        }
        for (MTEHatchInput inputHatch : mInputHatches) {
            if (inputHatch instanceof MTEHatchInputME) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.stocking_input_hatch_not_allowed"));
                break;
            }
        }
        checkOneOutputBus(errors);
        checkOneOutputHatch(errors);
    }

    @Override
    public final void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        animationsEnabled = !animationsEnabled;
        if (uss != null && uss.isIgnited()) {
            if (animationsEnabled) {
                renderSync.createRenderBlock(uss.getTier());
            } else {
                renderSync.destroyRenderBlock();
            }
        }
        GTUtility.sendChatTrans(aPlayer, "GT5U.machines.animations." + (animationsEnabled ? "enabled" : "disabled"));
    }

    /**
     * Right-click handling has three cases: a registered debug item effect, USS Controller insertion into the empty
     * controller slot when the item is in hand, and the machine UI.
     */
    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        // A registered debug item effect is applied to the machine, and the UI remains closed. The star state is
        // server-authoritative.
        VoidcraftDebugEffectRegistry.Effect debugEffect = VoidcraftDebugEffectRegistry.effectFor(aPlayer.getHeldItem());
        if (debugEffect != null) {
            if (aBaseMetaTileEntity.isServerSide()) {
                debugEffect.apply(this, aPlayer);
            }
            return true;
        }
        if (getControllerSlot() == null && !isStarIgnited()) {
            ItemStack heldItem = aPlayer.getHeldItem();
            if (heldItem != null && heldItem.getItem() == ItemUSSController.INSTANCE) {
                mInventory[getControllerSlotIndex()] = heldItem.copy();
                mInventory[getControllerSlotIndex()].stackSize = 1;
                aPlayer.setCurrentItemOrArmor(0, ItemUtils.depleteStack(heldItem, 1));
                return true;
            }
        }
        return super.onRightclick(aBaseMetaTileEntity, aPlayer);
    }

    @Override
    public boolean isSlotLocked(int slot) {
        return slot == getControllerSlotIndex() && isStarIgnited() && !controllerLockSuspended;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (isSlotLocked(index)) {
            return;
        }
        super.setInventorySlotContents(index, stack);
    }

    @Override
    public ItemStack decrStackSize(int index, int amount) {
        if (isSlotLocked(index)) {
            return null;
        }
        return super.decrStackSize(index, amount);
    }

    @Override
    public CheckRecipeResult checkProcessing_EM() {
        // The star lifecycle runs in onPostTick, and NO_RECIPE is the normal idle result.
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    // Star state machine logic is in this region.

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (!aBaseMetaTileEntity.isServerSide()) return;
        renderSync.cleanupLegacyShipRender();
        if (!mMachine) return;
        if (aTick % 20 == 0) {
            modules.drainExpiryYield();
        }
        if (uss == null) {
            uss = VoidcraftUSS.cold();
        }
        if (uss.isIgnited()) {
            if (aTick % 20 == 0) {
                aBaseMetaTileEntity.markDirty();
            }
            // A system resumed after a pause brings the star back when the render block was hidden by stopMachine.
            if (animationsEnabled && !renderSync.hasRenderBlock()) {
                renderSync.createRenderBlock(uss.getTier());
            }
            // The virtual orbit clock is the orbit time base for server and client. It advances by one per tick
            // normally and proportionally more during a stellar-acceleration second, with the first and last second
            // ramping the rate up or down through a fractional per-tick advance accumulated into the whole-tick clock.
            orbitFractionalAccumulator += USSStellarEvolution.orbitAdvanceSmoothed(
                USSStellarEvolution.orbitAdvancePerTick(lastAccelerationSecondMB),
                accelPhase,
                accelerationTicks / (double) USSConstants.ACCELERATION_INTERVAL_TICKS);
            long orbitAdvance = (long) orbitFractionalAccumulator;
            orbitFractionalAccumulator -= orbitAdvance;
            uss = uss.withVirtualTime(uss.getVirtualTime() + orbitAdvance);
            tickStellarAcceleration();
            // The star burns at one machine tick of lifespan per tick, with placeholder power draw for Phase 6.
            long remaining = uss.getLifespanRemaining() - 1;
            if (remaining <= 0) {
                starExpires();
            } else {
                uss = uss.withLifespan(remaining);
                infrastructure.tickStarInfrastructure();
                infrastructure.tickInjector();
                fleet.tickShips();
                // The orbit clock is extrapolated by the client at the normal rate from the last sync and is re-synced
                // every tick while the clock runs faster than the world during an active stellar-acceleration second.
                if (lastAccelerationSecondMB > 0L) {
                    renderSync.syncOrbitClock();
                }
            }
            renderSync.reapplyStarRenderState();
        } else if (getControllerSlot() != null) {
            // A cold system with a controller in the slot and a valid structure ignites.
            igniteStar();
        }
    }

    /**
     * Stellar acceleration runs every machine tick while the star is ignited. All Tachyon Rich Temporal Fluid is
     * drained from the input hatches at the interval given by {@link USSConstants#ACCELERATION_INTERVAL_TICKS}. A
     * non-empty second shortens the star lifespan by the square root of the drained amount with a minimum of one tick
     * and wipes the entire fleet, including ships and Voidbases through {@link #discardAllShips()}. The star, planets,
     * and infrastructure registrations persist, and the virtual orbit clock runs at the proportional rate during that
     * second.
     */
    private void tickStellarAcceleration() {
        if (++accelerationTicks < USSConstants.ACCELERATION_INTERVAL_TICKS) {
            return;
        }
        accelerationTicks = 0;
        long consumed = drainTachyonFluid();
        lastAccelerationSecondMB = consumed;
        if (consumed <= 0L) {
            accelPhase = USSStellarEvolution.AccelerationPhase.IDLE;
            return;
        }
        int lost = activeShips.size();
        long reduction = USSStellarEvolution.lifespanReductionPerSecond(consumed);
        uss = uss.withLifespan(uss.getLifespanRemaining() - reduction);
        // The orbit-clock phase of the window started by this drain applies from the next tick, with ramp up on the
        // first acceleration second and ramp down on the last second when the star lifespan runs out.
        if (!accelerationActive) {
            accelerationActive = true;
            accelPhase = USSStellarEvolution.AccelerationPhase.RAMP_UP;
        } else if (uss.getLifespanRemaining() <= USSConstants.ACCELERATION_INTERVAL_TICKS + reduction) {
            accelPhase = USSStellarEvolution.AccelerationPhase.RAMP_DOWN;
        } else {
            accelPhase = USSStellarEvolution.AccelerationPhase.FULL;
        }
        fleet.discardAllShips();
        if (lost > 0) {
            try {
                VoidcraftLog.info(
                    LOGGER,
                    "[Voidcraft] USS stellar acceleration: {} mB tachyon fluid consumed, lifespan -{} ticks, {} ship(s) wiped",
                    consumed,
                    reduction,
                    lost);
            } catch (Throwable ignored) {}
        }
    }

    /**
     * All Tachyon Rich Temporal Fluid is drained from the input hatches as the acceleration feed, using the same
     * input-hatch drain pattern as the Gateway launch fuel.
     *
     * @return the drained mB
     */
    private long drainTachyonFluid() {
        Fluid tachyon = Materials.Time.getMolten(1)
            .getFluid();
        long consumed = 0L;
        for (MTEHatchInput hatch : GTUtility.validMTEList(mInputHatches)) {
            FluidStack held = hatch.getFluid();
            if (held == null || held.getFluid() != tachyon) {
                continue;
            }
            FluidStack drained = hatch.drain(held.amount, true);
            if (drained != null) {
                consumed += drained.amount;
            }
        }
        return consumed;
    }

    /**
     * The star is ignited with the star class provided by the controller item in the controller slot. The item is used
     * for the star type, the structure tier is used for the star rendering size, and the star type is used for the
     * planet system a Miner can work. When an unrecognized item is in the slot, the star remains cold and the item
     * remains in the slot.
     */
    private void igniteStar() {
        USSStarType starType = ItemUSSController.starTypeOf(getControllerSlot());
        if (starType == null) {
            return; // the star remains COLD and the item remains in the slot for an unrecognized item
        }
        int tier = USSConstants.clampTier(spacetimeCompressionFieldMetadata);
        uss = VoidcraftUSS.ignite(tier, starType, System.currentTimeMillis());
        // The virtual orbit clock starts at the current world tick so the planet phases stay continuous with the legacy
        // world-time clock. Acceleration only adds extra ticks on top, and the client extrapolation using the synced
        // clock plus world ticks since the sync stays exact.
        IGregTechTileEntity igniteBase = getBaseMetaTileEntity();
        if (igniteBase != null && igniteBase.getWorld() != null) {
            uss = uss.withVirtualTime(
                igniteBase.getWorld()
                    .getTotalWorldTime());
        }
        resetAccelerationCycle();
        if (animationsEnabled) {
            renderSync.createRenderBlock(tier);
        }
    }

    /**
     * The star lifespan has expired. The expiry pipeline uses the system primary fraction, size factor, and built
     * infrastructure around the targets to decide the outcome. The star can evolve to a new class and auto-ignite on
     * the same upgraded controller, or the system can terminate with the controller consumed and the star cold. The
     * Spacetime yield is paid out with the Universium conversion on the scanned ripples. The fleet and system internal
     * state are cleared on both outcome paths, including the injector buffer, star size, Dyson count, and scanned
     * ripples.
     */
    void starExpires() {
        USSStarType expiring = uss.getStarType();
        // Capabilities are read from fully complete built shells rather than base blueprint contents. The expiry
        // conversion counts active scanned ripples with a finished Stabilizer shell and the Lens when the star Lens
        // shell is complete.
        double renderSize = renderSync.starShellRenderSize();
        USSInfrastructure infra = uss.getInfrastructure();
        int ripples = USSStellarEvolution.activeScannedRipples(getRippleField(), uss.getScannedRipples());
        int stabilizedRipples = USSInfraBuild
            .builtOnActiveRipples(getRippleField(), uss.getScannedRipples(), infra, USSInfraBuild.STABILIZER);
        boolean lensPresent = USSInfraBuild.isBuilt(
            infra,
            USSInfraBuild.LENS,
            USSInfraBuild.TARGET_STAR,
            -1,
            USSInfraBuild.starCapacity(USSInfraBuild.LENS, renderSize));

        long yield = USSConstants.spacetimeYieldForType(expiring);
        long litres = USSStellarEvolution.universiumLiters(yield, stabilizedRipples, ripples);
        long consumed = USSStellarEvolution.spacetimeConsumedMB(yield, stabilizedRipples, ripples);
        long universiumMB = USSStellarEvolution
            .universiumOutputMB(litres, USSStellarEvolution.matrixMultiplier(shipActions.stabilizeWeightSum()));
        Optional<USSStarType> outcome = USSStellarEvolution
            .resolve(expiring, uss.primaryFraction(), uss.sizeFactor(), lensPresent, new Random());

        int lost = activeShips.size();
        fleet.discardAllShips();

        long virtualTime = uss.getVirtualTime();
        if (outcome.isPresent()) {
            uss = VoidcraftUSS.ignite(spacetimeCompressionFieldMetadata, outcome.get(), System.currentTimeMillis())
                .withVirtualTime(virtualTime);
            upgradeController(outcome.get());
            resetAccelerationCycle();
            if (animationsEnabled) {
                renderSync.createRenderBlock(USSConstants.clampTier(spacetimeCompressionFieldMetadata));
            }
        } else {
            uss = uss.toCold();
            resetAccelerationCycle();
            renderSync.destroyRenderBlock();
            if (mInventory[getControllerSlotIndex()] != null) {
                mInventory[getControllerSlotIndex()] = null;
            }
            updateSlots();
        }

        // The yield exceeds an output hatch capacity, so the yield remains on the machine and is transferred to the
        // docked Storage Bays through drainExpiryYield.
        long spacetimeOut = yield - consumed;
        expiryYield.add(USSYieldBuffer.molten(Materials.SpaceTime.mName), spacetimeOut);
        expiryYield.add(USSYieldBuffer.molten(Materials.Universium.mName), universiumMB);
        modules.drainExpiryYield();

        try {
            VoidcraftLog.info(
                LOGGER,
                "[Voidcraft] USS star expiry: {} -> {} ({} ship(s) wiped, {} mB spacetime + {} mB universium yielded)",
                expiring,
                outcome.map(USSStarType::name)
                    .orElse("terminal"),
                lost,
                Math.max(0L, spacetimeOut),
                universiumMB);
        } catch (Throwable ignored) {}
    }

    /**
     * The controller in the controller slot is upgraded to the given star class so evolutions continue on the same
     * item,
     * and only terminal death consumes the item.
     */
    private void upgradeController(USSStarType to) {
        ItemStack stack = mInventory[getControllerSlotIndex()];
        if (stack != null && stack.getItem() == ItemUSSController.INSTANCE) {
            stack.setItemDamage(to.ordinal());
        }
        updateSlots();
    }

    /**
     * The count of the given station infrastructure component contributed by standing bases is the system capability.
     * The in-world component structures are dormant, and the base blueprint is the record.
     */
    private long infrastructureCount(VoidcraftComponent component) {
        long count = 0L;
        for (VoidcraftActiveShip ship : activeShips) {
            if (ship == null || !ship.isBase()) {
                continue;
            }
            VoidcraftBlueprint blueprint = VoidcraftNbt.readBase(ship.getPayload());
            if (blueprint != null) {
                count += blueprint.count(component);
            }
        }
        return count;
    }

    /**
     * The machine stops, most often because a structure check failed through a broken hatch or partial chunk load at
     * the shell edge. The system is paused rather than wiped: the star, fleet, bases, scans, reserves, and
     * infrastructure remain unchanged. Tick processing occurs only while {@code mMachine} is true through
     * {@link #onPostTick}, and gateway launches into the system are disabled through {@link #canAcceptLaunch}. Only the
     * star render block is hidden and is re-created when the structure forms again. Wipes are reserved for star expiry
     * and controller teardown through {@link #onBlockDestroyed}.
     */
    @Override
    public void stopMachine(@Nonnull ShutDownReason reason) {
        super.stopMachine(reason);
        resetAccelerationCycle();
        renderSync.destroyRenderBlock();
    }

    @Override
    public void onBlockDestroyed() {
        controllerLockSuspended = true;
        try {
            super.onBlockDestroyed();
        } finally {
            controllerLockSuspended = false;
        }
        fleet.discardAllShips();
        resetAccelerationCycle();
        renderSync.destroyRenderBlock();
    }

    /**
     * The per-second stellar-acceleration bookkeeping has fresh values on new star life, star death, machine stop, and
     * teardown.
     */
    private void resetAccelerationCycle() {
        accelerationTicks = 0L;
        lastAccelerationSecondMB = 0L;
        accelPhase = USSStellarEvolution.AccelerationPhase.IDLE;
        accelerationActive = false;
        orbitFractionalAccumulator = 0.0;
    }

    // Mining mission logic is in this region.

    /**
     * The gateway radius scan uses the ignition state.
     *
     * @return true when the star is currently ignited
     */
    public boolean isStarIgnited() {
        return uss != null && uss.isIgnited();
    }

    /** @return true when at least one ship is currently in flight */
    public boolean hasActiveShip() {
        return !activeShips.isEmpty();
    }

    /**
     * The USS can accept another launch when a ship slot is free, with up to {@code USSConstants.MAX_SHIPS_PER_USS}
     * ships flying simultaneously. The gateway radius scan skips full systems, so a rejected launch after cargo was
     * pulled from the inputs can happen only on a capacity race rather than the normal busy path.
     *
     * @return true when another launch can be accepted
     */
    public boolean hasFreeShipSlot() {
        return activeShips.size() < USSConstants.MAX_SHIPS_PER_USS;
    }

    /**
     * A gateway may launch into this system right now when the structure is formed, the star is ignited, and a ship
     * slot is free.
     *
     * @return true when a gateway may launch into this system
     */
    public boolean canAcceptLaunch() {
        return mMachine && isStarIgnited() && hasFreeShipSlot();
    }

    /** Returns the number of fleet entities, including anchored Voidbases. */
    public int getActiveShipCount() {
        return activeShips.size();
    }

    /** @return the launch-ordered in-flight ships as a read-only list */
    public List<VoidcraftActiveShip> getActiveShips() {
        return Collections.unmodifiableList(activeShips);
    }

    /** @return the Voidbase construction sites as a read-only list */
    public List<USSBaseSite> getBaseSites() {
        return Collections.unmodifiableList(baseSites);
    }

    /** @return the construction site at the given anchor, or null when the anchor is empty */
    public USSBaseSite getBaseSite(USSBaseAnchor anchor) {
        return fleet.getBaseSite(anchor);
    }

    /**
     * The construction site at the anchor is created or reused from the mission blueprint parts needs, with one site
     * per anchor. The site contains the full requirement. The CONSTRUCT leg writes parts from the constructor inventory
     * to the site.
     *
     * @return the site, either freshly created or the existing one
     */
    public USSBaseSite createOrGetBaseSite(USSBaseAnchor anchor, VoidcraftBlueprint blueprint, String name) {
        return fleet.createOrGetBaseSite(anchor, blueprint, name);
    }

    /** A completed site is removed after the base spawns at the anchor. */
    public void completeBaseSite(USSBaseAnchor anchor) {
        fleet.completeBaseSite(anchor);
    }

    /** Returns the base at the given anchor, or null when the fleet lookup returns null. */
    public VoidcraftActiveShip getBase(USSBaseAnchor anchor) {
        return fleet.getBase(anchor);
    }

    /**
     * A completed Voidbase joins the fleet at the anchor of the base as the unified entity with anchor set and speed 0.
     * The entity enters {@link #activeShips}, counts toward the fleet cap, and has a pilot running the station program
     * from the digitized controller program. The construction site is removed. The operation is a no-op when a base
     * already stands at the anchor or the fleet is full.
     *
     * @param entity the base entity created through {@link VoidcraftActiveShip#spawnBase}
     */
    public void spawnBase(VoidcraftActiveShip entity) {
        fleet.spawnBase(entity);
    }

    /**
     * The system planets are a deterministic pure function of the star type and ignition timestamp. The same list is
     * used by the Miner for cargo, the render tile entity for the explicit planet system, and the infodata displays.
     * The list is empty while the star is COLD.
     *
     * @see USSPlanets#generate(USSStarType, long)
     */
    public List<USSPlanets.USSPlanet> getPlanets() {
        if (uss == null || !uss.isIgnited()) {
            return Collections.emptyList();
        }
        // The planets are a pure function of star type and ignition time, generated once per system rather than on
        // every call.
        if (cachedPlanets == null || cachedSystemType != uss.getStarType()
            || cachedPlanetsIgnitedAt != uss.getIgnitedAt()) {
            cachedPlanets = Collections
                .unmodifiableList(new ArrayList<>(USSPlanets.generate(uss.getStarType(), uss.getIgnitedAt())));
            cachedSystemType = uss.getStarType();
            cachedPlanetsIgnitedAt = uss.getIgnitedAt();
        }
        return cachedPlanets;
    }

    /** The system planets and ripple field are cached per star type and ignition time. */
    private List<USSPlanets.USSPlanet> cachedPlanets;
    private USSStarType cachedSystemType;
    private long cachedPlanetsIgnitedAt;
    private USSRippleField cachedRipples;
    private USSStarType cachedRipplesType;
    private long cachedRipplesIgnitedAt;

    /**
     * The system spacetime-ripple field is a deterministic pure function of the star type and ignition timestamp. The
     * same point grid is scanned by Explorers and rendered by the client through three shells. The scan state,
     * including which points are revealed, lives on the {@link VoidcraftUSS} model through {@link #uss}. The field is
     * null while the star is COLD.
     *
     * @see USSRipples#generate(USSStarType, long)
     */
    public USSRippleField getRippleField() {
        if (uss == null || !uss.isIgnited()) {
            return null;
        }
        if (cachedRipples == null || cachedRipplesType != uss.getStarType()
            || cachedRipplesIgnitedAt != uss.getIgnitedAt()) {
            cachedRipples = USSRipples.generate(uss.getStarType(), uss.getIgnitedAt());
            cachedRipplesType = uss.getStarType();
            cachedRipplesIgnitedAt = uss.getIgnitedAt();
        }
        return cachedRipples;
    }

    /**
     * A mission is launched with the given ship payload after the {@code MTEVoidcraftGateway} validates the ship.
     *
     * <p>
     * In the Phase C programming framework, the ship receives a pilot instead of a mission target at launch. The pilot
     * runs the ship program, which is the controller instruction list specified in the payload {@code vc_program} tag.
     * The ship starts in a stationary state at the launch origin, the gateway in fleet-anchor coordinates, and movement
     * follows the ship program. A ship with an empty program remains stationary while the program UI is implemented in
     * the next pass.
     *
     * @param payload    the ship payload item tag compound with blueprint, denormalized stats, vc_* keys at the top
     *                   level, and the optional vc_program, as written by the Assembler and read back by
     *                   {@code VoidcraftNbt}
     * @param gatewayPos the gateway world position used as the OUTBOUND and RETURNING endpoint and the surviving ship
     *                   re-emission target. The position is associated with the ship so each mission routes back to the
     *                   launcher for that mission
     * @param bayPos     the storage-bay world position used as the cargo delivery target. The position is associated
     *                   with the ship
     * @return true when the ship is in flight, or false when the USS rejects the launch because the star is cold, the
     *         fleet is full, or the payload is invalid
     */
    public boolean launchShip(NBTTagCompound payload, int[] gatewayPos, int[] bayPos) {
        boolean launched = fleet.launchShip(payload, gatewayPos, bayPos);
        if (launched) {
            IGregTechTileEntity base = getBaseMetaTileEntity();
            if (base != null) {
                base.markDirty();
            }
        }
        return launched;
    }

    /**
     * A ship is launched through a gateway with a transit boost, so a ship with room to spare in the gateway opening
     * enters and leaves the system faster through {@code GatewayLayout.transitBoost}.
     *
     * @param transitBoost the speed multiplier of the legs entering and leaving the system, at least 1
     */
    public boolean launchShip(NBTTagCompound payload, int[] gatewayPos, int[] bayPos, int transitBoost) {
        boolean launched = fleet.launchShip(payload, gatewayPos, bayPos, transitBoost);
        if (launched) {
            IGregTechTileEntity base = getBaseMetaTileEntity();
            if (base != null) {
                base.markDirty();
            }
        }
        return launched;
    }

    // region USSPilotWorld uses the Phase C programming framework game seam against which the pilots run.

    /**
     * A ship WORK leg just completed, and the pilot calls this method exactly once per work leg so the side effect
     * fires here. The yield is keyed by the leg work kind, which is owned by the work command that started the leg:
     * <ul>
     * <li>MINE delivers the current target planet registered ores with reserve depletion, clamped by the ship cargo
     * capacity. A non-planet target at the star or a ripple logs the reason without delivering cargo.</li>
     * <li>SCAN reveals the current ripple point, and the yield is the reveal itself. A non-ripple target logs the
     * reason.</li>
     * <li>SIPHON produces star fluids when the target is the star, with each fluid capped by the remaining fluid
     * reserve and reserve depletion. Any other target logs the reason.</li>
     * </ul>
     * A Voidbase construction mission uses parts drawn from the ship cargo in flight by the CONSTRUCT leg.
     */
    @Override
    public void onWorkComplete(VoidcraftActiveShip ship, int workKind, String targetKind, int targetIndex) {
        fleet.onWorkComplete(ship, workKind, targetKind, targetIndex);
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base != null) {
            base.markDirty();
        }
    }

    /**
     * The work yield filled cargo capacity is assigned to the ship, and the deliverable cargo is derived from the
     * capacity. The capacity is the source of truth because mining fills internal cargo capacity and mining stops when
     * the capacity is full.
     */
    void loadHold(VoidcraftActiveShip ship, CargoHold hold) {
        if (hold == null) {
            return;
        }
        ship.setHold(hold);
        ship.setCargo(USSShipCargo.cargoFromHold(hold));
    }

    @Override
    public String readVar(int slot) {
        return fleet.readVar(slot);
    }

    @Override
    public void writeVar(int slot, String value) {
        fleet.writeVar(slot, value);
    }

    @Override
    public int unscannedRipples() {
        return fleet.unscannedRipples();
    }

    @Override
    public USSTargetResult resolveTarget(String target, int index, VoidcraftActiveShip ship) {
        return fleet.resolveTarget(target, index, ship);
    }

    @Override
    public long legTicks(int workKind, VoidcraftActiveShip ship, double distance) {
        return fleet.legTicks(workKind, ship, distance);
    }

    @Override
    public void log(VoidcraftActiveShip ship, String message) {
        fleet.log(ship, message);
    }

    /**
     * @return the current star satellite capacity, or 0 when the star is not ignited
     */
    public long starSatelliteCapacity() {
        return infrastructure.starSatelliteCapacity();
    }

    /**
     * @return the current star satellite count, or 0 when the swarm is empty
     */
    public long starSatelliteCount() {
        return infrastructure.starSatelliteCount();
    }

    /**
     * Dyson Swarm satellites are added to this star by the debug path without resource cost, clamped by the remaining
     * capacity.
     *
     * @param amount the satellites to add
     * @return the satellites actually added, or 0 when the star is not ignited, the swarm is saturated, or the amount
     *         is non-positive
     */
    public long debugAddDysonSatellites(long amount) {
        return debugTools.debugAddDysonSatellites(amount);
    }

    /**
     * The debug path adds units to the star non-Dyson infrastructure shell, either the Stellar Injector or Stellar
     * Gravitational Lens, without resource cost and clamped by the remaining capacity.
     *
     * @param type   the shell type, which is a star-scale type
     * @param amount the units to add
     * @return the units actually added, or 0 when the star is not ignited, the shell is saturated, or the amount is
     *         non-positive
     */
    public long debugAddStarShellUnits(int type, long amount) {
        return debugTools.debugAddStarShellUnits(type, amount);
    }

    /**
     * The debug path performs one Stellar Injector size step without tick pacing or resource cost, and the injector
     * buffer is skipped. The star shell must be fully built and the star must be below the size cap of the star.
     *
     * @return the star new size, or 0.0 when the size is unchanged
     */
    public double debugStepInjector() {
        return debugTools.debugStepInjector();
    }

    /**
     * @return the star current size, or 0.0 when not ignited
     */
    public double starSize() {
        return infrastructure.starSize();
    }

    /**
     * @return the star size cap, or 0.0 when not ignited
     */
    public double starSizeCap() {
        return infrastructure.starSizeCap();
    }

    /**
     * @return the remaining fraction from 0 to 1 of the star primary material reserve, or 1.0 when not ignited
     */
    public double starPrimaryFraction() {
        return infrastructure.starPrimaryFraction();
    }

    /**
     * A fraction of the star PRIMARY material reserve is depleted by the debug path, using the stellar evolution
     * {@code primaryFraction} read without resource cost. Each primary material loses the fraction of the ignition-time
     * amount, clamped at 0. A star that was never siphoned starts from the full reserve.
     *
     * @param fraction the depletion fraction, with negative values clamped to 0
     * @return the units depleted across all materials, or 0 when the star is not ignited or the reserve is empty
     */
    public long debugDepleteStarPrimary(double fraction) {
        return debugTools.debugDepleteStarPrimary(fraction);
    }

    /**
     * The first ripple whose Continuum Stabilizer shell is incomplete is revealed by the debug path, and units are
     * added there without resource cost. A saturated target moves the effect to the next ripple.
     *
     * @param amount the units to add, clamped by the shell remaining capacity
     * @return the units actually added, or 0 when the star is not ignited, every ripple shell is saturated, or the
     *         amount is non-positive
     */
    public long debugAddStabilizerToNextRipple(long amount) {
        return debugTools.debugAddStabilizerToNextRipple(amount);
    }

    /**
     * @return the index of the first ripple whose Continuum Stabilizer shell is incomplete, or -1 when the star is not
     *         ignited or every ripple shell is full
     */
    public int debugStabilizerTargetRipple() {
        return debugTools.debugStabilizerTargetRipple();
    }

    /**
     * @param type  the shell type
     * @param kind  the target kind, either the star or a ripple point by index
     * @param index the ripple point index, which is ignored for the star
     * @return the built unit count of that shell, or 0 when the star is not ignited or the shell is empty
     */
    public long infraShellCount(int type, int kind, int index) {
        return infrastructure.infraShellCount(type, kind, index);
    }

    /**
     * @param type  the shell type
     * @param kind  the target kind, either the star or a ripple point by index
     * @param index the ripple point index, which is ignored for the star
     * @return the build capacity of that shell, or 0 when the star is not ignited or the type does not build there
     */
    public long infraShellCapacity(int type, int kind, int index) {
        return infrastructure.infraShellCapacity(type, kind, index);
    }

    /**
     * @return the ripple points of the field, or 0 when the star is not ignited or the field is absent
     */
    public int ripplePointCount() {
        return infrastructure.ripplePointCount();
    }

    /**
     * @return how many field ripple points are revealed, or 0 when the star is not ignited or the field is absent
     */
    public int rippleRevealedCount() {
        return infrastructure.rippleRevealedCount();
    }

    /**
     * Random ripple points are revealed by the debug path, up to {@code count} unrevealed ripples picked at random
     * without resource cost. A point is revealed exactly once, and an already-revealed point is not picked again.
     *
     * @param count the maximum number of ripple points to reveal
     * @return the ripple points actually revealed, or 0 when the star is not ignited or every ripple point is already
     *         revealed
     */
    public int debugScanRandomRipples(int count) {
        return debugTools.debugScanRandomRipples(count);
    }

    /**
     * The star size is set to the injector cap by the debug path without resource cost, and the injector shell and
     * buffer requirements are skipped.
     *
     * @return the star new size, or 0.0 when the star is not ignited or already at the cap
     */
    public double debugSetStarSizeToCap() {
        return debugTools.debugSetStarSizeToCap();
    }

    /**
     * The star remaining lifespan is set by the debug path without resource cost.
     *
     * @param ticks the new remaining lifespan in machine ticks
     * @return the new remaining lifespan, or 0 when the star is not ignited or the ticks are non-positive
     */
    public long debugSetLifespanTicks(long ticks) {
        return debugTools.debugSetLifespanTicks(ticks);
    }

    /**
     * The debug path forces star expiry immediately. The expiry pipeline runs on the spot, with evolution auto-igniting
     * the new star on the upgraded controller or the system terminating and consuming the controller.
     *
     * @return true when the expiry pipeline ran, or false when the star is not ignited
     */
    public boolean debugForceExpiry() {
        return debugTools.debugForceExpiry();
    }

    // endregion

    @Override
    public boolean constructStart(VoidcraftActiveShip ship, String targetKind, int targetIndex) {
        return shipActions.constructStart(ship, targetKind, targetIndex);
    }

    @Override
    public boolean constructTick(VoidcraftActiveShip ship, String targetKind, int targetIndex) {
        return shipActions.constructTick(ship, targetKind, targetIndex);
    }

    // region ship-to-ship cargo transfer uses the SEND and TAKE USSPilotWorld seams.

    @Override
    public boolean cargoTransferStart(VoidcraftActiveShip ship, int commandId, String target, long amount,
        String filter) {
        return shipActions.cargoTransferStart(ship, commandId, target, amount, filter);
    }

    @Override
    public boolean cargoTransferTick(VoidcraftActiveShip ship, int commandId) {
        return shipActions.cargoTransferTick(ship, commandId);
    }

    @Override
    public boolean repairStart(VoidcraftActiveShip ship, String target) {
        return shipActions.repairStart(ship, target);
    }

    @Override
    public boolean repairTick(VoidcraftActiveShip ship) {
        return shipActions.repairTick(ship);
    }

    @Override
    public boolean stabilizeStart(VoidcraftActiveShip ship, long ticks) {
        return shipActions.stabilizeStart(ship, ticks);
    }

    @Override
    public boolean stabilizeTick(VoidcraftActiveShip ship) {
        return shipActions.stabilizeTick(ship);
    }

    /** The MTE of the given type at a world position is returned with null safety. */
    <T> T mteAt(World world, int[] pos, Class<T> type) {
        if (world == null || pos == null) {
            return null;
        }
        IMetaTileEntity mte = GTUtility.getMetaTileEntity(world.getTileEntity(pos[0], pos[1], pos[2]));
        if (mte == null) {
            return null;
        }
        return type.isInstance(mte) ? type.cast(mte) : null;
    }

    /**
     * The fleet-hologram anchor uses Phase 4 pass 5 with one anchor per USS rather than one per ship. The anchor is at
     * the EoH render position behind the controller with an additional upward offset so the anchor and star render
     * block occupy separate positions. The whole fleet is stored in this one block tile entity as an entry list, and
     * the ships hover at their per-mission targets client-side through {@link USSFleetOrbit}, so the design uses only
     * the single fleet anchor block.
     */
    int[] shipAnchorPos(IGregTechTileEntity base) {
        ForgeDirection back = getExtendedFacing().getRelativeBackInWorld();
        return new int[] { (int) (base.getXCoord() + 32 * back.offsetX),
            (int) (base.getYCoord() + 32 * back.offsetY) + 2, (int) (base.getZCoord() + 32 * back.offsetZ) };
    }

    static int[] rel(int[] from, int[] to) {
        if (to == null) {
            return new int[] { 0, 0, 0 };
        }
        return new int[] { to[0] - from[0], to[1] - from[1], to[2] - from[2] };
    }

    /**
     * One of this system gateways is registered by a {@code MTEVoidcraftGateway} after its launch-target scan resolves
     * to this USS. Registration is idempotent in position, and re-registering the same block is a no-op. The gateway
     * renders as a permanent part of the system view and is independent of the fleet ship list.
     *
     * @param x the world block x of the gateway
     * @param y the world block y of the gateway
     * @param z the world block z of the gateway
     */
    public void registerGateway(int x, int y, int z) {
        modules.registerGateway(x, y, z);
    }

    /**
     * A Storage Bay docked on the faces of this structure is registered by the bay while docked, with idempotent
     * position handling.
     */
    public void registerBay(int x, int y, int z) {
        modules.registerBay(x, y, z);
    }

    /**
     * @return the first formed Storage Bay still docked here, or null when the registry is empty. The registry is
     *         pruned of bays that are gone or incomplete
     */
    public MTEVoidcraftStorageBay firstDockedBay() {
        return modules.firstDockedBay();
    }

    /** @return every formed Storage Bay docked here, with the registry pruned of bays that are gone */
    public List<MTEVoidcraftStorageBay> dockedBays() {
        return modules.dockedBays();
    }

    /** @return how many modules, including gateways and bays, are docked on this structure */
    public int dockedModuleCount() {
        return modules.dockedModuleCount();
    }

    /**
     * @return the sphere center behind the controller where the star renders, or null without a world position. The
     *         docking modules match the center against the positions of the docking modules
     */
    public int[] hostCenter() {
        return renderSync.starRenderPos();
    }

    // endregion

    // Info data and miscellaneous display logic are in this region.

    @Override
    public void getInfoData(List<IChatComponent> str) {
        super.getInfoData(str);
        str.add(new ChatComponentTranslation("tt.voidcraft_uss.infodata.header"));
        // The star-expiry yield is still waiting for a docked Storage Bay.
        for (Map.Entry<String, Long> waiting : expiryYield.entries()
            .entrySet()) {
            FluidStack fluid = MTEVoidcraftStorageBay.resolveFluid(waiting.getKey(), 1L);
            str.add(
                new ChatComponentTranslation(
                    "tt.voidcraft_uss.infodata.yield_waiting",
                    waiting.getValue() + " mB × " + (fluid != null ? fluid.getLocalizedName() : waiting.getKey())));
        }
        if (!expiryYield.isEmpty() && dockedBays().isEmpty()) {
            str.add(new ChatComponentTranslation("tt.voidcraft_uss.infodata.yield_no_bay"));
        }
        VoidcraftUSS model = uss == null ? VoidcraftUSS.cold() : uss;
        str.add(
            new ChatComponentTranslation(
                "tt.voidcraft_uss.state.label",
                new ChatComponentTranslation(
                    model.getState()
                        .getLangKey())));
        if (model.isIgnited()) {
            str.add(
                new ChatComponentTranslation(
                    "tt.voidcraft_uss.tier.label",
                    new ChatComponentNumber(model.getTier() + 1)));
            str.add(
                new ChatComponentTranslation(
                    "tt.voidcraft_uss.star.label",
                    new ChatComponentTranslation(
                        model.getStarType()
                            .getLangKey())));
            str.add(
                new ChatComponentTranslation(
                    "tt.voidcraft_uss.lifespan.label",
                    new ChatComponentNumber(model.getLifespanRemaining())));
            // The last completed second of stellar acceleration is displayed with the tachyon fluid drained, the
            // lifespan ticks shortened, and the orbit clock rate in ticks per tick while that second runs.
            str.add(new ChatComponentTranslation("tt.voidcraft_uss.acceleration.header"));
            if (lastAccelerationSecondMB > 0L) {
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.acceleration.tachyon",
                        ChatComponentFluidUnit.amount(lastAccelerationSecondMB, EnumChatFormatting.YELLOW)));
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.acceleration.reduction",
                        new ChatComponentText("-").appendSibling(
                            new ChatComponentNumber(
                                USSStellarEvolution.lifespanReductionPerSecond(lastAccelerationSecondMB)))));
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.acceleration.orbit",
                        new ChatComponentText("x").appendSibling(
                            new ChatComponentNumber(
                                USSStellarEvolution.orbitAdvancePerTick(lastAccelerationSecondMB)))));
            } else {
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.acceleration.tachyon",
                        ChatComponentFluidUnit.amount(0, EnumChatFormatting.YELLOW)));
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.acceleration.reduction",
                        new ChatComponentNumber(0)));
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.acceleration.orbit",
                        new ChatComponentText("x").appendSibling(new ChatComponentNumber(1))));
            }
            // The star size progress against the cap, the buffer fill, and the shell build state are displayed for the
            // Stellar Injector. The injector is active once the star shell is fully built.
            str.add(new ChatComponentTranslation("tt.voidcraft_uss.injector.header"));
            str.add(
                new ChatComponentTranslation(
                    "tt.voidcraft_uss.injector.size",
                    String.format(
                        "%.2f / %.2f",
                        model.getStarSize(),
                        USSStellarEvolution
                            .sizeCap(USSPlanets.sampleStarSize(model.getStarType(), model.getIgnitedAt())))));
            CargoHold buffer = model.getInjectorBuffer();
            str.add(
                new ChatComponentTranslation(
                    "tt.voidcraft_uss.injector.buffer",
                    new ChatComponentText("")
                        .appendSibling(new ChatComponentNumber(buffer == null ? 0L : buffer.usedUnits()))
                        .appendText(" / ")
                        .appendSibling(new ChatComponentNumber(buffer == null ? 0L : buffer.getCapacity()))));
            long shellCount = model.getInfrastructure()
                .count(USSInfraBuild.key(USSInfraBuild.INJECTOR, USSInfraBuild.TARGET_STAR, -1));
            long shellCap = infraShellCapacity(USSInfraBuild.INJECTOR, USSInfraBuild.TARGET_STAR, -1);
            str.add(
                new ChatComponentTranslation(
                    "tt.voidcraft_uss.injector.shell",
                    new ChatComponentText("").appendSibling(new ChatComponentNumber(shellCount))
                        .appendText(" / ")
                        .appendSibling(new ChatComponentNumber(shellCap))
                        .appendText(" ")
                        .appendSibling(
                            new ChatComponentTranslation(
                                shellCap > 0L && shellCount >= shellCap ? "tt.voidcraft_uss.injector.active"
                                    : "tt.voidcraft_uss.injector.building"))));
            // The planet loop writes one infodata line per system planet. The line has the registered ores of the
            // planet.
            str.add(new ChatComponentTranslation("tt.voidcraft_uss.planets.header"));
            for (USSPlanets.USSPlanet planet : getPlanets()) {
                StringBuilder oreList = new StringBuilder();
                for (USSPlanetOre ore : planet.definition.getOres()) {
                    if (oreList.length() > 0) {
                        oreList.append(", ");
                    }
                    oreList.append(displayNameForMaterial(ore.getOreType()));
                }
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.planet.line",
                        new ChatComponentText("")
                            .appendSibling(
                                new ChatComponentTranslation("tt.voidcraft_uss.planet." + planet.definition.getId()))
                            .appendText(" — ")
                            .appendText(oreList.toString())));
            }
        }
        str.add(
            new ChatComponentTranslation(
                "tt.voidcraft_uss.controller.label",
                new ChatComponentTranslation(
                    getControllerSlot() != null ? "tt.voidcraft_uss.controller.present"
                        : "tt.voidcraft_uss.controller.absent")));
        // The fleet section writes the ship count and up to three ship lines.
        int shipCount = 0;
        int baseCount = 0;
        for (VoidcraftActiveShip entity : activeShips) {
            if (entity.getAnchor() == null) {
                shipCount++;
            } else {
                baseCount++;
            }
        }
        if (shipCount > 0) {
            str.add(new ChatComponentTranslation("tt.voidcraft_uss.ships.header", new ChatComponentNumber(shipCount)));
            int shown = 0;
            for (VoidcraftActiveShip ship : activeShips) {
                if (ship.getAnchor() != null) {
                    continue; // anchored stations belong to the base section below
                }
                if (shown++ >= 3) {
                    str.add(
                        new ChatComponentTranslation(
                            "tt.voidcraft_uss.ships.more",
                            new ChatComponentNumber(shipCount - 3)));
                    break;
                }
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.ship.line",
                        new ChatComponentText("").appendText(ship.getName() + " — ")
                            .appendSibling(
                                new ChatComponentTranslation(
                                    ship.getState()
                                        .getLangKey()))
                            .appendText(" ")
                            .appendSibling(new ChatComponentNumber(ship.getTicksRemaining()))
                            .appendText("t")));
            }
        }
        // The base section writes construction sites in progress and anchored stations.
        if (!baseSites.isEmpty() || baseCount > 0) {
            str.add(new ChatComponentTranslation("tt.voidcraft_uss.infodata.bases.header"));
            for (USSBaseSite site : baseSites) {
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.infodata.site.line",
                        anchorComponent(site.anchor()),
                        new ChatComponentText(site.name() + " ")
                            .appendSibling(new ChatComponentNumber((int) (site.progressFraction() * 100)))));
            }
            for (VoidcraftActiveShip base : activeShips) {
                if (base.getAnchor() == null) {
                    continue;
                }
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft_uss.infodata.base.line",
                        base.getName(),
                        anchorComponent(base.getAnchor()),
                        new ChatComponentText("").appendSibling(new ChatComponentNumber(base.getIntegrity()))
                            .appendText("/")
                            .appendSibling(new ChatComponentNumber(base.maxIntegrity()))));
            }
        }
    }

    /**
     * The in-game display name of a planet ore material uses the dust stack localized name, with the raw material name
     * as the fallback.
     */
    private static String displayNameForMaterial(Materials material) {
        if (material != null && material != Materials._NULL) {
            ItemStack dust = material.getDust(1);
            if (dust != null) {
                return dust.getDisplayName();
            }
        }
        return material == null ? "?" : material.getName();
    }

    /** {@code anchorComponent()} returns a client-translatable name for a star, planet, or ripple anchor. */
    private static IChatComponent anchorComponent(USSBaseAnchor anchor) {
        if (anchor.isStar()) {
            return new ChatComponentTranslation("tt.voidcraft_uss.anchor.star");
        }
        String key = anchor.isPlanet() ? "tt.voidcraft_uss.anchor.planet" : "tt.voidcraft_uss.anchor.ripple";
        return new ChatComponentTranslation(key).appendText(" ")
            .appendSibling(new ChatComponentNumber(anchor.index()));
    }

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.spacetime_manipulator"))
            .addMarkdown(new ResourceLocation("gregtech", "unstable-solar-system"))
            .beginStructureBlock(65, 65, 65, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_17th_layer"))
            .addCasing("2144", new ItemStack(TTCasingsContainer.sBlockCasingsBA0, 1, 11).getDisplayName(), false)
            .addCasing("2325", new ItemStack(TTCasingsContainer.sBlockCasingsBA0, 1, 10).getDisplayName(), false)
            .addCasing("432", TTCasingsContainer.TimeAccelerationFieldGenerator.getLocalizedName(), true)
            .addCasing("258", TTCasingsContainer.SpacetimeCompressionFieldGenerators.getLocalizedName(), true)
            .addCasing("96", TTCasingsContainer.StabilisationFieldGenerators.getLocalizedName(), true)
            .addCasing("99", Casings.InfiniteSpacetimeEnergyBoundaryCasing.getLocalizedName(), false)
            .addInputBus("1", StatCollector.translateToLocal("GT5U.tooltip.eye-of-harmony.boundary-no-stocking-bus"), 1)
            .addInputHatch("2", StatCollector.translateToLocal("GT5U.tooltip.eye-of-harmony.boundary-no-stocking-hatch"), 1)
            .addOutputBus("1", StatCollector.translateToLocal("GT5U.tooltip.eye-of-harmony.any-boundary-casing"), 1)
            .addOutputHatch("1", StatCollector.translateToLocal("GT5U.tooltip.eye-of-harmony.any-boundary-casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.EOH_STABILISATION)
            .addSubChannel(GTStructureChannels.EOH_DILATION)
            .addSubChannel(GTStructureChannels.EOH_COMPRESSION)
            .toolTipFinisher(EnumChatFormatting.GOLD, 87);
        // spotless:on
        return tt;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister aBlockIconRegister) {
        ScreenOFF = Textures.BlockIcons.custom("iconsets/EM_BHG");
        ScreenON = Textures.BlockIcons.custom("iconsets/EM_BHG_ACTIVE");
        super.registerIcons(aBlockIconRegister);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) {
            return new ITexture[] { Textures.BlockIcons.casingTexturePages[BlockGTCasingsTT.texturePage][12],
                new TTRenderedExtendedFacingTexture(aActive ? ScreenON : ScreenOFF) };
        }
        return new ITexture[] { Textures.BlockIcons.casingTexturePages[BlockGTCasingsTT.texturePage][12] };
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        // The loop sound is the same as the legacy EoH and shares the file.
        return SoundResource.GT_MACHINES_EYE_OF_HARMONY_LOOP;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @Override
    public boolean isSafeVoidButtonEnabled() {
        return false;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 32, 32, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, IItemSource source, EntityPlayerMP actor) {
        if (mMachine) return -1;
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5); // The budget is
                                                                                                  // capped
                                                                                                  // This limit applies
                                                                                                  // per placement.
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 32, 32, 0, realBudget, source, actor, false, true);
    }

    // Region NBT save and load logic.

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        if (uss != null) {
            NBTTagCompound ussTag = new NBTTagCompound();
            uss.writeToNBT(ussTag);
            aNBT.setTag(USS_NBT_TAG, ussTag);
        }
        aNBT.setBoolean(ANIMATIONS_ENABLED_NBT_TAG, animationsEnabled);
        expiryYield.writeToNBT(aNBT);
        if (!activeShips.isEmpty()) {
            NBTTagList ships = new NBTTagList();
            for (int i = 0; i < activeShips.size(); i++) {
                NBTTagCompound shipTag = activeShips.get(i)
                    .writeToNBT();
                // Phase C nests the pilot state, including the executor cursor and in-flight leg bookkeeping, under the
                // ship tag so a ship saved mid-leg or mid-loop resumes exactly once after a reload.
                if (i < pilots.size()) {
                    shipTag.setTag(
                        USSShipPilot.TAG_PILOT,
                        pilots.get(i)
                            .writeToNBT());
                }
                ships.appendTag(shipTag);
            }
            aNBT.setTag(ACTIVE_SHIPS_NBT_TAG, ships);
        }
        // The save writes fleet entities and construction sites when present. A fresh USS does not write either NBT
        // tag.
        if (!baseSites.isEmpty()) {
            NBTTagList sites = new NBTTagList();
            for (USSBaseSite site : baseSites) {
                NBTTagCompound siteTag = new NBTTagCompound();
                site.writeToNBT(siteTag);
                sites.appendTag(siteTag);
            }
            aNBT.setTag(BASE_SITES_NBT_TAG, sites);
        }
        // The in-flight SEND and TAKE transfers are persisted with progress and pacing state here. Pilot cursors are
        // persisted per ship. The pilot resumes the nodes from the cursors. Resumed nodes stay synchronized with
        // in-flight transfers so the transfers continue the remainder.
        if (!cargoTransfers.isEmpty()) {
            NBTTagList transferTags = new NBTTagList();
            for (Map.Entry<String, USSCargoTransferState> entry : cargoTransfers.entrySet()) {
                USSCargoTransferState state = entry.getValue();
                if (state == null || state.leg == null
                    || (!state.starTarget && (state.targetUuid == null || state.targetUuid.isEmpty()))) {
                    continue;
                }
                NBTTagCompound transferTag = new NBTTagCompound();
                transferTag.setString(CARGO_TRANSFER_SRC_UUID_NBT_TAG, entry.getKey());
                transferTag
                    .setString(CARGO_TRANSFER_TGT_UUID_NBT_TAG, state.targetUuid == null ? "" : state.targetUuid);
                transferTag
                    .setString(CARGO_TRANSFER_TGT_NAME_NBT_TAG, state.targetName == null ? "" : state.targetName);
                transferTag.setBoolean(CARGO_TRANSFER_STAR_NBT_TAG, state.starTarget);
                NBTTagCompound legTag = new NBTTagCompound();
                state.leg.writeToNBT(legTag);
                transferTag.setTag(CARGO_TRANSFER_LEG_NBT_TAG, legTag);
                transferTags.appendTag(transferTag);
            }
            if (transferTags.tagCount() > 0) {
                aNBT.setTag(CARGO_TRANSFERS_NBT_TAG, transferTags);
            }
        }
        // The in-flight REPAIR sessions persist pacing and target identity here. Pilot cursors are persisted per ship.
        // The pilot resumes the nodes from the cursors after a reload.
        if (!repairs.isEmpty()) {
            NBTTagList repairTags = new NBTTagList();
            for (Map.Entry<String, USSRepairState> entry : repairs.entrySet()) {
                USSRepairState state = entry.getValue();
                if (state == null || state.targetUuid == null || state.targetUuid.isEmpty()) {
                    continue;
                }
                NBTTagCompound repairTag = new NBTTagCompound();
                repairTag.setString(REPAIR_SRC_UUID_NBT_TAG, entry.getKey());
                repairTag.setString(REPAIR_TGT_UUID_NBT_TAG, state.targetUuid);
                repairTag.setInteger(REPAIR_TICKS_NBT_TAG, state.ticks);
                repairTags.appendTag(repairTag);
            }
            if (repairTags.tagCount() > 0) {
                aNBT.setTag(REPAIRS_NBT_TAG, repairTags);
            }
        }
        // The in-flight STABILIZE windows persist so the executor command resumes the poll after a reload. The expiry
        // weight sum reads the live sessions.
        if (!stabilizes.isEmpty()) {
            NBTTagList stabilizeTags = new NBTTagList();
            for (Map.Entry<String, USSStabilize.Session> entry : stabilizes.entrySet()) {
                USSStabilize.Session state = entry.getValue();
                if (state == null || state.ticks <= 0L) {
                    continue;
                }
                NBTTagCompound stabilizeTag = new NBTTagCompound();
                stabilizeTag.setString(STABILIZE_SRC_UUID_NBT_TAG, entry.getKey());
                stabilizeTag.setLong(STABILIZE_TICKS_NBT_TAG, state.ticks);
                stabilizeTag.setLong(STABILIZE_FIELD_GENERATOR_TICKS_NBT_TAG, state.fieldGeneratorTicks);
                stabilizeTag.setInteger(STABILIZE_WEIGHT_NBT_TAG, state.weight);
                stabilizeTags.appendTag(stabilizeTag);
            }
            if (stabilizeTags.tagCount() > 0) {
                aNBT.setTag(STABILIZES_NBT_TAG, stabilizeTags);
            }
        }
        super.saveNBTData(aNBT);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        if (aNBT.hasKey(USS_NBT_TAG)) {
            VoidcraftUSS loaded = VoidcraftUSS.readFromNBT(aNBT.getCompoundTag(USS_NBT_TAG));
            uss = loaded != null ? loaded : VoidcraftUSS.cold();
        }
        animationsEnabled = !aNBT.hasKey(ANIMATIONS_ENABLED_NBT_TAG) || aNBT.getBoolean(ANIMATIONS_ENABLED_NBT_TAG);
        expiryYield.readFromNBT(aNBT);
        // Phase 4 pass 4 and 5 restore the fleet in slot order. Corrupt entries are skipped and the list is capped at
        // capacity. The fleet render anchor is a pure function of block position and facing. The fleet tile entity
        // persists in the world. The one-time cleanup re-creates the anchor when the anchor is missing.
        activeShips.clear();
        pilots.clear();
        Arrays.fill(lastPushedShipStates, -1);
        Arrays.fill(lastPushedLegIds, -1);
        if (aNBT.hasKey(ACTIVE_SHIPS_NBT_TAG)) {
            NBTTagList ships = aNBT.getTagList(ACTIVE_SHIPS_NBT_TAG, 10);
            for (int i = 0; i < ships.tagCount() && activeShips.size() < USSConstants.MAX_SHIPS_PER_USS; i++) {
                NBTTagCompound shipTag = ships.getCompoundTagAt(i);
                VoidcraftActiveShip ship = VoidcraftActiveShip.readFromNBT(shipTag);
                if (ship != null) {
                    activeShips.add(ship);
                    // Phase C re-attaches the pilot. The program comes from the ship payload, and the cursor and leg
                    // bookkeeping come from the nested vc_pilot tag. A missing tag degrades to a fresh pilot, and a
                    // corrupt tag fails safe to a COMPLETED program with the ship stationary.
                    pilots.add(USSShipPilot.attach(ship, this, shipTag));
                    // The slot render tile entity has the state in a separate NBT. The state is marked pushed without a
                    // re-push.
                    lastPushedShipStates[activeShips.size() - 1] = ship.getState()
                        .getId();
                    lastPushedLegIds[activeShips.size() - 1] = ship.getLegId();
                }
            }
        }
        // Voidbase construction sites are restored when the tag is present, and corrupt entries are skipped without a
        // migration path.
        baseSites.clear();
        if (aNBT.hasKey(BASE_SITES_NBT_TAG)) {
            NBTTagList sites = aNBT.getTagList(BASE_SITES_NBT_TAG, 10);
            for (int i = 0; i < sites.tagCount(); i++) {
                NBTTagCompound siteTag = sites.getCompoundTagAt(i);
                if (siteTag == null) {
                    continue;
                }
                USSBaseSite site = USSBaseSite.readFromNBT(siteTag);
                if (site != null) {
                    baseSites.add(site);
                }
            }
        }
        // The in-flight SEND and TAKE transfers load after the fleet so the orphan check can read the rebuilt ships. A
        // record is dropped when the executing ship or target ship is absent after the reload.
        cargoTransfers.clear();
        if (aNBT.hasKey(CARGO_TRANSFERS_NBT_TAG)) {
            NBTTagList transferTags = aNBT.getTagList(CARGO_TRANSFERS_NBT_TAG, 10);
            for (int i = 0; i < transferTags.tagCount(); i++) {
                NBTTagCompound transferTag = transferTags.getCompoundTagAt(i);
                if (transferTag == null) {
                    continue;
                }
                String sourceUuid = transferTag.getString(CARGO_TRANSFER_SRC_UUID_NBT_TAG);
                String targetUuid = transferTag.getString(CARGO_TRANSFER_TGT_UUID_NBT_TAG);
                boolean starTarget = transferTag.getBoolean(CARGO_TRANSFER_STAR_NBT_TAG);
                if (sourceUuid.isEmpty() || (!starTarget && targetUuid.isEmpty()) || sourceUuid.equals(targetUuid)) {
                    continue; // a self-target is rejected at start, so such a record is corrupt
                }
                if (shipActions.findFleetShip(sourceUuid) == null
                    || (!starTarget && shipActions.findFleetShip(targetUuid) == null)) {
                    continue; // the record is orphaned because a ship is absent after the reload
                }
                USSCargoTransfer leg = transferTag.hasKey(CARGO_TRANSFER_LEG_NBT_TAG, 10)
                    ? USSCargoTransfer.readFromNBT(transferTag.getCompoundTag(CARGO_TRANSFER_LEG_NBT_TAG))
                    : null;
                if (leg == null) {
                    continue;
                }
                USSCargoTransferState state = new USSCargoTransferState();
                state.leg = leg;
                state.targetUuid = targetUuid;
                state.targetName = transferTag.getString(CARGO_TRANSFER_TGT_NAME_NBT_TAG);
                state.starTarget = starTarget;
                cargoTransfers.put(sourceUuid, state);
            }
        }
        // The in-flight REPAIR sessions load after the fleet so the orphan check can read the rebuilt entities. A
        // record is dropped when the executing entity or target entity is absent after the reload. A self-target is
        // valid when source equals target.
        repairs.clear();
        if (aNBT.hasKey(REPAIRS_NBT_TAG)) {
            NBTTagList repairTags = aNBT.getTagList(REPAIRS_NBT_TAG, 10);
            for (int i = 0; i < repairTags.tagCount(); i++) {
                NBTTagCompound repairTag = repairTags.getCompoundTagAt(i);
                if (repairTag == null) {
                    continue;
                }
                String sourceUuid = repairTag.getString(REPAIR_SRC_UUID_NBT_TAG);
                String targetUuid = repairTag.getString(REPAIR_TGT_UUID_NBT_TAG);
                if (sourceUuid.isEmpty() || targetUuid.isEmpty()) {
                    continue;
                }
                if (shipActions.findFleetShip(sourceUuid) == null || shipActions.findFleetShip(targetUuid) == null) {
                    continue; // the record is orphaned because an entity is absent after the reload
                }
                USSRepairState state = new USSRepairState();
                state.targetUuid = targetUuid;
                state.ticks = Math.max(
                    0,
                    Math.min(VoidcraftActiveShip.TICKS_PER_INTEGRITY - 1, repairTag.getInteger(REPAIR_TICKS_NBT_TAG)));
                repairs.put(sourceUuid, state);
            }
        }
        // The in-flight STABILIZE windows load after the fleet so the orphan check can read the rebuilt bases. A record
        // is dropped when the executing base is absent after the reload.
        stabilizes.clear();
        if (aNBT.hasKey(STABILIZES_NBT_TAG)) {
            NBTTagList stabilizeTags = aNBT.getTagList(STABILIZES_NBT_TAG, 10);
            for (int i = 0; i < stabilizeTags.tagCount(); i++) {
                NBTTagCompound stabilizeTag = stabilizeTags.getCompoundTagAt(i);
                if (stabilizeTag == null) {
                    continue;
                }
                String sourceUuid = stabilizeTag.getString(STABILIZE_SRC_UUID_NBT_TAG);
                long ticks = stabilizeTag.getLong(STABILIZE_TICKS_NBT_TAG);
                if (sourceUuid.isEmpty() || ticks <= 0L) {
                    continue;
                }
                if (shipActions.findFleetShip(sourceUuid) == null) {
                    continue; // the record is orphaned because the base is absent after the reload
                }
                USSStabilize.Session state = new USSStabilize.Session();
                state.ticks = ticks;
                state.fieldGeneratorTicks = Math.max(
                    1L,
                    Math.min(
                        USSConstants.STABILIZE_FIELD_GENERATOR_INTERVAL_TICKS,
                        stabilizeTag.getLong(STABILIZE_FIELD_GENERATOR_TICKS_NBT_TAG)));
                state.weight = Math.max(
                    0,
                    Math.min(USSConstants.MATRIX_WEIGHT_UXV, stabilizeTag.getInteger(STABILIZE_WEIGHT_NBT_TAG)));
                stabilizes.put(sourceUuid, state);
            }
        }
        super.loadNBTData(aNBT);
    }

    // endregion
}
