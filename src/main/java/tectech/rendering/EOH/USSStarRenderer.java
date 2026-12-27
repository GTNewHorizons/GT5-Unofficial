package tectech.rendering.EOH;

import java.nio.FloatBuffer;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import com.gtnewhorizon.gtnhlib.client.renderer.shader.ShaderProgram;
import com.gtnewhorizon.gtnhlib.client.renderer.vao.IVertexArrayObject;

import gregtech.GTLoggers;
import gregtech.common.render.shader.MeshBuilder;
import gregtech.common.render.shader.RenderState;
import gregtech.common.render.shader.ShaderHandle;
import gregtech.common.render.shader.ShaderRecipe;
import gregtech.common.render.shader.Uniform;
import gregtech.common.render.shader.VertexAttribute;
import tectech.Reference;
import tectech.voidcraft.VoidcraftConfig;

/**
 * The shader-based Unstable Solar System star renderer: a procedural star surface ({@code uss_star}), a
 * camera-facing corona glow ({@code uss_corona}), and the supernova shock front — an equatorial blast ring
 * ({@code uss_shock}) plus a faint Fresnel bubble ({@code uss_bubble}).
 *
 * <p>
 * The procedural surface is used for the halo stars and the supernova/hypernova show only; ordinary stars render
 * as one animated surface on their high-resolution main texture ({@code uss_star_layer}, see
 * {@link #uploadSurface}) with the corona on top.
 *
 * <p>
 * Every draw happens inside the star's TESR, where the GL modelview places the camera at the origin of the
 * "pre-model" frame the model matrices live in. {@link #beginFrame()} reads that modelview once per TESR call and
 * derives the camera position and screen axes from it, so the view-dependent effects (limb darkening, Fresnel
 * rims, billboards) work the same in both shader profiles.
 *
 * <p>
 * The GLSL sources are generated in pairs (120 legacy + 330 core) with the shared {@code uss_noise} library
 * inlined into every fragment shader. Falls back to the legacy textured-sphere visuals when the shaders failed
 * to bake or {@link VoidcraftConfig#shadedStars} is off.
 */
public final class USSStarRenderer {

    /** The corona quad's half size, in star radii. */
    public static final float CORONA_SCALE = 3.5f;

    /** The corona's brightness for an ordinary star (the explosion overdrives it through the gain). */
    public static final float CORONA_INTENSITY = 0.9f;

    /** The shock ring quad's half size, in shock radii (room for the fingers and the soft fade). */
    public static final float SHOCK_EXTENT = 1.15f;

    /** The faint spherical bubble's brightness relative to the ring (0 = ring only). */
    public static final float BUBBLE_ALPHA_FACTOR = 0.25f;

    /** The shader clock wraps here (ticks): keeps every float time term well inside float precision. */
    private static final double TIME_PERIOD = 1_000_000.0;

    private static final ShaderRecipe STAR = ShaderRecipe.of(Reference.MODID, "uss_star")
        .required(
            "u_Time",
            "u_CoreColor",
            "u_ShellColor",
            "u_Gain",
            "u_Activity",
            "u_Granule",
            "u_Spots",
            "u_Halo",
            "u_CameraLocal")
        .modelUniform("u_ModelMatrix")
        .attribute("a_Position", VertexAttribute.POSITION);

    private static final ShaderRecipe CORONA = ShaderRecipe.of(Reference.MODID, "uss_corona")
        .required(
            "u_Center",
            "u_Right",
            "u_Up",
            "u_Scale",
            "u_Time",
            "u_CoreColor",
            "u_ShellColor",
            "u_Inner",
            "u_Intensity",
            "u_Halo")
        .modelUniform("u_ModelMatrix")
        .attribute("a_Position", VertexAttribute.POSITION);

    private static final ShaderRecipe SHOCK = ShaderRecipe.of(Reference.MODID, "uss_shock")
        .required("u_Time", "u_Color", "u_Alpha", "u_Age", "u_Seed", "u_Extent")
        .modelUniform("u_ModelMatrix")
        .attribute("a_Position", VertexAttribute.POSITION);

