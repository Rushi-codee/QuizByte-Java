package com.example.quizbyte.ui.quiz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TimerStateTest {

    private static final class FakeClock implements TimerState.Clock {
        long nowMs = 1_000L;

        @Override
        public long elapsedRealtime() {
            return nowMs;
        }
    }

    @Test
    public void countsDownAndExpires() {
        FakeClock clock = new FakeClock();
        TimerState timer = new TimerState(clock);
        timer.start(15);

        assertEquals(15, timer.getRemainingSeconds());
        assertFalse(timer.checkExpired());

        clock.nowMs += 5_000L;
        assertEquals(10, timer.getRemainingSeconds());
        assertFalse(timer.checkExpired());

        clock.nowMs += 10_000L;
        assertEquals(0, timer.getRemainingSeconds());
        assertTrue(timer.checkExpired());
    }

    @Test
    public void pauseAndResumePreserveRemainingTime() {
        FakeClock clock = new FakeClock();
        TimerState timer = new TimerState(clock);
        timer.start(10);

        clock.nowMs += 4_000L;
        timer.pause();
        assertFalse(timer.isRunning());
        assertEquals(6, timer.getRemainingSeconds());

        // Time passes while paused; remaining should not drop
        clock.nowMs += 20_000L;
        assertEquals(6, timer.getRemainingSeconds());

        timer.resume();
        assertTrue(timer.isRunning());
        clock.nowMs += 2_000L;
        assertEquals(4, timer.getRemainingSeconds());
    }

    @Test
    public void stopStopsTimer() {
        FakeClock clock = new FakeClock();
        TimerState timer = new TimerState(clock);
        timer.start(10);

        clock.nowMs += 3_000L;
        timer.stop();
        assertFalse(timer.isRunning());
        assertFalse(timer.checkExpired());
    }

    @Test
    public void recreateWithStoredEndTimePreservesRemaining() {
        FakeClock clock = new FakeClock();
        TimerState original = new TimerState(clock);
        original.start(15);
        long savedEndTime = original.getEndTimeMs();

        clock.nowMs += 7_000L;
        TimerState restored = new TimerState(clock);
        restored.restoreFromEndTime(savedEndTime, 15);

        assertTrue(restored.isRunning());
        assertEquals(8, restored.getRemainingSeconds());
    }
}
