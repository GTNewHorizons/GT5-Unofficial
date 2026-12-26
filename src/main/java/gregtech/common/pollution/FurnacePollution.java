package gregtech.common.pollution;

public enum FurnacePollution {

    FURNACE(1.0),
    BLAST_FURNACE(2.0),
    SMOKER(2.0),
    IRON_FURNACE(1.2),
    ALCHEMICAL_FURNACE(1.0),
    ADVANCED_ALCHEMICAL_FURNACE(1.0),
    NETHER_FURNACE(0.5),
    SLAB_FURNACE(1.0);

    private final double pollutionMultiplier;

    FurnacePollution(double pollutionMultiplier) {
        this.pollutionMultiplier = pollutionMultiplier;
    }

    public double getPollution() {
        return PollutionConfig.furnacePollutionAmount * pollutionMultiplier;
    }

}
