package net.fokinatorr.sparkle.graphics.image.impl;

import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.graphics.PixelReader;
import net.fokinatorr.sparkle.graphics.image.RasterImage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A universal raster image implementation based on AWT's {@link BufferedImage}
 * and {@link ImageIO} API.
 */
@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class AWTRasterImage implements RasterImage {
    /**
     * Location of the image data.
     */
    @NonNull
    final Path resource;
    volatile BufferedImage decoded;

    @Override
    public void prepare() {
        if (decoded == null) {
            try (var stream = Files.newInputStream(resource)) {
                decoded = ImageIO.read(stream);
            } catch (IOException e) {
                throw new RuntimeException("Failed to decode raster image", e);
            }
        }
    }

    @Override
    public boolean isReady() {
        return decoded != null;
    }

    @Override
    public PixelReader createPixelReader() {
        if (decoded == null) {
            throw new IllegalStateException("Image has not been prepared yet");
        }
        return new Reader(decoded);
    }

    @Override
    public double getIntrinsicWidth() {
        if (decoded == null) {
            throw new IllegalStateException("Image has not been prepared yet");
        }
        return decoded.getWidth();
    }

    @Override
    public double getIntrinsicHeight() {
        if (decoded == null) {
            throw new IllegalStateException("Image has not been prepared yet");
        }
        return decoded.getHeight();
    }

    @Override
    public String getMimeType() {
        String guessed = URLConnection.guessContentTypeFromName(resource.toString());
        return guessed == null ? "image/unknown" : guessed;
    }

    @Override
    public void unload() {
        decoded = null;
    }

    /**
     * Pixel accessor for a {@link BufferedImage}.
     */
    @RequiredArgsConstructor
    @FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
    public static class Reader implements PixelReader {
        /**
         * The image to read from.
         */
        BufferedImage img;

        @Override
        public int getARGB(int x, int y) {
            return img.getRGB(x, y);
        }

        @Override
        public int getWidth() {
            return img.getWidth();
        }

        @Override
        public int getHeight() {
            return img.getHeight();
        }

        @Override
        public int[] getRow(int y) {
            return img.getRGB(0, y, img.getWidth(), 1, null, 0, img.getWidth());
        }

        @Override
        public int[] getColumn(int x) {
            return img.getRGB(x, 0, 1, img.getHeight(), null, 0, img.getWidth());
        }

        @Override
        public int[][] getAll() {
            int[][] result = new int[img.getHeight()][img.getWidth()];
            for (int y = 0; y < result.length; y++) {
                int[] row = result[y];
                img.getRGB(0, y, img.getWidth(), 1, row, 0, img.getWidth());
            }
            return result;
        }
    }
}
