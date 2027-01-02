package tectech.voidcraft.ship;

import java.util.Optional;

/** Ship components and stats are defined as face-mounted covers. */
public enum VoidcraftCoverComponent {

    THRUSTER_NOZZLE(0, "Voidcraft Plasma Nozzle", "tt.voidcraft.cover.thruster_nozzle", VoidcraftComponent.ENGINE, 1, 4,
        100, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.STANDARD, 0, 0, 40, 0),

    /** Armor Plate Mk I (UIV): flat integrity (the ship's time limit in the USS). */
    ARMOR_PLATE(1, "Voidcraft Armor Plate Mk I", "tt.voidcraft.cover.armor_plate", VoidcraftComponent.FRAME, 1, 2, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 500, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    CARGO_POD(2, "Voidcraft Cargo Pod Mk I", "tt.voidcraft.cover.cargo_pod", VoidcraftComponent.CARGO_BAY, 1, 6, 0, 200,
        0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    MINING_ARRAY(3, "Voidcraft Mining Array Mk I", "tt.voidcraft.cover.mining_array", VoidcraftComponent.MINING_CENTRE,
        1, 8, 0, 0, 40, 0, 0, 0, 0, 8, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    /** Star Siphon Mk I (UIV): starlifter power (the SIPHON command). */
    STAR_SIPHON(4, "Voidcraft Star Siphon Mk I", "tt.voidcraft.cover.star_siphon", VoidcraftComponent.STARLIFTER_ARRAY,
        1, 16, 0, 0, 0, 0, 0, 40, 0, 16, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    SCANNER_DISH(5, "Voidcraft Scanner Dish Mk I", "tt.voidcraft.cover.scanner_dish",
        VoidcraftComponent.SPACETIME_SCANNER, 1, 6, 0, 0, 0, 40, 0, 0, 0, 8, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0,
        0, true, 0),

    FABRICATOR_UNIT(6, "Voidcraft Fabricator Unit Mk I", "tt.voidcraft.cover.fabricator_unit",
        VoidcraftComponent.CONSTRUCTION_ARM, 1, 10, 0, 0, 0, 0, 40, 0, 0, 8, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0,
        0, true, 0),

    /** Power Cell Mk I (UIV): energy buffer. */
    POWER_CELL(7, "Voidcraft Power Cell Mk I", "tt.voidcraft.cover.power_cell", VoidcraftComponent.REACTOR, 1, 4, 0, 0,
        0, 0, 0, 0, 0, 0, 400_000, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    /**
     * Repair Bay Mk I (UIV): the REPAIR command restores this many integrity per second (stations only), paying the
     * repair draw per point.
     */
    REPAIR_BAY(8, "Voidcraft Repair Bay Mk I", "tt.voidcraft.cover.repair_bay", VoidcraftComponent.REPAIR_BAY, 1, 12, 0,
        0, 0, 0, 0, 0, 0, 2000, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 1),

    SOLAR_PANEL(9, "Voidcraft Solar Panel", "tt.voidcraft.cover.solar_panel", VoidcraftComponent.SOLAR_PANEL, 1, 4, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 120, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0),

    CARGO_DRONE_BAY(10, "Voidcraft Cargo Drone Bay Mk I", "tt.voidcraft.cover.cargo_drone_bay",
        VoidcraftComponent.CARGO_DRONE_BAY, 1, 8, 0, 0, 0, 0, 0, 0, 40, 0, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0,
        0, true, 0),

    FUSION_REACTOR(11, "Voidcraft Fusion Reactor", "tt.voidcraft.cover.fusion_reactor",
        VoidcraftComponent.FUSION_REACTOR, 2, 20, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1_500, 0, VoidcraftEngineType.NONE, 0,
        5000, 0, 0),

    ANTIMATTER_REACTOR(12, "Voidcraft Antimatter Reactor", "tt.voidcraft.cover.antimatter_reactor",
        VoidcraftComponent.ANTIMATTER_REACTOR, 3, 30, 0, 0, 0, 0, 0, 0, 0, 0, 0, 8_000, 0, VoidcraftEngineType.NONE, 0,
        2500, 0, 0),

    /** Ion Drive (UIV): sips Xenon, but needs a real power plant (heavy draw while travelling). */
    ION_THRUSTER(13, "Voidcraft Ion Drive", "tt.voidcraft.cover.ion_thruster", VoidcraftComponent.ION_THRUSTER, 1, 3,
        180, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.ION, 0, 0, 300, 1),

    /** Fusion Torch (UMV): very fast, burns Helium-3, wears the hull while firing. */
    FUSION_TORCH(14, "Voidcraft Fusion Torch", "tt.voidcraft.cover.fusion_torch", VoidcraftComponent.FUSION_TORCH, 2,
        12, 1_400, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.FUSION, 0, 0, 80, 120),

    ANTIMATTER_ENGINE(15, "Voidcraft Antimatter Torch", "tt.voidcraft.cover.antimatter_engine",
        VoidcraftComponent.ANTIMATTER_ENGINE, 3, 20, 4_000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        VoidcraftEngineType.ANTIMATTER, 0, 0, 200, 300),

    /** Fuel Storage Mk I (UIV): fuel tank capacity in mB (the Gateway launches only with a full tank). */
    FUEL_STORAGE(16, "Voidcraft Fuel Storage Mk I", "tt.voidcraft.cover.fuel_storage", VoidcraftComponent.FUEL_STORAGE,
        1, 8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.NONE, 10_000, 0, 0, 0, true, 0),

    /** Armor Plate Mk II (UMV): flat integrity (the ship's time limit in the USS). */
    ARMOR_PLATE_2(17, "Voidcraft Armor Plate Mk II", "tt.voidcraft.cover.armor_plate_2", VoidcraftComponent.FRAME, 2, 3,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2000, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    /** Armor Plate Mk III (UXV): flat integrity (the ship's time limit in the USS). */
    ARMOR_PLATE_3(18, "Voidcraft Armor Plate Mk III", "tt.voidcraft.cover.armor_plate_3", VoidcraftComponent.FRAME, 3,
        4, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 8000, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    CARGO_POD_2(19, "Voidcraft Cargo Pod Mk II", "tt.voidcraft.cover.cargo_pod_2", VoidcraftComponent.CARGO_BAY, 2, 8,
        0, 800, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    CARGO_POD_3(20, "Voidcraft Cargo Pod Mk III", "tt.voidcraft.cover.cargo_pod_3", VoidcraftComponent.CARGO_BAY, 3, 10,
        0, 3200, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    /** Fuel Storage Mk II (UMV): fuel tank capacity in mB (the Gateway launches only with a full tank). */
    FUEL_STORAGE_2(21, "Voidcraft Fuel Storage Mk II", "tt.voidcraft.cover.fuel_storage_2",
        VoidcraftComponent.FUEL_STORAGE, 2, 10, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.NONE, 40_000, 0, 0,
        0, true, 0),

    /** Fuel Storage Mk III (UXV): fuel tank capacity in mB (the Gateway launches only with a full tank). */
    FUEL_STORAGE_3(22, "Voidcraft Fuel Storage Mk III", "tt.voidcraft.cover.fuel_storage_3",
        VoidcraftComponent.FUEL_STORAGE, 3, 12, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.NONE, 160_000, 0,
        0, 0, true, 0),

    /** Power Cell Mk II (UMV): energy buffer. */
    POWER_CELL_2(23, "Voidcraft Power Cell Mk II", "tt.voidcraft.cover.power_cell_2", VoidcraftComponent.REACTOR, 2, 5,
        0, 0, 0, 0, 0, 0, 0, 0, 1_600_000, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    /** Power Cell Mk III (UXV): energy buffer. */
    POWER_CELL_3(24, "Voidcraft Power Cell Mk III", "tt.voidcraft.cover.power_cell_3", VoidcraftComponent.REACTOR, 3, 6,
        0, 0, 0, 0, 0, 0, 0, 0, 6_400_000, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 0),

    MINING_ARRAY_2(25, "Voidcraft Mining Array Mk II", "tt.voidcraft.cover.mining_array_2",
        VoidcraftComponent.MINING_CENTRE, 2, 10, 0, 0, 160, 0, 0, 0, 0, 24, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0,
        0, true, 0),

    MINING_ARRAY_3(26, "Voidcraft Mining Array Mk III", "tt.voidcraft.cover.mining_array_3",
        VoidcraftComponent.MINING_CENTRE, 3, 12, 0, 0, 640, 0, 0, 0, 0, 72, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0,
        0, true, 0),

    /** Star Siphon Mk II (UMV): starlifter power (the SIPHON command). */
    STAR_SIPHON_2(27, "Voidcraft Star Siphon Mk II", "tt.voidcraft.cover.star_siphon_2",
        VoidcraftComponent.STARLIFTER_ARRAY, 2, 20, 0, 0, 0, 0, 0, 160, 0, 48, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0,
        0, 0, true, 0),

    /** Star Siphon Mk III (UXV): starlifter power (the SIPHON command). */
    STAR_SIPHON_3(28, "Voidcraft Star Siphon Mk III", "tt.voidcraft.cover.star_siphon_3",
        VoidcraftComponent.STARLIFTER_ARRAY, 3, 24, 0, 0, 0, 0, 0, 640, 0, 144, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0,
        0, 0, true, 0),

    SCANNER_DISH_2(29, "Voidcraft Scanner Dish Mk II", "tt.voidcraft.cover.scanner_dish_2",
        VoidcraftComponent.SPACETIME_SCANNER, 2, 8, 0, 0, 0, 160, 0, 0, 0, 24, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0,
        0, 0, true, 0),

    SCANNER_DISH_3(30, "Voidcraft Scanner Dish Mk III", "tt.voidcraft.cover.scanner_dish_3",
        VoidcraftComponent.SPACETIME_SCANNER, 3, 10, 0, 0, 0, 640, 0, 0, 0, 72, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0,
        0, 0, true, 0),

    FABRICATOR_UNIT_2(31, "Voidcraft Fabricator Unit Mk II", "tt.voidcraft.cover.fabricator_unit_2",
        VoidcraftComponent.CONSTRUCTION_ARM, 2, 12, 0, 0, 0, 0, 160, 0, 0, 24, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0,
        0, 0, true, 0),

    FABRICATOR_UNIT_3(32, "Voidcraft Fabricator Unit Mk III", "tt.voidcraft.cover.fabricator_unit_3",
        VoidcraftComponent.CONSTRUCTION_ARM, 3, 15, 0, 0, 0, 0, 640, 0, 0, 72, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0,
        0, 0, true, 0),

    CARGO_DRONE_BAY_2(33, "Voidcraft Cargo Drone Bay Mk II", "tt.voidcraft.cover.cargo_drone_bay_2",
        VoidcraftComponent.CARGO_DRONE_BAY, 2, 10, 0, 0, 0, 0, 0, 0, 160, 0, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0,
        0, true, 0),

    CARGO_DRONE_BAY_3(34, "Voidcraft Cargo Drone Bay Mk III", "tt.voidcraft.cover.cargo_drone_bay_3",
        VoidcraftComponent.CARGO_DRONE_BAY, 3, 12, 0, 0, 0, 0, 0, 0, 640, 0, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0,
        0, true, 0),

    /**
     * Repair Bay Mk II (UMV): the REPAIR command restores this many integrity per second (stations only), paying the
     * repair draw per point.
     */
    REPAIR_BAY_2(35, "Voidcraft Repair Bay Mk II", "tt.voidcraft.cover.repair_bay_2", VoidcraftComponent.REPAIR_BAY, 2,
        15, 0, 0, 0, 0, 0, 0, 0, 8000, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 4),

    /**
     * Repair Bay Mk III (UXV): the REPAIR command restores this many integrity per second (stations only), paying the
     * repair draw per point.
     */
    REPAIR_BAY_3(36, "Voidcraft Repair Bay Mk III", "tt.voidcraft.cover.repair_bay_3", VoidcraftComponent.REPAIR_BAY, 3,
        18, 0, 0, 0, 0, 0, 0, 0, 32_000, 0, 0, 0, VoidcraftEngineType.NONE, 0, 0, 0, 0, true, 16),

    FUSION_ROCKET(37, "Voidcraft Fusion Rocket", "tt.voidcraft.cover.fusion_rocket", VoidcraftComponent.FUSION_ROCKET,
        1, 8, 450, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.FUSION_ROCKET, 0, 0, 30, 40),

    MAGNETOPLASMA_DRIVE(38, "Voidcraft Magnetoplasma Drive", "tt.voidcraft.cover.magnetoplasma_drive",
        VoidcraftComponent.MAGNETOPLASMA_DRIVE, 2, 5, 600, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        VoidcraftEngineType.MAGNETOPLASMA, 0, 0, 1_200, 4),

    LIGHT_SAIL(39, "Voidcraft Light Sail", "tt.voidcraft.cover.light_sail", VoidcraftComponent.LIGHT_SAIL, 2, 2, 300, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.SAIL, 0, 0, 0, 0),

    FIELD_DRIVE(40, "Voidcraft Field Drive", "tt.voidcraft.cover.field_drive", VoidcraftComponent.FIELD_DRIVE, 3, 6,
        2_000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, VoidcraftEngineType.FIELD, 0, 0, 6_000, 0),

    FISSION_REACTOR(41, "Voidcraft Fission Reactor", "tt.voidcraft.cover.fission_reactor",
        VoidcraftComponent.FISSION_REACTOR, 1, 16, 0, 0, 0, 0, 0, 0, 0, 0, 0, 400, 0, VoidcraftEngineType.NONE, 0,
        1_440, 0, 0),

    STELLAR_CONCENTRATOR(42, "Voidcraft Stellar Concentrator", "tt.voidcraft.cover.stellar_concentrator",
        VoidcraftComponent.STELLAR_CONCENTRATOR, 2, 10, 0, 0, 0, 0, 0, 0, 0, 0, 0, 600, 0, VoidcraftEngineType.NONE, 0,
        0, 0, 0),

    /** Dyson Receiver (UMV): power beamed from the star's Dyson Swarm, scaled by how full the swarm is. */
    DYSON_RECEIVER(43, "Voidcraft Dyson Receiver", "tt.voidcraft.cover.dyson_receiver",
        VoidcraftComponent.DYSON_RECEIVER, 2, 6, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2_000, 0, VoidcraftEngineType.NONE, 0, 0, 0,
        0),

    /** Hawking Collector (UXV): huge output at compact remnants (black holes, neutron stars), nothing elsewhere. */
    HAWKING_COLLECTOR(44, "Voidcraft Hawking Collector", "tt.voidcraft.cover.hawking_collector",
        VoidcraftComponent.HAWKING_COLLECTOR, 3, 25, 0, 0, 0, 0, 0, 0, 0, 0, 0, 10_000, 0, VoidcraftEngineType.NONE, 0,
        0, 0, 0);

    /** All covers, in id order. */
    public static final VoidcraftCoverComponent[] ALL = values();

    private final int id;
    private final String displayName;
    private final String langKey;
    private final VoidcraftComponent mirroredComponent;
    private final int tier;
    private final long mass;
    private final long thrust;
    private final long cargoSlots;
    private final long miningPower;
    private final long scanPower;
    private final long constructionPower;
    private final long starlifterPower;
    /** Logistics power (the Cargo Drone Bay): 1 power = 1 cargo unit transferred per second (SEND / TAKE). */
    private final long logisticsPower;
    private final long energyDraw;
    private final long energyBuffer;
    private final long energyGen;
    private final long integrity;
    private final VoidcraftEngineType engineType;
    private final long fuelCapacity;
    private final long launchFuel;
    private final long travelEnergyPerTick;
    private final long travelFuelPerTick;
    /** True for the Mk I / Mk II / Mk III variants of a utility function (the engines and reactors are unmarked). */
    private final boolean marked;
    private final long repairRate;

    VoidcraftCoverComponent(int id, String displayName, String langKey, VoidcraftComponent mirroredComponent, int tier,
        long mass, long thrust, long cargoSlots, long miningPower, long scanPower, long constructionPower,
        long starlifterPower, long logisticsPower, long energyDraw, long energyBuffer, long energyGen, long integrity,
        VoidcraftEngineType engineType, long fuelCapacity, long launchFuel, long travelEnergyPerTick,
        long travelFuelPerTick) {
        this(
            id,
            displayName,
            langKey,
            mirroredComponent,
            tier,
            mass,
            thrust,
            cargoSlots,
            miningPower,
            scanPower,
            constructionPower,
            starlifterPower,
            logisticsPower,
            energyDraw,
            energyBuffer,
            energyGen,
            integrity,
            engineType,
            fuelCapacity,
            launchFuel,
            travelEnergyPerTick,
            travelFuelPerTick,
            false,
            0L);
    }

    VoidcraftCoverComponent(int id, String displayName, String langKey, VoidcraftComponent mirroredComponent, int tier,
        long mass, long thrust, long cargoSlots, long miningPower, long scanPower, long constructionPower,
        long starlifterPower, long logisticsPower, long energyDraw, long energyBuffer, long energyGen, long integrity,
        VoidcraftEngineType engineType, long fuelCapacity, long launchFuel, long travelEnergyPerTick,
        long travelFuelPerTick, boolean marked, long repairRate) {
        this.marked = marked;
        this.repairRate = repairRate;
        this.id = id;
        this.displayName = displayName;
        this.langKey = langKey;
        this.mirroredComponent = mirroredComponent;
        this.tier = tier;
        this.mass = mass;
        this.thrust = thrust;
        this.cargoSlots = cargoSlots;
        this.miningPower = miningPower;
        this.scanPower = scanPower;
        this.constructionPower = constructionPower;
        this.starlifterPower = starlifterPower;
        this.logisticsPower = logisticsPower;
        this.energyDraw = energyDraw;
        this.energyBuffer = energyBuffer;
        this.energyGen = energyGen;
        this.integrity = integrity;
        this.engineType = engineType;
        this.fuelCapacity = fuelCapacity;
        this.launchFuel = launchFuel;
        this.travelEnergyPerTick = travelEnergyPerTick;
        this.travelFuelPerTick = travelFuelPerTick;
    }

    public int getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getLangKey() {
        return langKey;
    }

    public VoidcraftComponent getMirroredComponent() {
        return mirroredComponent;
    }

    public int getTier() {
        return tier;
    }

    public VoidcraftTier getVoidcraftTier() {
        return VoidcraftTier.of(tier);
    }

    public boolean isMarked() {
        return marked;
    }

    public VoidcraftComponent getFamily() {
        return mirroredComponent;
    }

    /**
     * @return the Mk I / II / III variants of this cover's function in tier order (just this cover when unmarked).
     */
    public java.util.List<VoidcraftCoverComponent> variants() {
        java.util.List<VoidcraftCoverComponent> list = new java.util.ArrayList<>();
        for (VoidcraftCoverComponent cover : ALL) {
            if (cover.mirroredComponent == mirroredComponent) {
                list.add(cover);
            }
        }
        list.sort(java.util.Comparator.comparingInt(VoidcraftCoverComponent::getTier));
        return list;
    }

    public long getRepairRate() {
        return repairRate;
    }

    /** @return true when this cover is a repair bay of any mark. */
    public boolean isRepairBay() {
        return repairRate > 0L;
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

    public long getEnergyDraw() {
        return energyDraw;
    }

    public long getEnergyBuffer() {
        return energyBuffer;
    }

    public long getEnergyGen() {
        return energyGen;
    }

    /**
     * @return what this cover's generation depends on: the star's brightness (Solar Panel, Stellar Concentrator), the
     *         Dyson Swarm (Dyson Receiver), compact remnants (Hawking Collector), or nothing (the reactors and every
     *         non-generator).
     */
    public VoidcraftPowerSource getPowerSource() {
        switch (this) {
            case SOLAR_PANEL:
            case STELLAR_CONCENTRATOR:
                return VoidcraftPowerSource.STARLIGHT;
            case DYSON_RECEIVER:
                return VoidcraftPowerSource.DYSON;
            case HAWKING_COLLECTOR:
                return VoidcraftPowerSource.REMNANT;
            default:
                return VoidcraftPowerSource.FLAT;
        }
    }

    /** @return true when this cover generates energy (any power source). */
    public boolean isGenerator() {
        return energyGen > 0L;
    }

    public long getIntegrity() {
        return integrity;
    }

    public VoidcraftEngineType getEngineType() {
        return engineType;
    }

    /** @return true when this cover is an engine (thruster) cover of any family. */
    public boolean isEngine() {
        return engineType != VoidcraftEngineType.NONE;
    }

    /**
     * @return the fuel tank capacity in mB, or 0 for a non-fuel-storage cover
     */
    public long getFuelCapacity() {
        return fuelCapacity;
    }

    public boolean isReactor() {
        return launchFuel > 0L;
    }

    /**
     * @return the reactor launch fuel per mounted unit in mB, or 0 for a non-reactor cover
     */
    public long getLaunchFuel() {
        return launchFuel;
    }

    public long getTravelEnergyPerTick() {
        return travelEnergyPerTick;
    }

    public long getTravelFuelPerTick() {
        return travelFuelPerTick;
    }

    public int toGridValue() {
        return id + 1;
    }

    /** Recover the cover from a grid value (0 = empty face, out of range = invalid). */
    public static Optional<VoidcraftCoverComponent> fromGridValue(int value) {
        int id = value - 1;
        if (id < 0 || id >= ALL.length) {
            return Optional.empty();
        }
        return Optional.of(ALL[id]);
    }

    /**
     * @param engineTypeId the family id ({@link VoidcraftEngineType})
     * @return the family's engine cover, or empty for {@link VoidcraftEngineType#NONE}
     */
    public static Optional<VoidcraftCoverComponent> engineCoverOf(int engineTypeId) {
        VoidcraftEngineType type = VoidcraftEngineType.byId(engineTypeId);
        if (type == VoidcraftEngineType.NONE) {
            return Optional.empty();
        }
        for (VoidcraftCoverComponent cover : ALL) {
            if (cover.isEngine() && cover.getEngineType() == type) {
                return Optional.of(cover);
            }
        }
        return Optional.empty();
    }

    static {
        for (VoidcraftCoverComponent component : ALL) {
            if (component.id != ordinalOf(component)) {
                throw new IllegalStateException("Cover id mismatch: " + component);
            }
            if (component.mass < 0 || component.thrust < 0
                || component.cargoSlots < 0
                || component.miningPower < 0
                || component.scanPower < 0
                || component.constructionPower < 0
                || component.starlifterPower < 0
                || component.logisticsPower < 0
                || component.energyDraw < 0
                || component.energyBuffer < 0
                || component.energyGen < 0
                || component.integrity < 0
                || component.fuelCapacity < 0
                || component.launchFuel < 0
                || component.travelEnergyPerTick < 0
                || component.travelFuelPerTick < 0) {
                throw new IllegalStateException("Cover stats must not be negative: " + component);
            }
            if (component.tier < 0 || component.tier > VoidcraftComponentRegistry.MAX_TIER) {
                throw new IllegalStateException("Cover tier out of range: " + component);
            }
            if (component.tier < VoidcraftTier.MIN || component.repairRate < 0) {
                throw new IllegalStateException("Cover tier below Mk I or negative repair rate: " + component);
            }
            java.util.List<VoidcraftCoverComponent> variants = component.variants();
            if (component.marked) {
                if (variants.size() != VoidcraftTier.MAX) {
                    throw new IllegalStateException("Marked cover family needs one variant per tier: " + component);
                }
                for (int t = 0; t < variants.size(); t++) {
                    if (variants.get(t).tier != t + 1 || !variants.get(t).marked) {
                        throw new IllegalStateException("Marked cover family tiers out of order: " + component);
                    }
                }
            } else if (variants.size() != 1) {
                throw new IllegalStateException("Unmarked cover must be alone in its family: " + component);
            }
            if (component.getMirroredComponent() == VoidcraftComponent.CONTROLLER) {
                throw new IllegalStateException("No cover may mirror the controller: " + component);
            }
            if (component.isEngine()) {
                long familyCount = 0L;
                for (VoidcraftCoverComponent other : ALL) {
                    if (other.isEngine() && other.getEngineType() == component.getEngineType()) {
                        familyCount++;
                    }
                }
                if (familyCount != 1L) {
                    throw new IllegalStateException("Engine family must have exactly one cover: " + component);
                }
            }
        }
    }

    private static int ordinalOf(VoidcraftCoverComponent component) {
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i] == component) {
                return i;
            }
        }
        return -1;
    }
}
