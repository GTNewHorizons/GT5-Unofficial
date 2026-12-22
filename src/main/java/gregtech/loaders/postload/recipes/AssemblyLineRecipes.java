package gregtech.loaders.postload.recipes;

import static gregtech.api.enums.Mods.EternalSingularity;
import static gregtech.api.enums.Mods.NewHorizonsCoreMod;
import static gregtech.api.enums.Variants.AlteredPricing;
import static gregtech.api.util.GTModHandler.getModItem;
import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.STACKS;
import static gregtech.api.util.GTRecipeConstants.AssemblyLine;
import static gregtech.api.util.GTRecipeConstants.RESEARCH_ITEM;
import static gregtech.api.util.GTRecipeConstants.SCANNING;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.Circuits;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.BlockShapes;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.enums.materials.TEBlockShapes;
import gregtech.api.enums.materials.Wildcard;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.recipe.Scanning;
import gtPlusPlus.core.fluids.GTPPFluids;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.thermalfoundation.fluid.TFFluids;
import tectech.thing.CustomItemList;

@SuppressWarnings({ "PointlessArithmeticExpression" })
public class AssemblyLineRecipes implements Runnable {

    private final Material LuVMat;

    public AssemblyLineRecipes() {
        LuVMat = Materials.Ruridit;
    }

