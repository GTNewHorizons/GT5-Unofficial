package gregtech.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import gregtech.api.util.WeatherShieldField.Area;

final class WeatherShieldPulse {

    private static final Map<Integer, List<Edge>> meshes = new HashMap<>();
    private static final Map<Area, List<Edge>> visible = new HashMap<>();
    private static List<Area> snapshot = List.of();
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

        boolean rim() {
            return a.y == 0 && b.y == 0;
        }
    }

    static void draw(Area area, List<Area> areas, double x, double y, double z, double phase, float rain) {
        int radius = area.radius();
        double distance = Math.sqrt(x * x + y * y + z * z);
        if (y < -RANGE || Math.abs(distance - radius) >= RANGE) return;
        if (snapshot != areas) {
            visible.clear();
            snapshot = areas;
        }
        drawEdges(visible.computeIfAbsent(area, key -> surface(key, areas)), x, y, z, phase, rain, 0);
    }

    static void drawPreview(int baseRadius, double phase) {
        drawEdges(meshes.computeIfAbsent(baseRadius, WeatherShieldPulse::mesh), 0, 0, 0, phase, 1, 0x43EF73);
        drawEdges(meshes.computeIfAbsent(baseRadius * 4, WeatherShieldPulse::mesh), 0, 0, 0, phase, 1, 0x42CBFF);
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
            boolean glowing = edge.seam() || edge.rim();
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

    static List<Edge> surface(Area area, List<Area> areas) {
        int r = area.radius();
        if (r <= 0) return List.of();
        List<Edge> result = meshes.computeIfAbsent(r, WeatherShieldPulse::mesh);
        for (Area other : areas) {
            if (other.equals(area) || other.radius() == 0) continue;
            Neighbor n = new Neighbor(other.x() - area.x(), other.y() - area.y(), other.z() - area.z(), other.radius());
            if (Math.hypot(n.x, n.z) >= r + n.radius || n.y + n.radius <= 0) continue;
            List<Edge> clipped = new ArrayList<>();
            for (Edge edge : result) n.clip(edge, r, clipped);
            List<Edge> arc = new ArrayList<>();
            if (n.x > 0 || n.x == 0 && (n.z > 0 || n.z == 0 && n.y > 0)) arc.addAll(n.arc(r));
            if (n.y > 0) n.addWallArc(r, arc);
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
            if (Math.min(e.a.y, e.b.y) < y) {
                double dx = e.b.x - e.a.x, dz = e.b.z - e.a.z;
                double ox = e.a.x - x, oz = e.a.z - z;
                double length = dx * dx + dz * dz;
                double proj = ox * dx + oz * dz;
                double disc = proj * proj - length * (ox * ox + oz * oz - radius * radius);
                if (disc > 0) {
                    double lo = (-proj - Math.sqrt(disc)) / length;
                    double hi = (-proj + Math.sqrt(disc)) / length;
                    if (e.a.y >= y) lo = Math.max(lo, (y - e.a.y) / (e.b.y - e.a.y));
                    if (e.b.y >= y) hi = Math.min(hi, (y - e.a.y) / (e.b.y - e.a.y));
                    if (lo < hi && lo < end && hi > start) {
                        keep(e, start, lo, out);
                        keep(e, hi, end, out);
                        return;
                    }
                }
            }
            keep(e, start, end, out);
        }

        void keep(Edge e, double start, double end, List<Edge> out) {
            if (end - start < 1e-9) return;
            if (start == 0 && end == 1) out.add(e);
            else out.add(new Edge(e.a.towards(e.b, start), e.a.towards(e.b, end), e.latitude, e.neighborLatitude));
        }

        void addWallArc(int r, List<Edge> out) {
            double d = Math.hypot(x, z);
            if (d == 0) {
                if (radius >= r) return;
                double h = Math.sqrt((double) r * r - (double) radius * radius);
                if (h >= y) return;
                addWallSpan(r, 1, 0, -Math.PI, Math.PI, out);
                return;
            }
            double offset = d * d + radius * radius - r * r;
            double scale = 2 * d * radius;
            if (offset >= scale || offset + y * y <= -scale) return;
            double outer = Math.acos(Math.max(-1, offset / scale));
            double inner = Math.acos(Math.min(1, (offset + y * y) / scale));
            addWallSpan(r, x / d, z / d, -outer, -inner, out);
            addWallSpan(r, x / d, z / d, inner, outer, out);
        }

        void addWallSpan(int r, double ux, double uz, double start, double end, List<Edge> out) {
            int steps = Math.max(16, (int) Math.ceil((end - start) * radius));
            Point last = null;
            for (int i = 0; i <= steps; i++) {
                double angle = start + (end - start) * i / steps;
                double along = radius * Math.cos(angle), across = radius * Math.sin(angle);
                double px = x - ux * along - uz * across;
                double pz = z - uz * along + ux * across;
                double height = Math.sqrt(Math.max(0, r * r - px * px - pz * pz));
                Point p = new Point(px, Math.min(y, height), pz);
                if (last != null) {
                    double latitude = Math.acos((last.y + p.y) / (2 * r)) * 2 / Math.PI;
                    out.add(new Edge(last, p, latitude, 1));
                }
                last = p;
            }
        }

        List<Edge> arc(int r) {
            double horizontal = Math.hypot(x, z);
            double d = Math.hypot(horizontal, y);
            if (d >= r + radius || d <= Math.abs(r - radius)) return List.of();
            double offset = plane(r) / d;
            double size = Math.sqrt(r * r - offset * offset);
            double base = offset * y / d;
            double height = size * horizontal / d;
            double floor = Math.max(0, y);
            if (base + height <= floor) return List.of();
            double limit = height == 0 ? Math.PI : Math.acos(Math.max(-1, (floor - base) / height));
            double ux = horizontal == 0 ? 1 : x / horizontal;
            double uz = horizontal == 0 ? 0 : z / horizontal;
            int steps = Math.max(32, (int) Math.ceil(2 * limit * size));
            List<Edge> result = new ArrayList<>(steps);
            Point last = null;
            for (int i = 0; i <= steps; i++) {
                double angle = limit * (2.0 * i / steps - 1);
                double along = (offset * horizontal - size * y * Math.cos(angle)) / d;
                double across = size * Math.sin(angle);
                Point p = new Point(
                    ux * along - uz * across,
                    Math.max(floor, base + height * Math.cos(angle)),
                    uz * along + ux * across);
                if (last != null) {
                    double mid = (last.y + p.y) * 0.5;
                    result.add(
                        new Edge(
                            last,
                            p,
                            Math.acos(Math.min(1, mid / r)) * 2 / Math.PI,
                            Math.acos(Math.min(1, (mid - y) / radius)) * 2 / Math.PI));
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
        WeatherShieldPulse dome = new WeatherShieldPulse(radius);
        int frequency = 4;
        while (frequency * 5 < radius && frequency < 32) frequency *= 2;
        Point north = new Point(0, radius, 0);
        Point south = new Point(0, -radius, 0);
        Point[] ring = new Point[10];
        for (int i = 0; i < ring.length; i++) {
            double angle = i * Math.PI / 5;
            ring[i] = dome.project(2 * Math.cos(angle), i % 2 == 0 ? 1 : -1, 2 * Math.sin(angle));
        }
        for (int i = 0; i < 10; i += 2) {
            Point upper = ring[i], lower = ring[i + 1];
            Point nextUpper = ring[(i + 2) % 10], nextLower = ring[(i + 3) % 10];
            dome.triangle(north, upper, nextUpper, frequency);
            dome.triangle(nextUpper, upper, lower, frequency);
            dome.triangle(nextUpper, lower, nextLower, frequency);
            dome.triangle(south, nextLower, lower, frequency);
        }
        int steps = (int) Math.ceil(2 * Math.PI * radius);
        Point first = new Point(radius, 0, 0);
        Point last = first;
        for (int i = 1; i <= steps; i++) {
            double angle = 2 * Math.PI * i / steps;
            Point next = i == steps ? first : new Point(radius * Math.cos(angle), 0, radius * Math.sin(angle));
            dome.edges.add(new Edge(last, next, 1));
            last = next;
        }
        return dome.edges;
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
        Point a = center.y > other.y ? center : other;
        Point b = center.y > other.y ? other : center;
        if (a.y <= 0) return;
        if (b.y < 0) {
            double t = a.y / (a.y - b.y);
            b = project(a.x + t * (b.x - a.x), 0, a.z + t * (b.z - a.z));
        }
        edges.add(new Edge(a, b, Math.acos((a.y + b.y) / (2 * radius)) * 2 / Math.PI));
    }

    private Point midpoint(Point a, Point b) {
        return project(a.x + b.x, a.y + b.y, a.z + b.z);
    }

    private Point project(double x, double y, double z) {
        double scale = radius / Math.sqrt(x * x + y * y + z * z);
        return new Point(x * scale, Math.abs(y) < 1e-10 ? 0 : y * scale, z * scale);
    }
}
