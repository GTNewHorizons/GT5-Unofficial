package tectech.rendering.EOH;

import static tectech.Reference.MODID;
import static tectech.rendering.EOH.EOHTileEntitySR.STAR_LAYER_0;
import static tectech.rendering.EOH.EOHTileEntitySR.STAR_LAYER_1;
import static tectech.rendering.EOH.EOHTileEntitySR.STAR_LAYER_2;

import java.awt.Color;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import com.gtnewhorizon.gtnhlib.client.renderer.shader.ShaderProgram;
import com.gtnewhorizon.gtnhlib.client.renderer.vao.IVertexArrayObject;

import cpw.mods.fml.client.FMLClientHandler;
import gregtech.api.enums.Mods;
import gregtech.common.render.shader.MeshBuilder;
import gregtech.common.render.shader.QuadSink;
import gregtech.common.render.shader.RenderState;
import gregtech.common.render.shader.ShaderHandle;
import gregtech.common.render.shader.ShaderRecipe;
import gregtech.common.render.shader.SharedShaders;
import gregtech.common.render.shader.Uniform;
import gregtech.common.render.shader.VertexAttribute;
import tectech.TecTech;
import tectech.loader.ConfigHandler;
import tectech.thing.block.TileEntityEyeOfHarmony;
import tectech.voidcraft.uss.USSFleetOrbit;
import tectech.voidcraft.uss.USSInfraShell;
import tectech.voidcraft.uss.USSSupernovaExplosion;

public abstract class EOHRenderingUtils {

    private static final Color EOHStarColour = new Color(1.0f, 0.4f, 0.05f, 1.0f);

    private static final float[] ROTATION_SPEEDS = { 1.5f, 1.2f, 1.6f };
    private static final float[] BASE_ROTATIONS = { 130f, -49f, 67f };
    private static final ResourceLocation SPACE_LAYER_TEXTURE = new ResourceLocation(MODID, "models/spaceLayer.png");

    /**
     * The USS star's base layers: luminance-grayscale versions of the legacy {@code models/StarLayerN.png} (the legacy
     * texture is orange, which skews the per-class tint): the star's color comes entirely from the tint, so the base
     * must be neutral gray.
     */
    private static final ResourceLocation USS_STAR_LAYER_0 = new ResourceLocation(
        MODID,
        "textures/uss/star/StarLayer0.png");
    private static final ResourceLocation USS_STAR_LAYER_1 = new ResourceLocation(
        MODID,
        "textures/uss/star/StarLayer1.png");
    private static final ResourceLocation USS_STAR_LAYER_2 = new ResourceLocation(
        MODID,
        "textures/uss/star/StarLayer2.png");

    private static final ResourceLocation[] LEGACY_STAR_LAYERS = { STAR_LAYER_0, STAR_LAYER_1, STAR_LAYER_2 };
    private static final ResourceLocation[] USS_STAR_LAYERS = { USS_STAR_LAYER_0, USS_STAR_LAYER_1, USS_STAR_LAYER_2 };

    private static final float[] LEGACY_STAR_LAYER_ALPHA = { 1.0f, 0.4f, 0.2f };
    private static final float[] USS_STAR_LAYER_ALPHA = { 1.0f, 0.5f, 0.4f };

    /**
     * Per-layer brightness gain (index 0 = the innermost layer, 2 = the outermost halo): values above 1.0 overdrive the
     * tint past full-bright: the clipped result reads as a hot glowing core and a blazing halo (the legacy star uses
     * 1.0f).
     */
    private static final float[] NO_LAYER_GAIN = { 1.0f, 1.0f, 1.0f };
    private static final float[] USS_STAR_LAYER_GAIN = { 1.0f, 1.6f, 2.0f };

    private static final float USS_SHELL_STEP = 0.95f;
    private static final float[] USS_STAR_LAYER_SCALE = { USS_SHELL_STEP * USS_SHELL_STEP, USS_SHELL_STEP, 1.0f };

    private static final float[] HALO_STAR_LAYER_SCALE = { 1.0f, 1.06f, 1.14f };

    /**
     * The USS star's surface rotates ten times slower than the legacy star's shimmer (legacy uses 1.0f).
     */
    private static final float USS_STAR_ROTATION_SCALE = 0.1f;

    /**
     * The midpoint blend of two colors (the per-channel average): the USS star's middle shell reads as the transition
     * between the core color and the shell color.
     */
    private static Color midpoint(Color a, Color b) {
        return new Color(
            (a.getRed() + b.getRed()) / 510f,
            (a.getGreen() + b.getGreen()) / 510f,
            (a.getBlue() + b.getBlue()) / 510f,
            1.0f);
    }

    public static void renderEOHStar(Matrix4fc base, IItemRenderer.ItemRenderType type, double time,
        double starRadius) {
        renderStar(
            base,
            type,
            new Color[] { EOHStarColour, EOHStarColour, EOHStarColour },
            time,
            starRadius,
            LEGACY_STAR_LAYERS,
            1.0f,
            LEGACY_STAR_LAYER_ALPHA,
            NO_LAYER_GAIN,
            USS_STAR_LAYER_SCALE,
            false,
            false);
    }

    public static void renderEOHStar(Matrix4fc base, IItemRenderer.ItemRenderType type, Color color, double time,
        double starRadius) {
        renderStar(
            base,
            type,
            new Color[] { color, color, color },
            time,
            starRadius,
            LEGACY_STAR_LAYERS,
            1.0f,
            LEGACY_STAR_LAYER_ALPHA,
            NO_LAYER_GAIN,
            USS_STAR_LAYER_SCALE,
            false,
            false);
    }

    public static void renderUSSStar(Matrix4fc base, IItemRenderer.ItemRenderType type, Color color, int shellColor,
        double time, double starRadius, boolean halo) {
        renderUSSStar(base, type, color, shellColor, time, starRadius, halo, 1f);
    }

    public static void renderUSSStar(Matrix4fc base, IItemRenderer.ItemRenderType type, Color color, int shellColor,
        double time, double starRadius, boolean halo, float gainBoost) {
        renderUSSStar(base, type, color, shellColor, time, starRadius, halo, gainBoost, false);
    }

    public static void renderUSSStar(Matrix4fc base, IItemRenderer.ItemRenderType type, Color color, int shellColor,
        double time, double starRadius, boolean halo, float gainBoost, boolean enhanced) {
        final Color shell = shellColor != 0 ? new Color(shellColor) : color;
        renderStar(
            base,
            type,
            new Color[] { color, midpoint(color, shell), shell },
            time,
            starRadius,
            USS_STAR_LAYERS,
            USS_STAR_ROTATION_SCALE,
            USS_STAR_LAYER_ALPHA,
            new float[] { USS_STAR_LAYER_GAIN[0] * gainBoost, USS_STAR_LAYER_GAIN[1] * gainBoost,
                USS_STAR_LAYER_GAIN[2] * gainBoost },
            halo ? HALO_STAR_LAYER_SCALE : USS_STAR_LAYER_SCALE,
            halo,
            enhanced && USSStarRenderer.layerShader() != null && USSStarRenderer.layerSphere() != null);
    }

    // Used for GORGE item renderer only.
    private static final Color GORGEStarColour = new Color(1.0f, 1.0f, 1.0f, 1.0f);

    public static void renderGORGEStar(Matrix4fc base, IItemRenderer.ItemRenderType type, double time,
        double starRadius) {
        renderStar(
            base,
            type,
            new Color[] { GORGEStarColour, GORGEStarColour, GORGEStarColour },
            time,
            starRadius,
            LEGACY_STAR_LAYERS,
            1.0f,
            LEGACY_STAR_LAYER_ALPHA,
            NO_LAYER_GAIN,
            USS_STAR_LAYER_SCALE,
            false,
            false);
    }

    private static final Matrix4f starBase = new Matrix4f();

