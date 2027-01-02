package tectech.voidcraft.uss;

import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * Runs the program for one in-flight ship or anchored Voidbase.
 *
 * <p>
 * The anchored entity has a non-null base anchor.
 *
 * <p>
 * The pilot connects the program executor to an entity and the entity world.
 *
 * <p>
 * NBT and primitives keep the program loop testable with a fake world.
 *
 * <p>
 * The active leg counts down while energy and fuel cover the leg draw.
 *
 * <p>
 * The energy buffer recharges before the leg countdown. The executor keeps polling while a leg stalls.
 *
 * <p>
 * A completed leg is consumed once.
 *
 * <p>
 * The leg side effect is fired before the executor observes completion.
 *
 * <p>
 * STOP or an empty program leaves the ship hovering.
 *
 * <p>
 * The executor restarts a finished program.
 *
 * <p>
 * STOP is the explicit ending command. The ship remains hovering without an implicit return trip.
 *
 * <p>
 * Pilot state is stored under {@code vc_pilot} in ship NBT.
 *
 * <p>
 * The last target uses {@code vc_last_kind} and {@code vc_last_index}. The origin uses {@code vc_origin}.
 *
 * <p>
 * Leg bookkeeping uses {@code vc_leg_work_kind} and {@code vc_leg_home}.
 *
 * <p>
 * The program tag is {@code vc_program}. The executor cursor tag is {@code vc_exec}.
 *
 * <p>
 * The leg completion latch persists across reloads.
 *
 * <p>
 * The executor transitions a node on the 20-tick boundary.
 */
public final class USSShipPilot implements USSExecutionContext {

    /** The ship NBT tag for pilot state. */
    public static final String TAG_PILOT = "vc_pilot";
    private static final String TAG_EXEC = "vc_exec";
    private static final String TAG_LEG_WORK_KIND = "vc_leg_work_kind";
    private static final String TAG_LEG_HOME = "vc_leg_home";
    private static final String TAG_LAST_KIND = "vc_last_kind";
    private static final String TAG_LAST_INDEX = "vc_last_index";
    private static final String TAG_ORIGIN = "vc_origin";

    private final VoidcraftActiveShip ship;
    private final USSProgram program;
    private final USSPilotWorld world;
    /** The deterministic random source is reseeded from the ship seed on attach. */
    private Random rng;
    private USSProgramExecutor executor;

    /** The launch origin used as the home destination. */
    private USSPosition origin;

    // region leg bookkeeping

    /** The work kind is stored for the active or last leg. */
    private int legWorkKind = USSWorkKind.TRAVEL;
    /** The leg home flag is true for a HOME leg. */
    private boolean legHome;
    /** The pending home flag is set after HOME resolution and before the leg starts. */
    private boolean pendingHome;
    /** The completion latch is true until the executor observes a completed leg. */
    private boolean legDoneReported;

    // endregion

    /** The last resolved target kind is stored here. */
    private String lastKind = "";
    /** The last resolved target body index is stored here. */
    private int lastIndex = -1;

    private USSShipPilot(VoidcraftActiveShip ship, USSProgram program, USSProgramExecutor executor,
        USSPilotWorld world) {
        this.ship = ship;
        this.program = program;
        this.executor = executor;
        this.world = world;
        this.rng = new Random();
    }

    // region lifecycle

    /**
     * Creates a pilot for a launched ship.
     *
     * <p>
     * A null or empty program leaves the ship at the launch origin.
     *
     * @param ship    the launched ship
     * @param program the program, or null for an empty program
     * @param world   the game seam
     * @param seed    the per-launch random seed
     */
    public static USSShipPilot create(VoidcraftActiveShip ship, USSProgram program, USSPilotWorld world, int seed) {
        USSProgram p = (program == null) ? USSProgram.empty() : program;
        USSShipPilot pilot = new USSShipPilot(ship, p, USSProgramExecutor.start(p), world);
        pilot.rng = (seed == 0) ? new Random() : new Random(seed);
        pilot.origin = ship.getPosition();
        if (pilot.executor.isCompleted()) {
            ship.hold();
        }
        return pilot;
    }

