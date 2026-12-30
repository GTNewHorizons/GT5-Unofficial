package gregtech.api.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** The calculators of these tests don't have a fuel recipe, the same as the calculator of a steam turbine. */
class FuelCalculatorTest {

    static Stream<Arguments> listGenerators() {
        final Random random = new Random(17);
        final Stream<Arguments> generated = IntStream.range(0, 100)
            .mapToObj(
                _ -> Arguments.of(
                    1 + random.nextInt(1 << 20),
                    0.01 + 3 * random.nextDouble(),
                    1 + random.nextInt(200),
                    1 + random.nextInt(1 << 20)));
        final Stream<Arguments> boundaries = Stream.of(
            Arguments.of(1, 1.0, 1, 1),
            Arguments.of(32, 1.0, 1, 1 << 20),
            Arguments.of(Integer.MAX_VALUE, 1.0, 1, 1),
            Arguments.of(2048, 0.0, 20, 24));
        return Stream.concat(boundaries, generated);
    }

    @ParameterizedTest
    @MethodSource("listGenerators")
    void outputWithoutFlowCurveRisesToTheRatedOutput(int output, double efficiency, int duration, int euPerLitre) {
        final FuelCalculator calculator = createCalculator(output, efficiency, duration, euPerLitre);
        final long ratedEUt = calculator.computeEUt(Math.max(1, calculator.getMaxFuelUse()));

        long lastEUt = 0;
        for (long litres = 0; litres < 1L << 40; litres = 2 * litres + 1) {
            final long eut = calculator.computeEUt(litres);
            assertTrue(eut >= lastEUt && eut <= ratedEUt);
            lastEUt = eut;
        }
        assertEquals(ratedEUt, lastEUt);
    }

    @ParameterizedTest
    @MethodSource("listGenerators")
    void defaultFuelUseIsTheMostWholeLitresUnderTheOutput(int output, double efficiency, int duration, int euPerLitre) {
        final FuelCalculator calculator = createCalculator(output, efficiency, duration, euPerLitre);
        final double fuelUse = calculator.getFuelUse();
        final double euPerRun = (double) output * duration;

        assertEquals(Math.rint(fuelUse), fuelUse);
        assertTrue(fuelUse * euPerLitre <= euPerRun);
        assertTrue((fuelUse + 1) * euPerLitre > euPerRun);
    }

    @ParameterizedTest
    @MethodSource("listGenerators")
    void flowAwayFromTheFuelUseMakesLessEUPerLitre(int output, double efficiency, int duration, int euPerLitre) {
        final double maxFlow = 1.5;
        final int fuelUse = Math.max(1, output / 64);
        final FuelCalculator calculator = createCalculator(output, efficiency, duration, euPerLitre).setFuelUse(fuelUse)
            .setFlowCurve(flow -> flow > 1 ? 2 - flow : flow, maxFlow);
        assertEquals((long) Math.min(Integer.MAX_VALUE, fuelUse * maxFlow), calculator.getMaxFuelUse());

        for (int step = 1; step <= 15; step++) {
            final long litres = (long) (fuelUse * step / 10.0);
            final double fuelEUt = (double) litres * euPerLitre / duration * efficiency;
            final long eut = calculator.computeEUt(litres);
            final double flowLoss = Math.abs(1 - (double) litres / fuelUse);
            assertTrue(eut <= Math.max(1, fuelEUt * (1 - flowLoss) * (1 + 1e-9)));
            assertEquals(fuelEUt > 0 && flowLoss < 1, eut > 0);
        }
    }

    @ParameterizedTest
    @MethodSource("listGenerators")
    void decayingFlowCurveWithoutFuelUseMakesNoEU(int output, double efficiency, int duration, int euPerLitre) {
        final FuelCalculator calculator = createCalculator(0, efficiency, duration, euPerLitre)
            .setFlowCurve(flow -> Math.exp(-flow), Double.POSITIVE_INFINITY);

        for (long litres = 1; litres <= output; litres *= 2) {
            assertEquals(0, calculator.computeEUt(litres));
            assertEquals((double) litres * euPerLitre / duration, calculator.computeFuelEUt(litres));
        }
    }

    private static FuelCalculator createCalculator(int output, double efficiency, int duration, int euPerLitre) {
        return new FuelCalculator().setOutput(output)
            .setEfficiency(efficiency)
            .setDuration(duration)
            .setEUPerLitre(euPerLitre);
    }
}
