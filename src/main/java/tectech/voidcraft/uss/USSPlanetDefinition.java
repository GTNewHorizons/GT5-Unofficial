package tectech.voidcraft.uss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import gregtech.api.enums.Materials;

/** Planet definitions are immutable data registered for Voidcraft stars. */
public final class USSPlanetDefinition {

    public static final float MIN_SIZE = 0.0f;

    public static final float MAX_SIZE = 5.0f;

    /** Stable identifier (unique across the registry, e.g. {@code "earth"}). */
    private final String id;

    private final String texture;

    /** The rendered-size tier, set by the texture resolution (determines base scale and the orbit-ring set). */
    private final PlanetTier tier;

    /** Whether this is a gas giant (affects the orbit-ring probability). */
    private final boolean gasGiant;

    /** Lower bound of the size range (inclusive, in {@code [0.0, 5.0]}). */
    private final float sizeMin;

    /** Upper bound of the size range (inclusive, in {@code [0.0, 5.0]}), ≥ {@link #sizeMin}. */
    private final float sizeMax;

    /** The star types this planet may orbit (never empty). */
    private final List<USSStarType> allowedStarTypes;

    private final USSOrbitBand orbitBand;

    private final List<USSPlanetOre> ores;

    private final List<Materials> fluids;

    private USSPlanetDefinition(Builder b) {
        this.id = b.id;
        this.texture = b.texture;
        this.tier = b.tier;
        this.gasGiant = b.gasGiant;
        this.sizeMin = b.sizeMin;
        this.sizeMax = b.sizeMax;
        this.allowedStarTypes = Collections.unmodifiableList(new ArrayList<>(b.allowedStarTypes));
        this.orbitBand = b.orbitBand;
        this.ores = Collections.unmodifiableList(new ArrayList<>(b.ores));
        this.fluids = Collections.unmodifiableList(new ArrayList<>(b.fluids));
    }

    /**
     * @return a fresh {@link Builder} for constructing a definition.
     */
    public static Builder builder() {
        return new Builder();
    }

    public String getId() {
        return id;
    }

    public String getTexture() {
        return texture;
    }

    /**
     * @return the rendered-size tier (set by the texture resolution).
     */
    public PlanetTier getTier() {
        return tier;
    }

    /**
     * @return true if this is a gas giant (affects the orbit-ring probability).
     */
    public boolean isGasGiant() {
        return gasGiant;
    }

    /**
     * The probability that this planet orbits with a ring, per the signed-off rule: gas giants ring 50% of the time,
     * normal-and-larger non-giants 10%, and tiny/small never.
     *
     * @return the ring probability in {@code [0, 1]}
     */
    public float ringChance() {
        if (gasGiant) {
            return 0.5f;
        }
        if (tier == PlanetTier.TINY || tier == PlanetTier.SMALL) {
            return 0f;
        }
        return 0.1f;
    }

    /**
     * @return the lower bound of the size range (in {@code [0.0, 5.0]}).
     */
    public float getSizeMin() {
        return sizeMin;
    }

    /**
     * @return the upper bound of the size range (in {@code [0.0, 5.0]}), ≥ {@link #getSizeMin()}.
     */
    public float getSizeMax() {
        return sizeMax;
    }

    /**
     * @param size a candidate size
     * @return true if {@code size} is within this planet's {@code [sizeMin, sizeMax]} range
     */
    public boolean sizeInRange(float size) {
        return size >= sizeMin && size <= sizeMax;
    }

    /**
     * @return the star types this planet may orbit (unmodifiable, never empty).
     */
    public List<USSStarType> getAllowedStarTypes() {
        return allowedStarTypes;
    }

    /**
     * @param starType a star type (null → false)
     * @return true if this planet is allowed to orbit that star type
     */
    public boolean allowsStarType(USSStarType starType) {
        return starType != null && allowedStarTypes.contains(starType);
    }

    public USSOrbitBand getOrbitBand() {
        return orbitBand;
    }

    /**
     * @return the unmodifiable list of available ores, never null and possibly empty
     */
    public List<USSPlanetOre> getOres() {
        return ores;
    }

    /**
     * @return the unmodifiable list of fluid-yielding materials, never null and possibly empty
     */
    public List<Materials> getFluids() {
        return fluids;
    }

    @Override
    public String toString() {
        return "USSPlanetDefinition[id=" + id
            + ", texture="
            + texture
            + ", tier="
            + tier
            + (gasGiant ? ", gasGiant" : "")
            + ", size="
            + sizeMin
            + "–"
            + sizeMax
            + ", stars="
            + allowedStarTypes
            + ", band="
            + orbitBand
            + ", ores="
            + ores.size()
            + ", fluids="
            + fluids.size()
            + "]";
    }

    public static final class Builder {

        private String id;
        private String texture;
        private PlanetTier tier = PlanetTier.NORMAL;
        private boolean gasGiant = false;
        private float sizeMin = 0.35f;
        private float sizeMax = 0.75f;
        private final List<USSStarType> allowedStarTypes = new ArrayList<>();
        private USSOrbitBand orbitBand = USSOrbitBand.MEDIUM;
        private final List<USSPlanetOre> ores = new ArrayList<>();
        private final List<Materials> fluids = new ArrayList<>();