    /**
     * Restores a pilot for a restored ship.
     *
     * <p>
     * Missing pilot data starts a fresh pilot.
     *
     * <p>
     * A corrupt cursor results in safe program completion.
     *
     * @param ship    the restored ship
     * @param world   the game seam
     * @param shipNbt the ship NBT, or null
     */
    public static USSShipPilot attach(VoidcraftActiveShip ship, USSPilotWorld world, NBTTagCompound shipNbt) {
        NBTTagCompound payload = ship.getPayload();
        NBTTagList list = (payload != null && payload.hasKey(VoidcraftNbt.TAG_PROGRAM))
            ? payload.getTagList(VoidcraftNbt.TAG_PROGRAM, 10)
            : null;
        USSProgram program = USSProgram.readFromNBT(list);
        USSShipPilot pilot = new USSShipPilot(ship, program, USSProgramExecutor.start(program), world);
        pilot.rng = new Random(ship.getSeed());
        pilot.origin = ship.getPosition();
        NBTTagCompound p = null;
        if (shipNbt != null) {
            Object pilotRaw = shipNbt.getTag(TAG_PILOT);
            if (pilotRaw instanceof NBTTagCompound) {
                p = (NBTTagCompound) pilotRaw;
            }
        }
        if (p != null) {
            try {
                Object execRaw = p.getTag(TAG_EXEC);
                pilot.executor = (execRaw instanceof NBTTagCompound)
                    ? USSProgramExecutor.readFromNBT((NBTTagCompound) execRaw)
                    : USSProgramExecutor.readFromNBT(null);
                if (p.hasKey(TAG_LEG_WORK_KIND)) {
                    pilot.legWorkKind = p.getInteger(TAG_LEG_WORK_KIND);
                }
                if (p.hasKey(TAG_LEG_HOME)) {
                    pilot.legHome = p.getBoolean(TAG_LEG_HOME);
                }
                if (p.hasKey(TAG_LAST_KIND)) {
                    pilot.lastKind = p.getString(TAG_LAST_KIND);
                }
                if (p.hasKey(TAG_LAST_INDEX)) {
                    pilot.lastIndex = p.getInteger(TAG_LAST_INDEX);
                }
                Object originRaw = p.getTag(TAG_ORIGIN);
                if (originRaw instanceof NBTTagCompound) {
                    pilot.origin = USSPosition.readFromNBT((NBTTagCompound) originRaw);
                }
            } catch (RuntimeException ex) {
                pilot.executor = USSProgramExecutor.readFromNBT(null);
                pilot.legWorkKind = USSWorkKind.TRAVEL;
                pilot.legHome = false;
                pilot.lastKind = "";
                pilot.lastIndex = -1;
            }
        }
        if (pilot.executor.isCompleted()) {
            ship.hold();
        }
        return pilot;
    }

    // endregion

    // region tick

    /**
     * Advances the ship by one game tick.
     *
     * @return true when a home leg just completed
     */
    public boolean tick() {
        ship.tickEnergy();
        if (ship.isLegActive()) {
            long energyDraw = USSConstants.legEnergyDraw(ship.getLegWorkKind(), ship);
            long fuelDraw = USSConstants.travelFuelDraw(ship.getLegWorkKind(), ship);
            if (ship.spendEnergy(energyDraw) && ship.spendFuel(fuelDraw)) {
                ship.tickLeg();
                if (ship.getLegWorkKind() == USSWorkKind.TRAVEL) {
                    ship.markEnginesFired();
                }
            }
        }

        if (ship.isLegComplete()) {
            int kind = legWorkKind;
            boolean home = legHome;
            ship.clearLegComplete();
            if (executor.isCompleted()) {
                ship.hold();
                world.log(ship, "leg finished after program end — holding in place");
                legDoneReported = false;
                return false;
            }
            if (home) {
                world.log(ship, "HOME leg complete — returning to the gateway");
                legDoneReported = false;
                return true;
            }
            if (kind != USSWorkKind.TRAVEL) {
                if (ship.isBase()) {
                    USSBaseAnchor anchor = ship.getAnchor();
                    world.onWorkComplete(ship, kind, anchor.targetKind(), anchor.index());
                } else {
                    world.onWorkComplete(ship, kind, lastKind, lastIndex);
                }
            }
            legDoneReported = true;
        }

        executor.tick(this);

        if (executor.isCompleted()) {
            legDoneReported = false;
            ship.hold();
            world.log(ship, "program over — holding in place");
        }
        return false;
    }

    // endregion

    // region USSExecutionContext

