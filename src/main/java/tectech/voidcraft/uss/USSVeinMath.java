package tectech.voidcraft.uss;

import java.util.List;

import org.apache.commons.lang3.tuple.Pair;

import gregtech.api.interfaces.IOreMaterial;

/**
 * Vein-to-dust math for the Unstable Solar System, reimplemented from the legacy Eye of Harmony recipe. The legacy
 * formula uses {@code processDimension} lines 135-141 and the vacuum miner EU formula at line 211.
 */
public final class USSVeinMath {

    /** Stone-dust output multiplier from the legacy recipe. */
    public static final long STONE_DUST_MULTIPLIER = 3L;

    private USSVeinMath() {
        throw new AssertionError("Math helpers");
    }

    /**
     * Sum the positive amounts in a vein definition.
     *
     * @param vein vein entries (material, amount), may be empty
     * @return the summed amount, or 0 for null or empty input
     */
    public static long totalVeinAmount(List<Pair<IOreMaterial, Long>> vein) {
        if (vein == null) {
            return 0L;
        }
        long total = 0L;
        for (Pair<IOreMaterial, Long> entry : vein) {
            if (entry != null && entry.getRight() != null && entry.getRight() > 0) {
                total += entry.getRight();
            }
        }
        return total;
    }

    /**
     * Stone-dust output amount for a vein, using the legacy formula (3 × total vein dust).
     *
     * @param vein vein entries (material, amount), may be empty.
     * @return the stone dust amount.
     */
    public static long stoneDustAmount(List<Pair<IOreMaterial, Long>> vein) {
        return totalVeinAmount(vein) * STONE_DUST_MULTIPLIER;
    }

    /**
     * Vacuum miner EU cost for a mining run: {@code miningTimeSeconds * 2^19 * 20}.
     *
     * @param miningTimeSeconds mining time in seconds (positive duration)
     * @return the EU cost, or 0 for non-positive input
     */
    public static long miningEuCost(long miningTimeSeconds) {
        if (miningTimeSeconds <= 0) {
            return 0L;
        }
        return miningTimeSeconds * (1L << 19) * 20L;
    }
}
