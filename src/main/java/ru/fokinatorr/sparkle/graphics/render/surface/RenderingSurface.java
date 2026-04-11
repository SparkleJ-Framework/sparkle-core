package ru.fokinatorr.sparkle.graphics.render.surface;

import ru.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;
import ru.fokinatorr.sparkle.phys2d.Point2D;
import ru.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.util.Set;

/**
 * Represents a surface where rendering occurs (e.g. window, embedded UI element).
 * <p>Different implementations provide different capabilities.
 */
public interface RenderingSurface extends NonThrowingAutoCloseable {

    // Common features

    /**
     * Returns the width of this surface, in pixels.
     * @return the width of this surface
     */
    int getWidth();

    /**
     * Returns the height of this surface, in pixels.
     * @return the height of this surface
     */
    int getHeight();

    /**
     * Returns a vector representing dimensions of this surface, in pixels.
     * @return dimensions of this surface
     */
    default Point2D getSize() {
        return new Point2D(getWidth(), getHeight());
    }

    /**
     * Checks whether this surface is translucent (only the rendered content is visible).
     * This is, in general, determined at creation time and may not change later.
     * @return whether this surface is translucent
     * @implNote The default implementation returns {@code false}.
     */
    default boolean isTranslucent() {
        return false;
    }

    /**
     * Polls input and system events.
     */
    void pollEvents();

    /**
     * Acquires the next available framebuffer for rendering, if any.
     * <p><h4>Internal use only, do not call directly!</h4>
     * @return an available render target or {@code null} if not available
     */
    Framebuffer acquireBuffer();

    /**
     * Presents the given frame buffer onto this surface and releases it.
     * <p><h4>Internal use only, do not call directly!</h4>
     * @param frameBuffer the frame buffer
     */
    void present(Framebuffer frameBuffer);

    /**
     * Check if this surface should close.
     * @return whether a close was requested
     */
    boolean shouldClose();

    /**
     * Adds a resize listener to this surface.
     *
     * @param callback the listener to call every time this surface gets resized
     */
    void onResize(ResizeListener callback);


    // Conditional features

    /**
     * {@return supported features of this surface} This can be used to check
     * whether some method will throw {@link UnsupportedOperationException}.
     */
    Set<Feature> getFeatures();

    /**
     * Sets the new size for this surface, if {@link Feature#RESIZABLE}
     * is supported.
     * @param newWidth the new width
     * @param newHeight the new height
     * @throws UnsupportedOperationException if not resizable
     * @see #getFeatures()
     */
    default void setSize(int newWidth, int newHeight) {
        throw new UnsupportedOperationException("Feature.RESIZABLE not supported");
    }

    /**
     * Returns X coordinate of the top-left corner of this surface, if {@link Feature#MOVABLE}
     * is supported.
     * @return X coordinate of the top-left corner, if supported
     * @throws UnsupportedOperationException if not movable
     * @see #getFeatures()
     */
    default int getX() {
        throw new UnsupportedOperationException("Feature.MOVABLE not supported"); // retrieving position doesn't usually make sense if not movable
    }

    /**
     * Returns Y coordinate of the top-left corner of this surface, if {@link Feature#MOVABLE}
     * is supported.
     * @return Y coordinate of the top-left corner, if supported
     * @throws UnsupportedOperationException if not movable
     * @see #getFeatures()
     */
    default int getY() {
        throw new UnsupportedOperationException("Feature.MOVABLE not supported");
    }

    /**
     * Returns position of the top-left corner of this surface, if {@link Feature#MOVABLE}
     * is supported.
     * @return position of the top-left corner, if supported
     * @throws UnsupportedOperationException if not movable
     * @see #getFeatures()
     */
    default Point2D getPos() {
        return new Point2D(getX(), getY());
    }

    /**
     * Sets the position of the top-left corner of this surface, if {@link Feature#MOVABLE}
     * is supported.
     * @param newX the X coordinate of the position
     * @param newY the Y coordinate of the position
     * @throws UnsupportedOperationException if not movable
     * @see #getFeatures()
     */
    default void setPos(int newX, int newY) {
        throw new UnsupportedOperationException("Feature.MOVABLE not supported");
    }

    /**
     * Checks whether this surface is hidden, if {@link Feature#HIDEABLE}
     * is supported.
     * @return whether this surface is hidden, is supported
     * @throws UnsupportedOperationException if not hideable
     */
    default boolean isHidden() {
        throw new UnsupportedOperationException("Feature.HIDEABLE not supported");
    }

    /**
     * Shows this surface, if {@link Feature#HIDEABLE} is supported.
     * @throws UnsupportedOperationException if not hideable
     */
    default void show() {
        throw new UnsupportedOperationException("Feature.HIDEABLE not supported");
    }

    /**
     * Hides this surface, if {@link Feature#HIDEABLE} is supported.
     * @throws UnsupportedOperationException if not hideable
     */
    default void hide() {
        throw new UnsupportedOperationException("Feature.HIDEABLE not supported");
    }

    /**
     * Returns the name of this surface, if {@link Feature#NAMEABLE} is supported.
     * @return the name of this surface, if supported
     * @throws UnsupportedOperationException if not nameable
     */
    default String getName() {
        throw new UnsupportedOperationException("Feature.NAMEABLE not supported");
    }

    /**
     * Sets the name for this surface, if {@link Feature#NAMEABLE} is supported.
     * @param name the new name
     * @throws UnsupportedOperationException if not nameable
     */
    default void setName(String name) {
        throw new UnsupportedOperationException("Feature.NAMEABLE not supported");
    }

    /**
     * Checks whether this surface is in fullscreen mode, if {@link Feature#FULLSCREENABLE} is supported.
     * @return whether this surface is fullscreen, if supported
     * @throws UnsupportedOperationException if not fullscreenable
     */
    default boolean isFullscreen() {
        throw new UnsupportedOperationException("Feature.NAMEABLE not supported");
    }

    /**
     * Changes the fullscreen state of this surface, if {@link Feature#FULLSCREENABLE} is supported.
     * @param fullscreen whether this surface must be in fullscreen mode
     * @throws UnsupportedOperationException if not fullscreenable
     */
    default void setFullscreen(boolean fullscreen) {
        throw new UnsupportedOperationException("Feature.NAMEABLE not supported");
    }

    /**
     * {@inheritDoc} After calling this method, the surface instance should not be used.
     * Calling this method more than once does not have any effect.
     */
    @Override
    void close();

    // Inner classes

    /**
     * Feature flags describing capabilities of this surface.
     */
    enum Feature {
        RESIZABLE,
        MOVABLE,
        HIDEABLE,
        NAMEABLE,
        FULLSCREENABLE,
        TRANSLUCENT
    }

    /**
     * Represents a callback listening to resize events.
     */
    @FunctionalInterface
    interface ResizeListener {
        /**
         * Executed when a surface was resized.
         * @param surface the surface
         * @param newWidth new width of the surface
         * @param newHeight new height of the surface
         */
        void resized(RenderingSurface surface, int newWidth, int newHeight);
    }
}
