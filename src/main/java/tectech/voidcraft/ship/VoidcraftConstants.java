package tectech.voidcraft.ship;

/** Balance and format constants for the Voidcraft system. All tunable numbers live here. */
public final class VoidcraftConstants {

    /** Minimum number of parts in a digitizable Voidcraft: controller, frame, and at least one cover. */
    public static final int MIN_COMPONENT_COUNT = 3;

    /** Maximum width of a Voidcraft in blocks. */
    public static final int MAX_DIM_X = 5;
    /** Maximum height of a Voidcraft in blocks. */
    public static final int MAX_DIM_Y = 5;
    /** Maximum depth of a Voidcraft in blocks. */
    public static final int MAX_DIM_Z = 10;

    /** Maximum number of cells in a Voidcraft grid. */
    public static final int MAX_CELLS = MAX_DIM_X * MAX_DIM_Y * MAX_DIM_Z;

    /** Maximum grid dimension of a Voidbase in blocks. */
    public static final int MAX_BASE_DIM = 15;

    /** Maximum cell count of a Voidbase (15³ = 3375). */
    public static final int MAX_BASE_CELLS = MAX_BASE_DIM * MAX_BASE_DIM * MAX_BASE_DIM;

    // region Frame integrity (per-face model)

    /** Integrity gained per frame side in contact with another frame side. */
    public static final long FRAME_FACE_INTEGRITY_BONUS = 4L;

    /** Integrity lost per frame side exposed to air. */
    public static final long FRAME_FACE_INTEGRITY_PENALTY = 2L;

    // endregion

    // region Assembler digitization cost

    /** EU consumed per digitized component block. */
    public static final long DIGITIZE_EU_PER_CELL = 500_000L;

    /** Ticks per component block for the digitization process (progress duration). */
    public static final int DIGITIZE_TICKS_PER_CELL = 8;

    /** Minimum digitization duration in ticks. */
    public static final int DIGITIZE_MIN_TICKS = 400;

    // endregion

    /** NBT payload format version, bumped on any incompatible ItemVoidcraft NBT change. */
    public static final int NBT_FORMAT_VERSION = 3;

    private VoidcraftConstants() {
        throw new AssertionError("Constants class");
    }
}
