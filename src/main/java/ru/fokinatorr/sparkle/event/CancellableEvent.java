package ru.fokinatorr.sparkle.event;

/**
 * Represents a cancellable event.
 */
public interface CancellableEvent extends Event {

    /**
     * {@return whether this event is cancelled} {@code false} means {@link #cancel()} haven't ever been called
     * on this event instance yet.
     */
    boolean isCancelled();

    /**
     * Cancels this event. After that, the {@link #isCancelled()} method should not return {@code false} for this
     * event instance ever again.
     */
    void cancel();
}
