package tectech.voidcraft.uss;

import gregtech.api.enums.Materials;

/** USSStarMaterial defines one material slot in a USS star. */
public final class USSStarMaterial {

    /** The material (primarily a fluid) in this slot. */
    private final Materials material;

    /** The relative weight of this material (must be > 0 and finite). */
    private final double weight;

    private final long amount;

    public USSStarMaterial(Materials material, double weight, long amount) {
        if (material == null) {
            throw new NullPointerException("material must not be null");
        }
        if (material == Materials._NULL) {
            throw new IllegalArgumentException("material must not be Materials._NULL");
        }
        if (!Double.isFinite(weight) || weight <= 0.0) {
            throw new IllegalArgumentException("weight must be a positive finite number, got " + weight);
        }
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0 (0 = no fluid produced), got " + amount);
        }
        this.material = material;
        this.weight = weight;
        this.amount = amount;
    }

    /**
     * @return the material of this slot (never null, never {@link Materials#_NULL}).
     */
    public Materials getMaterial() {
        return material;
    }

    /**
     * @return the relative weight (always > 0 and finite).
     */
    public double getWeight() {
        return weight;
    }

    public long getAmount() {
        return amount;
    }

    @Override
    public String toString() {
        return "USSStarMaterial[" + material + ", amount=" + amount + " (millions), weight=" + weight + "]";
    }
}
