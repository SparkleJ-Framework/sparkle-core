package ru.fokinatorr.sparkle.graphics.render.surface;

import ru.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;
import ru.fokinatorr.sparkle.graphics.render.framebuffer.OffscreenFramebuffer;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * An embedded surface (e.g. UI element). In general, more stationary than {@link WindowSurface}.
 */
public interface EmbeddedSurface extends RenderingSurface {

    @Override
    default Set<Feature> getFeatures() {
        return Collections.unmodifiableSet(EnumSet.of(
                Feature.RESIZABLE,
                Feature.NAMEABLE // label or just for debugging
        ));
    }

    @Override
    void setSize(int newWidth, int newHeight);

    @Override
    String getName();

    @Override
    void setName(String name);

    /**
     * {@inheritDoc}
     * Embedded surfaces usually don't interact directly with rendering API, so they have to render to an off-screen buffer, then copy
     * it onto the actual surface.
     * @return {@inheritDoc}
     */
    @Override
    default Framebuffer acquireBuffer() {
        return new OffscreenFramebuffer(getWidth(), getHeight());
    }

    /**
     * Presents the given frame buffer onto this surface and releases it.
     * <p><h4>Internal use only, do not call directly!</h4>
     * @param frameBuffer the frame buffer
     */
    void present(OffscreenFramebuffer frameBuffer);

    /**
     * {@inheritDoc}
     * Embedded surfaces usually don't interact directly with rendering API, so they have to render to an off-screen buffer, then copy
     * it onto the actual surface.
     */
    @Override
    default void present(Framebuffer frameBuffer) {
        if (!(frameBuffer instanceof OffscreenFramebuffer offscreen)) {
            throw new UnsupportedOperationException("Unsupported frame buffer type: " + frameBuffer.getClass());
        }
        present(offscreen);
    }
}
