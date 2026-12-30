package gregtech.common.render;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.obj.Face;
import net.minecraftforge.client.model.obj.GroupObject;
import net.minecraftforge.client.model.obj.TextureCoordinate;
import net.minecraftforge.client.model.obj.Vertex;
import net.minecraftforge.client.model.obj.WavefrontObject;

import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.gtnhlib.client.renderer.DirectTessellator;
import com.gtnewhorizon.gtnhlib.client.renderer.vao.IVertexArrayObject;
import com.gtnewhorizon.gtnhlib.client.renderer.vao.VertexBufferType;
import com.gtnewhorizon.gtnhlib.client.renderer.vertex.DefaultVertexFormat;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Mods;
import gregtech.common.tileentities.machines.basic.MTEQuarry.Phase;
import gregtech.common.tileentities.machines.basic.QuarryArea;

/** Places the models from {@code textures/model/quarry}, which share one texture. */
@SideOnly(Side.CLIENT)
public final class QuarryRenderer {

    private static final ResourceLocation TEXTURE = resource("quarry.png");

    private static final double R = 1.0 / 16;
    private static final double FOOT_RADIUS = 4 * R;
    private static final double FOOT_HEIGHT = 5 * R;
    private static final double TOP = QuarryArea.HEIGHT + 0.75;
    private static final int POST_STEPS = 4 * QuarryArea.HEIGHT;

    // Lengths of the repeated models in blocks
    private static final double TAPE_SEGMENT = 1;
    private static final double TRUSS_SEGMENT = 0.5;
    private static final double POST_SEGMENT = 0.5;
    private static final double BRIDGE_SEGMENT = 0.25;
    private static final double SHAFT_SEGMENT = 0.5;
    private static final int POST_SEGMENTS = 2 * QuarryArea.HEIGHT + 1;

    private static Model tape, truss, foot, post, joint, bridge, carriage, shaft, drill;

    private QuarryRenderer() {}

    public static void reload() {
        truss = Model.load(truss, 2 * QuarryArea.MAX_SIDE + 1, along(TRUSS_SEGMENT), "truss_down", "truss_up");
        tape = Model.load(tape, QuarryArea.MAX_SIDE, along(TAPE_SEGMENT), "tape");
        bridge = Model.load(bridge, 4 * QuarryArea.MAX_SIDE + 3, along(BRIDGE_SEGMENT), "bridge");
        post = Model.load(post, POST_SEGMENTS, up(POST_SEGMENT), "post");
        shaft = Model.load(
            shaft,
            segments(QuarryArea.MAX_DEPTH + QuarryArea.HEIGHT + TOP, SHAFT_SEGMENT),
            up(SHAFT_SEGMENT),
            "shaft");
        foot = Model.load(foot, "foot");
        joint = Model.load(joint, "joint");
        carriage = Model.load(carriage, "carriage");
        drill = Model.load(drill, "drill");
    }

    private static Vector3f along(double length) {
        return new Vector3f((float) length, 0, 0);
    }

    private static Vector3f up(double length) {
        return new Vector3f(0, (float) length, 0);
    }

    private static int segments(double length, double segment) {
        return (int) Math.ceil(length / segment);
    }

