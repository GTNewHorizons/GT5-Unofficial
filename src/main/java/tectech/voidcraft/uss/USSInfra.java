package tectech.voidcraft.uss;

/**
 * The Dyson Swarm tuning values are computed from the star catalog.
 *
 * <p>
 * Satellite capacity and decay are functions of the star. The catalog lookups are safe in a bare JVM.
 */
public final class USSInfra {

    /** The cargo key of the Power Satellite (the Dyson Swarm pass's builder payload). */
    public static final String KEY_POWER_SATELLITE = "power_satellite";

    /** The cargo key of the Injector Component (the Stellar Injector's builder payload). */
    public static final String KEY_INJECTOR_COMPONENT = "injector_component";

    /** The cargo key of the Stabilizer Component (the Continuum Stabilizer's builder payload). */
    public static final String KEY_STABILIZER_COMPONENT = "stabilizer_component";

    /** The cargo key of the Lens Component (the Stellar Gravitational Lens's builder payload). */
    public static final String KEY_LENS_COMPONENT = "lens_component";

    /**
     * The infrastructure cargo keys are listed for the CONSTRUCT leg.
     *
     * <p>
     * The CONSTRUCT leg adds these items to the build site as parts.
     *
     * <p>
     * The keys are the Power Satellite, the three builder components, and the UMV and UXV Field Generator tiers.
     */
    public static final String[] INFRA_CARGO_KEYS = { KEY_POWER_SATELLITE, KEY_INJECTOR_COMPONENT,
        KEY_STABILIZER_COMPONENT, KEY_LENS_COMPONENT, USSConstants.FIELD_GENERATOR_UMV,
        USSConstants.FIELD_GENERATOR_UXV };

    private USSInfra() {
        throw new AssertionError("Utility holder");
    }

    /**
     * Returns the cargo key for an infrastructure component type.
     *
     * @return the component cargo key, or null for an unknown type
     */
    public static String componentKey(int type) {
        switch (type) {
            case USSInfraBuild.INJECTOR:
                return KEY_INJECTOR_COMPONENT;
            case USSInfraBuild.STABILIZER:
                return KEY_STABILIZER_COMPONENT;
            case USSInfraBuild.LENS:
                return KEY_LENS_COMPONENT;
            default:
                return null;
        }
    }

    /**
     * The star satellite capacity is computed from the render size.
     *
     * <p>
     * The capacity is proportional to the squared render size and has a minimum of 1. The render size is the star
     * rendered radius.
     *
     * @param starRenderSize the star render size in blocks
     * @return the maximum satellite count
     */
    public static long starSatelliteCapacity(double starRenderSize) {
        double area = starRenderSize * starRenderSize;
        return Math.max(1L, Math.round(USSConstants.DYSON_SATELLITE_CAPACITY_PER_RENDER_AREA * area));
    }

    /**
     * The render size (blocks) of the largest star the catalog defines (the capacity the decay rate calibrates
     * against). An unregistered catalog (bare-JVM tests without a catalog) degrades to the giant maximum.
     *
     * @return the largest catalog star's render size in blocks
     */
    public static double largestStarRenderSize() {
        double maxSize = 10.0;
        for (USSStarDefinition def : USSStarRegistry.all()) {
            maxSize = Math.max(maxSize, def.getSizeMax());
        }
        return USSPlanets.starRenderSize(maxSize);
    }

    /**
     * The decay fraction per satellite per tick is computed from the largest star capacity.
     *
     * <p>
     * The rate corresponds to one satellite per launch interval at the largest fully saturated star. Smaller swarms
     * decay proportionally slower.
     *
     * @return the decay fraction per satellite per tick
     */
    public static double decayPerUnitPerTick() {
        double maxRender = largestStarRenderSize();
        long capacity = starSatelliteCapacity(maxRender);
        return USSConstants.DYSON_SATELLITE_DECAY_FRACTION
            / ((double) USSConstants.DYSON_SATELLITE_LAUNCH_INTERVAL * (double) Math.max(1L, capacity));
    }
}
