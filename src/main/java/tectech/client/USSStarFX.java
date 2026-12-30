package tectech.client;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Random;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import tectech.rendering.EOH.EOHTileEntitySR;
import tectech.thing.block.TileEntityEyeOfHarmony;
import tectech.voidcraft.uss.USSConstants;
import tectech.voidcraft.uss.USSStarRenderType;
import tectech.voidcraft.uss.USSStarType;
import tectech.voidcraft.uss.USSSupernovaExplosion;

/**
 * The client emits sparks for supernova and hypernova shows. The tile renderer registers active shows through
 * {@link #registerShow} and {@link #unregisterShow}. A radial burst occurs at detonation, and a thin spray occurs on
 * each tick while the disc expands.
 */
public class USSStarFX {

    private static final Random RANDOM = new Random();

    private static final Set<TileEntityEyeOfHarmony> SHOWS = new LinkedHashSet<>();

    public static void registerShow(TileEntityEyeOfHarmony te) {
        SHOWS.add(te);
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
            return; // the burst tick has sparks, so skip the per-tick spray
        }
        final float shellEnd = USSSupernovaExplosion.SHELL_TRAVEL_END[v];
        if (progress >= det && progress <= shellEnd && now != te.getExplosionLastSparkTick()) {
            te.setExplosionLastSparkTick(now);
            for (int i = 0; i < EOHTileEntitySR.PARTICLE_SPARKS_PER_TICK; i++) {
                spawnSpark(world, x, y, z, starRadius, EOHTileEntitySR.PARTICLE_SPARK_SPEED_FACTOR, v);
            }
        }
    }

    /**
     * The spark direction is a uniform random direction from the star surface. The class color is mixed toward white.
     */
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

    /**
     * Returns a tint channel mixed toward white by {@link EOHTileEntitySR#PARTICLE_WHITE_MIX} and clamped to 0..255.
     */
    private static int mixTowardWhite(int channel) {
        final int out = (int) Math.floor(channel + (255 - channel) * EOHTileEntitySR.PARTICLE_WHITE_MIX);
        return out < 0 ? 0 : (out > 255 ? 255 : out);
    }
}
