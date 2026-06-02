package net.fokinatorr.sparkle.event;

/**
 * This class provides the functionality of a cancellable event.
 */
public abstract class AbstractCancellableEvent implements CancellableEvent {

    /**
     * The "cancelled" flag. Declared {@code private} to prevent unauthorized changes; should only be modified with
     * {@link CancellableEvent}'s API.
     */
    private boolean cancelled;

    /**
     * Constructor for subclasses to call.
     */
    protected AbstractCancellableEvent() {
        cancelled = false;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void cancel() {
        cancelled = true;
    }
}
