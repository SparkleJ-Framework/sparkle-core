package net.fokinatorr.sparkle.util.stopwatch;

import java.time.Instant;

/**
 * A {@link Stopwatch} that uses {@link Instant} timestamp calculations
 */
public class InstantStopwatch extends AbstractStopwatch implements Stopwatch {

    // some private fields
    private Instant startTime = null;
    private Instant startTimeOfBeingPaused = null;

    private long offsetMillis = 0L;

    /**
     * Constructs a new {@code InstantStopwatch}.
     */
    public InstantStopwatch() {
        super();
    }

    /**
     * {@inheritDoc}
     * @throws IllegalStopwatchStateException {@inheritDoc}
     */
    @Override
    public void start() {
        super.start();
        if (startTime == null) { // it's started
            startTime = Instant.now();
        } else { // it's resumed
            offsetMillis = Instant.now().toEpochMilli() - startTimeOfBeingPaused.toEpochMilli();
            startTimeOfBeingPaused = null;
        }
    }

    /**
     * {@inheritDoc}
     * @throws IllegalStopwatchStateException {@inheritDoc}
     */
    @Override
    public void pause() {
        super.pause();
        startTimeOfBeingPaused = Instant.now();
    }

    /**
     * {@inheritDoc}
     * @throws IllegalStopwatchStateException {@inheritDoc}
     */
    @Override
    public void stop() {
        super.stop();
        startTime = null;
        startTimeOfBeingPaused = null;
    }

    /**
     * {@inheritDoc}
     * @throws IllegalStopwatchStateException {@inheritDoc}
     */
    @Override
    public Instant startTime() {
        throwExceptionIfNotStarted();
        return startTime;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public long timeElapsed() {
        if (!wasStarted()) return 0L;
        long currentEpochMilli = Instant.now().toEpochMilli();
        if (state == State.PAUSED)
            offsetMillis = currentEpochMilli - startTimeOfBeingPaused.toEpochMilli();
        return currentEpochMilli - startTime.toEpochMilli() - offsetMillis;
    }

    // Throw an exception if wasStarted() returns false
    private void throwExceptionIfNotStarted() {
        if (!wasStarted())
            throw new IllegalStopwatchStateException("Stopwatch was not started", state, null);
    }
}
