package tectech.voidcraft.uss;

/**
 * Deterministic per-ship swarm spread for a USS fleet.
 *
 * <p>
 * Each ship hovers at a stable offset around the shared hover point. The offset comes from the per-launch fleet seed
 * and is the same on every client for the life of the world. The item UUID is a fallback for ships without a seed. The
 * offset is bounded by {@link #MAX_RADIUS}.
 *
 * <p>
 * The fleet seed is assigned once per launch and persisted on the ship mission. Ships are items, so creative copies can
 * share a UUID. Each copy receives a separate deterministic offset from the per-launch seed.
 *
 * <p>
 * The methods are testable in a bare JVM.
 */
public final class USSFleetOrbit {

    /**
     * The maximum spread magnitude is in blocks. The dome margin is larger than the spread bound.
     */
    public static final double MAX_RADIUS = 2.0;

    /** The maximum vertical spread component is in blocks. */
    public static final double MAX_HEIGHT = 1.0;

    /** The star center has a fixed Y offset in fleet-anchor coordinates. */
    public static final double STAR_CENTER_Y = -2.0;

    /**
     * The orbit angle is a pure function of radius. Inner planets orbit faster than outer planets. The star renderer
     * and server have the same orbit pace.
     */
    public static final float ORBIT_DEG_PER_TICK_PER_BLOCK = 0.03f;

    private USSFleetOrbit() {
        throw new AssertionError("Constants holder");
    }

    /**
     * The planet position is calculated in fleet-anchor coordinates at the given world time.
     *
     * <p>
     * The orbit radius is {@code 0.2 + distance + 0.2·starSize}. The angle is a function of radius and time. The result
     * includes the star-center offset and orbit tilts. A ship hovering {@link USSConstants#HOVER_ABOVE_PLANET} above
     * this point is precisely above the rendered body.
     *
     * @param distance   the planet orbit radius in star-center blocks
     * @param orbitSpeed the legacy orbit-speed field is retained in the signature. The orbit angle depends on radius.
     * @param xAngle     the orbit tilt about X in degrees
     * @param zAngle     the orbit tilt about Z in degrees
     * @param starSize   the star rendered size is used in the orbit radius formula
     * @param time       world time plus partial ticks, in ticks
     * @return the {@code double[3]} position in fleet-anchor coordinates
     */
    public static double[] planetAnchorPosition(float distance, float orbitSpeed, float xAngle, float zAngle,
        float starSize, float time) {
        final float radius = 0.2f + distance + 0.2f * starSize;
        // Angular speed is inversely proportional to radius, so inner planets orbit faster than outer planets.
        final float orbitAngle = (ORBIT_DEG_PER_TICK_PER_BLOCK * time / radius) % 360f;
        // The rotation chain is Rx, then Rz, then Ry, followed by translation.
        final double ct = Math.cos(Math.toRadians(orbitAngle));
        final double st = Math.sin(Math.toRadians(orbitAngle));
        final double cp = Math.cos(Math.toRadians(zAngle));
        final double sp = Math.sin(Math.toRadians(zAngle));
        final double cs = Math.cos(Math.toRadians(xAngle));
        final double ss = Math.sin(Math.toRadians(xAngle));
        return new double[] { radius * ct * cp, radius * (ct * sp * cs + st * ss) + STAR_CENTER_Y,
            radius * (ct * sp * ss - st * cs) };
    }

    /**
     * The center of the target body is returned in fleet-anchor coordinates.
     *
     * <p>
     * A nonnegative target is a system planet index. A negative target is the star center.
     *
     * @return the {@code double[3]} body center
     */
    public static double[] targetBodyCenter(int target, float distance, float orbitSpeed, float xAngle, float zAngle,
        float starSize, float time) {
        if (target >= 0) {
            return planetAnchorPosition(distance, orbitSpeed, xAngle, zAngle, starSize, time);
        }
        return new double[] { 0.0, STAR_CENTER_Y, 0.0 };
    }

