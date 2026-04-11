package ru.fokinatorr.sparkle.graphics.impl.gl;

import ru.fokinatorr.sparkle.graphics.ARGB;
import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.PixelWriter;
import ru.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;

import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL46.*;

/**
 * A wrapper for an OpenGL framebuffer.
 */
public record GLFramebuffer(int fboId, int width, int height) implements Framebuffer {

    public GLFramebuffer {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Width and height must be positive");
        }
    }

    /**
     * Creates a new FBO with the given default dimensions.
     * @param width the initial width
     * @param height the initial height
     */
    public GLFramebuffer(int width, int height) {
        this(glGenFramebuffers(), width, height);
    }

    @Override
    public PixelReader createPixelReader() {
        ensureOpen();
        if (fboId == 0) {
            return new Accessor();
        }
        throw new UnsupportedOperationException();
    }

    /**
     * {@inheritDoc}
     *
     * @return {@inheritDoc}
     * @deprecated By-pixel writing to a GL buffer is much slower than using GL operations
     * directly and may not work. Prefer GL operations instead of this method.
     */
    @Override
    @Deprecated(since = "0.1-beta")
    public PixelWriter createPixelWriter() {
        ensureOpen();
        if (fboId == 0) {
            return new Accessor();
        }
        throw new UnsupportedOperationException();
    }

    @Override
    public void close() {
        if (fboId != 0) {
            glDeleteFramebuffers(fboId);
        }
    }

    private void ensureOpen() {
        if (!glIsFramebuffer(fboId)) {
            throw new IllegalStateException("The framebuffer is closed");
        }
    }

    private void checkBoundsX(int x) {
        if (x >= width) {
            throw new IllegalArgumentException("X coordinate out of bounds for " + width + "x" + height + " image: " + x);
        }
    }

    private void checkBoundsY(int y) {
        if (y >= height) {
            throw new IllegalArgumentException("Y coordinate out of bounds for " + width + "x" + height + " image: " + y);
        }
    }

    private void checkBounds(int x, int y) {
        checkBoundsX(x);
        checkBoundsY(y);
    }


    // not thread-safe!
    private class Accessor implements PixelReader, PixelWriter {

        private final ByteBuffer byteBuffer = ByteBuffer.allocateDirect(Math.max(width, height) * Integer.BYTES);
        // can't use MemoryUtil.memAlloc since no chance to clean up (PixelReader/Writer are not closeable)

        private static void rgbaToArgb(ByteBuffer src, int[] dest) {
            for (int i = 0; i < dest.length; i++) {
                byte
                        r = src.get(),
                        g = src.get(),
                        b = src.get(),
                        a = src.get();
                dest[i] = ARGB.color(a, r, g, b);
            }
        }

        private static void argbToRgba(int argb, ByteBuffer dest) {
            dest
                    .put(ARGB.red  (argb))
                    .put(ARGB.green(argb))
                    .put(ARGB.blue (argb))
                    .put(ARGB.alpha(argb))
                    .flip();
        }

        // <editor-fold desc="-- PixelReader --">

        @Override
        public int getARGB(int x, int y) {
            ensureOpen();
            checkBounds(x, y);
            byteBuffer.limit(Integer.BYTES).rewind();
            glReadPixels(x, y, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, byteBuffer);
            return ARGB.color(
                    byteBuffer.get(3),
                    byteBuffer.get(0),
                    byteBuffer.get(1),
                    byteBuffer.get(2)
            );
        }

        @Override
        public int[] getRow(int y) {
            ensureOpen();
            checkBoundsY(y);
            int[] row = new int[width];
            byteBuffer.limit(width * Integer.BYTES).rewind();
            glReadPixels(0, y, width, 1, GL_RGBA, GL_UNSIGNED_BYTE, byteBuffer);
            rgbaToArgb(byteBuffer, row);
            return row;
        }

        @Override
        public int[] getColumn(int x) {
            ensureOpen();
            checkBoundsX(x);
            int[] column = new int[height];
            byteBuffer.limit(height * Integer.BYTES).rewind();
            glReadPixels(x, 0, 1, height, GL_RGBA, GL_UNSIGNED_BYTE, byteBuffer);
            rgbaToArgb(byteBuffer, column);
            return column;
        }

        @Override
        public int[][] getAll() {
            int[][] data = new int[height][width];
            byteBuffer.limit(width * Integer.BYTES).rewind();
            for (int y = 0; y < height; y++) {
                glReadPixels(0, y, width, 1, GL_RGBA, GL_UNSIGNED_BYTE, byteBuffer);
                rgbaToArgb(byteBuffer, data[y]);
                byteBuffer.rewind();
            }
            return data;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        // </editor-fold>

        // <editor-fold desc="-- PixelWriter (deprecated) --">


        @Override
        @Deprecated(since = "0.1-beta")
        public void setARGB(int x, int y, int argb) {
            ensureOpen();
            checkBounds(x, y);
            argbToRgba(argb, byteBuffer.rewind());
            glRasterPos2i(x, height - 1 - y);
            glDrawPixels(1, 1, GL_RGBA, GL_UNSIGNED_BYTE, byteBuffer);
        }

        @Override
        @Deprecated(since = "0.1-beta")
        public void fillARGB(int x, int y, int w, int h, int argb) {
            ensureOpen();
            checkBounds(x, y);
            checkBounds(x + w - 1, y + h - 1);
            argbToRgba(argb, byteBuffer.rewind());
            glRasterPos2i(x, height - 1 - y);
            glDrawPixels(w, h, GL_RGBA, GL_UNSIGNED_BYTE, byteBuffer);
        }

        // </editor-fold>
    }
}
