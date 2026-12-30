package gregtech.test;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.logic.spec.Stat;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.tileentities.machines.multi.MTELargeCombustionEngine;

/** The behaviours of these specs don't read the machine, so the tests pass a {@code null} machine. */
class MachineSpecTest {

    private static final Knob<Integer> WIDTH = Knob.ofInt("test:width", 0, 64);
    private static final Knob<Integer> TIER = Knob.ofInt("test:tier", 1, 8);
    private static final Knob<Boolean> UPGRADED = Knob.ofBoolean("test:upgraded");

    static Stream<Arguments> listParallels() {
        final Random random = new Random(11);
        final Stream<Arguments> generated = IntStream.range(0, 50)
            .mapToObj(_ -> Arguments.of(random.nextInt(256), random.nextInt(32), random.nextInt(65)));
        final Stream<Arguments> boundaries = Stream
            .of(Arguments.of(0, 0, 0), Arguments.of(1, 1, 64), Arguments.of(255, 31, 64), Arguments.of(255, 0, 0));
        return Stream.concat(boundaries, generated);
    }

    @ParameterizedTest
    @MethodSource("listParallels")
    void parallelsOfTwoBehavioursAddUp(int parallels, int parallelsPerUnit, int width) {
        final KnobValues knobs = new KnobValues().with(WIDTH, width);
        final int fixedAlone = createCalculator(spec -> spec.parallels(parallels), knobs).getParallel();
        final int perUnitAlone = createCalculator(spec -> spec.parallelsPerUnit(WIDTH, parallelsPerUnit), knobs)
            .getParallel();
        final OverclockCalculator both = createCalculator(
            spec -> spec.parallels(parallels)
                .parallelsPerUnit(WIDTH, parallelsPerUnit),
            knobs);

        assertEquals(fixedAlone + perUnitAlone, both.getParallel());
    }

    @ParameterizedTest
    @MethodSource("listParallels")
    void behaviourUnderWhenCountsOnlyAtTheKnobValue(int parallels, int extraParallels, int ignoredWidth) {
        final UnaryOperator<MachineSpec.MachineBuilder<MTEMultiBlockBase>> body = spec -> spec.parallels(parallels)
            .when(UPGRADED, true, stats -> stats.parallels(extraParallels));
        final int upgraded = createCalculator(body, new KnobValues().with(UPGRADED, true)).getParallel();
        final int basic = createCalculator(body, new KnobValues().with(UPGRADED, false)).getParallel();

        assertEquals(extraParallels, upgraded - basic);
    }

    @ParameterizedTest
    @MethodSource("listParallels")
    void doublingBehaviourDoublesAtEachLaterValue(int ignoredParallels, int baseParallels, int ignoredWidth) {
        final UnaryOperator<MachineSpec.MachineBuilder<MTEMultiBlockBase>> body = spec -> spec
            .parallelsDoublingPerTier(TIER, baseParallels);

        for (int tier = 1; tier < 8; tier++) {
            final int lower = createCalculator(body, new KnobValues().with(TIER, tier)).getParallel();
            final int higher = createCalculator(body, new KnobValues().with(TIER, tier + 1)).getParallel();
            assertEquals(2 * lower, higher);
        }
    }

    static Stream<Arguments> listSpeeds() {
        final Random random = new Random(13);
        final Stream<Arguments> generated = IntStream.range(0, 50)
            .mapToObj(_ -> Arguments.of(0.25 + random.nextInt(64) / 4.0, 0.25 + random.nextInt(64) / 4.0));
        final Stream<Arguments> boundaries = Stream
            .of(Arguments.of(1.0, 1.0), Arguments.of(0.25, 16.0), Arguments.of(16.0, 16.0));
        return Stream.concat(boundaries, generated);
    }

    @ParameterizedTest
    @MethodSource("listSpeeds")
    void speedsOfTwoBehavioursMultiply(double firstSpeed, double secondSpeed) {
        final KnobValues knobs = new KnobValues();
        final double first = createCalculator(spec -> spec.speed(firstSpeed), knobs).getDurationModifier();
        final double second = createCalculator(spec -> spec.speed(secondSpeed), knobs).getDurationModifier();
        final OverclockCalculator both = createCalculator(
            spec -> spec.speed(firstSpeed)
                .speed(secondSpeed),
            knobs);

        assertEquals(first * second, both.getDurationModifier(), 1e-9);
    }

    @ParameterizedTest
    @MethodSource("listSpeeds")
    void generatorOutputsAddUpAndEfficienciesMultiply(double firstEfficiency, double secondEfficiency) {
        final MachineSpec<MTELargeCombustionEngine> spec = MachineSpec.generatorBuilder(MTELargeCombustionEngine.class)
            .output(2048)
            .efficiency(firstEfficiency)
            .when(
                UPGRADED,
                true,
                boosted -> boosted.output(4096)
                    .efficiency(secondEfficiency))
            .buildParent();
        final FuelCalculator basic = spec.createFuelCalculator(null, new KnobValues().with(UPGRADED, false));
        final FuelCalculator boosted = spec.createFuelCalculator(null, new KnobValues().with(UPGRADED, true));

        assertEquals(4096, boosted.getOutput() - basic.getOutput());
        assertEquals(basic.getEfficiency() * secondEfficiency, boosted.getEfficiency(), 1e-9);
    }

    @ParameterizedTest
    @MethodSource("listParallels")
    void wailaValuesMatchTheKnobAndTheCalculator(int parallels, int parallelsPerUnit, int width) {
        final KnobValues knobs = new KnobValues().with(WIDTH, width);
        final MachineSpec<MTEMultiBlockBase> spec = createBuilder().knob(WIDTH)
            .parallels(parallels)
            .parallelsPerUnit(WIDTH, parallelsPerUnit)
            .showInWaila(WIDTH)
            .showInWaila(Stat.PARALLELS)
            .buildParent();
        final NBTTagCompound wailaTag = spec.writeWailaValues(null, knobs);
        final int calculatorParallels = spec.createCalculator(null, knobs)
            .getParallel();

        assertEquals(String.valueOf(width), WIDTH.labelAt(wailaTag.getInteger(WIDTH.id)));
        assertEquals(calculatorParallels, wailaTag.getDouble(Stat.PARALLELS.id()));
    }

    private static MachineSpec.MachineBuilder<MTEMultiBlockBase> createBuilder() {
        final MachineSpec.MachineBuilder<MTEMultiBlockBase> builder = MachineSpec
            .machineBuilder(MTEMultiBlockBase.class);
        return builder.withoutEnergyHatches();
    }

    private static OverclockCalculator createCalculator(
        UnaryOperator<MachineSpec.MachineBuilder<MTEMultiBlockBase>> body, KnobValues knobs) {
        return body.apply(createBuilder())
            .buildParent()
            .createCalculator(null, knobs);
    }
}
