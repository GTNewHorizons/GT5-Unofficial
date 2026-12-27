package tectech.voidcraft.uss;

/**
 * Balance tables for the Unstable Solar System (EoH rework, Phase 2 vertical slice).
 *
 * <p>
 * The star-class / lifespan tables are <em>placeholder</em> values for the vertical slice; they live here as
 * pure, unit-testable helpers so the Phase 3–6 work (star death, Star Igniter, energy model) can iterate on
 * balance without touching machine code. See {@code docs/Voidcraft_Implementation_Plan.md}.
 *
 * <p>
 * Tier numbers follow the legacy Eye of Harmony spacetime compression casings (metas 0–8).
 */
public final class USSConstants {

    /** Lowest valid spacetime compression tier (casing meta 0). */
    public static final int MIN_TIER = 0;

    /** Highest valid spacetime compression tier (casing meta 8). */
    public static final int MAX_TIER = 8;

    /**
     * Phase 4 pass 5: how many ships a single Unstable Solar System may host in flight simultaneously — a LARGE
     * fleet (dozens–hundreds, user request). All ships share one render block (a fleet anchor) that draws the
     * whole swarm, and each ship hovers at its own deterministic spread position (see {@link USSFleetOrbit}), so
     * the cost of a 100-ship fleet is ~100 small draw calls, not 100 world blocks. The USS rejects a launch once
     * every slot is occupied (the gateway then reports "fully loaded").
     */
    public static final int MAX_SHIPS_PER_USS = 100;

    private USSConstants() {
        throw new AssertionError("Constants holder");
    }

    /**
     * Clamps any value into the valid tier range (the structure only accepts casing metas 0–8 anyway, but the model
     * must never see a value outside that range).
     *
     * @param tier arbitrary tier value.
     * @return {@code min(MIN_TIER, max(MAX_TIER, tier))}.
     */
    public static int clampTier(int tier) {
        return Math.max(MIN_TIER, Math.min(MAX_TIER, tier));
    }

    /**
     * Lifespan in machine ticks for a star class (placeholder balance table — the star class is chosen by the
     * ignition item, so the table is keyed by type). The three mapped legacy classes keep their values (yellow
     * dwarf 10 in-game days, white dwarf 25, blue giant 5); the rest are placeholders: hot giants and transient
     * classes burn shortest, cold remnants and degenerate objects last longest.
     *
     * @param starType the star class (null → yellow dwarf, defensive).
     * @return the lifespan in ticks (always &gt; 0).
     */
    public static long lifespanForType(USSStarType starType) {
        switch (starType == null ? USSStarType.YELLOW_DWARF : starType) {
            case RED_DWARF:
                return 480_000L;
            case WHITE_DWARF:
                return 300_000L;
            case BLACK_DWARF:
                return 900_000L;
            case BLUE_GIANT:
                return 60_000L;
            case RED_GIANT:
                return 36_000L;
            case RED_SUPERGIANT:
                return 24_000L;
            case SUPERNOVA:
                return 6_000L;
            case BLACK_HOLE:
                return 3_600_000L;
            case QUASI_STAR:
                return 12_000L;
            case BLUE_SUPERGIANT:
                return 30_000L;
            case HYPERNOVA:
                return 4_800L;
            case NEUTRON_STAR:
                return 1_800_000L;
            case MAGNETAR:
                return 720_000L;
            case GRAVASTAR:
                return 3_600_000L;
            case QUARK_STAR:
                return 1_440_000L;
            default:
                return 120_000L;
        }
    }

    /**
     * Reserved for the Phase 6 energy model (EU/t the ignited star draws from the global energy map while burning).
     * NOT consumed by the Phase 2 vertical slice — documented here so the table is complete in one place.
     */
    public static long starDrawEUt(USSStarType starType) {
        switch (starType == null ? USSStarType.YELLOW_DWARF : starType) {
            case RED_DWARF:
                return 16L;
            case WHITE_DWARF:
                return 256L;
            case BLACK_DWARF:
                return 32L;
            case BLUE_GIANT:
                return 1024L;
            case RED_GIANT:
                return 2048L;
            case RED_SUPERGIANT:
                return 4096L;
            case SUPERNOVA:
                return 16384L;
            case BLACK_HOLE:
                return 8192L;
            case QUASI_STAR:
                return 16384L;
            case BLUE_SUPERGIANT:
                return 4096L;
            case HYPERNOVA:
                return 32768L;
            case NEUTRON_STAR:
                return 512L;
            case MAGNETAR:
                return 2048L;
            case GRAVASTAR:
                return 8192L;
            case QUARK_STAR:
                return 1024L;
            default:
                return 64L;
        }
    }

    // region Phase 3 ship flight (placeholder balance — creative-loop friendly, no RNG)

