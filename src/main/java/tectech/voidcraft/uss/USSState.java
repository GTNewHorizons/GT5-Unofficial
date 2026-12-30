package tectech.voidcraft.uss;

/**
 * The Unstable Solar System star lifecycle is represented by {@link USSState}.
 *
 * @see VoidcraftUSS
 * @see docs/Voidcraft_Implementation_Plan.md
 */
public enum USSState {

    /**
     * The multiblock is built and checked, but the star is in the cold state. The system is ignited on the next tick
     * when a USS Controller is placed in the controller slot.
     */
    COLD,

    /**
     * The star is in the burning state. The remaining lifespan is counted down once per machine tick. The burnt-out
     * state is entered when the remaining lifespan is zero. The controller is consumed, and the system returns to
     * {@link #COLD}.
     */
    IGNITED;

    /**
     * Returns the language key for info-data display.
     */
    public String getLangKey() {
        switch (this) {
            case IGNITED:
                return "tt.voidcraft_uss.state.ignited";
            default:
                return "tt.voidcraft_uss.state.cold";
        }
    }
}
