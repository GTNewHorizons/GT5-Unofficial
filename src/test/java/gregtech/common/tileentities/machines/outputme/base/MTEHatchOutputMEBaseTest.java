package gregtech.common.tileentities.machines.outputme.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import gregtech.api.objects.XSTR;

class MTEHatchOutputMEBaseTest {

    private static final int PERIOD = MTEHatchOutputMEBase.MIN_REFRESH_TIME + 1;

    @Test
    void randomPhaseFirstFlushLandsWithinOnePeriod() {
        XSTR random = new XSTR(1234);
        Set<Long> firstFlushTicks = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            long last = MTEHatchOutputMEBase.randomFlushPhase(0, PERIOD, random);
            long firstFlush = last + PERIOD;
            assertTrue(firstFlush >= 1 && firstFlush <= PERIOD, "first flush at " + firstFlush);
            firstFlushTicks.add(firstFlush);
        }
        assertEquals(PERIOD, firstFlushTicks.size());
    }

    @Test
    void onScheduleFlushMovesToNow() {
        assertEquals(41, MTEHatchOutputMEBase.alignToFlushSchedule(41, 0, PERIOD));
        assertEquals(30, MTEHatchOutputMEBase.alignToFlushSchedule(30, -11, PERIOD));
    }

    @Test
    void lateFlushKeepsPhase() {
        // Grid came back at tick 100 for a hatch whose schedule is 41, 82, 123, ...
        long last = MTEHatchOutputMEBase.alignToFlushSchedule(100, 0, PERIOD);
        assertEquals(82, last);
        assertEquals(123, last + PERIOD);
    }

    @Test
    void earlyFlushKeepsPhase() {
        // A recipe check flushed at tick 50, between the scheduled flushes at 41 and 82.
        assertEquals(41, MTEHatchOutputMEBase.alignToFlushSchedule(50, 41, PERIOD));
        assertEquals(41, MTEHatchOutputMEBase.alignToFlushSchedule(41, 41, PERIOD));
    }

    @Test
    void hatchesCatchingUpTogetherStaySpread() {
        // Every hatch is overdue when the grid powers up at tick 500; each must keep its own phase.
        for (int phase = 0; phase < PERIOD; phase++) {
            long last = MTEHatchOutputMEBase.alignToFlushSchedule(500, -phase, PERIOD);
            assertEquals(Math.floorMod(-phase, PERIOD), Math.floorMod(last, PERIOD));
            assertTrue(last <= 500 && last > 500 - PERIOD);
        }
    }
}