    public static void render(double x, double y, double z, int controllerY, QuarryArea area, Phase phase, int frame,
        int previous, int target, float fraction) {
        // The last model to load, so every other one is available too
        if (drill == null) return;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glTranslated(x + 0.5, y, z + 0.5);
            GL11.glRotatef(switch (area.direction()) {
                case NORTH -> 180;
                case EAST -> 90;
                case WEST -> -90;
                default -> 0;
            }, 0, 1, 0);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TEXTURE);
            double left = -(area.width() / 2) - 0.5;
            double right = left + area.width();
            double far = area.length() + 0.5;
            if (phase == Phase.SURVEY) {
                tape.draw(left, 1.25, 0.5, area.width(), false);
                tape.draw(left, 1.25, far, area.width(), false);
                tape.draw(left, 1.25, 0.5, area.length(), true);
                tape.draw(right, 1.25, 0.5, area.length(), true);
                return;
            }
            left -= FOOT_RADIUS;
            right += FOOT_RADIUS;
            far += FOOT_RADIUS;
            if (frame > 0) frame(area, frame, left, right, far);
            if (phase == Phase.MINE) {
                double across = interpolate(area.across(previous), area.across(target), fraction);
                double forward = interpolate(area.forward(previous), area.forward(target), fraction);
                double head = interpolate(area.y(previous, controllerY), area.y(target, controllerY), fraction);
                drill(area, left, across, forward, Math.min(TOP - 6 * R, head - controllerY + 1));
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static void frame(QuarryArea area, int frame, double left, double right, double far) {
        double near = 0.5 - FOOT_RADIUS;
        int stack = POST_SEGMENTS * Math.min(frame, POST_STEPS) / POST_STEPS;
        corners(foot, left, right, near, far, 0, 1);
        corners(post, left, right, near, far, FOOT_HEIGHT, stack);
        // The joint encloses the end of the topmost segment
        corners(joint, left, right, near, far, FOOT_HEIGHT + stack * POST_SEGMENT - R, 1);

        int span = frame - POST_STEPS;
        if (span <= 0) return;
        // A pair of feet adds one half-block segment to each truss
        int across = Math.min(2 * area.width(), span) + 1;
        truss.draw(left, TOP, near, across, false);
        truss.draw(left, TOP, far, across, false);
        int along = span - 2 * area.width() + 1;
        if (along > 1) {
            truss.draw(left, TOP, near, along, true);
            truss.draw(right, TOP, near, along, true);
        }
    }

    private static void corners(Model model, double left, double right, double near, double far, double y,
        int segments) {
        model.draw(left, y, near, segments, false);
        model.draw(right, y, near, segments, false);
        model.draw(left, y, far, segments, false);
        model.draw(right, y, far, segments, false);
    }

    private static void drill(QuarryArea area, double left, double x, double z, double tip) {
        bridge.draw(left - 2 * R, TOP, z, 4 * area.width() + 3, false);
        carriage.draw(x, TOP, z, 1, false);
        // The carriage hides the excess length of the topmost segment
        double collar = tip + 5 * R;
        shaft.draw(x, collar, z, segments(TOP + R - collar, SHAFT_SEGMENT), false);
        drill.draw(x, tip, z, 1, false);
    }

    private static double interpolate(int a, int b, float t) {
        return a + (b - a) * t;
    }

    private static ResourceLocation resource(String name) {
        return new ResourceLocation(Mods.GregTech.resourceDomain, "textures/model/quarry/" + name);
    }

    /** The entry of {@code vertices} at index n is the length of the first n segments. */
    private record Model(IVertexArrayObject mesh, int[] vertices) {

        static Model load(Model replaced, String name) {
            return load(replaced, 1, new Vector3f(), name);
        }

        /** Lines up the named models in turn, {@code step} apart, so that any number of segments is a single draw. */
        static Model load(Model replaced, int segments, Vector3f step, String... names) {
            WavefrontObject[] objects = new WavefrontObject[names.length];
            for (int i = 0; i < names.length; i++) objects[i] = new WavefrontObject(resource(names[i] + ".obj"));
            int[] vertices = new int[segments + 1];
            Vector3f offset = new Vector3f();
            DirectTessellator t = DirectTessellator.startCapturing(DefaultVertexFormat.POSITION_TEXTURE_COLOR);
            try {
                int mode = objects[0].groupObjects.get(0).glDrawingMode;
                t.startDrawing(mode);
                for (int i = 0; i < segments; i++) {
                    for (GroupObject group : objects[i % objects.length].groupObjects) {
                        for (Face face : group.faces) add(t, face, offset);
                    }
                    offset.add(step);
                    // The upload turns every quad into two triangles
                    vertices[i + 1] = mode == GL11.GL_QUADS ? t.getVertexCount() / 4 * 6 : t.getVertexCount();
                }
                IVertexArrayObject mesh = t.uploadToVBO(VertexBufferType.IMMUTABLE);
                if (replaced != null) replaced.mesh.delete();
                return new Model(mesh, vertices);
            } finally {
                DirectTessellator.stopCapturing();
            }
        }

        private static void add(DirectTessellator t, Face face, Vector3f offset) {
            float shade = shade(face.faceNormal);
            t.setColorOpaque_F(shade, shade, shade);
            for (int i = 0; i < face.vertices.length; i++) {
                Vertex vertex = face.vertices[i];
                TextureCoordinate texture = face.textureCoordinates[i];
                t.addVertexWithUV(vertex.x + offset.x, vertex.y + offset.y, vertex.z + offset.z, texture.u, texture.v);
            }
        }

        // Directional shading like on ordinary blocks, only softer
        private static float shade(Vertex normal) {
            float vertical = normal.y > 0 ? 1 : 0.565f;
            return normal.x * normal.x * 0.73f + normal.y * normal.y * vertical + normal.z * normal.z * 0.87f;
        }

        void draw(double x, double y, double z, int segments, boolean alongZ) {
            GL11.glPushMatrix();
            GL11.glTranslated(x, y, z);
            if (alongZ) GL11.glRotatef(-90, 0, 1, 0);
            mesh.render(0, vertices[segments]);
            GL11.glPopMatrix();
        }
    }
}
