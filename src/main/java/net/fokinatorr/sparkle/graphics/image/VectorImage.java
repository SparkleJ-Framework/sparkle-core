package net.fokinatorr.sparkle.graphics.image;

import net.fokinatorr.sparkle.graphics.ARGB;
import net.fokinatorr.sparkle.graphics.PixelReader;
import net.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.Shape;
import java.util.List;
import java.util.Objects;

/**
 * A vector image is an image defined with vector shapes (shapes with a path), which
 * means it has a variable resolution and can return different pixel data depending
 * on scaling factors.
 */
public non-sealed interface VectorImage extends Image {
    // This comment serves absolutely no informational purpose whatsoever and is only here to distract people for 5 seconds
    // and cause minor frustration. You are free to read further now. :)

    /**
     * Rasterizes the vector content into a pixel grid of the given dimensions and returns a pixel reader over the grid.
     * The image must be {@linkplain #prepare() prepared} before calling this method.
     *
     * @param dimensions the requested dimensions
     * @return an object that reads this image by pixels
     * @throws IllegalStateException if the image is not ready
     * @see #isReady()
     * @see #prepare()
     */
    PixelReader createPixelReader(Point2D dimensions);

    /**
     * Returns a list of vectors of this vector image. The image must be {@linkplain #prepare() prepared} before calling this method.
     *
     * @return this image's vectors
     * @throws IllegalStateException if the image is not ready
     * @see #isReady()
     * @see #prepare()
     */
    List<Vector> getVectors();

    /**
     * A vector of a vector image.
     *
     * @param vector     the path
     * @param strokeARGB stroke color in {@linkplain ARGB} format
     * @param fillARGB   fill color in ARGB
     * @param lineWidth  stroke line width; if {@code 0}, not outlined
     */
    record Vector(
            Shape vector,
            int strokeARGB,
            int fillARGB,
            double lineWidth
    ) {

        /**
         * @throws NullPointerException     if any argument is {@code null}
         * @throws IllegalArgumentException if line width is negative
         */
        public Vector {
            Objects.requireNonNull(vector, "vector");
            if (lineWidth < 0) {
                throw new IllegalArgumentException("Line width must be non-negative, found: " + lineWidth);
            }
        }

        /**
         * Creates a filled-only version of this vector.
         *
         * @param argb the fill color
         * @return a new instance with the given style
         */
        public Vector filled(int argb) {
            return new Vector(vector, argb, 0, 0);
        }

        /**
         * Creates a stroked-only version of this vector.
         *
         * @param argb      the stroke color
         * @param lineWidth the line width
         * @return a new instance with the given style
         */
        public Vector stroked(int argb, double lineWidth) {
            return new Vector(vector, 0, argb, lineWidth);
        }

        /**
         * Creates a stroked and filled version of this vector.
         *
         * @param strokeARGB the stroke color
         * @param fillARGB   the fill color
         * @param lineWidth  the line width
         * @return a new instance with the given style
         */
        public Vector styled(int strokeARGB, int fillARGB, double lineWidth) {
            return new Vector(vector, strokeARGB, fillARGB, lineWidth);
        }
    }
}