    /**
     * The dome-edge point closest to a gateway is the animation anchor for ship spawning and return.
     *
     * <p>
     * The point is the gateway position projected onto the space-dome surface along the star-center to gateway
     * direction. The actual gateway block is outside the dome. The dome-edge point is inside the shell and is used as
     * the ship animation anchor. The client renders a gray gateway circle at this point.
     *
     * @param gateway the gateway position in fleet-anchor coordinates, with length 3 and never null
     * @return the {@code double[3]} dome-surface point in the gateway direction, which is a fresh array and never null
     */
    public static double[] gatewayEdgePoint(double[] gateway) {
        double cx = gateway[0];
        double cy = gateway[1] - STAR_CENTER_Y;
        double cz = gateway[2];
        double len = Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (len < 1e-9) {
            // The gateway direction is undefined at the star center, so the gateway position is returned.
            return new double[] { gateway[0], gateway[1], gateway[2] };
        }
        double f = USSConstants.SPACE_SHELL_RADIUS / len;
        return new double[] { cx * f, STAR_CENTER_Y + cy * f, cz * f };
    }

    // region stateful-position pass (USSPosition models distance within the solar system)

    /**
     * The star position is a fixed point in the solar system.
     *
     * @return the star position, which is never null
     */
    public static USSPosition starPosition() {
        return USSPosition.starCenter();
    }

    /**
     * The live planet position is returned as a {@link USSPosition} at the given world time.
     *
     * <p>
     * Server and client use the synced world time, so their positions agree.
     *
     * @param planet   the planet orbit parameters
     * @param starSize the star rendered size is used in the orbit radius formula
     * @param time     world time in ticks, using the same time base as {@link #planetAnchorPosition}
     * @return the planet position in anchor coordinates, which is never null
     */
    public static USSPosition planetPosition(USSPlanets.USSPlanet planet, float starSize, float time) {
        double[] p = planetAnchorPosition(
            (float) planet.distance,
            (float) planet.orbitSpeed,
            (float) planet.xAngle,
            (float) planet.zAngle,
            starSize,
            time);
        return USSPosition.of(p[0], p[1], p[2]);
    }

    /**
     * A deterministic point is returned on a spherical shell around a center for a miner hover point.
     *
     * <p>
     * The point is exactly {@code radius} from the center in a uniform random direction. The result is deterministic in
     * {@code seed}, so server and client agree and the hover point is stable.
     *
     * @param center the shell center, or null for the origin
     * @param radius the shell radius in blocks. A nonpositive radius is mapped to the center.
     * @param seed   the ship per-launch seed. Only the low 32 bits matter.
     * @return a point at exactly {@code radius} from the center, which is never null
     */
    public static USSPosition shellPoint(USSPosition center, double radius, long seed) {
        USSPosition origin = (center == null) ? USSPosition.zero() : center;
        if (radius <= 0.0) {
            return origin;
        }
        java.util.Random rng = new java.util.Random(seed ^ 0x5550535348454C4DL); // the seed is salted with "USSSHELL"
        // A uniform direction on the unit sphere is used to avoid pole clustering.
        double theta = rng.nextDouble() * 2.0 * Math.PI;
        double z = 1.0 - rng.nextDouble() * 2.0;
        double rxy = Math.sqrt(Math.max(0.0, 1.0 - z * z));
        double dx = rxy * Math.cos(theta);
        double dy = z;
        double dz = rxy * Math.sin(theta);
        return origin.add(dx * radius, dy * radius, dz * radius);
    }

    /**
     * The maximum satellite orbit inclination is in degrees against the planet orbital plane. Planet-anchored bases and
     * ships are constrained to this band, so the swarm reads as a ring rather than a ball.
     */
    public static final float ORBITAL_BAND_DEG = 30.0f;

    /**
     * The orbit period is a fixed number of ticks per block of orbit radius. Tighter orbits are faster. The shared
     * orbit clock is used by planets and satellites.
     */
    public static final double SATELLITE_TICKS_PER_BLOCK = 1200.0;