    @Override
    public String resolve(USSValue value) {
        if (value == null) {
            return "";
        }
        switch (value.kind()) {
            case LITERAL:
                return value.literal();
            case VAR:
                return world.readVar(value.slot());
            case STAT:
                return stat(USSShipStat.byId(value.statId()));
            case LOCATION:
                return position().coordString();
            default:
                return "";
        }
    }

    @Override
    public String readVar(int slot) {
        return world.readVar(slot);
    }

    @Override
    public void writeVar(int slot, String value) {
        world.writeVar(slot, value);
    }

    @Override
    public String stat(USSShipStat stat) {
        if (stat == null) {
            return "";
        }
        switch (stat) {
            case CARGO_USED: {
                CargoHold hold = ship.getHold();
                return String.valueOf(hold == null ? 0 : hold.usedUnits());
            }
            case CARGO_FREE: {
                CargoHold hold = ship.getHold();
                return String.valueOf(hold == null ? 0 : hold.remainingUnits());
            }
            case CARGO_FULL: {
                CargoHold hold = ship.getHold();
                return (hold != null && hold.isFull()) ? "1" : "0";
            }
            case STATE:
                return ship.isBase() ? "BASE"
                    : ship.getState()
                        .name();
            case TARGET:
                if (ship.isBase()) {
                    USSBaseAnchor anchor = ship.getAnchor();
                    return anchor.isStar() ? USSProgramDefaults.TARGET_STAR
                        : anchor.targetKind() + ":" + anchor.index();
                }
                if (lastKind == null || lastKind.isEmpty()) {
                    return "";
                }
                return lastIndex >= 0 ? lastKind + ":" + lastIndex : lastKind;
            case POSITION_X:
                return String.valueOf(
                    ship.getPosition()
                        .x());
            case POSITION_Y:
                return String.valueOf(
                    ship.getPosition()
                        .y());
            case POSITION_Z:
                return String.valueOf(
                    ship.getPosition()
                        .z());
            case DIST_TO_TARGET: {
                USSPosition dest = ship.getDestination();
                return (dest == null) ? "0"
                    : String.valueOf(
                        ship.getPosition()
                            .distanceTo(dest));
            }
            case SPEED:
                return String.valueOf(ship.getSpeed());
            case TICKS_IN_LEG:
                return String.valueOf(ship.getTicksInLeg());
            case INTEGRITY:
                return String.valueOf(ship.getIntegrity());
            case RIPPLES_UNSCANNED:
                return String.valueOf(world.unscannedRipples());
            case LOGISTICS_POWER:
                return String.valueOf(ship.getLogisticsPower());
            default:
                return "";
        }
    }

    @Override
    public USSPosition position() {
        return ship.getPosition();
    }

    @Override
    public double distanceTo(USSPosition dest) {
        return (dest == null) ? 0.0
            : ship.getPosition()
                .distanceTo(dest);
    }

    /**
     * Resolves a MOVE target for the pilot world.
     *
     * <p>
     * MOVE legs are refused for an anchored base. HOME resolves to the launch origin.
     *
     * @param target the target kind
     * @param index  the target index
     */
    @Override
    public USSPosition resolveMoveTarget(String target, int index) {
        if (ship.getAnchor() != null) {
            log("MOVE: anchored at " + ship.getAnchor() + " — cannot move");
            return null;
        }
        if (USSProgramDefaults.TARGET_HOME.equals(target)) {
            pendingHome = true;
            world.log(ship, "MOVE HOME — origin " + origin);
            return origin;
        }
        USSTargetResult result = world.resolveTarget(target, index, ship);
        if (result == null || result.getPosition() == null) {
            return null;
        }
        pendingHome = false;
        lastKind = (target == null) ? "" : target;
        lastIndex = result.getIndex();
        ship.setTargetPlanet(result.getIndex() >= 0 ? result.getIndex() : -1);
        ship.setBodyStatic(result.isStaticBody());
        return result.getPosition();
    }

