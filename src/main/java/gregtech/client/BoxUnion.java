package gregtech.client;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Outer surface of a set of overlapping boxes.
 * Boxes, faces and edges are all {minX, minY, minZ, maxX, maxY, maxZ}, flat along the axes they don't extend in.
 */
// ponytail: grid is O(n^3) in box count, rebuilt only on change. Group overlapping boxes first if that gets slow.
final class BoxUnion {

    /** Side faces only, no top or bottom */
    final List<double[]> faces = new ArrayList<>();
    final List<double[]> edges = new ArrayList<>();

    /** Sorted distinct box bounds per axis */
    private final double[][] bounds = new double[3][];
    /** Cell i lies between bounds i - 1 and i, so the outermost cells are always empty */
    private final boolean[][][] filled;

    BoxUnion(List<double[]> boxes) {
        for (int axis = 0; axis < 3; axis++) {
            final int a = axis;
            bounds[a] = boxes.stream()
                .flatMapToDouble(
                    box -> IntStream.of(a, a + 3)
                        .mapToDouble(i -> box[i]))
                .sorted()
                .distinct()
                .toArray();
        }
        filled = new boolean[bounds[0].length + 1][bounds[1].length + 1][bounds[2].length + 1];
        for (double[] box : boxes) fill(box);

        for (int axis = 0; axis < 3; axis++) {
            if (axis != 1) addFaces(axis);
            addEdges(axis);
        }
    }

    private void fill(double[] box) {
        for (int x = 1; x < bounds[0].length; x++) {
            if (!covers(box, 0, x)) continue;
            for (int y = 1; y < bounds[1].length; y++) {
                if (!covers(box, 1, y)) continue;
                for (int z = 1; z < bounds[2].length; z++) {
                    if (covers(box, 2, z)) filled[x][y][z] = true;
                }
            }
        }
    }

    private boolean covers(double[] box, int axis, int cell) {
        return box[axis] <= bounds[axis][cell - 1] && bounds[axis][cell] <= box[axis + 3];
    }

    /** Cell lookup with the coordinates given in the order axis, axis + 1, axis + 2 */
    private boolean isFilled(int axis, int a, int u, int v) {
        return switch (axis) {
            case 0 -> filled[a][u][v];
            case 1 -> filled[v][a][u];
            default -> filled[u][v][a];
        };
    }

    /** Faces normal to the axis, where a filled cell meets an empty one */
    private void addFaces(int axis) {
        final int uAxis = (axis + 1) % 3;
        final int vAxis = (axis + 2) % 3;
        for (int a = 0; a < bounds[axis].length; a++) {
            for (int u = 1; u < bounds[uAxis].length; u++) {
                int start = 0;
                for (int v = 1; v <= bounds[vAxis].length; v++) {
                    boolean isFace = isFilled(axis, a, u, v) != isFilled(axis, a + 1, u, v);
                    if (isFace && start == 0) start = v;
                    if (isFace || start == 0) continue;
                    faces.add(span(axis, a, a, u - 1, u, start - 1, v - 1));
                    start = 0;
                }
            }
        }
    }

    /** Edges along the axis, skipping lines in the middle of a flat face */
    private void addEdges(int axis) {
        final int uAxis = (axis + 1) % 3;
        final int vAxis = (axis + 2) % 3;
        for (int u = 0; u < bounds[uAxis].length; u++) {
            for (int v = 0; v < bounds[vAxis].length; v++) {
                int start = 0;
                for (int a = 1; a <= bounds[axis].length; a++) {
                    boolean isEdge = isEdge(axis, a, u, v);
                    if (isEdge && start == 0) start = a;
                    if (isEdge || start == 0) continue;
                    edges.add(span(axis, start - 1, a - 1, u, u, v, v));
                    start = 0;
                }
            }
        }
    }

    private boolean isEdge(int axis, int a, int u, int v) {
        boolean c00 = isFilled(axis, a, u, v);
        boolean c01 = isFilled(axis, a, u, v + 1);
        boolean c10 = isFilled(axis, a, u + 1, v);
        boolean c11 = isFilled(axis, a, u + 1, v + 1);
        return (c00 != c01 || c10 != c11) && (c00 != c10 || c01 != c11);
    }

    private double[] span(int axis, int a0, int a1, int u0, int u1, int v0, int v1) {
        final int uAxis = (axis + 1) % 3;
        final int vAxis = (axis + 2) % 3;
        double[] span = new double[6];
        span[axis] = bounds[axis][a0];
        span[axis + 3] = bounds[axis][a1];
        span[uAxis] = bounds[uAxis][u0];
        span[uAxis + 3] = bounds[uAxis][u1];
        span[vAxis] = bounds[vAxis][v0];
        span[vAxis + 3] = bounds[vAxis][v1];
        return span;
    }
}
