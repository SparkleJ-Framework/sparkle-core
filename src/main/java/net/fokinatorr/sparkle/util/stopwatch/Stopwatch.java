package net.fokinatorr.sparkle.util.stopwatch;

import java.time.Instant;

/**
 * A stopwatch
 */
public interface Stopwatch extends Runnable {

    /**
     * Returns a timestamp representing the time this stopwatch was started, never null.
     * @return when this stopwatch was started
     * @throws IllegalStopwatchStateException if {@link #wasStarted()} returns {@code false}.
     */
    Instant startTime();

    /**
     * Returns how much time elapsed since the stopwatch started (in milliseconds).
     * If {@link #wasStarted()} returns {@code false}, returns {@code 0L}.
     * @return how much time elapsed since the stopwatch started
     */
    long timeElapsed();

    /**
     * Starts or resumes the stopwatch.
     * @throws IllegalStopwatchStateException if the stopwatch is already running.
     */
    @Override
    default void run() {
        start();
    }

    /**
     * Starts or resumes the stopwatch.
     * @throws IllegalStopwatchStateException if the stopwatch is already running.
     */
    void start();

    /**
     * Pauses the stopwatch. This method doesn't clear the stopwatch stats, unlike the {@link #stop()} method.
     * @throws IllegalStopwatchStateException if the stopwatch is not running.
     * @see State#RUNNING
     */
    void pause();

    /**
     * Stops the stopwatch and clear its stats.
     * @throws IllegalStopwatchStateException if the stopwatch is already stopped.
     */
    void stop();

    /**
     * Returns the state of this {@code Stopwatch}.
     * @return the state of this {@code Stopwatch}
     * @see State
     */
    State getState();

    /**
     * Stopwatch state
     * @see #getState()
     */
    enum State {

        /**
         * Stopwatch was just created and wasn't yet started. Needed for stopwatches that can be only run once.
         */
        NEW,

        /**
         * Stopwatch is running
         * @see #start()
         */
        RUNNING,

        /**
         * Stopwatch is paused (not running, but was started).
         * @see #pause()
         */
        PAUSED,

        /**
         * Stopwatch was stopped and is not running
         * @see #stop()
         */
        STOPPED
    }

    /**
     * Determines whether this stopwatch was started.
     * @return whether this stopwatch was started
     * @implNote This method returns true if
     * <pre>{@code getState() == State.RUNNING || getState() == State.PAUSED}</pre>
     * @see State#RUNNING
     * @see State#PAUSED
     */
    default boolean wasStarted() {
        State state = getState();
        return state == State.RUNNING || state == State.PAUSED;
    }
}
