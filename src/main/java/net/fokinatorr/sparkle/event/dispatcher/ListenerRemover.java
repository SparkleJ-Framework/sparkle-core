package net.fokinatorr.sparkle.event.dispatcher;

import java.util.Objects;

/**
 * An object that knows how to remove a listener from a dispatcher. Extends {@link Runnable} for
 * convenience.
 */
@FunctionalInterface
public interface ListenerRemover extends Runnable {

    /**
     * Removes the listener from the dispatcher. If the listener is already removed, will not have any effect.
     */
    void remove();

    /**
     * {@inheritDoc} Equivalent to {@link #remove()}.
     */
    @Override
    default void run() {
        remove();
    }

    /**
     * Returns a new {@code ListenerRemover} that firstly calls the {@link #remove()} method
     * of this {@code ListenerRemover}, then the {@link #remove()} method of the given one.
     * @param other the {@code ListenerRemover} to call after this one
     * @throws NullPointerException if the given {@code ListenerRemover} is {@code null}
     * @return a new composed {@code ListenerRemover}
     */
    default ListenerRemover andThen(ListenerRemover other) {
        Objects.requireNonNull(other, "other");
        return () -> {
            try {
                remove();
            } finally {
                other.remove();
            }
        };
    }
}
