package net.fokinatorr.sparkle.graphics.image.impl;

import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.lwjgl.nanovg.NSVGImage;
import org.lwjgl.nanovg.NSVGPath;
import org.lwjgl.nanovg.NSVGShape;
import org.lwjgl.system.MemoryUtil;
import net.fokinatorr.sparkle.graphics.PixelReader;
import net.fokinatorr.sparkle.graphics.image.VectorImage;
import net.fokinatorr.sparkle.graphics.impl.IntBufferPixelAccessor;
import net.fokinatorr.sparkle.graphics.impl.sw.Scaling;
import net.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.geom.Path2D;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;


import java.util.Map;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.*;
import static org.lwjgl.nanovg.NanoSVG.*;

/**
 * An SVG image is a vector-based format.
 * <p>
 * This implementation uses native memory and has to be manually {@linkplain #unload() unloaded} once no longer needed.
 */
@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class SVGImage implements VectorImage {
    /**
     * Location of the image data.
     */
    @NonNull
    final Path resource;
    volatile NSVGImage decoded;
    volatile long rasterizer; // pointer
    final Map<Point2D, IntBuffer> resolutions = HashMap.newHashMap(1);
    volatile List<Vector> vectors;

    @Override
    public void prepare() {
        if (decoded == null) {
            try (
                    var channel = Files.newByteChannel(resource);
                    var stack = stackPush()
            ) {
                long size = channel.size();
                if (size == -1 || (int) ++size != size) { // add 1 to the size to allow null termination
                    throw new IOException("Resource too large"); // safeguard for 32-bit systems
                }
                ByteBuffer data = stack.malloc((int) size);
                channel.read(data);
                data.put((byte) 0).flip(); // null-terminate and prepare for reading
                decoded = nsvgParse(data, stack.UTF8("px"), 96f);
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
        return decoded != null;
    }

    @Override
    public PixelReader createPixelReader(Point2D dimensions) {
        if (decoded == null) {
            throw new IllegalStateException("Image has not been prepared yet");
        }
        return new IntBufferPixelAccessor(
                (int) dimensions.x(), (int) dimensions.y(),
                resolutions.computeIfAbsent(dimensions, this::rasterize),
                () -> {
                    if (decoded == null) {
                        throw new IllegalStateException("Image has not been prepared yet");
                    }
                }
        );
    }

    @Override
    public double getIntrinsicWidth() {
        if (decoded == null) {
            throw new IllegalStateException("Image has not been prepared yet");
        }
        return decoded.width();
    }

    @Override
    public double getIntrinsicHeight() {
        if (decoded == null) {
            throw new IllegalStateException("Image has not been prepared yet");
        }
        return decoded.height();
    }

    @Override
    public String getMimeType() {
        return "image/svg+xml";
    }

    @Override
    public List<Vector> getVectors() {
        if (decoded == null) {
            throw new IllegalStateException("Image has not been prepared yet");
        }
        if (vectors == null) {
            vectors = new ArrayList<>();

            for (NSVGShape svgShape = decoded.shapes(); svgShape != null; svgShape = NSVGShape.createSafe(memGetAddress(svgShape.address() + NSVGShape.NEXT))) {
                int strokeColor = svgShape.stroke().color(); // TODO gradient support
                int fillColor = svgShape.fill().color();
                float lineWidth = svgShape.strokeWidth();
                Path2D.Float vec = new Path2D.Float();
                for (NSVGPath path = svgShape.paths(); path != null; path = NSVGPath.createSafe(memGetAddress(path.address() + NSVGPath.NEXT))) {
                    FloatBuffer pts = path.pts().rewind();
                    vec.moveTo(pts.get(), pts.get());
                    for (int i = 1; i < path.npts(); i += 3) { // we already read one point, and we read 3 per iteration
                        vec.curveTo(pts.get(), pts.get(), pts.get(), pts.get(), pts.get(), pts.get());
                    }
                    if (path.closed() != 0) vec.closePath();
                }

                vectors.add(new Vector(vec, strokeColor, fillColor, lineWidth));
            }
        }
        return vectors;
    }

    @Override
    public void unload() {
        resolutions.values().forEach(MemoryUtil::memFree);
        resolutions.clear();
        vectors = null;
        if (rasterizer != NULL) nsvgDeleteRasterizer(rasterizer);
        if (decoded != null) nsvgDelete(decoded);
        decoded = null;
    }

    // Private implementation

    private IntBuffer rasterize(Point2D dim) {
        if (rasterizer == NULL) {
            rasterizer = nsvgCreateRasterizer();
        }
        float maxScale = (float) Math.max(
                dim.x() / decoded.width(),
                dim.y() / decoded.height()
        );
        int rasterWidth = (int) (decoded.width() * maxScale), rasterHeight = (int) (decoded.height() * maxScale);
        ByteBuffer rasterizedBB = memAlloc((int) (rasterWidth * rasterHeight * Integer.BYTES));
        try {
            nsvgRasterize(
                    rasterizer,
                    decoded,
                    0f, 0f,
                    maxScale,
                    rasterizedBB,
                    rasterWidth, rasterHeight,
                    rasterWidth * Integer.BYTES
            );
        } catch (Exception e) {
            memFree(rasterizedBB);
            throw new RuntimeException("Failed to rasterise SVG image", e);
        }
        IntBuffer rasterized = rasterizedBB.asIntBuffer();
        IntBuffer resized = memAllocInt((int) (dim.x() * dim.y()));
        Scaling.bicubicResize(
                new IntBufferPixelAccessor(rasterWidth, rasterHeight, rasterized, () -> {}),
                new IntBufferPixelAccessor((int) dim.x(), (int) dim.y(), resized, () -> {})
        );
        memFree(rasterizedBB);
        return resized;
    }
}
