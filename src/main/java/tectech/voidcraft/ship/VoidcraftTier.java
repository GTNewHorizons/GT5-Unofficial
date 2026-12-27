package tectech.voidcraft.ship;

/**
 * The three Voidcraft technology tiers, one per endgame voltage: Mk I = UIV, Mk II = UMV, Mk III = UXV.
 *
 * <p>
 * Every component and cover carries one of these levels ({@code getTier()} 1..3):
 * <ul>
 * <li>The frame tiers host covers of their own tier or lower (a UMV frame hosts Mk I and Mk II covers).</li>
 * <li>The utility covers come in Mk I / Mk II / Mk III variants of the same function; the engine and power families
 * are a ladder instead (one family per tier: Nozzle / Ion / Solar at UIV, Fusion at UMV, Antimatter at UXV).</li>
 * <li>The assembler digitizes components up to its assembly-bay tier: a tier-2 bay digitizes Mk I and Mk II.</li>
 * </ul>
 *
 * <p>
 * Plain Java (no Minecraft types) so blueprint validation and the bare-JVM tests can use it; the chat colour of a
 * tier comes from {@code GTValues.TIER_COLORS[voltage()]} on the client side.
 */
public enum VoidcraftTier {

    MK1(1, "Mk I", "UIV", 11),
    MK2(2, "Mk II", "UMV", 12),
    MK3(3, "Mk III", "UXV", 13);

    /** The lowest tier level. */
    public static final int MIN = 1;
    /** The highest tier level. */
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

    /** The tier level (1..3) components store in {@code getTier()}. */
    public int level() {
        return level;
    }

    /** The mark suffix of the tiered variants ("Mk I", "Mk II", "Mk III"). */
    public String mark() {
        return mark;
    }

    /** The voltage name ("UIV", "UMV", "UXV"). */
    public String voltageName() {
        return voltageName;
    }

    /** The GregTech voltage index ({@code GTValues.V} / {@code VN} / {@code TIER_COLORS}). */
    public int voltage() {
        return voltage;
    }

    /** @return the tier for a level, clamped to 1..3. */
    public static VoidcraftTier of(int level) {
        return values()[Math.max(MIN, Math.min(MAX, level)) - 1];
    }
}
