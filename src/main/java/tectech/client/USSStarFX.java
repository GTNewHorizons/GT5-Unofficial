package tectech.client;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Random;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import tectech.rendering.EOH.EOHTileEntitySR;
import tectech.thing.block.TileEntityEyeOfHarmony;
import tectech.voidcraft.uss.USSConstants;
import tectech.voidcraft.uss.USSStarRenderType;
import tectech.voidcraft.uss.USSStarType;
import tectech.voidcraft.uss.USSSupernovaExplosion;

/**
 * The client-side sparks of the supernova/hypernova show. The tile renderer reports which stars are mid-show
 * ({@link #registerShow}/{@link #unregisterShow}); the sparks emit here, from the client tick: one radial burst on
 * the tick the show crosses into detonation, plus a thin spray once per tick while the disc is expanding.
 */
public class USSStarFX {

    private static final Random RANDOM = new Random();

    private static final Logger LOGGER = LogManager.getLogger("USSStarFX");

    private static final Set<TileEntityEyeOfHarmony> SHOWS = new LinkedHashSet<>();

    public static void registerShow(TileEntityEyeOfHarmony te) {
        if (SHOWS.add(te)) {
            LOGGER.info(
                "[USSStarFX] registered star show at ({}, {}, {}), type={}",
                te.xCoord,
                te.yCoord,
                te.zCoord,
                te.getStarRenderType());
        }
    }

    public static void unregisterShow(TileEntityEyeOfHarmony te) {
        SHOWS.remove(te);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        final Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || SHOWS.isEmpty()) return;
        final long now = mc.theWorld.getTotalWorldTime();
        final Iterator<TileEntityEyeOfHarmony> it = SHOWS.iterator();
        while (it.hasNext()) {
            final TileEntityEyeOfHarmony te = it.next();
            final boolean invalid = te.isInvalid();
            final boolean sameWorld = te.getWorldObj() == mc.theWorld;
            final TileEntity atPos = sameWorld ? mc.theWorld.getTileEntity(te.xCoord, te.yCoord, te.zCoord) : null;
            final boolean sameTe = atPos == te;
            if (now % 20L == 0L) {
                LOGGER.info(
                    "[USSStarFX] tick check: invalid={}, sameWorld={}, mapMatch={} (found {}), tePos=({}, {}, {}), progress={}, type={}",
                    invalid,
                    sameWorld,
                    sameTe,
                    atPos == null ? "null"
                        : atPos.getClass()
                            .getSimpleName(),
                    te.xCoord,
                    te.yCoord,
                    te.zCoord,
                    showProgress(te),
                    te.getStarRenderType());
            }
            if (invalid || !sameWorld || !sameTe) {
                it.remove();
                continue;
            }
            spawnExplosionParticles(te, now);
        }
    }

    private static float showProgress(TileEntityEyeOfHarmony te) {
        final boolean hypernova = te.getStarRenderType() == USSStarRenderType.HYPERNOVA;
        return USSSupernovaExplosion.progress(
            USSConstants.lifespanForType(hypernova ? USSStarType.HYPERNOVA : USSStarType.SUPERNOVA),
            te.getStarLifespanRemaining());
    }

    private void spawnExplosionParticles(TileEntityEyeOfHarmony te, long now) {
        final int v = te.getStarRenderType() == USSStarRenderType.HYPERNOVA ? 1 : 0;
        final float progress = showProgress(te);
        final World world = te.getWorldObj();
        final double x = te.xCoord;
        final double y = te.yCoord;
        final double z = te.zCoord;
        final double starRadius = te.getStarSize();

        final float det = USSSupernovaExplosion.DETONATION_START[v];
        final float last = te.getExplosionLastProgress();
        te.setExplosionLastProgress(progress);
        final boolean burst = last >= 0f && last < det && progress >= det;
        if (burst) {
            for (int i = 0; i < EOHTileEntitySR.PARTICLE_BURST_COUNT; i++) {
                spawnSpark(world, x, y, z, starRadius, EOHTileEntitySR.PARTICLE_BURST_SPEED_FACTOR, v);
            }
            LOGGER.info(
                "[USSStarFX] detonation burst: {} sparks at ({}, {}, {}) — progress={}, starRadius={}",
                EOHTileEntitySR.PARTICLE_BURST_COUNT,
                x,
                y,
                z,
                progress,
                starRadius);
            return; // the burst tick carries its own sparks — skip the per-tick spray
        }
        final float shellEnd = USSSupernovaExplosion.SHELL_TRAVEL_END[v];
        if (progress >= det && progress <= shellEnd && now != te.getExplosionLastSparkTick()) {
            te.setExplosionLastSparkTick(now);
            for (int i = 0; i < EOHTileEntitySR.PARTICLE_SPARKS_PER_TICK; i++) {
                spawnSpark(world, x, y, z, starRadius, EOHTileEntitySR.PARTICLE_SPARK_SPEED_FACTOR, v);
            }
        }
    }

    /** One spark: a uniform random direction from the star's surface, the class color mixed toward white. */
    private void spawnSpark(World world, double x, double y, double z, double starRadius, float speedFactor,
        int variant) {
        final float theta = (float) (RANDOM.nextDouble() * 2.0 * Math.PI);
        final float cosPhi = (float) (RANDOM.nextDouble() * 2.0 - 1.0);
        final float sinPhi = (float) Math.sqrt(1.0 - cosPhi * cosPhi);
        final double dx = sinPhi * Math.cos(theta);
        final double dy = cosPhi;
        final double dz = sinPhi * Math.sin(theta);
        final float speed = (float) starRadius * speedFactor;
        final int color = USSSupernovaExplosion.SHELL_COLOR[variant];
        final int r = mixTowardWhite((color >> 16) & 0xFF);
        final int g = mixTowardWhite((color >> 8) & 0xFF);
        final int b = mixTowardWhite(color & 0xFF);
        final USSSparkFX fx = new USSSparkFX(
            world,
            x + 0.5 + dx * starRadius,
            y + 0.5 + dy * starRadius,
            z + 0.5 + dz * starRadius,
            dx * speed,
            dy * speed,
            dz * speed);
        fx.setRBGColorF(r / 255f, g / 255f, b / 255f);
        Minecraft.getMinecraft().effectRenderer.addEffect(fx);
    }

    /** One tint channel mixed toward white by {@link EOHTileEntitySR#PARTICLE_WHITE_MIX} (clamped to 0..255). */
    private static int mixTowardWhite(int channel) {
        final int out = (int) Math.floor(channel + (255 - channel) * EOHTileEntitySR.PARTICLE_WHITE_MIX);
        return out < 0 ? 0 : (out > 255 ? 255 : out);
    }
}
