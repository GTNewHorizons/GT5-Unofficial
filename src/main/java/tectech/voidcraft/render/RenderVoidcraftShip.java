package tectech.voidcraft.render;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

import com.gtnewhorizon.gtnhlib.client.renderer.shader.ShaderProgram;
import com.gtnewhorizon.gtnhlib.client.renderer.vao.IVertexArrayObject;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.render.shader.MeshBuilder;
import gregtech.common.render.shader.RenderState;
import gregtech.common.render.shader.ShaderHandle;
import gregtech.common.render.shader.SharedShaders;
import tectech.rendering.EOH.EOHRenderingUtils;
import tectech.thing.block.TileEntityEyeOfHarmony;
import tectech.voidcraft.loader.VoidcraftLoader;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftEngineType;
import tectech.voidcraft.ship.VoidcraftNbt;
import tectech.voidcraft.uss.USSConstants;
import tectech.voidcraft.uss.USSFleetOrbit;
import tectech.voidcraft.uss.USSPosition;
import tectech.voidcraft.uss.USSShipState;
import tectech.voidcraft.uss.USSWorkKind;

/**
 * {@link RenderVoidcraftShip} renders the in-flight ship fleet as face-culled block VBOs around the Unstable Solar
 * System. The fleet can contain dozens to hundreds of ships. One invisible fleet anchor block has the entry list and
 * per-ship payload, state, and gateway or hover relation. Every entry is drawn by the renderer.
 *
 * <p>
 * Animation is client-side. The server writes entry state on every transition. Local leg progress is advanced by the
 * client with the same {@link USSConstants#legTicks} durations as the server, using ship speed and mining power from
 * payload NBT. Per-tick synchronization is therefore unnecessary.
 *
 * <ul>
 * <li>DOCKED ships hover at the anchor near the star.</li>
 * <li>OUTBOUND ships travel from a gateway to the hover point. The live target position is inside the space shell.</li>
 * <li>MINING ships hover above the target body, keep the arrival heading, and track their rendered position.</li>
 * <li>RETURNING ships travel from the hover point to a gateway.</li>
 * </ul>
 *
 * <p>
 * Dynamic destinations are resolved client-side every frame. Each entry has a mission target, and the fleet tile entity
 * has planet specifications and star size. The hover point is resolved from the live rendered planet position through
 * {@code EOHRenderingUtils.renderUSSOrbits} and {@link USSFleetOrbit#planetAnchorPosition}. OUTBOUND and RETURNING legs
 * are continuously aimed at the current planet position.
 *
 * <p>
 * Each ship has a stable per-ship offset around the target hover point through {@link USSFleetOrbit#offsetFor}. The
 * offset is deterministic, shell-bounded, and computed client-side from the per-launch seed. The item UUID is only a
 * legacy fallback.
 *
 * <p>
 * The ship nose is oriented along the flight direction on OUTBOUND and RETURNING legs. MINING has the arrival heading
 * without rotation to face the body, and DOCKED has an unrotated heading. Heading changes are eased per ship using the
 * per-launch seed, so the RETURNING flip is a deliberate turn without a constant display spin.
 *
 * <p>
 * Effects are a thin additive laser rod for MINE and SIPHON legs and a fading tube trail for OUTBOUND and RETURNING
 * legs. The trail has nine sections. The trail fades by section, scales with ship speed, and uses the engine type
 * color. The mining beam is absent for CONSTRUCT legs.
 */
@SideOnly(Side.CLIENT)
public class RenderVoidcraftShip extends TileEntitySpecialRenderer {

    /**
     * The hologram scale is the fraction of a normal block used for each distant ship cell.
     */
    private static final double CELL_SIZE = 1.0 / 48.0;

    /**
     * The heading ease time constant in ticks is used for an exponential approach to the target heading. A leg flip
     * becomes a deliberate maneuver over about two seconds.
     */
    private static final double HEADING_EASE_TICKS = 8.0;

    /** Scratch model matrix for the single render thread. One instance is used for every per-draw upload. */
    private static final Matrix4f MODEL_MATRIX = new Matrix4f();

    /**
     * Cached per-gateway geometry is keyed by anchor-relative block coordinates. The event-plane disc and opaque tube
     * are baked once in anchor-local coordinates and positioned per frame by the model matrix. The same cached-VAO
     * pattern is used as for ship hulls.
     */
    private static final class GatewayGeometry {

        final IVertexArrayObject plane;
        final IVertexArrayObject tube;

        GatewayGeometry(IVertexArrayObject plane, IVertexArrayObject tube) {
            this.plane = plane;
            this.tube = tube;
        }
    }

    private static final Map<String, GatewayGeometry> GATEWAY_GEOS = new HashMap<String, GatewayGeometry>();

    /**
     * Cached gateway geometry is cleared. The same method is called on resource reload, when VAOs are deleted outright.
     */
    public static void releaseGeometry() {
        for (GatewayGeometry geo : GATEWAY_GEOS.values()) {
            geo.plane.delete();
            geo.tube.delete();
        }
        GATEWAY_GEOS.clear();
    }

    /** Per-ship animation phase has the last seen state, first-seen tick, and eased heading. */
    private static final class LegPhase {

        int lastState = -1;
        // The last seen leg id distinguishes legs of the same state. Each leg has a separate start, and the progress
        // phase is keyed by the leg id rather than the state.
        int lastLegId = -1;
        // The state first-seen tick is worldTime plus partialTicks as a fractional render time. Leg progress is
        // advanced smoothly within each tick.
        double startTick = -1.0;
        double yaw = 0.0;
        double pitch = 0.0;
        boolean headingInit = false;
        double lastFrame = -1.0;
        // The last rendered position is in fleet-anchor coordinates and is the visual start point of the next travel
        // leg. The ship starts a return leg from the live hover above the body just worked. The static
        // launch-time-resolved point is a different position. A planet that has orbited since launch can be on the
        // opposite side of the system. Lerping from the stale point would teleport the ship. See `renderShip()`.
        double lastX = 0.0;
        double lastY = 0.0;
        double lastZ = 0.0;
        boolean hasLastPos = false;
        // A travel leg lerps from a fixed start point to the destination with cumulative progress. The start point is
        // the ship position at the leg first frame. Self-referential interpolation and early arrival are avoided by
        // capturing the start once in renderShip. The start is fixed for the whole leg.
        double legStartX = 0.0;
        double legStartY = 0.0;
        double legStartZ = 0.0;
        boolean hasLegStart = false;
    }

    /** Per-ship animation phases are keyed by ship UUID, stable across fleet pushes and chunk reloads. */
    private final Map<String, LegPhase> phases = new HashMap<String, LegPhase>();

    /**
     * UUIDs present in the fleet last frame. A ship that reappears after completion has a fresh phase.
     */
    private final Set<String> seenUuids = new HashSet<String>();

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        if (!(tileEntity instanceof TileEntityVoidcraftShip)) {
            return;
        }
        // Ghost TE renders are guarded because the client tile-entity render list is rebuilt only on chunk load and
        // unload in 1.7.10. Block removal is a separate event. A stale TE would otherwise render until a chunk event
        // when the anchor block is gone. The invalid or missing anchor is skipped.
        if (tileEntity.isInvalid() || tileEntity.getWorldObj() == null
            || tileEntity.getWorldObj()
                .getBlock(tileEntity.xCoord, tileEntity.yCoord, tileEntity.zCoord)
                != VoidcraftLoader.sBlockVoidcraftShipRender) {
            return;
        }
        TileEntityVoidcraftShip fleet = (TileEntityVoidcraftShip) tileEntity;
        List<NBTTagCompound> ships = fleet.getShips();
        // Revealed spacetime ripples are rendered when the fleet is empty. Ripples are a property of the revealed solar
        // system rather than the fleet. The early return is used only when every collection is empty.
        List<float[]> ripples = fleet.getRevealedRipples();
        // Voidbase construction sites and standing bases are rendered from the same anchor.
        List<NBTTagCompound> sites = fleet.getBaseSites();
        List<NBTTagCompound> bases = fleet.getBases();
        // The system gateways are registered by the MTE for each locked-on gateway machine. The gateways are a
        // permanent part of the system view and are rendered even when the fleet is empty.
        List<int[]> gateways = fleet.getGateways();
        if (ships.isEmpty() && ripples.isEmpty() && sites.isEmpty() && bases.isEmpty() && gateways.isEmpty()) {
            return;
        }
        // Shaders are rebaked by the resource-reload hook before the first render pass. A missing bake after a GL
        // context hiccup is handled by a skipped frame draw instead of a failed render loop.
        if (!VoidcraftShaders.ready() || !SharedShaders.ready()) {
            return;
        }

        long worldTime;
        if (fleet.getUssOrbitTime() > 0L) {
            // The USS virtual orbit clock is synced by the fleet TE. The clock is advanced from the last sync at the
            // normal rate so planet phases are matched to the star render TE. The clock runs faster than world time
            // only during a stellar-acceleration second, and the machine re-syncs every tick of that second.
            worldTime = fleet.getUssOrbitTime() + (tileEntity.getWorldObj()
                .getTotalWorldTime() - fleet.getUssSyncedWorldTime());
        } else {
            worldTime = tileEntity.getWorldObj()
                .getTotalWorldTime();
        }
        if (worldTime < 0) {
            worldTime = 0;
        }

        // The block corner is provided in camera-relative coordinates by 1.7.10. The usual +0.5 center offset is
        // absent. Center offsets are applied by special renderers. This anchor-relative frame is defined about the
        // anchor block center, so the renderer adds 0.5 to x, y, and z once. The centering aligns ships and beams with
        // the star-centered geometry and the visible body center.
        x += 0.5;
        y += 0.5;
        z += 0.5;

        // Stale phases are discarded for ships that left the fleet. Both collections are bounded by the live fleet
        // size.
        if (phases.size() > ships.size() * 2 + 64) {
            phases.clear();
            seenUuids.clear();
        }

        // Revealed ripples are pulsating dark-blue transparent triangles at each point. The triangles are in the same
        // anchor frame as the star and ships and are drawn first behind the ships so the fleet is legible.
        renderRipples(ripples, x, y, z, worldTime);

        // Ripple-scale infrastructure shells are small gray triangle shells with dark purple cores at each revealed
        // ripple with a built Continuum Stabilizer. The shells are in the same anchor frame as the revealed ripples and
        // are drawn behind the ships like the ripples.
        renderRippleInfraShells(fleet.getRippleInfraShells(), x, y, z, worldTime);

        // System specifications and star size are in the fleet TE and are resolved from the TE data. The specifications
        // and star size are fetched before the Voidbase is rendered so a PLANET-anchored site or base is aligned with
        // the live planet orbit.
        List<TileEntityEyeOfHarmony.PlanetSpec> planets = fleet.getSystemPlanets();
        float starSize = fleet.getStarSize();

        // The rendered camera-relative position of every fleet member this frame is keyed by UUID. The bases and ships
        // fill the map as they place. Cargo-transfer beam endpoints are resolved from the map once both endpoints are
        // known.
        Map<String, double[]> transferPositions = new HashMap<String, double[]>();

        // Voidbase construction sites use a gray wireframe with progressive fill, and standing bases use static models.
        // The sites and bases are drawn before the ships so the fleet is on top.
        renderSites(sites, planets, starSize, x, y, z, worldTime, partialTicks);
        renderBases(fleet, bases, planets, starSize, x, y, z, worldTime, partialTicks, transferPositions);

