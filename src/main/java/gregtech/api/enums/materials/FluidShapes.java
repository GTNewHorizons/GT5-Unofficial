package gregtech.api.enums.materials;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.gtnewhorizons.postea.api.FluidStackReplacementManager;
import com.ruling_0.materiallib.api.FluidNamer;
import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.MaterialLibAPI;
import com.ruling_0.materiallib.api.Property;
import com.ruling_0.materiallib.api.Shape;
import com.ruling_0.materiallib.api.StandardProperties;

import gregtech.GTLoggers;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.material.FluidNames;
import gregtech.api.material.GTMaterialProperties;

/// Fluid [Shape] declarations: [#fluidGt] for a material's liquid or gas, plasma and molten, plus the six cracked
/// fluids.
///
/// Fluids take MaterialLib's default names, except where a material declares a fluid override to serve another mod's
/// fluid. Fluid art comes from the material's override or texture sets, as
/// for any MaterialLib shape. The `NONE` texture set, which every GregTech material falls back to, holds the default
/// art.
///
/// A [#fluidGt] fluid is a gas when its material is [GTMaterialProperties#GASEOUS]. Temperatures come from the
/// material's [GTMaterialProperties] (`FLUID_TEMPERATURE` and its siblings).
public class FluidShapes {

    // spotless:off
    public static Shape fluidGt;
    public static Shape fluidPlasma;
    public static Shape fluidMolten;
    public static Shape fluidHydroCracked1;
    public static Shape fluidHydroCracked2;
    public static Shape fluidHydroCracked3;
    public static Shape fluidSteamCracked1;
    public static Shape fluidSteamCracked2;
    public static Shape fluidSteamCracked3;
    // spotless:on

    private static final Map<Shape, Function<Material, List<String>>> LEGACY_REFS = new LinkedHashMap<>();
    private static final Map<String, String> LEGACY_NAMES = new HashMap<>();

    public static void init() {
        fluidGt = fluidShape(
            "fluidGt",
            "gt.oreprefix.material",
            FluidShapes::liquidAndGasSlots,
            temperature(GTMaterialProperties.FLUID_TEMPERATURE),
            (material, fluid, kelvin) -> {
                if (material.getProperty(GTMaterialProperties.GASEOUS)) gasAttrs(material, fluid, kelvin);
                else liquidAttrs(material, fluid, kelvin);
            });
        fluidPlasma = fluidShape(
            "fluidPlasma",
            "gt.oreprefix.material_plasma",
            single(legacySlot(FluidNames::plasma)),
            temperature(GTMaterialProperties.PLASMA_TEMPERATURE),
            FluidShapes::plasmaAttrs);
        fluidMolten = fluidShape(
            "fluidMolten",
            "gt.oreprefix.molten_material",
            single(legacySlot(FluidNames::molten)),
            FluidShapes::moltenTemperature,
            FluidShapes::moltenAttrs);

        fluidHydroCracked1 = fluidShape(
            "fluidHydroCracked1",
            "gt.oreprefix.lightly_hydro-cracked_material",
            single(crackedSlot("lightlyhydrocracked")),
            temperature(GTMaterialProperties.CRACKED_TEMPERATURE),
            FluidShapes::gasAttrs);
        fluidHydroCracked2 = fluidShape(
            "fluidHydroCracked2",
            "gt.oreprefix.moderately_hydro-cracked_material",
            single(crackedSlot("moderatelyhydrocracked")),
            temperature(GTMaterialProperties.CRACKED_TEMPERATURE),
            FluidShapes::gasAttrs);
        fluidHydroCracked3 = fluidShape(
            "fluidHydroCracked3",
            "gt.oreprefix.severely_hydro-cracked_material",
            single(crackedSlot("severelyhydrocracked")),
            temperature(GTMaterialProperties.CRACKED_TEMPERATURE),
            FluidShapes::gasAttrs);
        fluidSteamCracked1 = fluidShape(
            "fluidSteamCracked1",
            "gt.oreprefix.lightly_steam-cracked_material",
            single(crackedSlot("lightlysteamcracked")),
            temperature(GTMaterialProperties.CRACKED_TEMPERATURE),
            FluidShapes::gasAttrs);
        fluidSteamCracked2 = fluidShape(
            "fluidSteamCracked2",
            "gt.oreprefix.moderately_steam-cracked_material",
            single(crackedSlot("moderatelysteamcracked")),
            temperature(GTMaterialProperties.CRACKED_TEMPERATURE),
            FluidShapes::gasAttrs);
        fluidSteamCracked3 = fluidShape(
            "fluidSteamCracked3",
            "gt.oreprefix.severely_steam-cracked_material",
            single(crackedSlot("severelysteamcracked")),
            temperature(GTMaterialProperties.CRACKED_TEMPERATURE),
            FluidShapes::gasAttrs);
    }

