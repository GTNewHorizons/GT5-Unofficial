package gregtech.api.material;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.MaterialLibAPI;
import com.ruling_0.materiallib.api.MaterialRef;
import com.ruling_0.materiallib.api.Property;
import com.ruling_0.materiallib.api.StandardProperties;

import gregtech.api.enums.Element;
import gregtech.api.enums.materials.CellShapes;
import gregtech.api.enums.materials.FluidShapes;

/// Checks every GregTech material declaration once at boot and throws one aggregated error for what it finds.
///
/// Catches what the compiler cannot: a [MaterialRef] that does not resolve, a composition whose amounts sum to
/// zero, an unknown [Element] name, a zero density divider, a missing [StandardProperties#LOCALIZATION_KEY], a plasma
/// cell that breaks [CellShapes]' molten-fluid rule, and composition cycles.
public final class MaterialDeclarationValidator {

    private static final int MAX_REPORTED = 20;

    private static final List<Property<MaterialRef>> REF_PROPERTIES = List.of(
        GTMaterialProperties.ARC_SMELT_INTO,
        GTMaterialProperties.DIRECT_SMELTING,
        GTMaterialProperties.HANDLE_MATERIAL,
        GTMaterialProperties.MACERATE_INTO,
        GTMaterialProperties.SMELT_INTO);

    private static final List<Property<List<MaterialRefStack>>> REF_STACK_PROPERTIES = List
        .of(GTMaterialProperties.COMPOSITION, GTMaterialProperties.ORE_BYPRODUCTS);

    private MaterialDeclarationValidator() {}

    /// Validates every GregTech material declaration, throwing an [IllegalStateException] that lists the problems
    /// found. Requires the resolved registry, available from GregTech's preInit on.
    public static void validate() {
        List<String> errors = new ArrayList<>();
        List<Material> materials = new ArrayList<>();

        for (Material material : MaterialLibAPI.getMaterials()) {
            if (!"gregtech".equals(material.getModId())) continue;
            materials.add(material);
            checkRefs(material, errors);
            checkElement(material, errors);
            checkDensity(material, errors);
            checkLocalizationKey(material, errors);
            checkPlasmaCell(material, errors);
        }

        Set<Material> settled = new HashSet<>();
        for (Material material : materials) {
            checkCompositionCycles(material, settled, new LinkedHashSet<>(), errors);
        }

        if (!errors.isEmpty()) {
            StringBuilder detail = new StringBuilder();
            for (String error : errors.subList(0, Math.min(errors.size(), MAX_REPORTED))) {
                detail.append("\n  ")
                    .append(error);
            }
            throw new IllegalStateException("Invalid GregTech material declarations (" + errors.size() + "):" + detail);
        }
    }

    private static void checkRefs(Material material, List<String> errors) {
        for (Property<MaterialRef> property : REF_PROPERTIES) {
            MaterialRef ref = material.getProperty(property);
            if (ref == null) continue;
            try {
                ref.resolve();
            } catch (IllegalStateException e) {
                errors.add(describe(material, property) + " does not resolve");
            }
        }
        for (Property<List<MaterialRefStack>> property : REF_STACK_PROPERTIES) {
            List<MaterialRefStack> entries = material.getProperty(property);
            if (entries == null) continue;
            long total = 0;
            for (MaterialRefStack entry : entries) {
                total += entry.amount();
                try {
                    entry.material()
                        .resolve();
                } catch (IllegalStateException e) {
                    errors.add(describe(material, property) + " does not resolve");
                }
            }
            if (property == GTMaterialProperties.COMPOSITION && !entries.isEmpty() && total == 0) {
                errors.add(describe(material, property) + " amounts sum to 0");
            }
        }
    }

    private static void checkElement(Material material, List<String> errors) {
        String name = material.getProperty(GTMaterialProperties.ELEMENT);
        if (name == null) return;
        if (Element.get(name) == Element._NULL && !Element._NULL.name()
            .equals(name)) {
            errors.add(describe(material, GTMaterialProperties.ELEMENT) + " names unknown element " + name);
        }
    }

    private static void checkDensity(Material material, List<String> errors) {
        Integer divider = material.getProperty(GTMaterialProperties.DENSITY_DIVIDER);
        if (divider != null && divider == 0) {
            errors.add(describe(material, GTMaterialProperties.DENSITY_DIVIDER) + " is 0");
        }
    }

    private static void checkLocalizationKey(Material material, List<String> errors) {
        if (material.getProperty(StandardProperties.LOCALIZATION_KEY) == null) {
            errors.add(describe(material, StandardProperties.LOCALIZATION_KEY) + " is not declared");
        }
    }

    private static void checkPlasmaCell(Material material, List<String> errors) {
        boolean molten = material.hasShape(FluidShapes.fluidMolten);
        if (molten && material.hasShape(CellShapes.cellPlasmaLight)) {
            errors.add(material.getName() + " has a molten fluid but declares cellPlasmaLight instead of cellPlasma");
        }
        if (!molten && material.hasShape(CellShapes.cellPlasma)) {
            errors.add(material.getName() + " has no molten fluid but declares cellPlasma instead of cellPlasmaLight");
        }
    }

    private static void checkCompositionCycles(Material material, Set<Material> settled, LinkedHashSet<Material> path,
        List<String> errors) {
        if (settled.contains(material)) return;
        if (!path.add(material)) {
            StringBuilder cycle = new StringBuilder();
            for (Material step : path) {
                cycle.append(step.getName())
                    .append(" -> ");
            }
            errors.add("composition cycle: " + cycle.append(material.getName()));
            return;
        }
        List<MaterialRefStack> composition = material.getProperty(GTMaterialProperties.COMPOSITION);
        if (composition != null) {
            for (MaterialRefStack entry : composition) {
                Material component;
                try {
                    component = entry.material()
                        .resolve();
                } catch (IllegalStateException e) {
                    continue;
                }
                checkCompositionCycles(component, settled, path, errors);
            }
        }
        path.remove(material);
        settled.add(material);
    }

    private static String describe(Material material, Property<?> property) {
        return material.getName() + "." + property.getName();
    }
}
