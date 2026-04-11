package ru.fokinatorr.sparkle.graphics.image;

import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.lwjgl.nanovg.NSVGImage;
import ru.fokinatorr.sparkle.graphics.ARGB;
import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.impl.IntBufferPixelAccessor;
import ru.fokinatorr.sparkle.graphics.vector.SVGVector;

import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.system.MemoryUtil.*;
import static org.lwjgl.nanovg.NanoSVG.*;

/**
 * An SVG image is a vector-based format.
 */
@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class SVGImage implements Image {
    /**
     * Location of the image data.
     */
    @NonNull
    final URL resource;
    volatile NSVGImage decoded;
    volatile IntBuffer rasterized;

    @Override
    public void prepare() {
        if (decoded == null) {
            try {
                decoded = nsvgParseFromFile(resource.getPath(), "px", 96f);
                rasterize();
            } catch (Exception e) {
                throw new RuntimeException("Failed to decode SVG image from path: " + resource, e);
            }
            if (decoded == null) {
                throw new RuntimeException("Failed to decode SVG image from path: " + resource);
            }
        }
    }

    @Override
    public boolean isReady() {
        return rasterized != null;
    }

    @Override
    public PixelReader createPixelReader() {
        prepare();
        return new IntBufferPixelAccessor((int) decoded.width(), (int) decoded.height(), rasterized, () -> {
            if (rasterized == null) {
                throw new IllegalStateException("Image has not been prepared yet");
            }
        });
    }

    @Override
    public String getMimeType() {
        return "image/svg+xml";
    }

    public List<SVGVector> getVectors() {
        prepare();

        List<SVGVector> vectors = new ArrayList<>();
        return vectors;//TODO
    }

    @Override
    public void close() {
        memFree(rasterized);
        rasterized = null;
        nsvgDelete(decoded);
        decoded = null;
    }

    // Private implementation

    private void rasterize() {
        long rasterizer /*pointer*/ = nsvgCreateRasterizer();
        ByteBuffer rasterizedBB = memAlloc((int) (decoded.width() * decoded.height() * Integer.BYTES));
        try {
            nsvgRasterize(
                    rasterizer,
                    decoded,
                    0f, 0f,
                    1f,
                    rasterizedBB,
                    (int) decoded.width(), (int) decoded.height(),
                    (int) (decoded.width() * Integer.BYTES)
            );
        } catch (Exception e) {
            memFree(rasterizedBB);
            throw new RuntimeException("Failed to rasterise SVG image", e);
        } finally {
            nnsvgDeleteRasterizer(rasterizer);
        }
        rasterized = rasterizedBB.asIntBuffer();
        // convert from RGBA to ARGB
        for (int i = 0; i < rasterized.capacity(); i++) {
            int rgba = rasterized.get(i);
            int argb = ARGB.color(
                    (byte) (rgba & 0xFF),
                    (byte) (rgba >>> 24 & 0xFF),
                    (byte) (rgba >>> 16 & 0xFF),
                    (byte) (rgba >>> 8 & 0xFF)
            );
            rasterized.put(i, argb);
        }
    }
}