    private static final ShaderRecipe BUBBLE = ShaderRecipe.of(Reference.MODID, "uss_bubble")
        .required("u_Color", "u_Alpha", "u_Age", "u_Seed", "u_CameraLocal")
        .modelUniform("u_ModelMatrix")
        .attribute("a_Position", VertexAttribute.POSITION);

    private static final ShaderRecipe LAYER = ShaderRecipe.of(Reference.MODID, "uss_star_layer")
        .sampler("u_Texture", 0)
        .required("u_Tint", "u_RimTint", "u_Time", "u_Flow", "u_Limb", "u_RimShift", "u_CameraLocal")
        .modelUniform("u_ModelMatrix")
        .attribute("a_Position", VertexAttribute.POSITION)
        .attribute("a_UV", VertexAttribute.UV);

    private static final Uniform LAYER_TINT = LAYER.uniform("u_Tint");
    private static final Uniform LAYER_RIM_TINT = LAYER.uniform("u_RimTint");
    private static final Uniform LAYER_TIME = LAYER.uniform("u_Time");
    private static final Uniform LAYER_FLOW_U = LAYER.uniform("u_Flow");
    private static final Uniform LAYER_LIMB_U = LAYER.uniform("u_Limb");
    private static final Uniform LAYER_RIM_SHIFT_U = LAYER.uniform("u_RimShift");
    private static final Uniform LAYER_CAMERA = LAYER.uniform("u_CameraLocal");

    /**
     * The single animated surface (ordinary stars): the main star texture at the star's full radius replaces the
     * legacy three-layer stack (core + two additive shells). Its tint is this far from the core color toward the
     * shell color, and its brightness this multiple of the core layer's — together they reproduce the stack's
     * combined color (core x1 + mid x0.8 + shell x0.8).
     */
    public static final float SURFACE_TINT_MIX = 0.5f;

    /** The single surface's brightness, x the legacy core layer's gain (see {@link #SURFACE_TINT_MIX}). */
    public static final float SURFACE_GAIN = 2.0f;

    /** The boiling warp's strength, in texture space (the main texture spans 1.0 around the star). */
    public static final float SURFACE_FLOW = 0.012f;

    /** The limb darkening strength (0 = flat, 1 = the edge at 55% brightness). */
    public static final float SURFACE_LIMB = 0.6f;

    /** How far the edge shifts toward the shell color (0 = none). */
    public static final float SURFACE_RIM_SHIFT = 0.35f;

    private static final Uniform STAR_TIME = STAR.uniform("u_Time");
    private static final Uniform STAR_CORE = STAR.uniform("u_CoreColor");
    private static final Uniform STAR_SHELL = STAR.uniform("u_ShellColor");
    private static final Uniform STAR_GAIN = STAR.uniform("u_Gain");
    private static final Uniform STAR_ACTIVITY = STAR.uniform("u_Activity");
    private static final Uniform STAR_GRANULE = STAR.uniform("u_Granule");
    private static final Uniform STAR_SPOTS = STAR.uniform("u_Spots");
    private static final Uniform STAR_HALO = STAR.uniform("u_Halo");
    private static final Uniform STAR_CAMERA = STAR.uniform("u_CameraLocal");

    private static final Uniform CORONA_CENTER = CORONA.uniform("u_Center");
    private static final Uniform CORONA_RIGHT = CORONA.uniform("u_Right");
    private static final Uniform CORONA_UP = CORONA.uniform("u_Up");
    private static final Uniform CORONA_SCALE_U = CORONA.uniform("u_Scale");
    private static final Uniform CORONA_TIME = CORONA.uniform("u_Time");
    private static final Uniform CORONA_CORE = CORONA.uniform("u_CoreColor");
    private static final Uniform CORONA_SHELL = CORONA.uniform("u_ShellColor");
    private static final Uniform CORONA_INNER = CORONA.uniform("u_Inner");
    private static final Uniform CORONA_INTENSITY_U = CORONA.uniform("u_Intensity");
    private static final Uniform CORONA_HALO = CORONA.uniform("u_Halo");