    private static void renderStar(Matrix4fc base, IItemRenderer.ItemRenderType type, Color[] layerColors, double time,
        double starRadius, ResourceLocation[] layers, float rotationScale, float[] layerAlpha, float[] layerGain,
        float[] layerScale, boolean shellInverted, boolean enhanced) {
        if (!shadersReady()) return;
        final ShaderHandle program = enhanced ? USSStarRenderer.layerShader() : texturedShader();
        final IVertexArrayObject sphere = enhanced ? USSStarRenderer.layerSphere() : eohSphere;

        starBase.set(base);
        if (type == IItemRenderer.ItemRenderType.INVENTORY) starBase.rotateY((float) Math.PI);
        else if (type == IItemRenderer.ItemRenderType.EQUIPPED
            || type == IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON) {
                starBase.translate(0.5f, 0.5f, 0.5f);
                if (type == IItemRenderer.ItemRenderType.EQUIPPED) starBase.rotateY((float) Math.PI / 2f);
            }

        final boolean blendWas = GL11.glGetBoolean(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();

        GL11.glEnable(GL11.GL_BLEND);

        program.use();
        sphere.bind();

        if (enhanced) {
            final long cullWas = beginSphereCull(false);
            renderStarSurface(
                layers[0],
                layerColors[0],
                layerColors[2],
                time,
                starRadius,
                rotationScale,
                layerGain[0],
                sphere);
            endSphereCull(cullWas);
        } else for (int layer = 0; layer < 3; layer++) {
            final boolean invert = shellInverted && layer > 0;
            final long cullWas = beginSphereCull(invert);
            renderStarLayer(
                layer,
                layers[layer],
                layerColors[layer],
                layerAlpha[layer],
                time,
                starRadius,
                rotationScale,
                layerScale[layer],
                layerGain[layer],
                invert,
                sphere);
            endSphereCull(cullWas);
        }

        sphere.unbind();
        ShaderProgram.clear();

        RenderState.restore(GL11.GL_BLEND, blendWas);
        RenderState.restoreBlendFunc(blendFuncWas);
    }

    private static final Vector3f[] LAYER_AXIS = { new Vector3f(0, 1, 1).normalize(), new Vector3f(1, 1, 0).normalize(),
        new Vector3f(1, 0, 1).normalize() };

    private static final Matrix4f layerMatrix = new Matrix4f();

    private static void renderStarLayer(int layer, ResourceLocation texture, Color color, float alpha, double time,
        double starRadius, float rotationScale, float scale, float gain, boolean invertWinding,
        IVertexArrayObject sphere) {

        if (layer >= 3) throw new IllegalArgumentException("Star rendering only supports three layers.");

        if (alpha < 1.0f) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        } else {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }

        FMLClientHandler.instance()
            .getClient()
            .getTextureManager()
            .bindTexture(texture);

        final float rotation = (float) ((BASE_ROTATIONS[layer] + ROTATION_SPEEDS[layer] * rotationScale * time) % 360f);
        final float radius = (float) (starRadius * scale);
        final Vector3f axis = LAYER_AXIS[layer];

        // negative X inverts the mesh winding for the outside-in far-hemisphere pass
        layerMatrix.set(starBase)
            .rotate((float) Math.toRadians(rotation), axis.x, axis.y, axis.z)
            .scale(invertWinding ? -radius : radius, radius, radius);

        final ShaderHandle shader = texturedShader();
        GL20.glUniform4f(
            shader.loc(SharedShaders.U_TINT),
            color.getRed() / 255f * gain,
            color.getGreen() / 255f * gain,
            color.getBlue() / 255f * gain,
            alpha);
        shader.uploadModel(layerMatrix);
        sphere.draw();
    }

    /**
     * Render the animated star surface with the shared tint and gain uniforms. The surface is opaque and writes depth.
     */
    private static void renderStarSurface(ResourceLocation texture, Color core, Color shell, double time,
        double starRadius, float rotationScale, float gain, IVertexArrayObject sphere) {
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        FMLClientHandler.instance()
            .getClient()
            .getTextureManager()
            .bindTexture(texture);

        final float rotation = (float) ((BASE_ROTATIONS[0] + ROTATION_SPEEDS[0] * rotationScale * time) % 360f);
        final float radius = (float) starRadius;
        final Vector3f axis = LAYER_AXIS[0];
        layerMatrix.set(starBase)
            .rotate((float) Math.toRadians(rotation), axis.x, axis.y, axis.z)
            .scale(radius, radius, radius);

        final float mix = USSStarRenderer.SURFACE_TINT_MIX;
        final float g = gain * USSStarRenderer.SURFACE_GAIN / 255f;
        USSStarRenderer.uploadSurface(
            (core.getRed() + (shell.getRed() - core.getRed()) * mix) * g,
            (core.getGreen() + (shell.getGreen() - core.getGreen()) * mix) * g,
            (core.getBlue() + (shell.getBlue() - core.getBlue()) * mix) * g,
            1.0f,
            shell.getRed() / 255f,
            shell.getGreen() / 255f,
            shell.getBlue() / 255f,
            layerMatrix,
            (float) time);
        sphere.draw();
    }

    public static final Matrix4fc IDENTITY = new Matrix4f();

    private static final int MAX_ORBIT_OBJECTS = 16;

    private static final int VERTICES_PER_BLOCK = 36;

    private static final ShaderRecipe ORBIT = ShaderRecipe.of(Mods.GregTech.resourceDomain, "orbit")
        .required("u_Objects")
        .sampler("u_Texture", 0)
        .modelUniform("u_ModelMatrix")
        .attribute("a_Position", VertexAttribute.POSITION)
        .attribute("a_UV", VertexAttribute.UV)
        .attribute("a_Instance", VertexAttribute.INSTANCE_INDEX);

    private static final Uniform ORBIT_OBJECTS = ORBIT.uniform("u_Objects");

    private static ShaderHandle orbitShader;

    private static final int EOH_TESSELLATION = 64;

    private static IVertexArrayObject eohSphere;

    /** One mesh per drawn block sequence. FIFO eviction */
    private static final List<OrbitMesh> ORBIT_MESHES = new ArrayList<>();

    private static boolean warnedOrbitOverflow;

    private static final FloatBuffer orbitTransforms = BufferUtils.createFloatBuffer(MAX_ORBIT_OBJECTS * 6);
    private static final float DEG_TO_RAD = (float) Math.PI / 180f;

    public static void reloadShaders() {
        releaseShaders();

        orbitShader = ORBIT.bake();
        if (SharedShaders.ready()) {
            eohSphere = buildSphere(texturedShader(), EOH_TESSELLATION, EOH_TESSELLATION);
        }
    }

    public static ShaderHandle texturedShader() {
        return SharedShaders.textured();
    }

    private static void releaseShaders() {
        if (eohSphere != null) {
            eohSphere.delete();
            eohSphere = null;
        }
        if (orbitShader != null) {
            orbitShader.release();
            orbitShader = null;
        }
        releaseOrbitMesh();
        for (IVertexArrayObject vao : USS_PLANET_CUBES.values()) {
            vao.delete();
        }
        USS_PLANET_CUBES.clear();
        for (IVertexArrayObject vao : DYSON_SHELLS.values()) {
            vao.delete();
        }
        DYSON_SHELLS.clear();
        // The orbit rings were built against the same shader layout.
        for (IVertexArrayObject vao : USS_ORBIT_RINGS.values()) {
            vao.delete();
        }
        USS_ORBIT_RINGS.clear();
    }

    private static void releaseOrbitMesh() {
        for (int i = 0; i < ORBIT_MESHES.size(); i++) {
            ORBIT_MESHES.get(i).vao.delete();
        }
        ORBIT_MESHES.clear();
    }

    /**
     * Render one textured cube for each planet in an explicit system.
     *
     * <p>
     * Planet position and angle use the same orbit law as {@code USSFleetOrbit.planetAnchorPosition}. The renderer uses
     * the tinted-sphere fallback from {@code USSPlanetColor} for a missing texture.
     *
     * @param base     star-center model matrix translated to the tile-entity position
     * @param specs    explicit planet system
     * @param time     world time plus partial ticks
     * @param starSize star size factor used for the orbit offset
     */
    public static void renderUSSOrbits(Matrix4fc base, List<TileEntityEyeOfHarmony.PlanetSpec> specs, double time,
        float starSize) {
        if (!shadersReady() || specs == null || specs.isEmpty()) return;

        final int count = Math.min(specs.size(), MAX_USS_PLANETS);

        final boolean blendWas = GL11.glGetBoolean(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();

        // opaque planet textures can become partially transparent under a prior blend function
        GL11.glDisable(GL11.GL_BLEND);

        final ShaderHandle shader = texturedShader();
        shader.use();
        for (int i = 0; i < count; i++) {
            final TileEntityEyeOfHarmony.PlanetSpec spec = specs.get(i);
            final float radius = 0.2f + spec.distance + 0.2f * starSize;
            final float orbitAngle = (float) ((USSFleetOrbit.ORBIT_DEG_PER_TICK_PER_BLOCK * time / radius) % 360f);
            final float spinAngle = (float) ((spec.rotationSpeed * USS_ORBIT_SPEED_SCALE * time) % 360f);
            final float scale = Math.max(0.05f, spec.scale);

            planetMatrix.set(base)
                .rotate((float) Math.toRadians(spec.xAngle), 1f, 0f, 0f)
                .rotate((float) Math.toRadians(spec.zAngle), 0f, 0f, 1f)
                .rotate((float) Math.toRadians(orbitAngle), 0f, 1f, 0f)
                .translate(radius, 0f, 0f)
                .rotate((float) Math.toRadians(spinAngle), 0f, 1f, 0f)
                .scale(scale);

            renderUSSOrbitRing(base, spec, starSize);

            final String texturePath = spec.texture;
            if (texturePath != null && !texturePath.isEmpty()) {
                // cross-layout stitched texture on outward-wound cube faces
                bindTexture(textureLocation(texturePath));
                GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), 1f, 1f, 1f, 1f);
                shader.uploadModel(planetMatrix);
                ussStitchedCube().render();
            } else {
                bindTexture(USS_STAR_LAYER_0);
                final int argb = spec.color != 0 ? spec.color : 0xFFFFFFFF;
                GL20.glUniform4f(
                    shader.loc(SharedShaders.U_TINT),
                    ((argb >> 16) & 0xFF) / 255f,
                    ((argb >> 8) & 0xFF) / 255f,
                    (argb & 0xFF) / 255f,
                    1f);
                shader.uploadModel(planetMatrix);
                final long cullWas = beginSphereCull(false);
                eohSphere.render();
                endSphereCull(cullWas);
            }

            // ring depth test uses the planet's written depth
            if (spec.ringTexture != null && !spec.ringTexture.isEmpty()) {
                renderUSSPlanetRing(base, spec, starSize, orbitAngle, spinAngle, scale);
            }
        }
        ShaderProgram.clear();

