package tectech.voidcraft.ship;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The Voidcraft component catalog defines ship components, cover mirrors, and multiblock component blocks.
 *
 * <p>
 * Covers provide ship functionality. The placeable hull blocks are the controller and the three frame tiers. Covers are
 * attached to frame faces, and components on a frame are limited to the frame tier or a lower tier. All frames of a
 * ship must be the same tier.
 *
 * <p>
 * Other entries are cover-only function definitions behind their mirror covers. They are not placeable blocks, and a
 * build volume that contains them is rejected by the assembler.
 *
 * <p>
 * Multiblock components are placeable GT multiblocks with a controller and casing blocks. The whole structure is
 * digitized when the controller structure check passes. Component stats are applied once through the controller entry,
 * while casing entries contribute mass only.
 *
 * <p>
 * Each entry has fixed stats and a technology tier that gates assembly-bay use. The grid encoding is {@code meta + 1},
 * with 0 for an empty cell.
 */
public enum VoidcraftComponent {

    /**
     * The controller is required exactly once per ship and contributes base mass and integrity. Ship functionality is
     * provided by covers.
     */
    CONTROLLER(0, "Voidcraft Controller", "tt.voidcraft.component.controller", true, 1, 10, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 10, false),

    /**
     * The thrust function is delivered by the {@link VoidcraftCoverComponent#THRUSTER_NOZZLE} cover. This entry is not
     * a placeable block.
     */
    ENGINE(1, "Voidcraft Plasma Nozzle", "tt.voidcraft.component.engine", false, 1, 4, 100, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, false),

    /**
     * The frame is a mostly-transparent hull block. Covers are attached to the frame faces. Structural mass and base
     * integrity are contributed by the frame. Structural support is the only function of the frame. Integrity is added
     * when a frame side is against another frame side and is reduced when a side is exposed to air.
     */
    FRAME(2, "Voidcraft Frame Mk I", "tt.voidcraft.component.frame", true, 1, 5, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 10,
        false),

    /**
     * The cargo function is delivered by the {@link VoidcraftCoverComponent#CARGO_POD} cover. This entry is not a
     * placeable block.
     */
    CARGO_BAY(3, "Voidcraft Cargo Bay", "tt.voidcraft.component.cargo_bay", false, 1, 15, 0, 50, 0, 0, 0, 0, 0, 0, 0, 0,
        0, false),

    /**
     * The mining function is delivered by the {@link VoidcraftCoverComponent#MINING_ARRAY} cover. This entry is not a
     * placeable block.
     */
    MINING_CENTRE(4, "Mining Drone Command Centre", "tt.voidcraft.component.mining_centre", false, 1, 20, 0, 0, 100, 0,
        0, 0, 0, 0, 20, 0, 0, false),

    /**
     * The starlifting function is delivered by the {@link VoidcraftCoverComponent#STAR_SIPHON} cover. This entry is not
     * a placeable block.
     */
    STARLIFTER_ARRAY(5, "Starlifter Array", "tt.voidcraft.component.starlifter_array", false, 1, 40, 0, 0, 0, 0, 100, 0,
        0, 0, 40, 0, 0, false),

    /**
     * The scanning function is delivered by the {@link VoidcraftCoverComponent#SCANNER_DISH} cover. This entry is not a
     * placeable block.
     */
    SPACETIME_SCANNER(6, "Spacetime Fabric Scanner", "tt.voidcraft.component.spacetime_scanner", false, 1, 15, 0, 0, 0,
        100, 0, 0, 0, 0, 20, 0, 0, false),

    /**
     * The construction function is delivered by the {@link VoidcraftCoverComponent#FABRICATOR_UNIT} cover. This entry
     * is not a placeable block.
     */
    CONSTRUCTION_ARM(7, "Construction Fabricator", "tt.voidcraft.component.construction_arm", false, 1, 25, 0, 0, 0, 0,
        100, 0, 0, 0, 20, 0, 0, false),

    /**
     * The energy storage function is delivered by the {@link VoidcraftCoverComponent#POWER_CELL} cover. This entry is
     * not a placeable block.
     */
    REACTOR(8, "Voidcraft Reactor", "tt.voidcraft.component.reactor", false, 1, 10, 0, 0, 0, 0, 0, 0, 1_000_000L, 0, 0,
        0, 0, false),

