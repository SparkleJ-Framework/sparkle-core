package ru.fokinatorr.sparkle.graphics.impl;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.graphics.GraphicsManager;
import ru.fokinatorr.sparkle.graphics.GraphicsUtils;
import ru.fokinatorr.sparkle.graphics.PixelReader;
import ru.fokinatorr.sparkle.graphics.image.Image;
import ru.fokinatorr.sparkle.graphics.render.RenderingContext;
import ru.fokinatorr.sparkle.graphics.render.renderer.Renderer;
import ru.fokinatorr.sparkle.graphics.render.renderer.RendererRegistry;
import ru.fokinatorr.sparkle.graphics.render.surface.RenderingSurface;
import ru.fokinatorr.sparkle.internal.access.SharedSecrets;
import ru.fokinatorr.sparkle.internal.access.StageAccess;
import ru.fokinatorr.sparkle.phys2d.Point2D;
import ru.fokinatorr.sparkle.stage.RenderableID;
import ru.fokinatorr.sparkle.stage.Stage;

import static lombok.AccessLevel.PROTECTED;
import static ru.fokinatorr.sparkle.graphics.render.RenderCanvas.ORIGINAL_SIZE;
import static ru.fokinatorr.sparkle.util.Constants.NANOS_PER_SECOND;

/**
 * Base class for rendering context implementations.
 */
@FieldDefaults(level = PROTECTED)
@RequiredArgsConstructor
public abstract class AbstractRenderingContext implements RenderingContext {
    final AppContext context;
    @Getter final RenderingSurface surface;
    @Getter final Stage stage;
    @Getter final GraphicsManager parent;

    boolean closed;
    @Getter double lastFPS;
    long totalRenderTimeNs;
    int frameCount;
    @Getter double avgFPS;

    @Override
    public void close() {
        if (!closed) {
            doClose();
            surface.close();
            closed = true;
        }
    }

    @Override
    public void present() {
        ensureOpen();
        long startTimeNs = System.nanoTime();
        // actual rendering
        var fb = surface.acquireBuffer();
        RenderCanvasExt canvas = getCanvas();
        canvas.attachTarget(fb);
        canvas.clear();
        renderStage();
        canvas.flush();
        surface.present(fb);
        long renderTimeNs = System.nanoTime() - startTimeNs;

        // statistics
        totalRenderTimeNs += renderTimeNs;
        frameCount++;
        double fps = (double) NANOS_PER_SECOND / renderTimeNs;
        if (Double.isFinite(fps)) { // ignore NaNs and infinities from division by zero etc.
            this.lastFPS = fps;
        }
        double avgFPS = 1d / totalRenderTimeNs * NANOS_PER_SECOND * frameCount;
        if (Double.isFinite(avgFPS)) {
            this.avgFPS = avgFPS;
        }
    }

    @Override
    public abstract RenderCanvasExt getCanvas();

    protected abstract void doClose();

    protected abstract boolean renderControlBar();

    @SuppressWarnings("unchecked")
    protected void renderStage() {
        ensureOpen();
        RenderCanvasExt canvas = getCanvas();
        stage.drawBackdrop(canvas);

        // render content
        RendererRegistry registry = context.get(RendererRegistry.class);
        for (RenderableID<?> id : stage.getLayers()) {
            Object renderable = id.getFrom(stage);
            Renderer<Object> renderer = registry.get((Class<Object>) renderable.getClass());
            if (renderer.isVisible(renderable)) {
                renderer.render(renderable, canvas);
            }
        }

        // render control bar if needed
        if (renderControlBar()) {
            // TODO render stage's control bar
        }
    }

    protected void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("This context is closed");
        }
    }
}
