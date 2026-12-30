package tectech.voidcraft.uss;

/** USS balance tables are placeholders with tiers based on legacy Eye of Harmony casings. */
public final class USSConstants {

    /** Lowest valid spacetime compression tier (casing meta 0). */
    public static final int MIN_TIER = 0;

    public static final int MAX_TIER = 8;

    public static final int MAX_SHIPS_PER_USS = 100;

    private USSConstants() {
        throw new AssertionError("Constants holder");
    }

    /**
     * @param tier arbitrary tier value.
     * @return {@code min(MIN_TIER, max(MAX_TIER, tier))}.
     */
    public static int clampTier(int tier) {
        return Math.max(MIN_TIER, Math.min(MAX_TIER, tier));
    }

    /**
     * The lifespan in ticks depends on the star class.
     *
     * <p>
     * Legacy yellow dwarf, white dwarf, and blue giant values are 10, 25, and 5 in-game days.
     *
     * @param starType the star class (null → yellow dwarf, defensive)
     * @return the lifespan in ticks (always > 0)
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

    // region Phase 3 ship flight (placeholder balance, creative-loop friendly, no RNG)

    public static final long TRAVEL_TICKS_MIN = 20L;

    /**
     * Travel-leg time cap in machine ticks (5 min). Pass 26: reverted to the pass-25 cap (see
     * {@link #TRAVEL_TICKS_MIN}).
     */
    public static final long TRAVEL_TICKS_MAX = 6000L;

    public static final long MINE_TICKS_MIN = 90L;

    public static final long MINE_TICKS_MAX = 600L;

    public static final long MINE_POWER_SATURATION = 8L;

    public static final long SCAN_TICKS_MIN = 600L;

    public static final long SCAN_TICKS_MAX = 6000L;

    public static final long SCAN_POWER_SATURATION = 16L;

    public static final double HOVER_ABOVE_PLANET = 0.5;

    public static final double HOVER_ABOVE_STAR = 2.5;

    /** The legacy EoH dome radius remains at its 12.95 default. */
    public static final float SPACE_SHELL_RADIUS = 27.1f;

    public static final long MINER_ORE_DUST_FACTOR = 10L;

    /** Cap on the ore-dust amount per cargo entry (protects the pool and the save file). */
    public static final long MINER_ORE_DUST_CAP = 10_000L;

    public static final double TRAVEL_DISTANCE_SCALE = 200.0;

    public static final double SHIP_SPEED_MULTIPLIER = 5.0;

    /**
     * @param distance the block-separation between the ship's start and target (the solar-system distance)
     * @param speed    ship speed equals thrust divided by mass, with a minimum of 0
     * @return the leg time in ticks (always > 0)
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
     * @param miningPower the ship's total mining power (≤ 0 uses the cap, a broken ship still "mines" slowly).
     * @return the mining time in ticks (always > 0).
     */
    public static long mineTicks(long miningPower) {
        long power = Math.max(1L, Math.min(miningPower, MINE_POWER_SATURATION));
        long ticks = MINE_TICKS_MAX / power;
        return Math.max(MINE_TICKS_MIN, Math.min(MINE_TICKS_MAX, ticks));
    }

    /**
     * @param scanPower the ship's total scan power (≤ 0 uses the cap, a weak scanner still "scans" slowly).
     * @return the scan time in ticks (always > 0).
     */
    public static long scanTicks(long scanPower) {
        long power = Math.max(1L, Math.min(scanPower, SCAN_POWER_SATURATION));
        long ticks = SCAN_TICKS_MAX / power;
        return Math.max(SCAN_TICKS_MIN, Math.min(SCAN_TICKS_MAX, ticks));
    }

    /**
     * @param miningPower the ship's total mining power.
     * @return the dust amount (always ≥ 1).
     */
    public static long minerOreAmount(long miningPower) {
        long amount = Math.max(1L, miningPower) * MINER_ORE_DUST_FACTOR;
        return Math.min(amount, MINER_ORE_DUST_CAP);
    }

    /**
     * The stone-dust amount uses the legacy EoH multiplier.
     *
     * @param miningPower the ship's total mining power
     * @return the stone dust amount (always ≥ 1)
     */
    public static long minerStoneDustAmount(long miningPower) {
        return minerOreAmount(miningPower) * USSVeinMath.STONE_DUST_MULTIPLIER;
    }

    public static final long CONSTRUCT_POWER_PER_ITEM_PER_SECOND = 100L;

