package net.fokinatorr.sparkle.audio.io;

import net.fokinatorr.sparkle.context.AppContextHolder;
import net.fokinatorr.sparkle.util.BufferUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Set;

/**
 * A sound decoder can decode a {@link Path file}, a {@link InputStream stream of bytes}, or a {@link ByteBuffer byte buffer}
 * into a {@link ParsedSound} (PCM data).
 * <p><b>Currently supported formats:</b>
 * <ul>
 *     <li>OGG Vorbis (.ogg)</li>
 * </ul>
 * <p><i>Note for Scratchers: Unlike Scratch, which supports many formats (including MP3 and WAV),
 * we currently only support OGG Vorbis. This keeps the core lightweight and focused on free, open formats.
 * If you have sounds in other formats that you want to use:</i>
 * <ol>
 *     <li>
 *         <b>Easy way (recommended)</b>: convert them to one of the supported formats
 *         using tools like <a href="https://www.audacityteam.org/">Audacity</a>, and they're ready to use!
 *     </li>
 *     <li>
 *         <b>Advanced way</b>: implement this interface yourself and register your custom implementation in an
 *         application context like this:
 *         <pre><code>
 *             context.register(SoundDecoder.class, new MySoundDecoder());
 *         </code></pre>
 *         You can get the context using {@link AppContextHolder} utilities.
 *     </li>
 * </ol>
 * @see ParsedSound
 */
public interface SoundDecoder {

    /**
     * Parses the data from file at the given path into PCM.
     * @param path the file path
     * @return a new parsed sound
     * @throws IOException if an I/O or parse error occurs
     * @throws NullPointerException if path is {@code null}
     */
    ParsedSound parseFile(Path path) throws IOException;

    /**
     * Parses the data from memory into PCM. The caller <b>must ensure</b> that the buffer is properly prepared for reading.
     * @param bb the loaded unparsed sound bytes
     * @return a new parsed sound
     * @throws IOException if a parse error occurs
     * @throws NullPointerException if byte buffer is {@code null}
     */
    ParsedSound parseBytes(ByteBuffer bb) throws IOException;

    /**
     * Parses the bytes emitted by the given input stream into PCM.
     * @param in the input stream
     * @return a new parsed sound
     * @throws IOException if an I/O or parse error occurs
     * @throws NullPointerException if input stream is {@code null}
     * @implSpec The default implementation reads all remaining bytes of the
     * input stream into an off-heap buffer, parses them and then frees the buffer.
     */
    default ParsedSound parseStream(InputStream in) throws IOException {
        Objects.requireNonNull(in, "input stream");
        ByteBuffer bb = BufferUtils.readFully(in);
        try (var _ = BufferUtils.freeing(bb)) {
            return parseBytes(bb);
        }
    }

    /**
     * Returns all file extensions of audio formats supported by this decoder, if available, otherwise returns an empty set.
     * @return file extensions supported by this decoder (immutable)
     */
    default Set<String> getSupportedExtensions() {
        return Set.of();
    }

    /**
     * Returns the name of the format this decoder is used to handle, if available,
     * otherwise a string telling the format is unknown, e.g. {@code "<unknown>"}.
     * @return the name of the format this decoder can handle, if any
     */
    default String getFormatName() {
        return "<unknown>";
    }
}