    @Override
    public void run() {
        // recipe len:
        // LUV 6 72000 600 32k
        // ZPM 9 144000 1200 125k
        // UV- 12 288000 1800 500k
        // UV+/UHV- 14 360000 2100 2000k
        // UHV+ 16 576000 2400 4000k

        // addAssemblylineRecipe(ItemStack aResearchItem, int aResearchTime, ItemStack[] aInputs, FluidStack[]
        // aFluidInputs, ItemStack aOutput1, int aDuration, int aEUt);

        // indalloy and ruridit are from gt++ and bartworks which are not dependencies

        // Motors
        {
            // LuV motor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/luv_motor")
                .metadata(RESEARCH_ITEM, ItemList.Electric_Motor_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_EV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.SamariumMagnetic, Shapes.stick, 1),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.stickLong, 2),
                    MaterialLibAPI.getStack(LuVMat, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(LuVMat, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.YttriumBariumCuprate, TEBlockShapes.cableGt01, 2))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 1 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 250))
                .itemOutputs(ItemList.Electric_Motor_LuV.get(1))
                .eut(TierEU.RECIPE_IV)
                .duration(30 * SECONDS)
                .addTo(AssemblyLine);

            // ZPM motor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/zpm_motor")
                .metadata(RESEARCH_ITEM, ItemList.Electric_Motor_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.SamariumMagnetic, Shapes.stick, 2),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.stickLong, 4),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.ring, 4),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.round, 16),
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.cableGt04, 2))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 2 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 750))
                .itemOutputs(ItemList.Electric_Motor_ZPM.get(1))
                .eut(TierEU.RECIPE_LuV)
                .duration(30 * SECONDS)
                .addTo(AssemblyLine);

            // UV motor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/uv_motor")
                .metadata(RESEARCH_ITEM, ItemList.Electric_Motor_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.SamariumMagnetic, Shapes.stickLong, 2),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.stickLong, 4),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.ring, 4),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.round, 16),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt04, 2))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 2_000))
                .itemOutputs(ItemList.Electric_Motor_UV.get(1))
                .eut(TierEU.RECIPE_ZPM)
                .duration(30 * SECONDS)
                .addTo(AssemblyLine);
        }

        // Pumps
        {
            // LuV Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/luv_pump")
                .metadata(RESEARCH_ITEM, ItemList.Electric_Pump_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_EV))
                .itemInputs(
                    ItemList.Electric_Motor_LuV.get(1),
                    MaterialLibAPI.getStack(Materials.NiobiumTitanium, TEBlockShapes.pipeSmall, 2),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.plate, 2),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.screw, 8),
                    new Object[] { Wildcard.AnySyntheticRubber.ingredient(OrePrefixes.ring), 4 },
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.rotor, 2),
                    MaterialLibAPI.getStack(Materials.YttriumBariumCuprate, TEBlockShapes.cableGt01, 2))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 1 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 250))
                .itemOutputs(ItemList.Electric_Pump_LuV.get(1))
                .eut(TierEU.RECIPE_IV)
                .duration(30 * SECONDS)
                .addTo(AssemblyLine);

            // ZPM Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/zpm_pump")
                .metadata(RESEARCH_ITEM, ItemList.Electric_Pump_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    ItemList.Electric_Motor_ZPM.get(1),
                    MaterialLibAPI.getStack(Materials.Enderium, TEBlockShapes.pipeMedium, 2),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plate, 2),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.screw, 8),
                    new Object[] { Wildcard.AnySyntheticRubber.ingredient(OrePrefixes.ring), 8 },
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.rotor, 2),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.cableGt04, 2))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 2 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 750))
                .itemOutputs(ItemList.Electric_Pump_ZPM.get(1))
                .eut(TierEU.RECIPE_LuV)
                .duration(30 * SECONDS)
                .addTo(AssemblyLine);

            // UV Pump
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/uv_pump")
                .metadata(RESEARCH_ITEM, ItemList.Electric_Pump_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Electric_Motor_UV.get(1),
                    MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.pipeLarge, 2),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 2),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.screw, 8),
                    new Object[] { Wildcard.AnySyntheticRubber.ingredient(OrePrefixes.ring), 16 },
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.rotor, 2),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt04, 2))
                .itemOutputs(ItemList.Electric_Pump_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 2_000))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);
        }

        // Conveyors
        {
            // LuV Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/luv_conveyor")
                .metadata(RESEARCH_ITEM, ItemList.Conveyor_Module_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_EV))
                .itemInputs(
                    ItemList.Electric_Motor_LuV.get(2),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.plate, 2),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.ring, 4),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.round, 32),
                    MaterialLibAPI.getStack(Materials.YttriumBariumCuprate, TEBlockShapes.cableGt01, 2),
                    new Object[] { Wildcard.AnySyntheticRubber.ingredient(OrePrefixes.plate), 10 })
                .itemOutputs(ItemList.Conveyor_Module_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 1 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 250))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(AssemblyLine);

            // ZPM Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/zpm_conveyor")
                .metadata(RESEARCH_ITEM, ItemList.Conveyor_Module_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    ItemList.Electric_Motor_ZPM.get(2),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plate, 2),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.ring, 4),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.round, 32),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.cableGt04, 2),
                    new Object[] { Wildcard.AnySyntheticRubber.ingredient(OrePrefixes.plate), 20 })
                .itemOutputs(ItemList.Conveyor_Module_ZPM.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 2 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 750))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // UV Conveyor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/uv_conveyor")
                .metadata(RESEARCH_ITEM, ItemList.Conveyor_Module_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Electric_Motor_UV.get(2),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 2),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.ring, 4),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.round, 32),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt04, 2),
                    new Object[] { Wildcard.AnySyntheticRubber.ingredient(OrePrefixes.plate), 40 })
                .itemOutputs(ItemList.Conveyor_Module_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 2_000))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);
        }

        // Pistons
        {
            // LuV Piston
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/luv_piston")
                .metadata(RESEARCH_ITEM, ItemList.Electric_Piston_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_EV))
                .itemInputs(
                    ItemList.Electric_Motor_LuV.get(1),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.plate, 6),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.ring, 4),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.round, 32),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.stick, 4),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.gearGt, 1),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.gearGtSmall, 2),
                    MaterialLibAPI.getStack(Materials.YttriumBariumCuprate, TEBlockShapes.cableGt01, 4))
                .itemOutputs(ItemList.Electric_Piston_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 1 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 250))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(AssemblyLine);

            // ZPM Pistons
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/zpm_piston")
                .metadata(RESEARCH_ITEM, ItemList.Electric_Piston_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    ItemList.Electric_Motor_ZPM.get(1),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plate, 6),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.ring, 4),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.round, 32),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.stick, 4),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.gearGt, 1),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.gearGtSmall, 2),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.cableGt04, 4))
                .itemOutputs(ItemList.Electric_Piston_ZPM.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 2 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 750))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // UV Piston
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/uv_piston")
                .metadata(RESEARCH_ITEM, ItemList.Electric_Piston_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Electric_Motor_UV.get(1),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 6),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.ring, 4),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.round, 32),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.stick, 4),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.gearGt, 1),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.gearGtSmall, 2),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt04, 4))
                .itemOutputs(ItemList.Electric_Piston_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 2_000))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);
        }

        // RobotArms
        {
            // LuV Robot Arm
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/luv_robot_arm")
                .metadata(RESEARCH_ITEM, ItemList.Robot_Arm_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_EV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.stickLong, 4),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.gearGt, 1),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.gearGtSmall, 3),
                    ItemList.Electric_Motor_LuV.get(2),
                    ItemList.Electric_Piston_LuV.get(1),
                    new Object[] { Circuits.LuV.getIngredient(), 2 },
                    new Object[] { Circuits.IV.getIngredient(), 4 },
                    new Object[] { Circuits.EV.getIngredient(), 8 },
                    MaterialLibAPI.getStack(Materials.YttriumBariumCuprate, TEBlockShapes.cableGt01, 6))
                .itemOutputs(ItemList.Robot_Arm_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 4 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 250))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(AssemblyLine);

            // ZPM Robot Arm
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/zpm_robot_arm")
                .metadata(RESEARCH_ITEM, ItemList.Robot_Arm_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.stickLong, 4),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.gearGt, 1),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.gearGtSmall, 3),
                    ItemList.Electric_Motor_ZPM.get(2),
                    ItemList.Electric_Piston_ZPM.get(1),
                    new Object[] { Circuits.ZPM.getIngredient(), 2 },
                    new Object[] { Circuits.LuV.getIngredient(), 4 },
                    new Object[] { Circuits.IV.getIngredient(), 8 },
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.cableGt04, 6))
                .itemOutputs(ItemList.Robot_Arm_ZPM.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 8 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 750))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // UV Robot Arm
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/uv_robot_arm")
                .metadata(RESEARCH_ITEM, ItemList.Robot_Arm_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.stickLong, 4),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.gearGt, 1),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.gearGtSmall, 3),
                    ItemList.Electric_Motor_UV.get(2),
                    ItemList.Electric_Piston_UV.get(1),
                    new Object[] { Circuits.UV.getIngredient(), 2 },
                    new Object[] { Circuits.ZPM.getIngredient(), 4 },
                    new Object[] { Circuits.LuV.getIngredient(), 8 },
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt04, 6))
                .itemOutputs(ItemList.Robot_Arm_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 16 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 2_000))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);
        }

        // Emitters
        {
            // LuV Emitter
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/luv_emitter")
                .metadata(RESEARCH_ITEM, ItemList.Emitter_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_EV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.HSSS, TEBlockShapes.frameGt, 1),
                    ItemList.Electric_Motor_LuV.get(1),
                    MaterialLibAPI.getStack(LuVMat, Shapes.stick, 8),
                    ItemList.QuantumStar.get(1),
                    new Object[] { Circuits.LuV.getIngredient(), 4 },
                    MaterialLibAPI.getStack(Materials.Gallium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Gallium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Gallium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.YttriumBariumCuprate, TEBlockShapes.cableGt01, 7))
                .itemOutputs(ItemList.Emitter_LuV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(AssemblyLine);

            // ZPM Emitter
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/zpm_emitter")
                .metadata(RESEARCH_ITEM, ItemList.Emitter_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.frameGt, 1),
                    ItemList.Electric_Motor_ZPM.get(1),
                    MaterialLibAPI.getStack(Materials.Osmiridium, Shapes.stick, 8),
                    ItemList.QuantumStar.get(2),
                    new Object[] { Circuits.ZPM.getIngredient(), 4 },
                    MaterialLibAPI.getStack(Materials.Trinium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Trinium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Trinium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.cableGt04, 7))
                .itemOutputs(ItemList.Emitter_ZPM.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // UV Emitter
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/uv_emitter")
                .metadata(RESEARCH_ITEM, ItemList.Emitter_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.frameGt, 1),
                    ItemList.Electric_Motor_UV.get(1),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.stick, 8),
                    ItemList.Gravistar.get(4),
                    new Object[] { Circuits.UV.getIngredient(), 4 },
                    MaterialLibAPI.getStack(Materials.Naquadria, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Naquadria, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Naquadria, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt04, 7))
                .itemOutputs(ItemList.Emitter_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);
        }

        // Sensors
        {
            // LuV Sensor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/luv_sensor")
                .metadata(RESEARCH_ITEM, ItemList.Sensor_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_EV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.HSSS, TEBlockShapes.frameGt, 1),
                    ItemList.Electric_Motor_LuV.get(1),
                    MaterialLibAPI.getStack(LuVMat, Shapes.plate, 8),
                    ItemList.QuantumStar.get(1),
                    new Object[] { Circuits.LuV.getIngredient(), 4 },
                    MaterialLibAPI.getStack(Materials.Gallium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Gallium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Gallium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.YttriumBariumCuprate, TEBlockShapes.cableGt01, 7))
                .itemOutputs(ItemList.Sensor_LuV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(AssemblyLine);

            // ZPM Sensor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/zpm_sensor")
                .metadata(RESEARCH_ITEM, ItemList.Sensor_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.frameGt, 1),
                    ItemList.Electric_Motor_ZPM.get(1),
                    MaterialLibAPI.getStack(Materials.Osmiridium, Shapes.plate, 8),
                    ItemList.QuantumStar.get(2),
                    new Object[] { Circuits.ZPM.getIngredient(), 4 },
                    MaterialLibAPI.getStack(Materials.Trinium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Trinium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Trinium, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.cableGt04, 7))
                .itemOutputs(ItemList.Sensor_ZPM.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // UV Sensor
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/uv_sensor")
                .metadata(RESEARCH_ITEM, ItemList.Sensor_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.frameGt, 1),
                    ItemList.Electric_Motor_UV.get(1),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 8),
                    ItemList.Gravistar.get(4),
                    new Object[] { Circuits.UV.getIngredient(), 4 },
                    MaterialLibAPI.getStack(Materials.Naquadria, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Naquadria, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.Naquadria, Shapes.foil, 64),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt04, 7))
                .itemOutputs(ItemList.Sensor_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);
        }

        // Field Generators
        {
            // LuV Field Generator
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/luv_field_gen")
                .metadata(RESEARCH_ITEM, ItemList.Field_Generator_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_EV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.HSSS, TEBlockShapes.frameGt, 1),
                    MaterialLibAPI.getStack(Materials.HSSS, Shapes.plate, 6),
                    ItemList.QuantumStar.get(2),
                    ItemList.Emitter_LuV.get(4),
                    new Object[] { Circuits.ZPM.getIngredient(), 4 },
                    MaterialLibAPI.getStack(LuVMat, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(LuVMat, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(LuVMat, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(LuVMat, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.YttriumBariumCuprate, TEBlockShapes.cableGt01, 8))
                .itemOutputs(ItemList.Field_Generator_LuV.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 4 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_IV)
                .addTo(AssemblyLine);

            // ZPM Field Generator
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/zpm_field_gen")
                .metadata(RESEARCH_ITEM, ItemList.Field_Generator_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.frameGt, 1),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plate, 6),
                    ItemList.QuantumStar.get(2),
                    ItemList.Emitter_ZPM.get(4),
                    new Object[] { Circuits.UV.getIngredient(), 4 },
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.VanadiumGallium, TEBlockShapes.cableGt04, 8))
                .itemOutputs(ItemList.Field_Generator_ZPM.get(1))
                .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // UV Field Generator
            GTValues.RA.stdBuilder()
                .modifiedByVariant(AlteredPricing)
                .recipeID("assemblyLine/uv_field_gen")
                .metadata(RESEARCH_ITEM, ItemList.Field_Generator_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Neutronium, TEBlockShapes.frameGt, 1),
                    MaterialLibAPI.getStack(Materials.Neutronium, Shapes.plate, 6),
                    ItemList.Gravistar.get(2),
                    ItemList.Emitter_UV.get(4),
                    new Object[] { Circuits.UHV.getIngredient(), 4 },
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.wireFine, 64),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt04, 8))
                .itemOutputs(ItemList.Field_Generator_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 9 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 16 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);
        }

        // Energy Hatches
        {
            // LuV Energy Hatch
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Energy_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    ItemList.Hull_LuV.get(1),
                    MaterialLibAPI.getStack(Materials.SuperconductorLuV, TEBlockShapes.wireGt01, 2),
                    ItemList.Circuit_Chip_UHPIC.get(2),
                    new Object[] { Circuits.LuV.getIngredient(), 2 },
                    ItemList.LuV_Coil.get(2),
                    new ItemStack[] { ItemList.Reactor_Coolant_He_3.get(1), ItemList.Reactor_Coolant_NaK_3.get(1),
                        ItemList.Reactor_Coolant_Sp_1.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_3.get(1), ItemList.Reactor_Coolant_NaK_3.get(1),
                        ItemList.Reactor_Coolant_Sp_1.get(1) },
                    ItemList.Electric_Pump_LuV.get(1))
                .itemOutputs(ItemList.Hatch_Energy_LuV.get(1))
                .fluidInputs(
                    GTModHandler.getIC2Coolant(2_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 5 * INGOTS))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // ZPM Energy Hatch
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Energy_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Hull_ZPM.get(1),
                    MaterialLibAPI.getStack(Materials.SuperconductorZPM, TEBlockShapes.wireGt02, 2),
                    ItemList.Circuit_Chip_NPIC.get(2),
                    new Object[] { Circuits.ZPM.getIngredient(), 2 },
                    ItemList.ZPM_Coil.get(2),
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    ItemList.Electric_Pump_ZPM.get(1))
                .itemOutputs(ItemList.Hatch_Energy_ZPM.get(1))
                .fluidInputs(
                    GTModHandler.getIC2Coolant(4_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 10 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);

            // UV Energy Hatch
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Energy_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_ZPM))
                .itemInputs(
                    ItemList.Hull_UV.get(1),
                    MaterialLibAPI.getStack(Materials.SuperconductorUV, TEBlockShapes.wireGt02, 2),
                    ItemList.Circuit_Chip_PPIC.get(2),
                    new Object[] { Circuits.UV.getIngredient(), 2 },
                    ItemList.UV_Coil.get(2),
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    ItemList.Electric_Pump_UV.get(1))
                .itemOutputs(ItemList.Hatch_Energy_UV.get(1))
                .fluidInputs(
                    GTModHandler.getIC2Coolant(8_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_UV)
                .addTo(AssemblyLine);
        }

        // Dynamo Hatches
        {
            // LuV Dynamo Hatch
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Dynamo_IV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    ItemList.Hull_LuV.get(1),
                    MaterialLibAPI.getStack(Materials.SuperconductorLuVBase, Shapes.spring, 2),
                    ItemList.Circuit_Chip_UHPIC.get(2),
                    new Object[] { Circuits.LuV.getIngredient(), 2 },
                    ItemList.LuV_Coil.get(2),
                    new ItemStack[] { ItemList.Reactor_Coolant_He_3.get(1), ItemList.Reactor_Coolant_NaK_3.get(1),
                        ItemList.Reactor_Coolant_Sp_1.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_3.get(1), ItemList.Reactor_Coolant_NaK_3.get(1),
                        ItemList.Reactor_Coolant_Sp_1.get(1) },
                    ItemList.Electric_Pump_LuV.get(1))
                .itemOutputs(ItemList.Hatch_Dynamo_LuV.get(1))
                .fluidInputs(
                    GTModHandler.getIC2Coolant(2_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 5 * INGOTS))
                .duration(20 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // ZPM Dynamo Hatch
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Dynamo_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Hull_ZPM.get(1),
                    MaterialLibAPI.getStack(Materials.SuperconductorZPMBase, Shapes.spring, 4),
                    ItemList.Circuit_Chip_NPIC.get(2),
                    new Object[] { Circuits.ZPM.getIngredient(), 2 },
                    ItemList.ZPM_Coil.get(2),
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    ItemList.Electric_Pump_ZPM.get(1))
                .itemOutputs(ItemList.Hatch_Dynamo_ZPM.get(1))
                .fluidInputs(
                    GTModHandler.getIC2Coolant(4_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 10 * INGOTS))
                .duration(30 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);

            // UV Dynamo Hatch
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Dynamo_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_ZPM))
                .itemInputs(
                    ItemList.Hull_UV.get(1),
                    MaterialLibAPI.getStack(Materials.SuperconductorUVBase, Shapes.spring, 4),
                    ItemList.Circuit_Chip_PPIC.get(2),
                    new Object[] { Circuits.UV.getIngredient(), 2 },
                    ItemList.UV_Coil.get(2),
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    new ItemStack[] { ItemList.Reactor_Coolant_He_6.get(1), ItemList.Reactor_Coolant_NaK_6.get(1),
                        ItemList.Reactor_Coolant_Sp_2.get(1) },
                    ItemList.Electric_Pump_UV.get(1))
                .itemOutputs(ItemList.Hatch_Dynamo_UV.get(1))
                .fluidInputs(
                    GTModHandler.getIC2Coolant(8_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS))
                .duration(40 * SECONDS)
                .eut(TierEU.RECIPE_UV)
                .addTo(AssemblyLine);
        }

        // Compressed Buses
        {
            // Inputs
            // LuV Tier
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Input_Bus_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Hatch_Input_Bus_LuV.get(1),
                    ItemList.Electric_Piston_LuV.get(2),
                    ItemList.Quantum_Chest_LV.get(4),
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.RhodiumPlatedPalladium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_IV.get(2))
                .itemOutputs(ItemList.CompressedInputBusLuV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 128 * INGOTS))
                .eut((int) TierEU.RECIPE_LuV)
                .duration(25 * SECONDS)
                .addTo(AssemblyLine);

            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Input_Bus_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Hatch_Input_Bus_LuV.get(1),
                    ItemList.Electric_Piston_LuV.get(2),
                    ItemList.Quantum_Chest_LV.get(4),
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.RhodiumPlatedPalladium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_IV.get(2))
                .itemOutputs(ItemList.CompressedInputBusLuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 16 * INGOTS))
                .eut((int) TierEU.RECIPE_LuV)
                .duration(25 * SECONDS)
                .addTo(AssemblyLine);

            // ZPM Tier
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Input_Bus_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_ZPM))
                .itemInputs(
                    ItemList.Hatch_Input_Bus_ZPM.get(1),
                    ItemList.Electric_Piston_ZPM.get(2),
                    ItemList.Quantum_Chest_MV.get(4),
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_LuV.get(4))
                .itemOutputs(ItemList.CompressedInputBusZPM.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 32 * INGOTS))
                .eut((int) TierEU.RECIPE_ZPM)
                .duration(25 * SECONDS)
                .addTo(AssemblyLine);

            // UV Tier
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Input_Bus_UV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_UV))
                .itemInputs(
                    ItemList.Hatch_Input_Bus_UV.get(1),
                    ItemList.Electric_Piston_UV.get(2),
                    ItemList.Quantum_Chest_MV.get(4),
                    new Object[] { Circuits.UHV.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_ZPM.get(4))
                .itemOutputs(ItemList.CompressedInputBusUV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 64 * INGOTS))
                .eut((int) TierEU.RECIPE_UV)
                .duration(25 * SECONDS)
                .addTo(AssemblyLine);

            // Outputs
            // LuV Tier
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Output_Bus_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Hatch_Output_Bus_LuV.get(1),
                    ItemList.Electric_Piston_LuV.get(2),
                    ItemList.Quantum_Chest_LV.get(4),
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.RhodiumPlatedPalladium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_IV.get(2))
                .itemOutputs(ItemList.CompressedOutputBusLuV.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Polytetrafluoroethylene, FluidShapes.fluidMolten, 128 * INGOTS))
                .eut((int) TierEU.RECIPE_LuV)
                .duration(25 * SECONDS)
                .addTo(AssemblyLine);

            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Output_Bus_LuV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Hatch_Output_Bus_LuV.get(1),
                    ItemList.Electric_Piston_LuV.get(2),
                    ItemList.Quantum_Chest_LV.get(4),
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.RhodiumPlatedPalladium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_IV.get(2))
                .itemOutputs(ItemList.CompressedOutputBusLuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 16 * INGOTS))
                .eut((int) TierEU.RECIPE_LuV)
                .duration(25 * SECONDS)
                .addTo(AssemblyLine);

            // ZPM Tier
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Output_Bus_ZPM.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_ZPM))
                .itemInputs(
                    ItemList.Hatch_Output_Bus_ZPM.get(1),
                    ItemList.Electric_Piston_ZPM.get(2),
                    ItemList.Quantum_Chest_MV.get(4),
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.Iridium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_LuV.get(4))
                .itemOutputs(ItemList.CompressedOutputBusZPM.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 32 * INGOTS))
                .eut((int) TierEU.RECIPE_ZPM)
                .duration(25 * SECONDS)
                .addTo(AssemblyLine);

            // UV Tier
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Hatch_Output_Bus_UV.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_UV))
                .itemInputs(
                    ItemList.Hatch_Output_Bus_UV.get(1),
                    ItemList.Electric_Piston_UV.get(2),
                    ItemList.Quantum_Chest_MV.get(4),
                    new Object[] { Circuits.UHV.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.Osmium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_ZPM.get(4))
                .itemOutputs(ItemList.CompressedOutputBusUV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Polybenzimidazole, FluidShapes.fluidMolten, 64 * INGOTS))
                .eut((int) TierEU.RECIPE_UV)
                .duration(25 * SECONDS)
                .addTo(AssemblyLine);
        }

        // Fusion Controller
        {
            // mkI
            GTValues.RA.stdBuilder()
                .metadata(
                    RESEARCH_ITEM,
                    MaterialLibAPI.getStack(Materials.SuperconductorLuV, TEBlockShapes.wireGt01, 1))
                .metadata(SCANNING, new Scanning(2 * MINUTES, TierEU.RECIPE_IV))
                .itemInputs(
                    ItemList.Casing_Fusion_Coil.get(1),
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plateDense, 4),
                    MaterialLibAPI.getStack(Materials.Netherite, Shapes.plateDense, 1),
                    ItemList.Field_Generator_LuV.get(2),
                    ItemList.Circuit_Wafer_UHPIC.get(32),
                    MaterialLibAPI.getStack(Materials.SuperconductorLuV, TEBlockShapes.wireGt01, 32))
                .itemOutputs(ItemList.FusionComputer_LuV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.VanadiumGallium, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(50 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // mkII
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, MaterialLibAPI.getStack(Materials.Europium, BlockShapes.block, 1))
                .metadata(SCANNING, new Scanning(2 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Casing_Fusion_Coil.get(1),
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_ZPM.get(2),
                    ItemList.Circuit_Wafer_PPIC.get(48),
                    MaterialLibAPI.getStack(Materials.SuperconductorZPM, TEBlockShapes.wireGt02, 32))
                .itemOutputs(ItemList.FusionComputer_ZPMV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.NiobiumTitanium, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(50 * SECONDS)
                .eut(TierEU.RECIPE_LuV)
                .addTo(AssemblyLine);

            // mkIII
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, MaterialLibAPI.getStack(Materials.Americium, BlockShapes.block, 1))
                .metadata(SCANNING, new Scanning(2 * MINUTES, TierEU.RECIPE_ZPM))
                .itemInputs(
                    ItemList.Casing_Fusion_Coil.get(1),
                    new Object[] { Circuits.UHV.getIngredient(), 1 },
                    new Object[] { Circuits.UHV.getIngredient(), 1 },
                    new Object[] { Circuits.UHV.getIngredient(), 1 },
                    new Object[] { Circuits.UHV.getIngredient(), 1 },
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.plateSuperdense, 1),
                    ItemList.Field_Generator_UV.get(2),
                    ItemList.Circuit_Wafer_QPIC.get(64),
                    MaterialLibAPI.getStack(Materials.SuperconductorUV, TEBlockShapes.wireGt04, 32))
                .itemOutputs(ItemList.FusionComputer_UV.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.ElectrumFlux, FluidShapes.fluidMolten, 8 * INGOTS))
                .duration(50 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);
        }

        // Energy Storages
        {
            // Energy Module
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Energy_LapotronicOrb2.get(1))
                .metadata(SCANNING, new Scanning(40 * SECONDS, TierEU.RECIPE_LuV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Europium, Shapes.plate, 16),
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    new Object[] { Circuits.ZPM.getIngredient(), 1 },
                    ItemList.Energy_LapotronicOrb2.get(8),
                    ItemList.Field_Generator_LuV.get(2),
                    ItemList.Circuit_Wafer_SoC2.get(64),
                    ItemList.Circuit_Wafer_SoC2.get(64),
                    ItemList.Circuit_Parts_DiodeASMD.get(8),
                    MaterialLibAPI.getStack(Materials.Naquadah, TEBlockShapes.cableGt01, 32))
                .itemOutputs(ItemList.Energy_Module.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS),
                    GTModHandler.getIC2Coolant(16_000))
                .duration(1 * MINUTES + 40 * SECONDS)
                .eut(TierEU.RECIPE_ZPM)
                .addTo(AssemblyLine);

            // Energy Cluster
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Energy_Module.get(1))
                .metadata(SCANNING, new Scanning(40 * SECONDS, TierEU.RECIPE_ZPM))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Americium, Shapes.plate, 32),
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    new Object[] { Circuits.UV.getIngredient(), 1 },
                    ItemList.Energy_Module.get(8),
                    ItemList.Field_Generator_ZPM.get(2),
                    ItemList.Circuit_Wafer_HPIC.get(64),
                    ItemList.Circuit_Wafer_HPIC.get(64),
                    ItemList.Circuit_Parts_DiodeASMD.get(16),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.cableGt01, 32))
                .itemOutputs(ItemList.Energy_Cluster.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS),
                    GTModHandler.getIC2Coolant(16_000))
                .duration(1 * MINUTES + 40 * SECONDS)
                .eut(200000)
                .addTo(AssemblyLine);
        }

        // Integrated Ore Factory
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, ItemList.Machine_IV_OreWasher.get(1))
            .metadata(SCANNING, new Scanning(2 * MINUTES + 30 * SECONDS, TierEU.RECIPE_ZPM))
            .itemInputs(
                ItemList.Hull_UHV.get(1),
                ItemList.Electric_Motor_UHV.get(32),
                ItemList.Electric_Piston_UHV.get(8),
                ItemList.Electric_Pump_UHV.get(16),
                ItemList.Conveyor_Module_UHV.get(8),
                ItemList.Robot_Arm_UHV.get(8),
                new Object[] { Circuits.UEV.getIngredient(), 4 },
                new ItemStack[] { MaterialLibAPI.getStack(Materials.Duranium, TEBlockShapes.wireGt04, 32),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, TEBlockShapes.wireGt04, 32) },
                MaterialLibAPI.getStack(Materials.Polybenzimidazole, TEBlockShapes.pipeMedium, 64),
                new ItemStack[] { ItemList.Component_Grinder_Tungsten.get(64),
                    ItemList.Component_Grinder_Diamond.get(64) },
                MaterialLibAPI.getStack(Materials.StainlessSteel, Shapes.plateDouble, 32),
                MaterialLibAPI.getStack(Materials.Chrome, Shapes.rotor, 16))
            .itemOutputs(ItemList.IntegratedOreFactory.get(1))
            .fluidInputs(
                MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 20 * INGOTS),
                MaterialLibAPI.getFluidStack(Materials.Naquadria, FluidShapes.fluidMolten, 10 * INGOTS))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(AssemblyLine);

        // Drone Stuff
        {
            // Drone T2
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.TierdDrone0.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES + 30 * SECONDS, TierEU.RECIPE_LuV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.plateDense, 16),
                    new Object[] { Circuits.ZPM.getIngredient(), 4 },
                    NewHorizonsCoreMod.isModLoaded()
                        ? GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyRocketEngineTier3", 4)
                        : ItemList.Casing_Firebox_TungstenSteel.get(16),
                    ItemList.Large_Fluid_Cell_Osmium.get(1),
                    MaterialLibAPI.getStack(Materials.MysteriousCrystal, TEBlockShapes.pipeQuadruple, 1),
                    ItemList.Emitter_ZPM.get(4),
                    ItemList.Energy_Module.get(1),
                    ItemList.Cover_WirelessNeedsMaintainance.get(1))
                .itemOutputs(ItemList.TierdDrone1.get(4))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 4 * INGOTS),
                    FluidRegistry.getFluidStack("fluid.rocketfuelmixc", 4_000))
                .duration(60 * SECONDS)
                .eut(TierEU.RECIPE_UV)
                .addTo(AssemblyLine);

            // Drone T3
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.TierdDrone1.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES + 30 * SECONDS, TierEU.RECIPE_UHV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Infinity, Shapes.plateDense, 16),
                    new Object[] { Circuits.UHV.getIngredient(), 4 },
                    ItemList.Field_Generator_UV.get(16),
                    ItemList.Gravistar.get(8),
                    ItemList.Emitter_UV.get(4),
                    CustomItemList.hatch_CreativeMaintenance.get(16),
                    ItemList.Energy_Cluster.get(8),
                    ItemList.Cover_WirelessNeedsMaintainance.get(1))
                .itemOutputs(ItemList.TierdDrone2.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 15 * STACKS + 40 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.EthylCyanoacrylateSuperGlue, FluidShapes.fluidGt, 2_000))
                .duration(60 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(AssemblyLine);

            // Drone remote interface
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.TierdDrone2.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES + 30 * SECONDS, TierEU.RECIPE_UHV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Infinity, Shapes.plateSuperdense, 16),
                    ItemList.Cover_Screen.get(4),
                    new Object[] { Circuits.UHV.getIngredient(), 4 },
                    ItemList.Field_Generator_UHV.get(4),
                    ItemList.Sensor_UHV.get(8),
                    ItemList.Emitter_UHV.get(8),
                    ItemList.TierdDrone2.get(1),
                    ItemList.Tool_DataOrb.get(4))
                .itemOutputs(ItemList.DroneRemoteInterface.get(1))
                .fluidInputs(
                    MaterialLibAPI
                        .getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 15 * STACKS + 40 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.EthylCyanoacrylateSuperGlue, FluidShapes.fluidGt, 64_000))
                .duration(60 * SECONDS)
                .eut(TierEU.RECIPE_UHV)
                .addTo(AssemblyLine);

            // Drone T4
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.DroneRemoteInterface.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES + 30 * SECONDS, TierEU.RECIPE_UEV))
                .itemInputs(
                    MaterialLibAPI.getStack(Materials.Hypogen, Shapes.ingot, 1),
                    getModItem(EternalSingularity.ID, "eternal_singularity", 1L),
                    new Object[] { Circuits.UEV.getIngredient(), 4 },
                    ItemList.Field_Generator_UHV.get(16),
                    ItemList.NuclearStar.get(8),
                    ItemList.Emitter_UHV.get(4),
                    ItemList.ZPM3.get(1),
                    ItemList.SpaceElevatorMotorT3.get(64))
                .itemOutputs(ItemList.TierdDrone3.get(1))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.ExcitedDTCC, FluidShapes.fluidGt, 8_000),
                    MaterialLibAPI.getFluidStack(Materials.MutatedLivingSolder, FluidShapes.fluidGt, 8_000))
                .duration(60 * SECONDS)
                .eut(TierEU.RECIPE_UEV)
                .addTo(AssemblyLine);
        }

        // Mega Multi Controllers
        {
            // Endothermic Fridge
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Machine_Multi_VacuumFreezer.get(1))
                .metadata(SCANNING, new Scanning(2 * MINUTES + 20 * SECONDS, TierEU.RECIPE_ZPM))
                .itemInputs(
                    ItemList.Machine_Multi_VacuumFreezer.get(64),
                    ItemList.CryogenicFreezer.get(8),
                    new Object[] { Circuits.UV.getIngredient(), 8 },
                    ItemList.Coolant_Duct_Casing.get(4),
                    MaterialLibAPI.getStack(Materials.CallistoIce, Shapes.stick, 32),
                    ItemList.Electric_Pump_ZPM.get(8),
                    ItemList.FluidRegulator_ZPM.get(8),
                    MaterialLibAPI.getStack(Materials.SuperconductorZPM, TEBlockShapes.wireGt02, 16),
                    ItemList.Naquarite_Universal_Insulator_Foil.get(16),
                    MaterialLibAPI.getStack(Materials.Ledox, Shapes.plateSuperdense, 8),
                    MaterialLibAPI.getStack(Materials.Aluminium, Shapes.plateSuperdense, 8))
                .fluidInputs(
                    new FluidStack(TFFluids.fluidCryotheum, 256_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 10 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 16_000))
                .itemOutputs(ItemList.EndothermicFridge.get(1))
                .eut(TierEU.RECIPE_ZPM / 2)
                .duration(1 * MINUTES)
                .addTo(AssemblyLine);

            // Exothermic Hearth
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Machine_Multi_BlastFurnace.get(1))
                .metadata(SCANNING, new Scanning(2 * MINUTES + 20 * SECONDS, TierEU.RECIPE_ZPM))
                .itemInputs(
                    ItemList.Machine_Multi_BlastFurnace.get(64),
                    GregtechItemList.Machine_Adv_BlastFurnace.get(8),
                    new Object[] { Circuits.UV.getIngredient(), 8 },
                    ItemList.Heating_Duct_Casing.get(4),
                    MaterialLibAPI.getStack(Materials.Firestone, Shapes.stick, 32),
                    ItemList.Electric_Pump_ZPM.get(8),
                    ItemList.FluidRegulator_ZPM.get(8),
                    MaterialLibAPI.getStack(Materials.SuperconductorZPM, TEBlockShapes.wireGt02, 16),
                    ItemList.Naquarite_Universal_Insulator_Foil.get(16),
                    MaterialLibAPI.getStack(Materials.Invar, Shapes.plateSuperdense, 8),
                    MaterialLibAPI.getStack(Materials.Cupronickel, Shapes.plateSuperdense, 8))
                .fluidInputs(
                    new FluidStack(GTPPFluids.Pyrotheum, 256_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 10 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 16_000))
                .itemOutputs(ItemList.ExothermicHearth.get(1))
                .eut(TierEU.RECIPE_ZPM / 2)
                .duration(1 * MINUTES)
                .addTo(AssemblyLine);

            // Mega Distillation Tower
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, GregtechItemList.Machine_Adv_DistillationTower.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Distillation_Tower.get(64),
                    GregtechItemList.Machine_Adv_DistillationTower.get(4),
                    new Object[] { Circuits.LuV.getIngredient(), 4 },
                    ItemList.CasingNaquadahReinforcedDistillation.get(8),
                    ItemList.Electric_Pump_LuV.get(4),
                    ItemList.FluidRegulator_LuV.get(4),
                    ItemList.Machine_IV_Distillery.get(2),
                    MaterialLibAPI.getStack(Materials.SuperconductorLuV, TEBlockShapes.wireGt02, 16))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 16_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 10 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Naquadah, FluidShapes.fluidMolten, 4 * INGOTS))
                .itemOutputs(ItemList.MegaDistillationTower.get(1))
                .eut(TierEU.RECIPE_LuV / 2)
                .duration(1 * MINUTES)
                .addTo(AssemblyLine);

            // Mega Chemical Reactor
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.Machine_Multi_LargeChemicalReactor.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.Machine_Multi_LargeChemicalReactor.get(64),
                    GregtechItemList.ChemicalPlant_Controller.get(4),
                    new Object[] { Circuits.LuV.getIngredient(), 4 },
                    ItemList.Casing_Chemically_Inert.get(8),
                    ItemList.Electric_Pump_LuV.get(4),
                    ItemList.FluidRegulator_LuV.get(4),
                    ItemList.Machine_IV_ChemicalReactor.get(2),
                    MaterialLibAPI.getStack(Materials.SuperconductorLuV, TEBlockShapes.wireGt02, 16))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 16_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 10 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Naquadah, FluidShapes.fluidMolten, 4 * INGOTS))
                .itemOutputs(ItemList.MegaChemicalReactor.get(1))
                .eut(TierEU.RECIPE_LuV / 2)
                .duration(1 * MINUTES)
                .addTo(AssemblyLine);

            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.PlasmaTurbineXL.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_ZPM))
                .itemInputs(
                    ItemList.CasingQuadcellDriving.get(1),
                    ItemList.Field_Generator_ZPM.get(1),
                    ItemList.FluidRegulator_ZPM.get(4),
                    MaterialLibAPI.getStack(Materials.Netherite, Shapes.plateSuperdense, 1),
                    MaterialLibAPI.getStack(Materials.Pikyonium64B, Shapes.gearGt, 4),
                    MaterialLibAPI.getStack(Materials.NaquadahAlloy, Shapes.rotor, 4),
                    MaterialLibAPI.getStack(Materials.ElectrumFlux, TEBlockShapes.wireGt08, 8))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 16 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Americium, FluidShapes.fluidMolten, 10 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Tritanium, FluidShapes.fluidMolten, 10 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Runite, FluidShapes.fluidPlasma, 10000))
                .itemOutputs(ItemList.QuadcellPlasmaCollider.get(1))
                .duration(1 * MINUTES)
                .eut(TierEU.RECIPE_ZPM / 2)
                .addTo(AssemblyLine);

            // Mega Oil Cracker
            GTValues.RA.stdBuilder()
                .metadata(RESEARCH_ITEM, ItemList.OilCracker.get(1))
                .metadata(SCANNING, new Scanning(1 * MINUTES, TierEU.RECIPE_LuV))
                .itemInputs(
                    ItemList.OilCracker.get(64),
                    ItemList.Machine_Multi_LargeChemicalReactor.get(4),
                    new Object[] { Circuits.LuV.getIngredient(), 4 },
                    ItemList.CasingNaquadahReinforcedDistillation.get(8),
                    ItemList.Steam_Valve_IV.get(8),
                    ItemList.Steam_Regulator_IV.get(8),
                    ItemList.Casing_Coil_Naquadah.get(8),
                    MaterialLibAPI.getStack(Materials.SuperconductorLuV, TEBlockShapes.wireGt02, 16))
                .fluidInputs(
                    MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidGt, 16_000),
                    MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 10 * INGOTS),
                    MaterialLibAPI.getFluidStack(Materials.Naquadah, FluidShapes.fluidMolten, 4 * INGOTS))
                .itemOutputs(ItemList.MegaOilCracker.get(1))
                .eut(TierEU.RECIPE_LuV / 2)
                .duration(1 * MINUTES)
                .addTo(AssemblyLine);
        }

        GTValues.RA.stdBuilder()
            .metadata(
                RESEARCH_ITEM,
                MaterialLibAPI.getStack(Materials.RhodiumPlatedPalladium, Shapes.plateSuperdense, 1))
            .metadata(SCANNING, new Scanning(1 * MINUTES + 40 * SECONDS, TierEU.RECIPE_LuV))
            .itemInputs(
                ItemList.Casing_Secure_Rhodium_Palladium.get(1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyPlateTier1", 1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyPlateTier2", 1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyPlateTier3", 1),
                GTModHandler.getModItem(NewHorizonsCoreMod.ID, "HeavyDutyPlateTier4", 1),
                new Object[] { Circuits.UV.getIngredient(), 1 },
                new Object[] { Circuits.ZPM.getIngredient(), 4 },
                ItemList.Conveyor_Module_ZPM.get(4),
                ItemList.Electric_Pump_ZPM.get(4))
            .itemOutputs(ItemList.LayeringMachine.get(1))
            .fluidInputs(MaterialLibAPI.getFluidStack(Materials.Indalloy140, FluidShapes.fluidMolten, 10 * INGOTS))
            .eut((int) TierEU.RECIPE_ZPM)
            .duration(15 * SECONDS)
            .addTo(AssemblyLine);
    }
}
