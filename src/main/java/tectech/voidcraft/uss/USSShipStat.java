package tectech.voidcraft.uss;

/**
 * Defines the ship stats exposed to program conditions.
 *
 * <p>
 * Each stat is a named string value read at resolution time. Conditions compare strings, with numeric comparison for
 * the LT and GT operators.
 *
 * <p>
 * Each new stat adds one registry entry without changing the program format. The game-side context resolves ids to live
 * values, and tests use a fake context.
 */
public enum USSShipStat {

    /** The cargo units in use are returned as a string. */
    CARGO_USED(0),
    /** The free cargo units are returned as a string. */
    CARGO_FREE(1),
    /** The cargo full state is returned as "1" or "0". */
    CARGO_FULL(2),
    /** The current ship state name is returned as a string. */
    STATE(3),
    /** The current or last target name is returned as a string. */
    TARGET(4),
    /** The current position X coordinate is returned as a string. */
    POSITION_X(5),
    /** The current position Y coordinate is returned as a string. */
    POSITION_Y(6),
    /** The current position Z coordinate is returned as a string. */
    POSITION_Z(7),
    /** The blocks to the current leg destination are returned as a string. */
    DIST_TO_TARGET(8),
    /** The ship speed is returned as a string. */
    SPEED(9),
    /** The ticks in the current leg are returned as a string. */
    TICKS_IN_LEG(10),
    /** The unscanned ripple point count is returned as a string. */
    RIPPLES_UNSCANNED(11),
    /** The logistics power is returned as a string. One power unit transfers one cargo unit per second. */
    LOGISTICS_POWER(12),
    /** The remaining integrity is returned as a string and limits the flight time. */
    INTEGRITY(13);

    private final int id;

    USSShipStat(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public static USSShipStat byId(int id) {
        for (USSShipStat stat : values()) {
            if (stat.id == id) return stat;
        }
        return null;
    }
}