    private static List<String> liquidAndGasSlots(Material material) {
        FluidNames names = MaterialFluidNames.of(material.getName());
        if (names == null) return List.of();
        if (names.fluid() == null) return names.gas() == null ? List.of() : List.of(names.gas());
        return names.gas() == null || names.gas()
            .equals(names.fluid()) ? List.of(names.fluid()) : List.of(names.fluid(), names.gas());
    }

    private static Function<Material, List<String>> single(Function<Material, String> slot) {
        return material -> {
            String name = slot.apply(material);
            return name == null ? List.of() : List.of(name);
        };
    }

    private static Function<Material, String> legacySlot(Function<FluidNames, String> slot) {
        return material -> {
            FluidNames names = MaterialFluidNames.of(material.getName());
            return names == null ? null : slot.apply(names);
        };
    }

    /// A cracked fluid's legacy name is `prefix.<lowercase material name>`.
    private static Function<Material, String> crackedSlot(String prefix) {
        return material -> prefix + "."
            + material.getName()
                .toLowerCase(Locale.ENGLISH);
    }

    private static Shape fluidShape(String name, String displayFormatKey, Function<Material, List<String>> legacyRefs,
        ToIntFunction<Material> temperature, FluidAttributes attrs) {
        Shape declared = MaterialLibAPI.newFluidShape("gregtech", name)
            .localizationFormatKey(displayFormatKey)
            .property(StandardProperties.NAME_FORMATTER, OrePrefixes::shapeDisplayName)
            .configureFluid((material, fluid) -> {
                int kelvin = temperature.applyAsInt(material);
                fluid.setTemperature(kelvin);
                attrs.apply(material, fluid, kelvin);
                Integer luminosity = material.getProperty(GTMaterialProperties.FLUID_LUMINOSITY);
                if (luminosity != null) fluid.setLuminosity(luminosity);
            })
            .build();
        LEGACY_REFS.put(declared, legacyRefs);
        return declared;
    }

    /// Renames the legacy Forge name of each fluid listed in [MaterialFluidNames] to its MaterialLib name. Call in
    /// preInit, after MaterialLib registers the fluids.
    ///
    /// @deprecated Migration support -- remove for 2.11
    @Deprecated
    public static void registerLegacyFluidRenames() {
        int renamed = 0;
        for (Map.Entry<Shape, Function<Material, List<String>>> entry : LEGACY_REFS.entrySet()) {
            Shape shape = entry.getKey();
            for (Material material : MaterialLibAPI.getMaterials()) {
                if (!material.hasShape(shape)) continue;
                String name = FluidNamer.DEFAULT.name(shape, material);
                if (FluidRegistry.getFluid(name) == null) continue;
                for (String legacy : entry.getValue()
                    .apply(material)) {
                    String legacyName = legacy.toLowerCase(Locale.ENGLISH);
                    if (legacyName.equals(name)) continue;
                    FluidStackReplacementManager.addSimpleReplacement(legacyName, name);
                    LEGACY_NAMES.putIfAbsent(name, legacyName);
                    renamed++;
                }
            }
        }
        GTLoggers.GT_FML_LOGGER.info("Renamed {} legacy fluid names to MaterialLib names", renamed);
    }

    /// The legacy name of `fluid`, or its own name when [#registerLegacyFluidRenames] does not rename it.
    ///
    /// @deprecated Migration support -- remove for 2.11
    @Deprecated
    public static String legacyFluidName(Fluid fluid) {
        return LEGACY_NAMES.getOrDefault(fluid.getName(), fluid.getName());
    }

    private static ToIntFunction<Material> temperature(Property<Integer> property) {
        return material -> material.getProperty(property);
    }

    private static int moltenTemperature(Material material) {
        int temperature = material.getProperty(GTMaterialProperties.MOLTEN_TEMPERATURE);
        if (temperature >= 0) return temperature;
        int meltingPoint = material.getProperty(GTMaterialProperties.MELTING_POINT);
        return meltingPoint >= 0 ? meltingPoint : 1000;
    }

    private static void liquidAttrs(Material material, Fluid fluid, int temperature) {
        fluid.setGaseous(false)
            .setViscosity(1000);
    }

    private static void gasAttrs(Material material, Fluid fluid, int temperature) {
        fluid.setGaseous(true)
            .setDensity(-100)
            .setViscosity(200);
    }

    private static void plasmaAttrs(Material material, Fluid fluid, int temperature) {
        fluid.setGaseous(true)
            .setDensity(55536)
            .setViscosity(10)
            .setLuminosity(15);
    }

    /// Mirrors the `MOLTEN` case of `GTFluid#configureFromStateTemperature`.
    private static void moltenAttrs(Material material, Fluid fluid, int temperature) {
        int luminosity = temperature >= 3500 ? 15 : (temperature < 1000 ? 0 : 14 * (temperature - 1000) / 2500 + 1);
        fluid.setGaseous(false)
            .setViscosity(1000)
            .setLuminosity(luminosity);
    }

    private interface FluidAttributes {

        void apply(Material material, Fluid fluid, int temperature);
    }

    private FluidShapes() {}
}