    /**
     * Travel-leg time floor in machine ticks (1 s). Pass 26 (user: the "ships are too fast" was a CLIENT-rendering
     * bug — the client never received the travel distance, so it animated every leg at this floor while the server
     * ticked the real (minutes-long) duration): reverted to the pass-25 value. The scale is NOT the problem; the
     * server's calculated travel times are correct.
     */
    public static final long TRAVEL_TICKS_MIN = 20L;

    /**
     * Travel-leg time cap in machine ticks (5 min). Pass 26: reverted to the pass-25 cap (see
     * {@link #TRAVEL_TICKS_MIN}).
     */
    public static final long TRAVEL_TICKS_MAX = 6000L;

    /**
     * Mining-duration floor in machine ticks (4.5 s). Pass 7: the mining leg must be PERCEPTIBLE — with the old
     * 5-tick floor a high-mining-power ship "mined" for 0.25 s, which at 1/16 scale reads as "the ship reaches
     * its destination and turns right back without mining anything" (user report).
     */
    public static final long MINE_TICKS_MIN = 90L;

    /** Mining-duration cap in machine ticks (30 s — the creative loop stays minutes, not hours). */
    public static final long MINE_TICKS_MAX = 600L;

    /**
     * Mining power above which mining time no longer shrinks. Pass 7: at saturation the leg is
     * {@code MINE_TICKS_MAX / MINE_POWER_SATURATION} = 75 ticks (3.75 s) — still a clearly visible mining hover
     * over the planet, even for the strongest creative miner.
     */
    public static final long MINE_POWER_SATURATION = 8L;

    /**
     * Scan-duration floor in machine ticks (30 s). Explorer mechanic: scanning a ripple point must be PERCEPTIBLE —
     * the ship hovers at the point long enough to read as "scanning," not "touching and leaving." Pass 27 (user:
     * "the scanning is too fast — make the base time 10 times longer"): 10× the old 60.
     */
    public static final long SCAN_TICKS_MIN = 600L;

    /**
     * Scan-duration cap in machine ticks (5 min). Pass 27 (user: "the scanning is too fast — make the base time
     * 10 times longer"): 10× the old 600. {@link #SCAN_POWER_SATURATION} is unchanged, so EVERY scan-power level
     * is exactly 10× longer than before (power 1: 600→6000 ticks; power 16: 60→600 ticks).
     */
    public static final long SCAN_TICKS_MAX = 6000L;

    /**
     * Scan power above which scan time no longer shrinks: at saturation a scan is
     * {@code SCAN_TICKS_MAX / SCAN_POWER_SATURATION} ticks — still a clearly visible hover over the point.
     */
    public static final long SCAN_POWER_SATURATION = 16L;

    /**
     * Pass 7/8/9 — the mining hover height: 0.5 blocks above the target planet's SURFACE (user spec: "the
     * destination 0.5 blocks above that planet"). Pass 9: the rendered planet is a unit CUBE of size spec.scale
     * (0.175–0.66 = its edge length; its surface sits 0.5·scale above its center), so the renderer adds HALF that
     * scale on top of this constant — a flat 0.5 over the center would swallow the ship (and the whole laser
     * beam) inside the planets. The ship tracks the planet's live rendered position while working.
     */
    public static final double HOVER_ABOVE_PLANET = 0.5;

    /**
     * Pass 7 — the Starlifter hover height: 2.5 blocks above the star's center (user spec). Clears the largest
     * star (radius ≤ 1.9) with margin.
     */
    public static final double HOVER_ABOVE_STAR = 2.5;

    /**
     * Pass 12 (user: "the space sphere render should grow 2 times bigger") — the Voidcraft space-shell radius:
     * 2× the legacy EoH dome (0.01·17.5·74 = 12.95 blocks). The shell is a property of the VOIDCRAFT structure
     * (now 65×65×65), not of the star — the star and planet SIZES are unchanged, only the dome that contains
     * them doubles. Pass 13 (user: "can be expanded by 1.5 radius while still fitting inside the shell"):
     * +1.5 BLOCKS (not a multiplier) → 27.4. Pass 15 (user: "a bit too big"): −0.3 BLOCKS → 27.1.
     * The legacy EoH machine keeps the 12.95 default (see
     * {@code TileEntityEyeOfHarmony.domeRadius}).
     */
    public static final float SPACE_SHELL_RADIUS = 27.1f;

    /** Ore-dust multiplier: a miner carries {@code miningPower * MINER_ORE_DUST_FACTOR} dust of each tier ore. */
    public static final long MINER_ORE_DUST_FACTOR = 10L;

    /** Cap on the ore-dust amount per cargo entry (protects the pool and the save file). */
    public static final long MINER_ORE_DUST_CAP = 10_000L;

