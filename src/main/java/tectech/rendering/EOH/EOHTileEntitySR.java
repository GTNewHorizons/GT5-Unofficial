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
     * The detonation burst's initial speed, × the star's radius: the sparks' 0.9-per-tick friction makes them
     * travel ~10× their initial speed, so this lands the spray a few star radii out.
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

        // Smooth global animation clock, including the USS virtual orbit clock when it is synced.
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

        // Pass 12: the space-shell radius is a per-machine property (legacy EoH 12.95, Voidcraft USS 27.1 since pass
        // 15).
        renderOuterSpaceShell(eyeModel, te.getDomeRadius());
        renderOrbitObjects(te, time);
        // USS machines render the star over the neutral-gray USS base layers with the star class's registered color
        // (with or without planets); legacy EoH machines keep the orange legacy layers + default orange tint.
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
                // −1 = "not mid-show": the detonation burst fires only on a crossing the client saw (see
                // explosionLastProgress).
                te.setExplosionLastProgress(-1f);
                USSStarFX.unregisterShow(te);
            }
            final float gain = exploding ? USSSupernovaExplosion.bodyGain(progress, hypernova, renderTime) : 1f;
            // The shader pipeline (corona + shock front, and the procedural surface where it wins) when its
            // shaders are baked and the config allows it. The procedural surface is used only for the halo stars
            // and the supernova/hypernova show; ordinary stars render as one animated surface on their
            // high-resolution main texture (boiling warp, limb darkening, edge shift toward the shell color) with
            // the corona supplying the glow the legacy outer shells used to.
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
            // The explosion's surface churn (legacy look only — the shaded surface's instability replaces it) —
            // drawn right after the star body so the swarm/infrastructure shells pass over it.
            if (exploding && !shadedSurface) {
                EOHRenderingUtils.renderSupernovaChurn(eyeModel, renderTime, (float) starRadius, te.getStarColor());
            }
            // Custom render treatments (the star's registered render type): the magnetar's magnetic dipole loops
            // pass through the core — drawn AFTER the star body so the body's written depth occludes the far arcs
            // (that is what makes the field lines read as entering and exiting the core).
            if (starRenderType == USSStarRenderType.MAGNETAR) {
                EOHRenderingUtils.renderMagnetarFieldLoops(
                    eyeModel,
                    time,
                    te.getStarSize(),
                    te.getStarColor() != 0 ? te.getStarColor() : te.getStarShellColor());
            }
            // Dyson Swarm (the infrastructure pass): the star's satellite swarm renders as a near-opaque gray
            // triangle shell with a dark blue core in each panel, filling with the satellite count.
            if (te.getSwarmCount() > 0L) {
                EOHRenderingUtils.renderUSSDysonSwarm(
                    eyeModel,
                    time,
                    (float) te.getStarSize(),
                    te.getSwarmCount(),
                    te.getSwarmCapacity());
            }
            // The star's constructor-built infrastructure shell (the infrastructure-builder pass): the Stellar
            // Injector (light gray panels, orange cores) or the Stellar Gravitational Lens (dark gray panels,
            // light green cores) — the star's shell slot is exclusive, so at most one of Dyson Swarm / Injector /
            // Lens draws.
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
            // The corona (shaded look): additive glow around the star, over the infrastructure shells; the
            // explosion's gain overdrives it with the body.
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
            // The supernova/hypernova explosion overlay — drawn LAST: the additive light washes over the
            // infrastructure shells too (the detonation illuminates the whole system view).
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
                // The orbit rings light up in sequence as the shock disc crosses them (the disc's own radius and alpha
                // — the
                // flash dies with the disc). The disc travels from the NOMINAL rim (the body re-inflates during
                // the travel), so the crossing math uses the registered star size.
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
                // The show's client sparks emit from the client tick (the render pass only reports the star).
                USSStarFX.registerShow(te);
            }
        } else {
            EOHRenderingUtils.renderEOHStar(eyeModel, IItemRenderer.ItemRenderType.INVENTORY, time, te.getStarSize());
        }

        RenderState.restore(GL11.GL_BLEND, blendWas);
    }

    /**
     * The shaded surface's instability (0..1): the full overdrive through a supernova/hypernova show, a restless
     * magnetar, a calm baseline otherwise (the shaded surface currently draws only halo stars and the show).
     */
    static float starActivity(USSStarRenderType renderType, boolean exploding) {
        if (exploding) {
            return 1f;
        }
        return renderType == USSStarRenderType.MAGNETAR ? 0.35f : 0.1f;
    }

    /** A stable per-star noise seed from the render block's position (two systems never explode identically). */
    static float starSeed(TileEntityEyeOfHarmony te) {
        final int hash = te.xCoord * 73_856_093 ^ te.yCoord * 19_349_663 ^ te.zCoord * 83_492_791;
        return (hash & 1023) / 37f;
    }

    private void renderOrbitObjects(TileEntityEyeOfHarmony te, double time) {

        // Phase 4 pass 5.1: an EXPLICIT planet system (USS) renders as self-contained tinted spheres — it never
        // falls back to the legacy lazy random fill, and does not depend on the legacy orbit shader or the IORE
        // dimension blocks resolving (the USS planet colors carry the look).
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