    /**
     * The hull repair function is delivered by the {@link VoidcraftCoverComponent#REPAIR_BAY} cover. The repair command
     * restores station integrity while energy is consumed. This entry is not a placeable block.
     */
    REPAIR_BAY(9, "Voidcraft Repair Bay", "tt.voidcraft.component.repair_bay", false, 1, 12, 0, 0, 0, 0, 0, 0, 0, 0,
        2_000, 0, 0, false),

    /**
     * The energy generation function is delivered by the {@link VoidcraftCoverComponent#SOLAR_PANEL} cover. Generation
     * is a flat rate per panel per game tick and is independent of the star. This entry is not a placeable block.
     */
    SOLAR_PANEL(10, "Voidcraft Solar Panel", "tt.voidcraft.component.solar_panel", false, 1, 4, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 120, 0, false),

    /**
     * The heavy mining array is a 3×3×2 GT multiblock with one controller and 17 casing blocks. The whole structure is
     * digitized when the controller structure check passes. Component stats are applied once through this entry, and
     * casing entries contribute mass only.
     */
    MINING_ARRAY(11, "Voidcraft Heavy Mining Array", "tt.voidcraft.component.mining_array", true, 2, 25, 0, 0, 1000, 0,
        0, 0, 0, 0, 200, 0, 0, true),

    /**
     * The Mining Array casing is a plain filler block with mass only. Cover attachment is not part of the casing. The
     * casing is inert when found outside a formed structure.
     */
    MINING_ARRAY_CASING(12, "Mining Array Casing", "tt.voidcraft.component.mining_array_casing", true, 1, 5, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, true),

    /**
     * The Mining Array panel is an accent panel around the controller front face. Cover attachment is not part of the
     * panel. The panel contributes mass only.
     */
    MINING_ARRAY_PANEL(13, "Mining Array Panel", "tt.voidcraft.component.mining_array_panel", true, 1, 5, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, true),

    /**
     * The logistics function is delivered by the {@link VoidcraftCoverComponent#CARGO_DRONE_BAY} cover. Ship-to-ship
     * transfer uses SEND and TAKE at one cargo unit per power per second. This entry is not a placeable block.
     */
    CARGO_DRONE_BAY(14, "Voidcraft Cargo Drone Bay", "tt.voidcraft.component.cargo_drone_bay", false, 1, 10, 0, 0, 0, 0,
        0, 0, 10, 0, 0, 0, 0, false),

    /**
     * The Satellite Rail Launcher is a 7×7×12 GT multiblock with one controller block and 586 casing blocks. The
     * Satellite Rail Launcher is the first PLANETARY/STAR-SCALE INFRASTRUCTURE component. Power Satellites are launched
     * from the station cargo storage onto the star Dyson Swarm. The star satellite capacity is a function of the star
     * size. Ship builds containing the structure are rejected at the assembler ({@code
     * voidcraft_launcher_station_only}).
     */
    SATELLITE_LAUNCHER(15, "Satellite Rail Launcher", "tt.voidcraft.component.satellite_launcher", true, 3, 60, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, true),

    /**
     * The Satellite Launcher casing is a plain filler block with mass only. Cover attachment is not part of the casing.
     * The casing is inert when found outside a formed structure.
     */
    SATELLITE_LAUNCHER_CASING(16, "Satellite Launcher Casing", "tt.voidcraft.component.satellite_launcher_casing", true,
        1, 5, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, true),

    /**
     * The Satellite Launcher deck panel forms the top launch-deck layers. Cover attachment is not part of the panel.
     * The panel contributes mass only.
     */
    SATELLITE_LAUNCHER_PANEL(17, "Satellite Launcher Panel", "tt.voidcraft.component.satellite_launcher_panel", true, 1,
        5, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, true),

    /**
     * The Frame Mk II is a UMV frame. Covers up to Mk II are supported, including the UMV engine and reactor families.
     * The Frame Mk II has higher base integrity than Mk I. All frames of a ship must be the same tier.
     */
    FRAME_2(18, "Voidcraft Frame Mk II", "tt.voidcraft.component.frame_2", true, 2, 6, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 20,
        false),

