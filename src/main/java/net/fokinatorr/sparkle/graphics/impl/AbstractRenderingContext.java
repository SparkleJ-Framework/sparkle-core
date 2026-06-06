package net.fokinatorr.sparkle.graphics.impl;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.graphics.render.renderer.Renderer;
import net.fokinatorr.sparkle.graphics.render.renderer.RendererRegistry;
import net.fokinatorr.sparkle.graphics.render.surface.RenderingSurface;
import net.fokinatorr.sparkle.stage.RenderableID;
import net.fokinatorr.sparkle.stage.Stage;

import static lombok.AccessLevel.PROTECTED;
import static net.fokinatorr.sparkle.util.Constants.NANOS_PER_MILLISECOND;
import static net.fokinatorr.sparkle.util.Constants.NANOS_PER_SECOND;
import static net.fokinatorr.sparkle.util.WaitUtils.*;

/**
 * Base class for rendering context implementations.
 */
@Slf4j
@FieldDefaults(level = PROTECTED)
@RequiredArgsConstructor
public abstract class AbstractRenderingContext implements RenderingContext {
    final AppContext context;
    @Getter final RenderingSurface surface;
    @Getter final Stage stage;
    @Getter final GraphicsManager parent;

    @Getter boolean closed;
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
        var fb = surface.acquireBuffer(stage.getWidth(), stage.getHeight());
        RenderCanvasExt canvas = getCanvas();
        canvas.attachTarget(fb);
        canvas.clear();
        renderStage(canvas);
        canvas.flush();
        surface.present(fb);
        waitFor(1000 / stage.getFPSLimit() - (System.nanoTime() - startTimeNs) / NANOS_PER_MILLISECOND);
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

    // Implementation-specific cleanup actions
    protected abstract void doClose();

    protected void renderStage(RenderCanvasExt canvas) {
        stage.drawBackdrop(canvas);

        // render content
        RendererRegistry registry = context.get(RendererRegistry.class);
        for (RenderableID<?> id : stage.getLayers()) {
            try {
                Object renderable = id.getFrom(stage);
                Renderer<Object> renderer = registry.get(renderable.getClass());
                if (renderer.isVisible(renderable)) {
                    renderer.render(renderable, canvas);
                }
            } catch (IllegalArgumentException e) {
                log.trace("Object with ID {} was likely removed from Stage[id={}] from another thread", id, stage.getId(), e);
            }
        }
    }

    protected void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("This context is closed");
        }
    }
}
