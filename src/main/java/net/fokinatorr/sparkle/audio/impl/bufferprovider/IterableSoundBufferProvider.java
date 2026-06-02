package net.fokinatorr.sparkle.audio.impl.bufferprovider;

import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.audio.impl.SoundBuffer;

/**
 * A {@link SoundBufferProvider} backed by an {@link Iterable}.
 */
@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public final class IterableSoundBufferProvider implements SoundBufferProvider {
    @NonNull Iterable<SoundBuffer> iterable;
    final boolean mustLoop;
    boolean closed = false;

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public Iterator iterator() {
        if (closed) {
            throw new IllegalStateException("The provider is closed");
        }
        return new StandardJavaProviderIterator(iterable);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() {
        if (!closed) {
            iterable.forEach(SoundBuffer::close);
            closed = true;
        }
    }

    /**
     * Returns the backing iterable.
     * @return the iterable
     */
    public Iterable<SoundBuffer> getIterable() {
        if (closed) {
            throw new IllegalStateException("The provider is closed");
        }
        return iterable;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean mustLoop() {
        return mustLoop;
    }

}