    /**
     * The distance→time scale for travel legs (the stateful-position pass). The travel time is
     * {@code distance · DISTANCE_SCALE / speed} — an ACTUAL measure of distance divided by speed (user spec: "the
     * travel time becomes an actual measure of distance divided by speed"). Pass 26: reverted to the pass-25 value
     * (2000.0 → 200.0) — the "ships are too fast" report was a CLIENT-rendering bug (the client animated every
     * leg at the minimum because it never received the travel distance), not a balance problem. The formula is
     * distance · scale / (speed · {@link #SHIP_SPEED_MULTIPLIER}): a 15-block trip at speed 5 takes
     * {@code 15 · 200 / (5 · 5) = 120} ticks (6 s); a 24-block trip at speed 1 takes 2400 ticks (2 min).
     */
    public static final double TRAVEL_DISTANCE_SCALE = 200.0;

    /**
     * Multiplier applied to every ship's speed in the travel-time math (test aid: ships fly 5× faster, travel
     * legs complete in a fifth of the normal time). Applied in {@link #travelTicks}, which both the server (leg
     * durations) and the client (leg animation) use, so both stay in sync.
     */
    public static final double SHIP_SPEED_MULTIPLIER = 5.0;

    /**
     * One travel leg (USS edge → target, or target → USS edge) in machine ticks, as an ACTUAL measure of distance
     * divided by speed (the stateful-position pass; supersedes pass 18's fixed {@code 300 / speed}).
     *
     * <p>
     * With {@code speed = thrust / mass} (unclamped, see {@code VoidcraftStats.speedFor}) and {@code distance} the
     * block-separation between the ship's start and its target, the leg time is
     * {@code distance · TRAVEL_DISTANCE_SCALE / speed}, clamped to {@link #TRAVEL_TICKS_MIN}–{@link #TRAVEL_TICKS_MAX}
     * so the creative loop stays fast in both directions and a zero-distance leg is still perceptible.
     *
     * @param distance the block-separation between the ship's start and its target (the solar-system distance)
     * @param speed    ship speed = thrust/mass, &gt;= 0 (from the ship stats; unclamped at 1 since pass 18)
     * @return the leg time in ticks (always &gt; 0).
     */
    public static long travelTicks(double distance, double speed) {
        if (speed <= 0.0) {
            return TRAVEL_TICKS_MAX;
        }
        double d = Math.max(0.0, distance);
        long ticks = (long) (d * TRAVEL_DISTANCE_SCALE / (speed * SHIP_SPEED_MULTIPLIER));
        return Math.max(TRAVEL_TICKS_MIN, Math.min(TRAVEL_TICKS_MAX, ticks));
    }

    /**
     * Mining duration in machine ticks for a given mining power: {@code MINE_TICKS_MAX / min(power, saturation)},
     * clamped to {@link #MINE_TICKS_MIN}–{@link #MINE_TICKS_MAX} (pass 7: 3.75 s–30 s window, always a visible
     * mining hover).
     *
     * @param miningPower the ship's total mining power (&lt;= 0 uses the cap — a broken ship still "mines" slowly).
     * @return the mining time in ticks (always &gt; 0).
     */
    public static long mineTicks(long miningPower) {
        long power = Math.max(1L, Math.min(miningPower, MINE_POWER_SATURATION));
        long ticks = MINE_TICKS_MAX / power;
        return Math.max(MINE_TICKS_MIN, Math.min(MINE_TICKS_MAX, ticks));
    }

    /**
     * Scan duration in machine ticks for a given scan power (the Explorer mechanic):
     * {@code SCAN_TICKS_MAX / min(power, saturation)}, clamped to {@link #SCAN_TICKS_MIN}–{@link #SCAN_TICKS_MAX}.
     * Higher scan power → a shorter, still-perceptible hover over the ripple point.
     *
     * @param scanPower the ship's total scan power (&lt;= 0 uses the cap — a weak scanner still "scans" slowly).
     * @return the scan time in ticks (always &gt; 0).
     */
    public static long scanTicks(long scanPower) {
        long power = Math.max(1L, Math.min(scanPower, SCAN_POWER_SATURATION));
        long ticks = SCAN_TICKS_MAX / power;
        return Math.max(SCAN_TICKS_MIN, Math.min(SCAN_TICKS_MAX, ticks));
    }

    /**
     * Ore-dust amount a miner carries per tier ore: {@code min(miningPower * factor, cap)} (at least 1).
     *
     * @param miningPower the ship's total mining power.
     * @return the dust amount (always &gt;= 1).
     */
    public static long minerOreAmount(long miningPower) {
        long amount = Math.max(1L, miningPower) * MINER_ORE_DUST_FACTOR;
        return Math.min(amount, MINER_ORE_DUST_CAP);
    }

    /**
     * Stone-dust amount a miner carries: the legacy EoH multiplier
     * ({@link USSVeinMath#STONE_DUST_MULTIPLIER}) applied to the ore-dust amount.
     *
     * @param miningPower the ship's total mining power.
     * @return the stone dust amount (always &gt;= 1).
     */
    public static long minerStoneDustAmount(long miningPower) {
        return minerOreAmount(miningPower) * USSVeinMath.STONE_DUST_MULTIPLIER;
    }

