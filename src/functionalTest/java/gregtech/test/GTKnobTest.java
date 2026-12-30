package gregtech.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import bartworks.common.loaders.RadioHatchMaterialLoader;
import bartworks.common.tileentities.multis.MTEBioVat;
import bartworks.common.tileentities.multis.MTECircuitAssemblyLine;
import goodgenerator.blocks.tileEntity.MTELargeFusionComputer5;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.logic.CalculatorCache;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.EnergyHatch;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.logic.knob.StructureKnob;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEBasicGenerator;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.api.recipe.metadata.CentrifugeRecipeKey;
import gregtech.api.recipe.metadata.NanochipAssemblyMatrixTierKey;
import gregtech.api.recipe.metadata.SolarFactoryRecipeDataKey;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.recipe.Sievert;
import gregtech.api.util.recipe.SolarFactoryRecipeData;
import gregtech.common.tileentities.machines.multi.MTEElectricBlastFurnace;
import gregtech.common.tileentities.machines.multi.MTEFusionComputer3;
import gregtech.common.tileentities.machines.multi.MTELatex;
import gregtech.common.tileentities.machines.multi.MTENanoForge;
import gregtech.common.tileentities.machines.multi.MTEPlasmaForge;
import gregtech.common.tileentities.machines.multi.MTESolarFactory;
import gregtech.common.tileentities.machines.multi.MTESpinmatron;
import gregtech.common.tileentities.machines.multi.MTEThermalBoiler;
import gregtech.common.tileentities.machines.multi.MTEVacuumFreezer;
import gregtech.common.tileentities.machines.multi.compressor.MTEBlackHoleCompressor;
import gregtech.common.tileentities.machines.multi.compressor.MTEHIPCompressor;
import gregtech.common.tileentities.machines.multi.compressor.MTEIndustrialCompressor;
import gregtech.common.tileentities.machines.multi.compressor.MTENeutroniumCompressor;
import gregtech.common.tileentities.machines.multi.foundry.FoundryModule;
import gregtech.common.tileentities.machines.multi.foundry.MTEExoFoundry;
import gregtech.common.tileentities.machines.multi.nanochip.modules.MTEAssemblyMatrixModule;
import gregtech.common.tileentities.machines.multi.pcb.MTEPCBFactory;
import gregtech.common.tileentities.machines.multi.steam.MTESteamAlloySmelter;
import gregtech.common.tileentities.machines.multi.steam.MTESteamCompressor;
import gregtech.common.tileentities.machines.multi.steam.MTESteamFurnaceMulti;
import gregtech.common.tileentities.machines.multi.steam.MTESteamMacerator;
import gtPlusPlus.xmod.gregtech.common.tileentities.generators.MTERTGenerator;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.advanced.MTEAdvFusionMk5;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTEQuantumForceTransformer;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.chemplant.MTEChemicalPlant;
import gtnhintergalactic.recipe.IGRecipeMaps;
import gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleAssembler;
import tectech.thing.metaTileEntity.multi.godforge.MTEPlasmaModule;
import tectech.thing.metaTileEntity.multi.godforge.MTESmeltingModule;

/** The registered instance of a multiblock isn't placed, so each test has the same machine data as PlanNH. */
class GTKnobTest {

    private static final Knob<Integer> HEIGHT = Knob.ofInt("test:height", 1, 12);

