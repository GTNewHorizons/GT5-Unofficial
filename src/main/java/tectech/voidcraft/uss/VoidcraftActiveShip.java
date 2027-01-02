package tectech.voidcraft.uss;

import net.minecraft.nbt.NBTTagCompound;

import tectech.voidcraft.ship.VoidcraftCoverComponent;
import tectech.voidcraft.ship.VoidcraftEngineType;
import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * Represents one active fleet entity in the Unstable Solar System.
 *
 * <p>
 * An in-flight ship and an anchored Voidbase use the same object.
 *
 * <p>
 * The base has a non-null {@link USSBaseAnchor}.
 *
 * <p>
 * The current leg has a state, endpoints, duration, and countdown.
 *
 * <p>
 * Leg completion remains latched until {@link #clearLegComplete()} clears the latch.
 *
 * <p>
 * A base remains anchored. The base position comes from the live anchor.
 *
 * <p>
 * Integrity starts at the blueprint maximum and decreases in the USS.
 *
 * <p>
 * Integrity drops by one point per second. Star proximity can tune the loss rate.
 *
 * <p>
 * At zero integrity the entity is removed and cargo is discarded.
 *
 * <p>
 * Lost cargo is discarded without delivery or re-emission.
 *
 * <p>
 * A ship that finishes before the limit is re-emitted at the gateway with full integrity.
 *
 * <p>
 * A base remains until integrity expires.
 *
 * <p>
 * Energy starts full and recharges each tick.
 *
 * <p>
 * Actions stall when the buffer is below the draw.
 *
 * <p>
 * Fuel-burning engines draw from the fuel tank during travel legs.
 *
 * <p>
 * The tank starts full at launch. Flight consumes the fuel without a refill.
 *
 * <p>
 * Fuel-less engines and work legs use zero fuel.
 *
 * <p>
 * Travel burn is the per-engine value times the thruster count.
 *
 * <p>
 * Cargo is built by {@link USSShipCargo} and supplied through {@link #setCargo(NBTTagCompound)}.
 *
 * <p>
 * Denormalized blueprint stats are stored under {@code vc_*} keys in the payload.
 *
 * <p>
 * The class uses NBT and primitives for bare-JVM tests.
 */
public final class VoidcraftActiveShip {

    private static final String TAG_UUID = "vc_uuid";
    private static final String TAG_FLIGHT_ID = "vc_flight_id";
    private static final String TAG_NAME = "vc_name";
    private static final String TAG_SPEED = "vc_speed";
    private static final String TAG_MINING = "vc_mining";
    private static final String TAG_INTEGRITY = "vc_integrity";
    private static final String TAG_INTEG_TICKS = "vc_integ_ticks";
    private static final String TAG_TRANSIT_BOOST = "vc_transit_boost";
    private static final String TAG_LEG_SPEED_FACTOR = "vc_leg_speed_factor";
    private static final String TAG_STATE = "vc_state";
    private static final String TAG_TICKS = "vc_ticks";
    private static final String TAG_LEG = "vc_leg";
    private static final String TAG_CARGO = "vc_cargo";
    private static final String TAG_HOLD = "vc_hold";
    private static final String TAG_PAYLOAD = "vc_payload";
    private static final String TAG_GATEWAY = "vc_gateway";
    private static final String TAG_BAY = "vc_bay";
    private static final String TAG_SEED = "vc_seed";
    private static final String TAG_TARGET = "vc_target";
    private static final String TAG_DEST = "vc_dest";
    private static final String TAG_TDIST = "vc_tdist";
    private static final String TAG_POS = "vc_pos";
    private static final String TAG_LEG_FROM = "vc_leg_from";
    private static final String TAG_LEG_TOTAL = "vc_leg_total";
    private static final String TAG_LEG_ID = "vc_leg_id";
    private static final String TAG_LEG_WORK_KIND = "vc_leg_work_kind";
    private static final String TAG_LEG_ACTIVE = "vc_leg_active";
    private static final String TAG_LEG_DONE = "vc_leg_done";
    private static final String TAG_BODY_STATIC = "vc_body_static";
    private static final String TAG_ANCHOR = "vc_anchor";
    private static final String TAG_ENERGY = "vc_energy";
    private static final String TAG_FUEL_LEVEL = "vc_fuel_level";

    /** Scales blueprint cargo slots into cargo capacity units. */
    public static final long CARGO_UNIT_MULTIPLIER = 100L;

    /** Game ticks per integrity point. */
    public static final int TICKS_PER_INTEGRITY = 20;

    /** Fallback integrity for a spawned base. */
    public static final long DEFAULT_INTEGRITY = 60L;

    private final String uuid;

    /** The unique identity for this flight. */
    private String flightId = java.util.UUID.randomUUID()
        .toString();

    private final String name;
    private final double speed;
    private final long miningPower;
    private final NBTTagCompound payload;
    private final int[] gatewayPos;
    private final int[] bayPos;
    /** The per-launch identity seed. */
    private final int seed;

    private final long fuelCapacity;

    private long fuel;

    private int targetPlanet = -1;

    private boolean bodyStatic;

    private USSShipState state;

    private long integrity;

    private int integrityTimer = TICKS_PER_INTEGRITY;

    // region the base anchor

    /** The base anchor, or null for a flying ship. */
    private USSBaseAnchor anchor;

    // endregion

    // region the energy buffer

    private long energy;
    private final long energyCapacity;
    private final long energyGen;
    private final long starlightGen;
    private final long dysonGen;
    private final long remnantGen;
    private double starlight = 1.0;
    private double dysonFill;
    private double remnant;
    private boolean enginesFired;
    private int transitBoost = 1;
    private int legSpeedFactor = 1;

    // endregion

    // region the current leg

    private int ticksRemaining;
    private int legTotal;
    private boolean legActive;
    private boolean legDone;
    private USSPosition legFrom;
    private USSPosition destination;
    private double travelDistance;
    private USSPosition position;
    private int legId;

    // endregion

    private NBTTagCompound cargo;

    /** The bounded internal cargo container. One unit represents one item or 100 mB. */
    private CargoHold hold;

    private VoidcraftActiveShip(String uuid, String name, double speed, long miningPower, NBTTagCompound payload,
        int[] gatewayPos, int[] bayPos, int seed) {
        this.uuid = uuid;
        this.name = name;
        this.speed = speed;
        this.miningPower = miningPower;
        this.payload = payload;
        this.gatewayPos = gatewayPos;
        this.bayPos = bayPos;
        this.seed = seed;
        this.state = USSShipState.HOVERING;
        if (payload != null) {
            this.hold = payload.hasKey(VoidcraftNbt.TAG_HOLD)
                ? CargoHold.readFromNBT(payload.getCompoundTag(VoidcraftNbt.TAG_HOLD))
                : CargoHold.of(cargoCapacity());
        }
        this.integrity = maxIntegrity();
        this.energyCapacity = (payload != null)
            ? Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_ENERGY_BUFFER))
            : 0L;
        this.energyGen = (payload != null) ? Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_ENERGY_GEN))
            : 0L;
        this.starlightGen = (payload != null)
            ? Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_GEN_STARLIGHT))
            : 0L;
        this.dysonGen = (payload != null) ? Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_GEN_DYSON))
            : 0L;
        this.remnantGen = (payload != null) ? Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_GEN_REMNANT))
            : 0L;
        this.energy = this.energyCapacity;
        this.fuelCapacity = (payload != null) ? Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_FUEL))
            : 0L;
        this.fuel = this.fuelCapacity;
    }

    /**
     * Creates a completed Voidbase at the anchor.
     *
     * <p>
     * The base starts hovering with full integrity and energy.
     *
     * @param uuid     the item identity
     * @param name     the display name
     * @param payload  the base item NBT
     * @param anchor   the anchor body
     * @param seed     the per-base identity seed
     * @param position the starting position, or null for zero
     * @return the new base entity
     */
    public static VoidcraftActiveShip spawnBase(String uuid, String name, NBTTagCompound payload, USSBaseAnchor anchor,
        int seed, USSPosition position) {
        long mining = (payload != null) ? VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_MINING) : 0L;
        VoidcraftActiveShip ship = new VoidcraftActiveShip(uuid, name, 0.0, mining, payload, null, null, seed);
        ship.anchor = (anchor == null) ? USSBaseAnchor.star() : anchor;
        USSPosition p = (position == null) ? USSPosition.zero() : position;
        ship.position = p;
        ship.legFrom = p;
        long max = ship.maxIntegrity();
        ship.integrity = (max > 0L) ? max : DEFAULT_INTEGRITY;
        return ship;
    }

    /**
     * Creates a newly launched ship at the launch origin.
     *
     * <p>
     * The ship starts hovering with unarmed legs.
     *
     * @param uuid        the item identity
     * @param name        the display name
     * @param speed       the speed in the range 0 to 1
     * @param miningPower the mining power
     * @param payload     the ship item NBT
     * @param gatewayPos  the gateway position, or null
     * @param bayPos      the storage bay position, or null
     * @param seed        the per-launch identity seed
     * @param origin      the launch origin, or null for zero
     * @return the new ship entity
     */
    public static VoidcraftActiveShip launch(String uuid, String name, double speed, long miningPower,
        NBTTagCompound payload, int[] gatewayPos, int[] bayPos, int seed, USSPosition origin) {
        VoidcraftActiveShip ship = new VoidcraftActiveShip(
            uuid,
            name,
            speed,
            miningPower,
            payload,
            gatewayPos == null ? null : gatewayPos.clone(),
            bayPos == null ? null : bayPos.clone(),
            seed);
        USSPosition o = (origin == null) ? USSPosition.zero() : origin;
        ship.position = o;
        ship.legFrom = o;
        return ship;
    }

    /** Returns the shared item identity from {@code vc_uuid}. */
    public String getUuid() {
        return uuid;
    }

    /** Returns the unique identity for this flight from {@code vc_flight_id}. */
    public String getFlightId() {
        return flightId;
    }

    /** Returns the per-launch identity seed from {@code vc_seed}. */
    public int getSeed() {
        return seed;
    }

    /** Returns the hover body descriptor. The star or unset state has value -1. */
    public int getTargetPlanet() {
        if (anchor != null) {
            return anchor.isStar() ? -1 : anchor.index();
        }
        return targetPlanet;
    }

    /**
     * Sets the hover body descriptor.
     *
     * @param targetPlanet the body descriptor
     */
    public void setTargetPlanet(int targetPlanet) {
        this.targetPlanet = targetPlanet;
    }

    /** Returns whether the hover body is a fixed point. */
    public boolean isBodyStatic() {
        if (anchor != null) {
            return anchor.isRipple();
        }
        return bodyStatic;
    }

    /**
     * Sets the fixed-body flag.
     *
     * @param bodyStatic true for a fixed hover body
     */
    public void setBodyStatic(boolean bodyStatic) {
        this.bodyStatic = bodyStatic;
    }

    /** Returns the base anchor, or null for a flying ship. */
    public USSBaseAnchor getAnchor() {
        return anchor;
    }

    /** Returns whether this entity is an anchored base. */
    public boolean isBase() {
        return anchor != null;
    }

    /** Returns the energy buffer content in EU. */
    public long getEnergy() {
        return energy;
    }

    /** Returns energy buffer capacity in EU from the {@code vc_energy_buffer} payload stat. */
    public long getEnergyCapacity() {
        return energyCapacity;
    }

    /**
     * Returns energy generation in EU per tick.
     *
     * <p>
     * Flat reactor generation from {@code vc_energy_gen} and scaled starlight, Dyson, and remnant sources are summed.
     */
    public long getEnergyGen() {
        double scaled = starlightGen * starlight + dysonGen * dysonFill + remnantGen * remnant;
        return energyGen + Math.max(0L, Math.round(scaled));
    }

    /**
     * Sets the current power environment.
     *
     * @param starlight the star brightness factor
     * @param dysonFill the swarm fill from 0 to 1
     * @param remnant   the remnant factor
     */
    public void setPowerEnvironment(double starlight, double dysonFill, double remnant) {
        this.starlight = Math.max(0.0, starlight);
        this.dysonFill = Math.max(0.0, Math.min(1.0, dysonFill));
        this.remnant = Math.max(0.0, remnant);
    }

    /**
     * Advances the energy buffer by one world tick.
     *
     * <p>
     * Generation is added up to capacity.
     */
    public void tickEnergy() {
        long gen = getEnergyGen();
        if (gen > 0L && energy < energyCapacity) {
            energy = Math.min(energyCapacity, energy + gen);
        }
    }

    /** Records engine firing for hull wear. */
    public void markEnginesFired() {
        enginesFired = true;
    }

    /** Returns hull wear per second for the engine family. */
    public int getHullWearPerSecond() {
        return tectech.voidcraft.ship.VoidcraftEngineType.byId(getEngineType())
            .hullWearPerSecond();
    }

    /**
     * Returns whether an energy draw was paid.
     *
     * <p>
     * A nonpositive draw is free. Insufficient energy stalls the action.
     *
     * @param amount the draw in EU
     * @return true when the draw was paid
     */
    public boolean spendEnergy(long amount) {
        if (amount <= 0L) {
            return true;
        }
        if (energy < amount) {
            return false;
        }
        energy -= amount;
        return true;
    }

    /** Returns the fuel tank capacity in mB from the {@code vc_fuel} payload stat. */
    public long getFuelCapacity() {
        return fuelCapacity;
    }

    /** Returns the current fuel content in mB. */
    public long getFuel() {
        return fuel;
    }

    /**
     * Returns whether a fuel draw was paid.
     *
     * <p>
     * A nonpositive draw is free. Insufficient fuel stalls a travel leg.
     *
     * @param amount the draw in mB
     * @return true when the draw was paid
     */
    public boolean spendFuel(long amount) {
        if (amount <= 0L) {
            return true;
        }
        if (fuel < amount) {
            return false;
        }
        fuel -= amount;
        return true;
    }

    /** Returns the engine family id from the payload. An engine-less payload has the {@code NONE} id. */
    public int getEngineType() {
        return payload == null ? VoidcraftEngineType.NONE.id() : VoidcraftNbt.readInt(payload, VoidcraftNbt.TAG_ENGINE);
    }

    /** Returns the number of engine covers. */
    public long getThrusterCount() {
        return payload == null ? 0L : Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_THRUSTERS));
    }

    /** Returns the frame tier from the payload. Zero represents a payload without frames. */
    public int getFrameTier() {
        return payload == null ? 0 : VoidcraftNbt.readInt(payload, VoidcraftNbt.TAG_FRAME_TIER);
    }

    /**
     * Returns travel energy use for one engine cover in EU per tick.
     *
     * <p>
     * Total travel burn is this value times the thruster count.
     */
    public long getTravelEnergyPerTick() {
        return VoidcraftCoverComponent.engineCoverOf(getEngineType())
            .map(VoidcraftCoverComponent::getTravelEnergyPerTick)
            .orElse(0L);
    }

    /**
     * Returns travel fuel use for one engine cover in mB per tick.
     *
     * <p>
     * Total travel burn is this value times the thruster count.
     */
    public long getTravelFuelPerTick() {
        return VoidcraftCoverComponent.engineCoverOf(getEngineType())
            .map(VoidcraftCoverComponent::getTravelFuelPerTick)
            .orElse(0L);
    }

    /**
     * Restores integrity up to the maximum.
     *
     * @param amount the integrity amount
     * @return true when integrity increased
     */
    public boolean repair(int amount) {
        if (amount <= 0) {
            return false;
        }
        long max = maxIntegrity();
        if (integrity >= max) {
            return false;
        }
        integrity = Math.min(max, integrity + amount);
        return true;
    }

    public String getName() {
        return name;
    }

    public double getSpeed() {
        return speed;
    }

    /** Returns the current leg speed. */
    public double getLegSpeed() {
        return speed * legSpeedFactor;
    }

    /** Returns the gateway transit boost for legs entering and leaving the system. */
    public int getTransitBoost() {
        return transitBoost;
    }

    /**
     * Sets the gateway transit boost.
     *
     * @param boost the boost with a minimum of one
     */
    public void setTransitBoost(int boost) {
        transitBoost = Math.max(1, boost);
    }

    /**
     * Sets the speed multiplier for the next leg.
     *
     * @param transit true for a transit leg
     */
    public void setTransitLeg(boolean transit) {
        legSpeedFactor = transit ? transitBoost : 1;
    }

    public long getMiningPower() {
        return miningPower;
    }

    public long getScanPower() {
        if (payload == null) {
            return 0L;
        }
        return VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_SCAN);
    }

    public long getConstructionPower() {
        if (payload == null) {
            return 0L;
        }
        return VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_CONSTRUCTION);
    }

    public long getStarlifterPower() {
        if (payload == null) {
            return 0L;
        }
        return VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_STARLIFTER);
    }

    public long getLogisticsPower() {
        if (payload == null) {
            return 0L;
        }
        return VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_LOGISTICS);
    }

    /** Returns remaining integrity in seconds. The entity is lost at zero integrity. */
    public long getIntegrity() {
        return integrity;
    }

    /** Returns maximum integrity from the payload. */
    public long maxIntegrity() {
        if (payload == null) {
            return 0L;
        }
        return Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_INTEGRITY));
    }

    /**
     * Advances the integrity countdown by one world tick.
     *
     * <p>
     * The countdown runs while the entity is in the USS.
     *
     * @param lossPerSecond integrity points lost per second
     * @return true when integrity reaches zero
     */
    public boolean tickIntegrity(int lossPerSecond) {
        if (integrity <= 0L) {
            return true;
        }
        if (integrityTimer > 0) {
            integrityTimer--;
        }
        if (integrityTimer <= 0) {
            integrityTimer = TICKS_PER_INTEGRITY;
            long loss = Math.max(1L, lossPerSecond);
            if (enginesFired) {
                loss += getHullWearPerSecond();
                enginesFired = false;
            }
            integrity -= loss;
        }
        return integrity <= 0L;
    }

    public USSShipState getState() {
        return state;
    }

    public int getTicksRemaining() {
        return ticksRemaining;
    }

    public int getLegTotal() {
        return legTotal;
    }

    public int getTicksInLeg() {
        return legTotal - ticksRemaining;
    }

    public boolean isLegActive() {
        return legActive;
    }

    public USSPosition getLegFrom() {
        return legFrom;
    }

    public USSPosition getDestination() {
        return destination;
    }

    public double getTravelDistance() {
        return travelDistance;
    }

    /** Returns the current position in fleet-anchor coordinates. */
    public USSPosition getPosition() {
        return position;
    }

    /**
     * Sets the position in fleet-anchor coordinates.
     *
     * @param position the new position, or null for zero
     */
    public void setPosition(USSPosition position) {
        this.position = (position == null) ? USSPosition.zero() : position;
    }

    /** Returns the monotonic leg counter. */
    public int getLegId() {
        return legId;
    }

    // region leg driver

    private int legWorkKind = USSWorkKind.TRAVEL;

    public int getLegWorkKind() {
        return legWorkKind;
    }

    public boolean isTraveling() {
        return legActive && !USSWorkKind.isWork(legWorkKind);
    }

    /**
     * Arms a new leg.
     *
     * <p>
     * A zero duration completes on the next consumption.
     *
     * @param state    the leg state
     * @param from     the start point
     * @param to       the endpoint
     * @param ticks    the duration in ticks
     * @param distance the distance in blocks
     * @param workKind the work kind
     */
    public void startLeg(USSShipState state, USSPosition from, USSPosition to, int ticks, double distance,
        int workKind) {
        this.state = state;
        USSPosition f = (from == null) ? USSPosition.zero() : from;
        this.legFrom = f;
        this.position = f;
        this.destination = to;
        this.travelDistance = Math.max(0.0, distance);
        this.ticksRemaining = Math.max(0, ticks);
        this.legTotal = Math.max(0, ticks);
        this.legActive = true;
        this.legDone = false;
        this.legId++;
        this.legWorkKind = workKind;
    }

    /**
     * Counts the armed leg down by one tick.
     */
    public void tickLeg() {
        if (!legActive || legDone) {
            return;
        }
        if (ticksRemaining > 0) {
            ticksRemaining--;
        }
        if (ticksRemaining <= 0) {
            legDone = true;
        }
    }

    public boolean isLegComplete() {
        return legActive && legDone;
    }

    /**
     * Consumes the completed leg and moves the ship to the endpoint.
     */
    public void clearLegComplete() {
        legDone = false;
        legActive = false;
        if (destination != null) {
            position = destination;
        }
    }

    /**
     * Stops the program and leaves the ship hovering.
     *
     * <p>
     * Any active leg is abandoned.
     */
    public void hold() {
        state = USSShipState.HOVERING;
        legActive = false;
        legDone = false;
    }

    // endregion

    /** Returns cargo supplied on work completion. */
    public NBTTagCompound getCargo() {
        return cargo;
    }

    /**
     * Sets the cargo supplied on work completion.
     *
     * @param cargo the cargo, or null
     */
    public void setCargo(NBTTagCompound cargo) {
        this.cargo = cargo;
    }

    /** Returns the internal cargo container, or null before initialization. */
    public CargoHold getHold() {
        return hold;
    }

    /**
     * Sets the internal cargo container.
     *
     * @param hold the container, or null for an empty container
     */
    public void setHold(CargoHold hold) {
        this.hold = hold;
    }

    /** Returns cargo capacity in container units from the payload. */
    public long cargoCapacity() {
        return holdCapacityFor(payload);
    }

    /**
     * Returns cargo capacity for a ship payload.
     *
     * <p>
     * The {@code vc_cargo} payload stat is multiplied by {@link #CARGO_UNIT_MULTIPLIER}.
     *
     * @param payload the ship item NBT, or null
     * @return the capacity, or zero for a null payload
     */
    public static long holdCapacityFor(NBTTagCompound payload) {
        if (payload == null) {
            return 0L;
        }
        return VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_CARGO) * CARGO_UNIT_MULTIPLIER;
    }

    /**
     * Initializes an empty cargo container when one is absent.
     *
     * <p>
     * Finished bases use this path because gateway loading is absent.
     */
    public void initializeHold() {
        if (hold == null) {
            hold = CargoHold.of(cargoCapacity());
        }
    }

    /** Returns the ship item NBT from launch. */
    public NBTTagCompound getPayload() {
        return payload;
    }

    /** Returns the gateway world position, or null. */
    public int[] getGatewayPos() {
        return gatewayPos;
    }

    /** Returns the storage bay world position, or null. */
    public int[] getBayPos() {
        return bayPos;
    }

    // region NBT

    /**
     * Serializes the full ship state.
     *
     * <p>
     * Pilot state is nested separately by the MTE.
     *
     * @return the ship NBT
     */
    public NBTTagCompound writeToNBT() {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setString(TAG_UUID, uuid);
        nbt.setString(TAG_FLIGHT_ID, flightId);
        nbt.setString(TAG_NAME, name);
        nbt.setDouble(TAG_SPEED, speed);
        nbt.setLong(TAG_MINING, miningPower);
        nbt.setLong(TAG_INTEGRITY, integrity);
        nbt.setInteger(TAG_INTEG_TICKS, integrityTimer);
        nbt.setInteger(TAG_TRANSIT_BOOST, transitBoost);
        nbt.setInteger(TAG_LEG_SPEED_FACTOR, legSpeedFactor);
        nbt.setInteger(TAG_STATE, state.getId());
        nbt.setInteger(TAG_TICKS, ticksRemaining);
        nbt.setInteger(TAG_LEG, legTotal);
        nbt.setBoolean(TAG_LEG_ACTIVE, legActive);
        nbt.setBoolean(TAG_LEG_DONE, legDone);
        nbt.setInteger(TAG_LEG_ID, legId);
        nbt.setInteger(TAG_LEG_WORK_KIND, legWorkKind);
        nbt.setBoolean(TAG_BODY_STATIC, bodyStatic);
        if (legFrom != null) {
            NBTTagCompound fromTag = new NBTTagCompound();
            legFrom.writeToNBT(fromTag);
            nbt.setTag(TAG_LEG_FROM, fromTag);
        }
        nbt.setDouble(TAG_TDIST, travelDistance);
        if (destination != null) {
            NBTTagCompound destTag = new NBTTagCompound();
            destination.writeToNBT(destTag);
            nbt.setTag(TAG_DEST, destTag);
        }
        if (position != null) {
            NBTTagCompound posTag = new NBTTagCompound();
            position.writeToNBT(posTag);
            nbt.setTag(TAG_POS, posTag);
        }
        if (cargo != null) {
            nbt.setTag(TAG_CARGO, cargo);
        }
        if (hold != null) {
            NBTTagCompound holdTag = new NBTTagCompound();
            hold.writeToNBT(holdTag);
            nbt.setTag(TAG_HOLD, holdTag);
        }
        if (payload != null) {
            nbt.setTag(TAG_PAYLOAD, payload);
        }
        if (gatewayPos != null) {
            nbt.setIntArray(TAG_GATEWAY, gatewayPos);
        }
        if (bayPos != null) {
            nbt.setIntArray(TAG_BAY, bayPos);
        }
        if (anchor != null) {
            NBTTagCompound anchorTag = new NBTTagCompound();
            anchor.writeToNBT(anchorTag);
            nbt.setTag(TAG_ANCHOR, anchorTag);
        }
        nbt.setLong(TAG_ENERGY, energy);
        nbt.setLong(TAG_FUEL_LEVEL, fuel);
        nbt.setInteger(TAG_SEED, seed);
        nbt.setInteger(TAG_TARGET, targetPlanet);
        return nbt;
    }

    /**
     * Restores a ship from NBT.
     *
     * @param nbt the tag written by writeToNBT
     * @return the restored ship, or null for missing required keys
     */
    public static VoidcraftActiveShip readFromNBT(NBTTagCompound nbt) {
        if (nbt == null || !nbt.hasKey(TAG_UUID) || !nbt.hasKey(TAG_STATE)) {
            return null;
        }
        USSShipState state = USSShipState.byId(nbt.getInteger(TAG_STATE));
        if (state == null || state == USSShipState.DOCKED) {
            return null;
        }
        NBTTagCompound cargo = nbt.hasKey(TAG_CARGO) ? nbt.getCompoundTag(TAG_CARGO) : null;
        NBTTagCompound payload = nbt.hasKey(TAG_PAYLOAD) ? nbt.getCompoundTag(TAG_PAYLOAD) : null;
        int[] gatewayPos = nbt.hasKey(TAG_GATEWAY) && nbt.getIntArray(TAG_GATEWAY).length == 3
            ? nbt.getIntArray(TAG_GATEWAY)
            : null;
        int[] bayPos = nbt.hasKey(TAG_BAY) && nbt.getIntArray(TAG_BAY).length == 3 ? nbt.getIntArray(TAG_BAY) : null;
        int seed = nbt.hasKey(TAG_SEED) ? nbt.getInteger(TAG_SEED) : 0;
        int targetPlanet = nbt.hasKey(TAG_TARGET) ? nbt.getInteger(TAG_TARGET) : -1;
        VoidcraftActiveShip ship = new VoidcraftActiveShip(
            nbt.getString(TAG_UUID),
            nbt.getString(TAG_NAME),
            nbt.getDouble(TAG_SPEED),
            nbt.getLong(TAG_MINING),
            payload,
            gatewayPos,
            bayPos,
            seed);
        ship.state = state;
        if (nbt.hasKey(TAG_FLIGHT_ID) && !nbt.getString(TAG_FLIGHT_ID)
            .isEmpty()) {
            ship.flightId = nbt.getString(TAG_FLIGHT_ID);
        }
        ship.targetPlanet = targetPlanet;
        ship.integrity = nbt.hasKey(TAG_INTEGRITY) ? Math.max(0L, nbt.getLong(TAG_INTEGRITY)) : ship.maxIntegrity();
        ship.integrityTimer = nbt.hasKey(TAG_INTEG_TICKS) ? Math.max(1, nbt.getInteger(TAG_INTEG_TICKS))
            : TICKS_PER_INTEGRITY;
        ship.transitBoost = Math.max(1, nbt.getInteger(TAG_TRANSIT_BOOST));
        ship.legSpeedFactor = Math.max(1, nbt.getInteger(TAG_LEG_SPEED_FACTOR));
        ship.ticksRemaining = nbt.getInteger(TAG_TICKS);
        ship.legTotal = nbt.hasKey(TAG_LEG) ? nbt.getInteger(TAG_LEG) : ship.ticksRemaining;
        ship.legActive = nbt.hasKey(TAG_LEG_ACTIVE) && nbt.getBoolean(TAG_LEG_ACTIVE);
        ship.legDone = nbt.hasKey(TAG_LEG_DONE) && nbt.getBoolean(TAG_LEG_DONE);
        ship.legId = nbt.hasKey(TAG_LEG_ID) ? nbt.getInteger(TAG_LEG_ID) : 0;
        ship.legWorkKind = nbt.hasKey(TAG_LEG_WORK_KIND) ? nbt.getInteger(TAG_LEG_WORK_KIND) : USSWorkKind.TRAVEL;
        ship.bodyStatic = nbt.hasKey(TAG_BODY_STATIC) && nbt.getBoolean(TAG_BODY_STATIC);
        ship.travelDistance = nbt.hasKey(TAG_TDIST) ? nbt.getDouble(TAG_TDIST) : 0.0;
        if (nbt.hasKey(TAG_LEG_FROM)) {
            ship.legFrom = USSPosition.readFromNBT(nbt.getCompoundTag(TAG_LEG_FROM));
        }
        if (nbt.hasKey(TAG_DEST)) {
            ship.destination = USSPosition.readFromNBT(nbt.getCompoundTag(TAG_DEST));
        }
        if (nbt.hasKey(TAG_POS)) {
            ship.position = USSPosition.readFromNBT(nbt.getCompoundTag(TAG_POS));
        }
        if (ship.position == null) {
            ship.position = (ship.legFrom != null) ? ship.legFrom : USSPosition.zero();
        }
        ship.setCargo(cargo);
        if (nbt.hasKey(TAG_HOLD)) {
            ship.setHold(CargoHold.readFromNBT(nbt.getCompoundTag(TAG_HOLD)));
        }
        if (nbt.hasKey(TAG_ANCHOR)) {
            ship.anchor = USSBaseAnchor.readFromNBT(nbt.getCompoundTag(TAG_ANCHOR));
        }
        if (nbt.hasKey(TAG_ENERGY)) {
            ship.energy = Math.max(0L, Math.min(ship.energyCapacity, nbt.getLong(TAG_ENERGY)));
        }
        if (nbt.hasKey(TAG_FUEL_LEVEL)) {
            ship.fuel = Math.max(0L, Math.min(ship.fuelCapacity, nbt.getLong(TAG_FUEL_LEVEL)));
        }
        return ship;
    }

    // endregion

    @Override
    public String toString() {
        return "VoidcraftActiveShip[" + name
            + (anchor != null ? " @ " + anchor : "")
            + " "
            + state
            + " ticks="
            + ticksRemaining
            + "/"
            + legTotal
            + " leg#"
            + legId
            + " pos="
            + position
            + " integrity="
            + integrity
            + " energy="
            + energy
            + "/"
            + energyCapacity
            + " fuel="
            + fuel
            + "/"
            + fuelCapacity
            + " cargo="
            + (cargo == null ? "none" : "yes")
            + "]";
    }
}
