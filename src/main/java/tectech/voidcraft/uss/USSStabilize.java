package tectech.voidcraft.uss;

/**
 * One in-flight STABILIZE leg uses pacing from the Hyperdimensional Stabilization Matrix activation command.
 *
 * <p>
 * The pure session has an energy gate, a fixed-duration countdown, and paced Field Generator consumption. The UXV tier
 * has priority over the UMV tier, and the leg weight is the tier of the last Field Generator consumed.
 *
 * <p>
 * The game side has eligibility gates. The base energy buffer and Field Generator counts are mapped into {@link #tick}.
 * This class moves the session forward.
 *
 * <p>
 * The session uses primitives and is testable in a bare JVM.
 */
public final class USSStabilize {

    /** The session bookkeeping for one in-flight STABILIZE leg is persisted with the system sessions. */
    public static final class Session {

        /** The remaining duration ticks count down through the fixed window. */
        public long ticks;

        /** The countdown to the next Field Generator consumption is armed to the interval and re-armed after each. */
        public long fieldGeneratorTicks;

        /**
         * The tier of the last Field Generator consumed.
         *
         * <p>
         * The weight is 0 before the first consumption, 1 for UMV, and 2 for UXV. See {@link USSConstants}.
         */
        public int weight;
    }

    /** This result is the outcome of one {@link #tick} call. */
    public static final class TickResult {

        /** The window still has duration left when this flag is true. */
        public final boolean running;
        /** This flag is true when the tick consumed one UXV Field Generator. */
        public final boolean consumeUxv;
        /** This flag is true when the tick consumed one UMV Field Generator. */
        public final boolean consumeUmv;

        public TickResult(boolean running, boolean consumeUxv, boolean consumeUmv) {
            this.running = running;
            this.consumeUxv = consumeUxv;
            this.consumeUmv = consumeUmv;
        }
    }

    private USSStabilize() {}

    /** A leg may start when at least one Field Generator of either tier is on board. */
    public static boolean hasFieldGenerators(long umv, long uxv) {
        return umv > 0L || uxv > 0L;
    }

    /**
     * One machine tick of an in-flight leg is processed.
     *
     * <p>
     * The energy gate comes first. A tick the base cannot pay for is a STALL, and the duration, consumption countdown,
     * and consumption freeze until the next tick. A paid tick counts the duration down one and arms the consumption
     * countdown. When the countdown reaches zero, one Field Generator is consumed, UXV before UMV, and the countdown is
     * re-armed. If the onboard counts are zero, the weight is unchanged and the countdown is re-armed.
     *
     * @param session    the in-flight session, mutated
     * @param energyPaid whether the base buffer covered this tick's draw
     * @param umv        UMV Field Generators on board before the tick
     * @param uxv        UXV Field Generators on board before the tick
     * @return the tick outcome, or a non-running result when the session is null
     */
    public static TickResult tick(Session session, boolean energyPaid, long umv, long uxv) {
        if (session == null) {
            return new TickResult(false, false, false);
        }
        if (!energyPaid) {
            return new TickResult(true, false, false); // the stall leaves the session unchanged
        }
        session.ticks--;
        session.fieldGeneratorTicks--;
        boolean consumeUxv = false;
        boolean consumeUmv = false;
        if (session.fieldGeneratorTicks <= 0L) {
            session.fieldGeneratorTicks = USSConstants.STABILIZE_FIELD_GENERATOR_INTERVAL_TICKS;
            if (uxv > 0L) {
                consumeUxv = true;
                session.weight = USSConstants.MATRIX_WEIGHT_UXV;
            } else if (umv > 0L) {
                consumeUmv = true;
                session.weight = USSConstants.MATRIX_WEIGHT_UMV;
            }
        }
        return new TickResult(session.ticks > 0L, consumeUxv, consumeUmv);
    }
}
