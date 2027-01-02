package tectech.rendering.EOH;

import static tectech.rendering.EOH.EOHRenderingUtils.renderOuterSpaceShell;

import java.awt.Color;

import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.IItemRenderer;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import gregtech.common.render.shader.RenderState;
import tectech.Reference;
import tectech.client.USSStarFX;
import tectech.thing.block.TileEntityEyeOfHarmony;
import tectech.voidcraft.uss.USSConstants;
import tectech.voidcraft.uss.USSInfraBuild;
import tectech.voidcraft.uss.USSStarRenderType;
import tectech.voidcraft.uss.USSStarType;
import tectech.voidcraft.uss.USSSupernovaExplosion;

public class EOHTileEntitySR extends TileEntitySpecialRenderer {

    public static final ResourceLocation STAR_LAYER_0 = new ResourceLocation(Reference.MODID, "models/StarLayer0.png");
    public static final ResourceLocation STAR_LAYER_1 = new ResourceLocation(Reference.MODID, "models/StarLayer1.png");
    public static final ResourceLocation STAR_LAYER_2 = new ResourceLocation(Reference.MODID, "models/StarLayer2.png");

    private static final float STAR_RESCALE = 0.2f;
    private static final float SPEED_SCALE = 0.1f; // keep your old tuning

    private static final Matrix4f eyeModel = new Matrix4f();

    /** The detonation burst's spark count (one radial spray of class-colored sparks when the shell launches). */
    public static final int PARTICLE_BURST_COUNT = 240;

    /**
     * The detonation burst's initial speed as a multiple of the star radius.
     *
     * <p>
     * Spark friction produces about ten times the initial travel distance of the spray. The speed factor results in a
     * spray a few star radii out.
     */
    public static final float PARTICLE_BURST_SPEED_FACTOR = 0.25f;

    /** The continuous sparks' per-tick emission while the shell is expanding. */
    public static final int PARTICLE_SPARKS_PER_TICK = 3;

    /** The continuous sparks' initial speed, × the star's radius. */
    public static final float PARTICLE_SPARK_SPEED_FACTOR = 0.1f;

