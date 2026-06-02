package net.fokinatorr.sparkle.graphics.render.surface;

import net.fokinatorr.sparkle.graphics.PixelReader;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * A headless surface; typically uses an offscreen buffer.
 * <p>Such surfaces are not presented anywhere, so {@link #createPixelReader() readback} must be supported.
 */
public non-sealed interface HeadlessSurface extends RenderingSurface {

    @Override
    default Set<Feature> getFeatures() {
        return Collections.unmodifiableSet(EnumSet.of(
                Feature.RESIZABLE,
                Feature.READABLE
        ));
    }

    @Override
    void setSize(int newWidth, int newHeight);

    @Override
    PixelReader createPixelReader();
}
