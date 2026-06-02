package net.fokinatorr.sparkle.audio.impl;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import net.fokinatorr.sparkle.audio.impl.bufferprovider.IterableSoundBufferProvider;
import net.fokinatorr.sparkle.audio.impl.bufferprovider.SamplesSoundBufferProvider;
import net.fokinatorr.sparkle.audio.impl.bufferprovider.SoundBufferProvider;

import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Stream;

import static org.lwjgl.openal.ALC10.alcMakeContextCurrent;
import static net.fokinatorr.lwjgl.util.openal.AL10errchk.*;
import static org.lwjgl.system.MemoryUtil.memAllocInt;
import static net.fokinatorr.sparkle.util.BufferUtils.*;

/**
 * Manages a streaming OpenAL sound source. The buffers should be queued.
 * <p>Buffers are taken from a {@link SoundBufferProvider} instance supplied in constructor. There are ready-to-use implementations,
 * see below reference links; to create your own implementation, refer to {@code SoundBufferProvider}'s Javadoc.</p>
 *
 * @see SoundBufferProvider
 * @see IterableSoundBufferProvider
 * @see SamplesSoundBufferProvider
 */
@SuppressWarnings("UnusedReturnValue")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StreamingSoundSource extends BaseSoundSource<StreamingSoundSource> {

    /**
     * How much ticks to wait before updating the queue.
     */
    private static final int WAIT_BEFORE_UPDATE_TICKS = 25;
    private static final int UPDATE_BUFFER_COUNT = 3;

    final Int2ObjectMap<SoundBuffer> bufferQueue = new Int2ObjectLinkedOpenHashMap<>();
    final SoundBufferProvider provider;
    final SoundBufferProvider.Iterator bufferItr;
    final int enqueueStart;
    int requeueWaitTicks = WAIT_BEFORE_UPDATE_TICKS;
    boolean open = true;

    /**
     * Creates a new {@code SoundSource} with the given sound buffers enqueued.
     *
     * @param provider the provider to use for getting buffers
     * @throws NullPointerException if the given buffer array is {@code null}
     */
    public StreamingSoundSource(long alcContext, SoundBufferProvider provider, int enqueueStart) {
        alcMakeContextCurrent(alcContext);
        super(alcContext, alGenSources());
        this.provider = provider;
        this.bufferItr = provider.iterator();
        this.enqueueStart = enqueueStart;
        //noinspection resource
        enqueueBuffers(
                Stream.generate(this::nextBuffer)
                        .limit(enqueueStart)
                        .toArray(SoundBuffer[]::new)
        );
    }

    /**
     * Enqueues the given sound buffers to this sound source.
     *
     * @param queue the buffers to enqueue; {@code null} elements are ignored
     * @return this sound source
     * @throws NullPointerException if the given buffer array is {@code null}
     */
    private StreamingSoundSource enqueueBuffers(SoundBuffer... queue) {
        queue = Arrays.stream(queue)
                .filter(Objects::nonNull)
                .toArray(SoundBuffer[]::new);
        if (queue.length > 0) {
            alcMakeContextCurrent(alcContext);
            alSourceQueueBuffers(sourceId,
                    Arrays.stream(queue)
                            .peek(buf -> bufferQueue.put(buf.getBufferId(), buf))
                            .mapToInt(SoundBuffer::getBufferId)
                            .toArray()
            );
        }
        return this;
    }

    /**
     * Dequeues the given count of buffers from this sound source.
     *
     * @param count the count of buffers to dequeue
     * @return an array of dequeued buffers of the specified size
     * @throws NegativeArraySizeException if the count is negative
     */
    private SoundBuffer[] dequeueBuffers(int count) {
        IntBuffer bufferIds = memAllocInt(count);
        try (var _ = freeing(bufferIds)) {
            alcMakeContextCurrent(alcContext);
            alSourceUnqueueBuffers(sourceId, bufferIds);
            return stream(bufferIds)
                    .mapToObj(bufferQueue::remove)
                    .toArray(SoundBuffer[]::new);
        }
    }

    /**
     * Destroys this sound source, i.e. releases all associated resources. The sound source can
     * not be used after calling this method. Calling this method more than once does not have any effect.
     */
    @Override
    public void close() {
        if (open) {
            alcMakeContextCurrent(alcContext);
            stop();
            try {
                dequeueBuffers(alGetSourcei(sourceId, AL_BUFFERS_QUEUED));
                provider.close();
                alDeleteSources(sourceId);
            } finally {
                try {
                    bufferQueue.values().forEach(SoundBuffer::close);
                    bufferQueue.clear();
                } finally {
                    open = false;
                }
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void rewind() {
        super.rewind();
        // clear the queue
        dequeueBuffers(alGetSourcei(sourceId, AL_BUFFERS_QUEUED));
        requeueWaitTicks = WAIT_BEFORE_UPDATE_TICKS;
        bufferItr.startOver();
        //noinspection resource
        enqueueBuffers(
                Stream.generate(() -> bufferItr.hasNext() ? bufferItr.next() : null)
                        .limit(enqueueStart)
                        .toArray(SoundBuffer[]::new)
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void tick() {
        super.tick();
        if (--requeueWaitTicks <= 0) {
            alcMakeContextCurrent(alcContext);
            requeueWaitTicks = WAIT_BEFORE_UPDATE_TICKS;
            dequeueBuffers(alGetSourcei(sourceId, AL_BUFFERS_PROCESSED));
            //noinspection resource
            enqueueBuffers(Stream.generate(this::nextBuffer)
                    .limit(UPDATE_BUFFER_COUNT)
                    .toArray(SoundBuffer[]::new)
            );
        }
    }

    // null indicates no more buffers must be queued
    private SoundBuffer nextBuffer() {
        if (bufferItr.hasNext()) {
            return bufferItr.next();
        }
        if (provider.mustLoop()) {
            bufferItr.startOver();
            if (bufferItr.hasNext()) {
                return bufferItr.next();
            }
        }
        return null;
    }

    /**
     * {@inheritDoc}
     *
     * @return {@inheritDoc}
     */
    @Override
    protected StreamingSoundSource self() {
        return this;
    }
}
