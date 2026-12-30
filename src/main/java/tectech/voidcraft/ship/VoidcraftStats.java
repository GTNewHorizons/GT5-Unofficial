package tectech.voidcraft.ship;

/**
 * {@link VoidcraftStats} is the immutable stat block of a digitized Voidcraft. The stat block is produced by
 * {@link VoidcraftBlueprint} from the component and cover grid.
 *
 * <p>
 * Thrust is a single scalar value summed from back-facing engine covers. Exhaust is out the rear on the assembler side.
 * The nose is the far end on grid positive Z. Engines aimed elsewhere do not contribute to thrust. The engine direction
 * is not part of the thrust value.
 *
 * <p>
 * Speed is derived from thrust and mass as {@code max(0, thrust / mass)}. The ratio is unclamped. The Field Drive speed
 * is {@code thrust / FIELD_REFERENCE_MASS} and does not use mass. The Light Sail speed is this value at a starlight
 * factor of 1 and is scaled in the current system. Travel time is distance divided by this ratio. The result is clamped
 * from 20 to 600 ticks by {@code USSConstants.travelTicks(distance, speed)}. The leg is shorter for a higher
 * thrust-to-mass ratio or a closer destination.
 *
 * <p>
 * The integrity value is the frame tier base value plus a per-face term. The bonus {@code FRAME_FACE_INTEGRITY_BONUS}
 * is added when a frame side is joined to another frame. The penalty {@code FRAME_FACE_INTEGRITY_PENALTY} is removed
 * when a side is exposed to air. A controller-facing or multiblock-facing side does not contribute to integrity. The
 * ship cannot be digitized with total integrity less than or equal to 0, and validation raises
 * {@code voidcraft_integrity_too_low}.
 *
 * <p>
 * {@code engineType} is the single engine family allowed for the ship. The engine family is enforced during validation.
 * {@code thrusterCount} is the number of engine covers of that family. The per-thruster fuel and energy draws of travel
 * legs are based on {@code thrusterCount}. {@code fuelCapacity} is the total Fuel Storage capacity in mB.
 */
public final class VoidcraftStats {

    public final long mass;
    /** The single thrust value summed from back-facing engine covers of all four families. */
    public final long thrust;
    /** The derived speed as the unclamped thrust-to-mass ratio, {@code max(0, thrust / mass)}. */
    public final double speed;
    public final long cargoSlots;
    public final long miningPower;
    public final long scanPower;
    public final long constructionPower;
    public final long starlifterPower;
    /**
     * The logistics power from Cargo Drone Bay covers. One cargo unit is transferred per second for each logistics
     * power for SEND and TAKE.
     */
    public final long logisticsPower;
    public final long energyBuffer;
    public final long energyDraw;
    /** The flat energy generated per game tick by reactors. The value is 0 for a plain ship. */
    public final long energyGen;
    /** Starlight-scaled generation at a factor of 1 (Solar Panels, Stellar Concentrators). */
    public final long starlightGen;
    /** Dyson-scaled generation at a full swarm (Dyson Receivers). */
    public final long dysonGen;
    /** Remnant-scaled generation at a factor of 1 (Hawking Collectors). */
    public final long remnantGen;
    public final long integrity;
    /** Fuel tank capacity in mB (sum of the Fuel Storage covers). */
    public final long fuelCapacity;
    /** The single engine family id, or the NONE id when the ship has zero engines. */
    public final int engineType;
    /**
     * The number of engine covers in the ship engine family. The count is used for per-thruster travel draws.
     */
    public final long thrusterCount;
    /** The common frame tier enforced by validation, or 0 when the ship has zero frames. */
    public final int frameTier;

    public VoidcraftStats(long mass, long thrust, long cargoSlots, long miningPower, long scanPower,
        long constructionPower, long starlifterPower, long logisticsPower, long energyBuffer, long energyDraw,
        long energyGen, long starlightGen, long dysonGen, long remnantGen, long integrity, long fuelCapacity,
        int engineType, long thrusterCount, int frameTier) {
        this.mass = mass;
        this.thrust = thrust;
        this.speed = speedFor(thrust, mass, engineType);
        this.starlightGen = starlightGen;
        this.dysonGen = dysonGen;
        this.remnantGen = remnantGen;
        this.cargoSlots = cargoSlots;
        this.miningPower = miningPower;
        this.scanPower = scanPower;
        this.constructionPower = constructionPower;
        this.starlifterPower = starlifterPower;
        this.logisticsPower = logisticsPower;
        this.energyBuffer = energyBuffer;
        this.energyDraw = energyDraw;
        this.energyGen = energyGen;
        this.integrity = integrity;
        this.fuelCapacity = fuelCapacity;
        this.engineType = engineType;
        this.thrusterCount = thrusterCount;
        this.frameTier = frameTier;
    }

    /**
     * Returns speed as {@code max(0, thrust / mass)}. The ratio is clamped at 0 but not at 1. A strong engine load is
     * allowed to exceed the reference scale. The travel time is bounded to the 20 to 600 tick window by
     * {@link tectech.voidcraft.uss.USSConstants#travelTicks(double, double)}.
     *
     * @param thrust total thrust from back-facing engines
     * @param mass   total mass
     * @return the speed, {@code max(0, thrust / mass)}
     */
    public static double speedFor(long thrust, long mass) {
        if (mass <= 0) {
            return 0.0;
        }
        return Math.max(0.0, (double) thrust / (double) mass);
    }

    /**
     * Returns the speed for an engine family. The Field Drive speed is {@code thrust / FIELD_REFERENCE_MASS} and does
     * not use mass. The speed for other engine families is given by {@link #speedFor(long, long)}.
     *
     * @param thrust       total thrust from back-facing engines
     * @param mass         total mass
     * @param engineTypeId the ship engine family from {@link VoidcraftEngineType#id()}
     * @return the non-negative speed
     */
    public static double speedFor(long thrust, long mass, int engineTypeId) {
        if (VoidcraftEngineType.byId(engineTypeId)
            .isMassIndependent()) {
            return mass <= 0 ? 0.0 : Math.max(0.0, (double) thrust / (double) VoidcraftEngineType.FIELD_REFERENCE_MASS);
        }
        return speedFor(thrust, mass);
    }

    @Override
    public String toString() {
        return "VoidcraftStats[mass=" + mass
            + ", thrust="
            + thrust
            + ", speed="
            + speed
            + ", cargo="
            + cargoSlots
            + ", mining="
            + miningPower
            + ", scan="
            + scanPower
            + ", construction="
            + constructionPower
            + ", starlifter="
            + starlifterPower
            + ", logistics="
            + logisticsPower
            + ", buffer="
            + energyBuffer
            + ", draw="
            + energyDraw
            + ", gen="
            + energyGen
            + ", starlightGen="
            + starlightGen
            + ", dysonGen="
            + dysonGen
            + ", remnantGen="
            + remnantGen
            + ", integrity="
            + integrity
            + ", fuel="
            + fuelCapacity
            + ", engine="
            + engineType
            + ", thrusters="
            + thrusterCount
            + ", frameTier="
            + frameTier
            + "]";
    }
}
