package net.fokinatorr.sparkle.graphics.impl.gl.element;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.lwjgl.opengl.GL46;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.graphics.ARGB;
import net.fokinatorr.sparkle.graphics.PixelReader;
import net.fokinatorr.sparkle.graphics.image.Image;
import net.fokinatorr.sparkle.graphics.image.RasterImage;
import net.fokinatorr.sparkle.graphics.image.VectorImage;
import net.fokinatorr.sparkle.graphics.impl.gl.OpenGLContext;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.lang.ref.Cleaner;
import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import static org.lwjgl.opengl.GL46.*;
import static org.lwjgl.system.MemoryUtil.*;

/**
 * A cache for loaded images -> uploaded textures.
 */
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class GLTextureCache implements NonThrowingAutoCloseable {

    Map<RasterImage, Integer> rasterTextures = new WeakHashMap<>(); // Object2IntMap doesn't have weak implementations sadly
    Map<VectorImage, Object2IntMap<Point2D>> vectorTextures = new WeakHashMap<>();
    Set<Cleaner.Cleanable> texDeleters = new HashSet<>();
    AppContext appContext;
    OpenGLContext glContext;

    @NonFinal
    boolean closed;

    /**
     * Returns a ready texture ID, or uploads the given raster image to GPU and stores and returns its texture ID.
     * @param image the source image
     * @return the cached/uploaded texture
     */
    public int getOrUploadRaster(RasterImage image) {
        ensureOpen();
        if (!rasterTextures.containsKey(image)) {
            glContext.makeCurrent();
            if (!image.isReady()) image.prepare();

            int textureId = doUpload(image.createPixelReader());
            rasterTextures.put(image, textureId);
            return registerCleanupRaster(image, textureId);
        }
        return rasterTextures.get(image);
    }

    /**
     * Returns a ready texture ID, or uploads the given vector image to GPU with the given dimensions and stores and returns its texture ID.
     * @param image the source image
     * @param dim the desired image dimensions
     * @return the cached/uploaded texture
     */
    public int getOrUploadVector(VectorImage image, Point2D dim) {
        ensureOpen();
        Object2IntMap<Point2D> resolutions = vectorTextures.computeIfAbsent(image, _ -> {
            Object2IntMap<Point2D> result = new Object2IntOpenHashMap<>();
            registerCleanupVector(image, result);
            return result;
        });
        if (!resolutions.containsKey(dim)) {
            glContext.makeCurrent();
            if (!image.isReady()) image.prepare();

            int textureId = doUpload(image.createPixelReader(dim));
            resolutions.put(dim, textureId);
            return textureId;
        }
        return resolutions.getInt(dim);
    }

    private int doUpload(PixelReader reader) {
        int width = reader.getWidth();
        int height = reader.getHeight();

        int textureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, textureId);

        ByteBuffer pixels = memAlloc(width * height * Integer.BYTES);
        int[][] data = reader.getAll();
        for (int y = height - 1; y >= 0; y--) { // Flip Y to match OpenGL's coordinate system
            for (int x = 0; x < width; x++) {
                int argb = data[y][x];
                pixels
                        .put(ARGB.red(argb))
                        .put(ARGB.green(argb))
                        .put(ARGB.blue(argb))
                        .put(ARGB.alpha(argb));
            }
        }
        pixels.flip();

        glTexImage2D(
                GL_TEXTURE_2D,
                0,
                GL_RGBA,
                width, height,
                0,
                GL_RGBA, GL_UNSIGNED_BYTE,
                pixels
        );
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

        memFree(pixels);
        return textureId;
    }

    /**
     * {@inheritDoc}
     * <p>After calling this method, this texture cache must not be used.
     * Idempotent.
     */
    @Override
    public void close() {
        if (!closed) {
            glContext.makeCurrent();
            rasterTextures.values().forEach(GL46::glDeleteTextures);
            rasterTextures.clear();
            texDeleters.forEach(Cleaner.Cleanable::clean);
            texDeleters.clear();
            closed = true;
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Texture cache is closed");
        }
    }

    private int registerCleanupRaster(Image img, int tex) {
        Cleaner cleaner = appContext.get(Cleaner.class);
        texDeleters.add(cleaner.register(img, () -> {
            if (!glContext.isClosed()) { // Need to check since cleaning action may run after context closing
                glContext.makeCurrent();
                glDeleteTextures(tex);
            }
        }));
        return tex;
    }

    private void registerCleanupVector(Image img, Object2IntMap<Point2D> textures) {
        Cleaner cleaner = appContext.get(Cleaner.class);
        texDeleters.add(cleaner.register(img, () -> {
            if (!glContext.isClosed()) { // Need to check since cleaning action may run after context closing
                glContext.makeCurrent();
                textures.values().forEach(GL46::glDeleteTextures);
            }
        }));
    }
}