    /**
     * Voidbase construction pacing: the number of construction-power points that deliver ONE part per second
     * (a Constructor with 100 construction power deposits one part per 20 machine ticks; 200 power, two per second).
     */
    public static final long CONSTRUCT_POWER_PER_ITEM_PER_SECOND = 100L;

    /**
     * Machine ticks per part for the CONSTRUCT leg: one part per second per
     * {@link #CONSTRUCT_POWER_PER_ITEM_PER_SECOND}
     * construction power ({@code 2000 / power}). Power &lt;= 0 degrades to 100 (a blueprint without constructor
     * components still deposits at the base rate), and the per-part time never drops below one tick (a part is
     * never faster than one machine tick).
     *
     * @param constructionPower the ship's total construction power (from the payload's {@code vc_construction})
     * @return the ticks per part (always &gt; 0)
     */
    public static long constructTicksPerItem(long constructionPower) {
        long power = constructionPower < 1L ? CONSTRUCT_POWER_PER_ITEM_PER_SECOND : constructionPower;
        return Math.max(1L, 2000L / power);
    }

    // region Starlifter (fluid production, reserve-capped)

    /**
     * Starlifter plasma multiplier: a starlifter carries {@code siphonPower * STARLIFTER_PLASMA_FACTOR} mB of
     * Stellar Plasma.
     */
    public static final long STARLIFTER_PLASMA_FACTOR = 1_000L;

    /** Cap on the Stellar Plasma amount per cargo entry (mB; keeps the bay pool and the save file bounded). */
    public static final long STARLIFTER_PLASMA_CAP = 10_000_000L;

    /**
     * Stellar Plasma (mB) a starlifter carries from one siphon leg: {@code min(siphonPower * factor, cap)} (at
     * least 1). The same magnitude window as the legacy EoH star outputs (1_152–18_432 mB).
     *
     * @param siphonPower the ship's total siphon (starlifter) power.
     * @return the plasma amount in mB (always &gt;= 1).
     */
    public static long starlifterPlasmaAmount(long siphonPower) {
        long amount = Math.max(1L, siphonPower) * STARLIFTER_PLASMA_FACTOR;
        return Math.min(amount, STARLIFTER_PLASMA_CAP);
    }

    // endregion

    /**
     * Siphon-duration floor in machine ticks (4.5 s): like a mining leg, a siphon leg must be PERCEPTIBLE — the
     * ship hovers at the star long enough to read as "siphoning", not "touching and leaving".
     */
    public static final long STARLIFT_TICKS_MIN = 90L;

    /**
     * Siphon-duration cap in machine ticks (30 s — the creative loop stays minutes, not hours; the same window as
     * mining).
     */
    public static final long STARLIFT_TICKS_MAX = 600L;

    /**
     * Siphon power above which siphon time no longer shrinks: one STAR_SIPHON cover (40 power) saturates the
     * table, so the fastest siphon leg is {@code STARLIFT_TICKS_MAX / STARLIFT_POWER_SATURATION} = 15 ticks,
     * floored at {@link #STARLIFT_TICKS_MIN} — a single-siphon ship siphons for the 4.5 s floor, exactly like a
     * saturated miner mines for its floor.
     */
    public static final long STARLIFT_POWER_SATURATION = 40L;

    /**
     * Siphon duration in machine ticks for a given siphon (starlifter) power:
     * {@code STARLIFT_TICKS_MAX / min(power, saturation)}, clamped to {@link #STARLIFT_TICKS_MIN}–
     * {@link #STARLIFT_TICKS_MAX} (the same shape as {@link #mineTicks}).
     *
     * @param siphonPower the ship's total siphon power (&lt;= 0 uses the cap — a broken siphon still "siphons"
     *                    slowly)
     * @return the siphon time in ticks (always &gt; 0)
     */
    public static long starliftTicks(long siphonPower) {
        long power = Math.max(1L, Math.min(siphonPower, STARLIFT_POWER_SATURATION));
        long ticks = STARLIFT_TICKS_MAX / power;
        return Math.max(STARLIFT_TICKS_MIN, Math.min(STARLIFT_TICKS_MAX, ticks));
    }

    /**
     * The WORK leg duration for a work kind (the hover at the destination): MINE mines ({@link #mineTicks}), SCAN
     * scans ({@link #scanTicks}), SIPHON siphons ({@link #starliftTicks}) — the kind is owned by the work COMMAND
     * (see {@link USSWorkKind}), so the same state ({@code MINING}) serves every work leg. An unknown / travel
     * kind degrades to the mining table (a program hand-edited to a work leg with no kind still runs).
     *
     * @param workKind    the leg's work kind ({@link USSWorkKind})
     * @param miningPower ship mining power (the MINE leg)
     * @param scanPower   ship scan power (the SCAN leg)
     * @param siphonPower ship siphon power (the SIPHON leg)
     * @return the work-leg duration in ticks (always &gt; 0)
     */
    public static long workTicks(int workKind, long miningPower, long scanPower, long siphonPower) {
        switch (workKind) {
            case USSWorkKind.MINE:
                return mineTicks(miningPower);
            case USSWorkKind.SCAN:
                return scanTicks(scanPower);
            case USSWorkKind.SIPHON:
                return starliftTicks(siphonPower);
            default:
                return mineTicks(miningPower);
        }
    }

