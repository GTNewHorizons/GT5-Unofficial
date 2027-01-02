package tectech.voidcraft.uss;

import java.util.Collection;
import java.util.Optional;
import java.util.Random;

/**
 * Stellar evolution math is pure and bare-JVM safe for unit tests without a world.
 *
 * <ul>
 * <li>The expiry outcome is resolved through {@link #resolve}. The cooling dwarf chain and main sequence are evolved to
 * their catalog target with a depletion chance. Explosion is possible for massive blue giants at maximum injector size
 * with a primary-fraction chance. A red supergiant goes to supernova deterministically. A fed supernova results in a
 * neutron star, and an unfed supernova results in a black hole. A hypernova results in a neutron star. A neutron star
 * is transformed into a gravastar with a Stellar Gravitational Lens, a magnetar when fully depleted at maximum size, or
 * a quark star when fully depleted. Terminal classes have a stable outcome.</li>
 * <li>Expiry outputs include Spacetime yield and Universium conversion through {@link #universiumLiters},
 * {@link #spacetimeConsumedMB}, {@link #universiumOutputMB}, and {@link #matrixMultiplier}. Active scanned ripples use
 * individual rates and ratios, with a finished Stabilizer providing a higher rate and a Fibonacci matrix
 * multiplier.</li>
 * <li>Stellar acceleration reduces lifespan per consumed tachyon fluid and advances the orbit clock with smoothing at
 * the start and end through {@link #lifespanReductionPerSecond}, {@link #orbitAdvancePerTick}, and
 * {@link #orbitAdvanceSmoothed}.</li>
 * <li>The Stellar Injector provides a size cap and size-scaled cargo cost through {@link #sizeCap} and
 * {@link #cargoUnitsForSizeDelta}.</li>
 * <li>Active scanned ripples are counted, and the nearest ripple is bound for the Continuum Stabilizer through
 * {@link #activeScannedRipples} and {@link #nearestRippleIndex}.</li>
 * </ul>
 *
 * <p>
 * Chanced rows read the nominal target from {@link USSStarRegistry#evolutionTargetOf}. The catalog
 * {@code evolutionTarget} field is the single source for the nominal chain. Chance outcomes take an explicit
 * {@link Random} for deterministic tests.
 */
public final class USSStellarEvolution {

    /** The epsilon is used for double size-factor comparisons above the original star size. */
    private static final double SIZE_EPSILON = 1e-9;

    /**
     * The primary-fraction boundary is the full-explosion threshold. The chance is full above this boundary and scales
     * linearly to zero at an empty reserve.
     */
    private static final double EXPLOSION_CHANCE_FULL = 0.75;

    /** The orbit-clock phase is the smoothing part of one acceleration window. */
    public enum AccelerationPhase {
        /** The orbit clock runs at the normal rate for an idle window. */
        IDLE,
        /** The orbit clock ramps up from the normal rate to the full rate in the first acceleration window. */
        RAMP_UP,
        /** The orbit clock runs at the full rate in a middle acceleration window. */
        FULL,
        /**
         * The orbit clock ramps down from the full rate to the normal rate in the last acceleration window, when the
         * star lifespan expires.
         */
        RAMP_DOWN
    }

    private USSStellarEvolution() {
        throw new AssertionError("Math holder");
    }

    // region expiry outcome

