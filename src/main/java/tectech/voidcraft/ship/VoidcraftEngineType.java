package tectech.voidcraft.ship;

/** VoidcraftEngineType defines the thruster families available to ships. */
public enum VoidcraftEngineType {

    NONE(0, 0, 0, false),
    /** The Plasma Nozzle: no fuel, a light power draw, the slowest thrust-to-mass. */
    STANDARD(1, 3, 0, false),
    /** The Ion Drive: burns a trickle of Xenon, draws heavy power. */
    ION(2, 3, 0, true),
    /** The Fusion Torch: burns Helium-3, very fast, wears the hull while firing. */
    FUSION(3, 8, 1, true),
    /** The Antimatter Torch: burns Semi-Stable Antimatter, the fastest raw thrust, heavy hull wear. */
    ANTIMATTER(4, 10, 3, true),
    /** The Fusion Rocket: burns Deuterium fast, long exhaust plume. */
    FUSION_ROCKET(5, 7, 0, true),
    /** The Magnetoplasma Drive: burns a trickle of Argon, draws very heavy power. */
    MAGNETOPLASMA(6, 4, 0, true),
    /** The Light Sail: no fuel, no power. Thrust scales with the star's brightness. Has no exhaust. */
    SAIL(7, 0, 0, false),
    /** The Field Drive: no fuel. Speed ignores the ship's mass. An enormous power draw. Has no exhaust. */
    FIELD(8, 0, 0, false);

    public static final long FIELD_REFERENCE_MASS = 200L;

    private final int id;
    private final int exhaustLength;
    private final int hullWearPerSecond;
    private final boolean fuel;

    VoidcraftEngineType(int id, int exhaustLength, int hullWearPerSecond, boolean fuel) {
        this.id = id;
        this.exhaustLength = exhaustLength;
        this.hullWearPerSecond = hullWearPerSecond;
        this.fuel = fuel;
    }

    public int id() {
        return id;
    }

    public static VoidcraftEngineType byId(int id) {
        for (VoidcraftEngineType type : values()) {
            if (type.id == id) return type;
        }
        return NONE;
    }

    public boolean requiresFuel() {
        return fuel;
    }

    public int exhaustLength() {
        return exhaustLength;
    }

    public int hullWearPerSecond() {
        return hullWearPerSecond;
    }

    /** @return true when the family's thrust scales with the star's brightness (the Light Sail). */
    public boolean isStarlightDriven() {
        return this == SAIL;
    }

    public boolean isMassIndependent() {
        return this == FIELD;
    }
}