    /**
     * Duration of one mission leg in machine ticks (persisted per ship for infodata / client animation).
     *
     * @param state       the leg's state ({@link USSShipState#OUTBOUND}/{@link USSShipState#MINING}/
     *                    {@link USSShipState#RETURNING})
     * @param distance    the travel-leg block-separation (the solar-system distance; used for OUTBOUND/RETURNING)
     * @param speed       ship speed = thrust/mass (unclamped)
     * @param workKind    the leg's work kind ({@link USSWorkKind}; used for the MINING state)
     * @param miningPower ship mining power
     * @param scanPower   ship scan power
     * @param siphonPower ship siphon power
     * @return the leg duration in ticks; 0 for unknown states (e.g. {@code DOCKED})
     */
    public static long legTicks(USSShipState state, double distance, double speed, int workKind, long miningPower,
        long scanPower, long siphonPower) {
        if (state == null) {
            return 0L;
        }
        switch (state) {
            case OUTBOUND:
            case RETURNING:
                return travelTicks(distance, speed);
            case MINING:
                return workTicks(workKind, miningPower, scanPower, siphonPower);
            default:
                return 0L;
        }
    }

    // endregion

    // region ship-to-ship cargo transfer (SEND / TAKE)

    /**
     * Logistics power that transfers ONE cargo unit per second (user spec: "1 power = 1 cargo transferred per
     * second" — the single tuning point for the SEND / TAKE transfer rate).
     */
    public static final long LOGISTICS_POWER_PER_CARGO_PER_SECOND = 1L;

    /**
     * The ship radius for a "same location" check (blocks): a ship counts as being AT another ship (the shared
     * location is that ship) when it is within this radius of the other ship's position. Covers the rendezvous
     * nudge (magnitude &le; {@code USSFleetOrbit.MAX_RADIUS} = 2.0, see {@code USSFleetOrbit.nudge}) plus margin.
     */
    public static final double SHIP_LOCATION_RADIUS = 2.5;

    /**
     * The position tolerance for the "at the star" location check (blocks): a ship's server position is the exact
     * leg endpoint, so this only guards against float drift (the gateway anchor sits 2.0 blocks from the star
     * point — far outside it — which is what keeps a fresh gateway ship from counting as "at the star").
     */
    public static final double STAR_LOCATION_TOLERANCE = 0.5;

    /**
     * Machine ticks per cargo unit for a SEND / TAKE transfer at the given logistics power:
     * {@code 20 · LOGISTICS_POWER_PER_CARGO_PER_SECOND / power}, minimum 1 — 1 power = 1 unit/s, 4 power = 1
     * unit/5 ticks, 20 power = 1 unit/tick.
     *
     * @param logisticsPower the executing ship's logistics power (&gt; 0; a ship without it cannot transfer at all)
     * @return the pacing countdown (always &gt;= 1)
     */
    public static long transferTicksPerUnit(long logisticsPower) {
        long power = Math.max(1L, logisticsPower);
        return Math.max(1L, 20L * LOGISTICS_POWER_PER_CARGO_PER_SECOND / power);
    }

    // endregion

    // region action energy consumption (every action runs on the ship's energy buffer)

    /**
     * Work energy draw divisor (EU/tick = power / divisor): a work leg (MINE / SCAN / SIPHON) burns the leg's
     * owning power divided by this — mining power 1000 burns 100 EU/tick.
     */
    public static final long WORK_ENERGY_DIVISOR = 10L;

    /** CONSTRUCT energy draw (EU/tick) while the part-transfer leg runs. */
    public static final long CONSTRUCT_ENERGY_PER_TICK = 100L;

    /**
     * The REPAIR work command draw (EU per integrity point restored; the station restores its repair bays' rate per
     * second — Mk I 1, Mk II 4, Mk III 16 — each point drawn from the executor's
     * energy buffer when the repair boundary fires).
     */
    public static final long REPAIR_DRAW = 2000L;

