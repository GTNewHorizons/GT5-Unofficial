package tectech.voidcraft.uss;

import gregtech.api.enums.Materials;

/**
 * Stores one planet ore type, reserve amount, and selection weight.
 *
 * <p>
 * The registration stores these values without interpreting them. All fields are final and validated at construction.
 */
public final class USSPlanetOre {

    /** The GT material for this ore. */
    private final Materials oreType;

    /** The reserve amount in millions. */
    private final long amount;

    /** The relative weight for weighted selection. */
    private final double weight;

    /**
     * Creates an ore entry with validated values.
     *
     * @param oreType the GT material with a non-null value other than {@link Materials#_NULL}
     * @param amount  the nonnegative reserve amount in millions
     * @param weight  the positive finite selection weight
     * @throws NullPointerException     if {@code oreType} is null
     * @throws IllegalArgumentException if a value is invalid
     */
    public USSPlanetOre(Materials oreType, long amount, double weight) {
        if (oreType == null) {
            throw new NullPointerException("oreType must not be null");
        }
        if (oreType == Materials._NULL) {
            throw new IllegalArgumentException("oreType must not be Materials._NULL");
        }
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0, got " + amount);
        }
        if (!Double.isFinite(weight) || weight <= 0.0) {
            throw new IllegalArgumentException("weight must be a positive finite number, got " + weight);
        }
        this.oreType = oreType;
        this.amount = amount;
        this.weight = weight;
    }

    /** Returns the GT material. */
    public Materials getOreType() {
        return oreType;
    }

    /** Returns the reserve amount in millions. */
    public long getAmount() {
        return amount;
    }

    /** Returns the relative selection weight. */
    public double getWeight() {
        return weight;
    }

    @Override
    public String toString() {
        return "USSPlanetOre[" + oreType + ", amount=" + amount + " (millions), weight=" + weight + "]";
    }
}
