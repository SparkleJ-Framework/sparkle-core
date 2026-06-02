package net.fokinatorr.sparkle.audio.impl.bufferprovider;

import net.fokinatorr.sparkle.audio.impl.SoundBuffer;
import net.fokinatorr.sparkle.audio.impl.StreamingSoundSource;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.util.NoSuchElementException;

/**
 * Provides sound buffers for a streaming sound source.
 * <p>Providers are expected to hold references to all buffers they ever create and close all of them in their
 * {@link #close()} method. Otherwise, memory leaks are likely to occur, since {@link StreamingSoundSource}
 * only does a best-effort attempt at closing the buffers.
 * @see StreamingSoundSource
 */
public interface SoundBufferProvider extends NonThrowingAutoCloseable {

    /**
     * Determines whether a sound source that uses this provider must loop. Returns {@code true} if so,
     * and {@code false} otherwise.
     * @return {@code true} if a sound source that uses this provider must loop, and {@code false} otherwise
     */
    boolean mustLoop();

    /**
     * Returns an iterator over this provider.
     * @return a new iterator instance
     */
    Iterator iterator();

    /**
     * Closes this provider, and any remaining sound buffers. The provider should not be usable after call to
     * this method. Calling this method more than once must not have any effect.
     */
    @Override
    void close();

    /**
     * An iterator over a {@link SoundBufferProvider}. It differs from {@link java.util.Iterator}
     * since it supports starting over and doesn't have a {@code remove()} operation.
     */
    interface Iterator {

        /**
         * Determines whether there are more buffers left in this iterator. Returns {@code true} if so,
         * and {@code false} otherwise. (In other words, returns {@code true} if the method
         * {@link #next()} would return normally, and {@code false} if that method
         * would throw an exception.)
         * @return {@code true} if has more buffers, and {@code false} otherwise
         */
        boolean hasNext();

        /**
         * Returns the next sound buffer, if any, otherwise throws a {@link NoSuchElementException}.
         * @return the next sound buffer
         * @throws NoSuchElementException if there are no more buffers left
         */
        SoundBuffer next();

        /**
         * Starts iterating from the beginning. More formally, sets the iterator's position
         * to the starting position.
         */
        void startOver();
    }
}
