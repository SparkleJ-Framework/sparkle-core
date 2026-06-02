package net.fokinatorr.sparkle.audio.impl;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.nio.ShortBuffer;
import java.util.Objects;

import static org.lwjgl.openal.ALC10.alcMakeContextCurrent;
import static net.fokinatorr.lwjgl.util.openal.AL10errchk.*;
import static org.lwjgl.system.MemoryUtil.*;

/**
 * Manages an OpenAL sound buffer.
 */
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SoundBuffer implements NonThrowingAutoCloseable {

    /**
     * The OpenAL context handle.
     */
    @Getter
    long alcContext;
    /**
     * The OpenAL buffer ID.
     */
    @Getter
    int bufferId;
    ShortBuffer pcm;

    @NonFinal
    volatile boolean open;

    /**
     * Creates a new {@code SoundBuffer}.
     * @param pcmData the raw PCM data
     * @param format the buffer data format
     * @param frequency the data frequency, in Hz
     * @throws NullPointerException if any argument is {@code null}
     */
    public SoundBuffer(long alcContext, ShortBuffer pcmData, DataFormat format, int frequency) {
        alcMakeContextCurrent(alcContext);
        this.alcContext = alcContext;
        this.bufferId = alGenBuffers();
        this.pcm = memDuplicate(Objects.requireNonNull(pcmData, "PCM data"));
        alBufferData(
                bufferId,
                Objects.requireNonNull(format, "format").getOpenALFormat(),
                this.pcm,
                frequency
        );
        open = true;
    }

    /**
     * Returns the raw PCM data associated with this sound buffer. The returned buffer is read-only.
     * @return the raw PCM data
     */
    public ShortBuffer getPCMData() {
        return pcm.asReadOnlyBuffer().rewind();
    }

    /**
     * Destroys this sound buffer and releases all associated resources. The sound buffer can
     * not be used after calling this method. Calling this method more than once does not have any effect.
     */
    @Override
    public void close() {
        if (open) {
            alcMakeContextCurrent(alcContext);
            try {
                alDeleteBuffers(bufferId);
            } finally {
                memFree(pcm);
                open = false;
            }
        }
    }

    /**
     * The data format of a sound buffer.
     */
    @Getter
    @RequiredArgsConstructor
    @FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
    public enum DataFormat {
        MONO_8BIT(AL_FORMAT_MONO8),
        MONO_16BIT(AL_FORMAT_MONO16),
        STEREO_8BIT(AL_FORMAT_STEREO8),
        STEREO_16BIT(AL_FORMAT_STEREO16);

        /**
         * The corresponding OpenAL format value.
         */
        int openALFormat;

        /**
         * Returns a {@code DataFormat} with the given OpenAL format.
         * @param openALFormat the OpenAL format value
         * @return the corresponding {@code DataFormat}
         * @throws IllegalArgumentException if there is no such OpenAL format
         */
        public static DataFormat valueOf(int openALFormat) {
            return switch (openALFormat) {
                case AL_FORMAT_MONO8 -> MONO_8BIT;
                case AL_FORMAT_STEREO8 -> STEREO_8BIT;
                case AL_FORMAT_MONO16 -> MONO_16BIT;
                case AL_FORMAT_STEREO16 -> STEREO_16BIT;
                default -> throw new IllegalArgumentException("Unknown OpenAL data format: " + openALFormat);
            };
        }
    }
}