    /**
     * The Mk III frame hosts every cover and has the highest base integrity. All frames of a ship must be the same
     * tier.
     */
    FRAME_3(19, "Voidcraft Frame Mk III", "tt.voidcraft.component.frame_3", true, 3, 8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        40, false),

    /**
     * Later meta values are preserved by the reserved entry. The entry is cover-only and inert. MTE, cover mirror, and
     * stats are absent. A grid value for this entry fails {@code voidcraft_cover_only_component}.
     */
    RESERVED_20(20, "Reserved", "tt.voidcraft.component.reserved", false, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, false),

    /**
     * The fusion reactor function is delivered by the {@link VoidcraftCoverComponent#FUSION_REACTOR} cover. The fusion
     * reactor is a high-output energy source with flat generation, and fuel is not burned in flight. The Deuterium
     * launch cost at the Gateway is scaled by reactor count for a ship with this cover. This entry is not a placeable
     * block.
     */
    FUSION_REACTOR(21, "Voidcraft Fusion Reactor", "tt.voidcraft.component.fusion_reactor", false, 2, 20, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 1_500, 0, false),

    /**
     * The antimatter reactor function is delivered by the {@link VoidcraftCoverComponent#ANTIMATTER_REACTOR} cover. The
     * antimatter reactor is the highest-output energy source in the catalog. The Semi-Stable Antimatter launch cost at
     * the Gateway is scaled by reactor count for a ship with this cover. This entry is not a placeable block.
     */
    ANTIMATTER_REACTOR(22, "Voidcraft Antimatter Reactor", "tt.voidcraft.component.antimatter_reactor", false, 3, 30, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 8_000, 0, false),

    /**
     * The ion thruster function is delivered by the {@link VoidcraftCoverComponent#ION_THRUSTER} cover. The ion
     * thruster is the baseline fuel-burning engine, and Xenon is burned while travelling. A ship is limited to exactly
     * one engine type. This entry is not a placeable block.
     */
    ION_THRUSTER(23, "Voidcraft Ion Drive", "tt.voidcraft.component.ion_thruster", false, 1, 3, 180, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, false),

    /**
     * The fusion torch function is delivered by the {@link VoidcraftCoverComponent#FUSION_TORCH} cover. The fusion
     * torch is a high-thrust fuel-burning engine, and Water is burned while travelling. A ship is limited to exactly
     * one engine type. This entry is not a placeable block.
     */
    FUSION_TORCH(24, "Voidcraft Fusion Torch", "tt.voidcraft.component.fusion_torch", false, 2, 12, 1_400, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, false),

    /**
     * The antimatter engine function is delivered by the {@link VoidcraftCoverComponent#ANTIMATTER_ENGINE} cover. The
     * antimatter engine is the highest-thrust engine in the catalog, and Semi-Stable Antimatter is burned while
     * travelling. A ship is limited to exactly one engine type. This entry is not a placeable block.
     */
    ANTIMATTER_ENGINE(25, "Voidcraft Antimatter Torch", "tt.voidcraft.component.antimatter_engine", false, 3, 20, 4_000,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, false),

    /**
     * The fuel storage function is delivered by the {@link VoidcraftCoverComponent#FUEL_STORAGE} cover. The fuel
     * required by the engine type is stored in a dedicated tank separate from the cargo storage. The Gateway launches
     * only when the tank is full, and fuel is consumed while travelling. This entry is not a placeable block.
     */
    FUEL_STORAGE(26, "Voidcraft Fuel Storage", "tt.voidcraft.component.fuel_storage", false, 1, 8, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, false),

    /**
     * The Stellar Injector is a station-only 7×7×12 GT multiblock. Ship builds containing the structure are rejected by
     * the assembler ({@code voidcraft_launcher_station_only}). The Stellar Injector is digitized into a Voidbase
     * blueprint by the Voidbase Assembler. The star-feeding injector is an internal of the Unstable Solar System
     * contributed by the base.
     */
    STELLAR_INJECTOR(27, "Stellar Injector", "tt.voidcraft.component.stellar_injector", true, 3, 80, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, true),

