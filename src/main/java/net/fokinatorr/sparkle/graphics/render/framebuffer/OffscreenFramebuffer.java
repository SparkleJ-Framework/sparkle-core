package net.fokinatorr.sparkle.graphics.render.framebuffer;

import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.graphics.ARGB;
import net.fokinatorr.sparkle.graphics.PixelReader;
import net.fokinatorr.sparkle.graphics.PixelWriter;

import org.lwjgl.system.MemoryUtil;
import net.fokinatorr.sparkle.graphics.impl.IntBufferPixelAccessor;

import java.nio.IntBuffer;

import static lombok.AccessLevel.PRIVATE;

/**
 * An off-screen frame buffer (never displayed directly; use {@link #createPixelReader()} to use its content).
 * <p>When created, its contents are by default fully transparent (or black if transparency is disabled).
 */
@FieldDefaults(level = PRIVATE)
public final class OffscreenFramebuffer implements Framebuffer {
    final IntBuffer img; // pixel[x][y] = pixel[y * width + x]
    final int width, height;
    boolean closed;

    public OffscreenFramebuffer(int width, int height) {
        this.width = width;
        this.height = height;
        this.img = MemoryUtil.memCallocInt(width * height);
    }

    @Override
    public int width() {
        ensureOpen();
        return width;
    }

    @Override
    public int height() {
        ensureOpen();
        return height;
    }

    /**
     * Returns a pixel reader over this buffer, for reading its data as ARGB pixels.
     * @return a new {@link PixelReader}
     * @see ARGB
     */
    public synchronized PixelReader createPixelReader() {
        ensureOpen();
        return new IntBufferPixelAccessor(width, height, img, this::ensureOpen);
    }

    /**
     * Returns a pixel writer over this buffer, for writing ARGB pixels into it.
     * @return a new {@code PixelWriter}
     * @see ARGB
     */
    public synchronized PixelWriter createPixelWriter() {
        ensureOpen();
        return new IntBufferPixelAccessor(width, height, img, this::ensureOpen);
    }

    @Override
    public void close() {
        if (!closed) {
            MemoryUtil.memFree(img);
            closed = true;
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("The buffer is closed");
        }
    }

}
