package net.fokinatorr.sparkle.graphics;

import net.fokinatorr.sparkle.graphics.render.framebuffer.OffscreenFramebuffer;

/**
 * Allows modifying pixel data of an image/framebuffer in ARGB format.
 * @see ARGB
 * @see OffscreenFramebuffer#createPixelWriter()
 */
public interface PixelWriter {
    /**
     * Returns the width of underlying image data.
     * @return the width, always positive
     */
    int getWidth();
    /**
     * Returns the height of underlying image data.
     * @return the height, always positive
     */
    int getHeight();

    /**
     * Sets a single pixel.
     * @param x the X coordinate
     * @param y the Y coordinate
     * @param argb the ARGB color
     * @throws IllegalArgumentException if x or y are out of bounds
     */
    void setARGB(int x, int y, int argb);

    /**
     * Fills a rectangular region with the given color.
     * @param x the X of top-left corner
     * @param y the Y of top-left corner
     * @param w rectangle width
     * @param h rectangle height
     * @param argb the ARGB color
     * @throws IllegalArgumentException if part of the region is out of bounds
     */
    default void fillARGB(int x, int y, int w, int h, int argb) {
        for (int posX = x; posX < x + h; posX++) {
            for (int posY = y; posY < y + w; posY++) {
                setARGB(posX, posY, argb);
            }
        }
    }

    /**
     * Copies pixel data from an array.
     * <p>A pixel at (x, y) is read from the given source array as:
     * <pre>{@code src[off + (y - startY) * scanSize + (x - startX)]}</pre>
     * (row-major order).
     * @param src      the source array (ARGB)
     * @param off      data offset in the source array
     * @param scanSize number of pixels per row
     * @param startX   the starting X coordinate
     * @param startY   the starting Y coordinate
     * @param w        width of region to copy
     * @param h        height of region to copy
     * @throws IllegalArgumentException if part of the region is out of bounds
     */
    default void writePixels(int[] src, int off, int scanSize,
                             int startX, int startY, int w, int h) {
        for (int x = startX; x < startX + h; x++) {
            for (int y = startY; y < startY + w; y++) {
                setARGB(x, y, src[off + (x - startX) * scanSize + (y - startY)]);
            }
        }
    }
}