    /**
     * The outcome star class is resolved when the star lifespan expires.
     *
     * @param starType        the expiring star class, with null producing an empty outcome
     * @param primaryFraction the remaining fraction of the primary fluid reserve, from 0 to 1, clamped into range
     * @param sizeFactor      the current size as a multiple of the original sampled size, clamped to a minimum of 1.0
     * @param lensPresent     whether a formed Stellar Gravitational Lens stands around the star
     * @param rng             the RNG for chanced rows, seeded for deterministic tests
     * @return the outcome star class, or empty when the star dies and the system terminates
     */
    public static Optional<USSStarType> resolve(USSStarType starType, double primaryFraction, double sizeFactor,
        boolean lensPresent, Random rng) {
        if (starType == null || rng == null) {
            return Optional.empty();
        }
        double f = Math.max(0.0, Math.min(1.0, primaryFraction));
        double sf = Math.max(1.0, sizeFactor);
        boolean atMaxSize = sf >= USSConstants.INJECTOR_MAX_SIZE_FACTOR - SIZE_EPSILON;
        boolean fed = sf > 1.0 + SIZE_EPSILON;
        boolean depleted = f <= 0.0;

        switch (starType) {
            case RED_DWARF:
            case YELLOW_DWARF:
            case RED_GIANT:
            case WHITE_DWARF:
                // Cooling (the dwarf chain / main sequence): the nominal catalog target, on a depletion chance.
                if (rng.nextDouble() < 1.0 - f) {
                    return nominalTarget(starType);
                }
                return Optional.empty();
            case BLUE_GIANT:
            case BLUE_SUPERGIANT:
                // Explosion occurs at maximum injector size on the primary-fraction ramp.
                if (atMaxSize && rng.nextDouble() < explosionChance(f)) {
                    return nominalTarget(starType);
                }
                return Optional.empty();
            case RED_SUPERGIANT:
                // Deterministic: the red supergiant goes to supernova.
                return nominalTarget(starType);
            case SUPERNOVA:
                // A fed supernova leaves a neutron star, and an unfed supernova collapses to a black hole.
                return Optional.of(fed ? USSStarType.NEUTRON_STAR : USSStarType.BLACK_HOLE);
            case HYPERNOVA:
                return Optional.of(USSStarType.NEUTRON_STAR);
            case NEUTRON_STAR:
                if (lensPresent) {
                    // The Stellar Gravitational Lens takes priority over the depletion rules.
                    return Optional.of(USSStarType.GRAVASTAR);
                }
                if (depleted && atMaxSize) {
                    return Optional.of(USSStarType.MAGNETAR);
                }
                if (depleted) {
                    return Optional.of(USSStarType.QUARK_STAR);
                }
                return Optional.empty();
            default:
                // Terminal classes (black dwarf, black hole, quasi-star, magnetar, gravastar, quark star).
                return Optional.empty();
        }
    }

    /**
     * The explosion chance is full above {@link #EXPLOSION_CHANCE_FULL} and scales linearly to zero at an empty
     * reserve. The boundary is continuous.
     *
     * @param primaryFraction the remaining primary fraction, clamped into range
     * @return the chance from 0 to 1
     */
    static double explosionChance(double primaryFraction) {
        double f = Math.max(0.0, Math.min(1.0, primaryFraction));
        return f > EXPLOSION_CHANCE_FULL ? 1.0 : f / EXPLOSION_CHANCE_FULL;
    }

