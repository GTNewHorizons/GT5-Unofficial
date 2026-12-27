package tectech.voidcraft.uss;

/**
 * Where a module docks on the Eye of Harmony (plain Java, testable on the bare JVM).
 *
 * <p>
 * The structure is a 65x65x65 sphere with its controller in the middle of the front face. The other five faces are
 * free: each carries the same {@code #}-shaped frame with a 3x3 opening (the "window") at its center, 32 blocks from
 * the sphere's center. A module (a Gateway or a Storage Bay) docks by standing with its back plate against a face,
 * centered on the window: the cell one step behind its back plate, on its center axis, is the window center.
 *
 * <p>
 * From that cell the sphere's center is {@link #HOST_RADIUS} blocks further along the module's back direction, and
 * the Eye of Harmony's controller is {@link #HOST_RADIUS} blocks from the center along one of the six directions — the
 * module checks those six candidates (see {@code VoidcraftModules.findHost}). The front face is not a docking face:
 * its center is the controller itself.
 */
public final class USSModuleDock {

    /** Blocks from the sphere's center to each face plane (and to the controller). */
    public static final int HOST_RADIUS = 32;

    private USSModuleDock() {}

    /**
     * The window cell a module docks on.
     *
     * @param controller the module controller's position
     * @param up         the module's up direction in the world (unit offsets)
     * @param back       the module's back direction in the world (unit offsets, toward the Eye of Harmony)
     * @param upSteps    how far above the controller the module's center axis runs
     * @param depth      the module's depth (the back plate is at depth - 1, the window one step behind it)
     * @return the window cell's position
     */
    public static int[] window(int[] controller, int[] up, int[] back, int upSteps, int depth) {
        return new int[] { controller[0] + up[0] * upSteps + back[0] * depth,
            controller[1] + up[1] * upSteps + back[1] * depth, controller[2] + up[2] * upSteps + back[2] * depth };
    }

    /** @return the sphere's center for a window, {@link #HOST_RADIUS} blocks further along the back direction */
    public static int[] center(int[] window, int[] back) {
        return new int[] { window[0] + back[0] * HOST_RADIUS, window[1] + back[1] * HOST_RADIUS,
            window[2] + back[2] * HOST_RADIUS };
    }

    /**
     * @return the six candidate controller positions around a center, {@link #HOST_RADIUS} blocks along each axis
     *         direction (+x, -x, +y, -y, +z, -z)
     */
    public static int[][] controllerCandidates(int[] center) {
        final int r = HOST_RADIUS;
        return new int[][] { { center[0] + r, center[1], center[2] }, { center[0] - r, center[1], center[2] },
            { center[0], center[1] + r, center[2] }, { center[0], center[1] - r, center[2] },
            { center[0], center[1], center[2] + r }, { center[0], center[1], center[2] - r } };
    }
}