    /**
     * Starts a leg for a supported ship action.
     *
     * <p>
     * The leg is refused for insufficient power or an invalid duration.
     *
     * @param dest     the destination
     * @param dist     the distance in blocks
     * @param workKind the leg work kind
     * @return true when the leg starts
     */
    @Override
    public boolean startLeg(USSPosition dest, double dist, int workKind) {
        if (!USSWorkKind.isWork(workKind)) {
            if (ship.getSpeed() <= 0.0) {
                log("MOVE: no thrusters — skipping");
                return false;
            }
        } else if (workKind == USSWorkKind.MINE && ship.getMiningPower() <= 0) {
            log("MINE: no mining power — skipping");
            return false;
        } else if (workKind == USSWorkKind.SCAN && ship.getScanPower() <= 0) {
            log("SCAN: no scan power — skipping");
            return false;
        } else if (workKind == USSWorkKind.SIPHON && ship.getStarlifterPower() <= 0) {
            log("SIPHON: no siphon power — skipping");
            return false;
        }
        ship.setTransitLeg(
            !USSWorkKind.isWork(workKind) && (pendingHome || (origin != null && origin.equals(ship.getPosition()))));
        long ticks = world.legTicks(workKind, ship, dist);
        if (ticks <= 0 || dest == null) {
            return false;
        }
        USSShipState state = USSWorkKind.isWork(workKind) ? USSShipState.MINING
            : (pendingHome ? USSShipState.RETURNING : USSShipState.OUTBOUND);
        USSPosition from = ship.getPosition();
        ship.startLeg(state, from, dest, (int) ticks, Math.max(0.0, dist), workKind);
        legWorkKind = workKind;
        legHome = !USSWorkKind.isWork(workKind) && pendingHome;
        pendingHome = false;
        legDoneReported = false;
        return true;
    }

    @Override
    public boolean legComplete() {
        return legDoneReported;
    }

    @Override
    public int nextInt(int bound) {
        return (bound <= 0) ? 0 : rng.nextInt(bound);
    }

    @Override
    public boolean constructStart() {
        return world.constructStart(ship, lastKind, lastIndex);
    }

    @Override
    public boolean constructTick() {
        return world.constructTick(ship, lastKind, lastIndex);
    }

    /** Returns whether repair can start at an anchored base. */
    @Override
    public boolean repairStart(String target) {
        if (ship.getAnchor() == null) {
            log("REPAIR: not a station — skipping");
            return false;
        }
        return world.repairStart(ship, target);
    }

    @Override
    public boolean repairTick() {
        return world.repairTick(ship);
    }

    @Override
    public boolean transferStart(int commandId, String target, long amount, String filter) {
        return world.cargoTransferStart(ship, commandId, target, amount, filter);
    }

    @Override
    public boolean transferTick(int commandId) {
        return world.cargoTransferTick(ship, commandId);
    }

    /** Returns whether stabilization can start at an anchored base. */
    @Override
    public boolean stabilizeStart(long ticks) {
        if (ship.getAnchor() == null) {
            log("STABILIZE: not a station - skipping");
            return false;
        }
        return world.stabilizeStart(ship, ticks);
    }

    @Override
    public boolean stabilizeTick() {
        return world.stabilizeTick(ship);
    }

    @Override
    public void log(String message) {
        world.log(ship, message);
    }

    // endregion

    // region accessors

    public VoidcraftActiveShip getShip() {
        return ship;
    }

    public USSProgram getProgram() {
        return program;
    }

    /** Returns whether the program has finished. The ship hovers after completion. */
    public boolean isCompleted() {
        return executor.isCompleted();
    }

    public USSProgramExecutor getExecutor() {
        return executor;
    }

    public USSPosition getOrigin() {
        return origin;
    }

    public String getLastKind() {
        return lastKind;
    }

    public int getLastIndex() {
        return lastIndex;
    }

    /** Returns the active mining leg id, or zero when mining is inactive. */
    public int miningLegId() {
        return (ship.isLegActive() && legWorkKind == USSWorkKind.MINE) ? ship.getLegId() : 0;
    }

    /**
     * Returns pilot state for storage in ship NBT.
     *
     * @return the pilot NBT
     */
    public NBTTagCompound writeToNBT() {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setTag(TAG_EXEC, executor.writeToNBT());
        nbt.setInteger(TAG_LEG_WORK_KIND, legWorkKind);
        nbt.setBoolean(TAG_LEG_HOME, legHome);
        nbt.setString(TAG_LAST_KIND, lastKind);
        nbt.setInteger(TAG_LAST_INDEX, lastIndex);
        if (origin != null) {
            NBTTagCompound o = new NBTTagCompound();
            origin.writeToNBT(o);
            nbt.setTag(TAG_ORIGIN, o);
        }
        return nbt;
    }

    // endregion

    @Override
    public String toString() {
        return "USSShipPilot[ship=" + ship
            .getName() + ", state=" + ship.getState() + ", executor=" + executor.state() + "]";
    }
}