    private static final Uniform SHOCK_TIME = SHOCK.uniform("u_Time");
    private static final Uniform SHOCK_COLOR = SHOCK.uniform("u_Color");
    private static final Uniform SHOCK_ALPHA = SHOCK.uniform("u_Alpha");
    private static final Uniform SHOCK_AGE = SHOCK.uniform("u_Age");
    private static final Uniform SHOCK_SEED = SHOCK.uniform("u_Seed");
    private static final Uniform SHOCK_EXTENT_U = SHOCK.uniform("u_Extent");

    private static final Uniform BUBBLE_COLOR = BUBBLE.uniform("u_Color");
    private static final Uniform BUBBLE_ALPHA = BUBBLE.uniform("u_Alpha");
    private static final Uniform BUBBLE_AGE = BUBBLE.uniform("u_Age");
    private static final Uniform BUBBLE_SEED = BUBBLE.uniform("u_Seed");
    private static final Uniform BUBBLE_CAMERA = BUBBLE.uniform("u_CameraLocal");

    private static ShaderHandle star;
    private static ShaderHandle corona;
    private static ShaderHandle shock;
    private static ShaderHandle bubble;
    private static ShaderHandle layer;

    private static IVertexArrayObject layerSphere;
    private static IVertexArrayObject starSphere;
    private static IVertexArrayObject bubbleSphere;
    private static IVertexArrayObject coronaQuad;
    private static IVertexArrayObject shockQuad;

    // Per-frame camera, in the TESR's pre-model frame (see beginFrame).
    private static final Vector3f camera = new Vector3f();
    private static final Vector3f cameraRight = new Vector3f(1f, 0f, 0f);
    private static final Vector3f cameraUp = new Vector3f(0f, 1f, 0f);

    private static final FloatBuffer scratch = BufferUtils.createFloatBuffer(16);
    private static final Matrix4f modelView = new Matrix4f();
    private static final Matrix4f model = new Matrix4f();
    private static final Matrix4f inverse = new Matrix4f();
    private static final Vector3f local = new Vector3f();
    private static final Vector3f center = new Vector3f();
    private static final Vector3f toStar = new Vector3f();
    private static final Vector3f axisRight = new Vector3f();
    private static final Vector3f axisUp = new Vector3f();
    private static final Vector3f limbCenter = new Vector3f();

    private USSStarRenderer() {}

    // region lifecycle

    /** Re-bakes the star shaders and their meshes (the resource-reload hook). */
    public static void reload() {
        release();
        star = STAR.bake();
        corona = CORONA.bake();
        shock = SHOCK.bake();
        bubble = BUBBLE.bake();
        layer = LAYER.bake();
        if (!ready()) {
            GTLoggers.GT_FML_LOGGER.error("USS star shaders failed to load; the stars fall back to the legacy look");
            return;
        }
        layerSphere = EOHRenderingUtils.buildSphere(layer, 64, 64);
        starSphere = EOHRenderingUtils.buildSphere(star, 64, 64);
        bubbleSphere = EOHRenderingUtils.buildSphere(bubble, 48, 48);
        coronaQuad = unitQuad(corona);
        shockQuad = unitQuad(shock);
    }

    public static void release() {
        layerSphere = delete(layerSphere);
        layer = release(layer);
        starSphere = delete(starSphere);
        bubbleSphere = delete(bubbleSphere);
        coronaQuad = delete(coronaQuad);
        shockQuad = delete(shockQuad);
        star = release(star);
        corona = release(corona);
        shock = release(shock);
        bubble = release(bubble);
    }

    private static boolean ready() {
        return valid(star) && valid(corona) && valid(shock) && valid(bubble) && valid(layer);
    }

    /** @return true when the shaded star path should be used (config on, every shader and mesh baked). */
    public static boolean active() {
        return VoidcraftConfig.shadedStars && ready()
            && layerSphere != null
            && starSphere != null
            && bubbleSphere != null
            && coronaQuad != null
            && shockQuad != null;
    }

    private static boolean valid(ShaderHandle handle) {
        return handle != null && handle.isValid();
    }

    private static ShaderHandle release(ShaderHandle handle) {
        if (handle != null) {
            handle.release();
        }
        return null;
    }

    private static IVertexArrayObject delete(IVertexArrayObject vao) {
        if (vao != null) {
            vao.delete();
        }
        return null;
    }