        private Builder() {}

        /**
         * @param id the stable, registry-unique identifier
         * @return this builder
         */
        public Builder id(String id) {
            this.id = id;
            return this;
        }

        /**
         * @param texture the planet's texture, relative to the mod's texture root
         * @return this builder
         */
        public Builder texture(String texture) {
            this.texture = texture;
            return this;
        }

        /**
         * Sets the size tier and derives the {@code sizeRange} from the tier's base scale with a ±10% variation band.
         *
         * @param tier the rendered-size tier (set by the texture resolution)
         * @return this builder
         */
        public Builder tier(PlanetTier tier) {
            if (tier != null) {
                this.tier = tier;
                final float base = tier.baseScale();
                this.sizeMin = base * 0.9f;
                this.sizeMax = base * 1.1f;
            }
            return this;
        }

        /**
         * @param gasGiant whether this is a gas giant (affects the orbit-ring probability)
         * @return this builder
         */
        public Builder gasGiant(boolean gasGiant) {
            this.gasGiant = gasGiant;
            return this;
        }

        /**
         * @param sizeMin lower bound of the size range (in {@code [0.0, 5.0]})
         * @param sizeMax upper bound of the size range (in {@code [0.0, 5.0]}, ≥ sizeMin)
         * @return this builder
         */
        public Builder sizeRange(float sizeMin, float sizeMax) {
            this.sizeMin = sizeMin;
            this.sizeMax = sizeMax;
            return this;
        }

        /**
         * @param starType a star type this planet may orbit
         * @return this builder
         */
        public Builder allowedStarType(USSStarType starType) {
            if (starType != null) {
                this.allowedStarTypes.add(starType);
            }
            return this;
        }

        /**
         * @param starTypes the star types this planet may orbit (replaces the current list)
         * @return this builder
         */
        public Builder allowedStarTypes(List<USSStarType> starTypes) {
            this.allowedStarTypes.clear();
            if (starTypes != null) {
                for (USSStarType starType : starTypes) {
                    if (starType != null) {
                        this.allowedStarTypes.add(starType);
                    }
                }
            }
            return this;
        }

        /**
         * @param orbitBand the orbit band for this planet. Null leaves the current band unchanged
         * @return this builder
         */
        public Builder orbitBand(USSOrbitBand orbitBand) {
            if (orbitBand != null) {
                this.orbitBand = orbitBand;
            }
            return this;
        }

        /**
         * @param oreType the element
         * @param amount  the amount in millions (≥ 0)
         * @param weight  the relative selection weight (> 0)
         * @return this builder
         */
        public Builder ore(Materials oreType, long amount, double weight) {
            this.ores.add(new USSPlanetOre(oreType, amount, weight));
            return this;
        }

        /**
         * @param ores the ore entries (replaces the current list)
         * @return this builder
         */
        public Builder ores(List<USSPlanetOre> ores) {
            this.ores.clear();
            if (ores != null) {
                this.ores.addAll(ores);
            }
            return this;
        }

        /**
         * @param fluid a material that yields a fluid
         * @return this builder
         */
        public Builder fluid(Materials fluid) {
            if (fluid != null && fluid != Materials._NULL) {
                this.fluids.add(fluid);
            }
            return this;
        }

        /**
         * @param fluids the fluid materials (replaces the current list)
         * @return this builder
         */
        public Builder fluids(List<Materials> fluids) {
            this.fluids.clear();
            if (fluids != null) {
                for (Materials fluid : fluids) {
                    if (fluid != null && fluid != Materials._NULL) {
                        this.fluids.add(fluid);
                    }
                }
            }
            return this;
        }

        /**
         * @return the immutable {@link USSPlanetDefinition}
         */
        public USSPlanetDefinition build() {
            if (id == null || id.trim()
                .isEmpty()) {
                throw new IllegalArgumentException("id must be a non-blank string");
            }
            if (texture == null || texture.trim()
                .isEmpty()) {
                throw new IllegalArgumentException("texture must be a non-blank string");
            }
            if (tier == null) {
                throw new IllegalArgumentException("tier must not be null");
            }
            if (!Float.isFinite(sizeMin) || sizeMin < MIN_SIZE || sizeMin > MAX_SIZE) {
                throw new IllegalArgumentException(
                    "sizeMin must be a finite number in [" + MIN_SIZE + ", " + MAX_SIZE + "], got " + sizeMin);
            }
            if (!Float.isFinite(sizeMax) || sizeMax < MIN_SIZE || sizeMax > MAX_SIZE) {
                throw new IllegalArgumentException(
                    "sizeMax must be a finite number in [" + MIN_SIZE + ", " + MAX_SIZE + "], got " + sizeMax);
            }
            if (sizeMin > sizeMax) {
                throw new IllegalArgumentException("sizeMin (" + sizeMin + ") must be <= sizeMax (" + sizeMax + ")");
            }
            if (allowedStarTypes.isEmpty()) {
                throw new IllegalArgumentException("at least one allowed star type is required");
            }
            return new USSPlanetDefinition(this);
        }
    }
}