    /** How far the spark colors mix toward white (the hot-core look over the class color). */
    public static final float PARTICLE_WHITE_MIX = 0.5f;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {

        if (!(tile instanceof TileEntityEyeOfHarmony te)) return;

        World world = te.getWorldObj();
        if (world == null) return; // Just in-case

        // The render clock follows the synced USS orbit clock when one exists.
        double time;
        if (te.getUssOrbitTime() > 0L) {
            long sinceSync = world.getTotalWorldTime() - te.getUssSyncedWorldTime();
            time = (double) te.getUssOrbitTime() + Math.max(0L, sinceSync) + partialTicks;
        } else {
            time = (double) world.getTotalWorldTime() + partialTicks;
        }
        final float renderTime = (float) time;

        eyeModel.translation((float) x + 0.5f, (float) y + 0.5f, (float) z + 0.5f);

        final boolean blendWas = GL11.glGetBoolean(GL11.GL_BLEND);

        GL11.glDisable(GL11.GL_BLEND);

        renderOuterSpaceShell(eyeModel, te.getDomeRadius());
        renderOrbitObjects(te, time);
        // USS machines use the registered star color over neutral-gray base layers. Legacy EoH machines use the orange
        // legacy layers and default orange tint.
        if (te.isUss()) {
            final USSStarRenderType starRenderType = te.getStarRenderType();
            final boolean hypernova = starRenderType == USSStarRenderType.HYPERNOVA;
            final boolean exploding = starRenderType == USSStarRenderType.SUPERNOVA || hypernova;
            final float progress = exploding ? USSSupernovaExplosion.progress(
                USSConstants.lifespanForType(hypernova ? USSStarType.HYPERNOVA : USSStarType.SUPERNOVA),
                te.getStarLifespanRemaining()) : 0f;
            final double starRadius = te.getStarSize()
                * (exploding ? USSSupernovaExplosion.bodyScale(progress, hypernova) : 1.0d);
            if (!exploding) {
                te.setExplosionLastProgress(-1f);
                USSStarFX.unregisterShow(te);
            }
            final float gain = exploding ? USSSupernovaExplosion.bodyGain(progress, hypernova, renderTime) : 1f;
            // The shaded pipeline renders the procedural surface for halo stars and explosion shows. Ordinary stars use
            // the animated high-resolution surface with boiling warp, limb darkening, and an edge shift toward the
            // shell color. The corona provides the glow.
            final boolean shaded = USSStarRenderer.active();
            final boolean shadedSurface = shaded && (exploding || te.isStarHalo());
            if (shaded) {
                USSStarRenderer.beginFrame();
            }
            if (shadedSurface) {
                USSStarRenderer.renderStar(
                    eyeModel,
                    te.getStarColor(),
                    te.getStarShellColor(),
                    renderTime,
                    starRadius,
                    te.isStarHalo(),
                    gain,
                    starActivity(starRenderType, exploding));
            } else {
                EOHRenderingUtils.renderUSSStar(
                    eyeModel,
                    IItemRenderer.ItemRenderType.INVENTORY,
                    new Color(te.getStarColor()),
                    te.getStarShellColor(),
                    time,
                    starRadius,
                    te.isStarHalo(),
                    gain,
                    shaded);
            }
            // Legacy rendering adds surface churn after the star body and before infrastructure shells. The shaded
            // surface uses instability.
            if (exploding && !shadedSurface) {
                EOHRenderingUtils.renderSupernovaChurn(eyeModel, renderTime, (float) starRadius, te.getStarColor());
            }
            // Magnetar field loops render after the star body so the body depth occludes the far arcs. The occlusion
            // makes the field lines read as entering and exiting the core.
            if (starRenderType == USSStarRenderType.MAGNETAR) {
                EOHRenderingUtils.renderMagnetarFieldLoops(
                    eyeModel,
                    time,
                    te.getStarSize(),
                    te.getStarColor() != 0 ? te.getStarColor() : te.getStarShellColor());
            }
            // The Dyson Swarm renders as a near-opaque gray triangle shell. Each panel has a dark blue core that fills
            // with the satellite count.
            if (te.getSwarmCount() > 0L) {
                EOHRenderingUtils.renderUSSDysonSwarm(
                    eyeModel,
                    time,
                    (float) te.getStarSize(),
                    te.getSwarmCount(),
                    te.getSwarmCapacity());
            }
            // The Stellar Injector has light gray panels and orange cores. The Stellar Gravitational Lens has dark gray
            // panels and light green cores. The shell slot allows at most one of the Dyson Swarm, Injector, and Lens.
            int shellType = te.getInfraShellType();
            if (shellType >= 0 && te.getInfraShellCount() > 0L) {
                if (shellType == USSInfraBuild.INJECTOR) {
                    EOHRenderingUtils.renderUSSInfraShell(
                        eyeModel,
                        time,
                        (float) te.getStarSize() + USSConstants.INJECTOR_SHELL_RADIUS_MARGIN,
                        USSConstants.INJECTOR_TRIANGLE_EDGE,
                        te.getInfraShellCount(),
                        te.getInfraShellCapacity(),
                        EOHRenderingUtils.INJECTOR_SHELL_TINT,
                        EOHRenderingUtils.INJECTOR_ACCENT_TINT);
                } else if (shellType == USSInfraBuild.LENS) {
                    EOHRenderingUtils.renderUSSInfraShell(
                        eyeModel,
                        time,
                        (float) te.getStarSize() + USSConstants.LENS_SHELL_RADIUS_MARGIN,
                        USSConstants.LENS_TRIANGLE_EDGE,
                        te.getInfraShellCount(),
                        te.getInfraShellCapacity(),
                        EOHRenderingUtils.LENS_SHELL_TINT,
                        EOHRenderingUtils.LENS_ACCENT_TINT);
                }
            }
            // The shaded corona adds glow over the infrastructure shells. The explosion gain overdrives the corona with
            // the body.
            if (shaded) {
                USSStarRenderer.renderCorona(
                    eyeModel,
                    te.getStarColor(),
                    te.getStarShellColor(),
                    renderTime,
                    starRadius,
                    te.isStarHalo(),
                    USSStarRenderer.CORONA_INTENSITY * Math.min(gain, 4f));
            }
            // The supernova and hypernova overlay renders last and lights the infrastructure shells.
            if (exploding) {
                EOHRenderingUtils.renderSupernovaExplosion(
                    eyeModel,
                    te.getStarSize(),
                    te.getDomeRadius(),
                    te.getStarShellColor(),
                    hypernova,
                    progress,
                    shaded,
                    starSeed(te),
                    renderTime);
                // The orbit ring flashes follow the shock disc crossing in sequence. The disc radius and alpha fade
                // with the disc. The disc starts at the nominal rim while the body re-inflates. The crossing math uses
                // the registered star size.
                final float travel = USSSupernovaExplosion.shellRadiusFraction(progress, hypernova);
                if (travel >= 0f) {
                    final double starSize = te.getStarSize();
                    final float shellRadius = (float) (starSize * USSSupernovaExplosion.SHELL_START_FACTOR
                        + (te.getDomeRadius() - starSize * USSSupernovaExplosion.SHELL_START_FACTOR) * travel);
                    EOHRenderingUtils.renderSupernovaRingFlashes(
                        eyeModel,
                        te.getPlanetSpecs(),
                        (float) starSize,
                        shellRadius,
                        USSSupernovaExplosion.shellAlpha(progress, hypernova),
                        USSSupernovaExplosion.SHELL_COLOR[hypernova ? 1 : 0]);
                }
                // Client sparks emit from the client tick. The render pass reports the star.
                USSStarFX.registerShow(te);
            }
        } else {
            EOHRenderingUtils.renderEOHStar(eyeModel, IItemRenderer.ItemRenderType.INVENTORY, time, te.getStarSize());
        }

        RenderState.restore(GL11.GL_BLEND, blendWas);
    }

