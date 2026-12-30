package tectech.voidcraft.machine;

/**
 * The Dimensional Gateway has three size tiers and uses plain Java so the layout is testable on a bare JVM.
 *
 * <p>
 * Each tier is a box with a square opening and a frame around the outer face. The opening is an air shaft that runs to
 * a solid back plate. Shaft walls provide hatch slots. The controller is in the frame below the opening, and the back
 * plate docks against a free face of the Eye of Harmony.
 *
 * <p>
 * The ship cross-section is limited by the opening through {@link #shipStep}. Transit speed is increased by extra
 * headroom through {@link #transitBoost}.
 *
 * <p>
 * Shapes are {@code [depth][row]} strings without a transpose. Row 0 is at the top, and depth 0 is at the outer face.
 * {@link #FRAME} marks the outer frame. {@link #WALL} marks shaft walls with hatch slots. {@link #BACK} marks the back
 * plate. {@link #OPEN} marks an air shaft. {@code ~} marks the controller.
 */
public final class GatewayLayout {

    public static final int TIERS = 3;

    public static final char FRAME = 'F';
    public static final char WALL = 'C';
    public static final char BACK = 'A';
    public static final char OPEN = '-';

    private GatewayLayout() {}

    /** The square opening side length is returned as 1, 3, or 5. */
    public static int aperture(int tier) {
        return 2 * tier - 1;
    }

    /** The square outer face side length is returned as 3, 5, or 7. */
    public static int face(int tier) {
        return aperture(tier) + 2;
    }

    /** The box depth from the outer face to the back plate is returned as 3, 4, or 5. */
    public static int depth(int tier) {
        return tier + 2;
    }

    /** The controller column is the horizontal structure offset. */
    public static int controllerColumn(int tier) {
        return face(tier) / 2;
    }

    /** The controller row is the vertical structure offset and is the bottom row. */
    public static int controllerRow(int tier) {
        return face(tier) - 1;
    }

    /** The opening center is the tier number of blocks above the controller. */
    public static int openingAbove(int tier) {
        return controllerRow(tier) - face(tier) / 2;
    }

    /** The piece name is formed from the tier. */
    public static String piece(int tier) {
        return "tier" + tier;
    }

    /** The tier shape is returned as {@code [depth][row]} strings. */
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
     * The smallest gateway tier that fits a ship is selected from the blueprint width and height, with the nose along
     * the depth.
     *
     * @return the matching tier, or an overflow value for an oversized ship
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
     * The transit speed multiplier is doubled for each size step of headroom. The multiplier applies to legs that enter
     * and leave the system.
     *
     * @return the multiplier for the available headroom
     */
    public static int transitBoost(int gatewayTier, int width, int height) {
        final int headroom = gatewayTier - shipStep(width, height);
        return headroom <= 0 ? 1 : 1 << headroom;
    }
}
