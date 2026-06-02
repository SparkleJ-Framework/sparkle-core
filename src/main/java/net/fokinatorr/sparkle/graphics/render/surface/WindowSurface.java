package net.fokinatorr.sparkle.graphics.render.surface;

import net.fokinatorr.sparkle.graphics.GraphicsManager;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * A window rendering surface.
 * <p>Custom implementations of ths interface are not supported by {@link GraphicsManager}; use its
 * {@link GraphicsManager#createWindowContext createWindowContext(...)} methods to create &amp; obtain an instance of this interface.
 * If you want to insert a stage into a UI framework's window (JavaFX, Swing, etc.) - implement {@link EmbeddedSurface} instead.
 */
public non-sealed interface WindowSurface extends RenderingSurface {

    @Override
    default Set<Feature> getFeatures() {
        return Collections.unmodifiableSet(EnumSet.of(
                Feature.RESIZABLE,
                Feature.MOVABLE,
                Feature.HIDEABLE,
                Feature.NAMEABLE,
                Feature.FULLSCREENABLE,
                Feature.TRANSLUCENT
        ));
    }

    @Override
    boolean isTranslucent();

    @Override
    void setSize(int newWidth, int newHeight);

    @Override
    boolean isResizable();

    @Override
    void setResizable(boolean resizable);

    @Override
    void onResize(ResizeListener callback);

    @Override
    int getX();

    @Override
    int getY();

    @Override
    void setPos(int newX, int newY);

    @Override
    boolean isHidden();

    @Override
    void show();

    @Override
    void hide();

    @Override
    String getName();

    @Override
    void setName(String name);

    @Override
    boolean isFullscreen();

    @Override
    void setFullscreen(boolean fullscreen);
}
