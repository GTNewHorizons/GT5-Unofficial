package tectech.voidcraft.ship;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@link VoidcraftStatBreakdown} is the source breakdown for a build's stats on a bare JVM. The breakdown is filled by
 * {@link VoidcraftBlueprint#computeStats(VoidcraftStatBreakdown)} while the stats are summed, so the stat equals the
 * sum of the parts. The source key for a full block is {@link #component}. The source key for a cover is
 * {@link #cover}. The frame-face integrity source keys are {@link #FRAME_JOINED} and {@link #FRAME_EXPOSED}. Each part
 * has a total and a count of contributing parts.
 *
 * <p>
 * Engines with thrust aimed away from the back face, or with exhaust blocked by the hull, are recorded as notes of
 * {@link Stat#THRUST}. The lost thrust is recorded in the notes. The notes are excluded from the stat sum.
 */
public final class VoidcraftStatBreakdown {

    /** These stats are recorded by a breakdown. The derived speed is excluded because speed is thrust over mass. */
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

    /** The source key for integrity gained on frame faces joined to another frame. */
    public static final String FRAME_JOINED = "frame_joined";
    /** The source key for integrity lost on frame faces exposed to empty space. */
    public static final String FRAME_EXPOSED = "frame_exposed";
    /** The note key for thrust from engines mounted on a face other than the back. */
    public static final String ENGINES_MISAIMED = "engines_misaimed";
    /** The note key for thrust from back-facing engines with exhaust blocked by the hull. */
    public static final String ENGINES_BLOCKED = "engines_blocked";

    private static final String COMPONENT_PREFIX = "c:";
    private static final String COVER_PREFIX = "v:";

    /** Each source has a total and a count of contributing parts. */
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

    /** Returns the source key for a full block. */
    public static String component(VoidcraftComponent component) {
        return COMPONENT_PREFIX + component.name();
    }

    /** Returns the source key for a cover. */
    public static String cover(VoidcraftCoverComponent cover) {
        return COVER_PREFIX + cover.name();
    }

    /**
     * Returns the full block for a source key. The result is null when the key has another source type.
     */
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

    /**
     * Returns the cover for a source key. The result is null when the key has another source type.
     */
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

    /** The contribution is recorded for a stat and source. Zero contributions are not recorded. */
    public void add(Stat stat, String source, long amount) {
        record(parts, stat, source, amount);
    }

    /** A note is recorded for an amount missing from the stat sum. */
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

    /**
     * Returns the parts of a stat by source in first-seen order. The map is read-only and is empty when the stat has
     * zero recorded parts.
     */
    public Map<String, Part> parts(Stat stat) {
        Map<String, Part> map = parts.get(stat);
        return map == null ? Collections.emptyMap() : Collections.unmodifiableMap(map);
    }

    /**
     * Returns the notes on a stat by source. The map is read-only and is empty when the stat has zero notes.
     */
    public Map<String, Part> notes(Stat stat) {
        Map<String, Part> map = notes.get(stat);
        return map == null ? Collections.emptyMap() : Collections.unmodifiableMap(map);
    }

    /**
     * Returns the sum of a stat's parts. The sum equals the stat computed alongside the breakdown.
     */
    public long total(Stat stat) {
        long total = 0L;
        for (Part part : parts(stat).values()) {
            total += part.amount;
        }
        return total;
    }
}