    /**
     * The energy draw of an active LEG for a ship (EU/tick, the stall model's per-tick cost): a travel leg burns
     * the engine cover's own travel draw ({@link VoidcraftActiveShip#getTravelEnergyPerTick()} per engine cover —
     * the static per-thruster model, the economics live on the cover); a work leg burns its owning power (mining /
     * scan / siphon) divided by {@link #WORK_ENERGY_DIVISOR}; no leg (or a zero-thruster ship) draws nothing.
     *
     * @param workKind the leg's work kind ({@link USSWorkKind}; TRAVEL = a MOVE leg)
     * @param ship     the ship executing the leg (engine type + thruster count / work powers)
     * @return the draw in EU/tick (&ge; 0; 0 = idle or powerless)
     */
    public static long legEnergyDraw(int workKind, VoidcraftActiveShip ship) {
        if (ship == null) {
            return 0L;
        }
        switch (workKind) {
            case USSWorkKind.MINE:
                return Math.max(0L, ship.getMiningPower()) / WORK_ENERGY_DIVISOR;
            case USSWorkKind.SCAN:
                return Math.max(0L, ship.getScanPower()) / WORK_ENERGY_DIVISOR;
            case USSWorkKind.SIPHON:
                return Math.max(0L, ship.getStarlifterPower()) / WORK_ENERGY_DIVISOR;
            default:
                return Math.max(0L, ship.getThrusterCount()) * ship.getTravelEnergyPerTick();
        }
    }

    /**
     * The FUEL draw of an active LEG for a ship (mB/tick, the stall model's per-tick tank cost): a travel leg burns
     * the engine cover's own travel fuel draw ({@link VoidcraftActiveShip#getTravelFuelPerTick()} per engine cover
     * — the cover's stat is 0 for the fuel-less families, so the baseline nozzles burn nothing); every work leg
     * burns nothing.
     *
     * @param workKind the leg's work kind ({@link USSWorkKind}; TRAVEL = a MOVE leg)
     * @param ship     the ship executing the leg (engine type + thruster count)
     * @return the draw in mB/tick (&ge; 0; 0 = no fuel burn)
     */
    public static long travelFuelDraw(int workKind, VoidcraftActiveShip ship) {
        if (ship == null || workKind != USSWorkKind.TRAVEL) {
            return 0L;
        }
        return Math.max(0L, ship.getThrusterCount()) * ship.getTravelFuelPerTick();
    }

    /**
     * The star's brightness factor: scales the starlight power sources (Solar Panel, Stellar Concentrator) and the
     * Light Sail's thrust. A yellow dwarf is 1; hot giants and explosions are brighter; the dark remnants give
     * (almost) nothing. Placeholder balance table, keyed like {@link #starIntegrityLossPerSecond}.
     *
     * @param starType the star class (null → yellow dwarf).
     * @return the factor (&gt;= 0)
     */
    public static double starlightFactor(USSStarType starType) {
        switch (starType == null ? USSStarType.YELLOW_DWARF : starType) {
            case RED_DWARF:
                return 0.4;
            case WHITE_DWARF:
                return 0.6;
            case BLACK_DWARF:
            case BLACK_HOLE:
                return 0.0;
            case BLUE_GIANT:
                return 2.5;
            case RED_GIANT:
                return 1.5;
            case RED_SUPERGIANT:
                return 2.0;
            case SUPERNOVA:
                return 4.0;
            case QUASI_STAR:
            case BLUE_SUPERGIANT:
                return 3.0;
            case HYPERNOVA:
                return 5.0;
            case NEUTRON_STAR:
            case QUARK_STAR:
                return 0.2;
            case MAGNETAR:
                return 0.3;
            case GRAVASTAR:
                return 0.1;
            default:
                return 1.0;
        }
    }

    /**
     * The star's compact-remnant factor: scales the Hawking Collector. The reverse of starlight — the collapsed
     * remnants give the most, ordinary stars nothing. Placeholder balance table.
     *
     * @param starType the star class (null → yellow dwarf).
     * @return the factor (&gt;= 0)
     */
    public static double remnantFactor(USSStarType starType) {
        switch (starType == null ? USSStarType.YELLOW_DWARF : starType) {
            case BLACK_HOLE:
                return 1.5;
            case MAGNETAR:
            case QUARK_STAR:
                return 1.25;
            case NEUTRON_STAR:
            case GRAVASTAR:
                return 1.0;
            case QUASI_STAR:
                return 0.75;
            case WHITE_DWARF:
                return 0.25;
            case BLACK_DWARF:
                return 0.1;
            default:
                return 0.0;
        }
    }

    /**
     * A ship's speed in a system: its stat speed, scaled by the star's brightness for a starlight-driven family (the
     * Light Sail). Computed once at launch — a system's star class never changes under a live fleet (evolution wipes
     * it).
     *
     * @param statSpeed    the ship's stat speed (at a starlight factor of 1)
     * @param engineTypeId the ship's engine family
     * @param starType     the system's star class
     * @return the effective speed (&gt;= 0)
     */
    public static double effectiveSpeed(double statSpeed, int engineTypeId, USSStarType starType) {
        if (tectech.voidcraft.ship.VoidcraftEngineType.byId(engineTypeId)
            .isStarlightDriven()) {
            return Math.max(0.0, statSpeed * starlightFactor(starType));
        }
        return Math.max(0.0, statSpeed);
    }

