package tectech.voidcraft.ship;

/**
 * The thruster families a ship may fly with.
 *
 * <p>
 * A ship may mount only ONE engine type (blueprint validation — {@code voidcraft_engine_mismatch}); its stats
 * ({@code engineType}) carry that single id. {@link #NONE} marks a ship with no thruster at all (speed 0 — invalid
 * for digitization anyway: {@code voidcraft_no_engine}).
 *
 * <p>
 * Each tier offers families with different trade-offs (each family is exactly one engine cover):
 *
 * <ul>
 * <li>UIV: {@link #STANDARD} Plasma Nozzle (needs nothing, slowest), {@link #ION} Ion Drive (sips Xenon, heavy power
 * draw), {@link #FUSION_ROCKET} Fusion Rocket (fast, thirsty, long plume).</li>
 * <li>UMV: {@link #MAGNETOPLASMA} Magnetoplasma Drive (the efficient line), {@link #FUSION} Fusion Torch (very fast,
 * wears the hull while firing), {@link #SAIL} Light Sail (free, scaled by the star's brightness).</li>
 * <li>UXV: {@link #ANTIMATTER} Antimatter Torch (fastest raw thrust, ruinous fuel and hull wear), {@link #FIELD} Field
 * Drive (speed ignores the ship's mass, enormous power draw).</li>
 * </ul>
 *
 * <p>
 * The family-wide traits live here: the exhaust plume length a back-mounted thruster needs clear
 * ({@link #exhaustLength()}), the hull wear while firing ({@link #hullWearPerSecond()}), whether thrust scales with
 * starlight ({@link #isStarlightDriven()}) and whether speed ignores mass ({@link #isMassIndependent()}). The per-cover
 * numbers (thrust, mass, draws) live on the cover.
 *
 * <p>
 * This class is plain Java (no Minecraft types) so blueprint validation and the bare-JVM tests can use it; the
 * fuel-FLUID identity for each type lives in the runtime registry ({@code VoidcraftFuel}, post-init phase).
 */
public enum VoidcraftEngineType {

    /** No thruster covers mounted (speed 0). */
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
    /** The Light Sail: no fuel, no power; thrust scales with the star's brightness. Has no exhaust. */
    SAIL(7, 0, 0, false),
    /** The Field Drive: no fuel; speed ignores the ship's mass; an enormous power draw. Has no exhaust. */
    FIELD(8, 0, 0, false);

    /**
     * The reference mass of the Field Drive: a field-driven ship flies at {@code thrust / FIELD_REFERENCE_MASS}
     * whatever it weighs.
     */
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

    /**
     * @return the id this type carries in stats and NBT ({@code vc_engine}).
     */
    public int id() {
        return id;
    }

    /**
     * @param id the id carried in stats and NBT.
     * @return the type for that id, or {@link #NONE} for unknown ids.
     */
    public static VoidcraftEngineType byId(int id) {
        for (VoidcraftEngineType type : values()) {
            if (type.id == id) return type;
        }
        return NONE;
    }

    /**
     * @return true when travel legs burn the tank fluid (Ion, Fusion Rocket, Magnetoplasma, Fusion Torch,
     *         Antimatter Torch).
     */
    public boolean requiresFuel() {
        return fuel;
    }

    /**
     * @return the blocks directly behind a back-mounted thruster of this family that must be free of the ship's own
     *         hull (0 = no exhaust: never blocked).
     */
    public int exhaustLength() {
        return exhaustLength;
    }

    /** @return the integrity a ship of this family loses per second while its engines fire (on top of the clock). */
    public int hullWearPerSecond() {
        return hullWearPerSecond;
    }

    /** @return true when the family's thrust scales with the star's brightness (the Light Sail). */
    public boolean isStarlightDriven() {
        return this == SAIL;
    }

    /** @return true when the family's speed ignores the ship's mass (the Field Drive). */
    public boolean isMassIndependent() {
        return this == FIELD;
    }
}