        RenderState.restore(GL11.GL_BLEND, blendWas);
        RenderState.restoreBlendFunc(blendFuncWas);
    }

    private static final float RING_TUBE_RADIUS = 0.0125f;

    private static final int RING_SEGMENTS = 48;

    private static final int RING_TUBE_SEGMENTS = 8;

    /** The orbit-ring tint and alpha come from this white texture. */
    private static final ResourceLocation RING_TEXTURE = new ResourceLocation(MODID, "textures/misc/white.png");

    private static final Matrix4f ringMatrix = new Matrix4f();

    /** Cache orbit-ring meshes by rendered radius. */
    private static final Map<Float, IVertexArrayObject> USS_ORBIT_RINGS = new LinkedHashMap<>();

    public static void renderUSSOrbitRing(Matrix4fc base, TileEntityEyeOfHarmony.PlanetSpec spec, float starSize) {
        final float radius = 0.2f + spec.distance + 0.2f * starSize;
        ringMatrix.set(base)
            .rotate((float) Math.toRadians(spec.xAngle), 1f, 0f, 0f)
            .rotate((float) Math.toRadians(spec.zAngle), 0f, 0f, 1f);

        final int argb = spec.color != 0 ? spec.color : 0xFFFFFFFF;

        final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean alphaTestOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        final boolean blendOn = GL11.glIsEnabled(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();
        GL11.glDisable(GL11.GL_CULL_FACE); // the torus winding is mixed
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        // low-alpha ring pixels would fail the world-pass cutout test
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        try {
            final ShaderHandle shader = texturedShader();
            bindTexture(RING_TEXTURE);
            GL20.glUniform4f(
                shader.loc(SharedShaders.U_TINT),
                ((argb >> 16) & 0xFF) / 255f,
                ((argb >> 8) & 0xFF) / 255f,
                (argb & 0xFF) / 255f,
                0.125f);
            shader.uploadModel(ringMatrix);
            ussRingFor(radius).render();
        } finally {
            GL11.glDepthMask(true);
            RenderState.restoreBlendFunc(blendFuncWas);
            RenderState.restore(GL11.GL_BLEND, blendOn);
            RenderState.restore(GL11.GL_ALPHA_TEST, alphaTestOn);
            RenderState.restore(GL11.GL_CULL_FACE, cullOn);
        }
    }

    private static final float RING_TEXTURE_OUTER_U = 1.38f;

    private static final float RING_OUTER_EDGE = 1.8f;

    public static void renderUSSPlanetRing(Matrix4fc base, TileEntityEyeOfHarmony.PlanetSpec spec, float starSize,
        float orbitAngle, float spinAngle, float scale) {
        final float radius = 0.2f + spec.distance + 0.2f * starSize;
        final float ringScale = RING_OUTER_EDGE * scale / RING_TEXTURE_OUTER_U;
        ringMatrix.set(base)
            .rotate((float) Math.toRadians(spec.xAngle), 1f, 0f, 0f)
            .rotate((float) Math.toRadians(spec.zAngle), 0f, 0f, 1f)
            .rotate((float) Math.toRadians(orbitAngle), 0f, 1f, 0f)
            .translate(radius, 0f, 0f)
            .rotate((float) Math.toRadians(spinAngle), 0f, 1f, 0f)
            .scale(ringScale);

        final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean alphaTestOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        final boolean blendOn = GL11.glIsEnabled(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();
        GL11.glDisable(GL11.GL_CULL_FACE); // the flat disc is single-wound
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        // low-alpha ring pixels would fail the world-pass cutout test
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        try {
            final ShaderHandle shader = texturedShader();
            bindTexture(textureLocation(spec.ringTexture));
            GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), 1f, 1f, 1f, 1f);
            shader.uploadModel(ringMatrix);
            ussRingDisc().render();
        } finally {
            GL11.glDepthMask(true);
            RenderState.restoreBlendFunc(blendFuncWas);
            RenderState.restore(GL11.GL_BLEND, blendOn);
            RenderState.restore(GL11.GL_ALPHA_TEST, alphaTestOn);
            RenderState.restore(GL11.GL_CULL_FACE, cullOn);
        }
    }

    /** Cache one baked ring mesh per rendered radius. */
    private static IVertexArrayObject ussRingFor(float radius) {
        IVertexArrayObject cached = USS_ORBIT_RINGS.get(radius);
        if (cached != null) {
            return cached;
        }
        final IVertexArrayObject built;
        // MeshBuilder capacity uses six triangle vertices per quad
        try (MeshBuilder mesh = MeshBuilder.of(texturedShader(), RING_SEGMENTS * RING_TUBE_SEGMENTS * 6)) {
            for (int i = 0; i < RING_SEGMENTS; i++) {
                final float a0 = i * 2f * (float) Math.PI / RING_SEGMENTS;
                final float a1 = (i + 1) * 2f * (float) Math.PI / RING_SEGMENTS;
                for (int j = 0; j < RING_TUBE_SEGMENTS; j++) {
                    final float b0 = j * 2f * (float) Math.PI / RING_TUBE_SEGMENTS;
                    final float b1 = (j + 1) * 2f * (float) Math.PI / RING_TUBE_SEGMENTS;
                    ringVertex(mesh, a0, b0, radius);
                    ringVertex(mesh, a1, b0, radius);
                    ringVertex(mesh, a1, b1, radius);
                    ringVertex(mesh, a0, b1, radius);
                }
            }
            built = mesh.build();
        }
        if (USS_ORBIT_RINGS.size() >= MAX_USS_RINGS) {
            final Iterator<Float> oldest = USS_ORBIT_RINGS.keySet()
                .iterator();
            if (oldest.hasNext()) {
                USS_ORBIT_RINGS.get(oldest.next())
                    .delete();
                oldest.remove();
            }
        }
        USS_ORBIT_RINGS.put(radius, built);
        return built;
    }

    private static void ringVertex(MeshBuilder mesh, float a, float b, float radius) {
        final float rr = radius + RING_TUBE_RADIUS * (float) Math.cos(b);
        mesh.vertex(
            rr * (float) Math.cos(a),
            RING_TUBE_RADIUS * (float) Math.sin(b),
            rr * (float) Math.sin(a),
            0.5,
            0.5);
    }

    private static void emitRingDisc(QuadSink sink) {
        sink.vertex(-1f, 0f, -1f, 0f, 0f);
        sink.vertex(1f, 0f, -1f, 1f, 0f);
        sink.vertex(1f, 0f, 1f, 1f, 1f);
        sink.vertex(-1f, 0f, 1f, 0f, 1f);
    }

    /** The one shared ring-disc VAO (a unit square). The bound ring image and the per-planet scale vary per planet. */
    private static IVertexArrayObject USS_RING_DISC;

    private static IVertexArrayObject ussRingDisc() {
        if (USS_RING_DISC != null) {
            return USS_RING_DISC;
        }
        try (MeshBuilder mesh = MeshBuilder.of(texturedShader(), 6)) {
            emitRingDisc(mesh);
            USS_RING_DISC = mesh.build();
        }
        return USS_RING_DISC;
    }

    // ============================= Magnetar field loops (the MAGNETAR render type) =============================

    /**
     * The magnetar's field-line PAIR count (three pairs at 120° around the magnetic axis: six ovals in total): each
     * pair is two ovals in the same plane, one bulging to each side of the axis: the ()() dipole field shape.
     */
    private static final int MAGNETAR_LOOP_PAIRS = 3;

    /**
     * The loop's vertical radius (along the magnetic axis), × the star radius: the loop tips extend well past the star
     * at the poles, and the steep sides make the lines dive into the core at a near-vertical angle.
     */
    private static final float MAGNETAR_LOOP_POLE = 1.6f;

    private static final float MAGNETAR_LOOP_OFFSET = 0.9f;

    /**
     * The loop's horizontal radius (in the plane, perpendicular to the axis), × the star radius: the bulge: the outer
     * edge reaches OFFSET + WIDTH past the star's body.
     */
    private static final float MAGNETAR_LOOP_WIDTH = 1.0f;

    private static final float[] MAGNETAR_LOOP_SCALES = { 1.0f, 1.5f, 2.0f };

    /**
     * The ovals' alpha multipliers (the field dissipates: the larger ovals fade).
     */
    private static final float[] MAGNETAR_LOOP_ALPHA_SCALES = { 1.0f, 0.7f, 0.5f };

    /**
     * The field-line tube radius, × the star radius (the orbit ring's {@link #RING_TUBE_RADIUS} is absolute: scaled by
     * the star radius the lines stay thin on small stars).
     */
    private static final float MAGNETAR_LOOP_TUBE = 0.04f;

    private static final float[] MAGNETAR_LOOP_TUBE_SCALES = { 0.7f, 0.5f, 0.3f };

    private static final int MAGNETAR_LOOP_SEGMENTS = 48;
    private static final int MAGNETAR_LOOP_TUBE_SEGMENTS = 8;

    /**
     * The loops' precession about the magnetic axis (degrees per tick): the slow cage twist (the star's surface layers
     * turn at 0.12–0.16°/tick).
     */
    private static final float MAGNETAR_LOOP_PRECESSION = 0.1f;

    private static final float MAGNETAR_LOOP_ALPHA = 0.5f;

    private static final Matrix4f magnetarMatrix = new Matrix4f();

    public static void renderMagnetarFieldLoops(Matrix4fc base, double time, double starRadius, int tint) {
        if (!shadersReady() || starRadius <= 0.0) return;

        final int argb = tint != 0 ? tint : 0xFFFFFFFF;

        final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean alphaTestOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        final boolean blendOn = GL11.glIsEnabled(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();
        GL11.glDisable(GL11.GL_CULL_FACE); // the tube winding is mixed
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false); // depth test uses the star's written depth
        GL11.glDisable(GL11.GL_ALPHA_TEST); // low-alpha field pixels would fail the world-pass cutout test
        try {
            final ShaderHandle shader = texturedShader();
            shader.use();
            bindTexture(RING_TEXTURE);
            final float precession = (float) ((MAGNETAR_LOOP_PRECESSION * time) % 360f);
            for (int pair = 0; pair < MAGNETAR_LOOP_PAIRS; pair++) {
                for (int loop = 0; loop < 2; loop++) {
                    for (int oval = 0; oval < MAGNETAR_LOOP_SCALES.length; oval++) {
                        // The pair's plane azimuth, plus the loop's 180° flip (one bulge per side of the axis: the ()()
                        // shape). The ovals' uniform scales nest them without crossing.
                        magnetarMatrix.set(base)
                            .rotate(
                                (float) Math.toRadians(precession + pair * 360f / MAGNETAR_LOOP_PAIRS + loop * 180f),
                                0f,
                                1f,
                                0f)
                            .scale((float) starRadius * MAGNETAR_LOOP_SCALES[oval]);
                        GL20.glUniform4f(
                            shader.loc(SharedShaders.U_TINT),
                            ((argb >> 16) & 0xFF) / 255f,
                            ((argb >> 8) & 0xFF) / 255f,
                            (argb & 0xFF) / 255f,
                            MAGNETAR_LOOP_ALPHA * MAGNETAR_LOOP_ALPHA_SCALES[oval]);
                        shader.uploadModel(magnetarMatrix);
                        magnetarLoop(oval).render();
                    }
                }
            }
        } finally {
            GL11.glDepthMask(true);
            RenderState.restoreBlendFunc(blendFuncWas);
            RenderState.restore(GL11.GL_BLEND, blendOn);
            RenderState.restore(GL11.GL_ALPHA_TEST, alphaTestOn);
            RenderState.restore(GL11.GL_CULL_FACE, cullOn);
            ShaderProgram.clear();
        }
    }

    /** Cache field-loop VAOs by dissipation band and tube radius. */
    private static final IVertexArrayObject[] MAGNETAR_LOOP_VAOS = new IVertexArrayObject[MAGNETAR_LOOP_SCALES.length];

    private static IVertexArrayObject magnetarLoop(int oval) {
        final IVertexArrayObject vao = MAGNETAR_LOOP_VAOS[oval];
        if (vao != null) {
            return vao;
        }
        // MeshBuilder capacity uses six triangle vertices per quad
        try (MeshBuilder mesh = MeshBuilder
            .of(texturedShader(), MAGNETAR_LOOP_SEGMENTS * MAGNETAR_LOOP_TUBE_SEGMENTS * 6)) {
            final float tube = MAGNETAR_LOOP_TUBE * MAGNETAR_LOOP_TUBE_SCALES[oval];
            for (int i = 0; i < MAGNETAR_LOOP_SEGMENTS; i++) {
                final float t0 = i * 2f * (float) Math.PI / MAGNETAR_LOOP_SEGMENTS;
                final float t1 = (i + 1) * 2f * (float) Math.PI / MAGNETAR_LOOP_SEGMENTS;
                for (int j = 0; j < MAGNETAR_LOOP_TUBE_SEGMENTS; j++) {
                    final float p0 = j * 2f * (float) Math.PI / MAGNETAR_LOOP_TUBE_SEGMENTS;
                    final float p1 = (j + 1) * 2f * (float) Math.PI / MAGNETAR_LOOP_TUBE_SEGMENTS;
                    magnetarLoopVertex(mesh, t0, p0, tube);
                    magnetarLoopVertex(mesh, t1, p0, tube);
                    magnetarLoopVertex(mesh, t1, p1, tube);
                    magnetarLoopVertex(mesh, t0, p1, tube);
                }
            }
            MAGNETAR_LOOP_VAOS[oval] = mesh.build();
        }
        return MAGNETAR_LOOP_VAOS[oval];
    }

    /**
     * One field-loop point: the loop's oval (center OFFSET from the axis, horizontal radius on X, vertical radius on Y,
     * path angle {@code pathAngle}) plus the circular tube offset of radius {@code tube}: the tube's cross-section
     * frame is the path tangent, the binormal tangent × plane normal (0,0,1), and the plane normal itself.
     */
    private static void magnetarLoopVertex(MeshBuilder mesh, float pathAngle, float tubeAngle, float tube) {
        final float cx = MAGNETAR_LOOP_OFFSET + MAGNETAR_LOOP_WIDTH * (float) Math.cos(pathAngle);
        final float cy = MAGNETAR_LOOP_POLE * (float) Math.sin(pathAngle);
        // The oval's tangent (d/dθ of (OFFSET + WIDTH·cosθ, POLE·sinθ, 0)), normalized
        final float tx = -MAGNETAR_LOOP_WIDTH * (float) Math.sin(pathAngle);
        final float ty = MAGNETAR_LOOP_POLE * (float) Math.cos(pathAngle);
        final float tLen = (float) Math.sqrt(tx * tx + ty * ty);
        final float nx = tx / tLen;
        final float ny = ty / tLen;
        // The tube offset tube·(cosφ·normal + sinφ·binormal) with binormal = tangent × (0,0,1) = (ny, −nx, 0)
        final float cosP = (float) Math.cos(tubeAngle);
        final float sinP = (float) Math.sin(tubeAngle);
        mesh.vertex(cx + tube * sinP * ny, cy - tube * sinP * nx, tube * cosP, 0.5, 0.5);
    }

    // region Supernova / hypernova explosion (the stellar-evolution transient render treatment)

    public static final ResourceLocation SUPERNOVA_SHELL_TEXTURE = new ResourceLocation(
        MODID,
        "textures/uss/star/StarLayer1.png");

    /** The shock shell's Y radius as a fraction of the XZ radius. The shell is a flattened sphere. */
    public static final float SUPERNOVA_SHELL_FLATNESS = 0.01f;

    /** The churn layer's texture: the star's softest surface layer (the diffuse roiling look). */
    public static final ResourceLocation SUPERNOVA_CHURN_TEXTURE = new ResourceLocation(
        MODID,
        "textures/uss/star/StarLayer2.png");

    /** The churn layer's Y spin speed (radians per tick). */
    public static final float SUPERNOVA_CHURN_SPIN_Y = 0.08f;

    /** The churn layer's X spin speed (radians per tick): off-axis so the roll reads 3D. */
    public static final float SUPERNOVA_CHURN_SPIN_X = 0.03f;

    public static void renderSupernovaExplosion(Matrix4fc base, double starRadius, double domeRadius, int shellColor,
        boolean hypernova, float progress) {
        renderSupernovaExplosion(base, starRadius, domeRadius, shellColor, hypernova, progress, false, 0f, 0f);
    }

    public static void renderSupernovaExplosion(Matrix4fc base, double starRadius, double domeRadius, int shellColor,
        boolean hypernova, float progress, boolean shadedShock, float seed, float time) {
        if (!shadersReady() || starRadius <= 0.0 || domeRadius <= 0.0) {
            return;
        }
        final int v = hypernova ? 1 : 0;
        final int flash = shellColor != 0 ? shellColor : 0xFFFFFFFF;
        final float flashR = ((flash >> 16) & 0xFF) / 255f;
        final float flashG = ((flash >> 8) & 0xFF) / 255f;
        final float flashB = (flash & 0xFF) / 255f;

        final float flashAlpha = USSSupernovaExplosion.domeFlashAlpha(progress, hypernova);
        if (flashAlpha > 0f) {
            drawGlowSphere(
                base,
                RING_TEXTURE,
                (float) (domeRadius * USSSupernovaExplosion.DOME_FLASH_RADIUS_FACTOR),
                1.0f,
                flashR,
                flashG,
                flashB,
                flashAlpha);
        }

        final float travel = USSSupernovaExplosion.shellRadiusFraction(progress, hypernova);
        if (travel >= 0f) {
            final float alpha = USSSupernovaExplosion.shellAlpha(progress, hypernova);
            if (alpha > 0f) {
                final float radius = (float) (starRadius * USSSupernovaExplosion.SHELL_START_FACTOR
                    + (domeRadius - starRadius * USSSupernovaExplosion.SHELL_START_FACTOR) * travel);
                final int shellTint = USSSupernovaExplosion.SHELL_COLOR[v];
                if (shadedShock) {
                    USSStarRenderer.renderShockFront(base, radius, travel, alpha, shellTint, seed, time);
                } else drawGlowSphere(
                    base,
                    SUPERNOVA_SHELL_TEXTURE,
                    radius,
                    SUPERNOVA_SHELL_FLATNESS,
                    ((shellTint >> 16) & 0xFF) / 255f,
                    ((shellTint >> 8) & 0xFF) / 255f,
                    (shellTint & 0xFF) / 255f,
                    alpha);
            }
        }

        // The GRB jets: two layered additive beams out of the star's poles: the near-white core beam under the
        // light-blue glow shells (see {@code USSSupernovaExplosion.jetLayer*}).
        final float jetAlpha = USSSupernovaExplosion.jetAlpha(progress, hypernova);
        if (jetAlpha > 0f) {
            final float jetLength = (float) domeRadius * USSSupernovaExplosion.JET_LENGTH_FACTOR;
            final float jetThickness = jetLength * USSSupernovaExplosion.JET_THICKNESS_FACTOR;
            for (int layer = 0; layer < USSSupernovaExplosion.JET_LAYERS; layer++) {
                final float alpha = jetAlpha * USSSupernovaExplosion.jetLayerAlphaFactor(layer);
                if (alpha <= 0.003f) {
                    continue;
                }
                final int jetTint = USSSupernovaExplosion.jetLayerColor(layer);
                final float thickness = jetThickness * USSSupernovaExplosion.jetLayerRadiusFactor(layer);
                drawJetBeam(
                    base,
                    jetLength,
                    thickness,
                    ((jetTint >> 16) & 0xFF) / 255f,
                    ((jetTint >> 8) & 0xFF) / 255f,
                    (jetTint & 0xFF) / 255f,
                    alpha,
                    true);
                drawJetBeam(
                    base,
                    jetLength,
                    thickness,
                    ((jetTint >> 16) & 0xFF) / 255f,
                    ((jetTint >> 8) & 0xFF) / 255f,
                    (jetTint & 0xFF) / 255f,
                    alpha,
                    false);
            }
        }
    }

    public static void renderSupernovaChurn(Matrix4fc base, double time, float starRadius, int coreColor) {
        if (!shadersReady() || starRadius <= 0f) {
            return;
        }
        final float radius = starRadius * USSSupernovaExplosion.churnRadiusFactor(time);
        final float alpha = USSSupernovaExplosion.churnAlpha(time);
        if (alpha <= 0.003f) {
            return;
        }
        final int tint = coreColor != 0 ? coreColor : 0xFFFFFFFF;
        final boolean blendWas = GL11.glGetBoolean(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();
        final long cullWas = beginSphereCull(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false); // depth writes are off and the depth test stays on
        try {
            final ShaderHandle shader = texturedShader();
            shader.use();
            bindTexture(SUPERNOVA_CHURN_TEXTURE);
            churnMatrix.set(base)
                .scale(radius, radius, radius)
                .rotate((float) (time * SUPERNOVA_CHURN_SPIN_Y), 0f, 1f, 0f)
                .rotate((float) (time * SUPERNOVA_CHURN_SPIN_X), 1f, 0f, 0f);
            GL20.glUniform4f(
                shader.loc(SharedShaders.U_TINT),
                ((tint >> 16) & 0xFF) / 255f,
                ((tint >> 8) & 0xFF) / 255f,
                (tint & 0xFF) / 255f,
                alpha);
            shader.uploadModel(churnMatrix);
            eohSphere.render();
        } finally {
            GL11.glDepthMask(true);
            endSphereCull(cullWas);
            RenderState.restoreBlendFunc(blendFuncWas);
            RenderState.restore(GL11.GL_BLEND, blendWas);
            ShaderProgram.clear();
        }
    }

    public static void renderSupernovaRingFlashes(Matrix4fc base, List<TileEntityEyeOfHarmony.PlanetSpec> specs,
        float starSize, float shellRadius, float shellAlpha, int flashColor) {
        if (!shadersReady() || specs == null || specs.isEmpty() || shellRadius <= 0f || shellAlpha <= 0.003f) {
            return;
        }
        final int count = Math.min(specs.size(), MAX_USS_PLANETS);
        final int tint = flashColor != 0 ? flashColor : 0xFFFFFFFF;
        final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean alphaTestOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        final boolean blendOn = GL11.glIsEnabled(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();
        GL11.glDisable(GL11.GL_CULL_FACE); // the torus winding is mixed
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        // low-alpha ring flash pixels would fail the world-pass cutout test
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        try {
            final ShaderHandle shader = texturedShader();
            shader.use();
            bindTexture(RING_TEXTURE);
            for (int i = 0; i < count; i++) {
                final TileEntityEyeOfHarmony.PlanetSpec spec = specs.get(i);
                final float radius = 0.2f + spec.distance + 0.2f * starSize;
                final float alpha = USSSupernovaExplosion.ringFlashAlpha(shellRadius, radius, shellAlpha);
                if (alpha <= 0.003f) {
                    continue;
                }
                ringMatrix.set(base)
                    .rotate((float) Math.toRadians(spec.xAngle), 1f, 0f, 0f)
                    .rotate((float) Math.toRadians(spec.zAngle), 0f, 0f, 1f);
                GL20.glUniform4f(
                    shader.loc(SharedShaders.U_TINT),
                    ((tint >> 16) & 0xFF) / 255f,
                    ((tint >> 8) & 0xFF) / 255f,
                    (tint & 0xFF) / 255f,
                    alpha);
                shader.uploadModel(ringMatrix);
                ussRingFor(radius).render();
            }
        } finally {
            GL11.glDepthMask(true);
            RenderState.restoreBlendFunc(blendFuncWas);
            RenderState.restore(GL11.GL_BLEND, blendOn);
            RenderState.restore(GL11.GL_ALPHA_TEST, alphaTestOn);
            RenderState.restore(GL11.GL_CULL_FACE, cullOn);
            ShaderProgram.clear();
        }
    }

    /** Shared model for the explosion's glow spheres. */
    private static final Matrix4f glowSphereMatrix = new Matrix4f();

    /** Shared model for the churn layer (the star's close roiling surface). */
    private static final Matrix4f churnMatrix = new Matrix4f();

    /** Shared model for the GRB jet beams. */
    private static final Matrix4f jetBeamMatrix = new Matrix4f();

    private static void drawGlowSphere(Matrix4fc base, ResourceLocation texture, float radius, float flatY, float r,
        float g, float b, float alpha) {
        if (radius <= 0f || alpha <= 0.003f) {
            return;
        }
        final boolean blendWas = GL11.glGetBoolean(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();
        final long cullWas = beginSphereCull(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false); // depth writes are off and the depth test stays on
        try {
            final ShaderHandle shader = texturedShader();
            shader.use();
            bindTexture(texture);
            glowSphereMatrix.set(base)
                .scale(radius, radius * flatY, radius);
            GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), r, g, b, alpha);
            shader.uploadModel(glowSphereMatrix);
            eohSphere.render();
        } finally {
            GL11.glDepthMask(true);
            endSphereCull(cullWas);
            RenderState.restoreBlendFunc(blendFuncWas);
            RenderState.restore(GL11.GL_BLEND, blendWas);
            ShaderProgram.clear();
        }
    }

    private static void drawJetBeam(Matrix4fc base, float length, float thickness, float r, float g, float b,
        float alpha, boolean positive) {
        if (length <= 0f || thickness <= 0f || alpha <= 0.003f) {
            return;
        }
        final boolean blendWas = GL11.glGetBoolean(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();
        final long cullWas = beginSphereCull(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false); // depth writes are off and the depth test stays on
        try {
            final ShaderHandle shader = texturedShader();
            shader.use();
            bindTexture(RING_TEXTURE);
            jetBeamMatrix.set(base)
                .translate(0f, (positive ? 1f : -1f) * length / 2f, 0f)
                .scale(thickness, length / 2f, thickness);
            GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), r, g, b, alpha);
            shader.uploadModel(jetBeamMatrix);
            eohSphere.render();
        } finally {
            GL11.glDepthMask(true);
            endSphereCull(cullWas);
            RenderState.restoreBlendFunc(blendFuncWas);
            RenderState.restore(GL11.GL_BLEND, blendWas);
            ShaderProgram.clear();
        }
    }

    // endregion

    private static void bindTexture(ResourceLocation location) {
        FMLClientHandler.instance()
            .getClient()
            .getTextureManager()
            .bindTexture(location);
    }

    private static ResourceLocation textureLocation(String path) {
        return new ResourceLocation(MODID, path.endsWith(".png") ? path : path + ".png");
    }

    /** One cube mesh per drawn dimension block (the textured USS planet): cached like the legacy ORBIT_MESHES. */
    private static final Map<Block, IVertexArrayObject> USS_PLANET_CUBES = new LinkedHashMap<>();

    private static final int MAX_USS_PLANET_CUBES = 16;

    private static IVertexArrayObject ussCubeFor(Block block) {
        IVertexArrayObject cached = USS_PLANET_CUBES.get(block);
        if (cached != null) {
            return cached;
        }
        IVertexArrayObject built;
        try (MeshBuilder mesh = MeshBuilder.of(texturedShader(), VERTICES_PER_BLOCK)) {
            addRenderedBlockInWorld(mesh, block, 0, IDENTITY);
            built = mesh.build();
        }
        if (USS_PLANET_CUBES.size() >= MAX_USS_PLANET_CUBES) {
            final Iterator<Block> oldest = USS_PLANET_CUBES.keySet()
                .iterator();
            if (oldest.hasNext()) {
                USS_PLANET_CUBES.get(oldest.next())
                    .delete();
                oldest.remove();
            }
        }
        USS_PLANET_CUBES.put(block, built);
        return built;
    }

    // The shared textured planet cube uses the cross-layout stitched.png texture.
    //
    // The middle row is back, left, front, right. The top face is above front. The bottom face is below front. One cube
    // mesh is shared by all planets. The bound texture changes per planet. The face order is left, bottom, front,
    // right, top, back. The coordinates are left X = -0.5, bottom Y = -0.5, front Z = -0.5, right X = +0.5, top Y =
    // +0.5, back Z = +0.5.
    private static final int[][] STITCH_FACE_CORNERS = { { 1, 0, 7, 6 }, // left
        { 5, 2, 1, 6 }, // bottom
        { 6, 7, 4, 5 }, // front
        { 5, 4, 3, 2 }, // right
        { 3, 4, 7, 0 }, // top
        { 2, 3, 0, 1 } // back
    };

    /** The stitched cell for each face in {@link #STITCH_FACE_CORNERS} order. */
    private static final int[][] STITCH_FACE_CELL = { { 1, 1 }, // left
        { 2, 2 }, // bottom
        { 2, 1 }, // front
        { 3, 1 }, // right
        { 2, 0 }, // top
        { 0, 1 } // back
    };

    /**
     * Per-face, per-vertex U selection (1 = maxU, 0 = minU) in {@link #STITCH_FACE_CORNERS} order. The UVs place each
     * cell's physical image edges on the cube edges they sit on when the cross net is folded.
     */
    private static final int[][] STITCH_FACE_U = { { 0, 0, 1, 1 }, // left
        { 1, 1, 0, 0 }, // bottom
        { 0, 0, 1, 1 }, // front
        { 0, 0, 1, 1 }, // right
        { 1, 1, 0, 0 }, // top
        { 0, 0, 1, 1 } // back
    };

    /** Per-face, per-vertex V selection (1 = maxV, 0 = minV) in {@link #STITCH_FACE_CORNERS} order. */
    private static final int[][] STITCH_FACE_V = { { 1, 0, 0, 1 }, // left
        { 0, 1, 1, 0 }, // bottom
        { 1, 0, 0, 1 }, // front
        { 1, 0, 0, 1 }, // right
        { 0, 1, 1, 0 }, // top
        { 1, 0, 0, 1 } // back
    };

    private static final float[] STITCH_CUBE_X = { -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, -0.5f };
    private static final float[] STITCH_CUBE_Y = { 0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f };
    private static final float[] STITCH_CUBE_Z = { 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, -0.5f, -0.5f, -0.5f };

    /** Emit the shared planet cube with six faces mapped to the stitched cells. */
    private static void emitStitchedCube(QuadSink sink) {
        for (int face = 0; face < 6; face++) {
            final int col = STITCH_FACE_CELL[face][0];
            final int row = STITCH_FACE_CELL[face][1];
            final float minU = col / 4f;
            final float maxU = (col + 1) / 4f;
            final float minV = row / 3f;
            final float maxV = (row + 1) / 3f;
            final int[] corners = STITCH_FACE_CORNERS[face];
            for (int i = 0; i < 4; i++) {
                final float u = STITCH_FACE_U[face][i] == 1 ? maxU : minU;
                final float v = STITCH_FACE_V[face][i] == 1 ? maxV : minV;
                sink.vertex(STITCH_CUBE_X[corners[i]], STITCH_CUBE_Y[corners[i]], STITCH_CUBE_Z[corners[i]], u, v);
            }
        }
    }

    /** The one shared cube VAO (identical cross-layout UVs for every planet). The bound texture varies per planet. */
    private static IVertexArrayObject USS_STITCHED_CUBE;

    private static IVertexArrayObject ussStitchedCube() {
        if (USS_STITCHED_CUBE != null) {
            return USS_STITCHED_CUBE;
        }
        try (MeshBuilder mesh = MeshBuilder.of(texturedShader(), 6 * 6)) {
            emitStitchedCube(mesh);
            USS_STITCHED_CUBE = mesh.build();
        }
        return USS_STITCHED_CUBE;
    }

    // the planet cache has one cube per orbit slot
    private static final int MAX_USS_PLANETS = java.util.Arrays.stream(tectech.voidcraft.uss.USSOrbitBand.values())
        .mapToInt(band -> band.slotCount)
        .sum();

    // the ring cache has room for several systems
    private static final int MAX_USS_RINGS = 64;

    /** The orbit angular speed scale for USS planet spin. */
    private static final float USS_ORBIT_SPEED_SCALE = 0.1f;

    private static final Matrix4f planetMatrix = new Matrix4f();

    public static void renderOrbits(Matrix4fc base, List<TileEntityEyeOfHarmony.OrbitingObject> objects, double time,
        float starSize, float speedScale, float starRescale) {
        if (orbitShader == null || !orbitShader.isValid() || objects.isEmpty()) return;

        final int count = Math.min(objects.size(), MAX_ORBIT_OBJECTS);
        if (objects.size() > MAX_ORBIT_OBJECTS && !warnedOrbitOverflow) {
            warnedOrbitOverflow = true;
            TecTech.LOGGER.warn(
                "Eye of Harmony has {} orbiting objects, only {} can be drawn",
                objects.size(),
                MAX_ORBIT_OBJECTS);
        }

        final IVertexArrayObject mesh = orbitMesh(objects, count);
        if (mesh == null) return;

        orbitTransforms.clear();
        for (int i = 0; i < count; i++) {
            final TileEntityEyeOfHarmony.OrbitingObject obj = objects.get(i);

            final float orbitAngle = (float) ((obj.orbitSpeed * speedScale * time) % 360f);
            final float spinAngle = (float) ((obj.rotationSpeed * speedScale * time) % 360f);

            orbitTransforms.put(obj.zAngle * DEG_TO_RAD)
                .put(obj.xAngle * DEG_TO_RAD)
                .put(orbitAngle * DEG_TO_RAD)
                .put(spinAngle * DEG_TO_RAD)
                .put(-0.2f - obj.distance - starRescale * starSize)
                .put(obj.scale);
        }
        orbitTransforms.flip();

        orbitShader.use();
        GL20.glUniform3(orbitShader.loc(ORBIT_OBJECTS), orbitTransforms);
        orbitShader.uploadModel(base);
        mesh.render();
        ShaderProgram.clear();
    }

    private static IVertexArrayObject orbitMesh(List<TileEntityEyeOfHarmony.OrbitingObject> objects, int count) {
        for (int i = 0; i < ORBIT_MESHES.size(); i++) {
            final OrbitMesh cached = ORBIT_MESHES.get(i);
            if (cached.matches(objects, count)) return cached.vao;
        }

        final Block[] blocks = new Block[count];
        for (int i = 0; i < count; i++) {
            blocks[i] = objects.get(i).block;
        }

        final IVertexArrayObject built;
        try (MeshBuilder mesh = MeshBuilder.of(orbitShader, count * VERTICES_PER_BLOCK)) {
            for (int i = 0; i < count; i++) {
                mesh.instanceIndex(i);
                addRenderedBlockInWorld(mesh, blocks[i], 0, IDENTITY);
            }
            built = mesh.build();
        }

        final int cap = Math.max(1, ConfigHandler.visual.EOH_ORBIT_MESH_CACHE_SIZE);
        final int excess = ORBIT_MESHES.size() - cap + 1;
        if (excess > 0) {
            for (int i = 0; i < excess; i++) {
                ORBIT_MESHES.get(i).vao.delete();
            }
            ORBIT_MESHES.subList(0, excess)
                .clear();
        }
        ORBIT_MESHES.add(new OrbitMesh(blocks, built));
        return built;
    }

    private static final class OrbitMesh {

        private final Block[] blocks;
        private final IVertexArrayObject vao;

        OrbitMesh(Block[] blocks, IVertexArrayObject vao) {
            this.blocks = blocks;
            this.vao = vao;
        }

        boolean matches(List<TileEntityEyeOfHarmony.OrbitingObject> objects, int count) {
            if (blocks.length != count) return false;
            for (int i = 0; i < count; i++) {
                if (blocks[i] != objects.get(i).block) return false;
            }
            return true;
        }
    }

    private static boolean shadersReady() {
        return SharedShaders.ready() && eohSphere != null;
    }

    // region Dyson Swarm shell (the Voidcraft infrastructure pass: the star's satellite swarm)

    /**
     * The shell's radial offset from the star's rendered surface (blocks): the swarm's cage sits a little OUTSIDE the
     * star's surface so the star stays clearly visible through the shell.
     */
    public static final float DYSON_SHELL_MARGIN = 0.35f;

    public static final float DYSON_TRIANGLE_EDGE = 0.12f;

    public static final float DYSON_TRIANGLE_GAP = 0.9f;

    public static final float DYSON_ROTATION_SPEED = 0.002f;

    public static final float DYSON_TILT = 0.35f;

    /** The shell tint is packed ARGB for the textured shader's u_Tint. */
    public static final int DYSON_SHELL_TINT = 0xFF3C3C3C;

    /** The accent layer's size relative to the gray panel (the dark blue core inside each panel). */
    public static final float DYSON_ACCENT_SCALE = 0.85f;

    public static final float DYSON_ACCENT_OFFSET = 0.001f;

    /** The accent tint is packed ARGB for the textured shader's u_Tint. */
    public static final int DYSON_ACCENT_TINT = 0xE6081536;

    /** The Stellar Injector's panel tint (light gray, near-opaque): packed ARGB. */
    public static final int INJECTOR_SHELL_TINT = 0xFFBDBDBD;

    /** The Stellar Injector's accent core tint (orange, near-opaque): packed ARGB. */
    public static final int INJECTOR_ACCENT_TINT = 0xFFE07820;

    /** The Stellar Gravitational Lens's panel tint (dark gray, near-opaque): packed ARGB. */
    public static final int LENS_SHELL_TINT = 0xFF4A4A4A;

    /** The Stellar Gravitational Lens's accent core tint (light green, near-opaque): packed ARGB. */
    public static final int LENS_ACCENT_TINT = 0xFF9FE89F;

    /** The Continuum Stabilizer's panel tint (gray, near-opaque): packed ARGB. */
    public static final int STABILIZER_SHELL_TINT = 0xFF8A8A8A;

    /** The Continuum Stabilizer's accent core tint (dark purple, near-opaque): packed ARGB. */
    public static final int STABILIZER_ACCENT_TINT = 0xFF3D1E63;

    /** Shell-VAO cache cap (FIFO eviction, the same policy as the orbit rings). */
    public static final int DYSON_SHELL_CACHE_MAX = 8;

    private static final Matrix4f dysonMatrix = new Matrix4f();

    /** One shell VAO per distinct (radius, edge, accent faces): the radius is stable per star. */
    private static final Map<Integer, IVertexArrayObject> DYSON_SHELLS = new LinkedHashMap<>();

    public static void renderUSSDysonSwarm(Matrix4fc base, double time, float starSize, long count, long capacity) {
        renderUSSInfraShell(
            base,
            time,
            starSize + DYSON_SHELL_MARGIN,
            DYSON_TRIANGLE_EDGE,
            count,
            capacity,
            DYSON_SHELL_TINT,
            DYSON_ACCENT_TINT,
            true);
    }

    public static void renderUSSInfraShell(Matrix4fc base, double time, float radius, float edge, long count,
        long capacity, int shellTint, int accentTint) {
        renderUSSInfraShell(base, time, radius, edge, count, capacity, shellTint, accentTint, false);
    }

    public static void renderUSSInfraShell(Matrix4fc base, double time, float radius, float edge, long count,
        long capacity, int shellTint, int accentTint, boolean innerAccent) {
        if (!shadersReady() || count <= 0L || capacity <= 0L) return;

        FMLClientHandler.instance()
            .getClient()
            .getTextureManager()
            .bindTexture(RING_TEXTURE);

        final IVertexArrayObject shell = infraShellFor(radius, edge, innerAccent);

        // The fraction of the shell drawn this frame (clamped to the full mesh).
        final int total = (int) USSInfraShell.triangleCount(radius, edge);
        int draw = (int) (total * Math.min(1.0, (double) count / (double) capacity));
        if (draw > total) draw = total;
        if (draw < 1) draw = 1;

        final boolean blendWas = GL11.glGetBoolean(GL11.GL_BLEND);
        final long blendFuncWas = RenderState.savedBlendFunc();
        final boolean cullWas = GL11.glGetBoolean(GL11.GL_CULL_FACE);
        final boolean alphaTestWas = GL11.glGetBoolean(GL11.GL_ALPHA_TEST);
        final boolean depthMaskWas = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);

        try {
            if (cullWas) GL11.glDisable(GL11.GL_CULL_FACE); // double-sided panels
            if (alphaTestWas) GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            dysonMatrix.set(base)
                .rotate(DYSON_TILT, 1f, 0f, 0f)
                .rotate((float) (time * DYSON_ROTATION_SPEED), 0f, 1f, 0f);

            final ShaderHandle shader = texturedShader();
            shader.use();
            shader.uploadModel(dysonMatrix);

            // depth writes are enabled for the shell pass.
            GL11.glDepthMask(true);
            dysonTint(shader, shellTint);
            shell.render(0, draw * 3);
            // the accent pass includes the inner and outer sides of each panel.
            GL11.glDepthMask(false);
            dysonTint(shader, accentTint);
            if (innerAccent) {
                // each panel mesh contains the outer and inner faces.
                shell.render(total * 3, draw * 6);
            } else {
                shell.render(total * 3, draw * 3);
            }
        } finally {
            GL11.glDepthMask(depthMaskWas);
            ShaderProgram.clear();
            RenderState.restore(GL11.GL_BLEND, blendWas);
            RenderState.restoreBlendFunc(blendFuncWas);
            RenderState.restore(GL11.GL_ALPHA_TEST, alphaTestWas);
            RenderState.restore(GL11.GL_CULL_FACE, cullWas);
        }
    }

    /** Unpacks a packed-ARGB tint into the textured shader's u_Tint (the shell's two layers). */
    private static void dysonTint(ShaderHandle shader, int tint) {
        GL20.glUniform4f(
            shader.loc(SharedShaders.U_TINT),
            ((tint >> 16) & 0xFF) / 255f,
            ((tint >> 8) & 0xFF) / 255f,
            (tint & 0xFF) / 255f,
            ((tint >> 24) & 0xFF) / 255f);
    }

    /**
     * One shell VAO per distinct (radius, edge, accent faces) triple (baked triangles): cached like
     * {@link #ussRingFor}. The key packs the quantized radius (cm), edge (cm) and the inner-accent flag. The radius is
     * the dominant term so shells of different stars never collide.
     */
    private static IVertexArrayObject infraShellFor(float radius, float edge, boolean innerAccent) {
        final Integer key = (Math.round(radius * 100f) * 10_000 + Math.round(edge * 100f)) * 2 + (innerAccent ? 1 : 0);
        IVertexArrayObject cached = DYSON_SHELLS.get(key);
        if (cached != null) {
            return cached;
        }
        final int rows = USSInfraShell.rowCount(radius, edge);
        final int[] segs = new int[rows];
        final float[] offsets = new float[rows];
        int total = 0;
        for (int row = 0; row < rows; row++) {
            segs[row] = USSInfraShell.rowSegments(radius, row, rows, edge);
            total += USSInfraShell.rowTriangles(segs[row], row, rows);
            if (row > 0) {
                // each row starts between the previous row's segments.
                offsets[row] = offsets[row - 1] + (float) Math.PI / segs[row - 1];
            }
        }
        // panel triples are sorted by a deterministic interleaved hash.
        final int[] eRow = new int[total];
        final int[] eCol = new int[total];
        final int[] eDir = new int[total];
        int[] hashes = new int[total];
        for (int i = 0; i < total; i++) {
            int rest = i;
            int row = 0;
            while (rest >= USSInfraShell.rowTriangles(segs[row], row, rows)) {
                rest -= USSInfraShell.rowTriangles(segs[row], row, rows);
                row++;
            }
            eRow[i] = row;
            if (rows > 2 && row > 0 && row < rows - 1) {
                eCol[i] = rest / 2;
                eDir[i] = rest % 2;
            } else {
                eCol[i] = rest;
                eDir[i] = row == rows - 1 ? 0 : 1;
            }
            hashes[i] = dysonHash(eRow[i], eCol[i], eDir[i]);
        }
        final Integer[] byHash = new Integer[total];
        for (int i = 0; i < total; i++) {
            byHash[i] = i;
        }
        java.util.Arrays.sort(byHash, (a, b) -> Integer.compare(hashes[a], hashes[b]));

        final IVertexArrayObject built;
        // The capacity is in VERTICES (one per emitted corner): each panel emits three for the gray layer and three per
        // accent face (outer always, inner when innerAccent).
        try (MeshBuilder mesh = MeshBuilder.of(texturedShader(), total * (innerAccent ? 9 : 6))) {
            for (int i = 0; i < total; i++) {
                final int idx = byHash[i];
                infraTriangle(
                    mesh,
                    radius,
                    edge,
                    eRow[idx],
                    eCol[idx],
                    eDir[idx],
                    offsets[eRow[idx]],
                    radius,
                    DYSON_TRIANGLE_GAP);
            }
            for (int i = 0; i < total; i++) {
                final int idx = byHash[i];
                infraTriangle(
                    mesh,
                    radius,
                    edge,
                    eRow[idx],
                    eCol[idx],
                    eDir[idx],
                    offsets[eRow[idx]],
                    radius + DYSON_ACCENT_OFFSET,
                    DYSON_TRIANGLE_GAP * DYSON_ACCENT_SCALE);
                if (innerAccent) {
                    infraTriangle(
                        mesh,
                        radius,
                        edge,
                        eRow[idx],
                        eCol[idx],
                        eDir[idx],
                        offsets[eRow[idx]],
                        radius - DYSON_ACCENT_OFFSET,
                        DYSON_TRIANGLE_GAP * DYSON_ACCENT_SCALE);
                }
            }
            built = mesh.build();
        }
        if (DYSON_SHELLS.size() >= DYSON_SHELL_CACHE_MAX) {
            final Iterator<Integer> oldest = DYSON_SHELLS.keySet()
                .iterator();
            if (oldest.hasNext()) {
                DYSON_SHELLS.get(oldest.next())
                    .delete();
                oldest.remove();
            }
        }
        DYSON_SHELLS.put(key, built);
        return built;
    }

    private static int dysonHash(int row, int col, int dir) {
        int h = (row * 73856093) ^ (col * 19349663) ^ (dir * 83492791);
        h ^= h >>> 16;
        h *= 0x7feb352d;
        h ^= h >>> 15;
        h *= 0x846ca68b;
        h ^= h >>> 16;
        return h;
    }

    private static void infraTriangle(MeshBuilder mesh, float radius, float edge, int row, int segment, int direction,
        float bottomOffset, float layerRadius, float scale) {
        final int rows = USSInfraShell.rowCount(radius, edge);
        final float rowStep = (float) Math.PI / rows;
        final float th0 = -((float) Math.PI / 2f) + row * rowStep;
        final float th1 = th0 + rowStep;
        final int segs = USSInfraShell.rowSegments(radius, row, rows, edge);
        final float segStep = 2f * (float) Math.PI / segs;
        final float ph0 = bottomOffset + segment * segStep;
        final float ph1 = ph0 + segStep;
        final float tph0 = bottomOffset + segStep * 0.5f + segment * segStep;
        final float tph1 = tph0 + segStep;

        final float[] b0 = dysonPoint(layerRadius, th0, ph0);
        final float[] b1 = dysonPoint(layerRadius, th0, ph1);
        final float[] t0 = dysonPoint(layerRadius, th1, tph0);
        final float[] t1 = dysonPoint(layerRadius, th1, tph1);

        final float[][] corners = direction == 0 ? new float[][] { b0, b1, t0 } : new float[][] { t0, t1, b1 };

        final float cx = (corners[0][0] + corners[1][0] + corners[2][0]) / 3f;
        final float cy = (corners[0][1] + corners[1][1] + corners[2][1]) / 3f;
        final float cz = (corners[0][2] + corners[1][2] + corners[2][2]) / 3f;

        for (int v = 0; v < 3; v++) {
            final float[] c = corners[v];
            mesh.triangleVertex(
                cx + (c[0] - cx) * scale,
                cy + (c[1] - cy) * scale,
                cz + (c[2] - cz) * scale,
                0.5f,
                0.5f);
        }
    }

    /** A point on the shell sphere: latitude {@code theta} (−π/2..π/2), longitude {@code phi}. */
    private static float[] dysonPoint(float radius, float theta, float phi) {
        final float ct = (float) Math.cos(theta);
        return new float[] { radius * ct * (float) Math.cos(phi), radius * (float) Math.sin(theta),
            radius * ct * (float) Math.sin(phi) };
    }

    // endregion

    static final double[] BLOCK_X = { -0.5, -0.5, +0.5, +0.5, +0.5, +0.5, -0.5, -0.5 };
    static final double[] BLOCK_Y = { +0.5, -0.5, -0.5, +0.5, +0.5, -0.5, -0.5, +0.5 };
    static final double[] BLOCK_Z = { +0.5, +0.5, +0.5, +0.5, -0.5, -0.5, -0.5, -0.5 };

    private static final float[] cornerX = new float[8];
    private static final float[] cornerY = new float[8];
    private static final float[] cornerZ = new float[8];
    private static final Vector3f corner = new Vector3f();

    public static void addRenderedBlockInWorld(final QuadSink sink, final Block block, final int meta,
        final Matrix4fc transform) {
        for (int i = 0; i < 8; i++) {
            corner.set((float) BLOCK_X[i], (float) BLOCK_Y[i], (float) BLOCK_Z[i]);
            transform.transformPosition(corner);
            cornerX[i] = corner.x;
            cornerY[i] = corner.y;
            cornerZ[i] = corner.z;
        }
        emitBlock(sink, block, meta);
    }

    private static void emitBlock(final QuadSink sink, final Block block, final int meta) {
        IIcon texture;

        double minU;
        double maxU;
        double minV;
        double maxV;

        {
            texture = block.getIcon(4, meta);

            minU = texture.getMinU();
            maxU = texture.getMaxU();
            minV = texture.getMinV();
            maxV = texture.getMaxV();

            sink.vertex(cornerX[1], cornerY[1], cornerZ[1], maxU, maxV);
            sink.vertex(cornerX[0], cornerY[0], cornerZ[0], maxU, minV);
            sink.vertex(cornerX[7], cornerY[7], cornerZ[7], minU, minV);
            sink.vertex(cornerX[6], cornerY[6], cornerZ[6], minU, maxV);
        }

        {
            // Bottom face.
            texture = block.getIcon(0, meta);

            minU = texture.getMinU();
            maxU = texture.getMaxU();
            minV = texture.getMinV();
            maxV = texture.getMaxV();

            sink.vertex(cornerX[5], cornerY[5], cornerZ[5], maxU, minV);
            sink.vertex(cornerX[2], cornerY[2], cornerZ[2], maxU, maxV);
            sink.vertex(cornerX[1], cornerY[1], cornerZ[1], minU, maxV);
            sink.vertex(cornerX[6], cornerY[6], cornerZ[6], minU, minV);
        }

        {
            texture = block.getIcon(2, meta);

            minU = texture.getMinU();
            maxU = texture.getMaxU();
            minV = texture.getMinV();
            maxV = texture.getMaxV();

            sink.vertex(cornerX[6], cornerY[6], cornerZ[6], maxU, maxV);
            sink.vertex(cornerX[7], cornerY[7], cornerZ[7], maxU, minV);
            sink.vertex(cornerX[4], cornerY[4], cornerZ[4], minU, minV);
            sink.vertex(cornerX[5], cornerY[5], cornerZ[5], minU, maxV);
        }

        {
            texture = block.getIcon(5, meta);

            minU = texture.getMinU();
            maxU = texture.getMaxU();
            minV = texture.getMinV();
            maxV = texture.getMaxV();

            sink.vertex(cornerX[5], cornerY[5], cornerZ[5], maxU, maxV);
            sink.vertex(cornerX[4], cornerY[4], cornerZ[4], maxU, minV);
            sink.vertex(cornerX[3], cornerY[3], cornerZ[3], minU, minV);
            sink.vertex(cornerX[2], cornerY[2], cornerZ[2], minU, maxV);
        }

        {
            texture = block.getIcon(1, meta);

            minU = texture.getMinU();
            maxU = texture.getMaxU();
            minV = texture.getMinV();
            maxV = texture.getMaxV();

            sink.vertex(cornerX[3], cornerY[3], cornerZ[3], maxU, maxV);
            sink.vertex(cornerX[4], cornerY[4], cornerZ[4], maxU, minV);
            sink.vertex(cornerX[7], cornerY[7], cornerZ[7], minU, minV);
            sink.vertex(cornerX[0], cornerY[0], cornerZ[0], minU, maxV);
        }

        {
            texture = block.getIcon(3, meta);

            minU = texture.getMinU();
            maxU = texture.getMaxU();
            minV = texture.getMinV();
            maxV = texture.getMaxV();

            sink.vertex(cornerX[2], cornerY[2], cornerZ[2], maxU, maxV);
            sink.vertex(cornerX[3], cornerY[3], cornerZ[3], maxU, minV);
            sink.vertex(cornerX[0], cornerY[0], cornerZ[0], minU, minV);
            sink.vertex(cornerX[1], cornerY[1], cornerZ[1], minU, maxV);
        }
    }

    private static final long CULL_ENABLED_BIT = 1L << 32;

    public static long beginSphereCull(boolean invertFrontFace) {
        final long saved = (GL11.glGetBoolean(GL11.GL_CULL_FACE) ? CULL_ENABLED_BIT : 0L)
            | (GL11.glGetInteger(GL11.GL_FRONT_FACE) & 0xFFFFL) << 16
            | (GL11.glGetInteger(GL11.GL_CULL_FACE_MODE) & 0xFFFFL);

        GL11.glEnable(GL11.GL_CULL_FACE);
        if (invertFrontFace) {
            GL11.glFrontFace(GL11.GL_CW);
            GL11.glCullFace(GL11.GL_BACK);
        } else {
            GL11.glFrontFace(GL11.GL_CCW);
            GL11.glCullFace(GL11.GL_FRONT);
        }
        return saved;
    }

    public static void endSphereCull(long saved) {
        GL11.glFrontFace((int) (saved >>> 16) & 0xFFFF);
        GL11.glCullFace((int) saved & 0xFFFF);
        RenderState.restore(GL11.GL_CULL_FACE, (saved & CULL_ENABLED_BIT) != 0);
    }

    public static IVertexArrayObject buildSphere(ShaderHandle shader, int slices, int stacks) {
        try (MeshBuilder mesh = MeshBuilder.of(shader, slices * stacks * 6)) {
            for (int i = 0; i < stacks; i++) {
                final double v0 = (double) i / (double) stacks;
                final double v1 = (double) (i + 1) / (double) stacks;

                final double phi0 = Math.PI / 2.0 - i * Math.PI / stacks;
                final double phi1 = Math.PI / 2.0 - (i + 1) * Math.PI / stacks;

                final double y0 = Math.sin(phi0);
                final double y1 = Math.sin(phi1);

                final double r0 = Math.cos(phi0);
                final double r1 = Math.cos(phi1);

                for (int j = 0; j < slices; j++) {
                    final float uu0 = (float) (1.0 - (double) j / (double) slices);
                    final float uu1 = (float) (1.0 - (double) (j + 1) / (double) slices);

                    final double th0 = j * 2.0 * Math.PI / slices;
                    final double th1 = (j + 1) * 2.0 * Math.PI / slices;

                    final double x00 = r0 * Math.cos(th0);
                    final double z00 = r0 * Math.sin(th0);

                    final double x10 = r1 * Math.cos(th0);
                    final double z10 = r1 * Math.sin(th0);

                    final double x11 = r1 * Math.cos(th1);
                    final double z11 = r1 * Math.sin(th1);

                    final double x01 = r0 * Math.cos(th1);
                    final double z01 = r0 * Math.sin(th1);

                    mesh.triangleVertex(x00, y0, z00, uu0, v0);
                    mesh.triangleVertex(x10, y1, z10, uu0, v1);
                    mesh.triangleVertex(x11, y1, z11, uu1, v1);

                    mesh.triangleVertex(x00, y0, z00, uu0, v0);
                    mesh.triangleVertex(x11, y1, z11, uu1, v1);
                    mesh.triangleVertex(x01, y0, z01, uu1, v0);
                }
            }
            return mesh.build();
        }
    }

    private static final Matrix4f shellMatrix = new Matrix4f();

    public static void renderOuterSpaceShell(Matrix4fc base, double radius) {
        if (!shadersReady()) return;

        FMLClientHandler.instance()
            .getClient()
            .getTextureManager()
            .bindTexture(SPACE_LAYER_TEXTURE);

        final float scale = (float) radius;
        shellMatrix.set(base)
            .scale(-scale, scale, scale);

        final ShaderHandle shader = texturedShader();
        shader.use();
        GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), 1f, 1f, 1f, 1f);
        shader.uploadModel(shellMatrix);
        final long cullWas = beginSphereCull(true);
        eohSphere.render();
        endSphereCull(cullWas);
        ShaderProgram.clear();
    }
}
