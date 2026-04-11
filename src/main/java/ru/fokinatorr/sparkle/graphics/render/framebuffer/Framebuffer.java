package ru.fokinatorr.sparkle.graphics.render.framebuffer;

import ru.fokinatorr.sparkle.graphics.ARGB;
import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.PixelWriter;
import ru.fokinatorr.sparkle.phys2d.Point2D;
import ru.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

/**
 * Represents a render target to present on a rendering surface.
 * <p>This is usually a handle to native platform framebuffer; do not use directly from your code
 * unless you're integrating with low-level rendering APIs.
 */
public interface Framebuffer extends NonThrowingAutoCloseable {

    /**
     * Returns the width of underlying frame buffer.
     * @return the width, always positive
     */
    int width();

    /**
     * Returns the height of underlying frame buffer.
     * @return the height, always positive
     */
    int height();

    /**
     * Returns a vector representing the dimensions of underlying frame buffer's data.
     * @return the dimensions, both always positive
     */
    default Point2D getDimensions() {
        return new Point2D(width(), height());
    }

    /**
     * Returns a pixel reader over this buffer, for reading its data as ARGB pixels.
     * @return a new {@link PixelReader}
     * @see ARGB
     */
    PixelReader createPixelReader();

    /**
     * Returns a pixel writer over this buffer, for writing ARGB pixels into it.
     * @return a new {@code PixelWriter}
     * @see ARGB
     */
    PixelWriter createPixelWriter();

}
