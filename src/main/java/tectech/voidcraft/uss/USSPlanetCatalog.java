package tectech.voidcraft.uss;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import gregtech.api.enums.Materials;

/**
 * The Voidcraft planet catalog registers 45 bundled planet textures in {@link USSPlanetRegistry}.
 *
 * <p>
 * Each planet uses a bundled texture and a size tier from tiny 8× to huge 32×. A planet is a gas giant or a rocky
 * world. Hologram scale varies by up to 10% from the tier base. Gas giants have a 50% ring chance, normal and larger
 * non-giants have 10%, and tiny and small worlds have 0%.
 *
 * <p>
 * Planets may orbit any star class. Ore sets are placeholders with three materials each and will be rebalanced in game
 * design.
 *
 * <p>
 * Each planet has an <strong>orbit band</strong> for the spawn region. The near band contains hot and inner rocky
 * worlds. The medium band contains habitable and mid worlds. The far band contains gas giants and heavy worlds. Band
 * slot counts are the maximum number of planets of that band in a system.
 *
 * <p>
 * Call {@link #registerAll()} once to populate the registry. The catalog uses only plain data and is testable in a bare
 * JVM.
 */
public final class USSPlanetCatalog {

    public static final long DEFAULT_ORE_AMOUNT = 100L;

    public static final double DEFAULT_ORE_WEIGHT = 1.0;

    private static final List<USSStarType> ALL_STARS = Arrays.asList(USSStarType.values());

    private static boolean registered;

    private USSPlanetCatalog() {
        throw new AssertionError("Catalog holder");
    }

