package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import gregtech.api.enums.Materials;

/**
 * The creative debug items' hooks on the machine (add satellites or shell units, step the injector, deplete the
 * star, scan ripples, set the size or lifespan, force the expiry).
 *
 * <p>
 * Split out of {@link MTEUnstableSolarSystem} (it owns the machine state; this class holds the behaviour and reads and
 * writes that state through {@link #m}).
 */
final class USSDebugTools {

    /** The machine this belongs to. */
    final MTEUnstableSolarSystem m;

    USSDebugTools(MTEUnstableSolarSystem m) {
        this.m = m;
    }

    /**
     * Debug path: add Dyson Swarm satellites to this star (no resource cost), clamped by the remaining capacity.
     *
     * @param amount the satellites to add
     * @return the satellites actually added (0 when the star is not ignited, the swarm is saturated, or the
     *         amount is non-positive)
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
     * Debug path: add units to the star's non-Dyson infrastructure shell (the Stellar Injector or the Stellar
     * Gravitational Lens — no resource cost), clamped by the remaining capacity.
     *
     * @param type   the shell's type (a star-scale type)
     * @param amount the units to add
     * @return the units actually added (0 when the star is not ignited, the shell is saturated, or the amount is
     *         non-positive)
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
     * Debug path: one cycle of the Stellar Injector's size step with no tick pacing and no resource cost — the
     * injector buffer is bypassed. Requires the star's shell to be fully built and the star below its size cap.
     *
     * @return the star's new size (0.0 when nothing was stepped)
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
     * Debug path: deplete a fraction of the star's PRIMARY material reserve — the stellar evolution's
     * {@code primaryFraction} read (no resource cost). Each primary material loses the fraction of its
     * ignition-time amount (clamped at 0); a never-siphoned star starts from the full reserve.
     *
     * @param fraction the depletion fraction (negative clamped to 0)
     * @return the units depleted across all materials (0 when not ignited or nothing left to deplete)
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
     * Debug path: reveal (scan) the first ripple whose Continuum Stabilizer shell is not fully built and add units
     * there (no resource cost) — the target's saturation moves the effect to the next ripple.
     *
     * @param amount the units to add (clamped by that shell's remaining capacity)
     * @return the units actually added (0 when the star is not ignited, no ripple has shell room, or the amount is
     *         non-positive)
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
     * @return the index of the first ripple whose Continuum Stabilizer shell is not fully built (-1 when the star
     *         is not ignited or every ripple's shell is full)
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
     * Debug path: reveal (scan) random ripple points — up to {@code count} UNREVEALED ripples picked at random (no
     * resource cost). A point is revealed exactly once (an already-revealed point is never re-picked).
     *
     * @param count the maximum number of ripple points to reveal
     * @return the ripple points actually revealed (0 when the star is not ignited or every ripple point is already
     *         revealed)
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
     * Debug path: set the star's size to the injector's cap (1.5× the original sampled size — no resource cost, the
     * injector's shell and buffer requirements are bypassed).
     *
     * @return the star's new size (0.0 when the star is not ignited or already at the cap)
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
     * Debug path: set the star's remaining lifespan (no resource cost).
     *
     * @param ticks the new remaining lifespan in machine ticks
     * @return the new remaining lifespan (0 when the star is not ignited or the ticks are non-positive)
     */
    public long debugSetLifespanTicks(long ticks) {
        if (m.uss == null || !m.uss.isIgnited() || ticks <= 0L) {
            return 0L;
        }
        m.uss = m.uss.withLifespan(ticks);
        return m.uss.getLifespanRemaining();
    }

    /**
     * Debug path: force the star's expiry NOW (the expiry pipeline runs on the spot — evolution auto-ignites the
     * new star on the upgraded controller, or the system terminates and the controller is consumed).
     *
     * @return true when the expiry pipeline ran (false when the star is not ignited)
     */
    public boolean debugForceExpiry() {
        if (m.uss == null || !m.uss.isIgnited()) {
            return false;
        }
        m.starExpires();
        return true;
    }
}
