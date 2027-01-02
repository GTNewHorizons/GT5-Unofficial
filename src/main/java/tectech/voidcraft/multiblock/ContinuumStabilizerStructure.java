package tectech.voidcraft.multiblock;

/**
 * Plain shape data for the Continuum Stabilizer structure.
 *
 * <p>
 * The shape data uses plain strings, so cell-count and anchor invariants are testable in a bare JVM.
 *
 * <p>
 * The shape is authored as {@code shape[y][z]}. Each row string is one vertical layer from bottom to top. Each string
 * is one depth slice from front to back. The string characters run left to right on the x axis. {@code A} is the plain
 * casing block and {@code ~} is the controller anchor at the bottom center.
 *
 * <p>
 * The structure is 5 wide, 7 tall, and 5 deep. The 175 cells comprise 1 controller and 174 casings. The Continuum
 * Stabilizer is a world-only structure around a star, and assemblers reject blueprints that contain the structure. The
 * structure binds to a single ripple point.
 */
public final class ContinuumStabilizerStructure {

    public static final String[][] RAW_SHAPE = { { "AAAAA", "AAAAA", "AA~AA", "AAAAA", "AAAAA" },
        { "AAAAA", "AAAAA", "AAAAA", "AAAAA", "AAAAA" }, { "AAAAA", "AAAAA", "AAAAA", "AAAAA", "AAAAA" },
        { "AAAAA", "AAAAA", "AAAAA", "AAAAA", "AAAAA" }, { "AAAAA", "AAAAA", "AAAAA", "AAAAA", "AAAAA" },
        { "AAAAA", "AAAAA", "AAAAA", "AAAAA", "AAAAA" }, { "AAAAA", "AAAAA", "AAAAA", "AAAAA", "AAAAA" } };

    /** The expected cell count includes the controller and all casings. */
    public static final int EXPECTED_CELLS = countCells(RAW_SHAPE);

    /** The anchor offset is the bottom-center cell position, x 2, y 0, z 2. */
    public static final int[] ANCHOR = findAnchor(RAW_SHAPE);

    private ContinuumStabilizerStructure() {}

    /**
     * @return the total cell count of a shape (every character of every slice, including the anchor)
     */
    public static int countCells(String[][] shape) {
        int count = 0;
        for (String[] layer : shape) {
            for (String slice : layer) {
                count += slice.length();
            }
        }
        return count;
    }

    /**
     * @param element the element character to count ('A' or '~')
     * @return the number of cells of that element in the shape
     */
    public static int countCells(char element, String[][] shape) {
        int count = 0;
        for (String[] layer : shape) {
            for (String slice : layer) {
                for (int i = 0; i < slice.length(); i++) {
                    if (slice.charAt(i) == element) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /**
     * The method returns the anchor offset as x, y, z from the machine position.
     *
     * <p>
     * The x axis runs left to right, the y axis runs bottom to top, and the z axis runs front to back.
     *
     * @throws IllegalStateException when the shape does not have exactly one anchor
     */
    public static int[] findAnchor(String[][] shape) {
        int[] anchor = null;
        for (int y = 0; y < shape.length; y++) {
            for (int z = 0; z < shape[y].length; z++) {
                String slice = shape[y][z];
                for (int x = 0; x < slice.length(); x++) {
                    if (slice.charAt(x) == '~') {
                        if (anchor != null) {
                            throw new IllegalStateException("Multiple anchors in shape");
                        }
                        anchor = new int[] { x, y, z };
                    }
                }
            }
        }
        if (anchor == null) {
            throw new IllegalStateException("No anchor in shape");
        }
        return anchor;
    }
}
