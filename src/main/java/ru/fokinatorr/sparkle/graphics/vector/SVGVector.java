package ru.fokinatorr.sparkle.graphics.vector;

import ru.fokinatorr.sparkle.graphics.ARGB;

import java.awt.Shape;
import java.util.Objects;

/**
 * A vector with SVG style properties.
 * @param vector the path
 * @param strokeARGB stroke color in {@link ARGB} format
 * @param fillARGB fill color in ARGB
 * @param lineWidth stroke line width; if {@code 0}, not outlined
 */
public record SVGVector(
        Shape vector,
        int strokeARGB,
        int fillARGB,
        double lineWidth
) {

    /**
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if line width is negative
     */
    public SVGVector {
        Objects.requireNonNull(vector, "vector");
        if (lineWidth < 0) {
            throw new IllegalArgumentException("Line width must be non-negative, found: " + lineWidth);
        }
    }

    /**
     * Creates a filled-only version of this vector.
     * @param argb the fill color
     *             @return a new instance with the given style
     */
    public SVGVector filled(int argb) {
        return new SVGVector(vector, argb, 0, 0);
    }

    /**
     * Creates a stroked-only version of this vector.
     * @param argb the stroke color
     * @param lineWidth the line width
     *                  @return a new instance with the given style
     */
    public SVGVector stroked(int argb, double lineWidth) {
        return new SVGVector(vector, 0, argb, lineWidth);
    }

    /**
     * Creates a stroked and filled version of this vector.
     * @param strokeARGB the stroke color
     * @param fillARGB the fill color
     * @param lineWidth the line width
     * @return a new instance with the given style
     */
    public SVGVector styled(int strokeARGB, int fillARGB, double lineWidth) {
        return new SVGVector(vector, strokeARGB, fillARGB, lineWidth);
    }
}
