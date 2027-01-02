package tectech.voidcraft.uss;

/** Command capability bits are derived from ship stats or controller covers. */
public final class USSCapabilities {

    public static final int MOVE = 1;
    public static final int MINE = 2;
    public static final int SCAN = 4;
    public static final int SIPHON = 8;
    public static final int CONSTRUCT = 16;
    public static final int REPAIR = 32;
    public static final int LOGISTICS = 64;
    public static final int STABILIZE = 128;

    /** Every capability. */
    public static final int ALL = MOVE | MINE | SCAN | SIPHON | CONSTRUCT | REPAIR | LOGISTICS | STABILIZE;

    private final int bits;

    private USSCapabilities(int bits) {
        this.bits = bits & ALL;
    }

    /**
     * @param bits arbitrary bit set (masked to {@link #ALL}).
     */
    public static USSCapabilities of(int bits) {
        return new USSCapabilities(bits);
    }

    /** No command at all (only the always-available flow commands). */
    public static USSCapabilities empty() {
        return new USSCapabilities(0);
    }

    public static USSCapabilities universal() {
        return new USSCapabilities(ALL);
    }

    public int bits() {
        return bits;
    }

    public boolean isMove() {
        return (bits & MOVE) != 0;
    }

    public boolean isMine() {
        return (bits & MINE) != 0;
    }

    public boolean isScan() {
        return (bits & SCAN) != 0;
    }

    public boolean isSiphon() {
        return (bits & SIPHON) != 0;
    }

    public boolean isConstruct() {
        return (bits & CONSTRUCT) != 0;
    }

    public boolean isRepair() {
        return (bits & REPAIR) != 0;
    }

    public boolean isLogistics() {
        return (bits & LOGISTICS) != 0;
    }

    public boolean isStabilize() {
        return (bits & STABILIZE) != 0;
    }

    public boolean has(int bit) {
        return (bits & bit) != 0;
    }

    public boolean allowsCommand(int commandId) {
        switch (commandId) {
            case USSCommand.MOVE:
                return isMove();
            case USSCommand.MINE:
                return isMine();
            case USSCommand.SCAN:
                return isScan();
            case USSCommand.SIPHON:
                return isSiphon();
            case USSCommand.CONSTRUCT:
                return isConstruct();
            case USSCommand.REPAIR:
                return isRepair();
            case USSCommand.SEND:
            case USSCommand.TAKE:
                return isLogistics();
            case USSCommand.STABILIZE:
                return isStabilize();
            default:
                return true;
        }
    }

    public static int presetRequirement(String preset) {
        if (preset == null) {
            return 0;
        }
        switch (preset) {
            case "miner":
                return MINE;
            case "starlifter":
                return SIPHON;
            case "explorer":
                return SCAN;
            case "constructor":
                return CONSTRUCT;
            case "stabilizer":
                return STABILIZE;
            default:
                return 0;
        }
    }

    public boolean allowsPreset(String preset) {
        int required = presetRequirement(preset);
        return required == 0 || has(required);
    }

    @Override
    public String toString() {
        return "USSCapabilities[" + bits + "]";
    }
}
