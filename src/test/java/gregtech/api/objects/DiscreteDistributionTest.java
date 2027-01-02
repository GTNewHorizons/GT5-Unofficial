package gregtech.api.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;

class DiscreteDistributionTest {

    private static final double[] WEIGHTS = { 0.5, 0, 0.3, 0.2 };

    @Test
    void sameSeedGivesSameSequence() {
        final DiscreteDistribution distribution = new DiscreteDistribution(WEIGHTS);
        final Random first = new Random(42);
        final Random second = new Random(42);

        for (int i = 0; i < 1000; i++) {
            assertEquals(distribution.next(first), distribution.next(second));
        }
    }

    @Test
    void frequenciesMatchWeights() {
        final DiscreteDistribution distribution = new DiscreteDistribution(WEIGHTS);
        final Random random = new Random(42);
        final int samples = 100_000;
        final int[] counts = new int[WEIGHTS.length];

        for (int i = 0; i < samples; i++) {
            counts[distribution.next(random)]++;
        }

        assertEquals(0, counts[1]);
        for (int i = 0; i < WEIGHTS.length; i++) {
            assertEquals(WEIGHTS[i], counts[i] / (double) samples, 0.01);
        }
    }
}
