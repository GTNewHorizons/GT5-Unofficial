package tectech.voidcraft.ship;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Where each of a build's stats comes from (plain Java, testable on the bare JVM).
 *
 * <p>
 * Filled by {@link VoidcraftBlueprint#computeStats(VoidcraftStatBreakdown)} while it sums the stats, so the parts of
 * a stat always add up to the stat itself. Each part is keyed by its source: a full block
 * ({@link #component}), a cover ({@link #cover}), or one of the frame-face terms of the integrity model
 * ({@link #FRAME_JOINED}, {@link #FRAME_EXPOSED}); each part keeps its total and how many parts gave it.
 *
 * <p>
 * Engines that carry thrust but do not count toward it (aimed off the back face, or with their exhaust blocked by
 * the hull) are recorded as {@linkplain #notes notes} of {@link Stat#THRUST} — the thrust the build is losing — and
 * are not part of the stat's sum.
 */
public final class VoidcraftStatBreakdown {

    /** The stats a breakdown is kept for (the derived speed is not: it is thrust over mass). */
    public enum Stat {
        MASS,
        THRUST,
        INTEGRITY,
        CARGO,
        MINING,
        SCAN,
        CONSTRUCTION,
        STARLIFTER,
        LOGISTICS,
        REPAIR,
        ENERGY_BUFFER,
        ENERGY_DRAW,
        ENERGY_GEN,
        STARLIGHT_GEN,
        DYSON_GEN,
        REMNANT_GEN,
        FUEL_CAPACITY
    }

    /** Source key of the integrity frames gain on faces joined to another frame. */
    public static final String FRAME_JOINED = "frame_joined";
    /** Source key of the integrity frames lose on faces exposed to empty space. */
    public static final String FRAME_EXPOSED = "frame_exposed";
    /** Note key of the thrust of engines mounted on a face other than the back. */
    public static final String ENGINES_MISAIMED = "engines_misaimed";
    /** Note key of the thrust of back-facing engines whose exhaust the hull blocks. */
    public static final String ENGINES_BLOCKED = "engines_blocked";

    private static final String COMPONENT_PREFIX = "c:";
    private static final String COVER_PREFIX = "v:";

    /** One source's share of a stat: its total and the number of parts that gave it. */
    public static final class Part {

        private long amount;
        private long count;

        public long amount() {
            return amount;
        }

        public long count() {
            return count;
        }
    }

    private final Map<Stat, Map<String, Part>> parts = new EnumMap<>(Stat.class);
    private final Map<Stat, Map<String, Part>> notes = new EnumMap<>(Stat.class);

    /** @return the source key of a full block */
    public static String component(VoidcraftComponent component) {
        return COMPONENT_PREFIX + component.name();
    }

    /** @return the source key of a cover */
    public static String cover(VoidcraftCoverComponent cover) {
        return COVER_PREFIX + cover.name();
    }

    /** @return the full block a source key names, or null when it names something else */
    public static VoidcraftComponent componentOf(String source) {
        if (source == null || !source.startsWith(COMPONENT_PREFIX)) {
            return null;
        }
        try {
            return VoidcraftComponent.valueOf(source.substring(COMPONENT_PREFIX.length()));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** @return the cover a source key names, or null when it names something else */
    public static VoidcraftCoverComponent coverOf(String source) {
        if (source == null || !source.startsWith(COVER_PREFIX)) {
            return null;
        }
        try {
            return VoidcraftCoverComponent.valueOf(source.substring(COVER_PREFIX.length()));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Record one part's contribution to a stat (zero contributions are not recorded). */
    public void add(Stat stat, String source, long amount) {
        record(parts, stat, source, amount);
    }

    /** Record a note on a stat: an amount the build is NOT getting (not part of the stat's sum). */
    public void note(Stat stat, String source, long amount) {
        record(notes, stat, source, amount);
    }

    private static void record(Map<Stat, Map<String, Part>> into, Stat stat, String source, long amount) {
        if (amount == 0L) {
            return;
        }
        Part part = into.computeIfAbsent(stat, s -> new LinkedHashMap<>())
            .computeIfAbsent(source, s -> new Part());
        part.amount += amount;
        part.count++;
    }

    /** @return the parts of a stat by source, in the order first seen (read-only; empty when nothing gives it) */
    public Map<String, Part> parts(Stat stat) {
        Map<String, Part> map = parts.get(stat);
        return map == null ? Collections.emptyMap() : Collections.unmodifiableMap(map);
    }

    /** @return the notes on a stat by source (read-only; empty when there are none) */
    public Map<String, Part> notes(Stat stat) {
        Map<String, Part> map = notes.get(stat);
        return map == null ? Collections.emptyMap() : Collections.unmodifiableMap(map);
    }

    /** @return the sum of a stat's parts (equals the stat computed alongside the breakdown) */
    public long total(Stat stat) {
        long total = 0L;
        for (Part part : parts(stat).values()) {
            total += part.amount;
        }
        return total;
    }
}
