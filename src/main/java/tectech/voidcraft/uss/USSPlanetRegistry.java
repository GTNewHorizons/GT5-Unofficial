package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The Voidcraft planet catalog is registration-based and replaces the fixed {@link USSPlanetType} enum.
 *
 * <p>
 * Each planet is a {@link USSPlanetDefinition} registered by a stable {@code id}. The registry is a global insertion-
 * ordered map. Registration is performed once through {@link USSPlanetCatalog#registerAll()}, followed by lookup by id,
 * listing, or selection of the planet pool for a {@link USSStarType}.
 *
 * <p>
 * The registry is a pure registration layer and is synchronized for thread safety. The backing store is a
 * {@link LinkedHashMap}, so {@link #all()} retains registration order for deterministic generation and tests.
 *
 * <p>
 * The registry is bare-JVM safe because only {@link USSPlanetDefinition}, {@link USSStarType}, and
 * {@link gregtech.api.enums.Materials} data are used.
 */
public final class USSPlanetRegistry {

    private static final Map<String, USSPlanetDefinition> PLANETS = new LinkedHashMap<>();

    private USSPlanetRegistry() {
        throw new AssertionError("Static registry");
    }

    /**
     * A planet definition is registered.
     *
     * <p>
     * A non-blank {@code id} is required by {@link USSPlanetDefinition#builder()}. A duplicate id is rejected as a
     * programming error.
     *
     * @param definition the definition to register, with a nonnull value required
     * @throws NullPointerException     if {@code definition} is null
     * @throws IllegalArgumentException if a planet with the same id is already registered
     */
    public static synchronized void register(USSPlanetDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (PLANETS.containsKey(definition.getId())) {
            throw new IllegalArgumentException("Duplicate planet id: " + definition.getId());
        }
        PLANETS.put(definition.getId(), definition);
    }

    /**
     * @param id the planet id, with null producing null
     * @return the registered definition for the id, or null for an unknown id
     */
    public static synchronized USSPlanetDefinition get(String id) {
        return id == null ? null : PLANETS.get(id);
    }

    /**
     * @return true if a planet with that id is registered
     */
    public static synchronized boolean contains(String id) {
        return id != null && PLANETS.containsKey(id);
    }

    /**
     * @return all registered planets in registration order as an unmodifiable list. The list is empty when the registry
     *         is empty.
     */
    public static synchronized List<USSPlanetDefinition> all() {
        return Collections.unmodifiableList(new ArrayList<>(PLANETS.values()));
    }

    /**
     * The planet pool for a star type is returned in registration order.
     *
     * @param starType the star type, with a null value producing an empty list
     * @return the matching planets as an unmodifiable list, with an empty list when the match set is empty
     */
    public static synchronized List<USSPlanetDefinition> pool(USSStarType starType) {
        if (starType == null) {
            return Collections.emptyList();
        }
        List<USSPlanetDefinition> pool = new ArrayList<>();
        for (USSPlanetDefinition planet : PLANETS.values()) {
            if (planet.allowsStarType(starType)) {
                pool.add(planet);
            }
        }
        return Collections.unmodifiableList(pool);
    }

    /**
     * @return the number of registered planets
     */
    public static synchronized int size() {
        return PLANETS.size();
    }

    /** All registered planets are removed for tests and for re-registration with different data. */
    public static synchronized void clear() {
        PLANETS.clear();
    }
}