    /**
     * The extra orbit radius in blocks is seeded per ship from 0 to this value. Fleet members are distributed over
     * several orbit shells.
     */
    public static final double SATELLITE_SPREAD = 1.0;

    /**
     * A deterministic satellite position is returned on an inclined circular orbit around a planet.
     *
     * <p>
     * The orbit radius is {@code radius}. Inclination is bounded by {@link #ORBITAL_BAND_DEG}. The ascending node and
     * starting phase come from {@code seed}. The orbit is prograde, and the orbit period is
     * {@link #SATELLITE_TICKS_PER_BLOCK} times {@code radius} ticks. Server and client use the shared orbit clock.
     *
     * @param center the planet live position, or null for the origin
     * @param radius the orbit radius in blocks. A nonpositive radius is mapped to the center.
     * @param seed   the deterministic seed, which is a planet index for a base or a per-launch seed for a ship
     * @param xAngle the planet orbit tilt about X in degrees
     * @param zAngle the planet orbit tilt about Z in degrees
     * @param time   the orbit clock in ticks
     * @return the satellite position, which is never null and is exactly {@code radius} from the center
     */
    public static USSPosition satellitePoint(USSPosition center, double radius, long seed, float xAngle, float zAngle,
        double time) {
        USSPosition origin = (center == null) ? USSPosition.zero() : center;
        if (radius <= 0.0) {
            return origin;
        }
        java.util.Random rng = new java.util.Random(seed ^ 0x5550535342414E44L); // the seed is salted with "USSBAND"
        double node = rng.nextDouble() * 2.0 * Math.PI; // the ascending node is within the orbital plane
        double incl = Math.toRadians((rng.nextDouble() * 2.0 - 1.0) * ORBITAL_BAND_DEG);
        double phase0 = rng.nextDouble() * 2.0 * Math.PI;
        double period = SATELLITE_TICKS_PER_BLOCK * radius;
        double u = phase0 + 2.0 * Math.PI * ((time % period + period) % period) / period;
        double[] n = orbitNormal(xAngle, zAngle);
        double cx = Math.cos(Math.toRadians(xAngle));
        double sx = Math.sin(Math.toRadians(xAngle));
        // The plane basis is orthonormal, with m1 perpendicular to n and m2 equal to n cross m1.
        double[] m1 = { 0.0, -sx, cx };
        double[] m2 = cross(n, m1);
        // The node line and the in-plane perpendicular of the node line define the prograde inclination.
        double[] nn = { Math.cos(node) * m1[0] + Math.sin(node) * m2[0],
            Math.cos(node) * m1[1] + Math.sin(node) * m2[1], Math.cos(node) * m1[2] + Math.sin(node) * m2[2] };
        double[] mm = cross(n, nn);
        double ci = Math.cos(incl), si = Math.sin(incl);
        double[] tilted = { ci * mm[0] + si * n[0], ci * mm[1] + si * n[1], ci * mm[2] + si * n[2] };
        double cu = Math.cos(u), su = Math.sin(u);
        return origin.add(
            radius * (cu * nn[0] + su * tilted[0]),
            radius * (cu * nn[1] + su * tilted[1]),
            radius * (cu * nn[2] + su * tilted[2]));
    }

    /**
     * The ship orbit radius is the hover distance off the planet surface plus a seeded spread. A fleet is distributed
     * over several shells. The radius is bounded so the largest planet stays inside the dome margin.
     */
    public static double shipOrbitRadius(double planetScale, long seed) {
        return USSConstants.HOVER_ABOVE_PLANET + 0.5 * planetScale
            + SATELLITE_SPREAD * frac(finalizer32((int) (seed ^ 0x5A5A5A5A)));
    }

    /** The Voidbase orbit radius is the hover distance off the planet surface. */
    public static double stationOrbitRadius(double planetScale) {
        return 0.5 + 0.375 * planetScale;
    }

