package net.fokinatorr.sparkle.audio.impl.bufferprovider;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.audio.impl.SoundBuffer;

import java.util.Iterator;

/**
 * A {@link SoundBufferProvider.Iterator} that uses the standard Java {@link Iterable}
 * and {@link java.util.Iterator Iterator} API.
 */
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public final class StandardJavaProviderIterator implements SoundBufferProvider.Iterator {

    final Iterable<? extends SoundBuffer> iterable;
    Iterator<? extends SoundBuffer> iterator;

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean hasNext() {
        return getIterator().hasNext();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public SoundBuffer next() {
        return getIterator().next();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void startOver() {
        iterator = null; // Will be lazily recomputed when needed
    }

    /**
     * Returns the iterator, creating it if necessary.
     * @return the backing iterator
     */
    private synchronized Iterator<? extends SoundBuffer> getIterator() {
        if (iterator == null) {
            iterator = iterable.iterator();
        }
        return iterator;
    }
}
