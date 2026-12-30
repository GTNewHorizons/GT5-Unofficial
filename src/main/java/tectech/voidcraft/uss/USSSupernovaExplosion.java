package tectech.voidcraft.uss;

/**
 * The supernova and hypernova explosion render treatment uses pure phase math that is testable in a bare JVM.
 *
 * <p>
 * The show has pre-collapse, detonation, expansion, afterglow, and collapse phases. The star is shrunk to an ember and
 * detonated into a flash. The shock disc reaches the dome radius, and the core becomes the remnant. GRB jets, surface
 * churn, and orbit-ring flashes are part of the expansion.
 *
 * <p>
 * Every quantity is driven by the synced remaining lifespan. The lifespan burn rate is increased by stellar
 * acceleration relative to the world clock, so the show advances faster. Phase tables have index 0 for supernova and
 * index 1 for hypernova, so the hypernova has the same show hotter and faster.
 */
public final class USSSupernovaExplosion {

    private USSSupernovaExplosion() {
        throw new AssertionError("Math holder");
    }

    public static final float[] DETONATION_START = { 0.05f, 0.04f };

    public static final float[] FLASH_ATTACK = { 0.005f, 0.004f };

    public static final float[] FLASH_GAIN = { 6.0f, 9.0f };

    public static final float[] FLASH_WINDOW = { 0.015f, 0.01f };

    public static final float PRE_COLLAPSE_SCALE = 0.05f;

    public static final float[] PRE_COLLAPLE_LEAD = { 0f, 0f };

    public static final float[] SHELL_TRAVEL_END = { 0.21f, 0.16f };

    public static final float SHELL_ALPHA_PEAK = 0.8f;

    public static final float SHELL_ALPHA_ATTACK = 0.0075f;

    public static final float SHELL_ALPHA_FADE_POWER = 1.0f;

    public static final int[] SHELL_COLOR = { 0xFFB070FF, 0xFF39FF14 };

    public static final float[] JET_FADE_END = { 0.20f, 0.15f };

    public static final float[] JET_ALPHA = { 0.5f, 0.8f };

    public static final float JET_LENGTH_FACTOR = 0.85f;

    public static final float JET_THICKNESS_FACTOR = 0.05f;

    public static final int JET_LAYERS = 4;

    public static final float JET_CORE_RADIUS_FACTOR = 1f / 3f;

    public static final float JET_LAYER_ALPHA_DECAY = 0.55f;

    public static final int JET_CORE_COLOR = 0xFFE8F4FF;

    public static final int JET_OUTER_COLOR = 0xFF70B8FF;

    public static final float CHURN_RADIUS_FACTOR = 1.05f;

    public static final float CHURN_ALPHA = 0.4f;

    public static final float CHURN_PULSE_PERIOD = 8f;

    public static final float CHURN_PULSE_DEPTH = 0.5f;

    public static final float CHURN_SWELL = 0.03f;

    public static final float CHURN_SWELL_PERIOD = 5f;

    public static final float RING_FLASH_ALPHA = 0.7f;

    public static final float RING_FLASH_DECAY = 8f;

    public static final float SHELL_START_FACTOR = 1.05f;

    public static final float[] AFTERGLOW_GAIN = { 1.6f, 2.2f };

    public static final float[] COLLAPSE_START = { 0.21f, 0.16f };

    public static final float[] AFTERGLOW_SETTLE = { 0.05f, 0.04f };

    public static final float[] COLLAPSE_DEPTH = { 0.85f, 0.88f };

    public static final float[] FINAL_FLASH_GAIN = { 5.0f, 7.0f };

    public static final float[] FINAL_FLASH_FRACTION = { 0.06f, 0.05f };

    public static final float DOME_FLASH_ALPHA = 0.5f;

    /** The dome flash radius is slightly inside the space shell to avoid depth z-fighting. */
    public static final float DOME_FLASH_RADIUS_FACTOR = 0.995f;

    public static final float PULSE_PERIOD_TICKS = 60f;

    public static final float PULSE_AMP_SWELL = 0.35f;

    public static final float PULSE_AMP_AFTERGLOW = 0.2f;

