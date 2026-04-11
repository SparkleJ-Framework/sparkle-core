package ru.fokinatorr.sparkle.graphics.impl.gl;

import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.image.Image;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Set;

import org.lwjgl.system.MemoryUtil;
import ru.fokinatorr.sparkle.graphics.impl.IntBufferPixelAccessor;
import ru.fokinatorr.sparkle.util.BufferUtils;

import static lombok.AccessLevel.PRIVATE;
import static org.lwjgl.opengl.GL46.*;

/**
 * An OpenGL sub-canvas.
 */
@Slf4j
public class GLSubCanvas extends GLRenderCanvas {
    public GLSubCanvas(OpenGLContext parent, Set<Image> autoLoadImages) {
        super(parent, autoLoadImages);
    }

    private LoadedImage finalImage;

    @Override
    public Image getFinalImage() {
        ensureOpen();
        if (finalImage == null) {
            flush();

            int width = fb.width();
            int height = fb.height();

            ByteBuffer pixels = MemoryUtil.memAlloc(width * height * Integer.BYTES);
            parent.makeCurrent();

            glBindFramebuffer(GL_READ_FRAMEBUFFER, fb.fboId());
            glReadBuffer(GL_COLOR_ATTACHMENT0);

            glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
            pixels.rewind();

            flipVertically(pixels, width, height);
            while (pixels.hasRemaining()) {
                int pos = pixels.position();
                byte
                        r = pixels.get(),
                        g = pixels.get(),
                        b = pixels.get(),
                        a = pixels.get();
                pixels.position(pos)
                        .put(a)
                        .put(r)
                        .put(g)
                        .put(b);
            }
            finalImage = new LoadedImage(pixels, width, height);
        }
        return finalImage;
    }

    /**
     * Flips the image vertically, so that the origin is in the top-left corner for images
     * retrieved from GL.
     *
     * @param buffer the pixel data
     * @param width  row width
     * @param height row count
     */
    private static void flipVertically(ByteBuffer buffer, int width, int height) {
        int rowSize = width * Integer.BYTES;
        ByteBuffer tempRow = MemoryUtil.memAlloc(rowSize);

        try (var _ = BufferUtils.freeing(tempRow)) {
            for (int y = 0; y < height / 2; y++) {
                int topRowStart = y * rowSize;
                int bottomRowStart = (height - y - 1) * rowSize;

                buffer.position(topRowStart);
                tempRow.clear();
                tempRow.put(buffer.slice().limit(rowSize));

                buffer.position(topRowStart);
                buffer.limit(bottomRowStart + rowSize);
                buffer.put(buffer.slice());

                buffer.position(bottomRowStart);
                tempRow.flip();
                buffer.put(tempRow);
            }
        }
    }

    @Override
    public void close() {
        if (!closed) {
            finalImage.close();
            finalImage = null;
            super.close();
        }
    }

    /**
     * A loaded and always prepared image.
     */
    @FieldDefaults(level = PRIVATE)
    static class LoadedImage implements Image {
        final ByteBuffer pixels;
        final IntBuffer img;
        final int width;
        final int height;
        boolean closed;

        public LoadedImage(ByteBuffer pixels, int width, int height) {
            this.width = width;
            this.height = height;
            this.pixels = pixels;
            img = MemoryUtil.memIntBuffer(MemoryUtil.memAddress(pixels.rewind()), pixels.capacity() / 4);
        }

        @Override
        public void prepare() {
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public PixelReader createPixelReader() {
            ensureOpen();
            return new IntBufferPixelAccessor(width, height, img, this::ensureOpen);
        }

        private void ensureOpen() {
            if (closed) {
                throw new IllegalStateException("This image is closed");
            }
        }

        @Override
        public void close() {
            if (!closed) {
                MemoryUtil.memFree(pixels);
                closed = true;
            }
        }
    }
}