    /**
     * Integrity loss per SECOND for a ship whose hover body is the star (the star-proximity penalty, tunable per
     * star type; a ship elsewhere in the system loses at the base rate of 1/s). Hot / transient classes erode the
     * hull fastest; cold remnants slowest. Placeholder balance table — the same class that drives
     * {@link #lifespanForType} keys the table.
     *
     * @param starType the star class (null → yellow dwarf, defensive).
     * @return the integrity points lost per second (always &gt;= 1).
     */
    public static int starIntegrityLossPerSecond(USSStarType starType) {
        switch (starType == null ? USSStarType.YELLOW_DWARF : starType) {
            case RED_DWARF:
                return 1;
            case WHITE_DWARF:
                return 3;
            case BLACK_DWARF:
                return 2;
            case BLUE_GIANT:
                return 5;
            case RED_GIANT:
                return 6;
            case RED_SUPERGIANT:
                return 8;
            case SUPERNOVA:
                return 12;
            case BLACK_HOLE:
                return 8;
            case QUASI_STAR:
                return 6;
            case BLUE_SUPERGIANT:
                return 7;
            case HYPERNOVA:
                return 16;
            case NEUTRON_STAR:
                return 5;
            case MAGNETAR:
                return 9;
            case GRAVASTAR:
                return 4;
            case QUARK_STAR:
                return 6;
            default:
                return 2;
        }
    }

    // endregion

    // region dyson swarm (star infrastructure — the Satellite Rail Launcher)

    /**
     * Machine ticks between two satellite launches of ONE Satellite Rail Launcher (one launch per interval: 10
     * ticks = one satellite per second). Multiple launchers in a base each run their own countdown.
     */
    public static final long DYSON_SATELLITE_LAUNCH_INTERVAL = 10L;

    /**
     * Capacity scaling of the star's satellite swarm against the star's RENDER size (blocks):
     * {@code capacity = round(DYSON_SATELLITE_CAPACITY_PER_RENDER_AREA · renderSize²)} (minimum 1). The shell the
     * swarm renders around the star has its area scale the same way, so the count tracks the rendered geometry —
     * ~300 satellites at a main-star-sized star, ~1000 at the largest (giant size 10).
     */
    public static final double DYSON_SATELLITE_CAPACITY_PER_RENDER_AREA = 225.0;

    /**
     * The fraction of the single-launcher-equivalent decay rate that is actually applied: at 1.0, one launcher's
     * launch rate exactly offsets the largest fully-saturated star's decay.
     */
    public static final double DYSON_SATELLITE_DECAY_FRACTION = 0.2;

    // endregion

    // region infrastructure builders (the constructor-built shells — Injector / Stabilizer / Lens)

    /**
     * Machine ticks between two structure units of ONE infrastructure builder (one unit per interval: 10 ticks =
     * one unit per second). Multiple builders of the same type in a base each run their own countdown; the
     * built structures are solid — they do not decay (only the Dyson Swarm does).
     */
    public static final long INFRA_BUILD_INTERVAL = 10L;

    /** The Stellar Injector's shell radius margin around the star (added to the star's render size, blocks). */
    public static final float INJECTOR_SHELL_RADIUS_MARGIN = 0.45f;

    /** The Stellar Injector's shell triangle edge (blocks — much larger panels than the Dyson Swarm's). */
    public static final float INJECTOR_TRIANGLE_EDGE = 0.45f;

    /** The Stellar Gravitational Lens's shell radius margin around the star (blocks). */
    public static final float LENS_SHELL_RADIUS_MARGIN = 0.60f;

    /**
     * The Stellar Gravitational Lens's shell triangle edge (blocks — slightly larger panels than the Dyson Swarm's).
     */
    public static final float LENS_TRIANGLE_EDGE = 0.18f;

    /** The Continuum Stabilizer's small shell radius around a ripple point (blocks). */
    public static final float STABILIZER_SHELL_RADIUS = 0.20f;

    /** The Continuum Stabilizer's shell triangle edge (blocks — a full shell is 80 triangles). */
    public static final float STABILIZER_TRIANGLE_EDGE = 0.12f;

    // endregion

    // region stellar evolution (acceleration, expiry, injector, stabilization)

    /** Machine ticks between two acceleration-fluid drains of the stellar acceleration (one drain per second). */
    public static final long ACCELERATION_INTERVAL_TICKS = 20L;

    /**
     * Orbit-clock speedup divisor (the acceleration's proportional orbit speedup): while an accelerating second is
     * active the USS virtual orbit clock advances {@code 1 + sqrt(consumedMB) / ORBIT_SPEEDUP_DIVISOR} per machine
     * tick instead of 1 (placeholder: 10 000 mB/s -> sqrt 100 -> 11x orbit speed).
     */
    public static final double ORBIT_SPEEDUP_DIVISOR = 10.0;

