package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import gregtech.api.enums.Materials;

/**
 * Mineable bodies and their ore materials are defined by the fixed planet-type catalog for Voidcraft stars.
 *
 * <p>
 * Each planet type has three ore materials that a Miner harvests as dust, plus universal stone dust. The available
 * planet types are selected by the star type. Each {@link USSStarType} has a pool of four types, and the pools are
 * pairwise disjoint, so a system's mineable set stays within the star element family.
 *
 * <p>
 * Yellow dwarf stars have common early elements, white dwarfs have dense mid elements, and blue giant stars have rare
 * and exotic heavy elements. All catalog materials are distinct and resolve through the GT material registry.
 *
 * <p>
 * The {@link #visual} field is the IORE dimension abbreviation for the {@code gtneioreplugin.ModBlocks} key of the
 * dimension-display block used as the planet hologram. The block is drawn as-is by the legacy EoH renderer, keeping the
 * planet look consistent with the legacy EoH.
 *
 * <p>
 * The catalog is pure data and is unit-testable in a bare JVM through {@link gregtech.api.enums.Materials#getName()}
 * and {@link gregtech.api.enums.Materials#get(String)}.
 */
public enum USSPlanetType {

    // Main sequence: young star and common elements.
    ROCKY_WORLD(0, "rocky_world", Materials.Copper, Materials.Iron, Materials.Tin, "Ma"),
    OCEAN_WORLD(1, "ocean_world", Materials.Nickel, Materials.Zinc, Materials.Magnesium, "Eu"),
    FOREST_WORLD(2, "forest_world", Materials.Aluminium, Materials.Boron, Materials.Silicon, "Eg"),
    MOON_WORLD(3, "moon_world", Materials.Lithium, Materials.Lead, Materials.Silver, "Mo"),

    // White dwarf: ancient dense remnant and dense mid elements.
    DENSE_WORLD(4, "dense_world", Materials.Osmium, Materials.Yttrium, Materials.Platinum, "Ce"),
    CRYSTAL_WORLD(5, "crystal_world", Materials.Tantalum, Materials.Molybdenum, Materials.Scandium, "Tr"),
    VOLCANIC_WORLD(6, "volcanic_world", Materials.Tungsten, Materials.Cobalt, Materials.Bismuth, "Io"),
    METALLIC_WORLD(7, "metallic_world", Materials.Niobium, Materials.Titanium, Materials.Vanadium, "Ph"),

    // Blue Giant: giant star and rare or exotic heavy elements.
    GAS_GIANT(8, "gas_giant", Materials.Uranium, Materials.Mercury, Materials.Phosphorus, "Ve"),
    RARE_EARTH_WORLD(9, "rare_earth_world", Materials.Indium, Materials.Neodymium, Materials.Tellurium, "Ga"),
    GOLD_WORLD(10, "gold_world", Materials.Gold, Materials.Palladium, Materials.Iridium, "As"),
    HEAVY_WORLD(11, "heavy_world", Materials.Rubidium, Materials.Caesium, Materials.Sulfur, "Ra");

    /** Stable numeric id in catalog order. */
    public final int id;

    /** Lang key for the human-readable name in the en and ru lang files. */
    public final String langKey;

    /** The three ore materials harvested by a Miner from a planet of this type, in display order. */
    public final Materials[] materials;

    /** The IORE dimension abbreviation is the key of the dimension-display block used as the planet hologram. */
    public final String visual;

    /** The star type whose pool this planet type belongs to. */
    public final USSStarType starType;

    USSPlanetType(int id, String key, Materials first, Materials second, Materials third, String visual) {
        this.id = id;
        this.langKey = "tt.voidcraft_uss.planet." + key;
        this.materials = new Materials[] { first, second, third };
        this.visual = visual;
        // Catalog grouping (declaration order): ids 0–3 yellow dwarf, 4–7 white dwarf, 8–11 blue giant.
        this.starType = id < 4 ? USSStarType.YELLOW_DWARF : id < 8 ? USSStarType.WHITE_DWARF : USSStarType.BLUE_GIANT;
    }

    private static final Map<USSStarType, List<USSPlanetType>> POOLS = new EnumMap<>(USSStarType.class);

    static {
        for (USSStarType starType : USSStarType.values()) {
            List<USSPlanetType> pool = new ArrayList<>();
            for (USSPlanetType type : values()) {
                if (type.starType == starType) {
                    pool.add(type);
                }
            }
            POOLS.put(starType, Collections.unmodifiableList(pool));
        }
    }

    /**
     * @return the human-readable lang key of this planet type (e.g. {@code tt.voidcraft_uss.planet.rocky_world}).
     */
    public String getLangKey() {
        return langKey;
    }

    /**
     * @return the three ore materials for this planet type, with a nonnull array and class Javadoc details
     */
    public Materials[] getMaterials() {
        return materials;
    }

    /**
     * @return the IORE dimension abbreviation of the hologram block (see class javadoc).
     */
    public String getVisual() {
        return visual;
    }

    /**
     * @return the spawn pool star type
     */
    public USSStarType getStarType() {
        return starType;
    }

    /**
     * @return all planet types in catalog order (12 entries).
     */
    public static List<USSPlanetType> all() {
        List<USSPlanetType> all = new ArrayList<>();
        for (USSPlanetType type : values()) {
            all.add(type);
        }
        return all;
    }

    /**
     * A planet type is looked up by stable id.
     *
     * @param id the stable catalog id
     * @return the type with that id, or null for an out-of-range id
     */
    public static USSPlanetType byId(int id) {
        for (USSPlanetType type : values()) {
            if (type.id == id) {
                return type;
            }
        }
        return null;
    }

    /**
     * The spawn pool for a star type is a list of four planet types for system generation.
     *
     * @param starType the star type, with null selecting {@link USSStarType#YELLOW_DWARF}
     * @return the pool in catalog order with four entries
     */
    public static List<USSPlanetType> pool(USSStarType starType) {
        if (starType == null) {
            starType = USSStarType.YELLOW_DWARF;
        }
        return POOLS.get(starType);
    }
}
