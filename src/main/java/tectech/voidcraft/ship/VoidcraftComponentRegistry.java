package tectech.voidcraft.ship;

import java.util.List;
import java.util.Optional;

/** Component lookups are available for Voidcraft ships. */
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
     * @param bayTier the formed assembly-bay tier, or 0 when the bay is not formed
     */
    public static int maxTierForBay(int bayTier) {
        return Math.max(0, Math.min(MAX_TIER, bayTier));
    }
}
