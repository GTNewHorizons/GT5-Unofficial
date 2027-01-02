package tectech.voidcraft.ship;

/**
 * The three Voidcraft technology tiers are Mk I, Mk II, and Mk III. Their voltages are UIV, UMV, and UXV.
 *
 * <p>
 * Every component and cover has a tier level from 1 through 3.
 * <ul>
 * <li>Frame tiers host covers of the same tier or a lower tier.</li>
 * <li>Utility covers have Mk I, Mk II, and Mk III variants of the same function. Engine and power families use one
 * family per tier: Nozzle, Ion, or Solar at UIV, Fusion at UMV, and Antimatter at UXV.</li>
 * <li>Components are available to the assembler up to the assembly-bay tier.</li>
 * </ul>
 *
 * <p>
 * The enum uses plain Java and is testable in a bare JVM. Client chat colour comes from
 * {@code GTValues.TIER_COLORS[voltage()]}.
 */
public enum VoidcraftTier {

    MK1(1, "Mk I", "UIV", 11),
    MK2(2, "Mk II", "UMV", 12),
    MK3(3, "Mk III", "UXV", 13);

    public static final int MIN = 1;
    public static final int MAX = 3;

    private final int level;
    private final String mark;
    private final String voltageName;
    private final int voltage;

    VoidcraftTier(int level, String mark, String voltageName, int voltage) {
        this.level = level;
        this.mark = mark;
        this.voltageName = voltageName;
        this.voltage = voltage;
    }

    /** The method returns the tier level from 1 through 3. */
    public int level() {
        return level;
    }

    /** The method returns the mark suffix of the tiered variant. */
    public String mark() {
        return mark;
    }

    /** The method returns the voltage name of the tier. */
    public String voltageName() {
        return voltageName;
    }

    /**
     * The method returns the GregTech voltage index used by {@code GTValues.V}, {@code VN}, and {@code TIER_COLORS}.
     */
    public int voltage() {
        return voltage;
    }

    /** @return the tier for a level, clamped to 1..3. */
    public static VoidcraftTier of(int level) {
        return values()[Math.max(MIN, Math.min(MAX, level)) - 1];
    }
}