    /** One litre of Universium = 1000 mB of Molten Universium. */
    public static final long UNIVERSIUM_MB_PER_LITRE = 1000L;

    /** The 100000:1 Spacetime:Universium ratio (mB of Molten Spacetime consumed per litre of Universium). */
    public static final long UNIVERSIUM_SPACETIME_MB_PER_LITRE = 100_000L;

    /**
     * Spacetime:Universium ratio with an active Spacetime Continuum Stabilizer at expiry (1 000 mB of Molten
     * Spacetime consumed per litre of Universium — a 100x cheaper conversion than the base ratio).
     */
    public static final long UNIVERSIUM_SPACETIME_MB_PER_LITRE_STABILIZED = 1_000L;

    /** Base Universium conversion rate: mB of Molten Spacetime per litre per scanned ripple (10 million). */
    public static final long UNIVERSIUM_RATE_MB_PER_LITRE = 10_000_000L;

    /**
     * Universium conversion rate with an active Spacetime Continuum Stabilizer at expiry (200 000 mB per litre per
     * scanned ripple — 50x the base rate).
     */
    public static final long UNIVERSIUM_RATE_MB_PER_LITRE_STABILIZED = 200_000L;

    /**
     * Spacetime yield (mB of Molten Spacetime) an expiring star outputs (placeholder balance table, keyed by type
     * like {@link #lifespanForType}: transient classes yield the most, cold remnants the least).
     *
     * @param starType the expiring star class (null → yellow dwarf, defensive).
     * @return the yield in mB (always &gt; 0).
     */
    public static long spacetimeYieldForType(USSStarType starType) {
        switch (starType == null ? USSStarType.YELLOW_DWARF : starType) {
            case RED_DWARF:
                return 8_000_000L;
            case WHITE_DWARF:
                return 6_000_000L;
            case BLACK_DWARF:
                return 4_000_000L;
            case BLUE_GIANT:
                return 20_000_000L;
            case RED_GIANT:
                return 16_000_000L;
            case RED_SUPERGIANT:
                return 30_000_000L;
            case SUPERNOVA:
                return 50_000_000L;
            case BLACK_HOLE:
                return 40_000_000L;
            case QUASI_STAR:
                return 24_000_000L;
            case BLUE_SUPERGIANT:
                return 36_000_000L;
            case HYPERNOVA:
                return 60_000_000L;
            case NEUTRON_STAR:
                return 25_000_000L;
            case MAGNETAR:
                return 32_000_000L;
            case GRAVASTAR:
                return 45_000_000L;
            case QUARK_STAR:
                return 28_000_000L;
            default:
                return 10_000_000L;
        }
    }

    /** The Stellar Injector's maximum star size as a factor of the original sampled size (the 1.5x cap). */
    public static final double INJECTOR_MAX_SIZE_FACTOR = 1.5;

    /**
     * Cargo units the Stellar Injector consumes per unit of size growth, scaled by the star's CURRENT size squared
     * (the material cost grows with the size of the star — placeholder).
     */
    public static final long INJECTOR_COST_PER_SIZE_UNIT = 100_000L;

    /** The star size growth per one Stellar Injector step (size units). */
    public static final double INJECTOR_SIZE_STEP = 0.01;

    /** Machine ticks between two Stellar Injector size steps (one step per 50 s). */
    public static final long INJECTOR_STEP_INTERVAL_TICKS = 1000L;

    /** The Stellar Injector's cargo buffer capacity (cargo units; 1 unit = 1 item = 100 mB). */
    public static final long INJECTOR_BUFFER_CAPACITY_UNITS = 100_000L;

    /**
     * Hold item key for UMV Field Generator cargo (the Hyperdimensional Stabilization Matrix's lower tier —
     * the GregTech Field Generator item).
     */
    public static final String FIELD_GENERATOR_UMV = "field_generator_umv";

    /**
     * Hold item key for UXV Field Generator cargo (the Hyperdimensional Stabilization Matrix's upper tier —
     * the GregTech Field Generator item).
     */
    public static final String FIELD_GENERATOR_UXV = "field_generator_uxv";

    /** Effective weight of a UMV-fed stabilization matrix at expiry. */
    public static final int MATRIX_WEIGHT_UMV = 1;

    /** Effective weight of a UXV-fed stabilization matrix at expiry. */
    public static final int MATRIX_WEIGHT_UXV = 2;

    /** Machine ticks between two stabilization-matrix Field Generator consumptions (one per 10 s). */
    public static final long STABILIZE_FIELD_GENERATOR_INTERVAL_TICKS = 2000L;

    /** STABILIZE-leg energy draw (EU per machine tick; placeholder). */
    public static final long STABILIZE_ENERGY_PER_TICK = 5000L;

    /** The Stabilizer preset's default STABILIZE window length in machine ticks (60 s). */
    public static final long STABILIZE_DEFAULT_TICKS = 1200L;

    // endregion
}
