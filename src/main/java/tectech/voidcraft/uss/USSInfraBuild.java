package tectech.voidcraft.uss;

import java.util.Collection;
import java.util.Map;

import tectech.voidcraft.ship.VoidcraftComponent;

/**
 * The Stellar Injector, Spacetime Continuum Stabilizer, and Stellar Gravitational Lens are constructor-built
 * infrastructure beyond the Dyson Swarm. Each structure is built around a target, which is the star or a spacetime
 * ripple point. Delivered infrastructure cargo is consumed one structure unit per build interval by
 * infrastructure-builder components at the Voidbase until the target shell capacity is reached through
 * {@link USSInfraShell}. The Hyperdimensional Stabilization Matrix is a Voidbase component whose cell count is the
 * stabilization weight.
 *
 * <p>
 * Each target has one structure. A star can have at most one of Dyson Swarm, Injector, or Lens, and a ripple can have
 * at most one of Stabilizer or Injector. Occupancy is the built count, including a partially built shell.
 *
 * <p>
 * The implementation is bare-JVM safe with strings and longs.
 */
public final class USSInfraBuild {

    /** The Stellar Injector is built around the star or a ripple. */
    public static final int INJECTOR = 0;
    /** The Spacetime Continuum Stabilizer is built around a ripple. */
    public static final int STABILIZER = 1;
    /** The Stellar Gravitational Lens is built around the star. */
    public static final int LENS = 2;

    /** The target kind is the USS star. */
    public static final int TARGET_STAR = 0;
    /** The target kind is a spacetime ripple point by field index from 0 to 342. */
    public static final int TARGET_RIPPLE = 1;

    private static final String[] NAMES = { "injector", "stabilizer", "lens" };

    private USSInfraBuild() {
        throw new AssertionError("Utility holder");
    }

    /** Whether the infrastructure type is valid is returned for INJECTOR, STABILIZER, or LENS. */
    public static boolean isValidType(int type) {
        return type >= INJECTOR && type <= LENS;
    }

    /** The block label is returned for the infrastructure type. */
    public static String name(int type) {
        if (!isValidType(type)) {
            return "INFRA" + type;
        }
        return NAMES[type].toUpperCase();
    }

    /** Whether the type can be built around the target kind is returned. */
    public static boolean isValidTarget(int type, int targetKind) {
        switch (type) {
            case INJECTOR:
                return targetKind == TARGET_STAR || targetKind == TARGET_RIPPLE;
            case STABILIZER:
                return targetKind == TARGET_RIPPLE;
            case LENS:
                return targetKind == TARGET_STAR;
            default:
                return false;
        }
    }

    /**
     * The infrastructure progress key is formed as {@code <name>:star} or {@code <name>:ripple:<index>}. The
     * {@link USSInfrastructure} key counts the structure built on that target.
     */
    public static String key(int type, int targetKind, int index) {
        if (type < 0 || type >= NAMES.length) {
            throw new IllegalArgumentException("Unknown infrastructure type: " + type);
        }
        if (targetKind == TARGET_STAR) {
            return NAMES[type] + ":star";
        }
        return NAMES[type] + ":ripple:" + Math.max(0, index);
    }

    /**
     * The progress key prefix is shared by both target kinds through {@code "stabilizer:"}, {@code "injector:"}, or
     * {@code "lens:"}.
     */
    public static String prefix(int type) {
        if (type < 0 || type >= NAMES.length) {
            throw new IllegalArgumentException("Unknown infrastructure type: " + type);
        }
        return NAMES[type] + ":";
    }

    /**
     * The star-scale build capacity is the triangle count of the shell at the star render size, with 0 for a
     * non-star-scale type.
     */
    public static long starCapacity(int type, double starRenderSize) {
        switch (type) {
            case INJECTOR:
                return USSInfraShell.triangleCount(
                    (float) starRenderSize + USSConstants.INJECTOR_SHELL_RADIUS_MARGIN,
                    USSConstants.INJECTOR_TRIANGLE_EDGE);
            case LENS:
                return USSInfraShell.triangleCount(
                    (float) starRenderSize + USSConstants.LENS_SHELL_RADIUS_MARGIN,
                    USSConstants.LENS_TRIANGLE_EDGE);
            default:
                return 0L;
        }
    }

    /** The ripple-scale build capacity is a fixed small shell shared by every ripple target. */
    public static long rippleCapacity() {
        return USSInfraShell.triangleCount(USSConstants.STABILIZER_SHELL_RADIUS, USSConstants.STABILIZER_TRIANGLE_EDGE);
    }

    /** The build capacity is returned for the type and target at the given star render size. */
    public static long capacity(int type, int targetKind, double starRenderSize) {
        return targetKind == TARGET_STAR ? starCapacity(type, starRenderSize) : rippleCapacity();
    }

