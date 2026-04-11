package ru.fokinatorr.sparkle.graphics.image;

import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.render.RenderCanvas;
import ru.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

/**
 * An image that can be rendered on a canvas.
 * <p>
 * This interface abstracts over various image formats (raster, vector, procedural)
 * and enables uniform handling across rendering pipelines. Implementations may represent:
 * <ul>
 *   <li>Raster images (PNG, JPEG)</li>
 *   <li>Vector graphics (SVG)</li>
 *   <li>Dynamic/procedural textures</li>
 *   <li>Animation frames</li>
 * </ul>
 *
 * <h3>Resource Management</h3>
 * Images may hold native resources (e.g. GPU textures). Callers should ensure
 * {@link #prepare()} is called before drawing, and consider disposal
 * if the image supports it.
 * <p>To potentially release these resources, {@link #close()} must be called when the image
 * is no longer in use.
 *
 * <h3>Thread Safety</h3>
 * Implementations must be safe to pass between threads, but are not required to support
 * concurrent drawing from multiple canvases unless explicitly documented.
 *
 * @see RasterImage
 * @see SVGImage
 * @see AnimatedImage
 */
public interface Image extends NonThrowingAutoCloseable {

    /**
     * Prepares the image for rendering.
     * <p>
     * This may involve:
     * <ul>
     *   <li>Lazy decoding of compressed data</li>
     *   <li>Rasterization of vector content</li>
     *   <li>Creating internal rendering structures</li>
     * </ul>
     * <p>
     * Idempotent: calling multiple times has no additional effect.
     *
     * @throws NullPointerException if context is {@code null}
     */
    void prepare();

    /**
     * Checks whether this image is ready to be drawn.
     * <p>
     * Returns {@code false} only if:
     * <ul>
     *   <li>The image is still loading asynchronously</li>
     *   <li>Required resources failed to load</li>
     *   <li>{@link #prepare()} hasn't been called yet</li>
     * </ul>
     *
     * @return true if safe to pass to {@link RenderCanvas#drawImage RenderCanvas.drawImage()}
     */
    boolean isReady();

    /**
     * Returns a pixel reader that can read this image's contents as pixels.
     * The image must be {@link #prepare() prepared} before calling this method.
     *
     * @return an object that reads this image by pixels
     * @see #isReady()
     * @see #prepare()
     */
    PixelReader createPixelReader();

    /**
     * Optional hint about the MIME type of this image.
     * <p>
     * Examples: {@code "image/png"}, {@code "image/svg+xml"}
     * <p>
     * May return {@code null} if unknown or irrelevant (e.g. procedural images).
     *
     * @return the MIME type, or null if unavailable
     */
    default String getMimeType() {
        return null;
    }

    /**
     * {@inheritDoc}
     * The image can not be used after calling this method.
     * Calling this method more than once does not have any effect.
     */
    @Override
    void close();
}