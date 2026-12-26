package gregtech.api.pollution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import gregtech.common.pollution.FurnacePollution;
import gregtech.common.pollution.PollutionConfig;

class ExhaustTest {

    private static final double MICROMOLES_PER_POLLUTION = 10_000;

    private double micromolesPerPollution;
    private int furnacePollutionAmount;

    @BeforeEach
    void setConfig() {
        micromolesPerPollution = PollutionConfig.pvnrtMicromolesPerPollution;
        furnacePollutionAmount = PollutionConfig.furnacePollutionAmount;
        PollutionConfig.pvnrtMicromolesPerPollution = MICROMOLES_PER_POLLUTION;
        PollutionConfig.furnacePollutionAmount = 2;
    }

    @AfterEach
    void restoreConfig() {
        PollutionConfig.pvnrtMicromolesPerPollution = micromolesPerPollution;
        PollutionConfig.furnacePollutionAmount = furnacePollutionAmount;
    }

    @Test
    void everyFuelReleasesTheConfiguredAmount() {
        for (FuelExhaust fuel : FuelExhaust.values()) {
            if (fuel == FuelExhaust.HYDROGEN) continue;
            assertEquals(20 * MICROMOLES_PER_POLLUTION, total(fuel.toExhaust(20)), 3, fuel.name());
        }
    }

    @Test
    void hydrogenBurnsCleanly() {
        assertTrue(
            FuelExhaust.HYDROGEN.toExhaust(20)
                .isEmpty());
    }

    @Test
    void smallFurnaceDifferencesAreNotRoundedAway() {
        assertEquals(2, FurnacePollution.FURNACE.getPollution(), 1e-9);
        assertEquals(2.4, FurnacePollution.IRON_FURNACE.getPollution(), 1e-9);
        assertEquals(
            2.4 * MICROMOLES_PER_POLLUTION,
            total(FuelExhaust.COAL.toExhaust(FurnacePollution.IRON_FURNACE.getPollution())),
            3);
    }

    private static long total(Exhaust exhaust) {
        long[] total = new long[1];
        exhaust.forEach((gas, micromoles) -> total[0] += micromoles);
        return total[0];
    }
}
