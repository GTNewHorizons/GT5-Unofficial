package tectech.voidcraft.ship;

import java.util.List;
import java.util.Optional;

/**
 * Lookup facade over the Voidcraft component catalog.
 *
 * <p>
 * The catalog is declared once in {@link VoidcraftComponent} (pass 23: two placeable full blocks — controller and
 * frame — plus seven cover-only function definitions); this registry centralizes meta-value lookups (the
 * world-scanning code in the Voidcraft Assembler only ever talks to this class) and the assembly-bay-tier →
 * max-component-tier gate.
 */
public final class VoidcraftComponentRegistry {

    /** Number of catalog entries (the grid-value space: 1..COUNT). */
    public static final int COUNT = VoidcraftComponent.ALL.length;

    /**
     * PASS 23: the only placeable full blocks (controller + frame). Everything else is a cover-only function.
     */
    public static final List<VoidcraftComponent> FULL_BLOCKS = VoidcraftComponent.PLACEABLE;

    /** Highest component tier in the registry (used to clamp the circuit gate). */
    public static final int MAX_TIER = maxTier();

    private VoidcraftComponentRegistry() {
        throw new AssertionError("Static helpers");
    }

    private static int maxTier() {
        int max = 0;
        for (VoidcraftComponent component : VoidcraftComponent.ALL) {
            max = Math.max(max, component.getTier());
        }
        return max;
    }

    /**
     * @param meta block meta value from the world
     * @return the component for that meta, or empty if the meta is not a Voidcraft component
     */
    public static Optional<VoidcraftComponent> byMeta(int meta) {
        return VoidcraftComponent.fromMeta(meta);
    }

    /**
     * The highest component tier an assembler with the given assembly-bay tier may digitize: the bay tier itself
     * (a tier-1 bay digitizes Mk I / UIV, tier 2 up to Mk II / UMV, tier 3 everything). A bigger bay is the upgrade
     * path for both the build size and the technology level.
     *
     * @param bayTier the formed assembly-bay tier (0 = no bay formed)
     * @return allowed max component tier (0..MAX_TIER; 0 digitizes nothing)
     */
    public static int maxTierForBay(int bayTier) {
        return Math.max(0, Math.min(MAX_TIER, bayTier));
    }
}
