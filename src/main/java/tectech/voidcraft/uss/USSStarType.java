package tectech.voidcraft.uss;

/**
 * Star class of an ignited Unstable Solar System.
 *
 * <p>
 * The star class is provided by the <strong>ignition item</strong> through the controller in the controller slot. The
 * spacetime tier does not provide the class. The tier still scales rendering size and the miner ore band. The type
 * drives the lifespan table ({@link USSConstants#lifespanForType}) and what a Starlifter can mine.
 *
 * <p>
 * Sixteen classes are in ignition order, and the controller item meta is the ordinal. Each class has colors, a size
 * range, materials, and an evolution target in the catalog ({@link USSStarCatalog}).
 *
 * @see USSStarCatalog
 * @see USSConstants
 */
public enum USSStarType {

    RED_DWARF,
    YELLOW_DWARF,
    RED_GIANT,
    WHITE_DWARF,
    BLACK_DWARF,
    BLUE_GIANT,
    RED_SUPERGIANT,
    SUPERNOVA,
    BLACK_HOLE,
    QUASI_STAR,
    BLUE_SUPERGIANT,
    HYPERNOVA,
    NEUTRON_STAR,
    MAGNETAR,
    GRAVASTAR,
    QUARK_STAR;

    /**
     * @return this star class as a language key for info-data display.
     */
    public String getLangKey() {
        return "tt.voidcraft_uss.star." + name().toLowerCase();
    }
}
