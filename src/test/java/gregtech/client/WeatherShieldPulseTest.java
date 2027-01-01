package gregtech.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import gregtech.api.util.WeatherShieldField.Area;
import gregtech.client.WeatherShieldRain.Span;

class WeatherShieldPulseTest {

    private final WeatherShieldPulse.Renderer renderer = new WeatherShieldPulse.Renderer();

    @Test
    void rainResumesBelowAndBetweenMergedSpheres() {
        var spans = new ArrayList<Span>();
        var low = new Area(0, 40, 0, 16);
        var overlap = new Area(0, 50, 0, 16);
        var high = new Area(0, 100, 0, 16);
        for (var areas : List.of(List.of(high, low, overlap), List.of(overlap, low, high))) {
            WeatherShieldRain.gaps(areas, 0, 0, 20, 150, spans);
            assertEquals(List.of(new Span(20, 24.5), new Span(66.5, 84.5)), spans);
            WeatherShieldRain.gaps(areas, 0, 0, 45, 75, spans);
            assertEquals(List.of(new Span(66.5, 75)), spans);
            WeatherShieldRain.gaps(areas, 0, 0, 45, 60, spans);
            assertTrue(spans.isEmpty());
            WeatherShieldRain.gaps(areas, 16, 0, 20, 150, spans);
            assertTrue(spans.isEmpty());
        }
    }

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
        var a = renderer.surface(left, areas);
        var b = renderer.surface(right, areas);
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
    void hidesCoveredSpheresAndRestoresThemWhenDisabled() {
        Area small = new Area(0, 0, 0, 16);
        for (Area cover : List.of(new Area(5, 0, 0, 28), new Area(0, 8, 0, 28))) {
            assertTrue(
                renderer.surface(small, List.of(small, cover))
                    .isEmpty());
        }
        assertEquals(WeatherShieldPulse.mesh(16), renderer.surface(small, List.of(small, new Area(5, 0, 0, 0, 16))));
    }

    @Test
    void thirdShieldClipsTheSeamInEitherOrder() {
        Area a = new Area(0, 0, 0, 16), b = new Area(16, 0, 0, 16), top = new Area(8, 0, 12, 16);
        for (var areas : List.of(List.of(a, b, top), List.of(top, b, a))) {
            var edges = renderer.surface(a, areas);
            boolean left = false, right = false;
            for (var edge : edges) {
                if (!edge.seam()) continue;
                for (var point : List.of(edge.a(), edge.b())) {
                    double plane = 8 * point.x() + 12 * point.z();
                    assertTrue(point.x() <= 8 + 1e-7);
                    assertTrue(plane <= 104 + 1e-7);
                    left |= Math.abs(point.x() - 8) < 1e-7 && plane < 103;
                    right |= Math.abs(plane - 104) < 1e-7 && point.x() < 7;
                }
            }
            assertTrue(left && right);
        }
    }

    @Test
    void tiltedSeamLiesOnBothSpheres() {
        var a = new Area(0, 0, 0, 28);
        var b = new Area(20, 6, -3, 16);
        var seam = renderer.surface(a, List.of(a, b))
            .stream()
            .filter(WeatherShieldPulse.Edge::seam)
            .toList();
        assertTrue(
            seam.stream()
                .anyMatch(
                    e -> e.a()
                        .y() < 0));
        assertTrue(
            seam.stream()
                .anyMatch(
                    e -> e.a()
                        .y() > 0));
        for (var e : seam) {
            var p = e.a();
            assertEquals(28, Math.hypot(p.y(), Math.hypot(p.x(), p.z())), 1e-7);
            assertEquals(16, Math.hypot(p.y() - 6, Math.hypot(p.x() - 20, p.z() + 3)), 1e-7);
        }
    }

    @Test
    void verticallySeparatedSpheresDoNotClip() {
        var a = new Area(0, 0, 0, 28);
        assertEquals(WeatherShieldPulse.mesh(28), renderer.surface(a, List.of(a, new Area(0, 80, 0, 16))));
    }

    @ParameterizedTest
    @ValueSource(ints = { 16, 28, 40, 52, 64, 112, 160, 208, 256 })
    void meshCoversBothHemispheres(int radius) {
        var edges = WeatherShieldPulse.mesh(radius);
        var unique = new HashSet<WeatherShieldPulse.Edge>();
        var degrees = new HashMap<WeatherShieldPulse.Point, Integer>();
        double lowest = radius;
        double highest = 0;
        for (var edge : edges) {
            assertTrue(unique.add(edge));
            assertTrue(edge.latitude() >= 0 && edge.latitude() <= 1);
            for (var point : new WeatherShieldPulse.Point[] { edge.a(), edge.b() }) {
                degrees.merge(point, 1, Integer::sum);
                assertEquals(
                    radius * radius,
                    point.x() * point.x() + point.y() * point.y() + point.z() * point.z(),
                    1e-7);
                lowest = Math.min(lowest, point.y());
                highest = Math.max(highest, point.y());
            }
        }
        assertEquals(-highest, lowest, 1e-7);
        assertTrue(highest > radius * 0.98);
        degrees.forEach((point, degree) -> { assertEquals(3, degree.intValue()); });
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