    /**
     * The Stellar Injector casing is a plain filler block with mass only. Cover attachment is not part of the casing.
     */
    STELLAR_INJECTOR_CASING(28, "Stellar Injector Casing", "tt.voidcraft.component.stellar_injector_casing", true, 1, 5,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, true),

    /**
     * The Continuum Stabilizer is a station-only 5×5×7 GT multiblock. Ship builds containing the structure are rejected
     * by the assembler ({@code voidcraft_launcher_station_only}). The Continuum Stabilizer is digitized into a Voidbase
     * blueprint by the Voidbase Assembler. Ripple stabilization is an internal of the Unstable Solar System contributed
     * by the base.
     */
    CONTINUUM_STABILIZER(29, "Continuum Stabilizer", "tt.voidcraft.component.continuum_stabilizer", true, 2, 50, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, true),

    /** The Continuum Stabilizer casing is a plain filler block with mass only. */
    CONTINUUM_STABILIZER_CASING(30, "Continuum Stabilizer Casing", "tt.voidcraft.component.continuum_stabilizer_casing",
        true, 1, 5, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, true),

    /**
     * The Stellar Lens is a station-only 7×7×12 GT multiblock. Ship builds containing the structure are rejected by the
     * assembler ({@code voidcraft_launcher_station_only}). The Stellar Lens is digitized into a Voidbase blueprint by
     * the Voidbase Assembler. The star visual is an internal of the Unstable Solar System contributed by the base.
     */
    STELLAR_LENS(31, "Stellar Lens", "tt.voidcraft.component.stellar_lens", true, 3, 80, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, true),

    /** The Stellar Lens casing is a plain filler block with mass only. */
    STELLAR_LENS_CASING(32, "Stellar Lens Casing", "tt.voidcraft.component.stellar_lens_casing", true, 1, 5, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, true),

    /**
     * The Stabilization Matrix is a station-only 7×7×10 GT multiblock. Ship builds containing the structure are
     * rejected by the assembler ({@code voidcraft_launcher_station_only}). The Stabilization Matrix is digitized into a
     * Voidbase blueprint by the Voidbase Assembler. Stabilization is an internal of the Unstable Solar System
     * contributed by the base.
     */
    STABILIZATION_MATRIX(33, "Stabilization Matrix", "tt.voidcraft.component.stabilization_matrix", true, 2, 60, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, true),

    /** The Stabilization Matrix casing is a plain filler block with mass only. */
    STABILIZATION_MATRIX_CASING(34, "Stabilization Matrix Casing", "tt.voidcraft.component.stabilization_matrix_casing",
        true, 1, 5, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, true),

    /** The Fusion Rocket function is delivered by the {@link VoidcraftCoverComponent#FUSION_ROCKET} cover. */
    FUSION_ROCKET(35, "Voidcraft Fusion Rocket", "tt.voidcraft.component.fusion_rocket", false, 1, 8, 450, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, false),

    /**
     * The Magnetoplasma Drive function is delivered by the {@link VoidcraftCoverComponent#MAGNETOPLASMA_DRIVE} cover.
     */
    MAGNETOPLASMA_DRIVE(36, "Voidcraft Magnetoplasma Drive", "tt.voidcraft.component.magnetoplasma_drive", false, 2, 5,
        600, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, false),

    /** The Light Sail function is delivered by the {@link VoidcraftCoverComponent#LIGHT_SAIL} cover. */
    LIGHT_SAIL(37, "Voidcraft Light Sail", "tt.voidcraft.component.light_sail", false, 2, 2, 300, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, false),

    /** The Field Drive function is delivered by the {@link VoidcraftCoverComponent#FIELD_DRIVE} cover. */
    FIELD_DRIVE(38, "Voidcraft Field Drive", "tt.voidcraft.component.field_drive", false, 3, 6, 2_000, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, false),

    /** The Fission Reactor function is delivered by the {@link VoidcraftCoverComponent#FISSION_REACTOR} cover. */
    FISSION_REACTOR(39, "Voidcraft Fission Reactor", "tt.voidcraft.component.fission_reactor", false, 1, 16, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 400, 0, false),

