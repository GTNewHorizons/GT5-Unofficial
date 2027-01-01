package gregtech.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class BoxUnionTest {

    private static final double[] BOX = { 0, 0, 0, 10, 10, 10 };

    private static BoxUnion union(double[]... boxes) {
        return new BoxUnion(Arrays.asList(boxes));
    }

    private static double faceArea(BoxUnion union) {
        return union.faces.stream()
            .mapToDouble(f -> (f[4] - f[1]) * (f[3] - f[0] + f[5] - f[2]))
            .sum();
    }

    private static void assertSurface(double area, int edges, BoxUnion union) {
        assertEquals(area, faceArea(union), "face area");
        assertEquals(edges, union.edges.size(), "edges");
    }

    @Test
    void emptyHasNoSurface() {
        assertSurface(0, 0, union());
    }

    @Test
    void hiddenBoxesAddNothing() {
        assertSurface(400, 12, union(BOX));
        assertSurface(400, 12, union(BOX, BOX));
        assertSurface(400, 12, union(BOX, new double[] { 2, 2, 2, 8, 8, 8 }));
    }

    @Test
    void separateBoxesStaySeparate() {
        assertSurface(800, 24, union(BOX, new double[] { 20, 20, 20, 30, 30, 30 }));
    }

    @Test
    void touchingBoxesShareNoWallOrSeam() {
        BoxUnion union = union(BOX, new double[] { 10, 0, 0, 20, 10, 10 });
        assertEquals(12, union.edges.size());
        assertTrue(
            union.faces.stream()
                .noneMatch(f -> f[0] == 10 && f[3] == 10));
    }

    @Test
    void cornerOverlapIsOneEightSidedPrism() {
        // 8 corners in plan: 8 vertical edges, 8 on top, 8 on the bottom
        assertEquals(24, union(BOX, new double[] { 5, 0, 5, 15, 10, 15 }).edges.size());
    }

    @Test
    void facesMatchBruteForce() {
        Random random = new Random(1);
        for (int run = 0; run < 50; run++) {
            List<double[]> boxes = new ArrayList<>();
            boolean[][][] solid = new boolean[14][14][14];
            for (int i = 0; i < 5; i++) {
                int x = 1 + random.nextInt(7), y = 1 + random.nextInt(7), z = 1 + random.nextInt(7);
                int size = 1 + random.nextInt(5);
                boxes.add(new double[] { x, y, z, x + size, y + size, z + size });
                for (int a = x; a < x + size; a++)
                    for (int b = y; b < y + size; b++) for (int c = z; c < z + size; c++) solid[a][b][c] = true;
            }
            int expected = 0;
            for (int a = 0; a < 13; a++) for (int b = 0; b < 13; b++) for (int c = 0; c < 13; c++) {
                if (solid[a][b][c] != solid[a + 1][b][c]) expected++;
                if (solid[a][b][c] != solid[a][b][c + 1]) expected++;
            }
            assertEquals(expected, faceArea(new BoxUnion(boxes)), "run " + run);
        }
    }
}
