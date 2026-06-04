package net.fokinatorr.sparkle.util.stopwatch;

/**
 * Base implementation of {@link Stopwatch} interface.
 */
public abstract class AbstractStopwatch implements Stopwatch {

    /**
     * State of this stopwatch
     */
    protected State state;

    /**
     * Constructor for subclasses to call.
     */
    protected AbstractStopwatch() {
        state = State.NEW;
    }

    /**
     * {@inheritDoc}
     * @throws IllegalStopwatchStateException {@inheritDoc}
     * @implNote This is just a base implementation. Always override this method and call superclass method.
     */
    @Override
    public void start() {
        if (state == State.RUNNING)
            throw new IllegalStopwatchStateException("Stopwatch is already running", State.RUNNING, null);
        state = State.RUNNING;
    }

    /**
     * {@inheritDoc}
     * @throws IllegalStopwatchStateException {@inheritDoc}
     * @implNote This is just a base implementation. Always override this method and call superclass method.
     */
    @Override
    public void pause() {
        if (state != State.RUNNING)
            throw new IllegalStopwatchStateException("Stopwatch is not running", state, State.PAUSED);
        state = State.PAUSED;
    }

    /**
     * {@inheritDoc}
     * @throws IllegalStopwatchStateException {@inheritDoc}
     * @implNote This is just a base implementation. Always override this method and call superclass method.
     */
    @Override
    public void stop() {
        if (state == State.STOPPED)
            throw new IllegalStopwatchStateException("Stopwatch is already stopped", State.STOPPED, null);
        state = State.STOPPED;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     * @see State
     */
    @Override
    public State getState() {
        return state;
    }


    /**
     * Returns a string representation of this {@code Stopwatch}.
     * @return a string representation of this {@code Stopwatch}.
     * @implNote By default, this method returns:
     * <pre>{@code getState() + " " + String.format("%02d:%02d:%02d.%03d", timeElapsed() / 3600000, timeElapsed() / 60000 % 60, timeElapsed() / 1000 % 3600, timeElapsed() % 1000)}</pre>
     */
    public String toString() {
        long timeElapsed = timeElapsed();
        long timeElapsedSeconds = timeElapsed / 1000;
        return getState() + " "
                + String.format("%02d:%02d:%02d.%03d", timeElapsedSeconds / 3600, timeElapsedSeconds / 60 % 60,
                timeElapsedSeconds % 60, timeElapsed % 1000);
    }
}
