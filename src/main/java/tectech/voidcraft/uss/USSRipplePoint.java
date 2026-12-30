package tectech.voidcraft.uss;

/**
 * A scannable point belongs to a solar system's spacetime-ripple field.
 *
 * <p>
 * The field is a uniformly spaced {@code 7×7×7} grid with 343 points. Each point has a position in fleet-anchor
 * coordinates through {@link USSPosition}. The shell index is selected from the grid cell through {@link USSRipples}. A
 * point starts HIDDEN. An Explorer scans the point, and a ripple is revealed by the scan. Scanned ripple points render
 * as pulsating dark-blue transparent triangles on the client.
 *
 * <p>
 * The point is immutable and bare-JVM safe.
 *
 * @see USSRippleField
 * @see USSRipples
 */
public final class USSRipplePoint {

    /** The field's index of this point (0..342, stable within a system). */
    private final int index;

    /** The point's X cell of the 7×7×7 grid (0..6). */
    private final int gridX;
    /** The point's Y cell of the 7×7×7 grid (0..6). */
    private final int gridY;
    /** The point's Z cell of the 7×7×7 grid (0..6). */
    private final int gridZ;

    /** The fleet-anchor position is on one of three shells. */
    private final USSPosition position;

    /** The ripple flag is fixed at system creation and is a pure function of star and seed. */
    private final boolean ripple;

    /** The shell this point sits on (0 = innermost … {@code NUM_SHELLS-1} = outermost), for the client render. */
    private final int shell;

    public USSRipplePoint(int index, int gridX, int gridY, int gridZ, USSPosition position, boolean ripple, int shell) {
        this.index = index;
        this.gridX = gridX;
        this.gridY = gridY;
        this.gridZ = gridZ;
        this.position = position;
        this.ripple = ripple;
        this.shell = shell;
    }

    /**
     * @return the field index (0..342)
     */
    public int getIndex() {
        return index;
    }

    public int getGridX() {
        return gridX;
    }

    public int getGridY() {
        return gridY;
    }

    public int getGridZ() {
        return gridZ;
    }

    /**
     * @return the point's position in the solar system (fleet-anchor blocks, never null)
     */
    public USSPosition getPosition() {
        return position;
    }

    /**
     * @return true if this point is a spacetime ripple
     */
    public boolean isRipple() {
        return ripple;
    }

    /**
     * @return the shell index this point sits on (0 = innermost … outermost)
     */
    public int getShell() {
        return shell;
    }

    @Override
    public String toString() {
        return "USSRipplePoint[" + index
            + " @ grid("
            + gridX
            + ","
            + gridY
            + ","
            + gridZ
            + ") shell="
            + shell
            + (ripple ? " RIPPLE" : "")
            + " "
            + position
            + "]";
    }
}
