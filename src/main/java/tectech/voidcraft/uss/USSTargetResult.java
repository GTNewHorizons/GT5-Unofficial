package tectech.voidcraft.uss;

/**
 * A destination point and a body descriptor are stored in a resolved MOVE target. The body descriptor is a planet
 * index, a ripple-point index, the star, or a rendezvous point.
 *
 * <p>
 * The result uses primitives and {@link USSPosition} only, so it is bare-JVM safe.
 *
 * <ul>
 * <li>{@code i ≥ 0} is a planet index or ripple-point index. The client resolves the index against the fleet TE
 * system.</li>
 * <li>{@code -1} is the star. The client hovers above the star center.</li>
 * <li>{@code -2} is a ship rendezvous. The client hovers at the resolved {@code position}.</li>
 * <li>{@code -3} is HOME, the launch origin. HOME is treated as a travel leg to the gateway by the client.</li>
 * </ul>
 *
 * <p>
 * {@code staticBody} is true for a fixed hover position such as a ripple point or ship rendezvous. The flag is false
 * when the client tracks a live body position, such as an orbiting planet.
 */
public final class USSTargetResult {

    public static final int INDEX_STAR = -1;
    public static final int INDEX_SHIP = -2;
    public static final int INDEX_HOME = -3;

    private final USSPosition position;
    private final int index;
    private final boolean staticBody;

    public USSTargetResult(USSPosition position, int index) {
        this(position, index, false);
    }

    public USSTargetResult(USSPosition position, int index, boolean staticBody) {
        this.position = position;
        this.index = index;
        this.staticBody = staticBody;
    }

    /** The destination point is returned. A null position is a failed resolution. */
    public USSPosition getPosition() {
        return position;
    }

    /** The body descriptor index is returned using the conventions in the class Javadoc. */
    public int getIndex() {
        return index;
    }

    /** @return true when the client hovers at the fixed {@code position} rather than a live body position */
    public boolean isStaticBody() {
        return staticBody;
    }

    @Override
    public String toString() {
        return "USSTargetResult[pos=" + position + ", index=" + index + ", static=" + staticBody + "]";
    }
}