    /**
     * The nominal evolution target is read from the star catalog as a star type.
     *
     * @param starType the star, with null producing an empty outcome
     * @return the registered target type, or empty when the registry returns a null definition or target for the star
     */
    static Optional<USSStarType> nominalTarget(USSStarType starType) {
        USSStarDefinition def = USSStarRegistry.byType(starType);
        if (def == null) {
            return Optional.empty();
        }
        USSStarDefinition target = USSStarRegistry.evolutionTargetOf(def);
        if (target == null || target.getId() == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(
                USSStarType.valueOf(
                    target.getId()
                        .toUpperCase()));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    // endregion

    // region expiry outputs (spacetime yield + universium conversion)

    /**
     * The Universium litres are computed per active scanned ripple. A ripple with a finished Continuum Stabilizer
     * contributes {@code yield / 200 000} litres, and every other ripple contributes {@code yield / 10 000 000}. The
     * total is {@code stabilized x (yield/200000) + (R - stabilized) x (yield/10000000)}. The result is capped by
     * {@link #spacetimeConsumedMB}, with proportional scaling when combined consumption would exceed the yield.
     *
     * @param yieldMB              the star Spacetime yield in mB through {@link USSConstants#spacetimeYieldForType}
     * @param stabilizedRipples    the active scanned ripples with a finished Stabilizer
     * @param activeScannedRipples the count of ripple points that are scanned and actual ripples
     * @return the Universium litres, always at least 0
     */
    public static long universiumLiters(long yieldMB, long stabilizedRipples, long activeScannedRipples) {
        if (yieldMB <= 0L || activeScannedRipples <= 0L) {
            return 0L;
        }
        long stabilized = clampStabilized(stabilizedRipples, activeScannedRipples);
        long plain = activeScannedRipples - stabilized;
        long litres = plain * (yieldMB / USSConstants.UNIVERSIUM_RATE_MB_PER_LITRE)
            + stabilized * (yieldMB / USSConstants.UNIVERSIUM_RATE_MB_PER_LITRE_STABILIZED);
        long rawConsumed = rawConsumedMB(yieldMB, stabilizedRipples, activeScannedRipples);
        if (rawConsumed > yieldMB) {
            litres = satMul(litres, yieldMB) / rawConsumed;
        }
        return litres;
    }

    /**
     * The Spacetime consumed by the Universium conversion is computed per active scanned ripple. A ripple with a
     * finished Stabilizer uses a 1000:1 ratio, and every other ripple uses a 100000:1 ratio. The result is capped at
     * the yield.
     *
     * @param yieldMB              the star Spacetime yield in mB
     * @param stabilizedRipples    the active scanned ripples with a finished Stabilizer
     * @param activeScannedRipples the count of ripple points that are scanned and actual ripples
     * @return the consumed Spacetime in mB, at least 0 and at most yieldMB
     */
    public static long spacetimeConsumedMB(long yieldMB, long stabilizedRipples, long activeScannedRipples) {
        if (yieldMB <= 0L || activeScannedRipples <= 0L) {
            return 0L;
        }
        long raw = rawConsumedMB(yieldMB, stabilizedRipples, activeScannedRipples);
        return raw >= yieldMB ? yieldMB : raw;
    }

    private static long rawConsumedMB(long yieldMB, long stabilizedRipples, long activeScannedRipples) {
        long stabilized = clampStabilized(stabilizedRipples, activeScannedRipples);
        long plain = activeScannedRipples - stabilized;
        long base = (yieldMB / USSConstants.UNIVERSIUM_RATE_MB_PER_LITRE)
            * USSConstants.UNIVERSIUM_SPACETIME_MB_PER_LITRE;
        long stab = (yieldMB / USSConstants.UNIVERSIUM_RATE_MB_PER_LITRE_STABILIZED)
            * USSConstants.UNIVERSIUM_SPACETIME_MB_PER_LITRE_STABILIZED;
        return satAdd(satMul(plain, base), satMul(stabilized, stab));
    }

    private static long clampStabilized(long stabilized, long total) {
        return Math.max(0L, Math.min(stabilized, total));
    }

    private static long satMul(long count, long perRipple) {
        if (count <= 0L || perRipple <= 0L) {
            return 0L;
        }
        if (perRipple > Long.MAX_VALUE / count) {
            return Long.MAX_VALUE;
        }
        return count * perRipple;
    }

    private static long satAdd(long a, long b) {
        if (a < 0L || b < 0L || a > Long.MAX_VALUE - b) {
            return Long.MAX_VALUE;
        }
        return a + b;
    }

    /**
     * The Molten Universium output is litres multiplied by the matrix multiplier at 1000 mB per litre.
     *
     * @param universiumLitres the litres converted, with a value at most 0 producing 0
     * @param multiplier       the Fibonacci matrix multiplier, with a value below 1 producing 1
     * @return the Universium output in mB, saturating at {@link Long#MAX_VALUE} on overflow
     */
    public static long universiumOutputMB(long universiumLitres, long multiplier) {
        long litres = Math.max(0L, universiumLitres);
        if (litres == 0L) {
            return 0L;
        }
        long mult = Math.max(1L, multiplier);
        if (litres > Long.MAX_VALUE / mult) {
            return Long.MAX_VALUE;
        }
        long converted = litres * mult;
        if (converted > Long.MAX_VALUE / USSConstants.UNIVERSIUM_MB_PER_LITRE) {
            return Long.MAX_VALUE;
        }
        return converted * USSConstants.UNIVERSIUM_MB_PER_LITRE;
    }

    /**
     * The Fibonacci matrix multiplier is {@code fib(N + 2)} for a total effective weight N of active stabilization
     * matrices, with {@code fib(1) = fib(2) = 1}.
     *
     * @param weightSum the sum of active matrix weights, with a value at most 0 producing a multiplier of 1
     * @return the multiplier, always at least 1 and saturating at {@link Long#MAX_VALUE} on overflow
     */
    public static long matrixMultiplier(int weightSum) {
        if (weightSum <= 0) {
            return 1L;
        }
        int n = weightSum + 2;
        if (n > 92) { // fib(93) overflows a long
            return Long.MAX_VALUE;
        }
        return fibonacci(n);
    }

    /**
     * The n-th Fibonacci number is computed with {@code fib(1) = fib(2) = 1}, and a value at most 0 produces 0.
     *
     * @param n the index, with meaningful values at least 1
     * @return the Fibonacci number
     */
    public static long fibonacci(int n) {
        if (n <= 0) {
            return 0L;
        }
        if (n <= 2) {
            return 1L;
        }
        long a = 1L;
        long b = 1L;
        for (int i = 3; i <= n; i++) {
            long c = a + b;
            a = b;
            b = c;
        }
        return b;
    }

    // endregion

    // region stellar acceleration

    /**
     * The star-lifespan reduction is the square root of consumed tachyon fluid, with a minimum of 1 machine tick.
     *
     * @param consumedMB the tachyon fluid consumed during the second, with a value at most 0 producing the minimum
     * @return the lifespan reduction in machine ticks, always at least 1
     */
    public static long lifespanReductionPerSecond(long consumedMB) {
        long mB = Math.max(0L, consumedMB);
        return Math.max(1L, (long) Math.sqrt(mB));
    }

    /**
     * The orbit-clock advance per machine tick is proportional to consumed tachyon fluid during an accelerating second.
     * Zero consumption has the normal advance of 1.
     *
     * @param consumedMB the tachyon fluid consumed during the second
     * @return the orbit-clock advance per machine tick, always at least 1
     */
    public static long orbitAdvancePerTick(long consumedMB) {
        long mB = Math.max(0L, consumedMB);
        if (mB <= 0L) {
            return 1L;
        }
        return 1L + (long) (Math.sqrt(mB) / USSConstants.ORBIT_SPEEDUP_DIVISOR);
    }

    /**
     * The fractional orbit-clock advance per machine tick includes start and end smoothing. The first window ramps up
     * from the normal rate to the full rate, the last window ramps down, and middle windows run at the full rate. The
     * caller accumulates these fractional advances into the whole-tick virtual orbit clock.
     *
     * @param fullRate  the window full orbit rate, at least 1 through {@link #orbitAdvancePerTick}
     * @param phase     the window phase
     * @param windowPos the position within the window, from 0.0 for the first tick to about 1.0 for the last tick
     * @return the fractional advance per machine tick, at least 1 and fractional during ramps
     */
    public static double orbitAdvanceSmoothed(double fullRate, AccelerationPhase phase, double windowPos) {
        double p = windowPos < 0.0 ? 0.0 : (windowPos > 1.0 ? 1.0 : windowPos);
        double s = p * p * (3.0 - 2.0 * p);
        switch (phase) {
            case RAMP_UP:
                return 1.0 + (fullRate - 1.0) * s;
            case RAMP_DOWN:
                return 1.0 + (fullRate - 1.0) * (1.0 - s);
            case FULL:
                return fullRate;
            case IDLE:
            default:
                return 1.0;
        }
    }

    // endregion

    // region stellar injector

    /**
     * The maximum star size is the original sampled size multiplied by the injector size cap.
     *
     * @param originalSize the original sampled star size, with a negative value producing 0
     * @return the maximum size that the injector can grow the star to
     */
    public static double sizeCap(double originalSize) {
        return Math.max(0.0, originalSize) * USSConstants.INJECTOR_MAX_SIZE_FACTOR;
    }

    /**
     * The cargo units required for a size increase are {@code INJECTOR_COST_PER_SIZE_UNIT x currentSize^2 x delta},
     * rounded up to a whole unit.
     *
     * @param currentSize the current star size in size units, with a value at most 0 producing 0
     * @param delta       the size growth in size units, with a value at most 0 producing 0
     * @return the required cargo units, always at least 0
     */
    public static long cargoUnitsForSizeDelta(double currentSize, double delta) {
        if (currentSize <= 0.0 || delta <= 0.0) {
            return 0L;
        }
        double cost = USSConstants.INJECTOR_COST_PER_SIZE_UNIT * currentSize * currentSize * delta;
        return (long) Math.ceil(cost);
    }

    // endregion

    // region ripple helpers

    /**
     * The count R of ripple points that are both scanned and actual ripples of the field is the Universium conversion
     * factor.
     *
     * @param field   the system ripple field, with null producing 0
     * @param scanned the scanned point indices, with null or empty producing 0
     * @return the count, always at least 0
     */
    public static int activeScannedRipples(USSRippleField field, Collection<Integer> scanned) {
        if (field == null || scanned == null || scanned.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < field.size(); i++) {
            if (scanned.contains(i) && field.isRipple(i)) {
                count++;
            }
        }
        return count;
    }

    /**
     * The Continuum Stabilizer binding is the index of the field ripple point nearest the given position.
     *
     * @param field the system ripple field, with null producing -1
     * @param x     the position x coordinate
     * @param y     the position y coordinate
     * @param z     the position z coordinate
     * @return the nearest ripple point index, or -1 when the field ripple list is empty
     */
    public static int nearestRippleIndex(USSRippleField field, double x, double y, double z) {
        if (field == null) {
            return -1;
        }
        USSPosition at = USSPosition.of(x, y, z);
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < field.size(); i++) {
            if (!field.isRipple(i)) {
                continue;
            }
            double d = field.positionOf(i)
                .distanceTo(at);
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    // endregion
}
