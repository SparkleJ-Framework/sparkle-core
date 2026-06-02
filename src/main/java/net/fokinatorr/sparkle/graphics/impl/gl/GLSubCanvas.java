package net.fokinatorr.sparkle.graphics.impl.gl;

import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

import static org.lwjgl.opengl.GL46.*;

import static lombok.AccessLevel.PRIVATE;

/**
 * An OpenGL sub-canvas.
 */
@Slf4j
@FieldDefaults(makeFinal = true, level = PRIVATE)
public class GLSubCanvas extends GLRenderCanvas {
    public GLSubCanvas(GLRenderCanvas parentCanvas) {
        super(parentCanvas.getContext(), false);
        this.parentCanvas = parentCanvas;
    }

    GLRenderCanvas parentCanvas;

    @Override
    public boolean isSubCanvas() {
        return true;
    }

    @Override
    public void submitImage(double x, double y, double w, double h) {
        ensureOpen();

        if (!Double.isFinite(x)) {
            throw new IllegalArgumentException("X coordinate must be finite, found: " + x);
        }
        if (!Double.isFinite(y)) {
            throw new IllegalArgumentException("Y coordinate must be finite, found: " + y);
        }
        if (w == ORIGINAL_SIZE) w = fb.width();
        if (h == ORIGINAL_SIZE) h = fb.height();
        if (!Double.isFinite(w) || w <= 0) {
            throw new IllegalArgumentException("Width must be finite and positive, found: " + w);
        }
        if (!Double.isFinite(h) || h <= 0) {
            throw new IllegalArgumentException("Height must be finite and positive, found: " + h);
        }
        if (fb.fboId() == 0) {
            // should not happen
            throw new IllegalStateException("Can't get texture of default framebuffer");
        }

        parent.makeCurrent();
        flush();
        ensureBufferBound(false);

        parentCanvas.drawUploadedImage(fb.texId(), x, y, w, h);
    }

    @Override
    protected void ensureBufferBound(boolean draw) {
        super.ensureBufferBound(draw);
        if (draw) {
            glBindTexture(GL_TEXTURE_2D, fb.texId());
        }
    }
}
