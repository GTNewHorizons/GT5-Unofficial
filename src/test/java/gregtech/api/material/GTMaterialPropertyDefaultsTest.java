package gregtech.api.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.ruling_0.materiallib.api.Property;

/// Pins each defaulted [GTMaterialProperties] key to the value its [MaterialUtils] accessor returns for a null
/// material.
public class GTMaterialPropertyDefaultsTest {

    private static Map<Property<?>, Object> declaredDefaults() {
        Map<Property<?>, Object> expected = new LinkedHashMap<>();
        expected.put(GTMaterialProperties.UNIFIABLE, true);
        expected.put(GTMaterialProperties.BLAST_TEMP, 0);
        expected.put(GTMaterialProperties.DURABILITY, 0);
        expected.put(GTMaterialProperties.FUEL_POWER, 0);
        expected.put(GTMaterialProperties.FUEL_TYPE, 0);
        expected.put(GTMaterialProperties.MELTING_POINT, -1);
        expected.put(GTMaterialProperties.PROCESSING_MATERIAL_TIER_EU, 0);
        expected.put(GTMaterialProperties.TIER, 0);
        expected.put(GTMaterialProperties.TOOL_QUALITY, 0);
        expected.put(GTMaterialProperties.BYPRODUCT_MULTIPLIER, 1);
        expected.put(GTMaterialProperties.ORE_MULTIPLIER, 1);
        expected.put(GTMaterialProperties.SMELTING_MULTIPLIER, 1);
        expected.put(GTMaterialProperties.VOLTAGE_MULTIPLIER, 16L);
        expected.put(GTMaterialProperties.TOOL_SPEED, 1.0f);
        expected.put(GTMaterialProperties.HEAT_DAMAGE, 0f);
        return expected;
    }

    @Test
    void keysDeclareTheExpectedDefault() {
        declaredDefaults()
            .forEach((property, expected) -> assertEquals(expected, property.getDefaultValue(), property.toString()));
    }

    @Test
    void nullMaterialAgreesWithTheDeclaredDefault() {
        assertEquals(GTMaterialProperties.UNIFIABLE.getDefaultValue(), MaterialUtils.unifiable(null));
        assertEquals(GTMaterialProperties.BLAST_TEMP.getDefaultValue(), MaterialUtils.blastFurnaceTemp(null));
        assertEquals(GTMaterialProperties.DURABILITY.getDefaultValue(), MaterialUtils.durability(null));
        assertEquals(GTMaterialProperties.FUEL_POWER.getDefaultValue(), MaterialUtils.fuelPower(null));
        assertEquals(GTMaterialProperties.FUEL_TYPE.getDefaultValue(), MaterialUtils.fuelType(null));
        assertEquals(GTMaterialProperties.MELTING_POINT.getDefaultValue(), MaterialUtils.meltingPoint(null));
        assertEquals(
            GTMaterialProperties.PROCESSING_MATERIAL_TIER_EU.getDefaultValue(),
            MaterialUtils.processingMaterialTierEU(null));
        assertEquals(GTMaterialProperties.TIER.getDefaultValue(), MaterialUtils.tier(null));
        assertEquals(GTMaterialProperties.TOOL_QUALITY.getDefaultValue(), MaterialUtils.toolQuality(null));
        assertEquals(GTMaterialProperties.VOLTAGE_MULTIPLIER.getDefaultValue(), MaterialUtils.voltageMultiplier(null));
        assertEquals(GTMaterialProperties.TOOL_SPEED.getDefaultValue(), MaterialUtils.toolSpeed(null));
        assertEquals(GTMaterialProperties.HEAT_DAMAGE.getDefaultValue(), MaterialUtils.heatDamage(null));
        assertEquals(
            GTMaterialProperties.BYPRODUCT_MULTIPLIER.getDefaultValue(),
            MaterialUtils.byProductMultiplier(null));
        assertEquals(GTMaterialProperties.ORE_MULTIPLIER.getDefaultValue(), MaterialUtils.oreMultiplier(null));
        assertEquals(
            GTMaterialProperties.SMELTING_MULTIPLIER.getDefaultValue(),
            MaterialUtils.smeltingMultiplier(null));
    }

    /// `OLD_SUB_ID` must stay default-free: [gregtech.api.enums.materials.LegacyMaterialIDIndex] indexes only the
    /// materials that set it. [MaterialUtils#oldSubId]'s `-1` is its own sentinel.
    @Test
    void oldSubIdDeclaresNoDefault() {
        assertNull(GTMaterialProperties.OLD_SUB_ID.getDefaultValue());
        assertEquals(-1, MaterialUtils.oldSubId(null));
    }
}
