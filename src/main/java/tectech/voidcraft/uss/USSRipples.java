package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * {@link USSRipples} is the generator for the spacetime-ripple field of the Explorer mechanic. Each solar system has a
 * uniform {@link #GRID_SIZE} by {@link #GRID_SIZE} by {@link #GRID_SIZE} point grid. The field is a pure function of
 * the star type and seed. The same field is produced on server, client, and GUI. The ripple count is sampled
 * inclusively from the star {@code spacetimeRipples} range. The ripple points are chosen by a seeded shuffle.
 *
 * <p>
 * Each grid point is assigned to one of {@link #NUM_SHELLS} shells by the radius from the grid center. Equal radial
 * bands are used for the shells. The shell radii are evenly spaced from the star center. Every spot is a position
 * within the solar system.
 *
 * <p>
 * The field is bare-JVM safe and deterministic. A {@link Random} is seeded by {@code seed} and a fixed salt. The
 * {@code java.util.Random(long)} contract is deterministic on server and client.
 *
 * @see USSRippleField
 * @see USSRipplePoint
 */
public final class USSRipples {

    /** The grid edge length of the cubic field. */
    public static final int GRID_SIZE = 7;
    /** The number of visual shells used for the radial mapping. */
    public static final int NUM_SHELLS = 3;
    /** The total number of grid points. */
    public static final int POINT_COUNT = GRID_SIZE * GRID_SIZE * GRID_SIZE;
    /**
     * The outermost shell radius in blocks. Inner shell radii are evenly spaced fractions of this value. The radius is
     * inside the Voidcraft dome and across the planet orbit band.
     */
    public static final double RIPPLE_SHELL_RADIUS = 24.0;

    /**
     * The star center in fleet-anchor coordinates. Every ripple position is relative to this center.
     */
    private static final USSPosition STAR_CENTER = USSPosition.starCenter();

    /** The maximum grid radius from the center to a cube corner. */
    private static final double MAX_GRID_RADIUS = Math.sqrt(3.0) * (GRID_SIZE / 2.0);

    /** The seed salt is the ASCII value USSRIPPE, independent of the planet and star size salts. */
    private static final long SALT = 0x5553535249505045L;

    private USSRipples() {
        throw new AssertionError("Static holder");
    }

    /**
     * Returns the render radius in blocks for a shell. Shell radii are evenly spaced from the star center. The inner
     * shell radii are fractions of the outermost radius. The shell index is for the innermost to outermost shell.
     *
     * @param shell the shell index for the radial shell
     * @return the shell radius in blocks, which is positive for a valid shell
     */
    public static double shellRadius(int shell) {
        int s = Math.max(0, Math.min(NUM_SHELLS - 1, shell));
        return RIPPLE_SHELL_RADIUS * (s + 1) / NUM_SHELLS;
    }

    /**
     * Returns the star system spacetime-ripple field. The field is a pure function of the star type and seed. The
     * ripple count is sampled inclusively from the star range, and the points are chosen by a seeded shuffle of the
     * grid indices. The field is identical on server and client for the same star type and seed.
     *
     * @param starType the star type, or null for the default yellow dwarf
     * @param seed     any stable long, such as the USS ignition timestamp
     * @return the full grid field, which is non-null
     */
    public static USSRippleField generate(USSStarType starType, long seed) {
        if (starType == null) {
            starType = USSStarType.YELLOW_DWARF;
        }
        USSStarDefinition star = USSStarRegistry.byType(starType);
        int rippleMin = star != null ? star.getRippleMin() : USSStarDefinition.MIN_RIPPLES;
        int rippleMax = star != null ? star.getRippleMax() : USSStarDefinition.MAX_RIPPLES;

        Random rng = new Random(seed ^ SALT);
        // The ripple count is the first random draw. The range from rippleMin to rippleMax is inclusive. The
        // Random(long) contract is deterministic.
        int rippleCount = rippleMin + rng.nextInt(rippleMax - rippleMin + 1);

        // Build the full point grid with pure positions and deterministic coordinates.
        List<USSRipplePoint> points = new ArrayList<>(POINT_COUNT);
        for (int z = 0; z < GRID_SIZE; z++) {
            for (int y = 0; y < GRID_SIZE; y++) {
                for (int x = 0; x < GRID_SIZE; x++) {
                    int index = x + y * GRID_SIZE + z * GRID_SIZE * GRID_SIZE;
                    double dx = x - GRID_SIZE / 2.0;
                    double dy = y - GRID_SIZE / 2.0;
                    double dz = z - GRID_SIZE / 2.0;
                    double r = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    // The point is assigned to a shell by the radial band and placed on the shell sphere.
                    int shell = (int) Math.min(NUM_SHELLS - 1, r * NUM_SHELLS / MAX_GRID_RADIUS);
                    double inv = (r > 0.0) ? 1.0 / r : 0.0;
                    // The positive Y axis is used for the grid center because the radial direction is undefined.
                    double dirX = dx * inv;
                    double dirY = (r > 0.0) ? dy * inv : 1.0;
                    double dirZ = dz * inv;
                    double radius = shellRadius(shell);
                    USSPosition position = STAR_CENTER.add(dirX * radius, dirY * radius, dirZ * radius);
                    points.add(new USSRipplePoint(index, x, y, z, position, false, shell));
                }
            }
        }

        // The ripple points are chosen by a seeded shuffle of the grid indices. The first rippleCount indices are
        // selected.
        List<Integer> order = new ArrayList<>(POINT_COUNT);
        for (int i = 0; i < POINT_COUNT; i++) {
            order.add(i);
        }
        for (int i = order.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Integer tmp = order.get(i);
            order.set(i, order.get(j));
            order.set(j, tmp);
        }

        // The chosen points are marked as ripples.
        boolean[] isRipple = new boolean[POINT_COUNT];
        for (int i = 0; i < rippleCount && i < POINT_COUNT; i++) {
            isRipple[order.get(i)] = true;
        }
        List<USSRipplePoint> finalPoints = new ArrayList<>(POINT_COUNT);
        for (int i = 0; i < POINT_COUNT; i++) {
            USSRipplePoint p = points.get(i);
            finalPoints.add(
                isRipple[i]
                    ? new USSRipplePoint(
                        p.getIndex(),
                        p.getGridX(),
                        p.getGridY(),
                        p.getGridZ(),
                        p.getPosition(),
                        true,
                        p.getShell())
                    : p);
        }

        return new USSRippleField(GRID_SIZE, rippleCount, finalPoints);
    }
}
