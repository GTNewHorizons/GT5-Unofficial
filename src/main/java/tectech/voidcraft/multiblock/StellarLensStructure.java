package tectech.voidcraft.multiblock;

/**
 * {@link StellarLensStructure} defines the Stellar Lens structure as plain shape data for bare-JVM tests. The shape is
 * indexed as {@code shape[y][z]}. The y axis is oriented from bottom to top. The z axis is oriented from front to back.
 * Each string is oriented along x from left to right. {@code A} is the plain casing block, and {@code ~} is the
 * controller anchor at bottom center. The structure is 7 blocks wide. The structure is 12 blocks tall. The structure is
 * 7 blocks deep. The structure contains 588 cells. One cell is the controller, and 587 cells are casings. The structure
 * is world-only and built in-world around a star. Blueprints containing the structure are rejected by assemblers. The
 * structure is a passive visual around the star.
 */
public final class StellarLensStructure {

    public static final String[][] RAW_SHAPE = {
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAA~AAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" },
        { "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA", "AAAAAAA" } };

    /** The expected cell count includes every shape character and the anchor. */
    public static final int EXPECTED_CELLS = countCells(RAW_SHAPE);

    /**
     * The {@code ~} anchor is at the bottom center. The anchor offset is x 3, y 0, z 3.
     */
    public static final int[] ANCHOR = findAnchor(RAW_SHAPE);

    private StellarLensStructure() {}

    /**
     * Returns the total cell count of a shape. Every shape character and the anchor are included.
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
     * Returns the anchor offset as x, y, z. The x axis is oriented from left to right. The y axis is oriented from
     * bottom to top. The z axis is oriented from front to back.
     *
     * @throws IllegalStateException if the shape has zero or multiple anchors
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
