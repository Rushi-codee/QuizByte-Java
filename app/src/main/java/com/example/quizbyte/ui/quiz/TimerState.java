package com.example.quizbyte.ui.quiz;

public class TimerState {

    public interface Clock {
        long elapsedRealtime();
    }

    private final Clock clock;
    private long durationMs;
    private long endTimeMs;
    private long pausedRemainingMs;
    private boolean running;
    private boolean expired;

    public TimerState(Clock clock) {
        this.clock = clock;
    }

    public void start(int durationSeconds) {
        this.durationMs = Math.max(0, durationSeconds) * 1000L;
        this.endTimeMs = clock.elapsedRealtime() + this.durationMs;
        this.pausedRemainingMs = 0L;
        this.running = true;
        this.expired = false;
    }

    public void restoreFromEndTime(long savedEndTimeMs, int durationSeconds) {
        this.durationMs = Math.max(0, durationSeconds) * 1000L;
        this.endTimeMs = savedEndTimeMs;
        this.pausedRemainingMs = 0L;
        long remaining = Math.max(0L, savedEndTimeMs - clock.elapsedRealtime());
        if (remaining <= 0L) {
            this.running = false;
            this.expired = true;
        } else {
            this.running = true;
            this.expired = false;
        }
    }

    public void pause() {
        if (!running || expired) {
            return;
        }
        pausedRemainingMs = Math.max(0L, endTimeMs - clock.elapsedRealtime());
        running = false;
    }

    public void resume() {
        if (running || expired || pausedRemainingMs <= 0L) {
            return;
        }
        endTimeMs = clock.elapsedRealtime() + pausedRemainingMs;
        pausedRemainingMs = 0L;
        running = true;
    }

    public void stop() {
        running = false;
        pausedRemainingMs = 0L;
    }

    public long getEndTimeMs() {
        return endTimeMs;
    }

    public long getRemainingMs() {
        if (expired) {
            return 0L;
        }
        if (running) {
            return Math.max(0L, endTimeMs - clock.elapsedRealtime());
        }
        return pausedRemainingMs;
    }

    public int getRemainingSeconds() {
        return (int) Math.ceil(getRemainingMs() / 1000.0);
    }

    public boolean checkExpired() {
        if (expired) {
            return true;
        }
        if (running && getRemainingMs() <= 0L) {
            running = false;
            expired = true;
            return true;
        }
        return false;
    }

    public boolean isWarning(int warningThresholdSeconds) {
        return getRemainingSeconds() <= warningThresholdSeconds;
    }

    public boolean isRunning() {
        return running;
    }
}
