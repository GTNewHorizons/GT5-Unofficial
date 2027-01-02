package tectech.voidcraft.uss;

/**
 * {@link USSPilotWorld} is the game-side seam for {@link USSShipPilot}. The pilot is bare-JVM safe with the executor,
 * ship, and this interface.
 *
 * <p>
 * The {@code MTEUnstableSolarSystem} is the implementation of this seam. The implementation has access to the USS
 * variable space, ripple field, ore reserves, star type, fleet, and world services.
 *
 * <p>
 * Methods do not throw. Corrupt input is handled as null, zero, or a no-op without crashing the ship tick.
 */
public interface USSPilotWorld {

    // region USS variable space (the ship in and output channel shared by the whole fleet)

    /**
     * Returns the string in a USS variable slot.
     *
     * @param slot the USS variable slot clamped to 0..255 by the implementation
     * @return the slot string, or an empty string when unwritten or out of range
     */
    String readVar(int slot);

    /**
     * The string is written to a USS variable slot.
     *
     * @param slot  the USS variable slot clamped to 0..255 by the implementation
     * @param value the string, or an empty string for null
     */
    void writeVar(int slot, String value);

    /**
     * Returns the number of unrevealed ripple points in the RIPPLES_UNSCANNED stat. The result is 0 when the system has
     * a cold star or every point is revealed.
     */
    int unscannedRipples();

    // endregion

    // region leg + target resolution (game-side: USS system, fleet, world)

    /**
     * Returns the resolved destination for a MOVE target. The instruction is skipped when resolution fails.
     *
     * @param target one of the TARGET values from {@link USSProgramDefaults}
     * @param index  the target index, or 0 for index-less targets
     * @param ship   the ship position used for NEAREST_PLANET and SHIP targets
     * @return the resolution, or null when the target cannot be resolved
     */
    USSTargetResult resolveTarget(String target, int index, VoidcraftActiveShip ship);

    /**
     * Returns the duration of a leg in ticks from the shared USSConstants tables. The distance is used for TRAVEL legs.
     * The work tables are used for other leg kinds.
     *
     * @param workKind the leg work kind from {@link USSWorkKind}
     * @param ship     the ship speed and work powers
     * @param distance the leg distance in blocks for travel legs
     * @return the leg duration in ticks, which is positive
     */
    long legTicks(int workKind, VoidcraftActiveShip ship, double distance);

    // endregion

    // region side-effects (the WORK leg done path)

    /**
     * The yield of a completed WORK leg is applied exactly once for the work kind rather than the target. Planet cargo
     * is yielded by a MINE leg, a ripple point is revealed by a SCAN leg, and star cargo is yielded by a SIPHON leg.
     * The reason is logged without a yield for a kind and target mismatch. The target index has -1 for the star, -2 for
     * the ship, and -3 for home.
     *
     * @param ship        the ship cargo receiver
     * @param workKind    the completed leg work kind from {@link USSWorkKind}
     * @param targetKind  the body kind from the preceding MOVE target, or null when the preceding MOVE is absent
     * @param targetIndex the resolved body index
     */
    void onWorkComplete(VoidcraftActiveShip ship, int workKind, String targetKind, int targetIndex);

    /**
     * A framework log line is written through the game logger or a capturing test list.
     *
     * @param ship    the ship identity for the log
     * @param message the log line, which is non-null
     */
    void log(VoidcraftActiveShip ship, String message);

    /**
     * A construction leg is started at the ship hover anchor. The construction site is created or reused from the ship
     * blueprint. The timed part transfer is armed at one part per second per 100 construction power. The site is
     * settled on the first tick when zero parts remain. Construction cannot start when the hover anchor or blueprint is
     * absent, or when a base stands at the anchor.
     *
     * @param ship        the executing ship payload and cargo source
     * @param targetKind  the hover target kind from the MOVE target
     * @param targetIndex the resolved hover body index
     * @return true when work started or the site has zero parts, or false when construction cannot start
     */
    boolean constructStart(VoidcraftActiveShip ship, String targetKind, int targetIndex);

