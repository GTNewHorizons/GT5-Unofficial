package tectech.voidcraft.uss;

/** USSExecutionContext is the game-side seam for program execution. */
public interface USSExecutionContext {

    /**
     * Resolve a program value to a string.
     *
     * @param value the value (LITERAL / VAR / STAT)
     * @return the string (never null: corrupt input degrades to {@code ""})
     */
    String resolve(USSValue value);

    /**
     * @param slot the USS variable slot (the implementation clamps to 0..255)
     * @return the slot's string ({@code ""} when unwritten or out of range)
     */
    String readVar(int slot);

    /**
     * @param slot  the USS variable slot (the implementation clamps to 0..255)
     * @param value the string (null → {@code ""})
     */
    void writeVar(int slot, String value);

    /**
     * @param stat the ship stat (unknown ids → {@code ""})
     * @return the stat's string at this moment (never null)
     */
    String stat(USSShipStat stat);

    USSPosition position();

    /**
     * @param dest the destination
     * @return the distance in blocks from {@link #position()}
     */
    double distanceTo(USSPosition dest);

    /**
     * Resolve a MOVE target to a destination (the target string is one of {@link USSProgramDefaults}' {@code TARGET_*}
     * values. E.g. "STAR", "PLANET" + index, "NEAREST_PLANET", "RIPPLE" + index, "RIPPLE_UNSCANNED", "SHIP" + index,
     * "HOME").
     *
     * @param target the target string
     * @param index  the target index (0 for index-less targets)
     * @return the destination, or null when unresolvable (the executor then SKIPS the instruction)
     */
    USSPosition resolveMoveTarget(String target, int index);

    /**
     * Start a leg.
     *
     * @param dest     the destination (the leg's target position)
     * @param dist     the distance in blocks
     * @param workKind the leg's work kind (see {@link USSWorkKind}): {@link USSWorkKind#TRAVEL} = a travel leg (MOVE).
     *                 A work kind = a work leg at the current target (the kind is owned by the work COMMAND that
     *                 started the leg: MINE / SCAN / SIPHON)
     * @return true when the leg started (false → the executor SKIPS the instruction)
     */
    boolean startLeg(USSPosition dest, double dist, int workKind);

    /** @return true when the active leg (travel or work) has completed */
    boolean legComplete();

    /**
     * Return a deterministic pseudo-random value in {@code [0, bound)}.
     *
     * @param bound the exclusive bound, like {@code java.util.Random}
     * @return a value in {@code [0, bound)}, or 0 when bound is not positive
     */
    int nextInt(int bound);

    /** Begin construction at the executor hover anchor. */
    boolean constructStart();

    /** Advance one construction tick. */
    boolean constructTick();

    /**
     * Begin repair at the executor or a co-located fleet member.
     *
     * @param target the target param (empty or {@code SELF} = the executor, otherwise a fleet index or name)
     * @return true when repair started
     */
    boolean repairStart(String target);

    /** Advance one repair tick. */
    boolean repairTick();

    /**
     * Begin a ship-to-ship cargo transfer.
     *
     * @param commandId the command id ({@code USSCommand.SEND} or {@code USSCommand.TAKE})
     * @param target    the target ship (a fleet index or a ship name)
     * @param amount    the unit limit (-1 = ALL)
     * @param filter    the material name filter (null, empty, or "*" = match all)
     * @return true when the transfer started
     */
    boolean transferStart(int commandId, String target, long amount, String filter);

    /**
     * Advance one cargo transfer tick.
     *
     * @param commandId the command id ({@code USSCommand.SEND} or {@code USSCommand.TAKE})
     * @return true while the transfer is still running
     */
    boolean transferTick(int commandId);

    /**
     * Begin a stabilization window on the executor.
     *
     * @param ticks the window length in machine ticks
     * @return true when the window started
     */
    boolean stabilizeStart(long ticks);

    /** Advance one stabilization tick. */
    boolean stabilizeTick();

    /**
     * Write a framework log line.
     *
     * @param message the line (never null)
     */
    void log(String message);
}
