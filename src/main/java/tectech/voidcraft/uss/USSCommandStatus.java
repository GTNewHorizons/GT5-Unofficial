package tectech.voidcraft.uss;

/** A command handler returns a {@link USSCommandStatus}. */
public enum USSCommandStatus {

    /**
     * The command is active, and the executor polls {@link USSCommandHandler#tick}. MOVE, WORK, and WAIT use this
     * status.
     */
    RUNNING(0),
    /** The command finished, and the executor advances to the next node. */
    DONE(1),
    /** The command failed, and the executor logs the failure and skips the instruction. */
    FAILED(2),
    /** The command stops the program immediately, and the ship remains at the current position. */
    STOP(3);

    private final int id;

    USSCommandStatus(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public static USSCommandStatus byId(int id) {
        for (USSCommandStatus status : values()) {
            if (status.id == id) return status;
        }
        return null;
    }
}
