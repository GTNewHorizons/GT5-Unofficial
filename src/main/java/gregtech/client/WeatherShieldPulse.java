package gregtech.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import gregtech.api.util.WeatherShieldField.Area;

final class WeatherShieldPulse {

    private static final int RANGE = 64;

    record Point(double x, double y, double z) {

        Point towards(Point b, double t) {
            return new Point(x + (b.x - x) * t, y + (b.y - y) * t, z + (b.z - z) * t);
        }
    }

    record Edge(Point a, Point b, double latitude, double neighborLatitude) {

        Edge(Point a, Point b, double latitude) {
            this(a, b, latitude, -1);
        }

        boolean seam() {
            return neighborLatitude >= 0;
        }

    }

    static final class Renderer {

        private final Map<Integer, List<Edge>> meshes = new HashMap<>();
        private final Map<Area, List<Edge>> visible = new HashMap<>();
        private List<Area> snapshot = List.of();

        void clear() {
            meshes.clear();
            visible.clear();
            snapshot = List.of();
        }

        void draw(Area area, List<Area> areas, double x, double y, double z, double phase, float rain) {
            int radius = area.radius();
            double distance = Math.sqrt(x * x + y * y + z * z);
            if (Math.abs(distance - radius) >= RANGE) return;
            if (snapshot != areas) {
                visible.clear();
                snapshot = areas;
            }
            drawEdges(visible.computeIfAbsent(area, key -> surface(key, areas)), x, y, z, phase, rain, 0);
        }

        void drawPreview(int baseRadius, double phase) {
            drawEdges(meshes.computeIfAbsent(baseRadius, WeatherShieldPulse::mesh), 0, 0, 0, phase, 1, 0x43EF73);
            drawEdges(meshes.computeIfAbsent(baseRadius * 4, WeatherShieldPulse::mesh), 0, 0, 0, phase, 1, 0x42CBFF);
        }

        List<Edge> surface(Area area, List<Area> areas) {
            int r = area.radius();
            if (r <= 0) return List.of();
            List<Edge> result = meshes.computeIfAbsent(r, WeatherShieldPulse::mesh);
            for (Area other : areas) {
                if (other.equals(area) || other.radius() == 0) continue;
                Neighbor n = new Neighbor(
                    other.x() - area.x(),
                    other.y() - area.y(),
                    other.z() - area.z(),
                    other.radius());
                if (Math.hypot(Math.hypot(n.x, n.z), n.y) >= r + n.radius) continue;
                List<Edge> clipped = new ArrayList<>();
                for (Edge edge : result) n.clip(edge, r, clipped);
                List<Edge> arc = new ArrayList<>();
                if (n.x > 0 || n.x == 0 && (n.z > 0 || n.z == 0 && n.y > 0)) arc.addAll(n.arc(r));
                if (!arc.isEmpty()) {
                    for (Area previous : areas) {
                        if (previous.equals(other) || arc.isEmpty()) break;
                        if (previous.equals(area) || previous.radius() == 0) continue;
                        Neighbor mask = new Neighbor(
                            previous.x() - area.x(),
                            previous.y() - area.y(),
                            previous.z() - area.z(),
                            previous.radius());
                        List<Edge> remaining = new ArrayList<>();
                        for (Edge edge : arc) mask.clip(edge, r, remaining);
                        arc = remaining;
                    }
                    clipped.addAll(arc);
                }
                result = clipped;
            }
            return result;
        }

    }

    private static void drawEdges(List<Edge> geometry, double x, double y, double z, double phase, float intensity,
        int previewColor) {
        if (geometry.isEmpty()) return;
        Tessellator lines = Tessellator.instance;
        lines.startDrawing(GL11.GL_LINES);
        for (Edge edge : geometry) {
            double dx = (edge.a.x + edge.b.x) * 0.5 - x;
            double dy = (edge.a.y + edge.b.y) * 0.5 - y;
            double dz = (edge.a.z + edge.b.z) * 0.5 - z;
            double fade = previewColor != 0 ? 1 : 1 - (dx * dx + dy * dy + dz * dz) / (RANGE * RANGE);
            if (fade <= 0) continue;
            double wave = pulse(phase, edge.latitude);
            boolean glowing = edge.seam();
            double secondWave = edge.seam() ? pulse(phase, edge.neighborLatitude) : wave;
            double brightness = glowing ? 128 + 63 * (wave + secondWave) : 32 + 205 * wave;
            int alpha = (int) (intensity * fade * brightness);
            if (alpha < 2) continue;
            int color = glowing ? 0xD6FFFF : 0x88E8FF;
            lines.setColorRGBA_I(previewColor != 0 ? previewColor : color, alpha);
            lines.addVertex(edge.a.x, edge.a.y, edge.a.z);
            lines.addVertex(edge.b.x, edge.b.y, edge.b.z);
        }
        lines.draw();
    }

    private static double pulse(double phase, double latitude) {
        return Math.max(0, 1 - Math.abs(phase * 1.35 - 0.175 - latitude) / 0.175);
    }