    /** The planet orbital-plane normal is the X and Z rotation of the vertical axis. */
    public static double[] orbitNormal(float xAngle, float zAngle) {
        double cx = Math.cos(Math.toRadians(xAngle));
        double sx = Math.sin(Math.toRadians(xAngle));
        double cz = Math.cos(Math.toRadians(zAngle));
        double sz = Math.sin(Math.toRadians(zAngle));
        return new double[] { -sz, cz * cx, cz * sx };
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] { a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0] };
    }

    /**
     * A deterministic nudge is returned around a target ship center.
     *
     * <p>
     * The offset magnitude is at most {@code maxRadius}. The targeting ship hovers near the target ship without exact
     * overlap. The result is deterministic in {@code seed}, so each ship has a stable spot and the fleet forms a cloud
     * rather than a stacked point.
     *
     * @param center    the target ship position, or null for the origin
     * @param maxRadius the maximum nudge magnitude in blocks. A nonpositive value is mapped to the center.
     * @param seed      the targeting ship per-launch seed. Only the low 32 bits matter.
     * @return the nudged position, which is never null and is within {@code maxRadius} of the center
     */
    public static USSPosition nudge(USSPosition center, double maxRadius, long seed) {
        USSPosition origin = (center == null) ? USSPosition.zero() : center;
        if (maxRadius <= 0.0) {
            return origin;
        }
        // The swarm-spread offset is reused and scaled to maxRadius. The ship cloud remains compact and stable.
        double[] o = offsetFor(seed ^ 0x555053534E554447L); // the seed is salted with "USSNUDG"
        double scale = maxRadius / MAX_RADIUS;
        return origin.add(o[0] * scale, o[1] * scale, o[2] * scale);
    }

    // endregion

    /**
     * A deterministic hover offset is returned from a per-launch fleet seed.
     *
     * @param seed the USS-assigned per-launch seed. Only the low 32 bits matter.
     * @return the {@code double[3]} offset in world blocks, bounded by {@link #MAX_RADIUS}
     */
    public static double[] offsetFor(long seed) {
        return offsetFromBits(finalizer32((int) seed));
    }

    /**
     * A deterministic hover offset is returned from a ship UUID.
     *
     * @param uuid the ship UUID. Null and empty UUIDs are mapped to a zero offset.
     * @return the {@code double[3]} offset in world blocks, bounded by {@link #MAX_RADIUS}
     */
    public static double[] offsetFor(String uuid) {
        if (uuid == null || uuid.isEmpty()) {
            return new double[] { 0.0, 0.0, 0.0 };
        }
        return offsetFromBits(uuid.hashCode() & 0xffffffffL);
    }

    private static double[] offsetFromBits(long h) {
        double theta = frac(h) * 2.0 * Math.PI;
        double radius = 0.5 + frac(h >>> 1) * 1.5;
        double height = (frac(h >>> 2) * 2.0 - 1.0) * MAX_HEIGHT;
        double maxHeight = Math.sqrt(Math.max(0.0, MAX_RADIUS * MAX_RADIUS - radius * radius));
        if (height > maxHeight) {
            height = maxHeight;
        } else if (height < -maxHeight) {
            height = -maxHeight;
        }
        return new double[] { Math.cos(theta) * radius, height, Math.sin(theta) * radius };
    }

    /** The 32-bit finalizer mix is applied to sequential and small seeds to produce uncorrelated values. */
    private static long finalizer32(int x) {
        x = ((x >>> 16) ^ x) * 0x45d9f3b;
        x = ((x >>> 16) ^ x) * 0x45d9f3b;
        x = (x >>> 16) ^ x;
        return x & 0xffffffffL;
    }

    /** A 24-bit slice of a 32-bit hash is converted to a value in [0, 1). */
    private static double frac(long bits) {
        return ((bits >>> 8) & 0xffffffL) / 16777216.0;
    }
}