    /**
     * @param constructionPower the ship's total construction power (from the payload's {@code vc_construction})
     * @return the ticks per part (always > 0)
     */
    public static long constructTicksPerItem(long constructionPower) {
        long power = constructionPower < 1L ? CONSTRUCT_POWER_PER_ITEM_PER_SECOND : constructionPower;
        return Math.max(1L, 2000L / power);
    }

    // region Starlifter (fluid production, reserve-capped)

    public static final long STARLIFTER_PLASMA_FACTOR = 1_000L;

    public static final long STARLIFTER_PLASMA_CAP = 10_000_000L;

    /**
     * The stellar plasma amount uses the legacy EoH magnitude window.
     *
     * @param siphonPower the ship's total siphon power
     * @return the plasma amount in mB (always ≥ 1)
     */
    public static long starlifterPlasmaAmount(long siphonPower) {
        long amount = Math.max(1L, siphonPower) * STARLIFTER_PLASMA_FACTOR;
        return Math.min(amount, STARLIFTER_PLASMA_CAP);
    }

    // endregion

    public static final long STARLIFT_TICKS_MIN = 90L;

    public static final long STARLIFT_TICKS_MAX = 600L;

    public static final long STARLIFT_POWER_SATURATION = 40L;

    /**
     * @param siphonPower the ship's total siphon power (≤ 0 uses the cap, a broken siphon still "siphons" slowly)
     * @return the siphon time in ticks (always > 0)
     */
    public static long starliftTicks(long siphonPower) {
        long power = Math.max(1L, Math.min(siphonPower, STARLIFT_POWER_SATURATION));
        long ticks = STARLIFT_TICKS_MAX / power;
        return Math.max(STARLIFT_TICKS_MIN, Math.min(STARLIFT_TICKS_MAX, ticks));
    }

    /**
     * @param workKind    the leg's work kind ({@link USSWorkKind})
     * @param miningPower ship mining power (the MINE leg)
     * @param scanPower   ship scan power (the SCAN leg)
     * @param siphonPower ship siphon power (the SIPHON leg)
     * @return the work-leg duration in ticks (always > 0)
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
     * @param state       the leg state from {@link USSShipState}
     * @param distance    the travel-leg block-separation for OUTBOUND and RETURNING
     * @param speed       ship speed equals thrust divided by mass
     * @param workKind    the leg work kind from {@link USSWorkKind}
     * @param miningPower ship mining power
     * @param scanPower   ship scan power
     * @param siphonPower ship siphon power
     * @return the leg duration in ticks, or 0 for an unknown state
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

    public static final long LOGISTICS_POWER_PER_CARGO_PER_SECOND = 1L;

    public static final double SHIP_LOCATION_RADIUS = 2.5;

    public static final double STAR_LOCATION_TOLERANCE = 0.5;

    /**
     * @param logisticsPower the executing ship's logistics power. Values above 0 allow cargo transfer
     * @return the pacing countdown (always ≥ 1)
     */
    public static long transferTicksPerUnit(long logisticsPower) {
        long power = Math.max(1L, logisticsPower);
        return Math.max(1L, 20L * LOGISTICS_POWER_PER_CARGO_PER_SECOND / power);
    }

    // endregion

    // region action energy consumption (every action runs on the ship's energy buffer)

    public static final long WORK_ENERGY_DIVISOR = 10L;

    /** CONSTRUCT energy draw (EU/tick) while the part-transfer leg runs. */
    public static final long CONSTRUCT_ENERGY_PER_TICK = 100L;

    public static final long REPAIR_DRAW = 2000L;

    /**
     * @param workKind the leg work kind from {@link USSWorkKind}
     * @param ship     the active ship for the leg
     * @return the draw in EU/tick, or 0 when idle or powerless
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
     * @param workKind the leg work kind from {@link USSWorkKind}
     * @param ship     the active ship for the leg
     * @return the draw in mB/tick, or 0 when the leg does not use travel fuel
     */
    public static long travelFuelDraw(int workKind, VoidcraftActiveShip ship) {
        if (ship == null || workKind != USSWorkKind.TRAVEL) {
            return 0L;
        }
        return Math.max(0L, ship.getThrusterCount()) * ship.getTravelFuelPerTick();
    }

