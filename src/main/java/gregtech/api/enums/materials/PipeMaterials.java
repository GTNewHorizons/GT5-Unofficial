package gregtech.api.enums.materials;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.MaterialBuilder;
import com.ruling_0.materiallib.api.MaterialLibAPI;
import com.ruling_0.materiallib.api.Shape;
import com.ruling_0.materiallib.api.TextureSet;

import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;

/// Wire, cable, fluid pipe and item pipe stats, one row per material, applied as [PipeProperties] values. The
/// values are exact literals, not derived.
///
/// Wooden and High Pressure fluid pipes come in three sizes whose capacities follow no formula, so they use the
/// per-size constants here instead of [PipeProperties#BASE_PIPE_FLOW]. High Pressure pipes use Redstone's pipe
/// shapes but contain no Redstone and are never recycled ([#isHighPressurePipe]).
///
/// Rows are keyed by material name. The declarations of these materials in [Materials] start from [#newMaterial],
/// which applies the rows to the builder, and [#checkDeclared] fails preInit for a row whose material was declared any
/// other way.
public class PipeMaterials {

    /// Fluid capacities (small, medium, large) of the wooden fluid pipes.
    public static final int[] WOOD_FLUID_PIPE_CAPACITY = { 10, 30, 60 };
    /// Maximum fluid temperature of the wooden fluid pipes, which also are not gas-proof.
    public static final int WOOD_FLUID_PIPE_HEAT_RESISTANCE = 350;
    /// Fluid capacities (small, medium, large) of the High Pressure (Redstone) fluid pipes.
    public static final int[] HIGH_PRESSURE_FLUID_PIPE_CAPACITY = { 4800, 7200, 9600 };
    /// Maximum fluid temperature of the High Pressure (Redstone) fluid pipes.
    public static final int HIGH_PRESSURE_FLUID_PIPE_HEAT_RESISTANCE = 1500;

    /// Whether the (`prefix`, `material`) pair is one of the High Pressure fluid pipes.
    public static boolean isHighPressurePipe(OrePrefixes prefix, Material material) {
        return material == Materials.Redstone
            && (prefix == OrePrefixes.pipeSmall || prefix == OrePrefixes.pipeMedium || prefix == OrePrefixes.pipeLarge);
    }

    private record WireCable(String name, int cableLoss, int amperage, long voltage) {}

    private record WireOnly(String name, int wireLoss, int amperage, long voltage, boolean shock) {}

    private record FluidPipe(String name, int baseCapacity, int heatResistance) {}

    private record ItemPipe(String name, int hugeSlots, boolean smallPipes) {}

    private static final Map<String, List<Consumer<MaterialBuilder>>> ROWS = new HashMap<>();
    private static final Set<String> DECLARED = new HashSet<>();

    static {
        addWireCables();
        addFluidPipes();
        addItemPipes();
    }

    /// Starts the declaration of GregTech material `name` with its pipe rows applied.
    static MaterialBuilder newMaterial(String name, TextureSet textureSet) {
        List<Consumer<MaterialBuilder>> rows = ROWS.get(name);
        if (rows == null) throw new IllegalArgumentException(name + " has no pipe rows");
        MaterialBuilder builder = MaterialLibAPI.newMaterial(Mods.GregTech.ID, name, textureSet);
        rows.forEach(row -> row.accept(builder));
        DECLARED.add(name);
        return builder;
    }