    /**
     * The Stellar Concentrator function is delivered by the {@link VoidcraftCoverComponent#STELLAR_CONCENTRATOR} cover.
     */
    STELLAR_CONCENTRATOR(40, "Voidcraft Stellar Concentrator", "tt.voidcraft.component.stellar_concentrator", false, 2,
        10, 0, 0, 0, 0, 0, 0, 0, 0, 0, 600, 0, false),

    /** The Dyson Receiver function is delivered by the {@link VoidcraftCoverComponent#DYSON_RECEIVER} cover. */
    DYSON_RECEIVER(41, "Voidcraft Dyson Receiver", "tt.voidcraft.component.dyson_receiver", false, 2, 6, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 2_000, 0, false),

    /** The Hawking Collector function is delivered by the {@link VoidcraftCoverComponent#HAWKING_COLLECTOR} cover. */
    HAWKING_COLLECTOR(42, "Voidcraft Hawking Collector", "tt.voidcraft.component.hawking_collector", false, 3, 25, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 10_000, 0, false);

    /** All components are in meta order, with the index equal to meta. */
    public static final VoidcraftComponent[] ALL = values();

    /**
     * The placeable list has classic hull blocks and multiblock component blocks. Other entries are cover-only.
     */
    public static final List<VoidcraftComponent> PLACEABLE = placeableList();

    private final int meta;
    private final String displayName;
    private final String langKey;
    /** PASS 23: true for the full blocks (controller, frame) and the multiblock component blocks. */
    private final boolean placeable;
    private final boolean multiblock;
    private final int tier;
    private final long mass;
    private final long thrust;
    private final long cargoSlots;
    private final long miningPower;
    private final long scanPower;
    private final long constructionPower;
    private final long starlifterPower;
    /** The logistics power is measured as cargo units per second for SEND and TAKE. */
    private final long logisticsPower;
    private final long energyBuffer;
    private final long energyDraw;
    /** The energy generated per game tick is stored here, with 0 for other entries. */
    private final long energyGen;
    private final long integrity;

    VoidcraftComponent(int meta, String displayName, String langKey, boolean placeable, int tier, long mass,
        long thrust, long cargoSlots, long miningPower, long scanPower, long constructionPower, long starlifterPower,
        long logisticsPower, long energyBuffer, long energyDraw, long energyGen, long integrity, boolean multiblock) {
        this.meta = meta;
        this.displayName = displayName;
        this.langKey = langKey;
        this.placeable = placeable;
        this.multiblock = multiblock;
        this.tier = tier;
        this.mass = mass;
        this.thrust = thrust;
        this.cargoSlots = cargoSlots;
        this.miningPower = miningPower;
        this.scanPower = scanPower;
        this.constructionPower = constructionPower;
        this.starlifterPower = starlifterPower;
        this.logisticsPower = logisticsPower;
        this.energyBuffer = energyBuffer;
        this.energyDraw = energyDraw;
        this.energyGen = energyGen;
        this.integrity = integrity;
    }

    private static List<VoidcraftComponent> placeableList() {
        List<VoidcraftComponent> list = new ArrayList<>();
        for (VoidcraftComponent component : ALL) {
            if (component.placeable) {
                list.add(component);
            }
        }
        return java.util.Collections.unmodifiableList(list);
    }

    /**
     * The block meta value is returned and is also the index into {@link #ALL}.
     */
    public int getMeta() {
        return meta;
    }

    /**
     * The English display name is returned and is registered as the block name at pre-load.
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * The lang key prefix is returned for display names and tooltips, with block names using {@code <key>.name}.
     */
    public String getLangKey() {
        return langKey;
    }

    /**
     * The method returns whether this component is a placeable full block. Cover-only definitions are not placed in the
     * world, and their function is provided by a cover.
     */
    public boolean isPlaceable() {
        return placeable;
    }

    /**
     * The method returns true when this component exists only as a cover and is not a placeable block.
     */
    public boolean isCoverOnly() {
        return !placeable;
    }

    /**
     * The method returns true for the three frame tiers.
     *
     * <p>
     * Frame covers are limited by tier, and frame faces contribute integrity. All frames of a ship must be the same
     * tier.
     *
     * @return true for {@link #FRAME}, {@link #FRAME_2}, and {@link #FRAME_3}
     */
    public boolean isFrame() {
        return this == FRAME || this == FRAME_2 || this == FRAME_3;
    }

