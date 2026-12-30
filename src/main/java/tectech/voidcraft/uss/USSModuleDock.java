package tectech.voidcraft.uss;

/** Module dock cells use a 65 by 65 by 65 sphere with the controller on the front face. */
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
     * @param depth      the module's depth. The window is one step behind the back plate at depth - 1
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
