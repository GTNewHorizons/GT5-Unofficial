package goodgenerator.loader;

import static goodgenerator.api.recipe.GoodGeneratorRecipeMaps.componentAssemblyLineRecipes;
import static gregtech.api.enums.ItemList.*;
import static gregtech.api.enums.TierEU.RECIPE_EV;
import static gregtech.api.enums.TierEU.RECIPE_HV;
import static gregtech.api.enums.TierEU.RECIPE_IV;
import static gregtech.api.enums.TierEU.RECIPE_LV;
import static gregtech.api.enums.TierEU.RECIPE_LuV;
import static gregtech.api.enums.TierEU.RECIPE_MV;
import static gregtech.api.enums.TierEU.RECIPE_UEV;
import static gregtech.api.enums.TierEU.RECIPE_UHV;
import static gregtech.api.enums.TierEU.RECIPE_UIV;
import static gregtech.api.enums.TierEU.RECIPE_ULV;
import static gregtech.api.enums.TierEU.RECIPE_UMV;
import static gregtech.api.enums.TierEU.RECIPE_UV;
import static gregtech.api.enums.TierEU.RECIPE_ZPM;
import static gregtech.api.enums.Variants.AlteredPricing;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.NUGGETS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.STACKS;
import static gregtech.api.util.GTRecipeConstants.COAL_CASING_TIER;

import net.minecraft.item.ItemStack;

import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.Circuits;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.enums.materials.Wildcard;
import gregtech.api.material.MaterialParts;
import gregtech.api.util.GTUtility;

// spotless:off
/**
 * <h3>Guide to making Component Assembly Line (CoAL) recipes</h3>
 * <pre>
 * <ul>
 *     <li>For Item order, match the Assembly Line/Assembler recipe.
 *     <li>For Fluid order, put Solder material first, then Lubricant material, then order by descending amount.
 *     <li>Duplicated recipes for multiple inputs (i.e., SBR vs Silicone) should be respected.
 *     <li>Multiply all inputs by 48x, but output 64 at a time.
 * </ul>
 * Item conversion rules (in case of odd numbers, round down):
 * <ul>
 *     <li>All wires/cables should convert to 16x sizes (excluding fine wires).
 *     <li>All plates should convert to dense plates.
 *     <li>All circuits should convert to circuit wraps.
 *     <li>All rods should convert to long rods.
 *     <li>All small gears should convert into gears.
 *     <li>16 Tier N Nanites -> 1 Tier N+1 Nanite (i.e., 16 Neutronium -> 1 Gold).
 * </ul>
 * Fluid conversion rules:
 * <ul>
 *     <li>Convert metal items to fluid IF the stack size exceeds 64.
 *     <li>Convert fluids to their "basic" form when needed, like converting
 *           Magnetic Samarium to normal, as magnetic has no molten form.
 * </ul>
 * Circuit Numbers (IV+ only):
 * <ul>
 *     <li>1: Motor
 *     <li>2: Piston
 *     <li>3: Pump
 *     <li>4: Robot Arm
 *     <li>5: Conveyor
 *     <li>6: Emitter
 *     <li>7: Sensor
 *     <li>8: Field Generator
 * </ul>
 * </pre>
 */
public class ComponentAssemblyLineLoader {

    private static final int
        COAL_LV  = 1,
        COAL_MV  = 2,
        COAL_HV  = 3,
        COAL_EV  = 4,
        COAL_IV  = 5,
        COAL_LuV = 6,
        COAL_ZPM = 7,
        COAL_UV  = 8,
        COAL_UHV = 9,
        COAL_UEV = 10,
        COAL_UIV = 11,
        COAL_UMV = 12,
        COAL_UXV = 13;

    private static final int
        MOTOR_CIRCUIT           = 1,
        PISTON_CIRCUIT          = 2,
        PUMP_CIRCUIT            = 3,
        ROBOT_ARM_CIRCUIT       = 4,
        CONVEYOR_CIRCUIT        = 5,
        EMITTER_CIRCUIT         = 6,
        SENSOR_CIRCUIT          = 7,
        FIELD_GENERATOR_CIRCUIT = 8;

    public static void run() {
        ComponentAssemblyLineMiscRecipes.run();

        lvRecipes();
        mvRecipes();
        hvRecipes();
        evRecipes();
        ivRecipes();
        luvRecipes();
        zpmRecipes();
        uvRecipes();
        uhvRecipes();
        uevRecipes();
        uivRecipes();
        umvRecipes();
        uxvRecipes();
    }