    /**
     * @param starType the star class (null → yellow dwarf).
     * @return the factor (≥ 0)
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
     * @param starType the star class (null → yellow dwarf).
     * @return the factor (≥ 0)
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
     * @param statSpeed    the ship's stat speed (at a starlight factor of 1)
     * @param engineTypeId the ship's engine family
     * @param starType     the system's star class
     * @return the effective speed (≥ 0)
     */
    public static double effectiveSpeed(double statSpeed, int engineTypeId, USSStarType starType) {
        if (tectech.voidcraft.ship.VoidcraftEngineType.byId(engineTypeId)
            .isStarlightDriven()) {
            return Math.max(0.0, statSpeed * starlightFactor(starType));
        }
        return Math.max(0.0, statSpeed);
    }

    /**
     * @param starType the star class (null → yellow dwarf, defensive).
     * @return the integrity points lost per second (always ≥ 1).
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

    // region dyson swarm (star infrastructure, the Satellite Rail Launcher)

    public static final long DYSON_SATELLITE_LAUNCH_INTERVAL = 10L;

    public static final double DYSON_SATELLITE_CAPACITY_PER_RENDER_AREA = 225.0;

    public static final double DYSON_SATELLITE_DECAY_FRACTION = 0.2;

    // endregion

    // region infrastructure builders (the constructor-built shells, Injector / Stabilizer / Lens)

    public static final long INFRA_BUILD_INTERVAL = 10L;

    /** The Stellar Injector's shell radius margin around the star (added to the star's render size, blocks). */
    public static final float INJECTOR_SHELL_RADIUS_MARGIN = 0.45f;

    public static final float INJECTOR_TRIANGLE_EDGE = 0.45f;

    /** The Stellar Gravitational Lens's shell radius margin around the star (blocks). */
    public static final float LENS_SHELL_RADIUS_MARGIN = 0.60f;

    public static final float LENS_TRIANGLE_EDGE = 0.18f;

    /** The Continuum Stabilizer's small shell radius around a ripple point (blocks). */
    public static final float STABILIZER_SHELL_RADIUS = 0.20f;

    public static final float STABILIZER_TRIANGLE_EDGE = 0.12f;

    // endregion

    // region stellar evolution (acceleration, expiry, injector, stabilization)

    /** Machine ticks between two acceleration-fluid drains of the stellar acceleration (one drain per second). */
    public static final long ACCELERATION_INTERVAL_TICKS = 20L;

    public static final double ORBIT_SPEEDUP_DIVISOR = 10.0;

    public static final long UNIVERSIUM_MB_PER_LITRE = 1000L;

    /** The 100000:1 Spacetime:Universium ratio (mB of Molten Spacetime consumed per litre of Universium). */
    public static final long UNIVERSIUM_SPACETIME_MB_PER_LITRE = 100_000L;

    public static final long UNIVERSIUM_SPACETIME_MB_PER_LITRE_STABILIZED = 1_000L;

    /** Base Universium conversion rate: mB of Molten Spacetime per litre per scanned ripple (10 million). */
    public static final long UNIVERSIUM_RATE_MB_PER_LITRE = 10_000_000L;

    public static final long UNIVERSIUM_RATE_MB_PER_LITRE_STABILIZED = 200_000L;

    /**
     * @param starType the expiring star class (null → yellow dwarf, defensive).
     * @return the yield in mB (always > 0).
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

    public static final long INJECTOR_COST_PER_SIZE_UNIT = 100_000L;

    /** The star size growth per one Stellar Injector step (size units). */
    public static final double INJECTOR_SIZE_STEP = 0.01;

    /** Machine ticks between two Stellar Injector size steps (one step per 50 s). */
    public static final long INJECTOR_STEP_INTERVAL_TICKS = 1000L;

    public static final long INJECTOR_BUFFER_CAPACITY_UNITS = 100_000L;

    /** The lower-tier GregTech component has this UMV cargo item key. */
    public static final String FIELD_GENERATOR_UMV = "field_generator_umv";

    /** The upper-tier GregTech component has this UXV cargo item key. */
    public static final String FIELD_GENERATOR_UXV = "field_generator_uxv";

    /** Effective weight of a UMV-fed stabilization matrix at expiry. */
    public static final int MATRIX_WEIGHT_UMV = 1;

    /** Effective weight of a UXV-fed stabilization matrix at expiry. */
    public static final int MATRIX_WEIGHT_UXV = 2;

    /** Machine ticks between two stabilization-matrix Field Generator consumptions (one per 10 s). */
    public static final long STABILIZE_FIELD_GENERATOR_INTERVAL_TICKS = 2000L;

    public static final long STABILIZE_ENERGY_PER_TICK = 5000L;

    /** The Stabilizer preset's default STABILIZE window length in machine ticks (60 s). */
    public static final long STABILIZE_DEFAULT_TICKS = 1200L;

    // endregion
}
