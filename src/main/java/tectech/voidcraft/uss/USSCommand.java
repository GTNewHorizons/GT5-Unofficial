package tectech.voidcraft.uss;

/**
 * Stable ids are assigned to built-in Voidcraft commands.
 *
 * <p>
 * Command ids are referenced by programs through {@link USSNode#command(int, net.minecraft.nbt.NBTTagCompound)}. The
 * command registry is a Phase B mapping from ids to handlers. One handler and one id are required for a new command,
 * and the program format remains unchanged.
 */
public final class USSCommand {

    /** The highest built-in command id is used to size GUI stat-line arrays. */
    public static final int MAX_ID = 12;

    /**
     * A target and hover destination are defined by the MOVE command. The {@code target} parameter accepts STAR,
     * PLANET, NEAREST_PLANET, RANDOM_PLANET, RIPPLE, RIPPLE_UNSCANNED, SHIP, or HOME through
     * {@link USSProgramDefaults}. An optional {@code index} is used for PLANET, RIPPLE, or SHIP.
     */
    public static final int MOVE = 0;
    /**
     * A work leg of kind {@link USSWorkKind#MINE} is used to mine the current target planet with ship mining power.
     */
    public static final int MINE = 1;
    /**
     * The WRITE command writes a string into the USS variable space. The {@code value} parameter is a string, and
     * {@code slot} is an index from 0 to 255.
     */
    public static final int WRITE = 2;
    /**
     * One USS variable slot is copied into another by the READ command. The {@code from} and {@code to} parameters are
     * indices from 0 to 255.
     */
    public static final int READ = 3;
    /**
     * A wait of the requested tick count is performed by the WAIT command. The {@code ticks} parameter defines the
     * duration.
     */
    public static final int WAIT = 4;
    /** Program termination and a stationary ship are defined by the STOP command. */
    public static final int STOP = 5;
    /**
     * A Voidbase is built at the current hover point by the CONSTRUCT command. A constructor with a Voidbase blueprint
     * reaches the target and builds or fills the construction site. The {@code target} parameter accepts STAR, PLANET,
     * or RIPPLE, with {@code index} for PLANET or RIPPLE. The base is spawned by a completed site.
     */
    public static final int CONSTRUCT = 6;
    /**
     * Integrity is restored over time by the REPAIR command using the executor energy buffer. The command is used at a
     * Voidbase anchor to restore integrity time or repair a fleet member at the station. SKIP is returned for a
     * Voidcraft because a repair bay is a station capability. A
     * {@link tectech.voidcraft.ship.VoidcraftCoverComponent#REPAIR_BAY} cover is required. Each second of repair
     * restores one integrity at the repair draw. The optional {@code target} parameter accepts an empty value or
     * {@code SELF} for the executing entity, a fleet index, or a fleet name. Fleet resolution uses the same pattern and
     * shared-location rule as SEND and TAKE.
     */
    public static final int REPAIR = 7;
    /**
     * A work leg of kind {@link USSWorkKind#SCAN} is used to scan the current ripple point with ship scan power. The
     * yield is a ripple reveal.
     */
    public static final int SCAN = 8;
    /**
     * A work leg of kind {@link USSWorkKind#SIPHON} is used to siphon the star with ship starlifter power. The yield is
     * star cargo.
     */
    public static final int SIPHON = 9;
    /**
     * Cargo is sent from the source ship to the target ship by the SEND command. The transfer always succeeds. The
     * {@code amount} parameter uses units with -1 for ALL, {@code filter} uses a material name with * for all
     * materials, and {@code target} accepts a fleet index or ship name. The shared LOCATION is a planet orbit, the
     * star, a ripple site, or a ship position. Both ships are settled at the shared LOCATION. The rate is one cargo
     * unit per second for each logistics power.
     */
    public static final int SEND = 10;
    /**
     * Cargo is taken from the target ship into the source ship by the TAKE command. Parameters, shared-location rules,
     * and logistics-power rate match SEND, and the transfer always succeeds.
     */
    public static final int TAKE = 11;
    /**
     * A fixed-duration Hyperdimensional Stabilization Matrix window is run by the STABILIZE command for a Voidbase. The
     * side effect is polled by the base directly. The {@code ticks} parameter defines the window length, with 0 or an
     * absent value producing a no-op. The per-tick matrix draw is paid from the base energy buffer, and a shortfall
     * stalls the window. One Field Generator is consumed per interval from the base inventory. The expiry WEIGHT is the
     * tier of the last Field Generator consumed. A STABILIZATION_MATRIX in the base blueprint, a revealed ripple
     * anchor, a fully built Continuum Stabilizer, and an onboard Field Generator are required for eligibility.
     */
    public static final int STABILIZE = 12;

    private USSCommand() {}

    /**
     * The block label is rendered for a command id in the program view. An unknown id uses {@code CMD<id>} as a
     * fallback.
     */
    public static String label(int commandId) {
        switch (commandId) {
            case MOVE:
                return "MOVE";
            case MINE:
                return "MINE";
            case WRITE:
                return "WRITE";
            case READ:
                return "READ";
            case WAIT:
                return "WAIT";
            case STOP:
                return "STOP";
            case CONSTRUCT:
                return "CONSTRUCT";
            case REPAIR:
                return "REPAIR";
            case SCAN:
                return "SCAN";
            case SIPHON:
                return "SIPHON";
            case SEND:
                return "SEND";
            case TAKE:
                return "TAKE";
            case STABILIZE:
                return "STABILIZE";
            default:
                return "CMD" + commandId;
        }
    }
}
