package ru.fokinatorr.sparkle.graphics.impl.surface;

import lombok.experimental.FieldDefaults;
import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.PixelWriter;
import ru.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;

import static lombok.AccessLevel.PRIVATE;

/**
 * A {@code VKSurfaceKHR} frame buffer.
 */
@FieldDefaults(level = PRIVATE)
public class VKSurfaceFramebuffer implements Framebuffer {

    final int width, height;
    final long vkSurface; // pointer
    

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public PixelReader createPixelReader() {
        return null;
    }

    @Override
    public PixelWriter createPixelWriter() {
        return null;
    }

    @Override
    public void close() {

    }
}
