package net.fokinatorr.sparkle.audio.impl.io;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.lwjgl.system.MemoryUtil;
import net.fokinatorr.sparkle.audio.impl.SoundBuffer;
import net.fokinatorr.sparkle.audio.impl.bufferprovider.SamplesSoundBufferProvider;
import net.fokinatorr.sparkle.audio.impl.bufferprovider.SoundBufferProvider;
import net.fokinatorr.sparkle.audio.io.ParsedSound;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.nio.Buffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static org.lwjgl.system.MemoryUtil.memAllocShort;
import static org.lwjgl.system.MemoryUtil.memFree;

/**
 * An intermediate representation of a loaded sound (in PCM) which is ready to be converted into any of:
 * <ul>
 *     <li>a stand-alone {@link SoundBuffer};</li>
 *     <li>a list of {@link SoundBuffer}s;</li>
 *     <li>a {@link SoundBufferProvider} that generates buffers from the loaded data.</li>
 * </ul>
 */
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE) // private final
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
@Getter
public class ParsedSoundImpl implements NonThrowingAutoCloseable {

    /**
     * The ALC context handle.
     */
    long alcContext; // pointer
    /**
     * The raw sound data samples.
     */
    @NonNull
    ShortBuffer pcmData;
    /**
     * Whether to explicitly free the {@link #pcmData} buffer. Must be {@code true}
     * for buffers allocated using {@link MemoryUtil}, and {@code false} for buffers
     * allocated with standard Java API (static allocator methods in the {@link Buffer} classes).
     */
    @Getter(AccessLevel.NONE)
    boolean freePcmData;
    /**
     * The data format to use for creating sound buffers.
     */
    @NonNull
    SoundBuffer.DataFormat dataFormat;
    /**
     * The frequency (in Hz) to use for creating sound buffers.
     */
    int frequency;
    @NonFinal
    boolean closed = false;

    /**
     * Converts a {@link ParsedSound} record to a {@code ParsedSoundImpl} instance.
     * @param alcContext the ALC context handle
     * @param ps the source object
     * @return a new {@code ParsedSoundImpl} instance
     */
    public static ParsedSoundImpl fromPublicAPI(long alcContext, ParsedSound ps) {
        Objects.requireNonNull(ps, "source object");
        SoundBuffer.DataFormat format = switch (ps.dataFormat()) {
            case MONO_8BIT -> SoundBuffer.DataFormat.MONO_8BIT;
            case MONO_16BIT -> SoundBuffer.DataFormat.MONO_16BIT;
            case STEREO_8BIT -> SoundBuffer.DataFormat.STEREO_8BIT;
            case STEREO_16BIT -> SoundBuffer.DataFormat.STEREO_16BIT;
        };
        return new ParsedSoundImpl(
                alcContext,
                ps.pcm(),
                ps.freePcm(),
                format,
                ps.frequency()
        );
    }


    // Sound buffer creation

    /**
     * Creates and returns a stand-alone {@link SoundBuffer} from this instance.
     * The data buffer is cloned, so the created buffer will be independent of this instance.
     *
     * @return a stand-alone {@link SoundBuffer} from this parsed sound
     */
    public SoundBuffer createStandAloneBuffer() {
        ShortBuffer orig = getPcmData();
        ShortBuffer clone = memAllocShort(orig.remaining())
                .put(orig)
                .flip();
        return new SoundBuffer(alcContext, clone, dataFormat, frequency);
    }


    /**
     * Creates and returns a list of {@link SoundBuffer}s from this instance, given
     * the maximal buffer count. The returned list will have at most the given count of sound buffers.
     * The data buffer is cloned, so the created buffers will be independent of this instance.
     *
     * @param maxBufferCount the maximal buffer count, must be positive
     * @return a list of sound buffers from this parsed sound
     */
    public List<SoundBuffer> createBuffersByCount(int maxBufferCount) {
        ShortBuffer pcm = getPcmData();
        if (maxBufferCount <= 0) {
            throw new IllegalArgumentException("Buffer count must be positive, found:" + maxBufferCount);
        }
        List<SoundBuffer> result = new ArrayList<>(maxBufferCount);
        fillList(
                result, pcm,
                maxBufferCount,
                (int) Math.ceil((double) pcm.remaining() / maxBufferCount) * channels()
        );
        return Collections.unmodifiableList(result);
    }

