package net.fokinatorr.sparkle.util;

/**
 * An {@link AutoCloseable} that doesn't throw checked exceptions in its {@link #close()} method.
 */
public interface NonThrowingAutoCloseable extends AutoCloseable {

    /**
     * {@inheritDoc} This method is not expected to throw any checked exceptions.
     */
    @Override
    void close();
}
