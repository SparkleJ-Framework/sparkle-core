package ru.fokinatorr.sparkle.audio.impl.io;

import org.lwjgl.stb.STBVorbisInfo;
import ru.fokinatorr.sparkle.audio.impl.SoundBuffer;
import ru.fokinatorr.sparkle.audio.io.ParsedSound;
import ru.fokinatorr.sparkle.audio.io.SoundDecoder;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Set;

import static org.lwjgl.stb.STBVorbis.*;
import static org.lwjgl.system.MemoryUtil.*;

/**
 * A sound decoder that reads and parses Ogg Vorbis sounds into {@link ParsedSoundImpl ParsedSounds}. Uses
 * libstb for decoding.
 *
 * @see SoundDecoder
 * @see org.lwjgl.stb.STBVorbis
 */
public enum VorbisSoundDecoder implements SoundDecoder {
    INSTANCE;

    /**
     * Attempts to read an Ogg Vorbis sound from file represented by the given path into a {@link ParsedSoundImpl}.
     *
     * @param path {@inheritDoc}
     * @return {@inheritDoc}
     * @throws NullPointerException {@inheritDoc}
     * @throws IOException          {@inheritDoc}
     */
    @Override
    public ParsedSound parseFile(Path path) throws IOException {
        pathCheck(path);
        try (STBVorbisInfo info = STBVorbisInfo.malloc()) {
            return doParse(info, createVorbisDecoder(path) /*pointer*/);
        }
    }

    /**
     * Attempts to read an Ogg Vorbis sound from memory represented by the given path into a {@link ParsedSoundImpl}.
     * The caller <b>must ensure</b> that the buffer is properly prepared for reading.
     *
     * @param bb {@inheritDoc}
     * @return {@inheritDoc}
     * @throws NullPointerException {@inheritDoc}
     * @throws IOException          {@inheritDoc}
     */
    @Override
    public ParsedSound parseBytes(ByteBuffer bb) throws IOException {
        Objects.requireNonNull(bb, "byte buffer");
        try (STBVorbisInfo info = STBVorbisInfo.malloc()) {
            return doParse(info, createVorbisDecoder(bb) /*pointer*/);
        }
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public Set<String> getSupportedExtensions() {
        return Set.of(".ogg");
    }

    private static ParsedSound doParse(STBVorbisInfo info, long decoder /*pointer*/) {
        stb_vorbis_get_info(decoder, info);
        int channels = info.channels();
        ShortBuffer pcm = memAllocShort(stb_vorbis_stream_length_in_samples(decoder) * channels);
        pcm.limit(stb_vorbis_get_samples_short_interleaved(decoder, channels, pcm) * channels);
        ParsedSound sound = new ParsedSound(
                pcm.rewind().asReadOnlyBuffer(),
                true,
                channels == 1 ? ParsedSound.DataFormat.MONO_16BIT : ParsedSound.DataFormat.STEREO_16BIT,
                info.sample_rate()
        );
        stb_vorbis_close(decoder);
        return sound;
    }


    private static void pathCheck(Path path) throws IOException {
        Objects.requireNonNull(path, "path");
        if (!Files.exists(path)) {
            throw new FileNotFoundException(path.toString());
        }
        if (Files.isDirectory(path)) {
            throw new IOException("Is a directory: " + path);
        }
    }

    // pointer
    private static long createVorbisDecoder(Path path) throws IOException {
        int[] error = new int[1];
        long decoder = stb_vorbis_open_filename(path.toString(), error, null); // pointer
        throwIfDecoderNull(decoder, "Cannot open path " + path, error[0]);
        return decoder;
    }

    // pointer
    private static long createVorbisDecoder(ByteBuffer bb) throws IOException {
        int[] error = new int[1];
        long decoder = stb_vorbis_open_memory(bb, error, null); // pointer
        throwIfDecoderNull(
                decoder,
                "Cannot open memory at 0x" + Long.toHexString(memAddress(bb)).toUpperCase() + " (buffer state: " + bb + ")",
                error[0]
        );
        return decoder;
    }

    private static void throwIfDecoderNull(long decoder /*pointer*/, String prefix, int errorCode) throws IOException {
        if (decoder == NULL) {
            String message = prefix + ": " + switch (errorCode) {
                case VORBIS_invalid_first_page -> "Invalid first Ogg page";
                case VORBIS_too_many_channels -> "Too many channels in the sound";
                case VORBIS_outofmem -> "Not enough memory";
                case VORBIS_unexpected_eof -> "Unexpected end of Ogg stream";
                case VORBIS_invalid_setup -> "Invalid libstb setup"; // TODO add a more descriptive string
                case VORBIS_feature_not_supported -> "Feature not supported";
                case VORBIS_file_open_failure -> "Unknown file open failure";
                default -> "[STB Vorbis error code " + errorCode + "]";
            };
            throw new IOException(message);
        }
    }
}