    static Stream<Arguments> listMultiblocks() {
        return Arrays.stream(GregTechAPI.METATILEENTITIES)
            .filter(machine -> machine instanceof MTEMultiBlockBase)
            .map(machine -> Arguments.of(machine.getMetaName(), machine));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("listMultiblocks")
    void eachKnobHasUniqueIdAndValues(String name, MTEMultiBlockBase machine) {
        final Set<String> ids = new HashSet<>();
        for (Knob<?> knob : machine.getKnobs()) {
            assertTrue(ids.add(knob.id), knob.id);
            assertFalse(
                knob.values()
                    .isEmpty(),
                knob.id);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("listMultiblocks")
    void plannerCreatesCalculatorFromFirstAndLastKnobValues(String name, MTEMultiBlockBase machine) {
        final KnobValues first = withFirstValuesExcept(machine, Map.of());
        final KnobValues last = withLastValues(machine);
        final MachineSpec<?> spec = MachineSpec.of(machine.getClass());
        if (spec.isGenerator()) {
            assertNotNull(spec.createFuelCalculator(machine, first));
            assertNotNull(spec.createFuelCalculator(machine, last));
        } else {
            assertNotNull(machine.createCalculator(first));
            assertNotNull(machine.createCalculator(last));
        }
    }

    /**
     * {@code describeSpec()} builds the tooltip from the spec, so a stat that a {@code createCalculator} override
     * changes isn't in the tooltip.
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("listMultiblocks")
    void calculatorOverrideKeepsTheStatsOfTheSpec(String name, MTEMultiBlockBase machine) {
        final MachineSpec<?> spec = MachineSpec.of(machine.getClass());
        if (spec.isGenerator()) return;

        for (KnobValues knobs : List.of(withFirstValuesExcept(machine, Map.of()), withLastValues(machine))) {
            final CalculatorStats specStats = new CalculatorStats(spec.createCalculator(machine, knobs));
            assertEquals(specStats, new CalculatorStats(machine.createCalculator(knobs)));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("listMultiblocks")
    void structureKnobsHaveIncreasingChannelValuesFromOne(String name, MTEMultiBlockBase machine) {
        for (Knob<?> knob : machine.getKnobs()) {
            if (knob instanceof StructureKnob<?>structureKnob) assertChannelValuesIncrease(structureKnob);
        }
    }

    private static <T> void assertChannelValuesIncrease(StructureKnob<T> knob) {
        int previous = 0;
        for (T value : knob.values()) {
            final int channelValue = knob.channelValue(value);
            assertTrue(channelValue > previous, knob.id);
            previous = channelValue;
        }
    }

    static Stream<Arguments> listGeneratorsWithFuelRecipes() {
        // getFuelValue() of the RTG changes the tier of the registered instance
        return Arrays.stream(GregTechAPI.METATILEENTITIES)
            .filter(machine -> machine instanceof MTEBasicGenerator && !(machine instanceof MTERTGenerator))
            .filter(machine -> ((MTEBasicGenerator) machine).getRecipeMap() != null)
            .map(machine -> Arguments.of(machine.getMetaName(), machine));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("listGeneratorsWithFuelRecipes")
    void generatorCalculatorHasTheFuelValueOfThePlacedGenerator(String name, MTEBasicGenerator generator) {
        final FuelCalculator calculator = generator.createFuelCalculator(new KnobValues());
        final long ratedEUt = GTValues.V[generator.mTier];

        for (GTRecipe fuel : generator.getRecipeMap()
            .getAllRecipes()) {
            final ItemStack item = fuel.getRepresentativeInput(0);
            final FluidStack fluid = item == null ? fuel.getRepresentativeFluidInput(0)
                : GTUtility.getFluidForFilledItem(item, true);
            final long fuelValue = fluid == null ? generator.getFuelValue(item, true)
                : generator.getFuelValue(fluid, true);
            if (fuel.mHidden || fuelValue <= 0) continue;

            final FuelCalculator fuelCalculator = calculator.forFuel(fuel);
            assertEquals(Math.min(ratedEUt, fuelValue), fuelCalculator.computeEUt(1));
            assertEquals(ratedEUt, fuelCalculator.computeEUt(fuelCalculator.getMaxFuelUse()));
        }
    }

    @Test
    void plasmaForgeHalvesTheCatalystAtTheMaximumRunningTime() {
        final MTEMultiBlockBase forge = findMachine(MTEPlasmaForge.class);
        final Knob<?> runningTime = findKnob(forge, "gregtech:plasma_forge_running_time");
        final int lastIndex = runningTime.values()
            .size() - 1;
        // index 0 of the convergence knob is `false`
        final KnobValues started = withFirstValuesExcept(forge, Map.of());
        final KnobValues discounted = withFirstValuesExcept(forge, Map.of(runningTime.id, lastIndex));

        for (GTRecipe recipe : RecipeMaps.plasmaForgeRecipes.getAllRecipes()) {
            final FluidStack[] original = recipe.mFluidInputs;
            final FluidStack[] full = forge.adjustRecipe(started, recipe).mFluidInputs;
            final FluidStack[] halved = forge.adjustRecipe(discounted, recipe).mFluidInputs;
            for (int i = 0; i < original.length; i++) {
                final long amount = GTUtility.getFluidAmount(original[i]);
                final long halvedAmount = GTUtility.getFluidAmount(halved[i]);
                assertEquals(amount, GTUtility.getFluidAmount(full[i]));
                assertTrue(halvedAmount == amount || halvedAmount == Math.round(amount * 0.5));
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("listMultiblocks")
    void adjustRecipeLeavesTheRecipeOfTheMapUnchanged(String name, MTEMultiBlockBase machine) {
        if (machine.getRecipeMap() == null) return;

        final KnobValues knobs = withFirstValuesExcept(machine, Map.of());
        for (GTRecipe recipe : machine.getRecipeMap()
            .getAllRecipes()) {
            final GTRecipe before = recipe.copy();
            machine.adjustRecipe(knobs, recipe);
            assertEquals(describeRecipe(before), describeRecipe(recipe));
        }
    }

    private static List<Object> describeRecipe(GTRecipe recipe) {
        return Arrays.asList(
            Arrays.toString(recipe.mInputs),
            Arrays.toString(recipe.mOutputs),
            Arrays.toString(recipe.mOutputChances),
            describeFluids(recipe.mFluidInputs),
            describeFluids(recipe.mFluidOutputs),
            recipe.mDuration,
            recipe.mEUt);
    }

    private static List<String> describeFluids(FluidStack[] fluids) {
        return Arrays.stream(fluids)
            .map(fluid -> fluid == null ? "null" : fluid.getUnlocalizedName() + " " + fluid.amount)
            .toList();
    }

    @Test
    void copiedRecipeHasTheMetadataOfTheRecipe() {
        for (GTRecipe recipe : RecipeMaps.quantumForceTransformerRecipes.getAllRecipes()) {
            final ItemStack catalyst = recipe.getMetadata(GTRecipeConstants.QFT_CATALYST);
            assertSame(
                catalyst,
                recipe.copy()
                    .getMetadata(GTRecipeConstants.QFT_CATALYST));
        }
    }

    @Test
    void latexDiscountsRubberByPipeTierAndSingularity() {
        final MTEMultiBlockBase latex = findMachine(MTELatex.class);
        final KnobValues lowest = withFirstValuesExcept(latex, Map.of());
        final KnobValues highest = withFirstValuesExcept(
            latex,
            Map.of("gregtech:item_pipe_casing", 7, "gregtech:latex_rubber_singularity", 1));
        final FluidStack rubber = Materials.Rubber.getMolten(16_000);
        final GTRecipe recipe = new GTRecipe(
            new ItemStack[0],
            new ItemStack[0],
            null,
            null,
            null,
            null,
            null,
            new FluidStack[] { rubber },
            new FluidStack[0],
            20,
            30,
            0);

        assertEquals(15_000, latex.adjustRecipe(lowest, recipe).mFluidInputs[0].amount);
        assertEquals(4_000, latex.adjustRecipe(highest, recipe).mFluidInputs[0].amount);
    }

    @Test
    void quantumForceTransformerFocusesOneOutput() {
        final MTEMultiBlockBase transformer = findMachine(MTEQuantumForceTransformer.class);
        final String prefix = "gregtech:quantum_force_transformer_";
        final KnobValues unfocused = withFirstValuesExcept(transformer, Map.of(prefix + "focusing_tier", 3));
        final KnobValues focused = withFirstValuesExcept(
            transformer,
            Map.of(prefix + "focusing_tier", 3, prefix + "focused_output", 1, prefix + "neptunium_plasma", 1));

        for (GTRecipe recipe : RecipeMaps.quantumForceTransformerRecipes.getAllRecipes()) {
            final int baseChance = MTEQuantumForceTransformer.getBaseOutputChance(recipe);
            final int[] baseChances = listChances(transformer.adjustRecipe(unfocused, recipe));
            final int[] focusedChances = listChances(transformer.adjustRecipe(focused, recipe));
            assertTrue(
                Arrays.stream(baseChances)
                    .allMatch(chance -> chance == baseChance));
            assertTrue(focusedChances[0] > baseChance || baseChances.length == 1);
            assertTrue(
                Arrays.stream(focusedChances)
                    .skip(1)
                    .allMatch(chance -> chance < baseChance));
        }
    }

    @Test
    void quantumForceTransformerFluidModeKeepsTheOutputCount() {
        final MTEMultiBlockBase transformer = findMachine(MTEQuantumForceTransformer.class);
        final KnobValues fluidMode = withFirstValuesExcept(
            transformer,
            Map.of("gregtech:quantum_force_transformer_fluid_mode", 1));
        for (GTRecipe recipe : RecipeMaps.quantumForceTransformerRecipes.getAllRecipes()) {
            final GTRecipe adjusted = transformer.adjustRecipe(fluidMode, recipe);
            assertEquals(recipe.mOutputs.length + recipe.mFluidOutputs.length, listChances(adjusted).length);
            assertTrue(adjusted.mFluidOutputs.length >= recipe.mFluidOutputs.length);
        }
    }

    private static int[] listChances(GTRecipe recipe) {
        return IntStream.concat(Arrays.stream(recipe.mOutputChances), Arrays.stream(recipe.mFluidOutputChances))
            .toArray();
    }

    @Test
    void solarFactoryBonusGrowsWithTheWaferTierUpToTwice() {
        final MTEMultiBlockBase factory = findMachine(MTESolarFactory.class);
        for (GTRecipe recipe : RecipeMaps.solarFactoryRecipes.getAllRecipes()) {
            final SolarFactoryRecipeData data = recipe.getMetadata(SolarFactoryRecipeDataKey.INSTANCE);
            if (data == null || data.minimumWaferTier == 0) continue;

            int previousChance = 10_000;
            for (int tierIndex = data.minimumWaferTier - 1; tierIndex < 7; tierIndex++) {
                final KnobValues knobs = withFirstValuesExcept(
                    factory,
                    Map.of("gregtech:solar_factory_tier", 2, "gregtech:solar_factory_wafer_tier", tierIndex));
                final GTRecipe adjusted = factory.adjustRecipe(knobs, recipe);
                final int chance = adjusted.getOutputChance(0);
                assertTrue(chance >= previousChance && chance <= 20_000);
                assertEquals(recipe.mInputs.length + 1, adjusted.mInputs.length);
                previousChance = chance;
            }
        }
    }

    @Test
    void pcbFactoryScalesOutputChanceByTraceSize() {
        final MTEMultiBlockBase factory = findMachine(MTEPCBFactory.class);
        final Knob<?> traceSize = findKnob(factory, "gregtech:pcb_factory_trace_size");
        final List<GTRecipe> recipes = List.copyOf(RecipeMaps.pcbFactoryRecipes.getAllRecipes());
        for (int i = 0; i < traceSize.values()
            .size(); i++) {
            final int size = (Integer) traceSize.values()
                .get(i);
            final KnobValues knobs = withFirstValuesExcept(factory, Map.of(traceSize.id, i));
            for (GTRecipe recipe : recipes) {
                final double expected = recipe.getOutputChance(0) * 100D / size;
                assertEquals(
                    expected,
                    factory.adjustRecipe(knobs, recipe)
                        .getOutputChance(0),
                    1);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({ "false, 1", "false, 2", "true, 0", "true, 1", "true, 2" })
    void pcbFactoryUpgradesWithoutStructuresLeaveTheParallelBudgetUnchanged(boolean hasBioUpgrade, byte coolingTier)
        throws ReflectiveOperationException {
        final MTEPCBFactory factory = (MTEPCBFactory) findMachine(MTEPCBFactory.class).newMetaEntity(null);
        final Object compatMode = readField(MTEPCBFactory.class, "compatMode", factory);
        writeField(compatMode, "isSet", true);
        writeField(compatMode, "bioUpgrade", hasBioUpgrade);
        writeField(compatMode, "OCTier", coolingTier);

        final ProcessingLogic logic = (ProcessingLogic) readField(MTEMultiBlockBase.class, "processingLogic", factory);
        logic.setKnobs(factory, factory.readKnobs());
        final Method createCalculator = ProcessingLogic.class.getDeclaredMethod("createCalculator", GTRecipe.class);
        createCalculator.setAccessible(true);
        for (GTRecipe recipe : RecipeMaps.pcbFactoryRecipes.getAllRecipes()) {
            final OverclockCalculator calculator = (OverclockCalculator) createCalculator.invoke(logic, recipe);
            assertEquals(1, calculator.getEUtDiscount());
        }
    }

    private static Object readField(Class<?> owner, String name, Object instance) throws ReflectiveOperationException {
        final Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    private static void writeField(Object instance, String name, Object value) throws ReflectiveOperationException {
        final Field field = instance.getClass()
            .getDeclaredField(name);
        field.setAccessible(true);
        field.set(instance, value);
    }

    @Test
    void thermalBoilerWithoutLavaFilterOutputsOnlyObsidian() {
        final MTEMultiBlockBase boiler = findMachine(MTEThermalBoiler.class);
        final KnobValues withoutFilter = withFirstValuesExcept(boiler, Map.of());
        final KnobValues withFilter = withFirstValuesExcept(boiler, Map.of("gregtech:thermal_boiler_lava_filter", 1));
        for (GTRecipe recipe : boiler.getRecipeMap()
            .getAllRecipes()) {
            assertSame(recipe, boiler.adjustRecipe(withFilter, recipe));
            for (ItemStack output : boiler.adjustRecipe(withoutFilter, recipe).mOutputs) {
                final boolean isObsidian = output.getItem() == Item.getItemFromBlock(Blocks.obsidian);
                assertEquals(isObsidian, output.stackSize > 0);
            }
        }
    }

    @Test
    void bioVatMultipliesTheFluidInputAndOutputByTheSameFactor() {
        final MTEMultiBlockBase vat = findMachine(MTEBioVat.class);
        final KnobValues knobs = withFirstValuesExcept(vat, Map.of("bartworks:bio_vat_fluid_multiplier", 9));
        for (GTRecipe recipe : vat.getRecipeMap()
            .getAllRecipes()) {
            final GTRecipe adjusted = vat.adjustRecipe(knobs, recipe);
            assertEquals(recipe.mFluidInputs[0].amount * 10, adjusted.mFluidInputs[0].amount);
            assertEquals(recipe.mFluidOutputs[0].amount * 10, adjusted.mFluidOutputs[0].amount);
        }
    }

    static Stream<Arguments> listKnobsThatUnlockRecipes() {
        return Stream.of(
            Arguments.of(MTEBlackHoleCompressor.class, "gregtech:black_hole_status"),
            Arguments.of(MTEChemicalPlant.class, "gregtech:chemical_plant_casing_tier"),
            Arguments.of(MTEFusionComputer3.class, "gregtech:energy_hatch_count"),
            Arguments.of(MTEAdvFusionMk5.class, "gregtech:energy_hatch_count"),
            Arguments.of(MTELargeFusionComputer5.class, "gregtech:energy_hatch_count"),
            Arguments.of(MTENanoForge.class, "gregtech:nano_forge_tier"),
            Arguments.of(MTEPCBFactory.class, "gregtech:pcb_factory_bio_chamber"),
            Arguments.of(MTEPCBFactory.class, "gregtech:pcb_factory_tier"),
            Arguments.of(MTESmeltingModule.class, "tectech:godforge_processing_voltage"));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("listKnobsThatUnlockRecipes")
    void higherKnobValueAddsRecipesAndRemovesNone(Class<?> machineClass, String knobId) {
        final MTEMultiBlockBase machine = findMachine(machineClass);
        final Knob<?> knob = findKnob(machine, knobId);
        final KnobValues best = withLastValues(machine);

        Set<GTRecipe> previous = null;
        int firstCount = 0;
        for (int i = 0; i < knob.values()
            .size(); i++) {
            final Set<GTRecipe> valid = listValidRecipes(machine, best.withValueAt(knob, i));
            if (previous == null) firstCount = valid.size();
            else assertTrue(valid.containsAll(previous), "value " + i);
            previous = valid;
        }
        assertTrue(previous.size() > firstCount);
    }

    static Stream<Arguments> listTierKnobs() {
        return Stream.of(
            Arguments.of(MTEBioVat.class, "gregtech:glass", createTierMetadata(GTRecipeConstants.GLASS)),
            Arguments.of(
                MTESolarFactory.class,
                "gregtech:solar_factory_tier",
                (IntFunction<GTRecipe>) tier -> createRecipe(
                    SolarFactoryRecipeDataKey.INSTANCE,
                    new SolarFactoryRecipeData(1, 1, tier))),
            Arguments.of(
                MTESolarFactory.class,
                "gregtech:solar_factory_wafer_tier",
                (IntFunction<GTRecipe>) tier -> createRecipe(
                    SolarFactoryRecipeDataKey.INSTANCE,
                    new SolarFactoryRecipeData(tier, 1))),
            Arguments.of(
                MTEAssemblyMatrixModule.class,
                "gregtech:assembly_matrix_casing_tier",
                createTierMetadata(NanochipAssemblyMatrixTierKey.INSTANCE)));
    }

    private static IntFunction<GTRecipe> createTierMetadata(RecipeMetadataKey<Integer> key) {
        return tier -> createRecipe(key, tier);
    }

    private static <T> GTRecipe createRecipe(RecipeMetadataKey<T> key, T value) {
        return GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.stone))
            .itemOutputs(new ItemStack(Blocks.cobblestone))
            .metadata(key, value)
            .duration(20)
            .eut(1)
            .build()
            .orElseThrow();
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("listTierKnobs")
    void recipeNeedsAtLeastItsTier(Class<?> machineClass, String knobId, IntFunction<GTRecipe> createTierRecipe) {
        final MTEMultiBlockBase machine = findMachine(machineClass);
        final Knob<?> knob = findKnob(machine, knobId);
        final KnobValues best = withLastValues(machine);
        for (Object neededTier : knob.values()) {
            final GTRecipe recipe = createTierRecipe.apply((Integer) neededTier);
            for (int i = 0; i < knob.values()
                .size(); i++) {
                final int tier = (Integer) knob.values()
                    .get(i);
                assertEquals(tier >= (Integer) neededTier, isValid(machine, best.withValueAt(knob, i), recipe));
            }
        }
    }

    static Stream<Arguments> listCompressors() {
        return Stream.of(
            Arguments.of(MTESteamCompressor.class, 0),
            Arguments.of(MTESteamAlloySmelter.class, 0),
            Arguments.of(MTEIndustrialCompressor.class, 0),
            Arguments.of(MTENeutroniumCompressor.class, 0),
            Arguments.of(MTEHIPCompressor.class, 1),
            Arguments.of(MTEBlackHoleCompressor.class, 2));
    }

    @ParameterizedTest(name = "{0} up to tier {1}")
    @MethodSource("listCompressors")
    void compressorAcceptsRecipesUpToItsCompressionTier(Class<?> machineClass, int maxTier) {
        final MTEMultiBlockBase compressor = findMachine(machineClass);
        final KnobValues knobs = withLastValues(compressor);
        for (int tier = 0; tier <= 2; tier++) {
            final GTRecipe recipe = createRecipe(GTRecipeConstants.COMPRESSION_TIER, tier);
            assertEquals(tier <= maxTier, isValid(compressor, knobs, recipe));
        }
    }

    static Stream<Arguments> listHatchLimits() {
        return Stream.of(
            Arguments.of(MTEElectricBlastFurnace.class, false),
            Arguments.of(MTEVacuumFreezer.class, false),
            Arguments.of(MTEChemicalPlant.class, false),
            Arguments.of(MTEPlasmaForge.class, true));
    }

    @ParameterizedTest(name = "{0} accepts exotic hatches: {1}")
    @MethodSource("listHatchLimits")
    void energyHatchKnobHasOnlyTheHatchesThatFitTheStructure(Class<?> machineClass, boolean acceptsExotic) {
        final List<EnergyHatch> hatches = findKnob(findMachine(machineClass), Knobs.ENERGY_HATCH.id).values()
            .stream()
            .map(EnergyHatch.class::cast)
            .toList();
        final List<EnergyHatch> regularHatches = Knobs.ENERGY_HATCH.values()
            .stream()
            .filter(hatch -> !hatch.isExotic())
            .toList();
        assertTrue(hatches.containsAll(regularHatches));
        assertEquals(
            acceptsExotic,
            hatches.stream()
                .anyMatch(EnergyHatch::isExotic));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("listMultiblocks")
    void batchModeKnobIsOnTheMachinesWithBatchMode(String name, MTEMultiBlockBase machine) {
        assertEquals(
            machine.supportsBatchMode(),
            machine.getKnobs()
                .contains(Knobs.BATCH_MODE));
        assertEquals(1, machine.getBatchSize(withFirstValuesExcept(machine, Map.of())));
        assertEquals(machine.supportsBatchMode(), machine.getBatchSize(withLastValues(machine)) > 1);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(classes = { MTESteamAlloySmelter.class, MTESteamFurnaceMulti.class, MTESteamMacerator.class })
    void steamMachineRunsAllParallelsOfARecipeAtItsVoltage(Class<?> machineClass) {
        final MTEMultiBlockBase machine = findMachine(machineClass);
        for (KnobValues knobs : List.of(withFirstValuesExcept(machine, Map.of()), withLastValues(machine))) {
            final OverclockCalculator calculator = machine.createCalculator(knobs);
            final double budgetPerParallel = calculator.getAvailableEUt() / calculator.getEUtDiscount()
                / calculator.getParallel();
            assertEquals(calculator.getEUt(), budgetPerParallel);
        }
    }

    @Test
    void plasmaModuleNeedsTheUpgradesOfTheRecipe() {
        final MTEMultiBlockBase module = findMachine(MTEPlasmaModule.class);
        final KnobValues withoutUpgrades = withFirstValuesExcept(module, Map.of());
        final KnobValues withSeds = withFirstValuesExcept(module, Map.of("tectech:godforge_upgrade_seds", 1));
        final KnobValues withEe = withFirstValuesExcept(module, Map.of("tectech:godforge_upgrade_ee", 1));
        final KnobValues withTptp = withFirstValuesExcept(module, Map.of("tectech:godforge_upgrade_tptp", 1));

        for (int tier = 0; tier <= 2; tier++) {
            final GTRecipe recipe = createRecipe(GTRecipeConstants.FOG_PLASMA_TIER, tier);
            assertEquals(tier == 0, isValid(module, withoutUpgrades, recipe));
            assertEquals(tier <= 1, isValid(module, withSeds, recipe));
            assertTrue(isValid(module, withEe, recipe));
        }
        final GTRecipe multiStep = createRecipe(GTRecipeConstants.FOG_PLASMA_MULTISTEP, true);
        assertFalse(isValid(module, withoutUpgrades, multiStep));
        assertTrue(isValid(module, withTptp, multiStep));
    }

    @Test
    void bioVatSievertKnobCoversEachRadioactiveItemAndRecipe() {
        final MTEMultiBlockBase vat = findMachine(MTEBioVat.class);
        final Knob<?> sievertKnob = findKnob(vat, "bartworks:bio_vat_sievert");
        final int maxSievert = RadioHatchMaterialLoader.getRadioHatchMaterialList()
            .stream()
            .mapToInt(item -> item.recipeSievert)
            .max()
            .orElseThrow();
        assertEquals(
            maxSievert,
            sievertKnob.values()
                .size() - 1);

        final KnobValues best = withLastValues(vat);
        for (GTRecipe recipe : vat.getRecipeMap()
            .getAllRecipes()) {
            final Sievert needed = recipe.getMetadataOrDefault(GTRecipeConstants.SIEVERT, new Sievert(0, false));
            assertTrue(isValid(vat, best.withValueAt(sievertKnob, needed.sievert), recipe));
            if (needed.sievert > 0) {
                assertFalse(isValid(vat, best.withValueAt(sievertKnob, needed.sievert - 1), recipe));
            }
            final boolean acceptsMore = isValid(vat, best.withValueAt(sievertKnob, needed.sievert + 1), recipe);
            assertEquals(!needed.isExact, acceptsMore);
        }
    }

    @Test
    void circuitAssemblyLineInAssemblerModeNeedsAHatchOneTierAboveTheRecipe() {
        final MTEMultiBlockBase line = findMachine(MTECircuitAssemblyLine.class);
        final Knob<EnergyHatch> hatchKnob = Knobs.ENERGY_HATCH;
        final KnobValues assembler = withLastValues(line);
        for (GTRecipe recipe : RecipeMaps.circuitAssemblerRecipes.getAllRecipes()) {
            for (EnergyHatch hatch : hatchKnob.values()) {
                final KnobValues knobs = assembler.with(hatchKnob, hatch)
                    .with(Knobs.ENERGY_HATCH_COUNT, 1);
                final boolean hasSpareTier = hatch.tier() > 0 && GTValues.V[hatch.tier() - 1] >= recipe.mEUt;
                assertEquals(hasSpareTier, isValid(line, knobs, recipe));
            }
        }
    }

    @Test
    void spinmatronRunsHeavyRecipesOnlyInHeavyModeWithTheTier2Fluid() {
        final MTEMultiBlockBase spinmatron = findMachine(MTESpinmatron.class);
        final Knob<?> mode = findKnob(spinmatron, "gregtech:spinmatron_mode");
        final Knob<?> tier2Fluid = findKnob(spinmatron, "gregtech:spinmatron_tier2_fluid");
        final KnobValues heavy = withLastValues(spinmatron);

        assertTrue(listValidRecipes(spinmatron, heavy.withValueAt(tier2Fluid, 0)).isEmpty());
        final Set<GTRecipe> heavyRecipes = listValidRecipes(spinmatron, heavy);
        assertTrue(
            heavyRecipes.stream()
                .anyMatch(GTKnobTest::isHeavyCentrifugeRecipe));
        for (int lighterMode = 0; lighterMode < 2; lighterMode++) {
            final Set<GTRecipe> valid = listValidRecipes(spinmatron, heavy.withValueAt(mode, lighterMode));
            assertFalse(valid.isEmpty());
            assertTrue(
                valid.stream()
                    .noneMatch(GTKnobTest::isHeavyCentrifugeRecipe));
        }
    }

    private static boolean isHeavyCentrifugeRecipe(GTRecipe recipe) {
        return recipe.getMetadataOrDefault(CentrifugeRecipeKey.INSTANCE, false);
    }

    @Test
    void spaceAssemblerModuleRunsRecipesUpToItsTier() {
        final List<Class<?>> moduleClasses = List.of(
            TileEntityModuleAssembler.TileEntityModuleAssemblerT1.class,
            TileEntityModuleAssembler.TileEntityModuleAssemblerT2.class,
            TileEntityModuleAssembler.TileEntityModuleAssemblerT3.class);
        for (int tier = 1; tier <= 3; tier++) {
            final MTEMultiBlockBase module = findMachine(moduleClasses.get(tier - 1));
            final KnobValues knobs = withLastValues(module);
            for (int neededTier = 1; neededTier <= 3; neededTier++) {
                final GTRecipe recipe = createRecipe(IGRecipeMaps.MODULE_TIER, neededTier);
                assertEquals(tier >= neededTier, isValid(module, knobs, recipe));
            }
        }
    }

    @Test
    void exoFoundryNeedsAUniversalCollapserForHighTierRecipes() {
        final MTEMultiBlockBase foundry = findMachine(MTEExoFoundry.class);
        final KnobValues withoutModules = withFirstValuesExcept(foundry, Map.of());
        final KnobValues withCollapser = withFirstValuesExcept(
            foundry,
            Map.of("gregtech:foundry_module_1", FoundryModule.UNIVERSAL_COLLAPSER.ordinal()));

        final Set<GTRecipe> allRecipes = listValidRecipes(foundry, withCollapser);
        final Set<GTRecipe> lowTierRecipes = listValidRecipes(foundry, withoutModules);
        listRecipes(foundry).forEach(recipe -> assertTrue(allRecipes.contains(recipe)));
        assertTrue(!lowTierRecipes.isEmpty() && lowTierRecipes.size() < allRecipes.size());
    }

    private static KnobValues withLastValues(MTEMultiBlockBase machine) {
        KnobValues values = new KnobValues();
        for (Knob<?> knob : machine.getKnobs()) {
            values = values.withValueAt(
                knob,
                knob.values()
                    .size() - 1);
        }
        return values;
    }

    private static Stream<GTRecipe> listRecipes(MTEMultiBlockBase machine) {
        return machine.getAvailableRecipeMaps()
            .stream()
            .flatMap(
                recipeMap -> recipeMap.getAllRecipes()
                    .stream());
    }

    private static Set<GTRecipe> listValidRecipes(MTEMultiBlockBase machine, KnobValues knobs) {
        final Set<GTRecipe> valid = Collections.newSetFromMap(new IdentityHashMap<>());
        listRecipes(machine).filter(recipe -> isValid(machine, knobs, recipe))
            .forEach(valid::add);
        return valid;
    }

    private static boolean isValid(MTEMultiBlockBase machine, KnobValues knobs, GTRecipe recipe) {
        return machine.validateRecipe(knobs, recipe)
            .wasSuccessful();
    }

    private static MTEMultiBlockBase findMachine(Class<?> machineClass) {
        return listMultiblocks().map(arguments -> (MTEMultiBlockBase) arguments.get()[1])
            .filter(machineClass::isInstance)
            .findFirst()
            .orElseThrow();
    }

    private static Knob<?> findKnob(MTEMultiBlockBase machine, String id) {
        return machine.getKnobs()
            .stream()
            .filter(knob -> knob.id.equals(id))
            .findFirst()
            .orElseThrow();
    }

    /** Sets each knob to its first value, except a knob with an index in {@code indexesById}. */
    private static KnobValues withFirstValuesExcept(MTEMultiBlockBase machine, Map<String, Integer> indexesById) {
        KnobValues values = new KnobValues();
        for (Knob<?> knob : machine.getKnobs()) {
            values = values.withValueAt(knob, indexesById.getOrDefault(knob.id, 0));
        }
        return values;
    }

    @Test
    void withLeavesTheOriginalValuesUnchanged() {
        final KnobValues low = new KnobValues().with(HEIGHT, 1);
        final KnobValues high = low.with(HEIGHT, 12);
        assertEquals(1, low.get(HEIGHT));
        assertEquals(12, high.get(HEIGHT));
        assertNotEquals(low, high);
        assertEquals(low, high.with(HEIGHT, 1));
    }

    @Test
    void undeclaredKnobThrowsAndNullValueDoesNot() {
        assertThrows(IllegalArgumentException.class, () -> new KnobValues().get(HEIGHT));
        final KnobValues knobs = new KnobValues().with(HEIGHT, null);
        assertNull(knobs.get(HEIGHT));
    }

    @Test
    void cacheBuildsCalculatorOnlyWhenKnobValueChanges() {
        final CalculatorCache<Object> cache = new CalculatorCache<>();
        final Object calculator = cache.get(new KnobValues().with(HEIGHT, 3), _ -> new Object());
        assertSame(calculator, cache.get(new KnobValues().with(HEIGHT, 3), _ -> new Object()));
        assertNotSame(calculator, cache.get(new KnobValues().with(HEIGHT, 4), _ -> new Object()));
    }

    private record CalculatorStats(int parallel, double durationModifier, double euDiscount, boolean isNoOverclock,
        boolean isHeatOverclock, int maxTierSkips, double euIncreasePerOverclock, double durationDecreasePerOverclock) {

        CalculatorStats(OverclockCalculator calculator) {
            this(
                calculator.getParallel(),
                calculator.getDurationModifier(),
                calculator.getEUtDiscount(),
                calculator.isNoOverclock(),
                calculator.isHeatOC(),
                calculator.getMaxTierSkips(),
                calculator.getEUtIncreasePerOC(),
                calculator.getDurationDecreasePerOC());
        }
    }
}