    /**
     * One machine tick of the CONSTRUCT leg is processed. The site pacing countdown is decremented. One part is
     * deposited per ticksPerItem from the ship cargo, limited to the parts still needed. The Voidbase is spawned when
     * the site is complete.
     *
     * @param ship        the executing ship
     * @param targetKind  the hover target kind from the MOVE target
     * @param targetIndex the resolved hover body index
     * @return true while construction is running, or false when the leg is over
     */
    boolean constructTick(VoidcraftActiveShip ship, String targetKind, int targetIndex);

    /**
     * A REPAIR command is started at the executing entity. The target is the executing entity for an empty or SELF
     * parameter, or a co-located fleet member for a fleet index or name. The repair session has the target and pacing.
     *
     * @param ship   the executing entity, which must have a repair bay
     * @param target the target parameter, empty or SELF for the executor, or a fleet index or name
     * @return true when repair started, or false when the entity is a ship, the target is unresolvable or not
     *         co-located, or the target has zero restorable integrity
     */
    boolean repairStart(VoidcraftActiveShip ship, String target);

    /**
     * One machine tick of the in-flight REPAIR is processed. The executor energy buffer is drawn at the repair draw
     * rate, and one integrity is restored per second on the target. The repair is ended at the target loss limit or
     * when the target leaves the shared location.
     *
     * @param ship the executing entity
     * @return true while repair is running, or false when repair is over
     */
    boolean repairTick(VoidcraftActiveShip ship);

    /**
     * A SEND or TAKE cargo transfer is started at the executing ship. The target ship is resolved from a fleet index,
     * name, or NEARBY. The preconditions are a different target ship, logistics power, and a shared location. The paced
     * unit transfer is armed at one cargo unit per USSConstants.transferTicksPerUnit.
     *
     * @param ship      the executing ship
     * @param commandId USSCommand.SEND for ship to target, or USSCommand.TAKE for target to ship
     * @param target    the target ship from a fleet index, name, or NEARBY
     * @param amount    the unit limit of -1 for all units
     * @param filter    the material name filter for all materials when null, empty, or *
     * @return true when transfer started, or false when preconditions fail
     */
    boolean cargoTransferStart(VoidcraftActiveShip ship, int commandId, String target, long amount, String filter);

    /**
     * One machine tick of the in-flight cargo transfer is processed. The pacing countdown is decremented. One cargo
     * unit is moved per USSConstants.transferTicksPerUnit between the ship cargos in the direction set by the command
     * id. The shared location is rechecked each tick. The transfer is ended when the target leaves or stops sharing the
     * location.
     *
     * @param ship      the executing ship
     * @param commandId USSCommand.SEND or USSCommand.TAKE
     * @return true while transfer is running, or false when transfer is over
     */
    boolean cargoTransferTick(VoidcraftActiveShip ship, int commandId);

    /**
     * A STABILIZE window is started at the executing base. The eligibility gates are a STABILIZATION_MATRIX blueprint,
     * an anchored revealed ripple, a fully built Continuum Stabilizer on the anchor ripple, and at least one Field
     * Generator on board. The timed window is armed.
     *
     * @param ship  the executing base, which must be a station
     * @param ticks the positive window length in machine ticks
     * @return true when the window started, or false when eligibility fails
     */
    boolean stabilizeStart(VoidcraftActiveShip ship, long ticks);

    /**
     * One machine tick of the in-flight STABILIZE window is processed. The per-tick matrix draw is paid from the base
     * energy buffer. The window duration, consumption countdown, and consumption are frozen by a shortfall. One Field
     * Generator is consumed per interval from the base cargo. The UXV tier has precedence over UMV for each consumed
     * Field Generator.
     *
     * @param ship the executing base
     * @return true while the window is running, or false when the window ran out or the session is absent
     */
    boolean stabilizeTick(VoidcraftActiveShip ship);

    // endregion
}
