package ru.fokinatorr.sparkle.graphics.render.framebuffer;

import lombok.experimental.FieldDefaults;
import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.PixelWriter;

import org.lwjgl.system.MemoryUtil;
import ru.fokinatorr.sparkle.graphics.impl.IntBufferPixelAccessor;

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

    @Override
    public synchronized PixelReader createPixelReader() {
        ensureOpen();
        return new IntBufferPixelAccessor(width, height, img, this::ensureOpen);
    }

    @Override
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
