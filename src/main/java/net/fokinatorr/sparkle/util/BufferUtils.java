package net.fokinatorr.sparkle.util;

import lombok.experimental.UtilityClass;
import org.lwjgl.system.MemoryUtil;

import java.io.*;
import java.nio.*;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import static org.lwjgl.system.MemoryUtil.*;

/**
 * Several utilities for {@link java.nio} {@link Buffer} API.
 */
@UtilityClass
public class BufferUtils {

    // Stream utilities

    /**
     * Creates a stream over the given {@link ByteBuffer} without copying its data into the heap.
     * @param buffer the buffer
     * @throws NullPointerException if the buffer is {@code null}
     * @return a new stream with the given buffer as a source
     */
    public IntStream stream(ByteBuffer buffer) {
        ByteBuffer copy = memDuplicate(Objects.requireNonNull(buffer, "buffer"));
        return IntStream.generate(copy::get).limit(copy.remaining());
    }

    /**
     * Creates a stream over the given {@link ShortBuffer} without copying its data into the heap.
     * @param buffer the buffer
     * @throws NullPointerException if the buffer is {@code null}
     * @return a new stream with the given buffer as a source
     */
    public IntStream stream(ShortBuffer buffer) {
        ShortBuffer copy = memDuplicate(Objects.requireNonNull(buffer, "buffer"));
        return IntStream.generate(copy::get).limit(copy.remaining());
    }

    /**
     * Creates a stream over the given {@link CharBuffer} without copying its data into the heap.
     * @param buffer the buffer
     * @throws NullPointerException if the buffer is {@code null}
     * @return a new stream with the given buffer as a source
     */
    public IntStream stream(CharBuffer buffer) {
        CharBuffer copy = memDuplicate(Objects.requireNonNull(buffer, "buffer"));
        return IntStream.generate(copy::get).limit(copy.remaining());
    }

    /**
     * Creates a stream over the given {@link IntBuffer} without copying its data into the heap.
     * @param buffer the buffer
     * @throws NullPointerException if the buffer is {@code null}
     * @return a new stream with the given buffer as a source
     */
    public IntStream stream(IntBuffer buffer) {
        IntBuffer copy = memDuplicate(Objects.requireNonNull(buffer, "buffer"));
        return IntStream.generate(copy::get).limit(copy.remaining());
    }

    /**
     * Creates a stream over the given {@link LongBuffer} without copying its data into the heap.
     * @param buffer the buffer
     * @throws NullPointerException if the buffer is {@code null}
     * @return a new stream with the given buffer as a source
     */
    public LongStream stream(LongBuffer buffer) {
        LongBuffer copy = memDuplicate(Objects.requireNonNull(buffer, "buffer"));
        return LongStream.generate(copy::get).limit(copy.remaining());
    }

    /**
     * Creates a stream over the given {@link FloatBuffer} without copying its data into the heap.
     * @param buffer the buffer
     * @throws NullPointerException if the buffer is {@code null}
     * @return a new stream with the given buffer as a source
     */
    public DoubleStream stream(FloatBuffer buffer) {
        FloatBuffer copy = memDuplicate(Objects.requireNonNull(buffer, "buffer"));
        return DoubleStream.generate(copy::get).limit(copy.remaining());
    }

    /**
     * Creates a stream over the given {@link DoubleBuffer} without copying its data into the heap.
     * @param buffer the buffer
     * @throws NullPointerException if the buffer is {@code null}
     * @return a new stream with the given buffer as a source
     */
    public DoubleStream stream(DoubleBuffer buffer) {
        DoubleBuffer copy = memDuplicate(Objects.requireNonNull(buffer, "buffer"));
        return DoubleStream.generate(copy::get).limit(copy.remaining());
    }

    private static final int READ_FULLY_CHUNK_SIZE = 8192;

    /**
     * Reads all bytes from the input stream into a direct {@link ByteBuffer}.
     * The input stream must be finite, otherwise reading may block forever!
     * <p><b>The buffer must be explicitly freed with {@link MemoryUtil#memFree(Buffer)};
     * you can also use {@link #freeing(Buffer)} to represent the buffer as an {@link AutoCloseable}.</b>
     * @param in the input stream
     * @return a new direct buffer
     * @throws IOException if an I/O error occurs
     * @throws NullPointerException if the input stream is {@code null}
     */
    public ByteBuffer readFully(InputStream in) throws IOException {
        Objects.requireNonNull(in, "input stream");

        long sizeHint = 0;
        if (in instanceof FileInputStream fis) {
            sizeHint = fis.getChannel().size();
        }

        ByteArrayOutputStream buf = new ByteArrayOutputStream(
                (int) Math.min(sizeHint > 0 ? sizeHint : READ_FULLY_CHUNK_SIZE, Integer.MAX_VALUE)
        );

        byte[] chunk = new byte[READ_FULLY_CHUNK_SIZE];
        int n;
        while ((n = in.read(chunk)) != -1) {
            buf.write(chunk, 0, n);
        }

        byte[] data = buf.toByteArray();
        ByteBuffer result = memAlloc(data.length)  // malloc for uninitialized contents
                .put(data)
                .flip();
        // clear potentially sensitive data; maybe also a hint for GC?
        Arrays.fill(chunk, (byte) -1);
        Arrays.fill(data, (byte) -1);
        return result;
    }

    // Auto freeing

    /**
     * Returns an {@link AutoCloseable} that will free the given buffer's memory address
     * in its {@link AutoCloseable#close() close()} method. This method should only be used when the buffer
     * was allocated using {@link MemoryUtil}'s {@code (n)memAllocXxx()}, {@code (n)memCallocXxx()} or
     * {@code (n)memReallocXxx()} methods.
     * <p>A typical usage would be creating an unnamed variable in the {@code try}-with-resources
     * statement like this:
     * {@snippet :
     *     ByteBuffer bb = MemoryUtil.memAlloc(1024);
     *     try (var _ = freeing(bb)) {
     *         // do some stuff with the buffer
     *     }
     * }
     * @param ptr the buffer to free
     * @return an {@link AutoCloseable} that frees the given buffer
     */
    @SuppressWarnings("EmptyTryBlock")
    public NonThrowingAutoCloseable freeing(Buffer ptr) {
        return () -> memFree(ptr);
    }
}