    /**
     * The show progress is calculated from the synced remaining lifespan and clamped to [0, 1].
     *
     * @param nominalLifespan the star class nominal lifespan in machine ticks, from
     *                        {@link USSConstants#lifespanForType}. A nonpositive value is mapped to progress 0.
     * @param remaining       the synced remaining lifespan in machine ticks. A negative value is not synced and is
     *                        mapped to the show start. The machine updates this value every tick while burning.
     * @return the progress in [0, 1]
     */
    public static float progress(long nominalLifespan, long remaining) {
        if (nominalLifespan <= 0L) {
            return 0f;
        }
        // A negative remaining value means not synced or the star dying frame and is mapped to the show start. Zero is
        // a real value for the last tick before the remnant takes over.
        if (remaining < 0L) {
            remaining = nominalLifespan;
        }
        if (remaining > nominalLifespan) {
            remaining = nominalLifespan;
        }
        return (float) (1.0 - (double) remaining / (double) nominalLifespan);
    }

    /**
     * The star body layer-gain multiplier is returned for the shared three-layer sphere.
     *
     * <p>
     * The gain has a swelling pulse, detonation flash attack, afterglow decay, and final flash ramp and plateau. The
     * gain is continuous at every phase boundary.
     *
     * @param progress  the show lifetime progress from 0 through 1
     * @param hypernova the class variant, with false for supernova
     * @param time      the animation clock in ticks. The virtual orbit clock advances faster during stellar
     *                  acceleration.
     * @return the gain multiplier, which is nonnegative
     */
    public static float bodyGain(float progress, boolean hypernova, double time) {
        final int v = hypernova ? 1 : 0;
        final float p = clamp01(progress);
        final float det = DETONATION_START[v];
        if (p < det) {
            // The pulse is decayed into the detonation. The flash attack starts from the base gain without a brightness
            // dip or jump at the boundary.
            return 1f + PULSE_AMP_SWELL * (1f - p / det) * pulse(time);
        }
        final float attackEnd = det + FLASH_ATTACK[v];
        if (p < attackEnd) {
            return lerp(1f, FLASH_GAIN[v], smoothstep((p - det) / FLASH_ATTACK[v]));
        }
        final float shellEnd = SHELL_TRAVEL_END[v];
        if (p < shellEnd) {
            final float t = (p - attackEnd) / (shellEnd - attackEnd);
            final float decay = lerp(FLASH_GAIN[v], AFTERGLOW_GAIN[v], t);
            return decay + PULSE_AMP_AFTERGLOW * (1f - t) * pulse(time);
        }
        final float collapse = COLLAPSE_START[v];
        final float settleEnd = Math.max(collapse, shellEnd + AFTERGLOW_SETTLE[v]);
        if (p < settleEnd) {
            final float t = (p - shellEnd) / (settleEnd - shellEnd);
            return lerp(AFTERGLOW_GAIN[v], 1f, t);
        }
        if (p < collapse) {
            return 1f;
        }
        final float w = 1f - collapse;
        if (w <= 0f) {
            return FINAL_FLASH_GAIN[v];
        }
        final float t = (p - collapse) / w;
        final float flashStart = 1f - FINAL_FLASH_FRACTION[v];
        if (t < flashStart) {
            return 1f;
        }
        return lerp(1f, FINAL_FLASH_GAIN[v], (t - flashStart) / (1f - flashStart));
    }

    /**
     * The star body rendered scale is returned for the show.
     *
     * <p>
     * The scale is shrunk to the pre-collapse ember scale and returned to full size while the shock disc expands. The
     * collapse scale is used for the finale. The scale is continuous at every phase boundary.
     *
     * @param progress  the show lifetime progress from 0 through 1
     * @param hypernova the class variant, with false for supernova
     * @return the scale, which is positive
     */
    public static float bodyScale(float progress, boolean hypernova) {
        final int v = hypernova ? 1 : 0;
        final float p = clamp01(progress);
        final float det = DETONATION_START[v];
        final float preEnd = Math.min(det, det - PRE_COLLAPLE_LEAD[v]);
        if (preEnd > 0f && p < preEnd) {
            return lerp(1f, PRE_COLLAPSE_SCALE, smoothstep(p / preEnd));
        }
        final float shellEnd = SHELL_TRAVEL_END[v];
        if (p < det) {
            return PRE_COLLAPSE_SCALE;
        }
        if (p < shellEnd) {
            return lerp(PRE_COLLAPSE_SCALE, 1f, smoothstep((p - det) / (shellEnd - det)));
        }
        return collapseScale(p, hypernova);
    }

