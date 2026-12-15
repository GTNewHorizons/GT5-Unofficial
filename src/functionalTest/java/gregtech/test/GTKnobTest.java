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

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.tileentity.FuelGenerator;
import gregtech.api.logic.CalculatorCache;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.StructureSource;
import gregtech.api.metatileentity.implementations.MTEBasicGenerator;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.machines.multi.MTEPlasmaForge;
import gtPlusPlus.xmod.gregtech.common.tileentities.generators.MTERTGenerator;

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
        final List<Knob<?>> knobs = machine.getKnobs();
        KnobValues first = new KnobValues();
        KnobValues last = new KnobValues();
        for (Knob<?> knob : knobs) {
            first = withValueAt(first, knob, 0);
            last = withValueAt(
                last,
                knob,
                knob.values()
                    .size() - 1);
        }

        if (machine instanceof FuelGenerator generator) {
            assertNotNull(generator.createFuelCalculator(first));
            assertNotNull(generator.createFuelCalculator(last));
        } else {
            assertNotNull(machine.createCalculator(first));
            assertNotNull(machine.createCalculator(last));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("listMultiblocks")
    void structureKnobsHaveIncreasingChannelValuesFromOne(String name, MTEMultiBlockBase machine) {
        for (Knob<?> knob : machine.getKnobs()) {
            if (knob.source() instanceof StructureSource<?>) assertChannelValuesIncrease(knob);
        }
    }

    private static <T> void assertChannelValuesIncrease(Knob<T> knob) {
        final StructureSource<? super T> source = (StructureSource<? super T>) knob.source();
        int previous = 0;
        for (T value : knob.values()) {
            final int channelValue = source.channelValue()
                .applyAsInt(value);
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
        final MTEMultiBlockBase forge = listMultiblocks().map(arguments -> (MTEMultiBlockBase) arguments.get()[1])
            .filter(machine -> machine instanceof MTEPlasmaForge)
            .findFirst()
            .orElseThrow();

        // index 0 of the convergence knob is `false`
        KnobValues started = new KnobValues();
        KnobValues discounted = new KnobValues();
        for (Knob<?> knob : forge.getKnobs()) {
            final boolean isRunningTime = knob.id.equals("gregtech:plasma_forge_running_time");
            final int lastIndex = knob.values()
                .size() - 1;
            started = withValueAt(started, knob, 0);
            discounted = withValueAt(discounted, knob, isRunningTime ? lastIndex : 0);
        }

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

    private static <T> KnobValues withValueAt(KnobValues values, Knob<T> knob, int index) {
        return values.with(
            knob,
            knob.values()
                .get(index));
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
}
