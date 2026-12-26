package gregtech.api.pollution.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ModifiersTest {

    private static final Stat SPEED = Stat.higherIsBetter("speed");

    @Test
    void tracesOfPollutionChangeNothing() {
        assertTrue(modifiers(1 + 5e-10).isNone());
        assertTrue(modifiers(0.996).isNone());
    }

    @Test
    void realEffectsAreKeptExactly() {
        assertEquals(
            1.05,
            modifiers(1.05).asMap()
                .getDouble(SPEED));
        assertEquals(
            0.99,
            modifiers(0.99).asMap()
                .getDouble(SPEED));
    }

    private static Modifiers modifiers(double multiplier) {
        return new Modifiers.Builder().multiply(SPEED, multiplier)
            .build();
    }
}
