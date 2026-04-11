package ru.fokinatorr.sparkle.graphics.image;

import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import ru.fokinatorr.sparkle.graphics.ARGB;
import ru.fokinatorr.sparkle.graphics.PixelReader;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;

/**
 * A raster image is an image consisting of pixels (e.g. PNG, JPEG). The pixels
 * are stored in ARGB format.
 * @see ARGB
 */
@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class RasterImage implements Image {
    /**
     * Location of the image data.
     */
    @NonNull final URL resource;
    volatile BufferedImage decoded;

    @Override
    public void prepare() {
        if (decoded == null) {
            try {
                decoded = ImageIO.read(resource);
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
        prepare(); // ensure decoded in case caller forgot to prepare the image
        return new Reader(decoded);
    }

    @Override
    public String getMimeType() {
        String guessed = URLConnection.guessContentTypeFromName(resource.toString());
        return guessed == null ? "image/unknown" : guessed;
    }

    @Override
    public void close() {
        // technically this class CAN be used after calling this method since there are no resources to free
        // but for code architecture consistency it's not recommended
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
