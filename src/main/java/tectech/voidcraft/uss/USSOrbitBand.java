package tectech.voidcraft.uss;

/** Planet orbit slots are fixed in three bands around a star. */
public enum USSOrbitBand {

    NEAR(2, USSPlanets.MIN_DISTANCE, 6.0),

    MEDIUM(6, 7.0, 17.0),

    FAR(3, 18.0, USSPlanets.MAX_DISTANCE);

    public final int slotCount;

    /** The band's inner radius edge (blocks from the star center, inclusive). */
    public final double minRadius;

    /** The band's outer radius edge (blocks from the star center, inclusive). */
    public final double maxRadius;

    USSOrbitBand(int slotCount, double minRadius, double maxRadius) {
        this.slotCount = slotCount;
        this.minRadius = minRadius;
        this.maxRadius = maxRadius;
    }

    /**
     * @param slot the slot index, {@code 0..slotCount-1}
     * @return the slot's orbit radius (within {@code [minRadius, maxRadius]})
     * @throws IllegalArgumentException if the slot is outside {@code 0..slotCount-1}
     */
    public double slotRadius(int slot) {
        if (slot < 0 || slot >= slotCount) {
            throw new IllegalArgumentException(
                "slot must be in 0.." + (slotCount - 1) + " for " + this + ", got " + slot);
        }
        return minRadius + (slot + 0.5) * (maxRadius - minRadius) / slotCount;
    }

    /** @return the total number of orbit slots across all bands (2 + 6 + 3 = 11). */
    public static int totalSlots() {
        int total = 0;
        for (USSOrbitBand band : values()) {
            total += band.slotCount;
        }
        return total;
    }
}
