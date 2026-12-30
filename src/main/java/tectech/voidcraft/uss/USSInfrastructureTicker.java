package tectech.voidcraft.uss;

import tectech.voidcraft.VoidcraftLog;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftNbt;

/** Star infrastructure ticks are advanced by the Unstable Solar System machine. */
final class USSInfrastructureTicker {

    /** The machine this belongs to. */
    final MTEUnstableSolarSystem m;

    USSInfrastructureTicker(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    // region star-scale infrastructure (the Dyson Swarm pass, the Satellite Rail Launcher)

    void tickStarInfrastructure() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return;
        }
        USSInfrastructure infra = m.uss.getInfrastructure();
        if (infra == null || infra.count(USSInfrastructure.DYSON_STAR_KEY) <= 0L) {
            return;
        }
        USSInfrastructure.DecayStep step = infra
            .applyDecay(USSInfrastructure.DYSON_STAR_KEY, USSInfra.decayPerUnitPerTick());
        if (step.infrastructure != infra) {
            m.uss = m.uss.withInfrastructure(step.infrastructure);
        }
        if (step.lost > 0L) {
            m.renderSync.syncStarRenderBlock();
        }
    }

    void tickInjector() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return;
        }
        if (!USSInfraBuild.isBuilt(
            m.uss.getInfrastructure(),
            USSInfraBuild.INJECTOR,
            USSInfraBuild.TARGET_STAR,
            -1,
            infraShellCapacity(USSInfraBuild.INJECTOR, USSInfraBuild.TARGET_STAR, -1))) {
            return;
        }
        double cap = USSStellarEvolution.sizeCap(USSPlanets.sampleStarSize(m.uss.getStarType(), m.uss.getIgnitedAt()));
        if (m.uss.getStarSize() + USSConstants.INJECTOR_SIZE_STEP > cap + 1e-9) {
            return;
        }
        if (++m.injectorStepTicks < USSConstants.INJECTOR_STEP_INTERVAL_TICKS) {
            return;
        }
        m.injectorStepTicks = 0L;
        long cost = USSStellarEvolution.cargoUnitsForSizeDelta(m.uss.getStarSize(), USSConstants.INJECTOR_SIZE_STEP);
        CargoHold buffer = m.uss.getInjectorBuffer();
        if (buffer == null || buffer.usedUnits() < cost) {
            return;
        }
        double oldSize = m.uss.getStarSize();
        m.uss = m.uss.withInjectorBuffer(buffer.removeUnits(cost))
            .withStarSize(oldSize + USSConstants.INJECTOR_SIZE_STEP);
        try {
            VoidcraftLog.info(
                MTEUnstableSolarSystem.LOGGER,
                "[Voidcraft] USS Stellar Injector: star size {} -> {} (buffer -{} units)",
                String.format("%.2f", oldSize),
                String.format("%.2f", oldSize + USSConstants.INJECTOR_SIZE_STEP),
                cost);
        } catch (Throwable ignored) {}
        m.renderSync.syncStarRenderBlock();
    }

    /**
     * @param ship the star-anchored base (the caller guarantees an ignited star and a star anchor)
     */
    void tickSatelliteLauncher(VoidcraftActiveShip ship) {
        VoidcraftBlueprint blueprint = VoidcraftNbt.readBase(ship.getPayload());
        if (blueprint == null || blueprint.count(VoidcraftComponent.SATELLITE_LAUNCHER) <= 0) {
            return;
        }
        long capacity = USSInfra.starSatelliteCapacity(USSPlanets.starRenderSize(m.uss.getStarSize()));
        long current = m.uss.getInfrastructure()
            .count(USSInfrastructure.DYSON_STAR_KEY);
        if (current >= capacity) {
            return;
        }
        USSInfrastructure infra = m.uss.getInfrastructure();
        if (infra.count(USSInfraBuild.key(USSInfraBuild.INJECTOR, USSInfraBuild.TARGET_STAR, -1)) > 0L
            || infra.count(USSInfraBuild.key(USSInfraBuild.LENS, USSInfraBuild.TARGET_STAR, -1)) > 0L) {
            return;
        }
        String uuid = ship.getFlightId();
        long countdown = m.satelliteLaunchCountdowns.getOrDefault(uuid, USSConstants.DYSON_SATELLITE_LAUNCH_INTERVAL)
            - 1;
        if (countdown > 0L) {
            m.satelliteLaunchCountdowns.put(uuid, countdown);
            return;
        }
        m.satelliteLaunchCountdowns.put(uuid, USSConstants.DYSON_SATELLITE_LAUNCH_INTERVAL);
        CargoHold hold = ship.getHold();
        if (hold == null || hold.itemsOf(USSInfra.KEY_POWER_SATELLITE) <= 0L) {
            return;
        }
        ship.setHold(hold.removeItem(USSInfra.KEY_POWER_SATELLITE, 1L));
        m.uss = m.uss.withInfrastructure(
            m.uss.getInfrastructure()
                .addUnits(USSInfrastructure.DYSON_STAR_KEY, 1L));
        if (current % 20L == 0L) {
            m.log(ship, "LAUNCHER: a Power Satellite joined the Dyson Swarm (" + (current + 1L) + "/" + capacity + ")");
        }
        m.renderSync.syncStarRenderBlock();
    }

    /**
     * @param ship the standing base (the caller guarantees a star- or ripple-anchored base on an ignited star)
     */
    void tickInfrastructureBuilder(VoidcraftActiveShip ship) {
        USSBaseAnchor anchor = ship.getAnchor();
        int targetKind = anchor.isStar() ? USSInfraBuild.TARGET_STAR : USSInfraBuild.TARGET_RIPPLE;
        int index = anchor.isRipple() ? anchor.index() : -1;
        VoidcraftBlueprint blueprint = VoidcraftNbt.readBase(ship.getPayload());
        if (blueprint == null) {
            return;
        }
        double renderSize = targetKind == USSInfraBuild.TARGET_STAR ? m.renderSync.starShellRenderSize()
            : USSPlanets.starRenderSize(m.uss.getStarSize());
        for (int type = USSInfraBuild.INJECTOR; type <= USSInfraBuild.LENS; type++) {
            if (blueprint.count(USSInfraBuild.builderComponent(type)) <= 0L) {
                continue;
            }
            if (!USSInfraBuild.isValidTarget(type, targetKind)) {
                continue; // the target kind is invalid for this builder
            }
            long capacity = USSInfraBuild.capacity(type, targetKind, renderSize);
            String key = USSInfraBuild.key(type, targetKind, index);
            long current = m.uss.getInfrastructure()
                .count(key);
            if (current >= capacity) {
                continue; // the structure is complete
            }
            if (USSInfraBuild.targetOccupiedByOther(m.uss.getInfrastructure(), type, targetKind, index)) {
                continue;
            }
            String countdownKey = ship.getFlightId() + '#' + type;
            long countdown = m.infraBuildCountdowns.getOrDefault(countdownKey, USSConstants.INFRA_BUILD_INTERVAL) - 1L;
            if (countdown > 0L) {
                m.infraBuildCountdowns.put(countdownKey, countdown);
                continue;
            }
            m.infraBuildCountdowns.put(countdownKey, USSConstants.INFRA_BUILD_INTERVAL);
            CargoHold hold = ship.getHold();
            String cargoKey = USSInfra.componentKey(type);
            if (hold == null || hold.itemsOf(cargoKey) <= 0L) {
                continue;
            }
            ship.setHold(hold.removeItem(cargoKey, 1L));
            m.uss = m.uss.withInfrastructure(
                m.uss.getInfrastructure()
                    .addUnits(key, 1L));
            if (current % 20L == 0L) {
                m.log(
                    ship,
                    "BUILDER: " + USSInfraBuild
                        .name(type) + " structure " + (current + 1L) + "/" + capacity + " at " + anchor);
            }
            m.renderSync.syncStarRenderBlock();
        }
    }

    void deliverInfraCargo(VoidcraftActiveShip ship, USSBaseSite site) {
        CargoHold hold = ship.getHold();
        if (hold == null) {
            return;
        }
        CargoHold next = hold;
        for (String key : USSInfra.INFRA_CARGO_KEYS) {
            long onBoard = next.itemsOf(key);
            if (onBoard <= 0L) {
                continue;
            }
            long delivered = site.addCargo(key, onBoard);
            if (delivered > 0L) {
                next = next.removeItem(key, delivered);
            }
        }
        if (next != hold) {
            ship.setHold(next);
        }
    }

    /**
     * @return the current star's satellite capacity (0 when the star is not ignited)
     */
    public long starSatelliteCapacity() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return 0L;
        }
        return USSInfra.starSatelliteCapacity(USSPlanets.starRenderSize(m.uss.getStarSize()));
    }

    public long starSatelliteCount() {
        if (m.uss == null) {
            return 0L;
        }
        return m.uss.getInfrastructure()
            .count(USSInfrastructure.DYSON_STAR_KEY);
    }

    /**
     * @return the star's current size (0.0 when not ignited)
     */
    public double starSize() {
        return m.uss != null && m.uss.isIgnited() ? m.uss.getStarSize() : 0.0;
    }

    /**
     * @return the star's size cap, 1.5× the original sampled size (0.0 when not ignited)
     */
    public double starSizeCap() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return 0.0;
        }
        return USSStellarEvolution.sizeCap(USSPlanets.sampleStarSize(m.uss.getStarType(), m.uss.getIgnitedAt()));
    }

    /**
     * @return the remaining fraction (0..1) of the star's primary material reserve (1.0 when not ignited)
     */
    public double starPrimaryFraction() {
        return m.uss != null && m.uss.isIgnited() ? m.uss.primaryFraction() : 1.0;
    }

    /**
     * @param type  the shell's type
     * @param kind  the target kind (the star, or a ripple point by index)
     * @param index the ripple point index (ignored for the star)
     */
    public long infraShellCount(int type, int kind, int index) {
        if (m.uss == null || !m.uss.isIgnited()) {
            return 0L;
        }
        return m.uss.getInfrastructure()
            .count(USSInfraBuild.key(type, kind, index));
    }

    /**
     * @param type  the shell's type
     * @param kind  the target kind (the star, or a ripple point by index)
     * @param index the ripple point index (ignored for the star)
     * @return the build capacity of that shell (0 when the star is not ignited or the type does not build there)
     */
    public long infraShellCapacity(int type, int kind, int index) {
        if (m.uss == null || !m.uss.isIgnited()) {
            return 0L;
        }
        double renderSize = kind == USSInfraBuild.TARGET_STAR ? m.renderSync.starShellRenderSize()
            : USSPlanets.starRenderSize(m.uss.getStarSize());
        return USSInfraBuild.capacity(type, kind, renderSize);
    }

    /**
     * @return the ripple points of the field (0 when the star is not ignited or the field is absent)
     */
    public int ripplePointCount() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return 0;
        }
        USSRippleField field = m.getRippleField();
        return field == null ? 0
            : field.rippleIndices()
                .size();
    }

    /**
     * @return how many of the field's ripple points are revealed (0 when the star is not ignited or the field is
     *         absent)
     */
    public int rippleRevealedCount() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return 0;
        }
        USSRippleField field = m.getRippleField();
        if (field == null) {
            return 0;
        }
        int revealed = 0;
        for (int index : field.rippleIndices()) {
            if (m.uss.isRippleScanned(index)) {
                revealed++;
            }
        }
        return revealed;
    }
}
