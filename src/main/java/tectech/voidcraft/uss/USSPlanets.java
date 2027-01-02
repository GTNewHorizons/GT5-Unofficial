package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import gregtech.api.enums.Materials;

/** Planet generation is deterministic and uses one seeded Random for server and client agreement. */
public final class USSPlanets {

    public static final int MIN_PLANETS_PER_SYSTEM = 3;

    public static final int MAX_PLANETS_PER_SYSTEM = 9;

    public static final double MIN_DISTANCE = 3.0;

    /**
     * The fleet stays inside the space dome at the maximum planet distance.
     *
     * <p>
     * The legacy EoH range was 4.0 to 9.0 blocks inside a 12.95-block dome.
     */
    public static final double MAX_DISTANCE = USSConstants.SPACE_SHELL_RADIUS - 4.0;

    public static final double MIN_SCALE = 0.175;
    public static final double MAX_SCALE = 0.66;

    public static final double PLANET_RENDER_SCALE = 0.5;

    /** Orbit and spin speeds use the legacy EoH range. */
    public static final double MIN_SPEED = 0.5;
    public static final double MAX_SPEED = 1.5;

    /** Orbits use small inclinations from the horizontal plane. */
    public static final double MAX_INCLINATION_DEG = 5.0 / 3.0;

    private USSPlanets() {
        throw new AssertionError("Static helpers");
    }

    public static final class USSPlanet {

        public final USSPlanetDefinition definition;

        public final USSOrbitBand orbitBand;

        public final int slot;

        public final double distance;

        public final double scale;

        /** Orbit angular speed factor (within {@link #MIN_SPEED}–{@link #MAX_SPEED}). */
        public final double orbitSpeed;

        /** Self-rotation speed factor (within {@link #MIN_SPEED}–{@link #MAX_SPEED}). */
        public final double rotationSpeed;

        public final double xAngle;

        public final double zAngle;

        /** Whether this planet orbits with a ring (a seeded draw from the definition's ring probability). */
        public final boolean hasRing;

        public final int ringVariant;

        public USSPlanet(USSPlanetDefinition definition, USSOrbitBand orbitBand, int slot, double distance,
            double scale, double orbitSpeed, double rotationSpeed, double xAngle, double zAngle, boolean hasRing,
            int ringVariant) {
            this.definition = definition;
            this.orbitBand = orbitBand;
            this.slot = slot;
            this.distance = distance;
            this.scale = scale;
            this.orbitSpeed = orbitSpeed;
            this.rotationSpeed = rotationSpeed;
            this.xAngle = xAngle;
            this.zAngle = zAngle;
            this.hasRing = hasRing;
            this.ringVariant = ringVariant;
        }

