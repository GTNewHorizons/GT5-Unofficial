package gregtech.common.tileentities.machines.outputme.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import gregtech.api.objects.XSTR;

class MTEHatchOutputMEBaseTest {

    private static final int REFRESH = MTEHatchOutputMEBase.MIN_REFRESH_TIME;
    private static final long PERIOD = REFRESH + 1L;

    @Test
    void randomPhaseFirstFlushLandsWithinOnePeriod() {
        XSTR random = new XSTR(1234);
        Set<Long> firstFlushTicks = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            long last = MTEHatchOutputMEBase.randomFlushPhase(0, REFRESH, random);
            long firstFlush = last + PERIOD;
            assertTrue(firstFlush >= 1 && firstFlush <= PERIOD, "first flush at " + firstFlush);
            firstFlushTicks.add(firstFlush);
        }
        assertEquals(REFRESH, firstFlushTicks.size());
    }

    @Test
    void onScheduleFlushMovesToNow() {
        assertEquals(41, MTEHatchOutputMEBase.alignToFlushSchedule(41, 0, PERIOD));
        assertEquals(30, MTEHatchOutputMEBase.alignToFlushSchedule(30, -11, PERIOD));
    }

    @Test
    void lateFlushKeepsPhase() {
        // Schedule 41, 82, 123, ... The grid came back at tick 90, close to the 82 slot.
        assertEquals(82, MTEHatchOutputMEBase.alignToFlushSchedule(90, 0, PERIOD));
        // Back at tick 110, closer to 123: that slot is taken, so the next flush is at 164.
        assertEquals(123, MTEHatchOutputMEBase.alignToFlushSchedule(110, 0, PERIOD));
    }

    @Test
    void earlyFlushNearTheNextSlotTakesItsPlace() {
        // A recipe check flushed while the hatch still read tick 81; the scheduled flush is due at 82, later in that
        // same server tick. It must move to 123 instead of retrying the cache.
        assertEquals(82, MTEHatchOutputMEBase.alignToFlushSchedule(81, 41, PERIOD));
        assertEquals(82, MTEHatchOutputMEBase.alignToFlushSchedule(62, 41, PERIOD));
    }

    @Test
    void earlyFlushJustAfterASlotKeepsTheNextOne() {
        assertEquals(41, MTEHatchOutputMEBase.alignToFlushSchedule(50, 41, PERIOD));
        assertEquals(41, MTEHatchOutputMEBase.alignToFlushSchedule(41, 41, PERIOD));
    }

    @Test
    void nextFlushIsAtLeastHalfAPeriodAway() {
        for (long now = 41; now < 41 + 3 * PERIOD; now++) {
            long last = MTEHatchOutputMEBase.alignToFlushSchedule(now, 0, PERIOD);
            long gap = last + PERIOD - now;
            assertTrue(gap * 2 > PERIOD && gap <= PERIOD + PERIOD / 2, "gap " + gap + " at " + now);
        }
    }

    @Test
    void hatchesCatchingUpTogetherStaySpread() {
        // Every hatch is overdue when the grid powers up at tick 500; each must keep its own phase.
        for (int phase = 0; phase < PERIOD; phase++) {
            long last = MTEHatchOutputMEBase.alignToFlushSchedule(500, -phase, PERIOD);
            assertEquals(Math.floorMod(-phase, PERIOD), Math.floorMod(last, PERIOD));
        }
    }

    @Test
    void shorterIntervalDoesNotWaitOnAFutureSlot() {
        // 10-minute interval: a late flush at tick 20000 booked the slot at 24002. Switching to 2 s must not hold the
        // next flush until 24002 + 40.
        long oldPeriod = 12_001;
        long last = MTEHatchOutputMEBase.alignToFlushSchedule(20_000, 12_001, oldPeriod);
        assertEquals(24_002, last);
        long rebased = MTEHatchOutputMEBase.rebaseFutureFlushSlot(20_000, last, PERIOD);
        assertTrue(rebased <= 20_000 && rebased + PERIOD > 20_000, "rebased to " + rebased);
        assertEquals(Math.floorMod(last, PERIOD), Math.floorMod(rebased, PERIOD));
    }

    @Test
    void pastSlotIsLeftAloneOnIntervalChange() {
        assertEquals(41, MTEHatchOutputMEBase.rebaseFutureFlushSlot(50, 41, PERIOD));
        assertEquals(50, MTEHatchOutputMEBase.rebaseFutureFlushSlot(50, 50, PERIOD));
    }

    @Test
    void largestIntervalDoesNotOverflow() {
        long period = Integer.MAX_VALUE + 1L;
        long last = MTEHatchOutputMEBase.randomFlushPhase(0, Integer.MAX_VALUE, new XSTR(1));
        assertTrue(last <= 0 && last > -period);
        assertEquals(last, MTEHatchOutputMEBase.alignToFlushSchedule(last + period, last, period) - period);
    }
}
