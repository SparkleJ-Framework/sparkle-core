package net.fokinatorr.sparkle.graphics.image;

import net.fokinatorr.sparkle.graphics.ARGB;
import net.fokinatorr.sparkle.graphics.PixelReader;

/**
 * A raster image is an image with fixed pixel resolution (e.g. PNG, JPEG). The pixels are stored in {@linkplain ARGB}
 * format.
 */
public non-sealed interface RasterImage extends Image {

    /**
     * Returns a pixel reader that can read this image's contents as pixels.
     * The image must be {@linkplain #prepare() prepared} before calling this method.
     *
     * @return an object that reads this image by pixels
     * @see #isReady()
     * @see #prepare()
     * @throws IllegalStateException if the image is not ready
     */
    PixelReader createPixelReader();

    /**
     * Returns the intrinsic width of this image. Raster images have a fixed size,
     * so it's retrieved from the image's {@linkplain #createPixelReader pixel reader}.
     * <p>Note: Implementations should typically cache this value for performance.
     * @return {@inheritDoc}
     * @throws IllegalStateException if the image is not ready
     */
    @Override
    default double getIntrinsicWidth() {
        return createPixelReader().getWidth();
    }

    /**
     * Returns the intrinsic height of this image. Raster images have a fixed size,
     * so it's retrieved from the image's {@linkplain #createPixelReader pixel reader}.
     * <p>Note: Implementations should typically cache this value for performance.
     * @return {@inheritDoc}
     * @throws IllegalStateException if the image is not ready
     */
    @Override
    default double getIntrinsicHeight() {
        return createPixelReader().getHeight();
    }
}
