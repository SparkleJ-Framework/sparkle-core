package net.fokinatorr.sparkle.graphics.render.surface;

import net.fokinatorr.sparkle.graphics.render.framebuffer.OffscreenFramebuffer;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * An embedded surface (e.g. UI element). In general, more stationary than {@link WindowSurface}.
 */
public non-sealed interface EmbeddedSurface extends RenderingSurface {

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
     * <p>Embedded surfaces typically cannot directly use GPU-accelerated rendering APIs due to
     * hosting environment restrictions (e.g., Swing, JavaFX). Instead, they render into an off-screen buffer
     * using software or indirect GPU rendering, which is then copied to the display surface.
     * @param prefWidth {@inheritDoc}
     * @param prefHeight {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    default OffscreenFramebuffer acquireBuffer(int prefWidth, int prefHeight) {
        if (prefWidth < FB_ORIGINAL_SIZE || prefHeight < FB_ORIGINAL_SIZE) {
            throw new IllegalArgumentException("Invalid framebuffer size: " + prefWidth + "x" + prefHeight);
        }
        return new OffscreenFramebuffer(
                prefWidth == FB_ORIGINAL_SIZE ? getWidth() : prefWidth,
                prefHeight == FB_ORIGINAL_SIZE ? getHeight() : prefHeight
        );
    }
}
