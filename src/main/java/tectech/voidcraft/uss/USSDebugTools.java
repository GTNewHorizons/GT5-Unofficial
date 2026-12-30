package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import gregtech.api.enums.Materials;

/**
 * The creative debug hooks for the Unstable Solar System machine.
 *
 * <p>
 * The class has debug hooks for satellites and shell units, injector steps, star reserves, ripple reveals, star size,
 * and lifespan. The machine state belongs to {@link MTEUnstableSolarSystem}. This class reads and writes that state
 * through {@link #m}.
 */
final class USSDebugTools {

    /** The machine state is available through {@code m}. */
    final MTEUnstableSolarSystem m;

    USSDebugTools(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    /**
     * Dyson Swarm satellites are added without a resource cost, up to the remaining star capacity.
     *
     * @param amount the satellites to add
     * @return the satellites actually added, or 0 when the star is not ignited, the swarm is saturated, or the amount
     *         is non-positive
     */
    public long debugAddDysonSatellites(long amount) {
        if (m.uss == null || !m.uss.isIgnited() || amount <= 0L) {
            return 0L;
        }
        long capacity = USSInfra.starSatelliteCapacity(USSPlanets.starRenderSize(m.uss.getStarSize()));
        long toAdd = Math.min(amount, capacity - m.infrastructure.starSatelliteCount());
        if (toAdd <= 0L) {
            return 0L;
        }
        m.uss = m.uss.withInfrastructure(
            m.uss.getInfrastructure()
                .addUnits(USSInfrastructure.DYSON_STAR_KEY, toAdd));
        m.renderSync.syncStarRenderBlock();
        return toAdd;
    }

    /**
     * Stellar Injector or Stellar Gravitational Lens shell units are added without a resource cost, up to the remaining
     * star shell capacity.
     *
     * @param type   the shell type, which is a star-scale type
     * @param amount the units to add
     * @return the units actually added, or 0 when the star is not ignited, the shell is saturated, or the amount is
     *         non-positive
     */
    public long debugAddStarShellUnits(int type, long amount) {
        if (m.uss == null || !m.uss.isIgnited() || amount <= 0L) {
            return 0L;
        }
        String key = USSInfraBuild.key(type, USSInfraBuild.TARGET_STAR, -1);
        long toAdd = Math.min(
            amount,
            m.infrastructure.infraShellCapacity(type, USSInfraBuild.TARGET_STAR, -1)
                - m.infrastructure.infraShellCount(type, USSInfraBuild.TARGET_STAR, -1));
        if (toAdd <= 0L) {
            return 0L;
        }
        m.uss = m.uss.withInfrastructure(
            m.uss.getInfrastructure()
                .addUnits(key, toAdd));
        m.renderSync.syncStarRenderBlock();
        return toAdd;
    }

    /**
     * The Stellar Injector size step is immediate and is free of resource cost. The injector buffer is bypassed. The
     * star shell must be fully built and the star must be below the size cap.
     *
     * @return the new star size, or 0.0 when the size did not change
     */
    public double debugStepInjector() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return 0.0;
        }
        if (!USSInfraBuild.isBuilt(
            m.uss.getInfrastructure(),
            USSInfraBuild.INJECTOR,
            USSInfraBuild.TARGET_STAR,
            -1,
            m.infrastructure.infraShellCapacity(USSInfraBuild.INJECTOR, USSInfraBuild.TARGET_STAR, -1))) {
            return 0.0;
        }
        if (m.uss.getStarSize() + USSConstants.INJECTOR_SIZE_STEP > m.infrastructure.starSizeCap() + 1e-9) {
            return 0.0;
        }
        m.uss = m.uss.withStarSize(m.uss.getStarSize() + USSConstants.INJECTOR_SIZE_STEP);
        m.renderSync.syncStarRenderBlock();
        return m.uss.getStarSize();
    }

    /**
     * A fraction of the star's primary material reserve is depleted without a resource cost. Each primary material
     * loses the fraction of the ignition-time amount, clamped at 0. A star that was never siphoned starts from the full
     * reserve.
     *
     * @param fraction the depletion fraction, with negative values clamped to 0
     * @return the units depleted across all materials, or 0 when the star is not ignited or the reserve is empty
     */
    public long debugDepleteStarPrimary(double fraction) {
        if (m.uss == null || !m.uss.isIgnited() || fraction <= 0.0) {
            return 0L;
        }
        USSStarDefinition definition = USSStarRegistry.byType(m.uss.getStarType());
        if (definition == null) {
            return 0L;
        }
        VoidcraftUSS.MaterialReserve initial = VoidcraftUSS.MaterialReserve
            .fromStar(definition, USSPlanets.sampleStarSize(m.uss.getStarType(), m.uss.getIgnitedAt()));
        VoidcraftUSS.MaterialReserve current = m.uss.getStarFluidReserve();
        if (current == null) {
            current = initial; // a never-siphoned star starts from the full reserve
        }
        long depleted = 0L;
        VoidcraftUSS.MaterialReserve next = current;
        for (Map.Entry<Materials, Long> entry : initial.getRemaining()
            .entrySet()) {
            long amount = Math.round(entry.getValue() * fraction);
            if (amount <= 0L) {
                continue;
            }
            depleted += Math.min(amount, current.remaining(entry.getKey()));
            next = next.mine(entry.getKey(), amount);
        }
        if (depleted <= 0L) {
            return 0L;
        }
        m.uss = m.uss.withStarFluidReserve(next);
        return depleted;
    }

    /**
     * The first ripple with an incomplete Continuum Stabilizer shell is revealed. Units are added there without a
     * resource cost, and a saturated shell moves the target to the next ripple.
     *
     * @param amount the units to add, clamped by the shell's remaining capacity
     * @return the units actually added, or 0 when the star is not ignited, the shell capacity is full, or the amount is
     *         non-positive
     */
    public long debugAddStabilizerToNextRipple(long amount) {
        int index = debugStabilizerTargetRipple();
        if (index < 0 || amount <= 0L) {
            return 0L;
        }
        if (!m.uss.isRippleScanned(index)) {
            m.uss = m.uss.withRippleScanned(index);
        }
        long toAdd = Math.min(
            amount,
            m.infrastructure.infraShellCapacity(USSInfraBuild.STABILIZER, USSInfraBuild.TARGET_RIPPLE, index)
                - m.infrastructure.infraShellCount(USSInfraBuild.STABILIZER, USSInfraBuild.TARGET_RIPPLE, index));
        if (toAdd <= 0L) {
            return 0L;
        }
        m.uss = m.uss.withInfrastructure(
            m.uss.getInfrastructure()
                .addUnits(USSInfraBuild.key(USSInfraBuild.STABILIZER, USSInfraBuild.TARGET_RIPPLE, index), toAdd));
        m.renderSync.syncFleetRenderBlock();
        return toAdd;
    }

    /**
     * The first ripple with an incomplete Continuum Stabilizer shell is targeted.
     *
     * @return the ripple index, or -1 when the star is not ignited or every shell is full
     */
    public int debugStabilizerTargetRipple() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return -1;
        }
        USSRippleField field = m.getRippleField();
        if (field == null) {
            return -1;
        }
        return USSInfraBuild.firstIncompleteStabilizerRipple(m.uss.getInfrastructure(), field.rippleIndices());
    }

    /**
     * Random ripple points are revealed without a resource cost. Up to {@code count} unrevealed ripples are picked at
     * random, and each point is revealed exactly once.
     *
     * @param count the maximum number of ripple points to reveal
     * @return the ripple points actually revealed, or 0 when the star is not ignited or every point is already revealed
     */
    public int debugScanRandomRipples(int count) {
        if (m.uss == null || !m.uss.isIgnited() || count <= 0) {
            return 0;
        }
        USSRippleField field = m.getRippleField();
        if (field == null) {
            return 0;
        }
        List<Integer> candidates = new ArrayList<Integer>();
        for (int index : field.rippleIndices()) {
            if (!m.uss.isRippleScanned(index)) {
                candidates.add(index);
            }
        }
        if (candidates.isEmpty()) {
            return 0;
        }
        Collections.shuffle(candidates, new Random());
        int revealed = 0;
        for (int i = 0; i < Math.min(count, candidates.size()); i++) {
            m.uss = m.uss.withRippleScanned(candidates.get(i));
            revealed++;
        }
        m.renderSync.syncFleetRenderBlock();
        return revealed;
    }

    /**
     * The star size is set to the injector cap, which is 1.5 times the original sampled size. The step is free of
     * resource cost. The injector shell and buffer requirements are bypassed by the step.
     *
     * @return the new star size, or 0.0 when the star is not ignited or already at the cap
     */
    public double debugSetStarSizeToCap() {
        double cap = m.infrastructure.starSizeCap();
        if (cap <= 0.0 || m.uss.getStarSize() + 1e-9 >= cap) {
            return 0.0;
        }
        m.uss = m.uss.withStarSize(cap);
        m.renderSync.syncStarRenderBlock();
        return m.uss.getStarSize();
    }

    /**
     * The star's remaining lifespan is set without a resource cost.
     *
     * @param ticks the new remaining lifespan in machine ticks
     * @return the new remaining lifespan, or 0 when the star is not ignited or the ticks are non-positive
     */
    public long debugSetLifespanTicks(long ticks) {
        if (m.uss == null || !m.uss.isIgnited() || ticks <= 0L) {
            return 0L;
        }
        m.uss = m.uss.withLifespan(ticks);
        return m.uss.getLifespanRemaining();
    }

    /**
     * The star expiry is forced immediately. Evolution auto-ignites the new star on the upgraded controller, or the
     * system terminates and the controller is consumed.
     *
     * @return true when the expiry pipeline ran, or false when the star is not ignited
     */
    public boolean debugForceExpiry() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return false;
        }
        m.starExpires();
        return true;
    }
}