        public USSPlanet(USSPlanetDefinition definition, double distance, double scale, double orbitSpeed,
            double rotationSpeed, double xAngle, double zAngle, boolean hasRing, int ringVariant) {
            this(
                definition,
                null,
                -1,
                distance,
                scale,
                orbitSpeed,
                rotationSpeed,
                xAngle,
                zAngle,
                hasRing,
                ringVariant);
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof USSPlanet)) {
                return false;
            }
            USSPlanet that = (USSPlanet) other;
            return this.definition == that.definition && this.orbitBand == that.orbitBand
                && this.slot == that.slot
                && this.distance == that.distance
                && this.scale == that.scale
                && this.orbitSpeed == that.orbitSpeed
                && this.rotationSpeed == that.rotationSpeed
                && this.xAngle == that.xAngle
                && this.zAngle == that.zAngle
                && this.hasRing == that.hasRing
                && this.ringVariant == that.ringVariant;
        }

        @Override
        public int hashCode() {
            int h = definition.hashCode();
            h = 31 * h + (orbitBand == null ? 0 : orbitBand.hashCode());
            h = 31 * h + slot;
            h = 31 * h + Double.hashCode(distance);
            h = 31 * h + Double.hashCode(scale);
            h = 31 * h + Double.hashCode(orbitSpeed);
            h = 31 * h + Double.hashCode(rotationSpeed);
            h = 31 * h + Double.hashCode(xAngle);
            h = 31 * h + Double.hashCode(zAngle);
            h = 31 * h + Boolean.hashCode(hasRing);
            h = 31 * h + ringVariant;
            return h;
        }

        @Override
        public String toString() {
            return "USSPlanet[" + definition
                .getId() + ", band=" + orbitBand + ", slot=" + slot + ", d=" + distance + ", s=" + scale + "]";
        }
    }

    private static final class Slot {

        final USSOrbitBand band;
        final int slot;
        final double radius;

        Slot(USSOrbitBand band, int slot, double radius) {
            this.band = band;
            this.slot = slot;
            this.radius = radius;
        }
    }

    /**
     * @param starType the star type, or null for the yellow dwarf default
     * @param seed     the stable seed, normally the USS ignition timestamp
     */
    public static List<USSPlanet> generate(USSStarType starType, long seed) {
        if (starType == null) {
            starType = USSStarType.YELLOW_DWARF;
        }
        USSStarDefinition star = USSStarRegistry.byType(starType);
        final int planetMin = star != null ? star.getPlanetMin() : MIN_PLANETS_PER_SYSTEM;
        final int planetMax = star != null ? star.getPlanetMax() : MAX_PLANETS_PER_SYSTEM;

        List<USSPlanetDefinition> pool = USSPlanetRegistry.pool(starType);
        if (pool.isEmpty()) {
            pool = USSPlanetRegistry.all();
        }
        if (pool.isEmpty()) {
            throw new IllegalStateException(
                "No planets registered for star type " + starType + " and the catalog is empty");
        }

        Random rng = new Random(seed);
        final int count = planetMin + rng.nextInt(planetMax - planetMin + 1);

        final USSOrbitBand[] bands = USSOrbitBand.values();
        final Map<USSOrbitBand, List<USSPlanetDefinition>> bandPools = new EnumMap<>(USSOrbitBand.class);
        boolean anyBandPool = false;
        for (USSOrbitBand band : bands) {
            List<USSPlanetDefinition> bandPool = new ArrayList<>();
            for (USSPlanetDefinition def : pool) {
                if (def.getOrbitBand() == band) {
                    bandPool.add(def);
                }
            }
            bandPools.put(band, bandPool);
            if (!bandPool.isEmpty()) {
                anyBandPool = true;
            }
        }
        if (!anyBandPool) {
            throw new IllegalStateException("No registered planet has an orbit band for star type " + starType);
        }

        List<Slot> slots = new ArrayList<>();
        for (USSOrbitBand band : bands) {
            if (bandPools.get(band)
                .isEmpty()) {
                continue;
            }
            for (int slot = 0; slot < band.slotCount; slot++) {
                slots.add(new Slot(band, slot, band.slotRadius(slot)));
            }
        }
        for (int i = slots.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Slot tmp = slots.get(i);
            slots.set(i, slots.get(j));
            slots.set(j, tmp);
        }
        final int taken = Math.min(count, slots.size());
        List<Slot> chosen = new ArrayList<>(slots.subList(0, taken));
        Collections.sort(chosen, new Comparator<Slot>() {

            @Override
            public int compare(Slot a, Slot b) {
                return Double.compare(a.radius, b.radius);
            }
        });

        for (USSOrbitBand band : bands) {
            List<USSPlanetDefinition> bandPool = bandPools.get(band);
            for (int i = bandPool.size() - 1; i > 0; i--) {
                int j = rng.nextInt(i + 1);
                USSPlanetDefinition tmp = bandPool.get(i);
                bandPool.set(i, bandPool.get(j));
                bandPool.set(j, tmp);
            }
        }
        final int[] bandCursor = new int[bands.length];
        List<USSPlanet> planets = new ArrayList<>(taken);
        for (Slot slot : chosen) {
            List<USSPlanetDefinition> bandPool = bandPools.get(slot.band);
            int cursor = bandCursor[slot.band.ordinal()];
            USSPlanetDefinition def = bandPool.get(cursor % Math.max(1, bandPool.size()));
            bandCursor[slot.band.ordinal()] = cursor + 1;
            double scale = (def.getSizeMin() + (def.getSizeMax() - def.getSizeMin()) * rng.nextFloat())
                * PLANET_RENDER_SCALE;
            double orbitSpeed = MIN_SPEED + (MAX_SPEED - MIN_SPEED) * rng.nextFloat();
            double rotationSpeed = MIN_SPEED + (MAX_SPEED - MIN_SPEED) * rng.nextFloat();
            double inclination = MAX_INCLINATION_DEG * rng.nextFloat();
            double node = 360.0 * rng.nextFloat();
            double incRad = Math.toRadians(inclination);
            double nodeRad = Math.toRadians(node);
            double xAngle = Math.toDegrees(incRad * Math.cos(nodeRad));
            double zAngle = Math.toDegrees(incRad * Math.sin(nodeRad));
            boolean hasRing = false;
            int ringVariant = -1;
            final float chance = def.ringChance();
            if (chance > 0f && rng.nextFloat() < chance) {
                final int ringCount = def.getTier()
                    .ringVariantCount();
                if (ringCount > 0) {
                    hasRing = true;
                    ringVariant = 1 + rng.nextInt(ringCount);
                }
            }
            planets.add(
                new USSPlanet(
                    def,
                    slot.band,
                    slot.slot,
                    slot.radius,
                    scale,
                    orbitSpeed,
                    rotationSpeed,
                    xAngle,
                    zAngle,
                    hasRing,
                    ringVariant));
        }
        return Collections.unmodifiableList(planets);
    }

    /**
     * @param starType the star's type (null → {@link USSStarType#YELLOW_DWARF}, defensive)
     * @param seed     any stable long (the USS ignition timestamp in practice)
     * @return the sampled size within the star's range, or 5.0 for an unregistered star
     */
    public static double sampleStarSize(USSStarType starType, long seed) {
        if (starType == null) {
            starType = USSStarType.YELLOW_DWARF;
        }
        USSStarDefinition star = USSStarRegistry.byType(starType);
        if (star == null) {
            return 5.0;
        }
        Random rng = new Random(seed ^ 0x5550534152535A4DL); // salt so the size draw is independent of the planet draws
        return star.getSizeMin() + (star.getSizeMax() - star.getSizeMin()) * rng.nextFloat();
    }

    /**
     * @param size the sampled star size in the range 0.0 to 10.0, clamped to 0 when negative
     * @return the rendered size in blocks (always ≥ 0)
     */
    public static float starRenderSize(double size) {
        if (size <= 0.0) {
            return 0.0f;
        }
        return (2.0f / 3.0f) * (float) Math.sqrt(size);
    }

    /**
     * @param planets a generated system (null or empty → empty list, defensive)
     * @return the deduplicated material list (never null)
     */
    public static List<Materials> materialsOf(List<USSPlanet> planets) {
        if (planets == null || planets.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Materials, Boolean> seen = new LinkedHashMap<>();
        for (USSPlanet planet : planets) {
            for (USSPlanetOre ore : planet.definition.getOres()) {
                seen.put(ore.getOreType(), Boolean.TRUE);
            }
        }
        return new ArrayList<>(seen.keySet());
    }
}
