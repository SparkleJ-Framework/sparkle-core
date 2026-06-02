package net.fokinatorr.sparkle.graphics;

import net.fokinatorr.sparkle.graphics.image.RasterImage;
import net.fokinatorr.sparkle.graphics.render.framebuffer.OffscreenFramebuffer;
import net.fokinatorr.sparkle.phys2d.Point2D;

/**
 * Allows reading pixel data from an image/framebuffer in ARGB format.
 * @see ARGB
 * @see RasterImage#createPixelReader()
 * @see OffscreenFramebuffer#createPixelReader()
 */
public interface PixelReader {
    /**
     * Returns the color of the given point in ARGB format.
     * @param x the X coordinate of the point
     * @param y the Y coordinate of the point
     * @return the color of the point
     */
    int getARGB(int x, int y);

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
     * Returns a vector representing the dimensions of underlying image data.
     * @return the dimensions, both always positive
     */
    default Point2D getDimensions() {
        return new Point2D(getWidth(), getHeight());
    }

    /**
     * Returns a horizontal line of pixels at the specified Y coordinate.
     * @param y the Y coordinate
     * @return all pixels at the given Y coordinate
     */
    default int[] getRow(int y) {
        int[] row = new int[getWidth()];
        for (int x = 0; x < getWidth(); x++) {
            row[x] = getARGB(x, y);
        }
        return row;
    }

    /**
     * Returns a vertical line of pixels at the specified X coordinate.
     * @param x the X coordinate
     * @return all pixels at the given X coordinate
     */
    default int[] getColumn(int x) {
        int[] col = new int[getHeight()];
        for (int y = 0; y < getHeight(); y++) {
            col[y] = getARGB(x, y);
        }
        return col;
    }

    /**
     * Returns the entire image as a 2D array using row-major order.
     * @return the entire image data
     */
    default int[][] getAll() {
        int[][] grid = new int[getHeight()][getWidth()];
        for (int y = 0; y < getHeight(); y++) {
            for (int x = 0; x < getWidth(); x++) {
                grid[y][x] = getARGB(x, y);
            }
        }
        return grid;
    }
}