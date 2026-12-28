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
 * Unstable Solar System (EoH rework, Phase 2 vertical slice).
 *
 * <p>
 * A new machine parallel to the legacy Eye of Harmony (the legacy code stays untouched, plan §1.1): the shell is
 * the legacy sphere scaled 2× about its center (pass 12: 65×65×65 — same casings and field generators, same hatch
 * rules, same per-type block counts, anchor at the scaled {@code ~} slot 32,32,0) — but instead of mining planets
 * for star matter it hosts an <em>ignitable star</em>:
 * <ul>
 * <li>COLD until a {@link ItemUSSController} is inserted into the controller slot;</li>
 * <li>IGNITED — the star burns: the render block is placed and the lifespan from {@link USSConstants} is counted
 * down every machine tick. The spacetime compression field tier decides the star's rendering size and the miner
 * ore band, the controller item decides the star class;</li>
 * <li>lifespan reaches zero — the expiry pipeline ({@link #starExpires()}) pays out the Spacetime yield +
 * Universium, evolves the star (auto-ignited on the upgraded controller) or terminates the system (controller
 * consumed, state returns to COLD).</li>
 * </ul>
 *
 * <p>
 * This slice deliberately has <b>no energy consumption</b> (the global energy model lands in Phase 6;
 * {@link USSConstants#starDrawEUt(int)} holds the placeholder table) and no recipes
 * ({@link #checkProcessing_EM()} returns NO_RECIPE — this is a state machine, not a recipe machine). The legacy EoH
 * keeps working unchanged in the same world.
 *
 * @see VoidcraftUSS
 * @see USSConstants
 * @see ItemUSSController
 * @see docs/Voidcraft_Implementation_Plan.md
 *
 *      <p>
 *      <b>Layout.</b> This class owns the machine's state (the star model, the fleet, the sites, the registries) and
 *      its
 *      lifecycle (structure, ignition, burn, expiry and evolution, saving). The behaviour is split into collaborators
 *      that
 *      read and write that state:
 *      <ul>
 *      <li>{@link USSFleet} — launches, the per-tick ship loop, the pilots' game seams, completions and losses, the
 *      Voidbase sites and stations;</li>
 *      <li>{@link USSShipActions} — construction, ship-to-ship cargo transfer, REPAIR and STABILIZE;</li>
 *      <li>{@link USSInfrastructureTicker} — the Dyson Swarm, the Stellar Injector and the infrastructure
 *      builders;</li>
 *      <li>{@link USSRenderSync} — the star render block and the fleet render anchor;</li>
 *      <li>{@link USSModules} — the docked gateways and Storage Bays, and the star-expiry yield;</li>
 *      <li>{@link USSDebugTools} — the creative debug items' hooks;</li>
 *      <li>{@link USSStructureShape} — the structure's shape.</li>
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

    /** Structure piece name (same as the legacy EoH — the shell is identical). */
    protected static final String STRUCTURE_PIECE_MAIN = "main";

    // Region variables (same field names as the legacy EoH — the structure callbacks below set them).
    private static IIconContainer ScreenOFF;
    private static IIconContainer ScreenON;

    int spacetimeCompressionFieldMetadata = -1;
    private int timeAccelerationFieldMetadata = -1;
    private int stabilisationFieldMetadata = -1;

    /** Render-block animation on/off (screwdriver toggle, persisted in NBT). */
    boolean animationsEnabled = true;

    /** Star lifecycle model (persisted in NBT — the state survives chunk/world reloads). */
    VoidcraftUSS uss = VoidcraftUSS.cold();

    /** Allows inventory teardown while the lit star's controller slot is otherwise locked. */
    private boolean controllerLockSuspended;

    /**
     * Voidbase construction sites (one per anchor — a Constructor's CONSTRUCT leg creates or fills them; a
     * completed site spawns the base and is removed). Persists in NBT; discarded on burnout/teardown like the
     * ships.
     */
    final List<USSBaseSite> baseSites = new ArrayList<USSBaseSite>();

    /**
     * The fleet render signature last pushed to the fleet anchor (Phase D): a hash of the fleet count + every
     * entity's integrity + every site progress. The fleet tick resyncs the anchor exactly when it changes
     * (integrity decay/repair, site fill), so the client tint/fill follows the server without per-tick packets.
     */
    long lastFleetRenderSignature = -1L;

    /**
     * The system's GATEWAYS, registered by the {@code MTEVoidcraftGateway} machines that locked onto this USS (each
     * re-registers on its launch-target scan). Keyed by world-block coords, value the same coords. This is the
     * server-side source of the gateway list the fleet anchor renders (a permanent part of the system view, even
     * with an empty fleet). Pruned of destroyed gateways (see {@link #pruneGateways(int[])}). In-memory: a world
     * reload simply re-runs the gateways' launch-target scans and re-registers.
     */
    final Map<String, int[]> gatewayBlocks = new LinkedHashMap<String, int[]>();
    /** The star-expiry yield waiting for a docked Storage Bay (saved with the machine). */
    final USSYieldBuffer expiryYield = new USSYieldBuffer();

    /** The Storage Bays docked on this structure's faces (they register themselves, like the gateways). */
    final Map<String, int[]> bayBlocks = new LinkedHashMap<String, int[]>();

    /**
     * Ticks elapsed since the last stellar-acceleration drain (0..ACCELERATION_INTERVAL_TICKS-1). Server
     * bookkeeping, not persisted — a reload simply resumes the cycle.
     */
    private long accelerationTicks = 0L;

    /**
     * Ticks elapsed since the last Stellar Injector size step (0..INJECTOR_STEP_INTERVAL_TICKS-1). Server
     * bookkeeping, not persisted — a reload simply resumes the cycle.
     */
    long injectorStepTicks = 0L;

    /**
     * The Tachyon Rich Temporal Fluid drained by the last completed second (mB): while it is &gt; 0 the virtual orbit
     * clock advances at the proportional rate for the rest of that second. Reset on star death / machine stop.
     */
    private long lastAccelerationSecondMB = 0L;

    /**
     * The orbit-clock phase of the current acceleration window (the start/end smoothing of the virtual orbit
     * clock — ramp up on the first acceleration second, ramp down on the last). Server bookkeeping, not
     * persisted — a reload simply resumes the cycle.
     */
    private USSStellarEvolution.AccelerationPhase accelPhase = USSStellarEvolution.AccelerationPhase.IDLE;

    /**
     * Whether an acceleration second has completed since ignition (distinguishes the FIRST acceleration second —
     * the ramp-up — from the middle seconds). Server bookkeeping, not persisted.
     */
    private boolean accelerationActive = false;

    /**
     * The sub-tick remainder of the virtual orbit clock's advance: the per-tick advance is fractional while the
     * acceleration's start/end ramps run (the whole part goes into the clock, this part carries over). Server
     * bookkeeping, not persisted.
     */
    private double orbitFractionalAccumulator = 0.0;

    // Region mining mission (Phase 4 pass 5 — up to USSConstants.MAX_SHIPS_PER_USS ships in flight per USS; a large
    // fleet (dozens–hundreds) rendered by ONE fleet anchor block, not one block per ship).

    /**
     * The fleet entities: every in-flight ship AND every anchored Voidbase (a non-null anchor on the entity
     * marks the base). List index = entity SLOT (launch order for ships; bases join the tail). Each entity
     * carries its own cargo and, for a ship, its own return targets (captured at launch), so a mission from any
     * gateway/bay pair is routed back to its own launchers.
     */
    final List<VoidcraftActiveShip> activeShips = new ArrayList<>();

    /**
     * The pilots — one per fleet entity, index-parallel to {@link #activeShips}: each pilot runs its entity's
     * program (the controller's instruction list) against this MTE (the {@link USSPilotWorld} game seam) and
     * decides its legs; the entities themselves are passive leg drivers.
     */
    final List<USSShipPilot> pilots = new ArrayList<>();

    /**
     * In-flight SEND / TAKE transfers (ship-to-ship cargo transfer): one per executing ship, keyed by the
     * executing ship's flight id. Every fleet session map below (and every {@code targetUuid}) holds
     * {@link VoidcraftActiveShip#getFlightId() flight ids}, never the item uuid — copies of one ship item share
     * that, and would otherwise share each other's sessions. Transient bookkeeping — NOT persisted: on a chunk reload a
     * mid-transfer simply
     * disappears (the executing ship's command observes a false tick and reports DONE; the units already moved
     * stay moved).
     */
    final Map<String, USSCargoTransferState> cargoTransfers = new HashMap<String, USSCargoTransferState>();

    /** One in-flight transfer: the paced leg + the target ship's identity (re-resolved by uuid every tick). */
    static final class USSCargoTransferState {

        USSCargoTransfer leg;
        String targetUuid;
        String targetName;

        /** The target is the star's Stellar Injector cargo buffer (the SEND / TAKE star pass — no target ship). */
        boolean starTarget;
    }

    /**
     * In-flight REPAIR sessions, keyed by the EXECUTING entity's uuid: one anchored station repairing itself or
     * a co-located fleet member. Persisted (the executor's command resumes its poll after a reload).
     */
    final Map<String, USSRepairState> repairs = new HashMap<String, USSRepairState>();

    /** One in-flight repair: the pacing countdown + the target entity's identity (re-resolved by uuid every tick). */
    static final class USSRepairState {

        /** Ticks until the next integrity step (20 = one game second). */
        int ticks;
        /** The target entity's uuid (the entity being repaired). */
        String targetUuid;
    }

    /**
     * In-flight STABILIZE windows (the matrix's activation command), keyed by the executing base's uuid: one
     * per base (a base's own program re-arms the window per program loop). Persisted (the executor's command
     * resumes its poll after a reload; the expiry weight read queries the live sessions).
     */
    final Map<String, USSStabilize.Session> stabilizes = new HashMap<String, USSStabilize.Session>();

    /**
     * The state id last pushed to each slot's ship render TE (avoids per-tick description packets). Starts at -1
     * ("nothing pushed yet"); on NBT load it is set to each restored ship's current state — the slot's render TE
     * already holds it (it is a separate world block with its own NBT), so no re-push is needed after a reload.
     */
    final int[] lastPushedShipStates = initLastPushedShipStates();

    private static int[] initLastPushedShipStates() {
        int[] states = new int[USSConstants.MAX_SHIPS_PER_USS];
        Arrays.fill(states, -1);
        return states;
    }

    /**
     * The leg id last pushed to each slot's ship render TE (programming framework, Phase C): the leg ID
     * ({@link VoidcraftActiveShip#getLegId()}) is pushed alongside the state so a leg of the SAME state as the
     * previous one (a program doing MOVE → MOVE) still animates from its own start — the client resets its
     * leg-progress phase when the leg id changes.
     */
    final int[] lastPushedLegIds = initLastPushedLegIds();

    private static int[] initLastPushedLegIds() {
        int[] ids = new int[USSConstants.MAX_SHIPS_PER_USS];
        Arrays.fill(ids, -1);
        return ids;
    }

    /**
     * Fleet anchor dirty flag (Phase 4 pass 5): set when any ship's state changes during a tick — the WHOLE fleet
     * is pushed to its one render block at most once per tick (a full-fleet description packet beats N per-ship
     * packets once the fleet has dozens–hundreds of ships).
     */
    boolean fleetDirty;

    /**
     * Once per MTE lifetime (in-memory; the check is idempotent) — see {@link #cleanupLegacyShipRender()}.
     */
    boolean legacyShipRenderCleaned;

    /**
     * Plain log4j logger at INFO (NOT {@code GTLog.conditionalLogger}, which forces Level.OFF) — mission lifecycle
     * must actually reach the game log.
     */
    static final Logger LOGGER = LogManager.getLogger("Voidcraft USS");

    /**
     * The interval in MTE TICKS between per-ship progress heartbeats (100 ticks = 5 in-game seconds): a line per
     * in-flight ship at most every 100 ticks keeps the game log informative without per-tick spam.
     */
    static final long PROGRESS_LOG_INTERVAL = 100L;

    /**
     * Ticks since the last progress heartbeat — a counter kept by {@link #tickShips()} (advanced once per machine
     * tick while at least one ship is in flight, reset while none is): the heartbeat is the tick on which it
     * reaches {@link #PROGRESS_LOG_INTERVAL}.
     */
    long progressLogTicks = 0L;

    /**
     * Per-base launch countdown (the Dyson Swarm pass): ship UUID -> machine ticks until its next Satellite Rail
     * Launcher launch. Kept by {@link #tickSatelliteLauncher(VoidcraftActiveShip)}; cleared when the star burns
     * out (every mission in flight is lost).
     */
    final java.util.Map<String, Long> satelliteLaunchCountdowns = new java.util.HashMap<>();

    /**
     * Per-base infrastructure-builder countdown (the infrastructure-builder pass): ship UUID + '#' + type ->
     * machine ticks until the base's next structure unit. Kept by
     * {@link #tickInfrastructureBuilder(VoidcraftActiveShip)}; cleared with the fleet.
     */
    final java.util.Map<String, Long> infraBuildCountdowns = new java.util.HashMap<>();

    // endregion

    // NBT tag names (voidcraft "vc_" naming convention).
    private static final String USS_NBT_TAG = "vc_uss";
    private static final String ANIMATIONS_ENABLED_NBT_TAG = "vc_animations_enabled";
    /** Phase 4 pass 4: NBTTagList of in-flight ships (slot order); the render anchors are derived, not stored. */
    private static final String ACTIVE_SHIPS_NBT_TAG = "vc_active_ships";
    /** NBTTagList of Voidbase construction sites (anchor + per-part delivered counts). */
    private static final String BASE_SITES_NBT_TAG = "vc_uss_base_sites";
    /**
     * NBTTagList of the in-flight SEND / TAKE transfers: one entry per transfer carrying the executing ship's
     * uuid, the target ship's uuid + name, and the transfer's own state (see
     * {@link USSCargoTransfer#writeToNBT}).
     */
    private static final String CARGO_TRANSFERS_NBT_TAG = "vc_cargo_transfers";
    private static final String CARGO_TRANSFER_SRC_UUID_NBT_TAG = "vc_tr_src_uuid";
    private static final String CARGO_TRANSFER_TGT_UUID_NBT_TAG = "vc_tr_tgt_uuid";
    private static final String CARGO_TRANSFER_TGT_NAME_NBT_TAG = "vc_tr_tgt_name";
    private static final String CARGO_TRANSFER_LEG_NBT_TAG = "vc_tr_leg";
    private static final String CARGO_TRANSFER_STAR_NBT_TAG = "vc_tr_star";
    /**
     * NBTTagList of the in-flight REPAIR sessions: one entry per session carrying the executing entity's uuid,
     * the target entity's uuid, and the pacing countdown.
     */
    private static final String REPAIRS_NBT_TAG = "vc_uss_repairs";
    private static final String REPAIR_SRC_UUID_NBT_TAG = "vc_rp_src_uuid";
    private static final String REPAIR_TGT_UUID_NBT_TAG = "vc_rp_tgt_uuid";
    private static final String REPAIR_TICKS_NBT_TAG = "vc_rp_ticks";
    /**
     * NBTTagList of the in-flight STABILIZE windows: one entry per window carrying the executing base's uuid,
     * the remaining duration, the Field Generator countdown, and the last consumed Field Generator's tier (the
     * window's weight).
     */
    private static final String STABILIZES_NBT_TAG = "vc_uss_stabilizes";
    private static final String STABILIZE_SRC_UUID_NBT_TAG = "vc_st_src_uuid";
    private static final String STABILIZE_TICKS_NBT_TAG = "vc_st_ticks";
    private static final String STABILIZE_FIELD_GENERATOR_TICKS_NBT_TAG = "vc_st_fieldgen_ticks";
    private static final String STABILIZE_WEIGHT_NBT_TAG = "vc_st_weight";

    // Multiblock structure.

    /**
     * The Voidcraft structure: the legacy sphere scaled 2x about its center (65x65x65) with the gaps closed — every
     * cell between two (or four, or eight) legacy blocks is filled, so lines stay lines, panels stay solid and the
     * whole structure stays one face-connected piece (see {@link USSStructureShape#scale2x}). The {@code ~}
     * controller slot lands at (32,32,0), the anchor.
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

    // Region machine logic.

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
     * Same structural rules as the legacy EoH (copied verbatim): 32,32,0 anchor (pass 12: the legacy 16,16,0 scaled
     * 2× with the 65×65×65 shape), no CRIb, no energy hatches, exactly 1 non-stocking input bus, 2 non-stocking
     * input hatches, 1 output bus, 1 output hatch.
     */
    @Override
    public void checkMachine(IGregTechTileEntity iGregTechTileEntity, ItemStack itemStack,
        List<StructureError> errors) {
        spacetimeCompressionFieldMetadata = -1;
        timeAccelerationFieldMetadata = -1;
        stabilisationFieldMetadata = -1;

        // Check structure of multi.
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 32, 32, 0, errors)) return;

        // Make sure there are no Crafting Input Buffers/Buses/Slaves.
        if (!mDualInputHatches.isEmpty()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.crib_not_allowed"));
        }

        // Make sure there are no energy hatches (the Phase 6 energy model uses the global energy map, not hatches).
        if (!mEnergyHatches.isEmpty() || !mExoticEnergyHatches.isEmpty()) {
            errors.add(StructureErrorRegistry.NO_ENERGY_HATCH_NEEDED);
        }

        // Check there is 1 input bus, and it is not a stocking input bus.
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
     * Right-click handling: a registered debug item applies its effect to the machine; otherwise insert the USS
     * Controller into the empty controller slot (sneak or plain right-click with the item in hand); otherwise the
     * machine UI.
     */
    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        // A registered debug item applies its effect to the machine instead of opening the UI (server side —
        // the star state is server-authoritative).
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
        // Not a recipe machine — the star lifecycle runs in onPostTick. (NO_RECIPE = normal idle.)
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    // Region star state machine.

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
            // A system resumed after a pause (stopMachine hid the render block): bring the star back.
            if (animationsEnabled && !renderSync.hasRenderBlock()) {
                renderSync.createRenderBlock(uss.getTier());
            }
            // The virtual orbit clock (the orbit time base, server and client): +1 per tick normally, proportionally
            // more during a stellar-acceleration second — the acceleration's first/last second ramp the rate up /
            // down (fractional per-tick advance, accumulated into the whole-tick clock).
            orbitFractionalAccumulator += USSStellarEvolution.orbitAdvanceSmoothed(
                USSStellarEvolution.orbitAdvancePerTick(lastAccelerationSecondMB),
                accelPhase,
                accelerationTicks / (double) USSConstants.ACCELERATION_INTERVAL_TICKS);
            long orbitAdvance = (long) orbitFractionalAccumulator;
            orbitFractionalAccumulator -= orbitAdvance;
            uss = uss.withVirtualTime(uss.getVirtualTime() + orbitAdvance);
            tickStellarAcceleration();
            // The star burns: one machine tick of lifespan per tick (no power draw yet — Phase 6).
            long remaining = uss.getLifespanRemaining() - 1;
            if (remaining <= 0) {
                starExpires();
            } else {
                uss = uss.withLifespan(remaining);
                infrastructure.tickStarInfrastructure();
                infrastructure.tickInjector();
                fleet.tickShips();
                // The client extrapolates the orbit clock at the normal rate from the last sync — re-sync every
                // tick while the clock runs faster than the world (an active stellar-acceleration second).
                if (lastAccelerationSecondMB > 0L) {
                    renderSync.syncOrbitClock();
                }
            }
            renderSync.reapplyStarRenderState();
        } else if (getControllerSlot() != null) {
            // COLD + controller in slot + structure valid → ignite.
            igniteStar();
        }
    }

    /**
     * Stellar acceleration (every machine tick while the star is ignited): every
     * {@link USSConstants#ACCELERATION_INTERVAL_TICKS} ticks drain ALL the Tachyon Rich Temporal Fluid out of the
     * input hatches. A non-empty second shortens the star's lifespan by the square root of the drained amount
     * (minimum 1 tick) and wipes the entire fleet — ships AND voidbases ({@link #discardAllShips()}); the star, the
     * planets and the infrastructure registrations persist, and the virtual orbit clock runs at the proportional
     * rate during that second.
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
        // Orbit-clock phase of the window this drain starts (its rate applies from the next tick): ramp up on the
        // first acceleration second, ramp down on the last — the one the star's lifespan runs out within.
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
     * Drain ALL the Tachyon Rich Temporal Fluid out of the input hatches (the acceleration feed — the same
     * input-hatch drain pattern as the Gateway's launch fuel).
     *
     * @return the mB drained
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
     * Ignite the star with the star class carried by the controller item in the controller slot (Phase 4 pass 1 —
     * the ITEM decides the star type; the structure's tier sets the star's rendering size, and the star type
     * decides the planet system a Miner can work). An unrecognized item in the slot leaves the star cold and keeps
     * the item.
     */
    private void igniteStar() {
        USSStarType starType = ItemUSSController.starTypeOf(getControllerSlot());
        if (starType == null) {
            return; // not a controller — the star stays COLD, the slot keeps whatever is in it
        }
        int tier = USSConstants.clampTier(spacetimeCompressionFieldMetadata);
        uss = VoidcraftUSS.ignite(tier, starType, System.currentTimeMillis());
        // The virtual orbit clock starts at the current world tick: the planet phases stay continuous with the
        // old world-time clock (acceleration only ever ADDS extra ticks on top), and the client's extrapolation
        // (synced clock + world ticks since the sync) stays exact.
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
     * The star's lifespan has expired — the expiry pipeline: the system's primary fraction, size factor and the
     * infrastructure BUILT around the targets decide the OUTCOME (the star evolves to a new class and auto-ignites
     * on the same controller, upgraded — or the system terminates: controller consumed, star cold); the Spacetime
     * yield is paid out with the Universium conversion on the scanned ripples. Both paths wipe the fleet and the
     * system's internal state (the model swap — the injector buffer, the star size, the Dyson count, the scanned
     * ripples — is gone with the old system).
     */
    void starExpires() {
        USSStarType expiring = uss.getStarType();
        // Capabilities read from what is BUILT (a fully complete shell), not what the bases merely carry: the
        // expiry conversion counts the active scanned ripples that carry a finished Stabilizer shell, the Lens
        // when the star's Lens shell is complete.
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

        // The yield is far more than an output hatch holds: it waits on the machine and goes to the docked Storage
        // Bays as fast as they take it (drainExpiryYield) — never voided.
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
     * Upgrade the controller in the controller slot to the given star class (the star's evolutions continue on
     * the same controller item — only the terminal death consumes it).
     */
    private void upgradeController(USSStarType to) {
        ItemStack stack = mInventory[getControllerSlotIndex()];
        if (stack != null && stack.getItem() == ItemUSSController.INSTANCE) {
            stack.setItemDamage(to.ordinal());
        }
        updateSlots();
    }

    /**
     * How many of the given station infrastructure component the STANDING bases carry — the capability the bases
     * contribute to the system (the in-world component structures are dormant; the base's blueprint is the record).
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
     * The machine stopped (most often a failed structure check — a broken hatch, a partial chunk load at the edge
     * of the shell). The system is PAUSED, not wiped: the star, the fleet, the bases, the scans, the reserves and
     * the infrastructure all keep their state, nothing ticks while {@code mMachine} is false (see
     * {@link #onPostTick}), and the gateways stop launching into it ({@link #canAcceptLaunch}). Only the star's
     * render block is hidden; it is re-created when the structure forms again. The wipes are reserved for the star's
     * expiry and for tearing the controller down ({@link #onBlockDestroyed}).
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

    /** Reset the per-second stellar-acceleration bookkeeping (new star life / star death / machine stop / teardown). */
    private void resetAccelerationCycle() {
        accelerationTicks = 0L;
        lastAccelerationSecondMB = 0L;
        accelPhase = USSStellarEvolution.AccelerationPhase.IDLE;
        accelerationActive = false;
        orbitFractionalAccumulator = 0.0;
    }

    // Region mining mission (Phase 3).

    /**
     * @return true if the star is currently ignited (the gateway's radius scan uses this).
     */
    public boolean isStarIgnited() {
        return uss != null && uss.isIgnited();
    }

    /** @return true if at least one ship is currently in flight. */
    public boolean hasActiveShip() {
        return !activeShips.isEmpty();
    }

    /**
     * @return true when the USS can accept another launch (Phase 4 pass 4 — up to
     *         {@code USSConstants.MAX_SHIPS_PER_USS} ships fly simultaneously). The gateway's radius scan skips
     *         FULL systems, so a rejected launch (which would already have pulled its cargo from the inputs) can
     *         only happen on a capacity race, not on the normal "already busy" path.
     */
    public boolean hasFreeShipSlot() {
        return activeShips.size() < USSConstants.MAX_SHIPS_PER_USS;
    }

    /**
     * @return true when a gateway may launch into this system right now: the structure is formed (a paused system
     *         — broken structure — keeps its state but accepts no launches), the star is ignited and a ship slot is
     *         free.
     */
    public boolean canAcceptLaunch() {
        return mMachine && isStarIgnited() && hasFreeShipSlot();
    }

    /** @return the number of ships currently in flight (0…{@code MAX_SHIPS_PER_USS}). */
    public int getActiveShipCount() {
        return activeShips.size();
    }

    /** @return the ships in flight, in launch order (read-only). */
    public List<VoidcraftActiveShip> getActiveShips() {
        return Collections.unmodifiableList(activeShips);
    }

    /** @return the Voidbase construction sites (read-only). */
    public List<USSBaseSite> getBaseSites() {
        return Collections.unmodifiableList(baseSites);
    }

    /** @return the construction site at the given anchor, or null when there is no site there yet. */
    public USSBaseSite getBaseSite(USSBaseAnchor anchor) {
        return fleet.getBaseSite(anchor);
    }

    /**
     * Create (or reuse) the construction site at the anchor from the mission blueprint's parts needs (one site
     * per anchor). The site carries the FULL requirement — the CONSTRUCT leg credits it part by part from the
     * constructor's hold.
     *
     * @return the site (freshly created, or the existing one)
     */
    public USSBaseSite createOrGetBaseSite(USSBaseAnchor anchor, VoidcraftBlueprint blueprint, String name) {
        return fleet.createOrGetBaseSite(anchor, blueprint, name);
    }

    /** Remove a completed site (the base spawned in its place). */
    public void completeBaseSite(USSBaseAnchor anchor) {
        fleet.completeBaseSite(anchor);
    }

    /** @return the base standing at the given anchor (one base per anchor), or null. */
    public VoidcraftActiveShip getBase(USSBaseAnchor anchor) {
        return fleet.getBase(anchor);
    }

    /**
     * Join a completed Voidbase to the fleet at its anchor: the unified entity (anchor set, speed 0) enters
     * {@link #activeShips} — the fleet cap counts it — with a pilot running its station program (the digitized
     * controller program), and its construction site is removed. No-op when a base already stands there or the
     * fleet is full.
     *
     * @param entity the base entity (created via {@link VoidcraftActiveShip#spawnBase})
     */
    public void spawnBase(VoidcraftActiveShip entity) {
        fleet.spawnBase(entity);
    }

    /**
     * The system's planets (Phase 4 pass 3): a deterministic pure function of the star's TYPE and ignition
     * timestamp — the same list the Miner works (cargo), the render TE draws (its explicit planet system) and the
     * infodata displays. Empty while the star is COLD.
     *
     * @see USSPlanets#generate(USSStarType, long)
     */
    public List<USSPlanets.USSPlanet> getPlanets() {
        if (uss == null || !uss.isIgnited()) {
            return Collections.emptyList();
        }
        // A pure function of (star type, ignition time): generated once per system, not on every call.
        if (cachedPlanets == null || cachedSystemType != uss.getStarType()
            || cachedPlanetsIgnitedAt != uss.getIgnitedAt()) {
            cachedPlanets = Collections
                .unmodifiableList(new ArrayList<>(USSPlanets.generate(uss.getStarType(), uss.getIgnitedAt())));
            cachedSystemType = uss.getStarType();
            cachedPlanetsIgnitedAt = uss.getIgnitedAt();
        }
        return cachedPlanets;
    }

    /** The system's planets and ripple field, cached per (star type, ignition time). */
    private List<USSPlanets.USSPlanet> cachedPlanets;
    private USSStarType cachedSystemType;
    private long cachedPlanetsIgnitedAt;
    private USSRippleField cachedRipples;
    private USSStarType cachedRipplesType;
    private long cachedRipplesIgnitedAt;

    /**
     * The system's spacetime-ripple FIELD (the Explorer pass): a deterministic pure function of the star's TYPE and
     * ignition timestamp — the same 343-point grid the Explorers scan (mechanics) and the client renders (the three
     * shells). The SCAN STATE (which points are revealed) lives on the {@link VoidcraftUSS} model (see
     * {@link #uss}), not here. Null while the star is COLD.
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
     * Launch a mission with the given ship payload (called by the {@code MTEVoidcraftGateway} after validating the
     * ship).
     *
     * <p>
     * Programming framework (Phase C): the ship no longer gets a mission TARGET at launch — it gets a PILOT that
     * runs the ship's PROGRAM (the controller's instruction list, carried in the payload's
     * {@code vc_program} tag). The ship starts HOLDING at its launch origin (the gateway, in fleet-anchor
     * coordinates) and moves only when its program tells it to. A ship without a program holds forever (the
     * program UI is the next pass).
     *
     * @param payload    the ship payload — the item's tag compound (blueprint + denormalized stats, vc_* keys at its
     *                   top level, + the optional vc_program), as written by the Assembler and read back by
     *                   {@code VoidcraftNbt}
     * @param gatewayPos gateway world position (the OUTBOUND/RETURNING endpoint + the surviving ship's
     *                   re-emission target) — carried by the SHIP, so each mission routes back to its own launcher
     * @param bayPos     storage-bay world position (the cargo delivery target) — carried by the SHIP
     * @return true when the ship is in flight; false when the USS rejects the launch (cold star, full, or invalid
     *         payload)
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
     * Launch a ship through a gateway that gives it a transit boost (a ship with room to spare in the gateway's
     * opening enters and leaves the system faster, see {@code GatewayLayout.transitBoost}).
     *
     * @param transitBoost the speed multiplier of the legs entering and leaving the system (&gt;= 1)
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

    // region USSPilotWorld (programming framework, Phase C — the game seam the pilots run against)

    /**
     * A ship's WORK leg just completed (the pilot calls this EXACTLY ONCE per work leg — its side-effect fires
     * here). The yield is keyed by the leg's WORK KIND (owned by the work command that started the leg):
     * <ul>
     * <li>MINE — the current target planet's registered ores (the reserve depletes), clamped by the ship's hold;
     * a non-planet target (a MINE at the star / a ripple) delivers nothing but logs the reason;</li>
     * <li>SCAN — the current ripple point is REVEALED (the yield is the reveal itself, not cargo); a non-ripple
     * target logs the reason;</li>
     * <li>SIPHON — the star's produced fluids (each capped by the star's remaining fluid reserve — the reserve
     * depletes) when the target is the star; anything else logs the reason.</li>
     * </ul>
     * A Voidbase construction mission carries no cargo either (its parts are drawn from the hold in flight by the
     * CONSTRUCT leg).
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
     * Store a work yield's filled hold on the ship and derive the deliverable cargo from it (the hold is the source
     * of truth — "mining fills their internal cargo capacity, and they cannot mine if it is full").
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
     * @return the current star's satellite capacity (0 when the star is not ignited)
     */
    public long starSatelliteCapacity() {
        return infrastructure.starSatelliteCapacity();
    }

    /**
     * @return the current star's satellite count (0 when there is no swarm)
     */
    public long starSatelliteCount() {
        return infrastructure.starSatelliteCount();
    }

    /**
     * Debug path: add Dyson Swarm satellites to this star (no resource cost), clamped by the remaining capacity.
     *
     * @param amount the satellites to add
     * @return the satellites actually added (0 when the star is not ignited, the swarm is saturated, or the
     *         amount is non-positive)
     */
    public long debugAddDysonSatellites(long amount) {
        return debugTools.debugAddDysonSatellites(amount);
    }

    /**
     * Debug path: add units to the star's non-Dyson infrastructure shell (the Stellar Injector or the Stellar
     * Gravitational Lens — no resource cost), clamped by the remaining capacity.
     *
     * @param type   the shell's type (a star-scale type)
     * @param amount the units to add
     * @return the units actually added (0 when the star is not ignited, the shell is saturated, or the amount is
     *         non-positive)
     */
    public long debugAddStarShellUnits(int type, long amount) {
        return debugTools.debugAddStarShellUnits(type, amount);
    }

    /**
     * Debug path: one cycle of the Stellar Injector's size step with no tick pacing and no resource cost — the
     * injector buffer is bypassed. Requires the star's shell to be fully built and the star below its size cap.
     *
     * @return the star's new size (0.0 when nothing was stepped)
     */
    public double debugStepInjector() {
        return debugTools.debugStepInjector();
    }

    /**
     * @return the star's current size (0.0 when not ignited)
     */
    public double starSize() {
        return infrastructure.starSize();
    }

    /**
     * @return the star's size cap — 1.5× the original sampled size (0.0 when not ignited)
     */
    public double starSizeCap() {
        return infrastructure.starSizeCap();
    }

    /**
     * @return the remaining fraction (0..1) of the star's primary material reserve (1.0 when not ignited)
     */
    public double starPrimaryFraction() {
        return infrastructure.starPrimaryFraction();
    }

    /**
     * Debug path: deplete a fraction of the star's PRIMARY material reserve — the stellar evolution's
     * {@code primaryFraction} read (no resource cost). Each primary material loses the fraction of its
     * ignition-time amount (clamped at 0); a never-siphoned star starts from the full reserve.
     *
     * @param fraction the depletion fraction (negative clamped to 0)
     * @return the units depleted across all materials (0 when not ignited or nothing left to deplete)
     */
    public long debugDepleteStarPrimary(double fraction) {
        return debugTools.debugDepleteStarPrimary(fraction);
    }

    /**
     * Debug path: reveal (scan) the first ripple whose Continuum Stabilizer shell is not fully built and add units
     * there (no resource cost) — the target's saturation moves the effect to the next ripple.
     *
     * @param amount the units to add (clamped by that shell's remaining capacity)
     * @return the units actually added (0 when the star is not ignited, no ripple has shell room, or the amount is
     *         non-positive)
     */
    public long debugAddStabilizerToNextRipple(long amount) {
        return debugTools.debugAddStabilizerToNextRipple(amount);
    }

    /**
     * @return the index of the first ripple whose Continuum Stabilizer shell is not fully built (-1 when the star
     *         is not ignited or every ripple's shell is full)
     */
    public int debugStabilizerTargetRipple() {
        return debugTools.debugStabilizerTargetRipple();
    }

    /**
     * @param type  the shell's type
     * @param kind  the target kind (the star, or a ripple point by index)
     * @param index the ripple point index (ignored for the star)
     * @return the built unit count of that shell (0 when the star is not ignited or none is built)
     */
    public long infraShellCount(int type, int kind, int index) {
        return infrastructure.infraShellCount(type, kind, index);
    }

    /**
     * @param type  the shell's type
     * @param kind  the target kind (the star, or a ripple point by index)
     * @param index the ripple point index (ignored for the star)
     * @return the build capacity of that shell (0 when the star is not ignited or the type does not build there)
     */
    public long infraShellCapacity(int type, int kind, int index) {
        return infrastructure.infraShellCapacity(type, kind, index);
    }

    /**
     * @return the ripple points of the field (0 when the star is not ignited or the field is absent)
     */
    public int ripplePointCount() {
        return infrastructure.ripplePointCount();
    }

    /**
     * @return how many of the field's ripple points are revealed (0 when the star is not ignited or the field is
     *         absent)
     */
    public int rippleRevealedCount() {
        return infrastructure.rippleRevealedCount();
    }

    /**
     * Debug path: reveal (scan) random ripple points — up to {@code count} UNREVEALED ripples picked at random (no
     * resource cost). A point is revealed exactly once (an already-revealed point is never re-picked).
     *
     * @param count the maximum number of ripple points to reveal
     * @return the ripple points actually revealed (0 when the star is not ignited or every ripple point is already
     *         revealed)
     */
    public int debugScanRandomRipples(int count) {
        return debugTools.debugScanRandomRipples(count);
    }

    /**
     * Debug path: set the star's size to the injector's cap (1.5× the original sampled size — no resource cost, the
     * injector's shell and buffer requirements are bypassed).
     *
     * @return the star's new size (0.0 when the star is not ignited or already at the cap)
     */
    public double debugSetStarSizeToCap() {
        return debugTools.debugSetStarSizeToCap();
    }

    /**
     * Debug path: set the star's remaining lifespan (no resource cost).
     *
     * @param ticks the new remaining lifespan in machine ticks
     * @return the new remaining lifespan (0 when the star is not ignited or the ticks are non-positive)
     */
    public long debugSetLifespanTicks(long ticks) {
        return debugTools.debugSetLifespanTicks(ticks);
    }

    /**
     * Debug path: force the star's expiry NOW (the expiry pipeline runs on the spot — evolution auto-ignites the
     * new star on the upgraded controller, or the system terminates and the controller is consumed).
     *
     * @return true when the expiry pipeline ran (false when the star is not ignited)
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

    // region ship-to-ship cargo transfer (SEND / TAKE — the USSPilotWorld seams)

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

    /**
     * The MTE of the given type at a world position (null-safe).
     */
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
     * The fleet-hologram anchor (Phase 4 pass 5 — ONE per USS, not per ship): the EoH render position, 32 behind
     * the controller (pass 12: the legacy 16 offset scaled 2× with the 65×65×65 shape), plus two blocks up so it
     * does not collide with the star render block. The WHOLE fleet (dozens–hundreds of ships) lives in this one
     * block's TE as an entry list; the ships themselves hover at their per-mission target CLIENT-side (see
     * {@link USSFleetOrbit}), so no per-ship world blocks are needed anymore.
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
     * Register one of this system's gateways (called by a {@code MTEVoidcraftGateway} after its launch-target scan
     * resolves to this USS). Idempotent in position — re-registering the same block is a no-op. The gateway renders
     * as a permanent part of the system view, so it is independent of the fleet's ship list.
     *
     * @param x world block x of the gateway
     * @param y world block y of the gateway
     * @param z world block z of the gateway
     */
    public void registerGateway(int x, int y, int z) {
        modules.registerGateway(x, y, z);
    }

    /**
     * Register a Storage Bay docked on one of this structure's faces (called by the bay while it is docked).
     * Idempotent in position.
     */
    public void registerBay(int x, int y, int z) {
        modules.registerBay(x, y, z);
    }

    /**
     * @return the first formed Storage Bay still docked here (the registry is pruned of bays that are gone or no
     *         longer formed), or null when there is none
     */
    public MTEVoidcraftStorageBay firstDockedBay() {
        return modules.firstDockedBay();
    }

    /** @return every formed Storage Bay docked here (the registry is pruned of bays that are gone) */
    public List<MTEVoidcraftStorageBay> dockedBays() {
        return modules.dockedBays();
    }

    /** @return how many modules (gateways, bays) are docked on this structure */
    public int dockedModuleCount() {
        return modules.dockedModuleCount();
    }

    /**
     * @return the sphere's center (32 blocks behind the controller — where the star renders), or null without a
     *         world position; the docking modules match it against their own
     */
    public int[] hostCenter() {
        return renderSync.starRenderPos();
    }

    // endregion

    // Region info data & misc.

    @Override
    public void getInfoData(List<IChatComponent> str) {
        super.getInfoData(str);
        str.add(new ChatComponentTranslation("tt.voidcraft_uss.infodata.header"));
        // The star-expiry yield still waiting for a docked Storage Bay.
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
            // Stellar acceleration: the last completed second — the tachyon fluid drained, the lifespan ticks it
            // shortened, and the orbit clock's rate (ticks per tick) while that second runs.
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
            // Stellar Injector (the Stellar Evolution pass): the star's size progress against the 1.5x cap, the
            // buffer's
            // fill, and the shell's build state (the injector is active once the star's shell is fully built).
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
            // Phase 4 pass 3: the system's PLANETS — what a Miner can work here (planet → its registered ores).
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
        // Phase 4 pass 5: the fleet in flight (dozens–hundreds possible) — the COUNT plus a few sample lines,
        // not a 100-line list.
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
                    continue; // anchored stations get their own section below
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
        // Voidbases: the construction sites (in progress) and the anchored stations.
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
     * The in-game display name of a planet ore material (the dust stack's localized name; the raw material name
     * is the fallback).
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

    /** A client-translatable name for a Voidbase anchor (star / planet i / ripple j). */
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
        // Same loop sound as the legacy EoH (the file is shared).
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
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5); // 200 blocks max
                                                                                                  // per placement.
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 32, 32, 0, realBudget, source, actor, false, true);
    }

    // Region NBT.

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
                // Phase C: the pilot's state (the executor's cursor + the in-flight leg's bookkeeping) nests
                // under the SHIP's tag — a ship saved mid-leg / mid-loop resumes exactly once after a reload.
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
        // Voidbase construction sites + completed bases (a fresh USS with no base omits both tags).
        if (!baseSites.isEmpty()) {
            NBTTagList sites = new NBTTagList();
            for (USSBaseSite site : baseSites) {
                NBTTagCompound siteTag = new NBTTagCompound();
                site.writeToNBT(siteTag);
                sites.appendTag(siteTag);
            }
            aNBT.setTag(BASE_SITES_NBT_TAG, sites);
        }
        // The in-flight SEND / TAKE transfers: the pilots' cursors (persisted per ship) resume the nodes, but the
        // transfers' own progress + pacing state lives here — without it a resumed node finds nothing in flight
        // and abandons the remainder.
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
        // The in-flight REPAIR sessions: the same rationale as the transfers (the pilots' cursors resume the
        // nodes; the sessions' own pacing + target identity live here).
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
        // The in-flight STABILIZE windows: the expiry weight read queries the live sessions, so they persist with
        // the same rationale as the repair sessions.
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
        // Phase 4 pass 4/5: the fleet (slot order). Corrupt entries are skipped; the list is capped at capacity.
        // The fleet render anchor is a pure function of (block position, facing), so nothing else to restore —
        // the fleet TE persists itself in the world (and the one-time cleanup re-creates it if it was lost).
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
                    // Phase C: re-attach the pilot (its program comes from the ship's payload; its cursor + leg
                    // bookkeeping from the nested vc_pilot tag — a missing one degrades to a fresh pilot, a corrupt
                    // one fails safe to a COMPLETED program → the ship holds).
                    pilots.add(USSShipPilot.attach(ship, this, shipTag));
                    // The slot's render TE already holds the state (its own NBT) — mark it pushed, no re-push.
                    lastPushedShipStates[activeShips.size() - 1] = ship.getState()
                        .getId();
                    lastPushedLegIds[activeShips.size() - 1] = ship.getLegId();
                }
            }
        }
        // Voidbase construction sites (absent tag = fresh/empty; corrupt entries are skipped, no migration path).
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
        // The in-flight SEND / TAKE transfers (AFTER the fleet, so the orphan check can see the rebuilt ships):
        // a record whose executing or target ship did not survive the reload is dropped.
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
                    continue; // a self-target is rejected at start — such a record is corrupt
                }
                if (shipActions.findFleetShip(sourceUuid) == null
                    || (!starTarget && shipActions.findFleetShip(targetUuid) == null)) {
                    continue; // orphaned — a ship did not survive the reload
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
        // The in-flight REPAIR sessions (AFTER the fleet, so the orphan check can see the rebuilt entities):
        // a record whose executing or target entity did not survive the reload is dropped. A self-target
        // (source == target, the station repairing itself) is valid.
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
                    continue; // orphaned — an entity did not survive the reload
                }
                USSRepairState state = new USSRepairState();
                state.targetUuid = targetUuid;
                state.ticks = Math.max(
                    0,
                    Math.min(VoidcraftActiveShip.TICKS_PER_INTEGRITY - 1, repairTag.getInteger(REPAIR_TICKS_NBT_TAG)));
                repairs.put(sourceUuid, state);
            }
        }
        // The in-flight STABILIZE windows (AFTER the fleet, so the orphan check can see the rebuilt bases): a
        // record whose executing base did not survive the reload is dropped.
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
                    continue; // orphaned — the base did not survive the reload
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
