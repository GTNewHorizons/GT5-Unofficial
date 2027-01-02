package tectech.voidcraft.uss;

import gregtech.api.enums.Materials;

/**
 * The display color of a USS planet is the average RGB of three ore materials from the GT material registry, stored as
 * an opaque ARGB integer.
 *
 * <p>
 * USS planets render as textured cubes of their IORE dimension-display blocks through
 * {@code EOHRenderingUtils#renderUSSOrbits}. The texture is selected by the planet type. The fallback tint is a tinted
 * sphere used when a dimension key cannot resolve to a registered block because a mod is absent or renamed. The
 * fallback tint is linked to the ore materials of each planet, so a copper-ore planet has a copper tint.
 *
 * <p>
 * The color data is bare-JVM safe because the {@link Materials} enum is plain registry data. Only {@code Fluid} and
 * {@code FluidStack} construction is unsafe in a bare JVM.
 */
public final class USSPlanetColor {

    private USSPlanetColor() {
        throw new AssertionError("Static helpers");
    }

    /**
     * @param definition a registered planet definition (null → white fallback)
     * @return opaque ARGB with alpha 0xFF. White ({@code 0xFFFFFFFF}) is the fallback when the definition is null or
     *         the ore materials have invalid colors
     */
    public static int colorFor(USSPlanetDefinition definition) {
        if (definition == null) {
            return 0xFFFFFFFF;
        }
        int r = 0;
        int g = 0;
        int b = 0;
        int n = 0;
        for (USSPlanetOre ore : definition.getOres()) {
            Materials m = ore.getOreType();
            if (m == null || m == Materials._NULL) {
                continue;
            }
            short[] rgba = m.getRGBA();
            if (rgba == null || rgba.length < 3) {
                continue;
            }
            r += rgba[0] & 0xFF;
            g += rgba[1] & 0xFF;
            b += rgba[2] & 0xFF;
            n++;
        }
        if (n == 0) {
            return 0xFFFFFFFF;
        }
        return 0xFF000000 | (((r / n) & 0xFF) << 16) | (((g / n) & 0xFF) << 8) | ((b / n) & 0xFF);
    }
}