    /**
     * The shaded surface has an instability value from 0 to 1.
     *
     * <p>
     * The instability is 1 during explosion shows, 0.35 for magnetars, and 0.1 for other stars.
     */
    static float starActivity(USSStarRenderType renderType, boolean exploding) {
        if (exploding) {
            return 1f;
        }
        return renderType == USSStarRenderType.MAGNETAR ? 0.35f : 0.1f;
    }

    /** The seed derives from the render block position and stays stable per star. */
    static float starSeed(TileEntityEyeOfHarmony te) {
        final int hash = te.xCoord * 73_856_093 ^ te.yCoord * 19_349_663 ^ te.zCoord * 83_492_791;
        return (hash & 1023) / 37f;
    }

    private void renderOrbitObjects(TileEntityEyeOfHarmony te, double time) {

        // Explicit USS planet systems render as self-contained tinted spheres. Explicit USS planet systems do not use
        // the legacy lazy fill, orbit shader, or IORE dimension blocks.
        if (te.isUss() || te.hasExplicitPlanets()) {
            EOHRenderingUtils.renderUSSOrbits(eyeModel, te.getPlanetSpecs(), time, (float) te.getStarSize());
            return;
        }

        var objects = te.getOrbitingObjects();

        if (objects == null || objects.isEmpty()) {
            te.generateImportantInfo();
            objects = te.getOrbitingObjects();

            if (objects == null || objects.isEmpty()) return;
        }

        bindTexture(TextureMap.locationBlocksTexture);
        EOHRenderingUtils.renderOrbits(eyeModel, objects, time, (float) te.getStarSize(), SPEED_SCALE, STAR_RESCALE);
    }
}
