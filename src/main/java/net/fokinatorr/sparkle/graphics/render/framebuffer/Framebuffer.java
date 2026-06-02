package net.fokinatorr.sparkle.graphics.render.framebuffer;

import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

/**
 * Represents a render target to present on a rendering surface. This is usually a handle to native platform framebuffer.
 * <p><i>This interface is not intended to be used directly in user code; it was made public solely to allow custom
 * graphics engine implementations.</i> Use {@link RenderCanvas} for drawing operations instead.
 */
public interface Framebuffer extends NonThrowingAutoCloseable {

    /**
     * Returns the width of underlying framebuffer.
     * @return the width, always positive
     */
    int width();

    /**
     * Returns the height of underlying framebuffer.
     * @return the height, always positive
     */
    int height();

    /**
     * Returns a vector representing the dimensions of underlying framebuffer's data.
     * @return the dimensions, both always positive
     */
    default Point2D getDimensions() {
        return new Point2D(width(), height());
    }
}
