package gregtech.test;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import gregtech.common.tileentities.machines.basic.MTEIndustrialApiary;

/** The generated queens and energy modifiers are the same on each run. */
class IndustrialApiaryRunTest {

    private static final int MAX_SPEED = 8;
    private static final Random RANDOM = new Random(9201);

    private static Stream<Arguments> queens() {
        final Stream<Arguments> boundaries = Stream.of(1f, 99f, 100f, 199f, 200f, 25600f)
            .flatMap(
                lifeTicks -> IntStream.of(0, 1, 2, MAX_SPEED)
                    .mapToObj(speed -> Arguments.of(lifeTicks, speed)));
        final Stream<Arguments> generated = Stream
            .generate(() -> Arguments.of(1 + RANDOM.nextFloat() * 500_000, RANDOM.nextInt(MAX_SPEED + 1)))
            .limit(200);
        return Stream.concat(boundaries, generated);
    }

    @ParameterizedTest
    @MethodSource("queens")
    void accelerationShortensTheRunOrMultipliesTheProducts(float lifeTicks, int speed) {
        final int ticks = MTEIndustrialApiary.createQueenCalculator(lifeTicks, 1f, speed)
            .calculate()
            .getDuration();
        final int outputMultiplier = MTEIndustrialApiary.computeOutputMultiplier(lifeTicks, speed);
        final double acceleration = 1 << speed;
        final String run = ticks + " ticks, " + outputMultiplier + "x products";

        assertTrue(ticks >= Math.min((int) lifeTicks, 100), run);
        assertTrue(outputMultiplier * lifeTicks < acceleration * (ticks + 1), run);
        assertTrue((outputMultiplier + 1) * lifeTicks > acceleration * ticks, run);
    }

    private static Stream<Float> energyModifiers() {
        return Stream.concat(
            Stream.of(1f, 14.75f),
            Stream.generate(() -> 1 + RANDOM.nextFloat() * 500)
                .limit(50));
    }

    @ParameterizedTest
    @MethodSource("energyModifiers")
    void eachStepOfTheSpeedAtLeastDoublesTheEnergy(float energyModifier) {
        for (int speed = 1; speed <= MAX_SPEED; speed++) {
            final long slower = MTEIndustrialApiary.createQueenCalculator(5500, energyModifier, speed - 1)
                .calculate()
                .getConsumption();
            final long faster = MTEIndustrialApiary.createQueenCalculator(5500, energyModifier, speed)
                .calculate()
                .getConsumption();
            assertTrue(faster >= 2 * slower, "speed " + speed + ": " + slower + " to " + faster);
        }
    }

    @ParameterizedTest
    @MethodSource("energyModifiers")
    void aMatingTakesAtLeastATick(float energyModifier) {
        for (int speed = 0; speed <= MAX_SPEED; speed++) {
            final int ticks = MTEIndustrialApiary.createMatingCalculator(energyModifier, speed)
                .calculate()
                .getDuration();
            assertTrue(ticks >= 1, "speed " + speed + ": " + ticks + " ticks");
        }
    }
}