    private record Neighbor(double x, double y, double z, int radius) {

        double plane(int r) {
            return (x * x + y * y + z * z + r * r - radius * radius) * 0.5;
        }

        double dot(Point p) {
            return x * p.x + y * p.y + z * p.z;
        }

        void clip(Edge e, int r, List<Edge> out) {
            double a = dot(e.a) - plane(r), b = dot(e.b) - plane(r);
            if (a >= 0 && b >= 0) return;
            double start = a >= 0 ? a / (a - b) : 0;
            double end = b >= 0 ? a / (a - b) : 1;
            keep(e, start, end, out);
        }

        void keep(Edge e, double start, double end, List<Edge> out) {
            if (end - start < 1e-9) return;
            if (start == 0 && end == 1) out.add(e);
            else out.add(new Edge(e.a.towards(e.b, start), e.a.towards(e.b, end), e.latitude, e.neighborLatitude));
        }

        List<Edge> arc(int r) {
            double horizontal = Math.hypot(x, z);
            double d = Math.hypot(horizontal, y);
            if (d >= r + radius || d <= Math.abs(r - radius)) return List.of();
            double offset = plane(r) / d;
            double size = Math.sqrt(r * r - offset * offset);
            double base = offset * y / d;
            double height = size * horizontal / d;
            double ux = horizontal == 0 ? 1 : x / horizontal;
            double uz = horizontal == 0 ? 0 : z / horizontal;
            int steps = Math.max(32, (int) Math.ceil(2 * Math.PI * size));
            List<Edge> result = new ArrayList<>(steps);
            Point last = null;
            for (int i = 0; i <= steps; i++) {
                double angle = 2 * Math.PI * i / steps;
                double along = (offset * horizontal - size * y * Math.cos(angle)) / d;
                double across = size * Math.sin(angle);
                Point p = new Point(
                    ux * along - uz * across,
                    base + height * Math.cos(angle),
                    uz * along + ux * across);
                if (last != null) {
                    double mid = (last.y + p.y) * 0.5;
                    result.add(
                        new Edge(
                            last,
                            p,
                            Math.acos(Math.min(1, mid / r)) / Math.PI,
                            Math.acos(Math.min(1, (mid - y) / radius)) / Math.PI));
                }
                last = p;
            }
            return result;
        }
    }

    private record Side(Point a, Point b) {}

    private final int radius;
    private final List<Edge> edges = new ArrayList<>();
    private final Map<Side, Point> pending = new HashMap<>();

    private WeatherShieldPulse(int radius) {
        this.radius = radius;
    }

    static List<Edge> mesh(int radius) {
        WeatherShieldPulse sphere = new WeatherShieldPulse(radius);
        int frequency = 4;
        while (frequency * 5 < radius && frequency < 32) frequency *= 2;
        Point north = new Point(0, radius, 0);
        Point south = new Point(0, -radius, 0);
        Point[] ring = new Point[10];
        for (int i = 0; i < ring.length; i++) {
            double angle = i * Math.PI / 5;
            ring[i] = sphere.project(2 * Math.cos(angle), i % 2 == 0 ? 1 : -1, 2 * Math.sin(angle));
        }
        for (int i = 0; i < 10; i += 2) {
            Point upper = ring[i], lower = ring[i + 1];
            Point nextUpper = ring[(i + 2) % 10], nextLower = ring[(i + 3) % 10];
            sphere.triangle(north, upper, nextUpper, frequency);
            sphere.triangle(nextUpper, upper, lower, frequency);
            sphere.triangle(nextUpper, lower, nextLower, frequency);
            sphere.triangle(south, nextLower, lower, frequency);
        }
        return sphere.edges;
    }

    private void triangle(Point a, Point b, Point c, int frequency) {
        if (frequency == 1) {
            Point center = project(a.x + b.x + c.x, a.y + b.y + c.y, a.z + b.z + c.z);
            connect(a, b, center);
            connect(b, c, center);
            connect(c, a, center);
            return;
        }
        Point ab = midpoint(a, b), bc = midpoint(b, c), ca = midpoint(c, a);
        int half = frequency / 2;
        triangle(a, ab, ca, half);
        triangle(ab, b, bc, half);
        triangle(ca, bc, c, half);
        triangle(ab, bc, ca, half);
    }

    private void connect(Point from, Point to, Point center) {
        Point other = pending.remove(new Side(to, from));
        if (other == null) {
            pending.put(new Side(from, to), center);
            return;
        }
        edges.add(new Edge(center, other, Math.acos((center.y + other.y) / (2 * radius)) / Math.PI));
    }

    private Point midpoint(Point a, Point b) {
        return project(a.x + b.x, a.y + b.y, a.z + b.z);
    }

    private Point project(double x, double y, double z) {
        double scale = radius / Math.sqrt(x * x + y * y + z * z);
        return new Point(x * scale, Math.abs(y) < 1e-10 ? 0 : y * scale, z * scale);
    }
}
