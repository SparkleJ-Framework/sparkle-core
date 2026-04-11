package ru.fokinatorr.sparkle.graphics.impl;

import ru.fokinatorr.sparkle.graphics.image.Image;
import ru.fokinatorr.sparkle.graphics.render.RenderCanvas;
import ru.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;

/**
 * An extensions interface for {@link RenderCanvas} providing additional methods
 * for attaching framebuffers, flushing, etc.
 */
public interface RenderCanvasExt extends RenderCanvas {

    /**
     * Attaches a new framebuffer for the canvas to draw on.
     * @param target the framebuffer
     */
    void attachTarget(Framebuffer target);

    /**
     * Clears the entire surface.
     */
    void clear();

    /**
     * Flushes all pending operations, if any.
     */
    void flush();

    /**
     * Uploads an Image object, making it ready for rendering.
     * @param image the image
     */
    void uploadImage(Image image);
}
