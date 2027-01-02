package tectech.voidcraft.render;

/**
 * Provides pure math for ship beam and trail effects.
 *
 * <p>
 * The calculations use no Minecraft or LWJGL classes.
 */
public final class VoidcraftShipFx {

    /** Beam half-width in blocks. */
    public static final double BEAM_HALF_WIDTH = 0.01;

    /** Beam fade fraction at each end of a mining leg. */
    public static final double BEAM_FADE_RAMP = 0.08;

    private VoidcraftShipFx() {}

    /**
     * Returns beam visibility for progress in the range 0 to 1.
     *
     * <p>
     * Visibility is zero at both ends and one in the middle. The fade uses {@link #BEAM_FADE_RAMP} at each end.
     */
    public static double beamFade(double progress) {
        if (progress <= 0.0 || progress >= 1.0) {
            return 0.0;
        }
        double v = Math.min(progress / BEAM_FADE_RAMP, (1.0 - progress) / BEAM_FADE_RAMP);
        return Math.min(1.0, v);
    }

    /**
     * Returns a normalized beam direction and two perpendicular vectors.
     *
     * @param start the ship center in world coordinates
     * @param end   the body center in world coordinates
     * @return {@code {dx, dy, dz, p1x, p1y, p1z, p2x, p2y, p2z}}, or null when the endpoints coincide
     */
    public static double[] beamBasis(double[] start, double[] end) {
        double dx = end[0] - start[0];
        double dy = end[1] - start[1];
        double dz = end[2] - start[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-9) {
            return null;
        }
        dx /= len;
        dy /= len;
        dz /= len;
        // use the X axis for a vertical beam and the Y axis otherwise
        double rx = 0.0;
        double ry = 1.0;
        double rz = 0.0;
        if (Math.abs(dy) > 0.9) {
            rx = 1.0;
            ry = 0.0;
        }
        double p1x = dy * rz - dz * ry;
        double p1y = dz * rx - dx * rz;
        double p1z = dx * ry - dy * rx;
        double p1len = Math.sqrt(p1x * p1x + p1y * p1y + p1z * p1z);
        p1x /= p1len;
        p1y /= p1len;
        p1z /= p1len;
        double p2x = dy * p1z - dz * p1y;
        double p2y = dz * p1x - dx * p1z;
        double p2z = dx * p1y - dy * p1x;
        return new double[] { dx, dy, dz, p1x, p1y, p1z, p2x, p2y, p2z };
    }

    /** Number of trail sections behind a moving ship. */
    public static final int TRAIL_SECTIONS = 9;
    /** Trail alpha at the ship. */
    public static final double TRAIL_ALPHA_MAX = 0.7;
    /** Trail length in blocks per one block per tick of rendered ship speed. */
    public static final double TRAIL_LENGTH_PER_SPEED = 15.0;
    /** Minimum trail length in blocks. */
    public static final double TRAIL_LENGTH_MIN = 0.25;
    /** Maximum trail length in blocks. */
    public static final double TRAIL_LENGTH_MAX = 8.0;
    /** Fraction of a travel leg used by the length ramp at each end. */
    public static final double TRAIL_LENGTH_RAMP = 0.02;

    /**
     * Returns trail length in blocks for a rendered speed.
     *
     * <p>
     * Negative speeds use the minimum length. The result is clamped to {@link #TRAIL_LENGTH_MIN} and
     * {@link #TRAIL_LENGTH_MAX}.
     *
     * @param blocksPerTick the rendered speed in blocks per tick
     */
    public static double trailLength(double blocksPerTick) {
        double v = Math.max(0.0, blocksPerTick) * TRAIL_LENGTH_PER_SPEED;
        return Math.max(TRAIL_LENGTH_MIN, Math.min(TRAIL_LENGTH_MAX, v));
    }

    /**
     * Returns the trail length scale for progress in the range 0 to 1.
     *
     * <p>
     * The scale rises smoothly from zero at the start and falls smoothly to zero at the end. Values outside the range
     * use the endpoint values.
     */
    public static double trailLengthScale(double progress) {
        double p = Math.min(1.0, Math.max(0.0, progress));
        double v = Math.min(p, 1.0 - p) / TRAIL_LENGTH_RAMP;
        if (v <= 0.0) {
            return 0.0;
        }
        if (v >= 1.0) {
            return 1.0;
        }
        return v * v * (3.0 - 2.0 * v);
    }

    /**
     * Returns alpha for one trail section.
     *
     * <p>
     * Negative sections use the first section.
     *
     * <p>
     * Sections past the trail use zero alpha.
     *
     * <p>
     * The last section has a positive alpha.
     */
    public static double trailSectionAlpha(int section) {
        if (section < 0) {
            section = 0;
        }
        if (section >= TRAIL_SECTIONS) {
            return 0.0;
        }
        return TRAIL_ALPHA_MAX * (1.0 - section / (double) TRAIL_SECTIONS);
    }
}