    /// Throws when a material with pipe rows was not declared through [#newMaterial].
    public static void checkDeclared() {
        Set<String> missing = new TreeSet<>(ROWS.keySet());
        missing.removeAll(DECLARED);
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Materials with pipe rows not declared through PipeMaterials: " + missing);
        }
    }

    private static void add(String name, Consumer<MaterialBuilder> row) {
        ROWS.computeIfAbsent(name, k -> new ArrayList<>())
            .add(row);
    }

    // spotless:off
    private static void addWireCables() {
        WireCable[] wireCables = {
            new WireCable("RedAlloy", 0, 1, TierEU.ULV),
            new WireCable("Cobalt", 1, 2, TierEU.LV),
            new WireCable("Lead", 2, 2, TierEU.LV),
            new WireCable("Tin", 1, 1, TierEU.LV),
            new WireCable("Zinc", 1, 1, TierEU.LV),
            new WireCable("SolderingAlloy", 1, 1, TierEU.LV),
            new WireCable("RedstoneAlloy", 0, 1, TierEU.LV),
            new WireCable("Iron", 3, 2, TierEU.MV),
            new WireCable("Nickel", 3, 3, TierEU.MV),
            new WireCable("Cupronickel", 3, 4, TierEU.MV),
            new WireCable("Copper", 2, 1, TierEU.MV),
            new WireCable("AnnealedCopper", 1, 1, TierEU.MV),
            new WireCable("ElectricalSteel", 1, 3, TierEU.MV),
            new WireCable("Kanthal", 3, 5, TierEU.HV),
            new WireCable("Gold", 2, 3, TierEU.HV),
            new WireCable("Electrum", 1, 2, TierEU.HV),
            new WireCable("Silver", 1, 1, TierEU.HV),
            new WireCable("BlueAlloy", 1, 2, TierEU.HV),
            new WireCable("EnergeticAlloy", 1, 4, TierEU.HV),
            new WireCable("Nichrome", 4, 6, TierEU.EV),
            new WireCable("Steel", 3, 2, TierEU.EV),
            new WireCable("BlackSteel", 1, 4, TierEU.EV),
            new WireCable("Titanium", 2, 4, TierEU.EV),
            new WireCable("Aluminium", 1, 1, TierEU.EV),
            new WireCable("TPVAlloy", 1, 6, TierEU.EV),
            new WireCable("VibrantAlloy", 3, 6, TierEU.EV),
            new WireCable("Platinum", 1, 2, TierEU.IV),
            new WireCable("TungstenSteel", 4, 4, TierEU.IV),
            new WireCable("Tungsten", 2, 6, TierEU.IV),
            new WireCable("EndSteel", 3, 6, TierEU.IV),
            new WireCable("Osmium", 2, 4, TierEU.LuV),
            new WireCable("HSSG", 2, 4, TierEU.LuV),
            new WireCable("NiobiumTitanium", 2, 4, TierEU.LuV),
            new WireCable("VanadiumGallium", 4, 4, TierEU.LuV),
            new WireCable("YttriumBariumCuprate", 3, 6, TierEU.LuV),
            new WireCable("MelodicAlloy", 2, 4, TierEU.LuV),
            new WireCable("HSSE", 4, 6, TierEU.LuV),
            new WireCable("Naquadah", 2, 2, TierEU.ZPM),
            new WireCable("Signalium", 8, 12, TierEU.ZPM),
            new WireCable("Trinium", 3, 6, TierEU.ZPM),
            new WireCable("Osmiridium", 1, 16, TierEU.ZPM),
            new WireCable("NaquadahAlloy", 4, 6, TierEU.UV),
            new WireCable("Duranium", 2, 4, TierEU.UV),
            new WireCable("Lumiium", 16, 8, TierEU.UV),
            new WireCable("StellarAlloy", 12, 12, TierEU.UV),
            new WireCable("ElectrumFlux", 3, 6, TierEU.UV),
            new WireCable("Bedrockium", 6, 3, TierEU.UHV),
            new WireCable("HSSS", 4, 8, TierEU.UHV),
            new WireCable("Draconium", 32, 8, TierEU.UEV),
            new WireCable("NetherStar", 16, 4, TierEU.UIV),
            new WireCable("Quantium", 32, 4, TierEU.UMV),
            new WireCable("BlackPlutonium", 8, 8, TierEU.UXV),
        };

        WireOnly[] wireOnly = {
            new WireOnly("Graphene", 2, 1, TierEU.IV, false),
            new WireOnly("Ichorium", 8, 12, TierEU.UHV, false),
            new WireOnly("Hypogen", 0, 8, TierEU.UIV, false),
            new WireOnly("DraconiumAwakened", 64, 8, TierEU.MAX, true),
            new WireOnly("Infinity", 0, 8192, TierEU.MAX, false),
            new WireOnly("SpaceTime", 0, 1_000_000, TierEU.MAX, false),
        };

        WireOnly[] superconductorBases = {
            new WireOnly("Pentacadmiummagnesiumhexaoxid", 2, 1, TierEU.MV, true),
            new WireOnly("Titaniumonabariumdecacoppereikosaoxid", 8, 2, TierEU.HV, true),
            new WireOnly("Uraniumtriplatinid", 16, 3, TierEU.EV, true),
            new WireOnly("Vanadiumtriindinid", 64, 4, TierEU.IV, true),
            new WireOnly("Tetraindiumditindibariumtitaniumheptacoppertetrakaidekaoxid", 256, 6, TierEU.LuV, true),
            new WireOnly("Tetranaquadahdiindiumhexaplatiumosminid", 1024, 8, TierEU.ZPM, true),
            new WireOnly("Longasssuperconductornameforuvwire", 4096, 12, TierEU.UV, true),
            new WireOnly("Longasssuperconductornameforuhvwire", 16384, 16, TierEU.UHV, true),
            new WireOnly("SuperconductorUEVBase", 65536, 24, TierEU.UEV, true),
            new WireOnly("SuperconductorUIVBase", 262144, 32, TierEU.UIV, true),
            new WireOnly("SuperconductorUMVBase", 1_048_576, 32, TierEU.UMV, true),
        };

        WireOnly[] superconductorMarkers = {
            new WireOnly("SuperconductorMV", 0, 4, TierEU.MV, false),
            new WireOnly("SuperconductorHV", 0, 6, TierEU.HV, false),
            new WireOnly("SuperconductorEV", 0, 8, TierEU.EV, false),
            new WireOnly("SuperconductorIV", 0, 12, TierEU.IV, false),
            new WireOnly("SuperconductorLuV", 0, 16, TierEU.LuV, false),
            new WireOnly("SuperconductorZPM", 0, 24, TierEU.ZPM, false),
            new WireOnly("SuperconductorUV", 0, 32, TierEU.UV, false),
            new WireOnly("Superconductor", 0, 48, TierEU.UHV, false),
            new WireOnly("SuperconductorUEV", 0, 64, TierEU.UEV, false),
            new WireOnly("SuperconductorUIV", 0, 64, TierEU.UIV, false),
            new WireOnly("SuperconductorUMV", 0, 64, TierEU.UMV, false),
        };
        // spotless:on

        for (WireCable row : wireCables) {
            add(
                row.name(),
                builder -> builder.setProperty(PipeProperties.BASE_CABLE_AMP, row.amperage())
                    .setProperty(PipeProperties.BASE_CABLE_VOLT, row.voltage())
                    .setProperty(PipeProperties.BASE_CABLE_LOSS, row.cableLoss())
                    .generateShapes(wireShapes())
                    .generateShapes(cableShapes()));
        }
        // These wires break the twice-cable-loss default: the two redstone alloys pair lossless cables with
        // lossy wires, and the rest carry at least four times their cable loss.
        add("RedAlloy", builder -> builder.setProperty(PipeProperties.WIRE_LOSS, 1));
        add("RedstoneAlloy", builder -> builder.setProperty(PipeProperties.WIRE_LOSS, 2));
        add("Signalium", builder -> builder.setProperty(PipeProperties.WIRE_LOSS, 32));
        add("Lumiium", builder -> builder.setProperty(PipeProperties.WIRE_LOSS, 64));
        add("Bedrockium", builder -> builder.setProperty(PipeProperties.WIRE_LOSS, 48));
        add("Quantium", builder -> builder.setProperty(PipeProperties.WIRE_LOSS, 128));
        add("BlackPlutonium", builder -> builder.setProperty(PipeProperties.WIRE_LOSS, 32));

        for (WireOnly[] rows : new WireOnly[][] { wireOnly, superconductorBases, superconductorMarkers }) {
            for (WireOnly row : rows) {
                add(row.name(), builder -> {
                    builder.setProperty(PipeProperties.BASE_CABLE_AMP, row.amperage())
                        .setProperty(PipeProperties.BASE_CABLE_VOLT, row.voltage())
                        .setProperty(PipeProperties.WIRE_LOSS, row.wireLoss())
                        .setProperty(PipeProperties.NO_CABLE, true)
                        .generateShapes(wireShapes());
                    if (!row.shock()) builder.setProperty(PipeProperties.NO_SHOCK, true);
                });
            }
        }
    }

    /// Returns the six wire shapes. A material carrying any of them carries all six.
    public static Shape[] wireShapes() {
        return new Shape[] { TEBlockShapes.wireGt01, TEBlockShapes.wireGt02, TEBlockShapes.wireGt04,
            TEBlockShapes.wireGt08, TEBlockShapes.wireGt12, TEBlockShapes.wireGt16 };
    }

    private static Shape[] cableShapes() {
        return new Shape[] { TEBlockShapes.cableGt01, TEBlockShapes.cableGt02, TEBlockShapes.cableGt04,
            TEBlockShapes.cableGt08, TEBlockShapes.cableGt12, TEBlockShapes.cableGt16 };
    }

    // spotless:off
    private static void addFluidPipes() {
        FluidPipe[] fluidPipes = {
            new FluidPipe("Copper", 20, 1000),
            new FluidPipe("Bronze", 120, 2000),
            new FluidPipe("Steel", 240, 2500),
            new FluidPipe("StainlessSteel", 360, 3000),
            new FluidPipe("Titanium", 480, 5000),
            new FluidPipe("TungstenSteel", 600, 7500),
            new FluidPipe("Polybenzimidazole", 600, 1000),
            new FluidPipe("Plastic", 360, 350),
            new FluidPipe("NiobiumTitanium", 900, 2900),
            new FluidPipe("Enderium", 1800, 15000),
            new FluidPipe("Naquadah", 9000, 19000),
            new FluidPipe("Neutronium", 16800, 1_000_000),
            new FluidPipe("NetherStar", 19200, 1_000_000),
            new FluidPipe("MysteriousCrystal", 24000, 1_000_000),
            new FluidPipe("DraconiumAwakened", 45000, 10_000_000),
            new FluidPipe("Infinity", 60000, 10_000_000),
            new FluidPipe("CastIron", 180, 2250),
            new FluidPipe("Polytetrafluoroethylene", 480, 600),
            new FluidPipe("SpaceTime", 250000, Integer.MAX_VALUE),
            new FluidPipe("TranscendentMetal", 220000, Integer.MAX_VALUE),
            new FluidPipe("RadoxPoly", 5000, 1500),
            // These capacities are the medium pipe's per-tick share of a per-second throughput,
            // 12 * (throughput / 20) with truncating division.
            new FluidPipe("Staballoy", 7500, 7500),
            new FluidPipe("Tantalloy60", 6000, 4250),
            new FluidPipe("Tantalloy61", 7200, 5800),
            new FluidPipe("Void", 960, 25000),
            new FluidPipe("Europium", 7200, 7500),
            new FluidPipe("Potin", 300, 2000),
            new FluidPipe("MaragingSteel300", 8400, 2500),
            new FluidPipe("MaragingSteel350", 9600, 2500),
            new FluidPipe("Inconel690", 9000, 4800),
            new FluidPipe("Inconel792", 9600, 5500),
            new FluidPipe("HastelloyX", 12000, 4200),
            new FluidPipe("TriniumNaquadahCarbonite", 12, 250000),
            new FluidPipe("Tungsten", 2592, 7200),
            new FluidPipe("DarkSteel", 1392, 2750),
            new FluidPipe("Clay", 60, 500),
            new FluidPipe("Lead", 204, 1200),
            new FluidPipe("Incoloy-903", 15000, 8000),
        };
        // spotless:on

        for (FluidPipe row : fluidPipes) {
            add(row.name(), builder -> {
                builder.setProperty(PipeProperties.BASE_PIPE_FLOW, row.baseCapacity())
                    .setProperty(PipeProperties.PIPE_HEAT_RESISTANCE, row.heatResistance());
                // The properties stay unconditional. Only the shapes need the parent mod.
                if (row.name()
                    .equals("Void") && !Mods.Thaumcraft.isModLoaded()) return;
                if (row.name()
                    .equals("DarkSteel") && !Mods.EnderIO.isModLoaded()) return;
                builder.generateShapes(
                    TEBlockShapes.pipeTiny,
                    TEBlockShapes.pipeSmall,
                    TEBlockShapes.pipeMedium,
                    TEBlockShapes.pipeLarge,
                    TEBlockShapes.pipeHuge,
                    TEBlockShapes.pipeQuadruple,
                    TEBlockShapes.pipeNonuple);
            });
        }

        add(
            "Wood",
            builder -> builder.setProperty(PipeProperties.PIPE_HEAT_RESISTANCE, WOOD_FLUID_PIPE_HEAT_RESISTANCE)
                .setProperty(PipeProperties.PIPE_GAS_PROOF, false)
                .generateShapes(TEBlockShapes.pipeSmall, TEBlockShapes.pipeMedium, TEBlockShapes.pipeLarge));
        add("Clay", builder -> builder.setProperty(PipeProperties.PIPE_GAS_PROOF, false));
        add(
            "Redstone",
            builder -> builder
                .setProperty(PipeProperties.PIPE_HEAT_RESISTANCE, HIGH_PRESSURE_FLUID_PIPE_HEAT_RESISTANCE)
                .generateShapes(TEBlockShapes.pipeSmall, TEBlockShapes.pipeMedium, TEBlockShapes.pipeLarge));
    }

    // spotless:off
    private static void addItemPipes() {
        ItemPipe[] itemPipes = {
            new ItemPipe("Tin", 2, true),
            new ItemPipe("Brass", 4, true),
            new ItemPipe("Electrum", 8, true),
            new ItemPipe("Platinum", 16, true),
            new ItemPipe("Osmium", 32, true),
            new ItemPipe("ElectrumFlux", 64, true),
            new ItemPipe("BlackPlutonium", 128, true),
            new ItemPipe("Bedrockium", 256, true),
            new ItemPipe("PolyvinylChloride", 16, false),
            new ItemPipe("Nickel", 4, false),
            new ItemPipe("Cobalt", 8, false),
            new ItemPipe("Aluminium", 8, false),
            new ItemPipe("Quantium", 512, true),
        };
        // spotless:on

        for (ItemPipe row : itemPipes) {
            add(row.name(), builder -> {
                builder.setProperty(PipeProperties.BASE_ITEM_PIPE_SLOTS, row.hugeSlots())
                    .generateShapes(
                        TEBlockShapes.itemPipeMedium,
                        TEBlockShapes.itemPipeLarge,
                        TEBlockShapes.itemPipeHuge,
                        TEBlockShapes.itemPipeRestrictiveMedium,
                        TEBlockShapes.itemPipeRestrictiveLarge,
                        TEBlockShapes.itemPipeRestrictiveHuge);
                if (row.smallPipes()) {
                    builder.generateShapes(
                        TEBlockShapes.itemPipeTiny,
                        TEBlockShapes.itemPipeSmall,
                        TEBlockShapes.itemPipeRestrictiveTiny,
                        TEBlockShapes.itemPipeRestrictiveSmall);
                } else {
                    builder.setProperty(PipeProperties.NO_SMALL_ITEM_PIPES, true);
                }
            });
        }
    }

    private PipeMaterials() {}
}
