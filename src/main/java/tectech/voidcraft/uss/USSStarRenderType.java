package tectech.voidcraft.uss;

/**
 * Extra geometry beyond the shared tinted three-layer sphere is selected by a USS star render type.
 *
 * <p>
 * The render type is pure data and is unit-testable in a bare JVM.
 */
public enum USSStarRenderType {

    /**
     * The standard tinted three-layer sphere is used without extra geometry.
     */
    STANDARD,

    /**
     * The standard star body is combined with magnetic dipole field loops through the core. Field lines emerge from one
     * pole, bulge beyond the star, and re-enter at the other pole.
     */
    MAGNETAR,

    /**
     * The standard star body is combined with a supernova treatment. The detonation flash overdrives layer gains, an
     * additive shock shell expands from the rim to the dome radius, and the final collapse shrinks the core into the
     * remnant. The synced remaining lifespan drives the treatment.
     */
    SUPERNOVA,

    /**
     * The supernova treatment uses a hotter, faster phase table for a hypernova.
     */
    HYPERNOVA;

    /**
     * Resolve a stored ordinal (the render tile's NBT) to a render type.
     *
     * @param ordinal a stored ordinal (any int, including values from older or newer builds)
     * @return the render type for the ordinal, or {@link #STANDARD} for an unknown value (forward-compatible)
     */
    public static USSStarRenderType fromOrdinal(int ordinal) {
        for (USSStarRenderType type : values()) {
            if (type.ordinal() == ordinal) {
                return type;
            }
        }
        return STANDARD;
    }
}
