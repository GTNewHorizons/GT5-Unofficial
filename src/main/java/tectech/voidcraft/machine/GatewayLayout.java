package tectech.voidcraft.machine;

/**
 * The Dimensional Gateway's three size tiers (plain Java, testable on the bare JVM).
 *
 * <p>
 * Each tier is a box whose outer face is a frame around a square opening: 1x1 at tier 1, 3x3 at tier 2, 5x5 at tier
 * 3. The opening runs back through the box as an open shaft (air) to a solid back plate; the shaft's walls take the
 * hatches. The controller sits in the frame directly below the opening. The back plate docks against one of the Eye of
 * Harmony's free faces.
 *
 * <pre>
 * tier  opening  outer face  depth
 *  1     1x1       3x3        3
 *  2     3x3       5x5        4
 *  3     5x5       7x7        5
 * </pre>
 *
 * <p>
 * The opening caps the cross-section of the ships that fit through ({@link #shipStep}), and a ship with room to spare
 * transits faster ({@link #transitBoost}).
 *
 * <p>
 * Shapes are {@code [depth][row]} strings over columns (row 0 at the top, depth 0 at the outer face), the
 * structurelib layout without a transpose. Characters: {@link #FRAME} the outer frame, {@link #WALL} the shaft walls
 * (hatch slots), {@link #BACK} the back plate, {@link #OPEN} the open shaft (must be air), {@code ~} the controller.
 */
public final class GatewayLayout {

    public static final int TIERS = 3;

    public static final char FRAME = 'F';
    public static final char WALL = 'C';
    public static final char BACK = 'A';
    public static final char OPEN = '-';

    private GatewayLayout() {}

    /** @return the side of the square opening: 1, 3 or 5 */
    public static int aperture(int tier) {
        return 2 * tier - 1;
    }

    /** @return the side of the square outer face: 3, 5 or 7 */
    public static int face(int tier) {
        return aperture(tier) + 2;
    }

    /** @return the box depth, outer face to back plate: 3, 4 or 5 */
    public static int depth(int tier) {
        return tier + 2;
    }

    /** @return the controller's column in the shape (the horizontal structure offset) */
    public static int controllerColumn(int tier) {
        return face(tier) / 2;
    }

    /** @return the controller's row in the shape (the vertical structure offset): the bottom row */
    public static int controllerRow(int tier) {
        return face(tier) - 1;
    }

    /** @return how many blocks above the controller the opening's center is (= the tier) */
    public static int openingAbove(int tier) {
        return controllerRow(tier) - face(tier) / 2;
    }

    /** @return the piece name of the tier */
    public static String piece(int tier) {
        return "tier" + tier;
    }

    /** @return the tier's shape ({@code [depth][row]} strings, see the class comment) */
    public static String[][] shape(int tier) {
        final int f = face(tier);
        final int d = depth(tier);
        final int lo = 1;
        final int hi = f - 2;
        final String[][] shape = new String[d][f];
        for (int a = 0; a < d; a++) {
            for (int b = 0; b < f; b++) {
                final StringBuilder row = new StringBuilder(f);
                for (int c = 0; c < f; c++) {
                    final boolean opening = b >= lo && b <= hi && c >= lo && c <= hi;
                    char ch;
                    if (a == d - 1) {
                        ch = BACK;
                    } else if (opening) {
                        ch = OPEN;
                    } else if (a == 0) {
                        ch = (b == controllerRow(tier) && c == controllerColumn(tier)) ? '~' : FRAME;
                    } else {
                        ch = WALL;
                    }
                    row.append(ch);
                }
                shape[a][b] = row.toString();
            }
        }
        return shape;
    }

    /**
     * The smallest gateway tier a ship fits through: its cross-section (the blueprint's width x height — the nose
     * points along the depth) against the openings 1, 3 and 5.
     *
     * @return 1..3, or {@link #TIERS} + 1 when no gateway opening fits the ship
     */
    public static int shipStep(int width, int height) {
        final int side = Math.max(width, height);
        for (int tier = 1; tier <= TIERS; tier++) {
            if (side <= aperture(tier)) {
                return tier;
            }
        }
        return TIERS + 1;
    }

    /** @return true when a ship of the given cross-section fits through a gateway of the given tier */
    public static boolean fits(int gatewayTier, int width, int height) {
        return shipStep(width, height) <= gatewayTier;
    }

    /**
     * The transit speed multiplier of a ship through a gateway with room to spare: 2x for each size step of headroom
     * (a 1x1 ship through a 5x5 opening transits 4x faster). Applies to the legs that enter and leave the system.
     *
     * @return 1, 2 or 4 (1 when the ship only just fits, or does not fit)
     */
    public static int transitBoost(int gatewayTier, int width, int height) {
        final int headroom = gatewayTier - shipStep(width, height);
        return headroom <= 0 ? 1 : 1 << headroom;
    }
}
