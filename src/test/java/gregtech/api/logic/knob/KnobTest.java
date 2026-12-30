package gregtech.api.logic.knob;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** PlanNH reads the knobs of machines that aren't placed, so these tests don't create a machine. */
class KnobTest {

    private static final Knob<Integer> HEIGHT = Knob.ofInt("test:height", 1, 12);

    static Stream<Arguments> listRanges() {
        final Random random = new Random(7);
        final Stream<Arguments> generated = IntStream.range(0, 50)
            .mapToObj(_ -> {
                final int min = random.nextInt(1000) - 500;
                return Arguments.of(min, min + random.nextInt(1000));
            });
        final Stream<Arguments> boundaries = Stream
            .of(Arguments.of(0, 0), Arguments.of(1, Integer.MAX_VALUE), Arguments.of(0, Integer.MAX_VALUE - 1));
        return Stream.concat(boundaries, generated);
    }

    @ParameterizedTest
    @MethodSource("listRanges")
    void intKnobHasEachIntegerFromMinToMax(int min, int max) {
        final List<Integer> values = Knob.ofInt("test:int", min, max)
            .values();
        assertEquals(min, values.get(0));
        assertEquals(max, values.get(values.size() - 1));
        assertEquals(max - min + 1, values.size());
    }

    @Test
    void rangeRejectsValueOutsideTheKnob() {
        assertThrows(IllegalArgumentException.class, () -> HEIGHT.range(0, 5));
        assertThrows(IllegalArgumentException.class, () -> HEIGHT.range(5, 13));
        assertThrows(IllegalArgumentException.class, () -> HEIGHT.range(5, 4));
    }

    @ParameterizedTest
    @MethodSource("listRanges")
    void rangeKeepsTheChannelValues(int min, int max) {
        final StructureKnob<Integer> knob = StructureKnob.ofTier("test:int", "test", min, max);
        final int middle = min + (max - min) / 2;
        final StructureKnob<Integer> upperHalf = knob.range(middle, max);

        assertEquals(1, knob.channelValue(min));
        assertEquals(knob.channelValue(middle), upperHalf.channelValue(middle));
        assertEquals(knob.channelValue(max), upperHalf.channelValue(max));
    }

    @Test
    void lazyKnobReadsValuesOnce() {
        final AtomicInteger reads = new AtomicInteger();
        final Knob<String> knob = Knob.ofValues("test:lazy", () -> {
            reads.incrementAndGet();
            return List.of("a", "b");
        }, value -> value);
        assertEquals(0, reads.get());

        assertEquals(List.of("a", "b"), new ArrayList<>(knob.values()));
        assertEquals(1, reads.get());
    }
}