    /**
     * The method returns true when this entry is a controller or casing block of a GT multiblock component. The owning
     * structure is audited before digitization.
     */
    public boolean isMultiblock() {
        return multiblock;
    }

    /**
     * The method returns true for station-only infrastructure controllers.
     *
     * @return true for the Satellite Rail Launcher and the four star-infrastructure components, which live in a
     *         Voidbase rather than a flying ship
     */
    public boolean isStationOnlyMultiblock() {
        return this == SATELLITE_LAUNCHER || this == STELLAR_INJECTOR
            || this == CONTINUUM_STABILIZER
            || this == STELLAR_LENS
            || this == STABILIZATION_MATRIX;
    }

    /**
     * The technology tier level is returned from 1 through 3. Components are digitized up to the assembly-bay tier. For
     * frame tiers, this is also the highest cover tier the frame may host.
     */
    public int getTier() {
        return tier;
    }

    /** The technology tier is returned as a {@link VoidcraftTier}. */
    public VoidcraftTier getVoidcraftTier() {
        return VoidcraftTier.of(tier);
    }

    public long getMass() {
        return mass;
    }

    public long getThrust() {
        return thrust;
    }

    public long getCargoSlots() {
        return cargoSlots;
    }

    public long getMiningPower() {
        return miningPower;
    }

    public long getScanPower() {
        return scanPower;
    }

    public long getConstructionPower() {
        return constructionPower;
    }

    public long getStarlifterPower() {
        return starlifterPower;
    }

    public long getLogisticsPower() {
        return logisticsPower;
    }

    public long getEnergyBuffer() {
        return energyBuffer;
    }

    public long getEnergyDraw() {
        return energyDraw;
    }

    public long getEnergyGen() {
        return energyGen;
    }

    public long getIntegrity() {
        return integrity;
    }

    /**
     * The grid value is returned as meta + 1, with zero reserved for empty cells.
     */
    public int toGridValue() {
        return meta + 1;
    }

    /**
     * @param gridValue the value stored in the blueprint grid
     * @return the component, or empty for an unknown or empty value
     */
    public static Optional<VoidcraftComponent> fromGridValue(int gridValue) {
        int meta = gridValue - 1;
        if (meta < 0 || meta >= ALL.length) {
            return Optional.empty();
        }
        return Optional.of(ALL[meta]);
    }

    /**
     * @param meta the block meta value
     * @return the component for that meta, or empty for an invalid meta
     */
    public static Optional<VoidcraftComponent> fromMeta(int meta) {
        if (meta < 0 || meta >= ALL.length) {
            return Optional.empty();
        }
        return Optional.of(ALL[meta]);
    }

    @Override
    public String toString() {
        return "VoidcraftComponent[" + name() + " meta=" + meta + " placeable=" + placeable + "]";
    }

    static {
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i].meta != i) {
                throw new IllegalStateException("VoidcraftComponent meta mismatch at index " + i);
            }
        }
        if (!CONTROLLER.isPlaceable() || !FRAME.isPlaceable()) {
            throw new IllegalStateException("Controller and Frame must be placeable full blocks");
        }
        if (Arrays.stream(ALL)
            .anyMatch(c -> c.tier < VoidcraftTier.MIN || c.tier > VoidcraftTier.MAX)) {
            throw new IllegalStateException("Component tier outside Mk I..Mk III");
        }
        if (Arrays.stream(ALL)
            .anyMatch(c -> c.multiblock && !c.placeable)) {
            throw new IllegalStateException("Multiblock component blocks must be placeable");
        }
        if (Arrays.stream(ALL)
            .anyMatch(
                c -> c.mass < 0 || c.thrust < 0
                    || c.cargoSlots < 0
                    || c.miningPower < 0
                    || c.scanPower < 0
                    || c.constructionPower < 0
                    || c.starlifterPower < 0
                    || c.logisticsPower < 0
                    || c.energyBuffer < 0
                    || c.energyDraw < 0
                    || c.energyGen < 0
                    || c.integrity < 0)) {
            throw new IllegalStateException("Negative component stat");
        }
    }
}
