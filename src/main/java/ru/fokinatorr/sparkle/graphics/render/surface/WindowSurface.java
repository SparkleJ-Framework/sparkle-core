package ru.fokinatorr.sparkle.graphics.render.surface;

import ru.fokinatorr.sparkle.graphics.GraphicsManager;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * A window rendering surface.
 * <p>Custom implementations of ths interface are not supported by {@link GraphicsManager}; use its
 * {@link GraphicsManager#createWindowContext createWindowContext(...)} methods to create & obtain an instance of this interface.
 * If you want to insert a stage into a UI framework's window (JavaFX, Swing, etc.) - implement {@link EmbeddedSurface} instead.
 */
public interface WindowSurface extends RenderingSurface {

    @Override
    default Set<Feature> getFeatures() {
        return Collections.unmodifiableSet(EnumSet.of(
                Feature.RESIZABLE,
                Feature.MOVABLE,
                Feature.HIDEABLE,
                Feature.NAMEABLE,
                Feature.FULLSCREENABLE
        ));
    }

    @Override
    void setSize(int newWidth, int newHeight);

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
