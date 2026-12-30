package tectech.voidcraft.uss;

/**
 * Defines the flight states of a ship in the Unstable Solar System.
 *
 * <p>
 * The legs are determined by the ship program. OUTBOUND is travel toward a body, MINING is work at a body, RETURNING is
 * travel home, and HOVERING is the in-place state after the program ends.
 *
 * <p>
 * Integrity is set to the ship maximum when the ship enters the USS and decreases by 1 per second.
 *
 * <p>
 * At 0 integrity the ship is lost and the cargo is discarded.
 *
 * <p>
 * The ship returns to the gateway with maximum integrity when the program ends before the limit expires.
 *
 * <p>
 * The state is persisted as a stable id in NBT.
 */
public enum USSShipState {

    OUTBOUND(0, "tt.voidcraft.ship.state.outbound"),
    MINING(1, "tt.voidcraft.ship.state.mining"),
    RETURNING(2, "tt.voidcraft.ship.state.returning"),
    /** The ship is docked in the gateway and is not in flight. */
    DOCKED(3, "tt.voidcraft.ship.state.docked"),
    /**
     * The ship is in place after the program ends or stops.
     *
     * <p>
     * The ship does not return home automatically at program end. The client renders the ship at the last body.
     */
    HOVERING(4, "tt.voidcraft.ship.state.hovering");

    private final int id;
    private final String langKey;

    USSShipState(int id, String langKey) {
        this.id = id;
        this.langKey = langKey;
    }

    public int getId() {
        return id;
    }

    public String getLangKey() {
        return langKey;
    }

    /**
     * @param id persisted state id.
     * @return the matching state, or null when the id is unknown (corrupt NBT).
     */
    public static USSShipState byId(int id) {
        for (USSShipState state : values()) {
            if (state.id == id) return state;
        }
        return null;
    }
}
