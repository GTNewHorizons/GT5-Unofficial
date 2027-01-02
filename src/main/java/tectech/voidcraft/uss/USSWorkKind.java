package tectech.voidcraft.uss;

/** USSWorkKind defines the kind of a ship's active leg. */
public final class USSWorkKind {

    /** A travel leg (MOVE): OUTBOUND / RETURNING, no work side-effect. */
    public static final int TRAVEL = 0;
    /** Mine the current target planet (the Miner's work leg). */
    public static final int MINE = 1;
    /** Scan the current ripple point (the Explorer's work leg: the yield is the reveal). */
    public static final int SCAN = 2;
    /** Siphon the star (the Starlifter's work leg: the yield is the star cargo). */
    public static final int SIPHON = 3;
    public static final int STABILIZE = 4;

    private USSWorkKind() {}

    public static boolean isWork(int kind) {
        return kind >= MINE && kind <= SIPHON;
    }

    public static int fromCommand(int commandId) {
        switch (commandId) {
            case USSCommand.MINE:
                return MINE;
            case USSCommand.SCAN:
                return SCAN;
            case USSCommand.SIPHON:
                return SIPHON;
            default:
                return TRAVEL;
        }
    }

    public static String name(int kind) {
        switch (kind) {
            case MINE:
                return "MINE";
            case SCAN:
                return "SCAN";
            case SIPHON:
                return "SIPHON";
            default:
                return "WORK";
        }
    }
}