    /**
     * Whether another structure type occupies the target is returned. One structure is allowed per target, with
     * mutually exclusive Dyson Swarm, Injector, or Lens at the star and Stabilizer or Injector at a ripple. A partially
     * built shell of the same type is ignored for occupancy against itself.
     */
    public static boolean targetOccupiedByOther(USSInfrastructure infra, int type, int targetKind, int index) {
        if (infra == null || !isValidType(type)) {
            return false;
        }
        final String ownKey = key(type, targetKind, index);
        final String ownTargetPart = targetPart(targetKind, index);
        for (Map.Entry<String, Long> entry : infra.counts()
            .entrySet()) {
            if (entry.getValue() <= 0L) {
                continue;
            }
            String k = entry.getKey();
            if (k.equals(ownKey)) {
                continue;
            }
            if (k.equals(USSInfrastructure.DYSON_STAR_KEY)) {
                if (targetKind == TARGET_STAR) {
                    return true;
                }
                continue;
            }
            int colon = k.indexOf(':');
            if (colon <= 0) {
                continue;
            }
            if (ownTargetPart.equals(k.substring(colon + 1))) {
                return true;
            }
        }
        return false;
    }

    private static String targetPart(int targetKind, int index) {
        return targetKind == TARGET_STAR ? "star" : "ripple:" + Math.max(0, index);
    }

    /**
     * Whether the structure is fully built is returned when the count reaches target capacity. A partial build renders
     * with an inactive effect until complete.
     */
    public static boolean isBuilt(USSInfrastructure infra, int type, int targetKind, int index, long capacity) {
        return capacity > 0L && infra != null && infra.count(key(type, targetKind, index)) >= capacity;
    }

    /** Whether any target has a fully built structure of the given type is returned. */
    public static boolean anyBuilt(USSInfrastructure infra, int type) {
        if (infra == null || !isValidType(type)) {
            return false;
        }
        long capacity = rippleCapacity();
        if (capacity <= 0L) {
            return false;
        }
        String prefix = prefix(type);
        for (Map.Entry<String, Long> entry : infra.counts()
            .entrySet()) {
            if (entry.getKey()
                .startsWith(prefix) && entry.getValue() >= capacity) {
                return true;
            }
        }
        return false;
    }

    /**
     * The count of active scanned ripples with a fully built structure of the given ripple-scale type is returned as
     * the per-ripple stabilization count for expiry conversion. A ripple counts when the point is an actual field
     * ripple, the point is scanned, and the point shell has reached ripple capacity.
     *
     * @param field   the system ripple field, with null producing 0
     * @param scanned the scanned point indices, with null or empty producing 0
     * @param infra   the system infrastructure, with null producing 0
     * @param type    the ripple-scale infrastructure type, STABILIZER
     * @return the count, always at least 0
     */
    public static int builtOnActiveRipples(USSRippleField field, Collection<Integer> scanned, USSInfrastructure infra,
        int type) {
        if (field == null || scanned == null || scanned.isEmpty() || infra == null || !isValidType(type)) {
            return 0;
        }
        long capacity = rippleCapacity();
        if (capacity <= 0L) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < field.size(); i++) {
            if (scanned.contains(i) && field.isRipple(i) && infra.count(key(type, TARGET_RIPPLE, i)) >= capacity) {
                count++;
            }
        }
        return count;
    }

    /**
     * The next build target for the Continuum Stabilizer is the first ripple in ascending index order whose shell is
     * incomplete. A saturated shell moves the target to the next ripple.
     *
     * @param infra         the system infrastructure
     * @param rippleIndices the ripple point indices in ascending order
     * @return the ripple index, or -1 when every ripple shell is full or the ripple list is empty
     */
    public static int firstIncompleteStabilizerRipple(USSInfrastructure infra, java.util.List<Integer> rippleIndices) {
        if (infra == null || rippleIndices == null) {
            return -1;
        }
        long capacity = rippleCapacity();
        if (capacity <= 0L) {
            return -1;
        }
        for (int index : rippleIndices) {
            if (infra.count(key(STABILIZER, TARGET_RIPPLE, index)) < capacity) {
                return index;
            }
        }
        return -1;
    }

    /** The Voidbase component that builds the given infrastructure type is returned as the builder cell. */
    public static VoidcraftComponent builderComponent(int type) {
        switch (type) {
            case INJECTOR:
                return VoidcraftComponent.STELLAR_INJECTOR;
            case STABILIZER:
                return VoidcraftComponent.CONTINUUM_STABILIZER;
            case LENS:
                return VoidcraftComponent.STELLAR_LENS;
            default:
                return null;
        }
    }
}
