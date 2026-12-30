package tectech.voidcraft.uss;

/**
 * Computes a triangle-shell mesh from a radius and triangle edge.
 *
 * <p>
 * The server and client use the same pure calculation. Each triangle represents one structure unit of build capacity.
 */
public final class USSInfraShell {

    private USSInfraShell() {
        throw new AssertionError("Utility holder");
    }

    /**
     * Computes latitude rows from the sphere radius and triangle edge.
     *
     * <p>
     * The row height is sqrt(3) / 2 times the edge. At least two rows are used.
     */
    public static int rowCount(float radius, float edge) {
        final float rowHeight = (float) Math.sqrt(3) * 0.5f * edge;
        return Math.max(2, (int) Math.round((float) Math.PI * radius / rowHeight));
    }

    /**
     * Computes longitude segments for one latitude row with a minimum of six.
     */
    public static int rowSegments(float radius, int row, int rows, float edge) {
        final float mid = -((float) Math.PI / 2f) + (float) Math.PI * (row + 0.5f) / rows;
        final int segments = (int) Math.round(2f * (float) Math.PI * radius * (float) Math.cos(mid) / edge);
        return Math.max(6, segments);
    }

    /**
     * Returns emitted triangles for one row.
     *
     * <p>
     * Interior rows have two triangles per segment. Pole rows have one because the twin triangle is dropped.
     */
    public static int rowTriangles(int segments, int row, int rows) {
        if (rows > 2 && row > 0 && row < rows - 1) {
            return 2 * segments;
        }
        return segments;
    }

    /**
     * Computes the full triangle count for a radius and edge.
     */
    public static long triangleCount(float radius, float edge) {
        final int rows = rowCount(radius, edge);
        long total = 0L;
        for (int row = 0; row < rows; row++) {
            total += rowTriangles(rowSegments(radius, row, rows, edge), row, rows);
        }
        return total;
    }
}