    /**
     * Creates and returns a list of {@link SoundBuffer}s from this instance, given
     * the maximal buffer size. Every sound buffer in the returned list will have at most the given count of samples multiplied
     * by the {@link #channels() channel count}.
     * The data buffer is cloned, so the created buffers will be independent of this instance.
     *
     * @param maxBufferSize the maximal buffer size for each buffer (will be multiplied by the channel count),
     *                      must be positive
     * @return a list of sound buffers from this parsed sound
     */
    public List<SoundBuffer> createBuffersBySize(int maxBufferSize) {
        ShortBuffer pcm = getPcmData();
        if (maxBufferSize <= 0) {
            throw new IllegalArgumentException("Buffer size must be positive, found:" + maxBufferSize);
        }
        int maxBufferCount = (int) Math.ceil((double) pcm.remaining() / maxBufferSize / channels());
        List<SoundBuffer> result = new ArrayList<>(maxBufferCount);
        fillList(
                result, pcm,
                maxBufferCount,
                maxBufferSize * channels()
        );
        return Collections.unmodifiableList(result);
    }

    /**
     * Shared logic for {@link #createBuffersByCount} and {@link #createBuffersBySize}.
     *
     * @param list    the list to fill
     * @param pcmData the copied PCM data buffer
     */
    private void fillList(List<? super SoundBuffer> list, ShortBuffer pcmData, int bufferCount, int bufferSize) {
        for (int i = 0; i < bufferCount; i++) {
            ShortBuffer buf = memAllocShort(bufferSize);
            while (buf.hasRemaining() && pcmData.hasRemaining()) {
                buf.put(pcmData.get());
            }
            if (!pcmData.hasRemaining()) {
                break;
            }
            list.add(new SoundBuffer(
                    alcContext,
                    buf.flip(),
                    dataFormat,
                    frequency
            ));
        }
    }

    /**
     * Creates and returns a {@link SoundBufferProvider} from this instance, given the maximal buffer size,
     * and whether the provider should loop. Each buffer emitted by the provider will have at most the given
     * count of samples multiplied by the {@link #channels() channel count}.
     * @param maxBufferSize the maximal buffer size
     * @param mustLoop whether the provider must loop
     * @return a new {@link SoundBufferProvider} from this parsed sound
     */
    public SoundBufferProvider createProvider(int maxBufferSize, boolean mustLoop) {
        return new SamplesSoundBufferProvider(
                alcContext,
                getPcmData(),
                dataFormat,
                frequency,
                maxBufferSize * channels(),
                mustLoop
        );
    }

    // Info

    /**
     * Returns the underlying PCM data buffer.
     *
     * @return the PCM data
     */
    public ShortBuffer getPcmData() {
        return pcmData.asReadOnlyBuffer().rewind();
    }

    /**
     * Returns the total sound length, in samples.
     *
     * @return the sound length
     */
    public int length() {
        return pcmData.remaining() / channels();
    }

    /**
     * Returns the channel count of this sound.
     *
     * @return the channel count
     */
    public int channels() {
        return switch (dataFormat) {
            case MONO_8BIT, MONO_16BIT -> 1;
            case STEREO_8BIT, STEREO_16BIT -> 2;
        };
    }

    // AutoCloseable

    /**
     * Releases all associated resources of this instance. The instance cannot be used
     * to create buffers after call to this method. Calling this method more than once has
     * no effect.
     */
    @Override
    public void close() {
        if (!closed) {
            if (freePcmData) {
                memFree(pcmData);
            }
            closed = true;
        }
    }
}
