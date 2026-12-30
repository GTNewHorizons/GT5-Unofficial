package tectech.voidcraft.multiblock;

/**
 * Defines the Mining Array shape as plain cell data.
 *
 * <p>
 * The shape is indexed as {@code shape[y][z]}. Each row string is one depth slice in a vertical layer. The characters
 * run from left to right along the x axis. {@code A} is the plain casing, {@code B} is the accent panel, and {@code ~}
 * is the controller anchor.
 *
 * <p>
 * The shape is three cells wide, three cells tall, and two cells deep. It contains 18 cells: one controller, nine plain
 * casings, and eight accent panels.
 */
public final class MiningArrayStructure {

    public static final String[][] RAW_SHAPE = { { "BBB", "AAA" }, { "B~B", "AAA" }, { "BBB", "AAA" } };

    /** Total structure cell count (every shape character, anchor included): 1 controller + 17 casings. */
    public static final int EXPECTED_CELLS = countCells(RAW_SHAPE);

    private MiningArrayStructure() {}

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
     * @param element the element character to count ('A', 'B', or '~')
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
     * Returns the anchor offset as (x, y, z).
     *
     * @throws IllegalStateException when the shape does not have an anchor or has multiple anchors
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