        // Gateway render pass: a star-facing opaque tube 0.1 blocks deep has a flat 25% cyan event plane in the tube
        // bore, at the dome edge in each gateway direction and embedded 0.25 blocks into the shell. This is the visual
        // spawn and arrival point for ship animations, and the actual gateway machine is outside the dome. Gateways are
        // a permanent part of the system. Each locked-on gateway machine has one gateway, independent of the fleet ship
        // list. The gateways are drawn before the ships so gates are visible on the dome even when the fleet is empty.
        for (int[] gw : gateways) {
            renderGateway(new double[] { gw[0], gw[1], gw[2] }, x, y, z);
        }

        if (ships.isEmpty()) {
            return; // only ripples, Voidbase renders, and gateways are present. The render is done.
        }

        // Cargo transfer SEND and TAKE beams are gray rods drawn once every fleet member is placed. Transfer endpoints
        // are ships and bases, and the endpoints are unknown while a single member is being drawn.
        for (int i = 0; i < ships.size(); i++) {
            renderShip(
                fleet,
                ships.get(i),
                i,
                x,
                y,
                z,
                worldTime,
                partialTicks,
                planets,
                starSize,
                tileEntity.getWorldObj(),
                sites,
                transferPositions);
        }
        renderTransferBeams(fleet.getTransfers(), transferPositions, x, y, z, worldTime);
    }

    /**
     * Cargo transfer beams are gray rods from the executing member rendered position to the target rendered position
     * for each in-flight transfer. The beams are queued into the same world-last beam pass as mining and construction
     * lasers. A transfer whose source is absent from this frame render is skipped. A STAR-target transfer is ended at
     * the star center instead of a rendered ship.
     *
     * @param transfers         the in-flight transfer entries with executing and target UUIDs or the star flag from the
     *                          fleet TE
     * @param transferPositions the rendered camera-relative position map keyed by ship UUID for this frame
     * @param x                 the fleet anchor block center x in camera-relative coordinates
     * @param y                 the fleet anchor block center y in camera-relative coordinates
     * @param z                 the fleet anchor block center z in camera-relative coordinates
     * @param worldTime         the world total tick count, which drives the beam pulse
     */
    private static void renderTransferBeams(List<NBTTagCompound> transfers, Map<String, double[]> transferPositions,
        double x, double y, double z, long worldTime) {
        if (transfers == null || transfers.isEmpty() || transferPositions.isEmpty()) {
            return;
        }
        for (NBTTagCompound transfer : transfers) {
            double[] source = transferPositions.get(transfer.getString(TileEntityVoidcraftShip.TAG_TRANSFER_SOURCE));
            if (source == null) {
                continue;
            }
            double[] target;
            if (transfer.getBoolean(TileEntityVoidcraftShip.TAG_TRANSFER_STAR)) {
                target = new double[] { x, y + USSFleetOrbit.STAR_CENTER_Y, z };
            } else {
                target = transferPositions.get(transfer.getString(TileEntityVoidcraftShip.TAG_TRANSFER_TARGET));
            }
            if (target == null) {
                continue; // the ship is absent from this frame render
            }
            queueBeam(
                source,
                target,
                TRANSFER_BEAM_FADE,
                worldTime,
                TRANSFER_BEAM_GRAY,
                TRANSFER_BEAM_GRAY,
                TRANSFER_BEAM_GRAY);
        }
    }

    /**
     * Revealed spacetime ripples are camera-facing billboard equilateral triangles in pulsating dark blue and
     * semi-transparency. The pulse size and alpha are functions of world time, so every client animates the pulse
     * identically without per-tick sync.
     *
     * <p>
     * The ripple shader {@link VoidcraftShaders#ripple()} billboards the triangle in the vertex stage with camera right
     * and up axes read from the model-view matrix. The triangle is player-facing regardless of shell position. Culling
     * is off for billboard winding, blending is standard alpha rather than additive glow, and depth writes are off for
     * a pure overlay. Depth testing remains on so opaque geometry correctly occludes the triangle.
     *
     * @param ripples   the revealed ripple positions, each {@code [x, y, z]} in fleet-anchor blocks, which is non-null
     * @param x         the anchor block center x in camera-relative coordinates
     * @param y         the anchor block center y in camera-relative coordinates
     * @param z         the anchor block center z in camera-relative coordinates
     * @param worldTime the world total tick count, which drives the pulse
     */
    private static void renderRipples(List<float[]> ripples, double x, double y, double z, long worldTime) {
        if (ripples == null || ripples.isEmpty()) {
            return;
        }
        final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final long blend = RenderState.savedBlendFunc();
        final boolean depthMaskOn = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA); // the blend function is GL_SRC_ALPHA and
                                                                          // GL_ONE_MINUS_SRC_ALPHA
        GL11.glDepthMask(false);
        try {
            // Camera-facing basis: the camera RIGHT and UP axes in world space are the first two ROWS of the model-view
            // matrix rotation part. The first two COLUMNS are world axis images and are correct only for an unrotated
            // camera. The FLOAT matrix overload and BufferUtils are used. The double variant is rejected by this LWJGL
            // build. The read is guarded. A GL or environment issue leaves the triangle in a fixed world-up
            // orientation. The render continues.
            double rx = 1.0, ry = 0.0, rz = 0.0, ux = 0.0, uy = 1.0, uz = 0.0;
            try {
                FloatBuffer mv = BufferUtils.createFloatBuffer(16);
                GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, mv);
                mv.rewind();
                double[] m = new double[6];
                m[0] = mv.get(0); // m00 is right.x
                m[1] = mv.get(4); // m01 is right.y
                m[2] = mv.get(8); // m02 is right.z
                m[3] = mv.get(1); // m10 is up.x
                m[4] = mv.get(5); // m11 is up.y
                m[5] = mv.get(9); // m12 is up.z
                rx = m[0];
                ry = m[1];
                rz = m[2];
                ux = m[3];
                uy = m[4];
                uz = m[5];
            } catch (Throwable t) {
                // The fixed frame is kept for a buffer or GL issue. The triangle still renders in world orientation.
            }

            // The pulse is a gentle sinusoid over world time. Size and alpha are pulsed together.
            double pulse = 0.5 + 0.5 * Math.sin(worldTime / 20.0);
            double s = 0.10 + 0.03 * pulse; // triangle circumradius in blocks
            float alpha = (float) (0.40 + 0.10 * pulse); // the alpha value is pulsed with the triangle size

            // One draw is issued per ripple with the shared unit triangle. The ripple shader positions the triangle
            // with center, camera axes, and scale in the camera-relative frame of this pass.
            final ShaderHandle shader = VoidcraftShaders.ripple();
            shader.use();
            GL20.glUniform3f(shader.loc(VoidcraftShaders.RIPPLE_RIGHT), (float) rx, (float) ry, (float) rz);
            GL20.glUniform3f(shader.loc(VoidcraftShaders.RIPPLE_UP), (float) ux, (float) uy, (float) uz);
            shader.uploadModel(MODEL_MATRIX.identity());
            final IVertexArrayObject triangle = VoidcraftGeometry.rippleTriangle();
            for (float[] r : ripples) {
                GL20.glUniform3f(
                    shader.loc(VoidcraftShaders.RIPPLE_CENTER),
                    (float) (x + r[0]),
                    (float) (y + r[1]),
                    (float) (z + r[2]));
                GL20.glUniform1f(shader.loc(VoidcraftShaders.RIPPLE_SCALE), (float) s);
                GL20.glUniform4f(shader.loc(VoidcraftShaders.RIPPLE_COLOR), 0.08F, 0.22F, 0.95F, alpha); // the tint is
                                                                                                         // dark blue
                triangle.render();
            }
            ShaderProgram.clear();
        } finally {
            GL11.glDepthMask(depthMaskOn);
            RenderState.restoreBlendFunc(blend);
            RenderState.restore(GL11.GL_CULL_FACE, cullOn);
        }
    }

    /**
     * Ripple-scale infrastructure shells are for the Continuum Stabilizer built around a revealed spacetime ripple
     * point. Each shell is a small triangle shell with gray panels and dark purple cores, with
     * {@link USSConstants#STABILIZER_SHELL_RADIUS} around the ripple and fill based on count and capacity.
     *
     * <p>
     * The shells use the same frame as {@link #renderRipples}. Each shell is centered on the corresponding ripple point
     * in camera-relative coordinates, using the fleet-anchor block center and the entry offset.
     *
     * @param shells    each {@code [x, y, z, count, capacity]} in fleet-anchor blocks, which is non-null
     * @param x         the anchor block center x in camera-relative coordinates
     * @param y         the anchor block center y in camera-relative coordinates
     * @param z         the anchor block center z in camera-relative coordinates
     * @param worldTime the world total tick count, which drives the shell spin
     */
    private static void renderRippleInfraShells(List<float[]> shells, double x, double y, double z, long worldTime) {
        if (shells == null || shells.isEmpty()) {
            return;
        }
        final Matrix4f model = new Matrix4f();
        for (float[] s : shells) {
            model.identity()
                .translation((float) (x + s[0]), (float) (y + s[1]), (float) (z + s[2]));
            EOHRenderingUtils.renderUSSInfraShell(
                model,
                (float) worldTime,
                USSConstants.STABILIZER_SHELL_RADIUS,
                USSConstants.STABILIZER_TRIANGLE_EDGE,
                (long) s[3],
                (long) s[4],
                EOHRenderingUtils.STABILIZER_SHELL_TINT,
                EOHRenderingUtils.STABILIZER_ACCENT_TINT);
        }
    }

    /**
     * The visual gate center is offset along the dome normal in blocks. NEGATIVE = toward the star center, so the gate
     * is EMBEDDED in the shell (0.25 blocks inside the surface).
     */
    private static final double GATEWAY_INWARD_OFFSET = -0.25;

    /** The gateway tube has an outer radius in blocks. */
    public static final double GATEWAY_OUTER_RADIUS = 0.125;
    /** The gateway tube bore radius is the inner radius of the flat event plane. */
    public static final double GATEWAY_BORE_RADIUS = 0.105;
    /** The gateway tube half depth is measured along the star-facing axis. */
    public static final double GATEWAY_TUBE_HALF_DEPTH = 0.05;
    /** The gateway tube and event plane have radial segments. */
    public static final int GATEWAY_SEGMENTS = 32;
    /** The gateway tube has a solid dark gray color. */
    public static final float GATEWAY_TUBE_GRAY = 6.0F / 255.0F;
    /** The gateway event plane has an opacity value. */
    public static final float GATEWAY_PLANE_ALPHA = 0.25F;

    /**
     * The visual gateway center is the dome-surface point in the gateway direction through
     * {@link USSFleetOrbit#gatewayEdgePoint}, and is offset by {@link #GATEWAY_INWARD_OFFSET} along the dome normal
     * toward the star. The gateway render and ship-animation anchor in {@link #renderShip} use the same center.
     *
     * @param gw the actual gateway position in fleet-anchor blocks
     * @return a fresh gate center array, or the gateway position in the degenerate star-center case
     */
    private static double[] gatewayAnchor(double[] gw) {
        double[] surface = USSFleetOrbit.gatewayEdgePoint(gw);
        double nx = surface[0], ny = surface[1] - USSFleetOrbit.STAR_CENTER_Y, nz = surface[2];
        double nlen = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nlen < 1e-9) {
            // The gateway is at the star center, so the direction is absent and the point is kept as-is.
            return new double[] { surface[0], surface[1], surface[2] };
        }
        return new double[] { surface[0] + (nx / nlen) * GATEWAY_INWARD_OFFSET,
            surface[1] + (ny / nlen) * GATEWAY_INWARD_OFFSET, surface[2] + (nz / nlen) * GATEWAY_INWARD_OFFSET };
    }

    /**
     * A small STARGATE-style gateway is rendered at the space-dome edge in the gateway direction.
     * <ul>
     * <li>An opaque tube has outer and bore walls and both end caps. The tube axis is the dome normal, and the gate
     * face is star-facing with a fixed orientation rather than a camera billboard.</li>
     * <li>A flat cyan event plane is at the tube center with 25% opacity.</li>
     * </ul>
     * The gate is offset by {@link #GATEWAY_INWARD_OFFSET} along the dome normal. The gate is embedded in the shell
     * toward the star.
     *
     * <p>
     * The event plane and tube are baked once per gateway position in anchor-local coordinates into VAOs through
     * {@link #GATEWAY_GEOS} and positioned per frame by the model matrix in camera-relative coordinates. The cyan plane
     * is drawn first with standard alpha and depth writes off, and the opaque tube is drawn second with depth writes
     * on. Culling is off because the tube is double-sided.
     *
     * @param gw the actual gateway position in fleet-anchor blocks, projected onto the dome here
     * @param x  the anchor block center x in camera-relative coordinates
     * @param y  the anchor block center y in camera-relative coordinates
     * @param z  the anchor block center z in camera-relative coordinates
     */
    private static void renderGateway(double[] gw, double x, double y, double z) {
        final String key = gw[0] + "," + gw[1] + "," + gw[2];
        GatewayGeometry geo = GATEWAY_GEOS.get(key);
        if (geo == null) {
            // The cache is bounded because each anchor has few gateways. Entries beyond the cap are stale and are
            // discarded with the rest.
            if (GATEWAY_GEOS.size() > 64) {
                releaseGeometry();
            }
            geo = buildGatewayGeometry(gw);
            GATEWAY_GEOS.put(key, geo);
        }

        final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final long blend = RenderState.savedBlendFunc();
        final boolean depthMaskOn = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final boolean alphaTestOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        // The world pass leaves GL_ALPHA_TEST on at a 0.5 GL_GREATER reference. The 0.25-alpha event plane would be
        // discarded by that test. The plane and flat-color tube are custom blended overlays, so the test is disabled
        // for them.
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        try {
            final ShaderHandle shader = VoidcraftShaders.color();
            shader.use();
            shader.uploadModel(
                MODEL_MATRIX.identity()
                    .translate((float) x, (float) y, (float) z));
            // 1) The cyan event plane is drawn.
            GL20.glUniform4f(shader.loc(VoidcraftShaders.COLOR_COLOR), 0.0F, 1.0F, 1.0F, GATEWAY_PLANE_ALPHA);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            geo.plane.render();
            // 2) The opaque tube is drawn on top of the plane with the world blend state and depth writes on.
            GL20.glUniform4f(
                shader.loc(VoidcraftShaders.COLOR_COLOR),
                GATEWAY_TUBE_GRAY,
                GATEWAY_TUBE_GRAY,
                GATEWAY_TUBE_GRAY,
                1.0F);
            RenderState.restoreBlendFunc(blend);
            GL11.glDepthMask(true);
            geo.tube.render();
            ShaderProgram.clear();
        } finally {
            GL11.glDepthMask(depthMaskOn);
            RenderState.restoreBlendFunc(blend);
            RenderState.restore(GL11.GL_ALPHA_TEST, alphaTestOn);
            RenderState.restore(GL11.GL_CULL_FACE, cullOn);
        }
    }

    /**
     * The event-plane disc and opaque tube are baked in anchor-local coordinates into VAOs. The gate point is used
     * without anchor-block translation.
     */
    private static GatewayGeometry buildGatewayGeometry(double[] gw) {
        double[] center = gatewayAnchor(gw);
        // The gate axis is the dome normal at the gateway point, outward from the star center, and the gate face is
        // star-facing. A gateway at the star center is degenerate, and any axis is valid.
        double[] surface = USSFleetOrbit.gatewayEdgePoint(gw);
        double nx = surface[0], ny = surface[1] - USSFleetOrbit.STAR_CENTER_Y, nz = surface[2];
        double nlen = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nlen < 1e-9) {
            nx = 0.0;
            ny = 1.0;
            nz = 0.0;
        } else {
            nx /= nlen;
            ny /= nlen;
            nz /= nlen;
        }
        // The anchor-local gate center is used here, and the anchor-block translation is applied per frame by the model
        // matrix.
        double cx = center[0], cy = center[1], cz = center[2];

        final double RO = GATEWAY_OUTER_RADIUS;
        final double RI = GATEWAY_BORE_RADIUS;
        final double H = GATEWAY_TUBE_HALF_DEPTH;
        final int SEGS = GATEWAY_SEGMENTS;
        final double TAU = 2.0 * Math.PI;

        // An orthonormal basis in the gate plane is perpendicular to the axis and is built with two cross products from
        // a helper axis that is not parallel to the gate axis.
        double ax = 0.0, ay = 1.0, az = 0.0;
        if (Math.abs(ny) > 0.99) {
            ax = 1.0;
            ay = 0.0;
        }
        // u is the cross product of a and n
        double ux = ay * nz - az * ny, uy = az * nx - ax * nz, uz = ax * ny - ay * nx;
        double ulen = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ulen;
        uy /= ulen;
        uz /= ulen;
        // v is the cross product of n and u
        double vx = ny * uz - nz * uy, vy = nz * ux - nx * uz, vz = nx * uy - ny * ux;

        // 1) The event plane is a flat disc at the tube center. The disc is built as a triangle fan around the center.
        final MeshBuilder planeMesh = MeshBuilder.of(VoidcraftShaders.color(), SEGS * 3);
        for (int i = 0; i < SEGS; i++) {
            planeMesh.triangleVertex(cx, cy, cz, 0, 0);
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RI, 0.0, TAU * i / SEGS, RING);
            planeMesh.triangleVertex(RING[0], RING[1], RING[2], 0, 0);
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RI, 0.0, TAU * (i + 1) / SEGS, RING);
            planeMesh.triangleVertex(RING[0], RING[1], RING[2], 0, 0);
        }
        final IVertexArrayObject plane = planeMesh.build();

        // 2) The tube has quads per ring for the outer and bore walls, plus quads per end cap annulus.
        final MeshBuilder tubeMesh = MeshBuilder.of(VoidcraftShaders.color(), (2 * SEGS + 2 * SEGS) * 6);
        final double[] a = new double[3], b = new double[3], c = new double[3], d = new double[3];
        // a) The outer wall has a ring between the two end faces.
        for (int i = 0; i < SEGS; i++) {
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RO, -H, TAU * i / SEGS, a);
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RO, +H, TAU * i / SEGS, b);
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RO, +H, TAU * (i + 1) / SEGS, c);
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RO, -H, TAU * (i + 1) / SEGS, d);
            tubeMesh.vertex(a[0], a[1], a[2], 0, 0);
            tubeMesh.vertex(b[0], b[1], b[2], 0, 0);
            tubeMesh.vertex(c[0], c[1], c[2], 0, 0);
            tubeMesh.vertex(d[0], d[1], d[2], 0, 0);
        }
        // b) The bore wall is the inner surface of the tube.
        for (int i = 0; i < SEGS; i++) {
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RI, -H, TAU * i / SEGS, a);
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RI, +H, TAU * i / SEGS, b);
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RI, +H, TAU * (i + 1) / SEGS, c);
            ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RI, -H, TAU * (i + 1) / SEGS, d);
            tubeMesh.vertex(a[0], a[1], a[2], 0, 0);
            tubeMesh.vertex(b[0], b[1], b[2], 0, 0);
            tubeMesh.vertex(c[0], c[1], c[2], 0, 0);
            tubeMesh.vertex(d[0], d[1], d[2], 0, 0);
        }
        // c) The end caps are annuli at each end face. A ring lies between the bore and outer circles.
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < SEGS; i++) {
                ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RI, side * H, TAU * i / SEGS, a);
                ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RI, side * H, TAU * (i + 1) / SEGS, b);
                ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RO, side * H, TAU * (i + 1) / SEGS, c);
                ringPoint(cx, cy, cz, ux, uy, uz, vx, vy, vz, nx, ny, nz, RO, side * H, TAU * i / SEGS, d);
                tubeMesh.vertex(a[0], a[1], a[2], 0, 0);
                tubeMesh.vertex(b[0], b[1], b[2], 0, 0);
                tubeMesh.vertex(c[0], c[1], c[2], 0, 0);
                tubeMesh.vertex(d[0], d[1], d[2], 0, 0);
            }
        }
        return new GatewayGeometry(plane, tubeMesh.build());
    }

    /** The gateway ring point is center plus radial and axis offsets. */
    private static final double[] RING = new double[3];

    private static void ringPoint(double cx, double cy, double cz, double ux, double uy, double uz, double vx,
        double vy, double vz, double nx, double ny, double nz, double radius, double axisOffset, double angle,
        double[] out) {
        double ca = Math.cos(angle), sa = Math.sin(angle);
        out[0] = cx + (ux * ca + vx * sa) * radius + nx * axisOffset;
        out[1] = cy + (uy * ca + vy * sa) * radius + ny * axisOffset;
        out[2] = cz + (uz * ca + vz * sa) * radius + nz * axisOffset;
    }

    private void renderShip(TileEntityVoidcraftShip fleet, NBTTagCompound entry, int index, double x, double y,
        double z, long worldTime, float partialTicks, List<TileEntityEyeOfHarmony.PlanetSpec> planets, float starSize,
        World world, List<NBTTagCompound> sites, Map<String, double[]> transferPositions) {
        NBTTagCompound payload = entry.getCompoundTag(TileEntityVoidcraftShip.TAG_ENTRY_PAYLOAD);
        if (payload == null) {
            return;
        }
        // The actual travel distance is synced by the server in the entry tag. A missing tag returns 0.0 as the safe
        // fallback for legacy entries. The client uses the fallback for the leg duration.
        double travelDistance = entry.getDouble(TileEntityVoidcraftShip.TAG_ENTRY_TDIST);
        // The current leg work kind is the work command that started the leg. Leg duration depends on the kind, so the
        // client duration is derived from the same rules as the server duration for a ship with several work
        // capabilities.
        int workKind = entry.getInteger(TileEntityVoidcraftShip.TAG_ENTRY_WORK_KIND);
        // The ship speed in this system is synced in the entry. An older entry uses the payload stat speed.
        double shipSpeed = entry.hasKey(TileEntityVoidcraftShip.TAG_ENTRY_SPEED)
            ? entry.getDouble(TileEntityVoidcraftShip.TAG_ENTRY_SPEED)
            : VoidcraftNbt.readDouble(payload, VoidcraftNbt.TAG_SPEED);
        VoidcraftBlueprint blueprint = fleet.getShipBlueprint(entry);
        if (blueprint == null) {
            return;
        }
        ShipModel model = VoidcraftShipModelCache.get(blueprint);
        if (model == null || model.maxAxis() == 0) {
            return;
        }

        USSShipState state = USSShipState.byId(entry.getInteger(TileEntityVoidcraftShip.TAG_ENTRY_STATE));
        if (state == null) {
            state = USSShipState.DOCKED;
        }
        int[] gwArr = entry.getIntArray(TileEntityVoidcraftShip.TAG_ENTRY_GW_REL);
        if (gwArr == null || gwArr.length != 3) {
            return;
        }
        // The mission target is a planet index into the system, or the star for a missing tag or legacy entry. The
        // destination is derived from system specs and star size.
        int target = entry.hasKey(TileEntityVoidcraftShip.TAG_ENTRY_TARGET)
            ? entry.getInteger(TileEntityVoidcraftShip.TAG_ENTRY_TARGET)
            : -1;

        // The USS-assigned per-launch seed is the primary identity. Duplicated ship items share the item UUID. The
        // animation phase and spread are keyed by the seed. Seed 0 or a corrupt entry falls back to the UUID.
        int seed = entry.getInteger(TileEntityVoidcraftShip.TAG_ENTRY_SEED);
        String key;
        double[] spread;
        if (seed != 0) {
            key = "s" + seed;
            spread = USSFleetOrbit.offsetFor(seed);
        } else {
            String uuid = payload.getString(VoidcraftNbt.TAG_UUID);
            key = uuid.isEmpty() ? "i" + index : uuid; // corrupt entries are guarded because ships are always launched
                                                       // with a UUID
            spread = USSFleetOrbit.offsetFor(uuid);
        }
        // The dynamic destination is the body the ship works in fleet-anchor coordinates. The planet live rendered
        // position uses the same orbit math as the star renderer, or the star center for a Starlifter or legacy entry.
        // The destination is re-evaluated every frame so OUTBOUND and RETURNING legs are aimed at the current planet
        // position.
        float renderTime = (float) worldTime + partialTicks;
        // Ship leg progress uses the same fractional render time as the planets, worldTime plus partialTicks, so flight
        // glides between per-tick positions. A double is used so the sub-tick fraction is preserved for large world
        // times.
        double shipRenderTime = (double) worldTime + partialTicks;
        // The hover body is marked by the server as fixed, such as a ripple point or ship rendezvous, or live, such as
        // an orbiting planet. The target is decided by the ship program MOVE target.
        boolean staticBody = entry.getBoolean(TileEntityVoidcraftShip.TAG_ENTRY_STATIC);
        double[] body;
        double hoverAbove;
        if (staticBody && entry.hasKey(TileEntityVoidcraftShip.TAG_ENTRY_DEST)) {
            NBTTagCompound dest = entry.getCompoundTag(TileEntityVoidcraftShip.TAG_ENTRY_DEST);
            // USSPosition.writeToNBT stores the position with keys vc_pos_x, vc_pos_y, and vc_pos_z.
            // USSPosition.readFromNBT reads the same keys. A missing key returns 0.0, so the position falls back to the
            // origin.
            USSPosition destPos = USSPosition.readFromNBT(dest);
            body = new double[] { destPos.x(), destPos.y(), destPos.z() };
            hoverAbove = 0.0; // the hover point is the fixed point for a scan target or rendezvous, with zero surface
                              // offset
        } else {
            // The dynamic destination is the live rendered planet position in fleet-anchor coordinates, or the star
            // center for a star target or legacy entry. The destination is re-evaluated every frame so the ship is
            // aligned with the orbiting planet.
            body = targetBody(target, planets, starSize, renderTime);
            boolean isPlanet = target >= 0 && planets != null && target < planets.size();
            // Hover height is measured above the planet surface. The rendered planet is a unit cube of size spec.scale,
            // so a flat 0.5 above the center is inside the planet and the miner beam is depth-occluded.
            hoverAbove = isPlanet ? USSConstants.HOVER_ABOVE_PLANET + 0.5 * planets.get(target).scale
                : USSConstants.HOVER_ABOVE_STAR;
        }

        // The ship current position in fleet-anchor coordinates is the server truth. The position is the launch origin
        // at launch, then the last leg endpoint. The position is the leg start for a travel leg, and the client lerps
        // from the position. In the hover state, the ship is rendered at the position.
        double[] entryPos = null;
        if (entry.hasKey(TileEntityVoidcraftShip.TAG_ENTRY_POS)) {
            USSPosition p = USSPosition.readFromNBT(entry.getCompoundTag(TileEntityVoidcraftShip.TAG_ENTRY_POS));
            entryPos = new double[] { p.x(), p.y(), p.z() };
        }
        // The client leg-progress phase has a new start for a new leg identity. Legs of the same state each animate
        // from a separate start.
        int legId = entry.hasKey(TileEntityVoidcraftShip.TAG_ENTRY_LEG_ID)
            ? entry.getInteger(TileEntityVoidcraftShip.TAG_ENTRY_LEG_ID)
            : -1;

        // Each ship has a stable spot around the shared hover point through swarm spread. The spread is inside the
        // space shell through USSFleetOrbit, and a large fleet is a swarm instead of a stack.
        double[] gw = { gwArr[0], gwArr[1], gwArr[2] };
        // The visual gateway is the gate center in the gateway direction. The dark gray ring and cyan event plane are
        // rendered at the gate center, and ships spawn and return at the gate center. The gate is inside the shell
        // toward the star. The server gateway position is the truth, and the gate center is the render position.
        double[] gwRender = gatewayAnchor(gw);
        double[] hover = { body[0] + spread[0], body[1] + hoverAbove + spread[1], body[2] + spread[2] };
        // A ship with a planet work target has a satellite orbit around the live planet position. The orbit uses the
        // same law as the server work point.
        TileEntityEyeOfHarmony.PlanetSpec orbitSpec = (!staticBody && target >= 0
            && planets != null
            && target < planets.size()) ? planets.get(target) : null;
        long orbitSeed = (seed != 0) ? seed : key.hashCode();
        if (orbitSpec != null) {
            hover = satellite(body, orbitSpec, orbitSeed, shipRenderTime);
        }
        // A fresh ship remains at the launch origin. The server writes the same point to TAG_ENTRY_POS and
        // TAG_ENTRY_GW_REL, so the ship spawn and departure use the dome-edge gateway render inside the shell. The
        // actual dome-external gateway block is a separate position. A finished ship with a last body elsewhere is
        // unaffected.
        boolean atGateway = (entryPos == null)
            || (entryPos[0] - gw[0]) * (entryPos[0] - gw[0]) + (entryPos[1] - gw[1]) * (entryPos[1] - gw[1])
                + (entryPos[2] - gw[2]) * (entryPos[2] - gw[2]) < 1e-12;
        // The leg start point is the ship current position for a travel leg, or the gateway for a legacy entry without
        // a position.
        double[] legFrom = (entryPos != null && !atGateway) ? entryPos : gwRender;

        LegPhase phase = phases.get(key);
        if (phase == null || !seenUuids.contains(key)) {
            // The new phase has an unset start tick, so leg progress starts from the current render time. This phase is
            // used on the first frame, chunk reload, and a relaunched ship after mission completion.
            phase = new LegPhase();
            phases.put(key, phase);
        }

        // The last seen rendered position for this key is the travel leg departure point, or the live hover above the
        // orbiting body for a work leg. The static launch-resolved entry position is not used. The planet is orbiting,
        // so the resolved point can be on the opposite side of the system when the return leg begins. Lerping from that
        // point would teleport the ship. A fresh ship without a last-seen position has the gateway as the departure
        // point.
        if (phase.hasLastPos) {
            legFrom = new double[] { phase.lastX, phase.lastY, phase.lastZ };
        }

        // The travel leg start is captured once on the leg first frame and is fixed for the whole leg. The new leg
        // condition is the same as legProgress fresh and is evaluated before legProgress runs, so the phase state is
        // the same for both evaluations. Self-referential interpolation is avoided, and the leg lerps from a fixed
        // start to the destination with cumulative progress at the server leg rate. A return leg still departs from the
        // last seen live hover.
        boolean travelLeg = (state == USSShipState.OUTBOUND || state == USSShipState.RETURNING);
        if (travelLeg && (phase.lastState != state.getId() || phase.lastLegId != legId || phase.startTick < 0)) {
            phase.legStartX = legFrom[0];
            phase.legStartY = legFrom[1];
            phase.legStartZ = legFrom[2];
            phase.hasLegStart = true;
        }
        double[] travelFrom = (travelLeg && phase.hasLegStart)
            ? new double[] { phase.legStartX, phase.legStartY, phase.legStartZ }
            : legFrom;

        // Ships have a fixed hover altitude and a steady vertical position. Travel legs lerp from the leg start to the
        // end point. The per-leg phase is advanced by legProgress once per frame, and the value is shared between the
        // lerp and trail length ramp.
        double travelProgress = travelLeg
            ? legProgress(phase, payload, shipSpeed, travelDistance, shipRenderTime, state, legId, workKind)
            : 0.0;
        double[] pos;
        switch (state) {
            case OUTBOUND:
                pos = lerp(travelFrom, hover, travelProgress);
                break;
            case RETURNING:
                // The return leg endpoint is the dome-edge gateway render. The actual dome-external gateway block is a
                // separate position.
                pos = lerp(travelFrom, gwRender, travelProgress);
                break;
            case MINING:
                // The body is worked with the hover point just above the body, a fixed altitude, and the arrival
                // heading forward. The ship does not rotate to face the body.
                pos = new double[] { hover[0], hover[1], hover[2] };
                break;
            case HOVERING:
                // The program ended through STOP or is absent. The ship position is the current position plus swarm
                // spread. A fresh ship position is the dome-edge gateway render inside the shell. A finished ship
                // position is the last body. A ship in the hover state at a planet has the live satellite orbit rather
                // than the frozen arrival point.
                if (orbitSpec != null && entryPos != null && !atGateway) {
                    pos = new double[] { hover[0], hover[1], hover[2] };
                } else {
                    pos = (entryPos != null && !atGateway)
                        ? new double[] { entryPos[0] + spread[0], entryPos[1] + spread[1], entryPos[2] + spread[2] }
                        : new double[] { gwRender[0] + spread[0], gwRender[1] + spread[1], gwRender[2] + spread[2] };
                }
                break;
            case DOCKED:
            default:
                // Hover just above the anchor for completeness. The vertical bob is gone and hover height is fixed.
                pos = new double[] { 0.0, 0.9, 0.0 };
                break;
        }

        // This frame rendered position is remembered for the next travel leg departure. MINING to RETURNING and
        // HOVERING to OUTBOUND transitions are seamless instead of a teleport to a stale resolved point. legProgress
        // returns 0 for the first frame of a leg, so the ship starts at the last seen position.
        phase.lastX = pos[0];
        phase.lastY = pos[1];
        phase.lastZ = pos[2];
        phase.hasLastPos = true;

        // Ship-to-ship transfer beams: the rendered position is registered under the ship UUID (the server transfer
        // identity) so both endpoints of a transfer resolve once the whole fleet has been placed.
        String transferUuid = entry.getString(TileEntityVoidcraftShip.TAG_ENTRY_FLIGHT_ID);
        if (!transferUuid.isEmpty()) {
            transferPositions.put(transferUuid, new double[] { x + pos[0], y + pos[1], z + pos[2] });
        }

        double yaw = 0.0;
        double pitch = 0.0;
        // The heading is the leg direction from legFrom to the leg end. OUTBOUND and RETURNING have the leg direction,
        // MINING has the arrival heading, and HOVERING has the current attitude.
        double[] legTo = (state == USSShipState.RETURNING) ? gwRender : hover;
        double[] heading;
        boolean orbiting = orbitSpec != null
            && (state == USSShipState.MINING || (state == USSShipState.HOVERING && entryPos != null && !atGateway));
        if (orbiting) {
            // Nose along the orbit (the direction of motion a moment ahead), eased in from the arrival heading.
            double[] ahead = satellite(body, orbitSpec, orbitSeed, shipRenderTime + ORBIT_HEADING_LEAD_TICKS);
            heading = headingFor(pos, ahead, USSShipState.OUTBOUND);
        } else {
            heading = headingFor(legFrom, legTo, state);
        }
        if (heading != null) {
            double targetYaw = heading[0];
            double targetPitch = heading[1];
            double frame = worldTime + partialTicks;
            double dt = phase.lastFrame < 0.0 ? 0.0 : frame - phase.lastFrame;
            if (dt < 0.0) {
                dt = 0.0;
            } else if (dt > 20.0) {
                dt = 20.0; // lag-spike steps are clamped because a nose whip is possible after a pause
            }
            if (!phase.headingInit) {
                phase.yaw = targetYaw;
                phase.pitch = targetPitch;
                phase.headingInit = true;
            } else if (dt > 0.0) {
                double k = 1.0 - Math.exp(-dt / HEADING_EASE_TICKS);
                double dyaw = targetYaw - phase.yaw;
                // the angular delta is wrapped into the range minus 180 to 180
                dyaw = (dyaw % 360.0 + 540.0) % 360.0 - 180.0;
                phase.yaw += dyaw * k;
                phase.pitch += (targetPitch - phase.pitch) * k;
            }
            phase.lastFrame = frame;
            yaw = phase.yaw;
            pitch = phase.pitch;
        } else if (phase.headingInit) {
            // The target heading is absent for HOVERING or DOCKED, or for degenerate geometry where the hover point did
            // not move and legFrom and legTo coincide. The current attitude is unchanged because drawing identity is a
            // snap to a default facing for that frame.
            yaw = phase.yaw;
            pitch = phase.pitch;
        }

        // The model matrix is used to translate to the ship position, scale to hologram cell size, orient, and center.
        // Cell cubes span 0..n on each axis, with cells indexed 0..n-1 and each occupying [i, i+1]. The volume center
        // n/2 is aligned with the ship position. The cell-center centroid (n-1)/2 is a different point. The hull is
        // offset half a cell along every model axis when the centroid is centered, and is off the line of travel for a
        // non-diagonal heading. headingFor returns yaw and pitch in degrees, while JOML rotate takes radians. Yaw is
        // applied to the model first, then pitch, so the model rotation is R_pitch * R_yaw. JOML post-multiplies each
        // rotate call, so pitch is issued first and yaw second.
        final Matrix4f matrix = MODEL_MATRIX.identity()
            .translate((float) (x + pos[0]), (float) (y + pos[1]), (float) (z + pos[2]))
            .scale((float) CELL_SIZE)
            .rotate((float) Math.toRadians(pitch), 1.0F, 0.0F, 0.0F)
            .rotate((float) Math.toRadians(yaw), 0.0F, 1.0F, 0.0F)
            .translate(-(model.width / 2.0F), -(model.height / 2.0F), -(model.depth / 2.0F));

        // Culling is off for the ship because the hull is a hollow shell of blocks plus thin cover quads, and every
        // face winding cannot be assumed from outside. Back sides are depth-occluded by the cube volume, so disabling
        // culling guarantees the wanted faces, covers included, actually draw. Blending is off because the hull is
        // opaque. An earlier tile-entity renderer in the same pass could leave an additive blend function active. An
        // alpha-1.0 fragment would then look slightly transparent, and the star layer would be visible through the
        // fragment. Blend off is immune to the function and matches the legacy unblended hull look.
        final boolean cullEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean blendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        // Depth state is asserted rather than inherited: test on, LEQUAL, writes on. The ship far faces are required to
        // occlude the near ones within this single VAO draw, and this pass is behind every other tile-entity renderer.
        // The same ambient-state hazard is defended against by the cull and blend assertions, and the beam pass below
        // uses the same depth discipline.
        final boolean depthTestEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        final boolean depthMaskEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(true);
        try {
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            final ShaderHandle shader = SharedShaders.textured();
            shader.use();
            GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), 1.0F, 1.0F, 1.0F, 1.0F);
            shader.uploadModel(matrix);
            model.vao.render();
            ShaderProgram.clear();
        } finally {
            GL11.glDepthMask(depthMaskEnabled);
            GL11.glDepthFunc(depthFunc);
            RenderState.restore(GL11.GL_DEPTH_TEST, depthTestEnabled);
            RenderState.restore(GL11.GL_BLEND, blendEnabled);
            RenderState.restore(GL11.GL_CULL_FACE, cullEnabled);
        }

        // The mining laser is a thin glowing rod from the middle of the ship to the middle of the worked body on MINE
        // and SIPHON legs during MINING. The rod fades in over the leg start and out over the leg end through
        // VoidcraftShipFx.beamFade, so OUTBOUND to MINING to RETURNING is a beam engaging and releasing sequence. A
        // CONSTRUCT leg has a site build and an orange beam. A SCAN leg has a scan and a cube.
        if (state == USSShipState.MINING && (workKind == USSWorkKind.MINE || workKind == USSWorkKind.SIPHON)) {
            double fade = VoidcraftShipFx.beamFade(
                legProgress(
                    phase,
                    payload,
                    shipSpeed,
                    travelDistance,
                    shipRenderTime,
                    USSShipState.MINING,
                    legId,
                    workKind));
            if (fade > 0.0) {
                queueBeam(
                    new double[] { x + pos[0], y + pos[1], z + pos[2] },
                    new double[] { x + body[0], y + body[1], z + body[2] },
                    fade,
                    worldTime,
                    0.15,
                    0.75,
                    1.0); // the tint is mining cyan
            }
        }

        // The construction laser is used while a CONSTRUCT leg is active at one of the sites and the site Constructor
        // seed is the same as this ship per-launch seed. A thin orange rod is drawn from the ship to the site wireframe
        // center, using the same rod as the mining beam in the construction color and fading in over the leg start and
        // out over the leg end. The server leg pacing and total are synced, and that duration is animated locally by
        // the client. The leg id re-syncs the fleet on start and end.
        if (seed != 0 && sites != null && !sites.isEmpty()) {
            // Stale phases are discarded for Constructors that left the fleet.
            if (SITE_CONSTRUCT_PHASES.size() > sites.size() * 2 + 64) {
                SITE_CONSTRUCT_PHASES.clear();
            }
            for (int i = 0; i < sites.size(); i++) {
                NBTTagCompound siteEntry = sites.get(i);
                if (siteEntry.getInteger(TileEntityVoidcraftShip.TAG_SITE_CONSTRUCT_SEED) != seed) {
                    continue; // this site leg is assigned to another Constructor
                }
                int constructLeg = siteEntry.getInteger(TileEntityVoidcraftShip.TAG_SITE_CONSTRUCT_LEG);
                long constructTotal = siteEntry.getLong(TileEntityVoidcraftShip.TAG_SITE_CONSTRUCT_TOTAL);
                if (constructLeg <= 0 || constructTotal <= 0L) {
                    continue; // the leg is inactive because the leg finished or the site is complete and a base is in
                              // place
                }
                BasePhase constructPhase = SITE_CONSTRUCT_PHASES.get(seed);
                if (constructPhase == null) {
                    constructPhase = new BasePhase();
                    SITE_CONSTRUCT_PHASES.put(seed, constructPhase);
                }
                if (constructPhase.lastLegId != constructLeg || constructPhase.startTick < 0.0) {
                    constructPhase.lastLegId = constructLeg;
                    constructPhase.startTick = shipRenderTime;
                }
                double progress = Math.min(1.0, (shipRenderTime - constructPhase.startTick) / (double) constructTotal);
                double fade = VoidcraftShipFx.beamFade(progress);
                if (fade > 0.0) {
                    double[] sitePos = anchorHoverPoint(siteEntry, planets, starSize, shipRenderTime);
                    queueBeam(
                        new double[] { x + pos[0], y + pos[1], z + pos[2] },
                        new double[] { x + sitePos[0], y + sitePos[1], z + sitePos[2] },
                        fade,
                        worldTime,
                        1.0,
                        0.6,
                        0.15); // the tint is construction orange
                }
                break;
            }
        }

        // A transparent cube surrounds the Explorer during a work leg. For an Explorer the MINING state is the scan.
        // The beam and scan cube are WORKING-state effects. The client uses the actual travel time through legProgress,
        // so each leg has the real duration and the working-state effects are rendered for the full length. The cube is
        // keyed on the leg work kind SCAN rather than the ship, so the cube is also rendered for the rare
        // all-points-scanned fallback target -1. The cube is de-rotated through renderScanCube.
        if (state == USSShipState.MINING && workKind == USSWorkKind.SCAN) {
            // The scan cube size is 0.25 times the wrap radius used by earlier passes.
            double half = (Math.max(0.75, 0.5 * model.maxAxis() * CELL_SIZE + 0.25)) * 0.25;
            // shipRenderTime is the fractional worldTime plus partialTicks, and the size pulse and spin are driven by
            // shipRenderTime.
            renderScanCube(new double[] { x + pos[0], y + pos[1], z + pos[2] }, shipRenderTime, half, seed);
        }

        // The thruster trail is used on legs where the ship actually moves, OUTBOUND and RETURNING. HOVERING on the
        // body uses a different effect. A fading tube trail is behind the ship and opposite the leg direction of
        // travel. The trail is queued for the world-last pass with the beams because the space shell is rendered later
        // in the same pass. Trail overpaint is possible.
        if (travelLeg) {
            VoidcraftEngineType engine = VoidcraftEngineType
                .byId(VoidcraftNbt.readInt(payload, VoidcraftNbt.TAG_ENGINE));
            if (engine != VoidcraftEngineType.NONE) {
                double[] trailLegTo = (state == USSShipState.OUTBOUND) ? hover : gwRender;
                double tdx = trailLegTo[0] - travelFrom[0];
                double tdy = trailLegTo[1] - travelFrom[1];
                double tdz = trailLegTo[2] - travelFrom[2];
                double chord = Math.sqrt(tdx * tdx + tdy * tdy + tdz * tdz);
                if (chord > 1e-9) {
                    // The rendered speed in blocks per tick is the leg distance over the same leg duration as the
                    // server, and the trail length is scaled by the speed.
                    double speed = shipSpeed;
                    long leg = USSConstants.legTicks(
                        state,
                        travelDistance,
                        speed,
                        workKind,
                        VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_MINING),
                        VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_SCAN),
                        VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_STARLIFTER));
                    double blocksPerTick = leg > 0 ? travelDistance / (double) leg : 0.0;
                    final double dirNX = tdx / chord;
                    final double dirNY = tdy / chord;
                    final double dirNZ = tdz / chord;
                    // The trail head is the model back-face center. The model is volume-centered on the ship position
                    // in the model matrix, so the hull rear face is depth/2 cells behind the ship at the hologram scale
                    // along the model nose axis. The eased orientation is behind the leg chord while the ship turns, so
                    // the chord direction is not generally the back face direction.
                    double trailBack = model.depth / 2.0 * CELL_SIZE;
                    double yawRad = Math.toRadians(yaw);
                    double pitchRad = Math.toRadians(pitch);
                    double noseX = Math.sin(yawRad);
                    double noseY = -Math.sin(pitchRad) * Math.cos(yawRad);
                    double noseZ = Math.cos(pitchRad) * Math.cos(yawRad);
                    // The trail length is increased over the first part of the leg and decreased over the last part.
                    // The change is driven by leg progress.
                    double trailLen = VoidcraftShipFx.trailLength(blocksPerTick)
                        * VoidcraftShipFx.trailLengthScale(travelProgress);
                    if (trailLen > 0.0) {
                        queueTrail(
                            new double[] { x + pos[0] - noseX * trailBack, y + pos[1] - noseY * trailBack,
                                z + pos[2] - noseZ * trailBack },
                            dirNX,
                            dirNY,
                            dirNZ,
                            trailLen,
                            trailColor(engine));
                    }
                }
            }
        }

        seenUuids.add(key);
    }

    /**
     * Beam endpoints are captured by the laser queue during the tile-entity pass and are drawn once per frame in the
     * {@code RenderWorldLastEvent} pass through {@link BeamWorldLastRenderer}. In the world-last pass, all opaque
     * geometry, including the world, planets, ships, bases, and EoH space shell, has depth data. A beam drawn there
     * composites over the starfield in any tile-entity draw order. A beam drawn earlier in the frame is overpainted by
     * a shell rendered later in the frame. The beam is rendered with depth writes disabled, so the shell depth test is
     * unaffected by beam depth. Each entry has start xyz, end xyz, fade, worldTime, r, g, b.
     */
    private static final List<double[]> BEAM_QUEUE = new ArrayList<double[]>();

    /**
     * The steady glow of the ship-to-ship cargo transfer beam is moderate gray, calmer than the mining cyan and
     * construction orange beams.
     */
    public static final double TRANSFER_BEAM_FADE = 0.5;
    /** The transfer beam has neutral gray color with no color cast. */
    public static final double TRANSFER_BEAM_GRAY = 0.6;

    private static void queueBeam(double[] start, double[] end, double fade, long worldTime, double red, double green,
        double blue) {
        BEAM_QUEUE.add(
            new double[] { start[0], start[1], start[2], end[0], end[1], end[2], fade, (double) worldTime, red, green,
                blue });
    }

    /**
     * The thruster-trail queue is filled by {@link #renderShip} during OUTBOUND or RETURNING legs and is drawn once per
     * frame in the {@code RenderWorldLastEvent} pass through {@link BeamWorldLastRenderer}. The same pass as the beams
     * is used because the full depth buffer is written by then, so the hull and bodies are required to occlude the
     * trail and the trail is visible after later draws. Each entry has head xyz, the model back-face center with the
     * model volume-centered on the ship position, the unit direction of travel, the total length in blocks, and the
     * engine trail color r/g/b.
     */
    private static final List<double[]> TRAIL_QUEUE = new ArrayList<double[]>();

    /** The trail tube has a radius in blocks. */
    public static final double TRAIL_TUBE_RADIUS = 0.003;

    /**
     * Each trail section length is multiplied by this factor. The sections overlap so the boundary ring between two
     * separately-drawn sections is protected from rasterization cracks.
     */
    public static final double TRAIL_SECTION_OVERLAP = 1.01;

    private static void queueTrail(double[] head, double dirX, double dirY, double dirZ, double length, float[] color) {
        TRAIL_QUEUE
            .add(new double[] { head[0], head[1], head[2], dirX, dirY, dirZ, length, color[0], color[1], color[2] });
    }

    /**
     * The trail color is assigned per engine type: standard nozzle yellow, xenon ion thruster light blue, fusion torch
     * white, and antimatter engine purple.
     */
    private static float[] trailColor(VoidcraftEngineType engine) {
        switch (engine) {
            case ION:
                return new float[] { 0.45F, 0.75F, 1.0F };
            case FUSION:
                return new float[] { 1.0F, 1.0F, 1.0F };
            case ANTIMATTER:
                return new float[] { 0.65F, 0.30F, 0.95F };
            case STANDARD:
            default:
                return new float[] { 1.0F, 0.85F, 0.10F };
        }
    }

    /**
     * Queued lasers are drawn in the {@code RenderWorldLastEvent} pass once per frame. The world modelview is still
     * active for the event, and the captured endpoints are in the same camera-relative frame as the tile-entity pass,
     * so the identity model matrix is used by the rod shader.
     *
     * <p>
     * Each beam uses the shared rod VAO {@link VoidcraftGeometry#beamRod()} and is positioned entirely by the beam
     * shader with endpoints, cross-section axes, and half-width. The beam is bright cyan with additive blending and a
     * gentle pulse, giving the classic laser reading. Culling is off because the rod winding is unsupported by the
     * world cull face, and depth writes are off. The beams are drawn in the world-last pass after every opaque geometry
     * has written depth, so the depth test alone is sufficient for the correct picture. The planet surface and hull are
     * required to occlude the part of the rod behind them, and the rod is visible after later opaque draws.
     */
    @SideOnly(Side.CLIENT)
    public static class BeamWorldLastRenderer {

        @SubscribeEvent
        public void onRenderWorldLast(RenderWorldLastEvent event) {
            if (BEAM_QUEUE.isEmpty() && TRAIL_QUEUE.isEmpty()) {
                return;
            }
            if (!VoidcraftShaders.ready()) {
                BEAM_QUEUE.clear();
                TRAIL_QUEUE.clear();
                return;
            }
            final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
            final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
            final boolean depthMaskOn = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
            final boolean alphaTestOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
            final long blend = RenderState.savedBlendFunc();
            try {
                GL11.glEnable(GL11.GL_DEPTH_TEST);
                GL11.glDepthFunc(GL11.GL_LEQUAL);
                GL11.glDisable(GL11.GL_CULL_FACE);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE); // additive blending is used so the beam glows without
                                                                  // washing out
                GL11.glDepthMask(false);

                final ShaderHandle shader = VoidcraftShaders.beam();
                shader.use();
                shader.uploadModel(MODEL_MATRIX.identity());
                GL20.glUniform1f(shader.loc(VoidcraftShaders.BEAM_HALF_WIDTH), (float) VoidcraftShipFx.BEAM_HALF_WIDTH);
                final IVertexArrayObject rod = VoidcraftGeometry.beamRod();
                for (int i = 0; i < BEAM_QUEUE.size(); i++) {
                    final double[] b = BEAM_QUEUE.get(i);
                    final double[] basis = VoidcraftShipFx
                        .beamBasis(new double[] { b[0], b[1], b[2] }, new double[] { b[3], b[4], b[5] });
                    if (basis == null) {
                        continue; // the endpoints coincide, and the beam draw is skipped
                    }
                    GL20.glUniform3f(shader.loc(VoidcraftShaders.BEAM_START), (float) b[0], (float) b[1], (float) b[2]);
                    GL20.glUniform3f(shader.loc(VoidcraftShaders.BEAM_END), (float) b[3], (float) b[4], (float) b[5]);
                    GL20.glUniform3f(
                        shader.loc(VoidcraftShaders.BEAM_P1),
                        (float) basis[3],
                        (float) basis[4],
                        (float) basis[5]);
                    GL20.glUniform3f(
                        shader.loc(VoidcraftShaders.BEAM_P2),
                        (float) basis[6],
                        (float) basis[7],
                        (float) basis[8]);
                    final double pulse = 0.85 + 0.15 * Math.sin(b[7] / 2.5);
                    GL20.glUniform4f(
                        shader.loc(VoidcraftShaders.BEAM_COLOR),
                        (float) b[8],
                        (float) b[9],
                        (float) b[10],
                        (float) (0.9 * b[6] * pulse));
                    rod.render();
                }

                // The thruster trails use the same pass and reason as the beams. Each trail has 9 tube sections.
                // Section i covers the length from i to i+1 back from the ship head. The endpoint i+1 is excluded.
                // Standard alpha is used. Each section alpha is the fade step. The beams use additive glow. Low-alpha
                // sections would be discarded by the world pass 0.5 GL_GREATER alpha-test reference, so the test is off
                // for the trail.
                if (!TRAIL_QUEUE.isEmpty()) {
                    GL11.glDisable(GL11.GL_ALPHA_TEST);
                    GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                    final ShaderHandle colorShader = VoidcraftShaders.color();
                    colorShader.use();
                    final IVertexArrayObject tube = VoidcraftGeometry.unitTube();
                    for (int i = 0; i < TRAIL_QUEUE.size(); i++) {
                        final double[] tr = TRAIL_QUEUE.get(i);
                        final double dirX = tr[3];
                        final double dirY = tr[4];
                        final double dirZ = tr[5];
                        // The yaw and pitch pair is used to map +Z onto the travel direction with the headingFor
                        // convention: pitch about X, then yaw about Y. JOML post-multiplies each rotate.
                        final double yaw = Math.atan2(dirX, Math.sqrt(dirY * dirY + dirZ * dirZ));
                        final double pitch = -Math.atan2(dirY, dirZ);
                        final double section = tr[6] / VoidcraftShipFx.TRAIL_SECTIONS;
                        // The sections overlap by a quarter of a section length because the shared boundary ring is the
                        // edge of two separate meshes and rasterization can crack that edge. The sections are drawn
                        // tail-first so the brighter section is always on top of the overlap sliver.
                        final double sectionLen = section * TRAIL_SECTION_OVERLAP;
                        for (int s = VoidcraftShipFx.TRAIL_SECTIONS - 1; s >= 0; s--) {
                            final double alpha = VoidcraftShipFx.trailSectionAlpha(s);
                            if (alpha <= 0.0) {
                                continue;
                            }
                            final double back = s * section;
                            GL20.glUniform4f(
                                colorShader.loc(VoidcraftShaders.COLOR_COLOR),
                                (float) tr[7],
                                (float) tr[8],
                                (float) tr[9],
                                (float) alpha);
                            // The scale is issued last because the scale is applied to the vertex first by JOML in the
                            // tube local axes. A scale issued before the rotations would be in world axes. The earlier
                            // scale would compress the tube along the travel direction for any non-vertical flight.
                            colorShader.uploadModel(
                                MODEL_MATRIX.identity()
                                    .translate(
                                        (float) (tr[0] - dirX * back),
                                        (float) (tr[1] - dirY * back),
                                        (float) (tr[2] - dirZ * back))
                                    .rotate((float) pitch, 1.0F, 0.0F, 0.0F)
                                    .rotate((float) yaw, 0.0F, 1.0F, 0.0F)
                                    .scale((float) TRAIL_TUBE_RADIUS, (float) TRAIL_TUBE_RADIUS, (float) sectionLen));
                            tube.render();
                        }
                    }
                }
                ShaderProgram.clear();
            } finally {
                BEAM_QUEUE.clear();
                TRAIL_QUEUE.clear();
                GL11.glDepthFunc(depthFunc);
                GL11.glDepthMask(depthMaskOn);
                RenderState.restore(GL11.GL_ALPHA_TEST, alphaTestOn);
                RenderState.restoreBlendFunc(blend);
                RenderState.restore(GL11.GL_CULL_FACE, cullOn);
            }
        }
    }

    /** One full scan size-breath cycle is measured in ticks and is a slow, gentle pulse rather than a strobe. */
    private static final double SCAN_PULSE_PERIOD_TICKS = 60.0;
    /** The breathing amplitude has a half-size oscillation of plus or minus 10 percent about the base. */
    private static final double SCAN_PULSE_AMPLITUDE = 0.80;
    /** One full spin about the world up Y axis is measured in ticks and is a slow, steady turn. */
    private static final double SCAN_SPIN_PERIOD_TICKS = 240.0;
    private static final double SCAN_TWO_PI = 2.0 * Math.PI;

    /**
     * The Explorer scanning effect is a translucent, additive-glow cube around the ship during a scan. The cube is an
     * energy halo with a glow visible against space or a planet surface.
     *
     * <p>
     * The scan field is a translucent halo. The size of the scan field gently oscillates by plus or minus 10 percent on
     * a sine through {@link #SCAN_PULSE_PERIOD_TICKS} and {@link #SCAN_PULSE_AMPLITUDE}. The cube spins slowly about
     * the world up Y axis through {@link #SCAN_SPIN_PERIOD_TICKS} in a static 45-degree pose on all three axes. The
     * cube corner is up, giving a diamond reading. The spin is issued first as the world-space transform so the whole
     * diamond is turned about the vertical axis. Fractional render time is used for the size pulse and spin for smooth
     * frame-to-frame animation.
     *
     * <p>
     * The unit cube is drawn through the flat-color shader {@link VoidcraftShaders#color()} with culling off for
     * winding independence, additive blending for the beam glow pattern, and depth writes off for a pure overlay. Depth
     * testing remains on so dome and shell occlusion is correct.
     *
     * @param center     the cube center in the anchor frame at the ship current position
     * @param renderTime fractional render time in ticks, {@code worldTime + partialTicks}, which is used for the size
     *                   pulse and spin about the up axis
     * @param half       the cube half-size in blocks
     * @param seed       the per-launch seed, which is unused because the field is a pure function of renderTime
     */
    private static void renderScanCube(double[] center, double renderTime, double half, int seed) {
        final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final long blend = RenderState.savedBlendFunc();
        final boolean depthMaskOn = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        // Additive blending is used for a scan field glow visible against any background.
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        try {
            // The pose is issued first as a spin about the world UP Y axis in world space, then a static 45-degree pose
            // on all three axes is applied for the gem shape. JOML rotate takes radians, and spinDeg is degrees.
            final double spinDeg = (renderTime * (360.0 / SCAN_SPIN_PERIOD_TICKS)) % 360.0;
            // The size is a smooth plus or minus 10 percent breathing driven by fractional render time. One cycle takes
            // SCAN_PULSE_PERIOD_TICKS ticks. The cycle lasts about 3 seconds. The field pulses over time. The
            // renderTime modulo period is used so the sine argument is small even for huge world times.
            final double phase = (renderTime % SCAN_PULSE_PERIOD_TICKS) / SCAN_PULSE_PERIOD_TICKS;
            final double h = half * (1.0 + SCAN_PULSE_AMPLITUDE * Math.sin(SCAN_TWO_PI * phase));
            final Matrix4f matrix = MODEL_MATRIX.identity()
                .translate((float) center[0], (float) center[1], (float) center[2])
                .rotate((float) Math.toRadians(spinDeg), 0.0F, 1.0F, 0.0F)
                .rotate((float) Math.toRadians(45.0), 1.0F, 0.0F, 0.0F)
                .rotate((float) Math.toRadians(45.0), 0.0F, 1.0F, 0.0F)
                .rotate((float) Math.toRadians(45.0), 0.0F, 0.0F, 1.0F)
                .scale((float) h);

            final ShaderHandle shader = VoidcraftShaders.color();
            shader.use();
            shader.uploadModel(matrix);
            GL20.glUniform4f(shader.loc(VoidcraftShaders.COLOR_COLOR), 0.30F, 0.70F, 1.0F, 0.1125F);
            VoidcraftGeometry.unitCube()
                .render();
            ShaderProgram.clear();
        } finally {
            GL11.glDepthMask(depthMaskOn);
            RenderState.restoreBlendFunc(blend);
            RenderState.restore(GL11.GL_CULL_FACE, cullOn);
        }
    }

    /**
     * Local leg progress in the range 0 to 1 is derived from the same leg duration as the server.
     *
     * @param phase          the per-ship animation phase
     * @param payload        the ship payload NBT
     * @param speed          the ship speed
     * @param travelDistance the actual ship travel distance in fleet-anchor blocks from the server-written entry
     *                       TAG_ENTRY_TDIST
     * @param renderTime     the current render time as a fractional tick, worldTime plus partialTicks, using a double
     *                       for sub-tick precision
     * @param state          the current ship state
     * @param legId          the current leg id
     * @param workKind       the current work kind
     */
    private double legProgress(LegPhase phase, NBTTagCompound payload, double speed, double travelDistance,
        double renderTime, USSShipState state, int legId, int workKind) {
        // A new leg id is used to reset progress even for the same state, such as MOVE to MOVE legs of one program.
        boolean fresh = phase.lastState != state.getId() || phase.lastLegId != legId || phase.startTick < 0;
        if (fresh) {
            phase.lastState = state.getId();
            phase.lastLegId = legId;
            phase.startTick = renderTime;
        }
        long mining = VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_MINING);
        long scan = VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_SCAN);
        long siphon = VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_STARLIFTER);
        // The work leg duration is kind-aware, using the table selected by the work command that started the leg. The
        // client duration is required to match the server duration, or hover and leg progress is inconsistent.
        long leg = USSConstants.legTicks(state, travelDistance, speed, workKind, mining, scan, siphon);
        if (leg <= 0) {
            return 1.0;
        }
        return Math.min(1.0, (renderTime - phase.startTick) / (double) leg);
    }

    /**
     * The center of the body a ship works is returned in fleet-anchor coordinates. For a planet target, the live
     * rendered position uses the same orbit math as {@code EOHRenderingUtils.renderUSSOrbits}. The same radius, angle,
     * and tilt formulas are used through {@link USSFleetOrbit#planetAnchorPosition}. For a star target, the star center
     * is returned at 0, -2, 0 in anchor coordinates because the anchor sits 2 above the star block.
     *
     * <p>
     * Defensive stale-target guards resolve an out-of-range index or an empty system to the star, so the ship has a
     * sensible work target.
     */
    private static double[] targetBody(int target, List<TileEntityEyeOfHarmony.PlanetSpec> planets, float starSize,
        float time) {
        if (target >= 0 && planets != null && target < planets.size()) {
            TileEntityEyeOfHarmony.PlanetSpec spec = planets.get(target);
            return USSFleetOrbit
                .planetAnchorPosition(spec.distance, spec.orbitSpeed, spec.xAngle, spec.zAngle, starSize, time);
        }
        return new double[] { 0.0, USSFleetOrbit.STAR_CENTER_Y, 0.0 };
    }

    /**
     * The target heading is returned as yawDeg and pitchDeg for the given state, or null for no rotation in DOCKED or
     * degenerate geometry.
     *
     * <p>
     * The intended facing is the ship nose direction of travel, also kept on the MINING leg without turning to face the
     * body. The nose is on the model +Z side, the blueprint far end away from the assembler, so the model +Z axis is
     * mapped straight onto the intended facing. Yaw around +Y is applied then pitch around +X. Yaw and pitch are
     * computed with atan2 from the direction components.
     */
    private double[] headingFor(double[] legFrom, double[] legTo, USSShipState state) {
        switch (state) {
            case OUTBOUND:
            case RETURNING:
            case MINING:
                // The leg direction of travel is legFrom to legTo. MINING has the arrival heading without rotation to
                // face the body, and the RETURNING leg target heading still has an eased reversal.
                break;
            default:
                // HOVERING and DOCKED have the current attitude because the ship is not moving
                return null;
        }
        double dx = legTo[0] - legFrom[0];
        double dy = legTo[1] - legFrom[1];
        double dz = legTo[2] - legFrom[2];
        // The nose is on the model +Z side, the blueprint far end away from the assembler. The +Z axis is aimed
        // straight at the intended facing.
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) {
            // the gateway is on top of the hover point, so the geometry is degenerate and the heading is absent
            return null;
        }
        double yaw = Math.toDegrees(Math.atan2(dx, Math.sqrt(dy * dy + dz * dz)));
        double pitch = -Math.toDegrees(Math.atan2(dy, dz));
        return new double[] { yaw, pitch };
    }

    /** The orbit heading lead is measured ahead in ticks for an orbiting ship nose. */
    private static final double ORBIT_HEADING_LEAD_TICKS = 10.0;

    /**
     * The satellite orbit point of a ship around a planet is returned in fleet-anchor coordinates through
     * USSFleetOrbit.
     */
    private static double[] satellite(double[] body, TileEntityEyeOfHarmony.PlanetSpec spec, long seed, double time) {
        USSPosition p = USSFleetOrbit.satellitePoint(
            USSPosition.of(body[0], body[1], body[2]),
            USSFleetOrbit.shipOrbitRadius(spec.scale, seed),
            seed,
            spec.xAngle,
            spec.zAngle,
            time);
        return new double[] { p.x(), p.y(), p.z() };
    }

    private static double[] lerp(double[] from, double[] to, double t) {
        return new double[] { from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t,
            from[2] + (to[2] - from[2]) * t };
    }

    /**
     * The Voidbase anchor hover point is returned in fleet-anchor coordinates using the same protocol as ship entries.
     * STAR target -1 and PLANET target i have live positions, with a planet-anchored site or base aligned with the
     * orbiting planet. RIPPLE target j is a static fixed point resolved by the server, and the client renders exactly
     * there with zero hover offset.
     */
    private static double[] anchorHoverPoint(NBTTagCompound entry, List<TileEntityEyeOfHarmony.PlanetSpec> planets,
        float starSize, double renderTime) {
        int target = entry.hasKey(TileEntityVoidcraftShip.TAG_ENTRY_TARGET)
            ? entry.getInteger(TileEntityVoidcraftShip.TAG_ENTRY_TARGET)
            : -1;
        if (entry.getBoolean(TileEntityVoidcraftShip.TAG_ENTRY_STATIC)
            && entry.hasKey(TileEntityVoidcraftShip.TAG_ENTRY_DEST)) {
            USSPosition p = USSPosition.readFromNBT(entry.getCompoundTag(TileEntityVoidcraftShip.TAG_ENTRY_DEST));
            return new double[] { p.x(), p.y(), p.z() };
        }
        double[] body = targetBody(target, planets, starSize, (float) renderTime);
        boolean isPlanet = target >= 0 && planets != null && target < planets.size();
        if (isPlanet) {
            // The station has a satellite orbit around the planet. The orbit uses the same law as the server base and
            // site placement.
            TileEntityEyeOfHarmony.PlanetSpec spec = planets.get(target);
            USSPosition center = USSPosition.of(body[0], body[1], body[2]);
            USSPosition orbit = USSFleetOrbit.satellitePoint(
                center,
                USSFleetOrbit.stationOrbitRadius(spec.scale),
                target,
                spec.xAngle,
                spec.zAngle,
                renderTime);
            return new double[] { orbit.x(), orbit.y(), orbit.z() };
        }
        return new double[] { body[0], body[1] + USSConstants.HOVER_ABOVE_STAR, body[2] };
    }

    /**
     * Voidbase construction sites are rendered as a gray wireframe box at the anchor hover point. The dimensions are
     * read from the site blueprint, and a gentle pulse is applied. A semi-transparent fill box is scaled by site
     * progress as parts fill in. Both use unit geometry and the shared line-box and cube VAOs. The model matrix scales
     * the geometry through the flat-color shader. Culling is off, standard alpha blending is used, and depth writes are
     * off for pure overlays. Depth testing remains on so bodies are required to occlude the overlays.
     */
    private static void renderSites(List<NBTTagCompound> sites, List<TileEntityEyeOfHarmony.PlanetSpec> planets,
        float starSize, double x, double y, double z, long worldTime, float partialTicks) {
        if (sites == null || sites.isEmpty()) {
            return;
        }
        double renderTime = (double) worldTime + partialTicks;
        final boolean cullOn = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final long blend = RenderState.savedBlendFunc();
        final boolean depthMaskOn = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        final ShaderHandle shader = VoidcraftShaders.color();
        shader.use();
        try {
            final Matrix4f matrix = MODEL_MATRIX;
            for (int i = 0; i < sites.size(); i++) {
                NBTTagCompound entry = sites.get(i);
                double[] pos = anchorHoverPoint(entry, planets, starSize, renderTime);
                double progress = entry.getDouble(TileEntityVoidcraftShip.TAG_SITE_PROGRESS);
                if (progress < 0.0) {
                    progress = 0.0;
                } else if (progress > 1.0) {
                    progress = 1.0;
                }
                int[] dims = entry.getIntArray(TileEntityVoidcraftShip.TAG_SITE_DIMS);
                double w = (dims != null && dims.length == 3 && dims[0] > 0) ? dims[0] : 8;
                double h = (dims != null && dims.length == 3 && dims[1] > 0) ? dims[1] : 8;
                double d = (dims != null && dims.length == 3 && dims[2] > 0) ? dims[2] : 8;
                double px = x + pos[0];
                double py = y + pos[1];
                double pz = z + pos[2];
                // Box half-extents are the blueprint cell span at the hologram scale plus a small margin. The sum is
                // quartered by 0.25.
                double sx = 0.25 * (0.5 * w * CELL_SIZE + 0.3);
                double sy = 0.25 * (0.5 * h * CELL_SIZE + 0.3);
                double sz = 0.25 * (0.5 * d * CELL_SIZE + 0.3);
                // The wireframe has a gentle time-driven alpha pulse, and every client has an identical pulse.
                GL20.glUniform4f(
                    shader.loc(VoidcraftShaders.COLOR_COLOR),
                    0.55F,
                    0.55F,
                    0.55F,
                    (float) (0.6 + 0.25 * Math.sin(worldTime * 0.15 + i * 1.7)));
                shader.uploadModel(
                    matrix.identity()
                        .translate((float) px, (float) py, (float) pz)
                        .scale((float) sx, (float) sy, (float) sz));
                VoidcraftGeometry.unitCubeLines()
                    .render();
                // Progressive fill is a translucent box scaled by site progress as parts fill in.
                if (progress > 0.001) {
                    GL20.glUniform4f(shader.loc(VoidcraftShaders.COLOR_COLOR), 0.42F, 0.42F, 0.42F, 0.16F);
                    shader.uploadModel(
                        matrix.identity()
                            .translate((float) px, (float) py, (float) pz)
                            .scale((float) (sx * progress), (float) (sy * progress), (float) (sz * progress)));
                    VoidcraftGeometry.unitCube()
                        .render();
                }
            }
            ShaderProgram.clear();
        } finally {
            GL11.glDepthMask(depthMaskOn);
            RenderState.restoreBlendFunc(blend);
            RenderState.restore(GL11.GL_CULL_FACE, cullOn);
        }
    }

    /**
     * The client-side animation phase of one base mining beam is keyed by the base seed. A new mining-leg id is used to
     * reset the beam fade progress in the same pattern as the ships {@link LegPhase}.
     */
    private static final class BasePhase {

        int lastLegId = -1;
        double startTick = -1.0;
    }

    // Per-base mining-beam phases are for the client render thread only.
    private static final Map<Integer, BasePhase> BASE_PHASES = new HashMap<Integer, BasePhase>();

    /**
     * Per-Constructor CONSTRUCT-beam phases are for the client render thread only and are keyed by the Constructor
     * per-launch seed, the same key as the site entry CONSTRUCT seed. A new leg id is used to reset the beam fade
     * progress.
     */
    private static final Map<Integer, BasePhase> SITE_CONSTRUCT_PHASES = new HashMap<Integer, BasePhase>();

    /**
     * Standing Voidbases are rendered as a static hologram model of their blueprint at the anchor hover point. The same
     * transform pipeline as ships is used with hologram scale and model centering. A base is at the anchor, so travel
     * animation is not used. The model is tinted red as integrity drops, white at full and deep red near burnout, so a
     * failing station is visible from across the system. A mining laser is drawn when the base program has a WORK
     * mining leg and the mining-leg id is greater than 0 and mining power is on the station. The laser goes from the
     * base to the anchor body. The laser uses the same beam as ships and fades in and out over the leg through
     * VoidcraftShipFx.beamFade.
     */
    private static void renderBases(TileEntityVoidcraftShip fleet, List<NBTTagCompound> bases,
        List<TileEntityEyeOfHarmony.PlanetSpec> planets, float starSize, double x, double y, double z, long worldTime,
        float partialTicks, Map<String, double[]> transferPositions) {
        if (bases == null || bases.isEmpty()) {
            return;
        }
        double renderTime = (double) worldTime + partialTicks;
        // Stale phases are discarded for bases that left the fleet, including decommissioning during mining.
        if (BASE_PHASES.size() > bases.size() * 2 + 64) {
            BASE_PHASES.clear();
        }
        for (NBTTagCompound entry : bases) {
            NBTTagCompound payload = entry.getCompoundTag(TileEntityVoidcraftShip.TAG_ENTRY_PAYLOAD);
            // A BASE payload has a 15 by 15 by 15 blueprint with cover components and is read by the base reader rather
            // than the ship reader.
            VoidcraftBlueprint blueprint = fleet.getBaseBlueprint(entry);
            if (blueprint == null) {
                continue;
            }
            ShipModel model = VoidcraftShipModelCache.get(blueprint);
            if (model == null || model.maxAxis() == 0) {
                continue;
            }
            double[] pos = anchorHoverPoint(entry, planets, starSize, renderTime);
            // Transfer beams with the base at either endpoint have the rendered position registered under the base
            // UUID. The base UUID is the server transfer identity. The same map is filled by ships in renderShip.
            String transferUuid = entry.getString(TileEntityVoidcraftShip.TAG_ENTRY_FLIGHT_ID);
            if (!transferUuid.isEmpty()) {
                transferPositions.put(transferUuid, new double[] { x + pos[0], y + pos[1], z + pos[2] });
            }
            long integrity = entry.getLong(TileEntityVoidcraftShip.TAG_BASE_INTEGRITY);
            long maxIntegrity = entry.getLong(TileEntityVoidcraftShip.TAG_BASE_INTEGRITY_MAX);
            float f = maxIntegrity > 0 ? (float) Math.max(0.0, Math.min(1.0, (double) integrity / maxIntegrity)) : 1.0F;
            float tint = 0.35F + 0.65F * f;
            // The model matrix is used to translate to the base position, scale to hologram cell size, and center the
            // model with cells spanning 0..n-1 on each axis. A base is at the anchor with no travel rotation.
            final Matrix4f matrix = MODEL_MATRIX.identity()
                .translate((float) (x + pos[0]), (float) (y + pos[1]), (float) (z + pos[2]))
                .scale((float) CELL_SIZE)
                .translate(-(model.width - 1) / 2.0F, -(model.height - 1) / 2.0F, -(model.depth - 1) / 2.0F);
            // Culling is off for the base because the hull is a hollow shell of blocks plus thin cover quads. The same
            // reasoning applies to ships. Blending is off because the base is opaque. An earlier tile-entity renderer
            // could leave a blend function active. When an additive blend function is active, the opaque hull looks
            // semi-transparent against the star layer.
            final boolean cullEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
            final boolean blendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
            // Depth state is asserted rather than inherited: test on, LEQUAL, writes on. The same ambient-state hazard
            // is present in the ship draw, and the base far faces are required to occlude the near ones within the
            // single VAO draw.
            final boolean depthTestEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
            final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
            final boolean depthMaskEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(true);
            try {
                GL13.glActiveTexture(GL13.GL_TEXTURE0);
                Minecraft.getMinecraft()
                    .getTextureManager()
                    .bindTexture(TextureMap.locationBlocksTexture);
                final ShaderHandle shader = SharedShaders.textured();
                shader.use();
                GL20.glUniform4f(shader.loc(SharedShaders.U_TINT), 1.0F, tint, tint, 1.0F);
                shader.uploadModel(matrix);
                model.vao.render();
                ShaderProgram.clear();
            } finally {
                GL11.glDepthMask(depthMaskEnabled);
                GL11.glDepthFunc(depthFunc);
                RenderState.restore(GL11.GL_DEPTH_TEST, depthTestEnabled);
                RenderState.restore(GL11.GL_BLEND, blendEnabled);
                RenderState.restore(GL11.GL_CULL_FACE, cullEnabled);
            }

            // The mining laser uses the same GL discipline as the ship beam. A rod is drawn when the base program has a
            // WORK mining leg and the mining-leg id is greater than 0 and mining power is on the station. The rod goes
            // from the base to the anchor body center. A star anchor has the star center, and a static fixed anchor has
            // an absent body and an absent beam.
            int miningLeg = entry.getInteger(TileEntityVoidcraftShip.TAG_BASE_MINING_LEG);
            if (miningLeg > 0 && !entry.getBoolean(TileEntityVoidcraftShip.TAG_ENTRY_STATIC)) {
                long mining = VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_MINING);
                if (mining > 0) {
                    int seed = entry.getInteger(TileEntityVoidcraftShip.TAG_BASE_SEED);
                    BasePhase phase = BASE_PHASES.get(seed);
                    if (phase == null) {
                        phase = new BasePhase();
                        BASE_PHASES.put(seed, phase);
                    }
                    if (phase.lastLegId != miningLeg || phase.startTick < 0.0) {
                        phase.lastLegId = miningLeg;
                        phase.startTick = renderTime;
                    }
                    // The server mining duration is mineTicks(mining) machine ticks from the USSConstants shared table.
                    // That duration is animated locally by the client, and the leg id is used to re-sync the fleet on
                    // start and end.
                    long leg = USSConstants.mineTicks(mining);
                    double progress = (leg > 0) ? Math.min(1.0, (renderTime - phase.startTick) / (double) leg) : 1.0;
                    double fade = VoidcraftShipFx.beamFade(progress);
                    if (fade > 0.0) {
                        int target = entry.hasKey(TileEntityVoidcraftShip.TAG_ENTRY_TARGET)
                            ? entry.getInteger(TileEntityVoidcraftShip.TAG_ENTRY_TARGET)
                            : -1;
                        double[] body = targetBody(target, planets, starSize, (float) renderTime);
                        queueBeam(
                            new double[] { x + pos[0], y + pos[1], z + pos[2] },
                            new double[] { x + body[0], y + body[1], z + body[2] },
                            fade,
                            worldTime,
                            0.15,
                            0.75,
                            1.0); // the tint is mining cyan
                    }
                }
            }
        }
    }
}
