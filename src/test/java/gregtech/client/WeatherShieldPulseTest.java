package gregtech.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import gregtech.api.util.WeatherShieldField.Area;

class WeatherShieldPulseTest {

    @Test
    void rainHitsOnlyTheHighestActiveSurface() {
        var low = new Area(0, 40, 0, 16);
        var high = new Area(0, 60, 0, 16);
        var preview = new Area(0, 100, 0, 0, 16);
        for (var areas : List.of(List.of(low, high, preview), List.of(high, low, preview))) {
            assertEquals(76.5, WeatherShieldRain.impactHeight(areas, 0.5, 0.5));
            assertEquals(60.5, WeatherShieldRain.impactHeight(areas, 16.5, 0.5));
            assertEquals(Double.NEGATIVE_INFINITY, WeatherShieldRain.impactHeight(areas, 16.6, 0.5));
        }
    }

    @Test
    void rendersOneSeamAndClipsBothMeshes() {
        Area left = new Area(0, 0, 0, 16), right = new Area(16, 0, 0, 16);
        var areas = List.of(left, right);
        var a = WeatherShieldPulse.surface(left, areas);
        var b = WeatherShieldPulse.surface(right, areas);
        assertTrue(
            a.stream()
                .anyMatch(WeatherShieldPulse.Edge::seam));
        assertTrue(
            b.stream()
                .noneMatch(WeatherShieldPulse.Edge::seam));
        for (var edge : a) {
            assertTrue(
                Math.max(
                    edge.a()
                        .x(),
                    edge.b()
                        .x())
                    <= 8.000001);
            if (edge.seam()) assertEquals(
                8,
                edge.a()
                    .x(),
                1e-7);
        }
        for (var edge : b) assertTrue(
            Math.min(
                edge.a()
                    .x(),
                edge.b()
                    .x())
                >= -8.000001);
    }

    @Test
    void hidesCoveredDomesAndRestoresThemWhenDisabled() {
        Area small = new Area(0, 0, 0, 16);
        for (Area cover : List.of(new Area(5, 0, 0, 28), new Area(0, 80, 0, 28))) {
            assertTrue(
                WeatherShieldPulse.surface(small, List.of(small, cover))
                    .isEmpty());
        }
        assertEquals(
            WeatherShieldPulse.mesh(16),
            WeatherShieldPulse.surface(small, List.of(small, new Area(5, 0, 0, 0, 16))));
    }

    @Test
    void thirdShieldClipsTheSeamInEitherOrder() {
        Area a = new Area(0, 0, 0, 16), b = new Area(16, 0, 0, 16), top = new Area(8, 64, 12, 16);
        for (var areas : List.of(List.of(a, b, top), List.of(top, b, a))) {
            var edges = WeatherShieldPulse.surface(a, areas);
            assertTrue(
                edges.stream()
                    .anyMatch(e -> e.seam() && e.neighborLatitude() < 1));
            for (var e : edges) if (e.seam() && e.neighborLatitude() < 1) assertTrue(
                Math.max(
                    e.a()
                        .z(),
                    e.b()
                        .z())
                    <= -3.999999);
        }
    }

    @Test
    void tiltedSeamContinuesAlongTheUpperShieldWall() {
        Area a = new Area(0, 0, 0, 28), b = new Area(20, 6, -3, 16);
        var edges = WeatherShieldPulse.surface(a, List.of(a, b));
        boolean wall = false, dome = false, rim = false;
        for (var e : edges) {
            if (!e.seam()) continue;
            var p = e.a();
            wall |= p.y() > 0 && p.y() < 6;
            dome |= p.y() > 6;
            rim |= p.y() < 1e-6;
            assertEquals(28, Math.hypot(p.y(), Math.hypot(p.x(), p.z())), 1e-7);
            assertEquals(16, Math.hypot(Math.max(0, p.y() - 6), Math.hypot(p.x() - 20, p.z() + 3)), 1e-7);
        }
        assertTrue(wall && dome && rim);
    }

    @Test
    void drawsWallSeamEvenWhenDomesDoNotTouch() {
        Area low = new Area(0, 0, 0, 28);
        for (int x : new int[] { 0, -20, 20 }) {
            Area high = new Area(x, 80, 0, 16);
            var seam = WeatherShieldPulse.surface(low, List.of(high, low))
                .stream()
                .filter(WeatherShieldPulse.Edge::seam)
                .toList();
            assertTrue(!seam.isEmpty());
            for (var edge : seam) {
                var p = edge.a();
                assertEquals(16, Math.hypot(p.x() - x, p.z()), 1e-7);
                assertEquals(28, Math.hypot(p.y(), Math.hypot(p.x(), p.z())), 1e-7);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = { 16, 28, 40, 52, 64, 112, 160, 208, 256 })
    void meshCoversTheDomeWithoutExtendingBelowItsRim(int radius) {
        var edges = WeatherShieldPulse.mesh(radius);
        var rim = edges.stream()
            .filter(WeatherShieldPulse.Edge::rim)
            .toList();
        assertTrue(rim.size() >= 2 * Math.PI * radius);
        for (int i = 0; i < rim.size(); i++) {
            assertEquals(
                rim.get(i)
                    .b(),
                rim.get((i + 1) % rim.size())
                    .a());
        }
        var unique = new HashSet<WeatherShieldPulse.Edge>();
        var degrees = new HashMap<WeatherShieldPulse.Point, Integer>();
        double lowest = radius;
        double highest = 0;
        for (var edge : edges) {
            assertTrue(unique.add(edge));
            assertTrue(edge.latitude() >= 0 && edge.latitude() <= 1);
            for (var point : new WeatherShieldPulse.Point[] { edge.a(), edge.b() }) {
                degrees.merge(point, 1, Integer::sum);
                assertTrue(point.y() >= 0);
                assertEquals(
                    radius * radius,
                    point.x() * point.x() + point.y() * point.y() + point.z() * point.z(),
                    1e-7);
                lowest = Math.min(lowest, point.y());
                highest = Math.max(highest, point.y());
            }
        }
        assertEquals(0, lowest, 1e-7);
        assertTrue(highest > radius * 0.98);
        degrees.forEach((point, degree) -> { if (point.y() > 0) assertEquals(3, degree.intValue()); });
        double apex = highest;
        assertEquals(
            5,
            edges.stream()
                .filter(
                    edge -> apex - edge.a()
                        .y() < 1e-7 && apex
                            - edge.b()
                                .y()
                            < 1e-7)
                .count());
    }
}