    /**
     * The star body collapse scale is returned, with 1.0 for the full rendered radius.
     *
     * <p>
     * The scale is at 1.0 until collapse starts and is then shrunk to {@code 1 − COLLAPSE_DEPTH} with an ease-in curve
     * into the final flash.
     *
     * @param progress  the show lifetime progress from 0 through 1
     * @param hypernova the class variant, with false for supernova
     * @return the scale, which is positive
     */
    public static float collapseScale(float progress, boolean hypernova) {
        final int v = hypernova ? 1 : 0;
        final float p = clamp01(progress);
        final float start = COLLAPSE_START[v];
        final float w = 1f - start;
        if (p < start || w <= 0f) {
            return 1f;
        }
        final float t = (p - start) / w;
        return 1f - COLLAPSE_DEPTH[v] * t * t;
    }

    /**
     * The shock shell travel is returned as an eased fraction of the rim-to-dome distance.
     *
     * <p>
     * The result is -1 before launch, 0 just past the rim, and 1 at the dome radius. The shell is at the dome radius
     * without overshooting.
     *
     * @param progress  the show lifetime progress from 0 through 1
     * @param hypernova the class variant, with false for supernova
     * @return the eased travel fraction, or -1 when the shell is not visible
     */
    public static float shellRadiusFraction(float progress, boolean hypernova) {
        final int v = hypernova ? 1 : 0;
        final float p = clamp01(progress);
        final float det = DETONATION_START[v];
        final float end = SHELL_TRAVEL_END[v];
        if (p < det || end <= det) {
            return -1f;
        }
        final float t = Math.min(1f, (p - det) / (end - det));
        return 1f - (1f - t) * (1f - t);
    }

    /**
     * The shock shell alpha is returned, with 0 for not visible.
     *
     * <p>
     * The alpha has an attack from 0 to the peak alpha at the start of travel and a fade to 0 at the dome radius. The
     * fade curve uses {@link #SHELL_ALPHA_FADE_POWER}.
     *
     * @param progress  the show lifetime progress from 0 through 1
     * @param hypernova the class variant, with false for supernova
     * @return the alpha, which is nonnegative
     */
    public static float shellAlpha(float progress, boolean hypernova) {
        final int v = hypernova ? 1 : 0;
        final float p = clamp01(progress);
        final float det = DETONATION_START[v];
        final float end = SHELL_TRAVEL_END[v];
        if (p <= det || end <= det) {
            return 0f;
        }
        final float attackEnd = det + SHELL_ALPHA_ATTACK;
        final float attack = Math.min(1f, (p - det) / SHELL_ALPHA_ATTACK);
        final float decaySpan = end - attackEnd;
        final float f = decaySpan <= 0f ? 0f : Math.min(1f, Math.max(0f, 1f - (p - attackEnd) / decaySpan));
        return SHELL_ALPHA_PEAK * attack * (float) Math.pow(f, SHELL_ALPHA_FADE_POWER);
    }

    /**
     * The dome flash alpha is returned, with 0 for not visible.
     *
     * <p>
     * The alpha has the peak at detonation and a quadratic decay to 0 over the flash window.
     *
     * @param progress  the show lifetime progress from 0 through 1
     * @param hypernova the class variant, with false for supernova
     * @return the alpha, which is nonnegative
     */
    public static float domeFlashAlpha(float progress, boolean hypernova) {
        final int v = hypernova ? 1 : 0;
        final float p = clamp01(progress);
        final float det = DETONATION_START[v];
        final float win = FLASH_WINDOW[v];
        if (p < det || win <= 0f) {
            return 0f;
        }
        final float f = 1f - (p - det) / win;
        if (f <= 0f) {
            return 0f;
        }
        return DOME_FLASH_ALPHA * f * f;
    }

    /**
     * The GRB jet alpha is returned, with 0 for off.
     *
     * <p>
     * The alpha has an ignition ramp with the detonation flash over the flash attack window and a fade to 0 at the jet
     * fade end. The alpha is continuous at every boundary.
     *
     * @param progress  the show lifetime progress from 0 through 1
     * @param hypernova the class variant, with false for supernova
     * @return the alpha, which is nonnegative
     */
    public static float jetAlpha(float progress, boolean hypernova) {
        final int v = hypernova ? 1 : 0;
        final float p = clamp01(progress);
        final float det = DETONATION_START[v];
        final float end = JET_FADE_END[v];
        if (p < det || end <= det) {
            return 0f;
        }
        final float attackEnd = det + FLASH_ATTACK[v];
        if (p < attackEnd) {
            return JET_ALPHA[v] * smoothstep((p - det) / FLASH_ATTACK[v]);
        }
        if (p >= end) {
            return 0f;
        }
        return JET_ALPHA[v] * (1f - smoothstep((p - attackEnd) / (end - attackEnd)));
    }

