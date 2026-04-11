package ru.fokinatorr.sparkle.graphics.impl;

import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.PixelWriter;

import java.nio.IntBuffer;

import static lombok.AccessLevel.PRIVATE;

/**
 * IntBuffer as image accessor, row-major order.
 */
@FieldDefaults(makeFinal = true, level = PRIVATE)
@RequiredArgsConstructor
public class IntBufferPixelAccessor implements PixelReader, PixelWriter {

    int width, height;
    IntBuffer img;
    Runnable ensureOpen;
    
    // <editor-fold desc="-- PixelReader --">

    @Override
    public int getWidth() {
        ensureOpen();
        return width;
    }

    @Override
    public int getHeight() {
        ensureOpen();
        return height;
    }

    @Override
    public int getARGB(int x, int y) {
        ensureOpen();
        checkBounds(x, y);
        return img.get(y * width + x);
    }

    @Override
    public int[] getRow(int y) {
        ensureOpen();
        checkBoundsY(y);
        int[] row = new int[width];
        img.get(y * width, row);
        return row;
    }

    @Override
    public int[] getColumn(int x) {
        ensureOpen();
        checkBoundsX(x);
        int[] column = new int[height];
        for (int y = 0; y < height; y++) {
            column[y] = img.get(y * width + x);
        }
        return column;
    }

    @Override
    public int[][] getAll() {
        int[][] data = new int[height][width];
        for (int y = 0; y < height; y++) {
            img.get(y * width, data[y]);
        }
        return data;
    }

    // </editor-fold>

    // <editor-fold desc="-- PixelWriter --">

    @Override
    public void setARGB(int x, int y, int argb) {
        ensureOpen();
        checkBounds(x, y);
        img.put(y * width + x, argb);
    }

    @Override
    public void fillARGB(int startX, int startY, int w, int h, int argb) {
        ensureOpen();
        checkBounds(startX, startY);
        checkBounds(startX + w - 1, startY + h - 1);

        for (int y = startY; y < startY + h; y++) {
            int base = y * width;
            for (int x = startX; x < startX + w; x++) {
                img.put(base + x, argb);
            }
        }
    }

    @Override
    public void writePixels(int[] src, int off, int scanSize, int startX, int startY, int w, int h) {
        ensureOpen();
        checkBounds(startX, startY);
        checkBounds(startX + w - 1, startY + h - 1);

        for (int y = startY; y < startY + w; y++) {
            img.put(y * width + startX, src, off + scanSize * (y - startX), h);
        }
    }

    // </editor-fold>
    
    private void ensureOpen() {
        ensureOpen.run();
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
}
