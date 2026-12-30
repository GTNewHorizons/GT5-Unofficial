package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * {@link USSStarRegistry} is the registration-based catalog of Voidcraft stars. Stars are {@link USSStarDefinition}
 * objects registered by a stable id. The registry is a global, insertion-ordered map. The stars are registered once by
 * {@link USSStarCatalog#registerAll()}. A star is resolved by id, legacy enum, or evolution target.
 *
 * <p>
 * Star and evolution mechanics are separate from the registry. The registry is thread-safe. A {@link LinkedHashMap} is
 * the backing store. {@link #all()} returns stars in registration order for deterministic generation and tests.
 *
 * <p>
 * The registry is bare-JVM safe. The backing data is limited to {@link USSStarDefinition} and
 * {@link gregtech.api.enums.Materials} data. Forge fluid and block objects are not used.
 */
public final class USSStarRegistry {

    private static final Map<String, USSStarDefinition> STARS = new LinkedHashMap<>();

    private USSStarRegistry() {
        throw new AssertionError("Static registry");
    }

    /**
     * Register a star definition.
     *
     * @param definition the definition to register (must not be null)
     * @throws NullPointerException     if {@code definition} is null
     * @throws IllegalArgumentException if a star with the same id is already registered
     */
    public static synchronized void register(USSStarDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (STARS.containsKey(definition.getId())) {
            throw new IllegalArgumentException("Duplicate star id: " + definition.getId());
        }
        STARS.put(definition.getId(), definition);
    }

    /**
     * @param id the star id, or null for null
     * @return the registered definition, or null when the id is absent
     */
    public static synchronized USSStarDefinition get(String id) {
        return id == null ? null : STARS.get(id);
    }

    /**
     * @param id the star id
     * @return true when the id is registered
     */
    public static synchronized boolean contains(String id) {
        return id != null && STARS.containsKey(id);
    }

    /**
     * Returns the registered definition for a legacy star type. The enum name lowercased is the star id. The enum
     * identity is used by planet pools, infodata, and the render TE, while the registered definition is the definition
     * source.
     *
     * @param starType the star type, or null for null
     * @return the registered definition, or null when the id is absent
     */
    public static synchronized USSStarDefinition byType(USSStarType starType) {
        if (starType == null) {
            return null;
        }
        return STARS.get(
            starType.name()
                .toLowerCase(Locale.ROOT));
    }

    /**
     * Returns all registered stars in registration order. The list is unmodifiable and non-null. The list is empty when
     * the registry is empty.
     */
    public static synchronized List<USSStarDefinition> all() {
        return Collections.unmodifiableList(new ArrayList<>(STARS.values()));
    }

    /**
     * @return the number of registered stars
     */
    public static synchronized int size() {
        return STARS.size();
    }

    /**
     * Returns the registered evolution target of a star.
     *
     * @param star the star, or null for null
     * @return the registered evolution target, or null when the target is absent or unregistered
     */
    public static synchronized USSStarDefinition evolutionTargetOf(USSStarDefinition star) {
        if (star == null || star.getEvolutionTarget() == null) {
            return null;
        }
        return STARS.get(star.getEvolutionTarget());
    }

    /** All registered stars are cleared for tests. */
    public static synchronized void clear() {
        STARS.clear();
    }
}