    private static void lvRecipes() {
        // Motor
        for (var copper : Wildcard.AnyCopper.members()) {
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/lv_motor_iron_" + copper.getName())
                .itemOutputs(Electric_Motor_LV.get(64))
                .itemInputsUnsafe(
                    MaterialLibAPI.getStack(Materials.IronMagnetic, Shapes.stickLong, 24),
                    MaterialLibAPI.getStack(Materials.Iron, Shapes.stickLong, 48),
                    get(OrePrefixes.wireGt16, copper, 12),
                    get(OrePrefixes.cableGt16, Materials.Tin, 6))
                .duration(48 * SECONDS)
                .eut(RECIPE_ULV)
                .metadata(COAL_CASING_TIER, COAL_LV)
                .addTo(componentAssemblyLineRecipes);

            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/lv_motor_steel_" + copper.getName())
                .itemOutputs(Electric_Motor_LV.get(64))
                .itemInputsUnsafe(
                    MaterialLibAPI.getStack(Materials.SteelMagnetic, Shapes.stickLong, 24),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.stickLong, 48),
                    get(OrePrefixes.wireGt16, copper, 12),
                    get(OrePrefixes.cableGt16, Materials.Tin, 6))
                .duration(48 * SECONDS)
                .eut(RECIPE_ULV)
                .metadata(COAL_CASING_TIER, COAL_LV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/lv_piston")
            .itemOutputs(Electric_Piston_LV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_LV, 48),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plateDense, 16),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.stickLong, 48),
                get(OrePrefixes.cableGt16, Materials.Tin, 6),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.gearGt, 12))
            .duration(48 * SECONDS)
            .eut(RECIPE_ULV)
            .metadata(COAL_CASING_TIER, COAL_LV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/lv_robot_arm")
            .itemOutputs(Robot_Arm_LV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_LV, 96),
                get(Electric_Piston_LV, 48),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.stickLong, 48),
                Circuits.LV.getWrap(3),
                get(OrePrefixes.cableGt16, Materials.Tin, 9))
            .duration(48 * SECONDS)
            .eut(RECIPE_ULV)
            .metadata(COAL_CASING_TIER, COAL_LV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnyRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/lv_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_LV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_LV, 48),
                    MaterialLibAPI.getStack(Materials.Tin, Shapes.rotor, 48),
                    MaterialLibAPI.getStack(Materials.Tin, Shapes.screw, 48),
                    get(OrePrefixes.cableGt16, Materials.Tin, 3),
                    get(OrePrefixes.pipeMedium, Materials.Bronze, 48))
                .fluidInputs(
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (24 * INGOTS)))
                .duration(48 * SECONDS)
                .eut(RECIPE_ULV)
                .metadata(COAL_CASING_TIER, COAL_LV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/lv_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_LV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_LV, 96),
                    get(OrePrefixes.plateDense, rubber, 32),
                    get(OrePrefixes.cableGt16, Materials.Tin, 3))
                .duration(48 * SECONDS)
                .eut(RECIPE_ULV)
                .metadata(COAL_CASING_TIER, COAL_LV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/lv_sensor")
            .itemOutputs(Sensor_LV.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.CertusQuartz, Shapes.gem, 48),
                MaterialLibAPI.getStack(Materials.Steel, Shapes.plateDense, 21),
                MaterialLibAPI.getStack(Materials.Brass, Shapes.stickLong, 24),
                Circuits.LV.getWrap(3))
            .duration(48 * SECONDS)
            .eut(RECIPE_ULV)
            .metadata(COAL_CASING_TIER, COAL_LV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/lv_emitter")
            .itemOutputs(Emitter_LV.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.CertusQuartz, Shapes.gem, 48),
                Circuits.LV.getWrap(6),
                get(OrePrefixes.cableGt16, Materials.Tin, 6))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Brass, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS))
            .duration(48 * SECONDS)
            .eut(RECIPE_ULV)
            .metadata(COAL_CASING_TIER, COAL_LV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/lv_field_gen")
            .itemOutputs(Field_Generator_LV.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.EnderPearl, Shapes.plate, 48),
                Circuits.HV.getWrap(12))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.RedSteel, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_ULV)
            .metadata(COAL_CASING_TIER, COAL_LV)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void mvRecipes() {
        // Motor
        for (var copper : Wildcard.AnyCopper.members()) {
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/mv_motor" + copper.getName())
                .itemOutputs(Electric_Motor_MV.get(64))
                .itemInputsUnsafe(
                    MaterialLibAPI.getStack(Materials.SteelMagnetic, Shapes.stickLong, 24),
                    MaterialLibAPI.getStack(Materials.Aluminium, Shapes.stickLong, 48),
                    get(OrePrefixes.wireGt16, Materials.Cupronickel, 24),
                    get(OrePrefixes.cableGt16, copper, 6))
                .duration(48 * SECONDS)
                .eut(RECIPE_LV)
                .metadata(COAL_CASING_TIER, COAL_MV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/mv_piston")
            .itemOutputs(Electric_Piston_MV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_MV, 48),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plateDense, 16),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.stickLong, 48),
                get(OrePrefixes.cableGt16, Materials.Copper, 6),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.gearGt, 12))
            .duration(48 * SECONDS)
            .eut(RECIPE_LV)
            .metadata(COAL_CASING_TIER, COAL_MV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/mv_robot_arm")
            .itemOutputs(Robot_Arm_MV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_MV, 96),
                get(Electric_Piston_MV, 48),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.stickLong, 48),
                get(Circuits.MV.getWrap(1), 3),
                get(OrePrefixes.cableGt16, Materials.Copper, 9))
            .duration(48 * SECONDS)
            .eut(RECIPE_LV)
            .metadata(COAL_CASING_TIER, COAL_MV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnyRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/mv_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_MV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_MV, 48),
                    MaterialLibAPI.getStack(Materials.Bronze, Shapes.rotor, 48),
                    MaterialLibAPI.getStack(Materials.Bronze, Shapes.screw, 48),
                    get(OrePrefixes.cableGt16, Materials.Copper, 3),
                    get(OrePrefixes.pipeMedium, Materials.Steel, 48))
                .fluidInputs(
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (24 * INGOTS)))
                .duration(48 * SECONDS)
                .eut(RECIPE_LV)
                .metadata(COAL_CASING_TIER, COAL_MV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/mv_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_MV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_MV, 96),
                    get(OrePrefixes.plateDense, rubber, 32),
                    get(OrePrefixes.cableGt16, Materials.Copper, 3))
                .duration(48 * SECONDS)
                .eut(RECIPE_LV)
                .metadata(COAL_CASING_TIER, COAL_MV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/mv_sensor")
            .itemOutputs(Sensor_MV.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.Emerald, Shapes.gemFlawless, 48),
                MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plateDense, 21),
                MaterialLibAPI.getStack(Materials.Electrum, Shapes.stickLong, 24),
                get(Circuits.MV.getWrap(1), 3))
            .duration(48 * SECONDS)
            .eut(RECIPE_LV)
            .metadata(COAL_CASING_TIER, COAL_MV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/mv_emitter")
            .itemOutputs(Emitter_MV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.gem, Materials.EnderPearl, 48),
                get(Circuits.MV.getWrap(1), 6),
                get(OrePrefixes.cableGt16, Materials.Copper, 6))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Electrum, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS))
            .duration(48 * SECONDS)
            .eut(RECIPE_LV)
            .metadata(COAL_CASING_TIER, COAL_MV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/mv_field_gen")
            .itemOutputs(Field_Generator_MV.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.EnderEye, Shapes.plate, 48),
                get(Circuits.EV.getWrap(1), 12))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Titanium, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_LV)
            .metadata(COAL_CASING_TIER, COAL_MV)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void hvRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/hv_motor")
            .itemOutputs(Electric_Motor_HV.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.SteelMagnetic, Shapes.stickLong, 24),
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.stickLong, 48),
                get(OrePrefixes.wireGt16, Materials.Electrum, 48),
                get(OrePrefixes.cableGt16, Materials.Silver, 12))
            .duration(48 * SECONDS)
            .eut(RECIPE_MV)
            .metadata(COAL_CASING_TIER, COAL_HV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/hv_piston")
            .itemOutputs(Electric_Piston_HV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_HV, 48),
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plateDense, 16),
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.stickLong, 48),
                get(OrePrefixes.cableGt16, Materials.Gold, 6),
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.gearGt, 12))
            .duration(48 * SECONDS)
            .eut(RECIPE_MV)
            .metadata(COAL_CASING_TIER, COAL_HV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/hv_robot_arm")
            .itemOutputs(Robot_Arm_HV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_HV, 96),
                get(Electric_Piston_HV, 48),
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.stickLong, 48),
                get(Circuits.HV.getWrap(1), 3),
                get(OrePrefixes.cableGt16, Materials.Gold, 9))
            .duration(48 * SECONDS)
            .eut(RECIPE_MV)
            .metadata(COAL_CASING_TIER, COAL_HV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnyRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/hv_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_HV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_HV, 48),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.rotor, 48),
                    MaterialLibAPI.getStack(Materials.Steel, Shapes.screw, 48),
                    get(OrePrefixes.cableGt16, Materials.Gold, 3),
                    get(OrePrefixes.pipeMedium, Materials.StainlessSteel, 48))
                .fluidInputs(
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (24 * INGOTS)))
                .duration(48 * SECONDS)
                .eut(RECIPE_MV)
                .metadata(COAL_CASING_TIER, COAL_HV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/hv_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_HV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_HV, 96),
                    get(OrePrefixes.plateDense, rubber, 32),
                    get(OrePrefixes.cableGt16, Materials.Gold, 3))
                .duration(48 * SECONDS)
                .eut(RECIPE_MV)
                .metadata(COAL_CASING_TIER, COAL_HV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/hv_sensor")
            .itemOutputs(Sensor_HV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.gem, Materials.EnderEye, 48),
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plateDense, 21),
                MaterialLibAPI.getStack(Materials.Chrome, Shapes.stickLong, 24),
                get(Circuits.HV.getWrap(1), 3))
            .duration(48 * SECONDS)
            .eut(RECIPE_MV)
            .metadata(COAL_CASING_TIER, COAL_HV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/hv_emitter")
            .itemOutputs(Emitter_HV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.gem, Materials.EnderEye, 48),
                get(Circuits.HV.getWrap(1), 6),
                get(OrePrefixes.cableGt16, Materials.Gold, 6))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Chrome, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS))
            .duration(48 * SECONDS)
            .eut(RECIPE_MV)
            .metadata(COAL_CASING_TIER, COAL_HV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/hv_field_gen")
            .itemOutputs(Field_Generator_HV.get(64))
            .itemInputsUnsafe(
                get(QuantumEye, 48),
                get(Circuits.IV.getWrap(1), 12))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.NiobiumTitanium, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(24 * MINUTES)
            .eut(RECIPE_MV)
            .metadata(COAL_CASING_TIER, COAL_HV)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void evRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/ev_motor")
            .itemOutputs(Electric_Motor_EV.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.NeodymiumMagnetic, Shapes.stickLong, 24),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.stickLong, 48),
                get(OrePrefixes.wireGt16, Materials.BlackSteel, 48),
                get(OrePrefixes.cableGt16, Materials.Aluminium, 12))
            .duration(48 * SECONDS)
            .eut(RECIPE_HV)
            .metadata(COAL_CASING_TIER, COAL_EV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/ev_piston")
            .itemOutputs(Electric_Piston_EV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_EV, 48),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.plateDense, 16),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.stickLong, 48),
                get(OrePrefixes.cableGt16, Materials.Aluminium, 6),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.gearGt, 12))
            .duration(48 * SECONDS)
            .eut(RECIPE_HV)
            .metadata(COAL_CASING_TIER, COAL_EV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/ev_robot_arm")
            .itemOutputs(Robot_Arm_EV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_EV, 96),
                get(Electric_Piston_EV, 48),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.stickLong, 48),
                get(Circuits.EV.getWrap(1), 3),
                get(OrePrefixes.cableGt16, Materials.Aluminium, 9))
            .duration(48 * SECONDS)
            .eut(RECIPE_HV)
            .metadata(COAL_CASING_TIER, COAL_EV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnyRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/ev_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_EV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_EV, 48),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.rotor, 48),
                    MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.screw, 48),
                    get(OrePrefixes.cableGt16, Materials.Aluminium, 3),
                    get(OrePrefixes.pipeMedium, Materials.Titanium, 48))
                .fluidInputs(
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (24 * INGOTS)))
                .duration(48 * SECONDS)
                .eut(RECIPE_HV)
                .metadata(COAL_CASING_TIER, COAL_EV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/ev_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_EV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_EV, 96),
                    get(OrePrefixes.plateDense, rubber, 32),
                    get(OrePrefixes.cableGt16, Materials.Aluminium, 3))
                .duration(48 * SECONDS)
                .eut(RECIPE_HV)
                .metadata(COAL_CASING_TIER, COAL_EV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/ev_sensor")
            .itemOutputs(Sensor_EV.get(64))
            .itemInputsUnsafe(
                get(QuantumEye, 48),
                MaterialLibAPI.getStack(Materials.Titanium, Shapes.plateDense, 21),
                MaterialLibAPI.getStack(Materials.Platinum, Shapes.stickLong, 24),
                get(Circuits.EV.getWrap(1), 3))
            .duration(48 * SECONDS)
            .eut(RECIPE_HV)
            .metadata(COAL_CASING_TIER, COAL_EV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/ev_emitter")
            .itemOutputs(Emitter_EV.get(64))
            .itemInputsUnsafe(
                get(QuantumEye, 48),
                get(Circuits.EV.getWrap(1), 6),
                get(OrePrefixes.cableGt16, Materials.Aluminium, 6))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Platinum, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS))
            .duration(48 * SECONDS)
            .eut(RECIPE_HV)
            .metadata(COAL_CASING_TIER, COAL_EV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/ev_field_gen")
            .itemOutputs(Field_Generator_EV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.gem, Materials.NetherStar, 48),
                get(Circuits.LuV.getWrap(1), 12))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.HSSG, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(24 * MINUTES)
            .eut(RECIPE_HV)
            .metadata(COAL_CASING_TIER, COAL_EV)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void ivRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/iv_motor")
            .itemOutputs(Electric_Motor_IV.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.NeodymiumMagnetic, Shapes.stickLong, 24),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.stickLong, 48),
                get(OrePrefixes.wireGt16, Materials.Graphene, 48),
                get(OrePrefixes.cableGt16, Materials.Tungsten, 12))
            .circuit(MOTOR_CIRCUIT)
            .duration(48 * SECONDS)
            .eut(RECIPE_EV)
            .metadata(COAL_CASING_TIER, COAL_IV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/iv_piston")
            .itemOutputs(Electric_Piston_IV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_IV, 48),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plateDense, 16),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.stickLong, 48),
                get(OrePrefixes.cableGt16, Materials.Tungsten, 6),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.gearGt, 12))
            .circuit(PISTON_CIRCUIT)
            .duration(48 * SECONDS)
            .eut(RECIPE_EV)
            .metadata(COAL_CASING_TIER, COAL_IV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/iv_robot_arm")
            .itemOutputs(Robot_Arm_IV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_IV, 96),
                get(Electric_Piston_IV, 48),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.stickLong, 48),
                get(Circuits.IV.getWrap(1), 3),
                get(OrePrefixes.cableGt16, Materials.Tungsten, 9))
            .circuit(ROBOT_ARM_CIRCUIT)
            .duration(48 * SECONDS)
            .eut(RECIPE_EV)
            .metadata(COAL_CASING_TIER, COAL_IV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnySyntheticRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/iv_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_IV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_IV, 48),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.rotor, 48),
                    MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.screw, 48),
                    get(OrePrefixes.cableGt16, Materials.Tungsten, 3),
                    get(OrePrefixes.pipeMedium, Materials.TungstenSteel, 48))
                .circuit(PUMP_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (24 * INGOTS)))
                .duration(48 * SECONDS)
                .eut(RECIPE_EV)
                .metadata(COAL_CASING_TIER, COAL_IV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/iv_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_IV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_IV, 96),
                    get(OrePrefixes.plateDense, rubber, 32),
                    get(OrePrefixes.cableGt16, Materials.Tungsten, 3))
                .circuit(CONVEYOR_CIRCUIT)
                .duration(48 * SECONDS)
                .eut(RECIPE_EV)
                .metadata(COAL_CASING_TIER, COAL_IV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/iv_sensor")
            .itemOutputs(Sensor_IV.get(64))
            .itemInputsUnsafe(
                get(QuantumStar, 48),
                MaterialLibAPI.getStack(Materials.TungstenSteel, Shapes.plateDense, 21),
                MaterialLibAPI.getStack(Materials.Iridium, Shapes.stickLong, 24),
                get(Circuits.IV.getWrap(1), 3))
            .circuit(SENSOR_CIRCUIT)
            .duration(48 * SECONDS)
            .eut(RECIPE_EV)
            .metadata(COAL_CASING_TIER, COAL_IV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/iv_emitter")
            .itemOutputs(Emitter_IV.get(64))
            .itemInputsUnsafe(
                get(QuantumStar, 48),
                get(Circuits.IV.getWrap(1), 6),
                get(OrePrefixes.cableGt16, Materials.Tungsten, 6))
            .circuit(EMITTER_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Iridium, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS))
            .duration(48 * SECONDS)
            .eut(RECIPE_EV)
            .metadata(COAL_CASING_TIER, COAL_IV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/iv_field_gen")
            .itemOutputs(Field_Generator_IV.get(64))
            .itemInputsUnsafe(
                get(QuantumStar, 48),
                get(Circuits.ZPM.getWrap(1), 12))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.HSSS, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(24 * MINUTES)
            .eut(RECIPE_EV)
            .metadata(COAL_CASING_TIER, COAL_IV)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void luvRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/luv_motor")
            .itemOutputs(Electric_Motor_LuV.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.SamariumMagnetic, Shapes.stickLong, 24),
                get(OrePrefixes.cableGt16, Materials.YttriumBariumCuprate, 6))
            .circuit(MOTOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 48 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 12_000),
                MaterialLibAPI.getFluidStack(Materials.Ruridit, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.HSSS, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_IV)
            .metadata(COAL_CASING_TIER, COAL_LuV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/luv_piston")
            .itemOutputs(Electric_Piston_LuV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_LuV, 48),
                MaterialLibAPI.getStack(Materials.HSSS, Shapes.plateDense, 32),
                get(OrePrefixes.cableGt16, Materials.YttriumBariumCuprate, 12))
            .circuit(PISTON_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 48 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 12_000),
                MaterialLibAPI.getFluidStack(Materials.HSSS, FluidShapes.fluidMolten, 9 * STACKS + 26 * INGOTS + 6 * NUGGETS))
            .duration(24 * MINUTES)
            .eut(RECIPE_IV)
            .metadata(COAL_CASING_TIER, COAL_LuV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnySyntheticRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/luv_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_LuV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_LuV, 48),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.YttriumBariumCuprate, 6))
                .circuit(PUMP_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 48 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 12_000),
                    MaterialLibAPI.getFluidStack(Materials.HSSS, FluidShapes.fluidMolten, 7 * STACKS + 2 * INGOTS + 6 * NUGGETS),
                    MaterialLibAPI.getFluidStack(Materials.NiobiumTitanium, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (48 * INGOTS)))
                .duration(24 * MINUTES)
                .eut(RECIPE_IV)
                .metadata(COAL_CASING_TIER, COAL_LuV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/luv_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_LuV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_LuV, 96),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.YttriumBariumCuprate, 6),
                    get(OrePrefixes.plateDense, rubber, 53))
                .circuit(CONVEYOR_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 48 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 12_000),
                    MaterialLibAPI.getFluidStack(Materials.HSSS, FluidShapes.fluidMolten, 3 * STACKS + 26 * INGOTS + 6 * NUGGETS))
                .duration(24 * MINUTES)
                .eut(RECIPE_IV)
                .metadata(COAL_CASING_TIER, COAL_LuV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/luv_robot_arm")
            .itemOutputs(Robot_Arm_LuV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_LuV, 96),
                get(Electric_Piston_LuV, 48),
                get(Circuits.LuV.getWrap(1), 6),
                get(Circuits.IV.getWrap(1), 12),
                get(Circuits.EV.getWrap(1), 24),
                get(OrePrefixes.cableGt16, Materials.YttriumBariumCuprate, 18))
            .circuit(ROBOT_ARM_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 3 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 12_000),
                MaterialLibAPI.getFluidStack(Materials.HSSS, FluidShapes.fluidMolten, 8 * STACKS + 16 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_IV)
            .metadata(COAL_CASING_TIER, COAL_LuV)
            .addTo(componentAssemblyLineRecipes);

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/luv_sensor")
            .itemOutputs(Sensor_LuV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.HSSS, 48),
                get(Electric_Motor_LuV, 48),
                MaterialLibAPI.getStack(Materials.Ruridit, Shapes.plateDense, 42),
                get(QuantumStar, 48),
                get(Circuits.LuV.getWrap(1), 12),
                get(OrePrefixes.cableGt16, Materials.YttriumBariumCuprate, 21))
            .circuit(SENSOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 3 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Gallium, FluidShapes.fluidMolten, 36 * STACKS))
            .duration(24 * MINUTES)
            .eut(RECIPE_IV)
            .metadata(COAL_CASING_TIER, COAL_LuV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/luv_emitter")
            .itemOutputs(Emitter_LuV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.HSSS, 48),
                get(Electric_Motor_LuV, 48),
                get(QuantumStar, 48),
                get(Circuits.LuV.getWrap(1), 12),
                get(OrePrefixes.cableGt16, Materials.YttriumBariumCuprate, 21))
            .circuit(EMITTER_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 3 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Gallium, FluidShapes.fluidMolten, 36 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Ruridit, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(24 * MINUTES)
            .eut(RECIPE_IV)
            .metadata(COAL_CASING_TIER, COAL_LuV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/luv_field_gen")
            .itemOutputs(Field_Generator_LuV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.HSSS, 48),
                MaterialLibAPI.getStack(Materials.HSSS, Shapes.plateDense, 32),
                get(QuantumStar, 96),
                get(Emitter_LuV, 192),
                get(Circuits.ZPM.getWrap(1), 12),
                get(OrePrefixes.cableGt16, Materials.YttriumBariumCuprate, 24))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 3 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Ruridit, FluidShapes.fluidMolten, 24 * STACKS))
            .duration(24 * MINUTES)
            .eut(RECIPE_IV)
            .metadata(COAL_CASING_TIER, COAL_LuV)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void zpmRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/zpm_motor")
            .itemOutputs(Electric_Motor_ZPM.get(64))
            .itemInputsUnsafe(
                MaterialLibAPI.getStack(Materials.SamariumMagnetic, Shapes.stickLong, 48),
                get(OrePrefixes.cableGt16, Materials.VanadiumGallium, 24))
            .circuit(MOTOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 36_000),
                MaterialLibAPI.getFluidStack(Materials.Europium, FluidShapes.fluidMolten, 18 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 5 * STACKS + 5 * INGOTS + 3 * NUGGETS))
            .duration(24 * MINUTES)
            .eut(RECIPE_LuV)
            .metadata(COAL_CASING_TIER, COAL_ZPM)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/zpm_piston")
            .itemOutputs(Electric_Piston_ZPM.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_ZPM, 48),
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plateDense, 32),
                get(OrePrefixes.cableGt16, Materials.VanadiumGallium, 48))
            .circuit(PISTON_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 36_000),
                MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 9 * STACKS + 26 * INGOTS + 6 * NUGGETS))
            .duration(24 * MINUTES)
            .eut(RECIPE_LuV)
            .metadata(COAL_CASING_TIER, COAL_ZPM)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/zpm_robot_arm")
            .itemOutputs(Robot_Arm_ZPM.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_ZPM, 96),
                get(Electric_Piston_ZPM, 48),
                get(Circuits.ZPM.getWrap(1), 6),
                get(Circuits.LuV.getWrap(1), 12),
                get(Circuits.IV.getWrap(1), 24))
            .circuit(ROBOT_ARM_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 6 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 36_000),
                MaterialLibAPI.getFluidStack(Materials.VanadiumGallium, FluidShapes.fluidMolten, 9 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 8 * STACKS + 16 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_LuV)
            .metadata(COAL_CASING_TIER, COAL_ZPM)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnySyntheticRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/zpm_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_ZPM.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_ZPM, 48),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.VanadiumGallium, 24))
                .circuit(PUMP_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 36_000),
                    MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 7 * STACKS + 2 * INGOTS + 6 * NUGGETS),
                    MaterialLibAPI.getFluidStack(Materials.Enderium, FluidShapes.fluidMolten, 4 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (1 * STACKS + 32 * INGOTS)))
                .duration(24 * MINUTES)
                .eut(RECIPE_LuV)
                .metadata(COAL_CASING_TIER, COAL_ZPM)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/zpm_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_ZPM.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_ZPM, 96),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.VanadiumGallium, 24))
                .circuit(CONVEYOR_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 36_000),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (14 * STACKS + 58 * INGOTS)),
                    MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 3 * STACKS + 26 * INGOTS + 6 * NUGGETS))
                .duration(24 * MINUTES)
                .eut(RECIPE_LuV)
                .metadata(COAL_CASING_TIER, COAL_ZPM)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/zpm_sensor")
            .itemOutputs(Sensor_ZPM.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.NaquadahAlloy, 48),
                get(Electric_Motor_ZPM, 48),
                MaterialLibAPI.getStack(Materials.Osmiridium, Shapes.plateDense, 42),
                get(QuantumStar, 96),
                get(Circuits.ZPM.getWrap(1), 12))
            .circuit(SENSOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 6 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Trinium, FluidShapes.fluidMolten, 36 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.VanadiumGallium, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_LuV)
            .metadata(COAL_CASING_TIER, COAL_ZPM)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/zpm_emitter")
            .itemOutputs(Emitter_ZPM.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.NaquadahAlloy, 48),
                get(Electric_Motor_ZPM, 48),
                get(QuantumStar, 96),
                get(Circuits.ZPM.getWrap(1), 12))
            .circuit(EMITTER_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 6 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Trinium, FluidShapes.fluidMolten, 36 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.VanadiumGallium, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Osmiridium, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(24 * MINUTES)
            .eut(RECIPE_LuV)
            .metadata(COAL_CASING_TIER, COAL_ZPM)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/zpm_field_gen")
            .itemOutputs(Field_Generator_ZPM.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.NaquadahAlloy, 48),
                MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plateDense, 32),
                get(QuantumStar, 96),
                get(Emitter_ZPM, 192),
                get(Circuits.UV.getWrap(1), 12))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 6 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Europium, FluidShapes.fluidMolten, 24 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.VanadiumGallium, FluidShapes.fluidMolten, 12 * STACKS))
            .duration(24 * MINUTES)
            .eut(RECIPE_LuV)
            .metadata(COAL_CASING_TIER, COAL_ZPM)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void uvRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uv_motor")
            .itemOutputs(Electric_Motor_UV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.cableGt16, Materials.NaquadahAlloy, 24))
            .circuit(MOTOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 96_000),
                MaterialLibAPI.getFluidStack(Materials.Americium, FluidShapes.fluidMolten, 36 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 5 * STACKS + 5 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Samarium, FluidShapes.fluidMolten, 1 * STACKS + 32 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_ZPM)
            .metadata(COAL_CASING_TIER, COAL_UV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uv_piston")
            .itemOutputs(Electric_Piston_UV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UV, 48),
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plateDense, 32),
                get(OrePrefixes.cableGt16, Materials.NaquadahAlloy, 48))
            .circuit(PISTON_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 96_000),
                MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 9 * STACKS + 26 * INGOTS + 6 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_ZPM)
            .metadata(COAL_CASING_TIER, COAL_UV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uv_robot_arm")
            .itemOutputs(Robot_Arm_UV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UV, 96),
                get(Electric_Piston_UV, 48),
                get(Circuits.UV.getWrap(1), 6),
                get(Circuits.ZPM.getWrap(1), 12),
                get(Circuits.LuV.getWrap(1), 24))
            .circuit(ROBOT_ARM_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 96_000),
                MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 9 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 8 * STACKS + 16 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_ZPM)
            .metadata(COAL_CASING_TIER, COAL_UV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnySyntheticRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/uv_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_UV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UV, 48),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.NaquadahAlloy, 24))
                .circuit(PUMP_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 96_000),
                    MaterialLibAPI.getFluidStack(Materials.Naquadah, FluidShapes.fluidMolten, 9 * STACKS),
                    MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 7 * STACKS + 2 * INGOTS + 6 * NUGGETS),
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (3 * STACKS)))
                .duration(24 * MINUTES)
                .eut(RECIPE_ZPM)
                .metadata(COAL_CASING_TIER, COAL_UV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/uv_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_UV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UV, 96),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.NaquadahAlloy, 24))
                .circuit(CONVEYOR_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 96_000),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (29 * STACKS + 61 * INGOTS)),
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 3 * STACKS + 26 * INGOTS + 6 * NUGGETS))
                .duration(24 * MINUTES)
                .eut(RECIPE_ZPM)
                .metadata(COAL_CASING_TIER, COAL_UV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uv_sensor")
            .itemOutputs(Sensor_UV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.Neutronium, 48),
                get(Electric_Motor_UV, 48),
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plateDense, 42),
                get(Gravistar, 192),
                get(Circuits.UV.getWrap(1), 12))
            .circuit(SENSOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 42 * STACKS + 48 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_ZPM)
            .metadata(COAL_CASING_TIER, COAL_UV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uv_emitter")
            .itemOutputs(Emitter_UV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.Neutronium, 48),
                get(Electric_Motor_UV, 48),
                get(Gravistar, 192),
                get(Circuits.UV.getWrap(1), 12))
            .circuit(EMITTER_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 42 * STACKS + 48 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(24 * MINUTES)
            .eut(RECIPE_ZPM)
            .metadata(COAL_CASING_TIER, COAL_UV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uv_field_gen")
            .itemOutputs(Field_Generator_UV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.Neutronium, 48),
                MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plateDense, 32),
                get(Gravistar, 96),
                get(Emitter_UV, 192),
                get(Circuits.UHV.getWrap(1), 12))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Americium, FluidShapes.fluidMolten, 36 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.NaquadahAlloy, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 6 * STACKS + 48 * INGOTS))
            .duration(24 * MINUTES)
            .eut(RECIPE_ZPM)
            .metadata(COAL_CASING_TIER, COAL_UV)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void uhvRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uhv_motor")
            .itemOutputs(Electric_Motor_UHV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.cableGt16, Materials.Bedrockium, 24))
            .circuit(MOTOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.CosmicNeutronium, FluidShapes.fluidMolten, 10 * STACKS + 10 * INGOTS + 6 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Samarium, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UV)
            .metadata(COAL_CASING_TIER, COAL_UHV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uhv_piston")
            .itemOutputs(Electric_Piston_UHV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UHV, 48),
                MaterialLibAPI.getStack(Materials.CosmicNeutronium, Shapes.plateDense, 32),
                get(OrePrefixes.cableGt16, Materials.Bedrockium, 48))
            .circuit(PISTON_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.CosmicNeutronium, FluidShapes.fluidMolten, 18 * STACKS + 53 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UV)
            .metadata(COAL_CASING_TIER, COAL_UHV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uhv_robot_arm")
            .itemOutputs(Robot_Arm_UHV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UHV, 96),
                get(Electric_Piston_UHV, 48),
                get(Circuits.UHV.getWrap(1), 6),
                get(Circuits.UV.getWrap(1), 12),
                get(Circuits.ZPM.getWrap(1), 24))
            .circuit(ROBOT_ARM_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.CosmicNeutronium, FluidShapes.fluidMolten, 16 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Bedrockium, FluidShapes.fluidMolten, 9 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UV)
            .metadata(COAL_CASING_TIER, COAL_UHV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnySyntheticRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/uhv_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_UHV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UHV, 48),
                    MaterialLibAPI.getStack(Materials.CosmicNeutronium, Shapes.plateDense, 21),
                    get(OrePrefixes.cableGt16, Materials.Bedrockium, 24))
                .circuit(PUMP_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                    MaterialLibAPI.getFluidStack(Materials.CosmicNeutronium, FluidShapes.fluidMolten, 14 * STACKS + 5 * INGOTS + 3 * NUGGETS),
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 9 * STACKS),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (6 * STACKS)))
                .duration(40 * MINUTES)
                .eut(RECIPE_UV)
                .metadata(COAL_CASING_TIER, COAL_UHV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/uhv_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_UHV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UHV, 96),
                    MaterialLibAPI.getStack(Materials.CosmicNeutronium, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.Bedrockium, 24))
                .circuit(CONVEYOR_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (29 * STACKS + 61 * INGOTS)),
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.CosmicNeutronium, FluidShapes.fluidMolten, 6 * STACKS + 53 * INGOTS + 3 * NUGGETS))
                .duration(40 * MINUTES)
                .eut(RECIPE_UV)
                .metadata(COAL_CASING_TIER, COAL_UHV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uhv_sensor")
            .itemOutputs(Sensor_UHV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.CosmicNeutronium, 48),
                get(Electric_Motor_UHV, 48),
                MaterialLibAPI.getStack(Materials.CosmicNeutronium, Shapes.plateDense, 42),
                get(Gravistar, 384),
                get(Circuits.UHV.getWrap(1), 12))
            .circuit(SENSOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.ElectrumFlux, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Bedrockium, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UV)
            .metadata(COAL_CASING_TIER, COAL_UHV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uhv_emitter")
            .itemOutputs(Emitter_UHV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.CosmicNeutronium, 48),
                get(Electric_Motor_UHV, 48),
                get(Gravistar, 384),
                get(Circuits.UHV.getWrap(1), 12))
            .circuit(EMITTER_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.ElectrumFlux, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Bedrockium, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.CosmicNeutronium, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UV)
            .metadata(COAL_CASING_TIER, COAL_UHV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uhv_field_gen")
            .itemOutputs(Field_Generator_UHV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.CosmicNeutronium, 48),
                MaterialLibAPI.getStack(Materials.CosmicNeutronium, Shapes.plateDense, 32),
                get(Gravistar, 192),
                get(Emitter_UHV, 192),
                get(Circuits.UEV.getWrap(1), 12))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Neutronium, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Bedrockium, FluidShapes.fluidMolten, 12 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UV)
            .metadata(COAL_CASING_TIER, COAL_UHV)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void uevRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uev_motor")
            .itemOutputs(Electric_Motor_UEV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.cableGt16, Materials.Draconium, 24))
            .circuit(MOTOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.CosmicNeutronium, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 16 * STACKS + 10 * INGOTS + 6 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.TengamPurified, FluidShapes.fluidMolten, 6 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UHV)
            .metadata(COAL_CASING_TIER, COAL_UEV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uev_piston")
            .itemOutputs(Electric_Piston_UEV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UEV, 48),
                MaterialLibAPI.getStack(Materials.Infinity, Shapes.plateDense, 32),
                get(OrePrefixes.cableGt16, Materials.Draconium, 48))
            .circuit(PISTON_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 18 * STACKS + 53 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UHV)
            .metadata(COAL_CASING_TIER, COAL_UEV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uev_robot_arm")
            .itemOutputs(Robot_Arm_UEV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UEV, 96),
                get(Electric_Piston_UEV, 48),
                get(Circuits.UEV.getWrap(1), 6),
                get(Circuits.UHV.getWrap(1), 12),
                get(Circuits.UV.getWrap(1), 24))
            .circuit(ROBOT_ARM_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 16 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Draconium, FluidShapes.fluidMolten, 9 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UHV)
            .metadata(COAL_CASING_TIER, COAL_UEV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnySyntheticRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/uev_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_UEV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UEV, 48),
                    get(OrePrefixes.pipeLarge, Materials.NetherStar, 96),
                    MaterialLibAPI.getStack(Materials.Infinity, Shapes.plateDense, 21),
                    get(OrePrefixes.cableGt16, Materials.Draconium, 24))
                .circuit(PUMP_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                    MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 14 * STACKS + 5 * INGOTS + 3 * NUGGETS),
                    MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (12 * STACKS)))
                .duration(40 * MINUTES)
                .eut(RECIPE_UHV)
                .metadata(COAL_CASING_TIER, COAL_UEV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/uev_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_UEV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UEV, 96),
                    MaterialLibAPI.getStack(Materials.Infinity, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.Draconium, 24))
                .circuit(CONVEYOR_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 192_000),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (59 * STACKS + 58 * INGOTS)),
                    MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 6 * STACKS + 53 * INGOTS + 3 * NUGGETS))
                .duration(40 * MINUTES)
                .eut(RECIPE_UHV)
                .metadata(COAL_CASING_TIER, COAL_UEV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uev_sensor")
            .itemOutputs(Sensor_UEV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.Infinity, 48),
                get(Electric_Motor_UEV, 48),
                MaterialLibAPI.getStack(Materials.Infinity, Shapes.plateDense, 42),
                get(Gravistar, 768),
                get(Circuits.UEV.getWrap(1), 12))
            .circuit(SENSOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.InfinityCatalyst, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Draconium, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UHV)
            .metadata(COAL_CASING_TIER, COAL_UEV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uev_emitter")
            .itemOutputs(Emitter_UEV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.Infinity, 48),
                get(Electric_Motor_UEV, 48),
                get(Gravistar, 768),
                get(Circuits.UEV.getWrap(1), 12))
            .circuit(EMITTER_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.InfinityCatalyst, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Draconium, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 6 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UHV)
            .metadata(COAL_CASING_TIER, COAL_UEV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uev_field_gen")
            .itemOutputs(Field_Generator_UEV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.Infinity, 48),
                MaterialLibAPI.getStack(Materials.Infinity, Shapes.plateDense, 32),
                get(Gravistar, 384),
                get(Emitter_UEV, 192),
                get(Circuits.UIV.getWrap(1), 12))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Tritanium, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Draconium, FluidShapes.fluidMolten, 12 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UHV)
            .metadata(COAL_CASING_TIER, COAL_UEV)
            .addTo(componentAssemblyLineRecipes);
    }

    /**
     * UIV Special Rule:
     * Proto-Halkonite parts are reduced to their composite parts:
     * - Create two recipes, one for Infinity, one for Creon + Mellion (50% each)
     * - Include the Superfluid cost from the Vacuum Freezer step
     * - Drop the Super Coolant cost from the Vacuum Freezer step
     */
    private static void uivRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uiv_motor_infinity")
            .itemOutputs(Electric_Motor_UIV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.cableGt16, Materials.NetherStar, 24))
            .circuit(MOTOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 32 * STACKS + 53 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.MoltenProtoHalkoniteBase, FluidShapes.fluidGt, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.TranscendentMetal, FluidShapes.fluidMolten, 16 * STACKS + 10 * INGOTS + 6 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.TengamPurified, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UEV)
            .metadata(COAL_CASING_TIER, COAL_UIV)
            .addTo(componentAssemblyLineRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uiv_motor_creon_mellion")
            .itemOutputs(Electric_Motor_UIV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.cableGt16, Materials.NetherStar, 24))
            .circuit(MOTOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 32 * STACKS + 53 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.MoltenProtoHalkoniteBase, FluidShapes.fluidGt, 24 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Creon, FluidShapes.fluidMolten, 24 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Mellion, FluidShapes.fluidMolten, 24 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.TranscendentMetal, FluidShapes.fluidMolten, 16 * STACKS + 10 * INGOTS + 6 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.TengamPurified, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UEV)
            .metadata(COAL_CASING_TIER, COAL_UIV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uiv_piston")
            .itemOutputs(Electric_Piston_UIV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UIV, 48),
                MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plateDense, 32),
                get(OrePrefixes.cableGt16, Materials.NetherStar, 48))
            .circuit(PISTON_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.TranscendentMetal, FluidShapes.fluidMolten, 18 * STACKS + 53 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UEV)
            .metadata(COAL_CASING_TIER, COAL_UIV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uiv_robot_arm")
            .itemOutputs(Robot_Arm_UIV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UIV, 96),
                get(Electric_Piston_UIV, 48),
                get(Circuits.UIV.getWrap(1), 6),
                get(Circuits.UEV.getWrap(1), 12),
                get(Circuits.UHV.getWrap(1), 24),
                get(OrePrefixes.cableGt16, Materials.NetherStar, 72))
            .circuit(ROBOT_ARM_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.TranscendentMetal, FluidShapes.fluidMolten, 16 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UEV)
            .metadata(COAL_CASING_TIER, COAL_UIV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnySyntheticRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/uiv_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_UIV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UIV, 48),
                    MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plateDense, 21),
                    get(OrePrefixes.cableGt16, Materials.NetherStar, 24))
                .circuit(PUMP_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 192_000),
                    MaterialLibAPI.getFluidStack(Materials.TranscendentMetal, FluidShapes.fluidMolten, 14 * STACKS + 5 * INGOTS + 3 * NUGGETS),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (12 * STACKS)),
                    MaterialLibAPI.getFluidStack(Materials.DraconiumAwakened, FluidShapes.fluidMolten, 9 * STACKS),
                    MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
                .duration(40 * MINUTES)
                .eut(RECIPE_UEV)
                .metadata(COAL_CASING_TIER, COAL_UIV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/uiv_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_UIV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UIV, 96),
                    MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.NetherStar, 24))
                .circuit(CONVEYOR_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 192_000),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (59 * STACKS + 58 * INGOTS)),
                    MaterialLibAPI.getFluidStack(Materials.TranscendentMetal, FluidShapes.fluidMolten, 6 * STACKS + 53 * INGOTS + 3 * NUGGETS),
                    MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
                .duration(40 * MINUTES)
                .eut(RECIPE_UEV)
                .metadata(COAL_CASING_TIER, COAL_UIV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uiv_sensor")
            .itemOutputs(Sensor_UIV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.TranscendentMetal, 48),
                get(Electric_Motor_UIV, 48),
                MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plateDense, 42),
                get(NuclearStar, 96),
                get(Circuits.UIV.getWrap(1), 12),
                get(OrePrefixes.cableGt16, Materials.NetherStar, 84))
            .circuit(SENSOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.ArceusAlloy2B, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.LafiumCompound, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CinobiteA243, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Pikyonium64B, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UEV)
            .metadata(COAL_CASING_TIER, COAL_UIV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uiv_emitter")
            .itemOutputs(Emitter_UIV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.TranscendentMetal, 48),
                get(Electric_Motor_UIV, 48),
                get(NuclearStar, 96),
                get(Circuits.UIV.getWrap(1), 12),
                get(OrePrefixes.cableGt16, Materials.NetherStar, 84))
            .circuit(EMITTER_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.ArceusAlloy2B, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.LafiumCompound, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CinobiteA243, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Pikyonium64B, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.TranscendentMetal, FluidShapes.fluidMolten, 6 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UEV)
            .metadata(COAL_CASING_TIER, COAL_UIV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uiv_field_gen_infinity")
            .itemOutputs(Field_Generator_UIV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.TranscendentMetal, 48),
                MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plateDense, 32),
                get(NuclearStar, 48),
                get(Emitter_UIV, 192),
                get(Circuits.UMV.getWrap(1), 12),
                get(OrePrefixes.cableGt16, Materials.NetherStar, 96))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MoltenProtoHalkoniteBase, FluidShapes.fluidGt, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 48 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UEV)
            .metadata(COAL_CASING_TIER, COAL_UIV)
            .addTo(componentAssemblyLineRecipes);

        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uiv_field_gen_creon_mellion")
            .itemOutputs(Field_Generator_UIV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.TranscendentMetal, 48),
                MaterialLibAPI.getStack(Materials.TranscendentMetal, Shapes.plateDense, 32),
                get(NuclearStar, 48),
                get(Emitter_UIV, 192),
                get(Circuits.UMV.getWrap(1), 12),
                get(OrePrefixes.cableGt16, Materials.NetherStar, 96))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MoltenProtoHalkoniteBase, FluidShapes.fluidGt, 24 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Creon, FluidShapes.fluidMolten, 24 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Mellion, FluidShapes.fluidMolten, 24 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UEV)
            .metadata(COAL_CASING_TIER, COAL_UIV)
            .addTo(componentAssemblyLineRecipes);
    }

    private static void umvRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/umv_motor")
            .itemOutputs(Electric_Motor_UMV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.cableGt16, Materials.Quantium, 24))
            .circuit(MOTOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.Hypogen, FluidShapes.fluidMolten, 51 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.TengamPurified, FluidShapes.fluidMolten, 24 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 16 * STACKS + 10 * INGOTS + 6 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UIV)
            .metadata(COAL_CASING_TIER, COAL_UMV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/umv_piston")
            .itemOutputs(Electric_Piston_UMV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UMV, 48),
                MaterialLibAPI.getStack(Materials.SpaceTime, Shapes.plateDense, 32),
                get(OrePrefixes.cableGt16, Materials.Quantium, 48))
            .circuit(PISTON_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 18 * STACKS + 53 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Hypogen, FluidShapes.fluidMolten, 3 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UIV)
            .metadata(COAL_CASING_TIER, COAL_UMV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/umv_robot_arm")
            .itemOutputs(Robot_Arm_UMV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UMV, 96),
                get(Electric_Piston_UMV, 48),
                get(Circuits.UMV.getWrap(1), 6),
                get(Circuits.UIV.getWrap(1), 12),
                get(Circuits.UEV.getWrap(1), 24))
            .circuit(ROBOT_ARM_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 192_000),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 16 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 9 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Hypogen, FluidShapes.fluidMolten, 3 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UIV)
            .metadata(COAL_CASING_TIER, COAL_UMV)
            .addTo(componentAssemblyLineRecipes);

        for (var rubber : Wildcard.AnySyntheticRubber.members()) {
            // Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/umv_pump_" + rubber.getName())
                .itemOutputs(Electric_Pump_UMV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UMV, 48),
                    MaterialLibAPI.getStack(Materials.SpaceTime, Shapes.plateDense, 21),
                    get(OrePrefixes.cableGt16, Materials.Quantium, 24))
                .circuit(PUMP_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 192_000),
                    MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 14 * STACKS + 5 * INGOTS + 3 * NUGGETS),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (12 * STACKS)),
                    MaterialLibAPI.getFluidStack(Materials.Infinity, FluidShapes.fluidMolten, 9 * STACKS),
                    MaterialLibAPI.getFluidStack(Materials.Hypogen, FluidShapes.fluidMolten, 3 * STACKS),
                    MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
                .duration(40 * MINUTES)
                .eut(RECIPE_UIV)
                .metadata(COAL_CASING_TIER, COAL_UMV)
                .addTo(componentAssemblyLineRecipes);

            // Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("coal/umv_conveyor_" + rubber.getName())
                .itemOutputs(Conveyor_Module_UMV.get(64))
                .itemInputsUnsafe(
                    get(Electric_Motor_UMV, 96),
                    MaterialLibAPI.getStack(Materials.SpaceTime, Shapes.plateDense, 10),
                    get(OrePrefixes.cableGt16, Materials.Quantium, 24))
                .circuit(CONVEYOR_CIRCUIT)
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 192_000),
                    MaterialLibAPI.findFluidStack(rubber, FluidShapes.fluidMolten, (int) (59 * STACKS + 58 * INGOTS)),
                    MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 6 * STACKS + 53 * INGOTS + 3 * NUGGETS),
                    MaterialLibAPI.getFluidStack(Materials.Hypogen, FluidShapes.fluidMolten, 3 * STACKS),
                    MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
                .duration(40 * MINUTES)
                .eut(RECIPE_UIV)
                .metadata(COAL_CASING_TIER, COAL_UMV)
                .addTo(componentAssemblyLineRecipes);
        }

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/umv_sensor")
            .itemOutputs(Sensor_UMV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.SpaceTime, 48),
                get(Electric_Motor_UMV, 48),
                MaterialLibAPI.getStack(Materials.SpaceTime, Shapes.plateDense, 42),
                get(NuclearStar, 192),
                get(Circuits.UMV.getWrap(1), 12))
            .circuit(SENSOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 15 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Quantum, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.AstralTitanium, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Titansteel, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Hypogen, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UIV)
            .metadata(COAL_CASING_TIER, COAL_UMV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/umv_emitter")
            .itemOutputs(Emitter_UMV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.SpaceTime, 48),
                get(Electric_Motor_UMV, 48),
                get(NuclearStar, 192),
                get(Circuits.UMV.getWrap(1), 12))
            .circuit(EMITTER_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 15 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Quantum, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.AstralTitanium, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Titansteel, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 6 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Hypogen, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UIV)
            .metadata(COAL_CASING_TIER, COAL_UMV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/umv_field_gen")
            .itemOutputs(Field_Generator_UMV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.SpaceTime, 48),
                MaterialLibAPI.getStack(Materials.SpaceTime, Shapes.plateDense, 32),
                get(NuclearStar, 96),
                get(Emitter_UMV, 192),
                get(Circuits.UXV.getWrap(1), 12))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 13 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Hypogen, FluidShapes.fluidMolten, 51 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Quantium, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.CelestialTungsten, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UIV)
            .metadata(COAL_CASING_TIER, COAL_UMV)
            .addTo(componentAssemblyLineRecipes);
    }

    /**
     * UXV Special Rule:
     * MHDCSM parts are reduced to their composite parts:
     * - When breaking down MHDCSM parts into fluid with usual rules, add an equal amount of Eternity as well.
     * - Gather the total number of UHV circuits that would have been used, reduce by 25%, then add as circuit wraps.
     * - Put these added UHV circuits in the middle, approximately where they would go if this recipe took circuits.
     *   If this recipe does take circuits, put them directly after higher tiered circuits.
     */
    private static void uxvRecipes() {
        // Motor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uxv_motor")
            .itemOutputs(Electric_Motor_UXV.get(64))
            .itemInputsUnsafe(
                get(EnergisedTesseract, 48),
                get(Circuits.UHV.getWrap(1), 114),
                get(OrePrefixes.wireGt16, Materials.SpaceTime, 48),
                get(OrePrefixes.nanite, Materials.Gold, 12))
            .circuit(MOTOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 384_000),
                MaterialLibAPI.getFluidStack(Materials.MHDCSM, FluidShapes.fluidMolten, 31 * STACKS + 10 * INGOTS + 6 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Eternity, FluidShapes.fluidMolten, 28 * STACKS + 10 * INGOTS + 6 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Universium, FluidShapes.fluidMolten, 15 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MagMatter, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.SuperconductorUMVBase, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UMV)
            .metadata(COAL_CASING_TIER, COAL_UXV)
            .addTo(componentAssemblyLineRecipes);

        // Piston
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uxv_piston")
            .itemOutputs(Electric_Piston_UXV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UXV, 48),
                get(Circuits.UHV.getWrap(1), 84),
                get(OrePrefixes.nanite, Materials.Gold, 12))
            .circuit(PISTON_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 384_000),
                MaterialLibAPI.getFluidStack(Materials.MHDCSM, FluidShapes.fluidMolten, 26 * STACKS + 21 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Eternity, FluidShapes.fluidMolten, 23 * STACKS + 21 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 15 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MagMatter, FluidShapes.fluidMolten, 9 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Universium, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UMV)
            .metadata(COAL_CASING_TIER, COAL_UXV)
            .addTo(componentAssemblyLineRecipes);

        // Robot Arm
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uxv_robot_arm")
            .itemOutputs(Robot_Arm_UXV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UXV, 96),
                get(Electric_Piston_UXV, 48),
                get(Circuits.UXV.getWrap(1), 6),
                get(Circuits.UMV.getWrap(1), 12),
                get(Circuits.UIV.getWrap(1), 24),
                get(Circuits.UHV.getWrap(1), 54),
                get(OrePrefixes.nanite, Materials.Gold, 24))
            .circuit(ROBOT_ARM_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 384_000),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 21 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MHDCSM, FluidShapes.fluidMolten, 19 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Eternity, FluidShapes.fluidMolten, 16 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.MagMatter, FluidShapes.fluidMolten, 10 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Universium, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UMV)
            .metadata(COAL_CASING_TIER, COAL_UXV)
            .addTo(componentAssemblyLineRecipes);

        // Pump
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uxv_pump")
            .itemOutputs(Electric_Pump_UXV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UXV, 48),
                get(Circuits.UHV.getWrap(1), 42),
                get(OrePrefixes.wireGt16, Materials.SpaceTime, 48),
                get(OrePrefixes.nanite, Materials.Gold, 12))
            .circuit(PUMP_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 384_000),
                MaterialLibAPI.getFluidStack(Materials.MHDCSM, FluidShapes.fluidMolten, 20 * STACKS + 5 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Eternity, FluidShapes.fluidMolten, 17 * STACKS + 5 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.MagMatter, FluidShapes.fluidMolten, 12 * STACKS + 48 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.RadoxPolymer, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Kevlar, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Universium, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UMV)
            .metadata(COAL_CASING_TIER, COAL_UXV)
            .addTo(componentAssemblyLineRecipes);

        // Conveyor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uxv_conveyor")
            .itemOutputs(Conveyor_Module_UXV.get(64))
            .itemInputsUnsafe(
                get(Electric_Motor_UXV, 96),
                get(Circuits.UHV.getWrap(1), 36),
                get(OrePrefixes.wireGt16, Materials.SpaceTime, 48),
                get(OrePrefixes.nanite, Materials.Gold, 12))
            .circuit(CONVEYOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.DimensionallyShiftedSuperfluid, FluidShapes.fluidGt, 384_000),
                MaterialLibAPI.getFluidStack(Materials.RadoxPolymer, FluidShapes.fluidMolten, 59 * STACKS + 58 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Kevlar, FluidShapes.fluidMolten, 59 * STACKS + 58 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.MHDCSM, FluidShapes.fluidMolten, 11 * STACKS + 21 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.Eternity, FluidShapes.fluidMolten, 8 * STACKS + 21 * INGOTS + 3 * NUGGETS),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 3 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Universium, FluidShapes.fluidMolten, 3 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UMV)
            .metadata(COAL_CASING_TIER, COAL_UXV)
            .addTo(componentAssemblyLineRecipes);

        // Sensor
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uxv_sensor")
            .itemOutputs(Sensor_UXV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.MHDCSM, 48),
                get(Electric_Motor_UXV, 48),
                get(PseudoStar, 48),
                get(Circuits.UXV.getWrap(1), 12),
                get(Circuits.UHV.getWrap(1), 48),
                get(OrePrefixes.nanite, Materials.Gold, 24))
            .circuit(SENSOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 75 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 36 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MHDCSM, FluidShapes.fluidMolten, 21 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Eternity, FluidShapes.fluidMolten, 18 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Universium, FluidShapes.fluidMolten, 15 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MagMatter, FluidShapes.fluidMolten, 12 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UMV)
            .metadata(COAL_CASING_TIER, COAL_UXV)
            .addTo(componentAssemblyLineRecipes);

        // Emitter
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uxv_emitter")
            .itemOutputs(Emitter_UXV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.MHDCSM, 48),
                get(Electric_Motor_UXV, 48),
                get(PseudoStar, 48),
                get(Circuits.UXV.getWrap(1), 12),
                get(Circuits.UHV.getWrap(1), 48),
                get(OrePrefixes.nanite, Materials.Gold, 24))
            .circuit(EMITTER_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 75 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 36 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MHDCSM, FluidShapes.fluidMolten, 21 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Eternity, FluidShapes.fluidMolten, 18 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.Universium, FluidShapes.fluidMolten, 15 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MagMatter, FluidShapes.fluidMolten, 12 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UMV)
            .metadata(COAL_CASING_TIER, COAL_UXV)
            .addTo(componentAssemblyLineRecipes);

        // Field Generator
        GTValues.RA.stdBuilder()
            .modifiedByVariant(AlteredPricing)
            .recipeID("coal/uxv_field_gen")
            .itemOutputs(Field_Generator_UXV.get(64))
            .itemInputsUnsafe(
                get(OrePrefixes.frameGt, Materials.MHDCSM, 48),
                get(PseudoStar, 192),
                get(Emitter_UXV, 192),
                get(Circuits.MAX.getWrap(1), 12),
                get(Circuits.UHV.getWrap(1), 66),
                get(OrePrefixes.nanite, Materials.Gold, 36))
            .circuit(FIELD_GENERATOR_CIRCUIT)
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 75 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.SpaceTime, FluidShapes.fluidMolten, 27 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MHDCSM, FluidShapes.fluidMolten, 19 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Eternity, FluidShapes.fluidMolten, 16 * STACKS + 32 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Universium, FluidShapes.fluidMolten, 15 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.MagMatter, FluidShapes.fluidMolten, 12 * STACKS),
                MaterialLibAPI.getFluidStack(Materials.SuperconductorUMVBase, FluidShapes.fluidMolten, 12 * STACKS))
            .duration(40 * MINUTES)
            .eut(RECIPE_UMV)
            .metadata(COAL_CASING_TIER, COAL_UXV)
            .addTo(componentAssemblyLineRecipes);
    }
    // spotless:on

    // CoAL recipes regularly require overly large ItemStacks, this lets use cleanly and
    // conveniently get over-sized stacks of many different types of items with different storages.
    private static ItemStack get(OrePrefixes prefix, Material material, int amount) {
        return GTUtility.copyAmountUnsafe(amount, MaterialParts.stack(prefix, material, 1));
    }

    private static ItemStack get(ItemList item, int amount) {
        return GTUtility.copyAmountUnsafe(amount, item.get(1));
    }

    private static ItemStack get(ItemStack stack, int amount) {
        return GTUtility.copyAmountUnsafe(amount, stack);
    }
}
