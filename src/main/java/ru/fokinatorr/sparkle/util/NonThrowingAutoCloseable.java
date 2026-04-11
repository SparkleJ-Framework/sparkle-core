package ru.fokinatorr.sparkle.util;

/**
 * An {@link AutoCloseable} that doesn't throw checked exceptions in its {@link #close()} method.
 * This interface can be also converted into {@link Runnable} for convenience.
 */
public interface NonThrowingAutoCloseable extends AutoCloseable {

    /**
     * {@inheritDoc} This method is not expected to throw any checked exceptions.
     */
    @Override
    void close();

    /**
     * Creates and returns a {@link Runnable} which closes this object when run.
     */
    default Runnable asRunnable() {
        return this::close;
    }
}
