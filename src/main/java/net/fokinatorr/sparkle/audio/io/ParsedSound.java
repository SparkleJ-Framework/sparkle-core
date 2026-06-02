package net.fokinatorr.sparkle.audio.io;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.lwjgl.system.MemoryUtil;

import java.nio.ShortBuffer;
import java.util.Objects;

import static lombok.AccessLevel.PRIVATE;

/**
 * A sound parsed to PCM.
 * @param pcm the PCM data samples
 * @param freePcm whether {@code pcm} was allocated using {@link MemoryUtil}'s methods and must be explicitly freed
 *                (handling of this flag is implemented internally)
 * @param dataFormat the audio's data format (channel count and sample size)
 * @param frequency the frequency (samples per second) of the sound
 * @see SoundDecoder
 */
public record ParsedSound(ShortBuffer pcm, boolean freePcm, DataFormat dataFormat, int frequency) {
    /**
     * Creates a new {@code ParsedSound}.
     * @throws NullPointerException if any argument is {@code null}
     * @see ParsedSound Parameters' descriptions
     */
    public ParsedSound {
        pcm = Objects.requireNonNull(pcm, "PCM data").asReadOnlyBuffer().rewind();
        Objects.requireNonNull(dataFormat, "data format");
    }

    /**
     * Supported data formats of a PCM sound.
     */
    @Getter
    @RequiredArgsConstructor
    @FieldDefaults(makeFinal = true, level = PRIVATE)
    public enum DataFormat {
        MONO_8BIT(1, 1),
        MONO_16BIT(1, 2),
        STEREO_8BIT(2, 1),
        STEREO_16BIT(2, 2);

        /**
         * The channel count.
         */
        int channels;

        /**
         * The sample size in bytes.
         */
        int sampleSize;
        /**
         * Attempts to find an appropriate instance for given parameters.
         * @param channels the channel count
         * @param sampleSize the sample size in bytes
         * @return a data format with the given characteristics, if any
         * @throws IllegalArgumentException if there is no respective instance found
         */
        public static DataFormat valueOf(int channels, int sampleSize) {
            Int2ObjectMap<DataFormat> bySampleSize = ValueOfMapHolder.MAP.get(channels);
            if (bySampleSize == null) {
                throw new IllegalArgumentException("Unexpected channel count: " + channels);
            }
            DataFormat result = bySampleSize.get(sampleSize);
            if (result == null) {
                throw new IllegalArgumentException("Unexpected sample size: " + sampleSize);
            }
            return result;
        }

    }

    /**
     * Holds the properties-to-instance map. Declared in a separate class for lazy initialization.
     */
    private static final class ValueOfMapHolder {
        static final Int2ObjectMap<Int2ObjectMap<DataFormat>> MAP = new Int2ObjectOpenHashMap<>();

        static {
            for (DataFormat format : DataFormat.values()) {
                MAP.computeIfAbsent(format.channels, _ -> new Int2ObjectOpenHashMap<>()).putIfAbsent(format.sampleSize, format);
            }
        }
    }
}