package tectech.voidcraft.uss;

import tectech.voidcraft.VoidcraftLog;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftNbt;

/**
 * The star's infrastructure, ticked by the machine: the Dyson Swarm and its Satellite Rail Launchers, the Stellar
 * Injector, and the stations' infrastructure builders (Stabilizer, Lens, Matrix parts).
 *
 * <p>
 * Split out of {@link MTEUnstableSolarSystem} (it owns the machine state; this class holds the behaviour and reads and
 * writes that state through {@link #m}).
 */
final class USSInfrastructureTicker {

    /** The machine this belongs to. */
    final MTEUnstableSolarSystem m;

    USSInfrastructureTicker(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    // region star-scale infrastructure (the Dyson Swarm pass — the Satellite Rail Launcher)

    /**
     * One machine tick of the star's infrastructure: the satellite swarm decays proportionally to its count (the
     * per-unit rate is {@link USSInfra#decayPerUnitPerTick()}) — the swarm is the only decaying structure; the
     * built infrastructure shells (injector / stabilizer / lens) never decay.
     */
    void tickStarInfrastructure() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return;
        }
        USSInfrastructure infra = m.uss.getInfrastructure();
        if (infra == null || infra.count(USSInfrastructure.DYSON_STAR_KEY) <= 0L) {
            return;
        }
        // The step's infrastructure carries the (possibly advanced) decay accumulator even when no whole unit was
        // lost — dropping it would stall the accumulator.
        USSInfrastructure.DecayStep step = infra
            .applyDecay(USSInfrastructure.DYSON_STAR_KEY, USSInfra.decayPerUnitPerTick());
        if (step.infrastructure != infra) {
            m.uss = m.uss.withInfrastructure(step.infrastructure);
        }
        if (step.lost > 0L) {
            m.renderSync.syncStarRenderBlock();
        }
    }

    /**
     * One machine tick of the Stellar Injector (active when the star's Injector shell is FULLY BUILT — a shell
     * under construction injects nothing): on the step pace, one size step leaves the injector buffer — the step's
     * cost is the size-scaled cargo amount (the star's CURRENT size squared, see USSStellarEvolution), the star's
     * size rises by one step up to the 1.5x cap (the original sampled size). A step the buffer cannot pay is
     * skipped (no partial consumption); a step that would cross the cap is not started.
     */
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
     * One machine tick of a star-anchored base's Satellite Rail Launchers: a Power Satellite leaves the base's
     * hold for the star's swarm on a fixed pace (one launch per launcher interval), capped at the star's satellite
     * capacity.
     *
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
            return; // the swarm is saturated — no further launches
        }
        // The star's shell slot is exclusive (Dyson Swarm / Stellar Injector / Stellar Gravitational Lens):
        // an injector or lens built on the star — even a partial shell — blocks the swarm.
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
            return; // nothing on board — the countdown advanced, no launch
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
     * One machine tick of a standing base's infrastructure builders (the infrastructure-builder pass): each
     * builder component the base's blueprint carries joins ONE structure unit of its type on the base's anchor
     * target (the star, or the anchor ripple for the Stabilizer) per build interval, drawing the matching
     * component from the base's hold — clamped by the target's shell capacity (its triangle count) and the
     * one-structure-per-target rule. A base anchored to a planet builds nothing.
     *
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
                continue; // m builder does not build on m target kind
            }
            long capacity = USSInfraBuild.capacity(type, targetKind, renderSize);
            String key = USSInfraBuild.key(type, targetKind, index);
            long current = m.uss.getInfrastructure()
                .count(key);
            if (current >= capacity) {
                continue; // the structure is complete
            }
            if (USSInfraBuild.targetOccupiedByOther(m.uss.getInfrastructure(), type, targetKind, index)) {
                continue; // the target already hosts another structure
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
                continue; // nothing on board — the countdown advanced, no unit built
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

    /**
     * Deliver the constructor's on-board infrastructure cargo (the dedicated hold keys) to the build site
     * (unpaced — the site holds them until the finished base's hold receives them at spawn).
     */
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

    /**
     * @return the current star's satellite count (0 when there is no swarm)
     */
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
     * @return the star's size cap — 1.5× the original sampled size (0.0 when not ignited)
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
     * @return the built unit count of that shell (0 when the star is not ignited or none is built)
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