    /**
     * The GRB jet layer radius factor is returned as a linear interpolation from the core radius to 1.0.
     *
     * @param layer the jet layer, with 0 for the core beam and {@code JET_LAYERS - 1} for the outer layer
     * @return the factor, which is greater than 0 and at most 1
     */
    public static float jetLayerRadiusFactor(int layer) {
        return lerp(JET_CORE_RADIUS_FACTOR, 1f, (float) layer / (JET_LAYERS - 1));
    }

    /**
     * The GRB jet layer alpha factor is returned with geometric decay towards the outer layer.
     *
     * @param layer the jet layer, with 0 for the core beam and {@code JET_LAYERS - 1} for the outer layer
     * @return the factor, which is greater than 0 and at most 1
     */
    public static float jetLayerAlphaFactor(int layer) {
        return (float) Math.pow(JET_LAYER_ALPHA_DECAY, layer);
    }

    /**
     * The GRB jet layer tint is returned in 0xRRGGBB from the near-white core to the light-blue outer.
     *
     * @param layer the jet layer, with 0 for the core beam and {@code JET_LAYERS - 1} for the outer layer
     * @return the tint in 0xRRGGBB
     */
    public static int jetLayerColor(int layer) {
        return lerpColor(JET_CORE_COLOR, JET_OUTER_COLOR, (float) layer / (JET_LAYERS - 1));
    }

    /**
     * The churn layer alpha is returned with the peak alpha modulated by the fast surface roll and pulse depth.
     *
     * @param time the animation clock in ticks
     * @return the alpha, which is nonnegative
     */
    public static float churnAlpha(double time) {
        return CHURN_ALPHA * (1f + CHURN_PULSE_DEPTH * fastSin(time, CHURN_PULSE_PERIOD));
    }

    /**
     * The churn layer radius factor is returned with the base factor and slow surface breathing swell.
     *
     * @param time the animation clock in ticks
     * @return the factor, which is positive
     */
    public static float churnRadiusFactor(double time) {
        return CHURN_RADIUS_FACTOR + CHURN_SWELL * fastSin(time, CHURN_SWELL_PERIOD);
    }

    /**
     * An orbit ring flash alpha is returned as the shock shell crosses the ring.
     *
     * <p>
     * The alpha is 0 before the crossing, has the peak at the crossing with the shell alpha, and decays exponentially
     * as the shell travels on.
     *
     * @param shellRadius the shock shell current world radius in blocks. A nonpositive value means not launched.
     * @param ringRadius  the planet orbit radius in blocks
     * @param shellAlpha  the shell alpha, which scales the flash
     * @return the additive alpha, which is nonnegative
     */
    public static float ringFlashAlpha(float shellRadius, float ringRadius, float shellAlpha) {
        if (shellRadius <= 0f || ringRadius <= 0f || shellAlpha <= 0f) {
            return 0f;
        }
        final float past = shellRadius - ringRadius;
        if (past < 0f) {
            return 0f;
        }
        return RING_FLASH_ALPHA * shellAlpha * (float) Math.exp(-past / RING_FLASH_DECAY);
    }

    /** The fast churn clock is reduced into the period before the sine using the body pulse precision guard. */
    private static float fastSin(double time, float period) {
        final long p = (long) period;
        final long phase = (long) time % p;
        return (float) Math.sin(phase * 2.0 * Math.PI / p);
    }

    private static float pulse(double time) {
        // The time is reduced into the period before the sine to preserve pulse phase precision on old worlds.
        final long phase = (long) time % (long) PULSE_PERIOD_TICKS;
        return (float) Math.sin(phase * 2.0 * Math.PI / PULSE_PERIOD_TICKS);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static int lerpColor(int a, int b, float t) {
        final int r = Math.round(lerp((a >> 16) & 0xFF, (b >> 16) & 0xFF, t));
        final int g = Math.round(lerp((a >> 8) & 0xFF, (b >> 8) & 0xFF, t));
        final int bl = Math.round(lerp(a & 0xFF, b & 0xFF, t));
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static float smoothstep(float t) {
        final float s = clamp01(t);
        return s * s * (3f - 2f * s);
    }
}