    private static IVertexArrayObject unitQuad(ShaderHandle shader) {
        try (MeshBuilder mesh = MeshBuilder.of(shader, 6)) {
            mesh.vertex(-1, -1, 0, 0, 0);
            mesh.vertex(1, -1, 0, 0, 0);
            mesh.vertex(1, 1, 0, 0, 0);
            mesh.vertex(-1, 1, 0, 0, 0);
            return mesh.build();
        }
    }

    // endregion

    /**
     * Capture the camera for this TESR call: the camera position (the inverse modelview's translation) and the
     * screen right / up axes (the modelview rotation's first two rows), all in the pre-model frame. A failed read
     * keeps the camera at the origin with world-aligned axes (the TESR convention), which still renders.
     */
    public static void beginFrame() {
        try {
            scratch.clear();
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, scratch);
            modelView.set(scratch);
            modelView.invert(inverse)
                .getTranslation(camera);
            cameraRight.set(modelView.m00(), modelView.m10(), modelView.m20())
                .normalize();
            cameraUp.set(modelView.m01(), modelView.m11(), modelView.m21())
                .normalize();
        } catch (Throwable t) {
            camera.set(0f, 0f, 0f);
            cameraRight.set(1f, 0f, 0f);
            cameraUp.set(0f, 1f, 0f);
        }
    }

    /**
     * The star body: the procedural surface on the unit sphere scaled to {@code radius}. Opaque, writes depth (it
     * occludes the corona inside the disc and whatever lies behind the star).
     *
     * @param base       the star-centre model matrix
     * @param coreColor  the class core color (ARGB)
     * @param shellColor the class shell color (ARGB; 0 = the core color)
     * @param time       the animation clock (ticks)
     * @param radius     the rendered star radius (blocks)
     * @param halo       a halo star (near-black core, light in the rim)
     * @param gain       the brightness multiplier (1 = the registered look; the explosion overdrives it)
     * @param activity   the surface instability, 0..1 (convection speed + contrast + pulsing)
     */
    public static void renderStar(Matrix4fc base, int coreColor, int shellColor, float time, double radius,
        boolean halo, float gain, float activity) {
        if (radius <= 0.0) {
            return;
        }
        final int shell = shellColor != 0 ? shellColor : coreColor;
        final float r = (float) radius;
        model.set(base)
            .scale(r, r, r);
        cameraIn(model, local);

        final long cullWas = EOHRenderingUtils.beginSphereCull(false);
        final boolean blendWas = GL11.glGetBoolean(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_BLEND);
        try {
            star.use();
            GL20.glUniform1f(star.loc(STAR_TIME), wrap(time));
            color3(star.loc(STAR_CORE), coreColor);
            color3(star.loc(STAR_SHELL), shell);
            GL20.glUniform1f(star.loc(STAR_GAIN), gain);
            GL20.glUniform1f(star.loc(STAR_ACTIVITY), clamp01(activity));
            GL20.glUniform1f(star.loc(STAR_GRANULE), granuleScale(radius));
            GL20.glUniform1f(star.loc(STAR_SPOTS), halo ? 0f : spotCoverage(coreColor));
            GL20.glUniform1f(star.loc(STAR_HALO), halo ? 1f : 0f);
            GL20.glUniform3f(star.loc(STAR_CAMERA), local.x, local.y, local.z);
            star.uploadModel(model);
            starSphere.render();
        } finally {
            ShaderProgram.clear();
            RenderState.restore(GL11.GL_BLEND, blendWas);
            EOHRenderingUtils.endSphereCull(cullWas);
        }
    }

    /**
     * The corona: a camera-facing additive glow quad around the star (a bright ring hugging the rim for halo
     * stars). Depth-tested against the star body, no depth writes.
     *
     * @param intensity the glow's brightness (see {@link #CORONA_INTENSITY}; scaled by the explosion's gain)
     */
    public static void renderCorona(Matrix4fc base, int coreColor, int shellColor, float time, double radius,
        boolean halo, float intensity) {
        if (radius <= 0.0 || intensity <= 0.003f) {
            return;
        }
        final int shell = shellColor != 0 ? shellColor : coreColor;
        base.getTranslation(center);
        // Fit the quad to the star's real silhouette. Seen from the camera, the sphere's outline is the tangent
        // circle: it lies in the plane perpendicular to the camera -> star ray (NOT the screen plane — off-axis at a
        // high FOV the two differ a lot, and a screen-aligned ring drifts off the stretched outline), R^2/d in front
        // of the centre, with radius R*sqrt(d^2 - R^2)/d.
        final float r = (float) radius;
        toStar.set(center)
            .sub(camera);
        final float dist = toStar.length();
        if (dist <= r * 1.001f) {
            return; // the camera is inside the star: no outline to glow around
        }
        toStar.div(dist);
        toStar.cross(cameraUp, axisRight);
        if (axisRight.lengthSquared() < 1.0e-6f) {
            axisRight.set(cameraRight); // looking straight along the camera's up axis
        }
        axisRight.normalize();
        axisRight.cross(toStar, axisUp)
            .normalize();
        final float limbRadius = r * (float) Math.sqrt(dist * dist - r * r) / dist;
        toStar.mul(-r * r / dist, limbCenter)
            .add(center);
        beginAdditive();
        try {
            corona.use();
            GL20.glUniform3f(corona.loc(CORONA_CENTER), limbCenter.x, limbCenter.y, limbCenter.z);
            GL20.glUniform3f(corona.loc(CORONA_RIGHT), axisRight.x, axisRight.y, axisRight.z);
            GL20.glUniform3f(corona.loc(CORONA_UP), axisUp.x, axisUp.y, axisUp.z);
            GL20.glUniform1f(corona.loc(CORONA_SCALE_U), limbRadius * CORONA_SCALE);
            GL20.glUniform1f(corona.loc(CORONA_TIME), wrap(time));
            color3(corona.loc(CORONA_CORE), coreColor);
            color3(corona.loc(CORONA_SHELL), shell);
            GL20.glUniform1f(corona.loc(CORONA_INNER), 1f / CORONA_SCALE);
            GL20.glUniform1f(corona.loc(CORONA_INTENSITY_U), intensity);
            GL20.glUniform1f(corona.loc(CORONA_HALO), halo ? 1f : 0f);
            corona.uploadModel(model.identity());
            coronaQuad.render();
        } finally {
            endAdditive();
        }
    }

    /**
     * The supernova shock front: the equatorial blast ring at {@code radius} (fingered edge + filamentary wake,
     * cooling with {@code age}) and a faint Fresnel bubble of the same radius. Additive, depth-tested, no depth
     * writes.
     *
     * @param radius the shock front's radius (blocks)
     * @param age    the front's travel fraction 0..1 (drives the cooling)
     * @param alpha  the front's brightness (the explosion timeline's shell alpha)
     * @param color  the class's shock color (ARGB)
     * @param seed   a per-star noise seed (so two systems never explode identically)
     * @param time   the animation clock (ticks)
     */
    public static void renderShockFront(Matrix4fc base, float radius, float age, float alpha, int color, float seed,
        float time) {
        if (radius <= 0f || alpha <= 0.003f) {
            return;
        }
        beginAdditive();
        try {
            final float extent = radius * SHOCK_EXTENT;
            shock.use();
            GL20.glUniform1f(shock.loc(SHOCK_TIME), wrap(time));
            color3(shock.loc(SHOCK_COLOR), color);
            GL20.glUniform1f(shock.loc(SHOCK_ALPHA), alpha);
            GL20.glUniform1f(shock.loc(SHOCK_AGE), clamp01(age));
            GL20.glUniform1f(shock.loc(SHOCK_SEED), seed);
            GL20.glUniform1f(shock.loc(SHOCK_EXTENT_U), SHOCK_EXTENT);
            shock.uploadModel(
                model.set(base)
                    .scale(extent, extent, extent));
            shockQuad.render();

            if (BUBBLE_ALPHA_FACTOR > 0f) {
                model.set(base)
                    .scale(radius, radius, radius);
                cameraIn(model, local);
                bubble.use();
                color3(bubble.loc(BUBBLE_COLOR), color);
                GL20.glUniform1f(bubble.loc(BUBBLE_ALPHA), alpha * BUBBLE_ALPHA_FACTOR);
                GL20.glUniform1f(bubble.loc(BUBBLE_AGE), clamp01(age));
                GL20.glUniform1f(bubble.loc(BUBBLE_SEED), seed);
                GL20.glUniform3f(bubble.loc(BUBBLE_CAMERA), local.x, local.y, local.z);
                bubble.uploadModel(model);
                bubbleSphere.render();
            }
        } finally {
            endAdditive();
        }
    }

    // region the single animated surface (ordinary stars — driven by EOHRenderingUtils.renderStar)

    /** The animated surface program. */
    static ShaderHandle layerShader() {
        return layer;
    }

    /** The UV sphere built against the animated surface program's vertex format. */
    static IVertexArrayObject layerSphere() {
        return layerSphere;
    }

    /**
     * Upload the animated surface's uniforms (the program must be bound): the surface tint (color x gain, alpha),
     * the edge tint, the warp / limb / edge-shift strengths, the camera in the surface's object space, and the
     * surface's model matrix.
     *
     * @param surfaceMatrix the surface's full model matrix (star base x rotation x scale)
     */
    static void uploadSurface(float r, float g, float b, float alpha, float rimR, float rimG, float rimB,
        Matrix4fc surfaceMatrix, float time) {
        cameraIn(surfaceMatrix, local);
        GL20.glUniform4f(layer.loc(LAYER_TINT), r, g, b, alpha);
        GL20.glUniform3f(layer.loc(LAYER_RIM_TINT), rimR, rimG, rimB);
        GL20.glUniform1f(layer.loc(LAYER_TIME), wrap(time));
        GL20.glUniform1f(layer.loc(LAYER_FLOW_U), SURFACE_FLOW);
        GL20.glUniform1f(layer.loc(LAYER_LIMB_U), SURFACE_LIMB);
        GL20.glUniform1f(layer.loc(LAYER_RIM_SHIFT_U), SURFACE_RIM_SHIFT);
        GL20.glUniform3f(layer.loc(LAYER_CAMERA), local.x, local.y, local.z);
        layer.uploadModel(surfaceMatrix);
    }

    // endregion

    // region helpers

    private static boolean additiveBlendWas;
    private static long additiveBlendFuncWas;
    private static boolean additiveCullWas;
    private static boolean additiveAlphaTestWas;

    /** Additive light: blend ONE/ONE, depth test kept, depth writes off, both faces, no alpha test. */
    private static void beginAdditive() {
        additiveBlendWas = GL11.glIsEnabled(GL11.GL_BLEND);
        additiveBlendFuncWas = RenderState.savedBlendFunc();
        additiveCullWas = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        additiveAlphaTestWas = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDepthMask(false);
    }

    private static void endAdditive() {
        GL11.glDepthMask(true);
        ShaderProgram.clear();
        RenderState.restore(GL11.GL_ALPHA_TEST, additiveAlphaTestWas);
        RenderState.restore(GL11.GL_CULL_FACE, additiveCullWas);
        RenderState.restoreBlendFunc(additiveBlendFuncWas);
        RenderState.restore(GL11.GL_BLEND, additiveBlendWas);
    }

    /** The camera position in the object space of {@code modelMatrix} (for the view-dependent shading). */
    private static void cameraIn(Matrix4fc modelMatrix, Vector3f out) {
        modelMatrix.invert(inverse)
            .transformPosition(camera, out);
    }

    private static void color3(int location, int argb) {
        GL20.glUniform3f(location, ((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f);
    }

    private static float wrap(float time) {
        return (float) (((double) time % TIME_PERIOD + TIME_PERIOD) % TIME_PERIOD);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    /**
     * The convection-cell frequency on the unit sphere: bigger stars show more (smaller-looking) cells, so the
     * on-screen cell size stays in a pleasant range from dwarfs to giants.
     */
    static float granuleScale(double radius) {
        return (float) (2.5 + 1.5 * Math.log(1.0 + Math.max(0.0, radius)) / Math.log(2.0));
    }

    /** Sunspot coverage from the core color: the redder (cooler) the star, the more spots; hot blue stars none. */
    static float spotCoverage(int coreColor) {
        final float r = ((coreColor >> 16) & 0xFF) / 255f;
        final float b = (coreColor & 0xFF) / 255f;
        return clamp01((r - b) * 0.8f);
    }

    // endregion
}