    /**
     * The 45 catalog planets are registered in the {@link USSPlanetRegistry}. A second call leaves the registry
     * unchanged.
     */
    public static synchronized void registerAll() {
        if (registered) {
            return;
        }
        registered = true;

        // Tiny rocky bodies with 8× faces are close to the star.
        register(
            USSOrbitBand.NEAR,
            "tiny_rock_1",
            PlanetTier.TINY,
            false,
            Materials.Iron,
            Materials.Copper,
            Materials.Tin);
        register(
            USSOrbitBand.NEAR,
            "tiny_rock_2",
            PlanetTier.TINY,
            false,
            Materials.Iron,
            Materials.Copper,
            Materials.Tin);

        // Small rocky worlds and the named inner planets use 12× faces.
        register(
            USSOrbitBand.NEAR,
            "small_rock_1",
            PlanetTier.SMALL,
            false,
            Materials.Iron,
            Materials.Copper,
            Materials.Tin);
        register(
            USSOrbitBand.NEAR,
            "small_rock_2",
            PlanetTier.SMALL,
            false,
            Materials.Iron,
            Materials.Copper,
            Materials.Tin);
        register(USSOrbitBand.NEAR, "mars", PlanetTier.SMALL, false, Materials.Iron, Materials.Copper, Materials.Tin);
        register(
            USSOrbitBand.NEAR,
            "mercury",
            PlanetTier.SMALL,
            false,
            Materials.Iron,
            Materials.Copper,
            Materials.Tin);

        // Common mid-tier worlds use 16× faces in the medium band. Mid gas giants use the far band.
        for (int i = 1; i <= 9; i++) {
            register(
                USSOrbitBand.MEDIUM,
                "normal_rocky_" + i,
                PlanetTier.NORMAL,
                false,
                Materials.Aluminium,
                Materials.Nickel,
                Materials.Zinc);
        }
        for (int i = 1; i <= 5; i++) {
            register(
                USSOrbitBand.FAR,
                "normal_gas_" + i,
                PlanetTier.NORMAL,
                true,
                Materials.Uranium,
                Materials.Mercury,
                Materials.Phosphorus);
        }
        register(
            USSOrbitBand.MEDIUM,
            "earth",
            PlanetTier.NORMAL,
            false,
            Materials.Aluminium,
            Materials.Copper,
            Materials.Tin);
        // Venus is the hot sulfur world in the near band.
        register(
            USSOrbitBand.NEAR,
            "venus",
            PlanetTier.NORMAL,
            false,
            Materials.Sulfur,
            Materials.Phosphorus,
            Materials.Silicon);
        register(
            USSOrbitBand.MEDIUM,
            "tidal_habit",
            PlanetTier.NORMAL,
            false,
            Materials.Magnesium,
            Materials.Lithium,
            Materials.Boron);
        // The hot tidal world is in the near band.
        register(
            USSOrbitBand.NEAR,
            "tidal_hot",
            PlanetTier.NORMAL,
            false,
            Materials.Bismuth,
            Materials.Lead,
            Materials.Silicon);

        // Large rocky worlds use 24× faces in the medium band. Mid gas giants and ice giants use the far band.
        for (int i = 1; i <= 4; i++) {
            register(
                USSOrbitBand.MEDIUM,
                "big_rocky_" + i,
                PlanetTier.BIG,
                false,
                Materials.Titanium,
                Materials.Niobium,
                Materials.Vanadium);
        }
        for (int i = 1; i <= 8; i++) {
            register(
                USSOrbitBand.FAR,
                "big_gas_" + i,
                PlanetTier.BIG,
                true,
                Materials.Tungsten,
                Materials.Cobalt,
                Materials.Bismuth);
        }
        register(
            USSOrbitBand.FAR,
            "neptune",
            PlanetTier.BIG,
            true,
            Materials.Osmium,
            Materials.Platinum,
            Materials.Palladium);
        register(
            USSOrbitBand.FAR,
            "uranus",
            PlanetTier.BIG,
            true,
            Materials.Platinum,
            Materials.Gold,
            Materials.Silver);
        register(
            USSOrbitBand.MEDIUM,
            "waterworld",
            PlanetTier.BIG,
            false,
            Materials.Magnesium,
            Materials.Lithium,
            Materials.Boron);

        // The largest gas giants use 32× faces at the system edge.
        for (int i = 1; i <= 4; i++) {
            register(
                USSOrbitBand.FAR,
                "huge_gas_" + i,
                PlanetTier.HUGE,
                true,
                Materials.Osmium,
                Materials.Platinum,
                Materials.Iridium);
        }
        register(
            USSOrbitBand.FAR,
            "jupiter",
            PlanetTier.HUGE,
            true,
            Materials.Gold,
            Materials.Platinum,
            Materials.Iridium);
        register(
            USSOrbitBand.FAR,
            "saturn",
            PlanetTier.HUGE,
            true,
            Materials.Platinum,
            Materials.Gold,
            Materials.Palladium);
    }

    /**
     * One planet is registered with the planet texture, size tier, star access, orbit band, and placeholder ore set.
     *
     * @param orbitBand the orbit band where this planet spawns. The planet orbit occupies one band slot.
     * @param id        the stable registry identifier, which is also the texture folder name
     * @param tier      the rendered-size tier from the texture resolution
     * @param gasGiant  whether this is a gas giant, which affects ring probability
     * @param materials the placeholder ore materials, 3 entries
     */
    private static void register(USSOrbitBand orbitBand, String id, PlanetTier tier, boolean gasGiant,
        Materials... materials) {
        final List<USSPlanetOre> ores = new java.util.ArrayList<>(materials.length);
        for (Materials material : materials) {
            ores.add(new USSPlanetOre(material, DEFAULT_ORE_AMOUNT, DEFAULT_ORE_WEIGHT));
        }
        USSPlanetDefinition definition = USSPlanetDefinition.builder()
            .id(id)
            .texture("textures/uss/planets/" + id + "/stitched.png")
            .tier(tier)
            .gasGiant(gasGiant)
            .allowedStarTypes(ALL_STARS)
            .orbitBand(orbitBand)
            .ores(ores)
            .fluids(Collections.<Materials>emptyList())
            .build();
        USSPlanetRegistry.register(definition);
    }

    /**
     * The registered flag is cleared so {@link #registerAll()} can run after {@link USSPlanetRegistry#clear()}.
     */
    public static synchronized void resetForTests() {
        registered = false;
    }
}
