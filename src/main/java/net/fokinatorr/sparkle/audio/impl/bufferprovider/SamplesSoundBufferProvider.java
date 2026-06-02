package net.fokinatorr.sparkle.audio.impl.bufferprovider;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.audio.impl.SoundBuffer;

import java.nio.ShortBuffer;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;

import static org.lwjgl.system.MemoryUtil.memAllocShort;
import static org.lwjgl.system.MemoryUtil.memDuplicate;

/**
 * A {@link SoundBufferProvider} that uses a PCM sample buffer as a sound buffer source.
 */
@Slf4j
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public final class SamplesSoundBufferProvider implements SoundBufferProvider {
    /**
     * The ALC context handle.
     */
    long alcContext; // pointer
    /**
     * The parsed PCM samples.
     */
    ShortBuffer samples;
    /**
     * The data format to use for creating sound buffers.
     */
    SoundBuffer.DataFormat dataFormat;
    /**
     * The frequency of the PCm data, in Hz, to use for creating sound buffers.
     */
    int frequency;
    /**
     * The maximal buffer size.
     */
    int bufferSize;
    /**
     * Whether a sound source that uses this provider must loop.
     */
    boolean mustLoop;
    /**
     * The sound buffer cache.
     */
    List<SoundBuffer> cache = new LinkedList<>();
    @NonFinal boolean closed = false;

    /**
     * {@inheritDoc}
     *
     * @return {@inheritDoc}
     */
    @Override
    public Iterator iterator() {
        if (closed) {
            throw new IllegalStateException("Provider is closed");
        }
        fillCacheIfNeeded();
        return new StandardJavaProviderIterator(cache);
    }

    private void fillCacheIfNeeded() {
        if (cache.isEmpty()) {
            ShortBuffer samples = memDuplicate(this.samples).rewind();
            ListIterator<SoundBuffer> itr = cache.listIterator();
            while (samples.hasRemaining()) {
                ShortBuffer segment = memAllocShort(bufferSize);
                while (segment.hasRemaining() && samples.hasRemaining()) {
                    segment.put(samples.get());
                }
                itr.add(new SoundBuffer(
                        alcContext,
                        segment.flip(),
                        dataFormat,
                        frequency
                ));
            }
        }
        log.debug("Buffer count: {}", cache.size());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() {
        if (!closed) {
            if (!cache.isEmpty()) {
                cache.forEach(SoundBuffer::close);
                cache.clear();
            }
            closed = true;
        }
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
