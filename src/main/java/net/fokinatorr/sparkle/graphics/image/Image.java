package net.fokinatorr.sparkle.graphics.image;

import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;

import java.nio.file.Path;

/**
 * An immutable image that can be rendered on a canvas.
 * <p>
 * This interface abstracts over various image formats (raster, vector, procedural)
 * and enables uniform handling across rendering pipelines. Implementations may represent:
 * <ul>
 *   <li>Raster images (PNG, JPEG)</li>
 *   <li>Vector graphics (SVG)</li>
 *   <li>Dynamic/procedural textures</li>
 * </ul>
 *
 * <h2>Resource Management</h2>
 * Images are <b>lazy</b>: they do not load their data until {@link #prepare()} is called.
 * This allows efficient handling of large or rarely used assets.
 * <p>
 * The image itself does <b>not</b> manage GPU resources (like textures) — that is the responsibility
 * of the graphics engine.
 * Therefore, implementations should not hold native GPU memory.
 * <p>
 * Some images, however, may hold native non-GPU memory, so they have to be unloaded manually
 * once no longer used.
 *
 * <h2>Lifecycle</h2>
 * It's best to load images through {@link GraphicsManager}'s methods for automatic resource management. If there's a need to do
 * it manually, though, here's how:
 * <ol>
 *   <li>Create image (e.g., from file or stream)</li>
 *   <li>Call {@link #prepare()} before drawing</li>
 *   <li>Draw via {@link RenderCanvas#drawImage}</li>
 *   <li>Call {@link #unload()} when no longer needed</li>
 * </ol>
 *
 * <h2>Thread Safety</h2>
 * Implementations must be safe to pass between threads, but are not required to support
 * concurrent drawing from multiple canvases unless explicitly documented.
 *
 * @see RasterImage
 * @see VectorImage
 * @see GraphicsManager#loadImage(Path, boolean)
 * @see GraphicsManager#getLoadedImage(Path)
 * @see GraphicsManager#hasLoadedImage(Path)
 * @see GraphicsManager#destroyImage(Path)
 */
public sealed interface Image permits RasterImage, VectorImage {

    /**
     * Prepares the image for rendering.
     * <p>
     * This may involve:
     * <ul>
     *   <li>Lazy decoding of compressed data</li>
     *   <li>Rasterization of vector content</li>
     * </ul>
     * etc.
     * Once the image is done preparing:
     * <ul>
     *   <li>{@link #isReady()} returns {@code true}</li>
     *   <li>{@link #unload()} may be used to unload the data</li>
     * </ul>
     * <p>
     * Idempotent: calling multiple times has no additional effect.
     */
    void prepare();

    /**
     * Checks whether this image is ready to be drawn.
     * <p>
     * Returns {@code false} only if:
     * <ul>
     *   <li>The image is still loading asynchronously</li>
     *   <li>Required resources failed to load</li>
     *   <li>{@link #prepare()} has never been called or hasn't been called after unloading</li>
     *   <li>The image has been previously unloaded with {@link #unload()}</li>
     * </ul>
     *
     * @return true if safe to pass to {@link RenderCanvas#drawImage RenderCanvas.drawImage()}
     */
    boolean isReady();

    /**
     * Unloads internal data associated with this image.
     * <p>
     * After calling this method:
     * <ul>
     *   <li>{@link #isReady()} returns {@code false}</li>
     *   <li>Subsequent calls to {@link #prepare()} may reload the data</li>
     * </ul>
     * <p>
     * Idempotent: calling multiple times has no effect.
     */
    void unload();

    /**
     * {@return the intrinsic width of this image}
     * <a id="intrinsic_size"><h4>Intrinsic Size</h4></a>
     * Intrinsic size refers to the source's original dimensions. The actual dimensions are able to change depending
     * on scaling and resolution. Examples:
     * <ul>
     *     <li>Raster images have a fixed size and their intrinsic size is equal to that size;</li>
     *     <li>Vector images have a dynamic resolution due to vector shapes being defined as paths, but the intrinsic size is
     *     typically set (e.g. {@code <svg>} element has attributes "width" &amp; "height").</li>
     * </ul>
     * @see #getIntrinsicHeight()
     */
    double getIntrinsicWidth();

    /**
     * {@return the intrinsic height of this image}
     * See the definition of {@linkplain Image##intrinsic_size intrinsic size}.
     * @see #getIntrinsicWidth()
     */
    double getIntrinsicHeight();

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
}