package net.fokinatorr.sparkle.graphics.render.surface;

import net.fokinatorr.sparkle.event.lifecycle.CloseRequestedEvent;
import net.fokinatorr.sparkle.graphics.ARGB;
import net.fokinatorr.sparkle.graphics.PixelReader;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.util.Set;

/**
 * Represents a surface where rendering occurs (e.g. window, embedded UI element).
 * <p>Different implementations provide different capabilities.
 * <p><a id="framebuffer_methods_note"><b>Note on {@link #acquireBuffer(int, int)} and {@link #present(Framebuffer)}:</b></a>
 * <i>These methods are not intended to be used directly in user code;
 * they were made public solely to allow custom graphics engine implementations.</i> Use {@link RenderCanvas} for drawing operations instead.
 */
public sealed interface RenderingSurface extends NonThrowingAutoCloseable
        permits EmbeddedSurface, HeadlessSurface, WindowSurface {

    /**
     * Pass this constant to {@link #acquireBuffer(int, int)} as one of the parameters
     * to request original resolution.
     */
    int FB_ORIGINAL_SIZE = -1;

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
     * Changes the resizable state of this surface, if {@link Feature#RESIZABLE} is supported.
     * Surfaces that don't support this feature usually ignore calls to this method.
     *
     * @param resizable whether this surface must be resizable
     */
    default void setResizable(boolean resizable) {
    }

    /**
     * Checks whether this surface is resizable, if {@link Feature#RESIZABLE} is supported.
     * Surfaces that don't support this feature must always return {@code false} here.
     *
     * @return whether this surface is resizable
     */
    default boolean isResizable() {
        return false;
    }

    /**
     * Adds a resize listener to this surface.
     * <p>It may be useful to check the {@linkplain #isResizable() resizable state} before
     * adding a callback. Surfaces that are never resizable are free to ignore calls to this method.
     *
     * @param callback the listener to call every time this surface gets resized
     */
    default void onResize(ResizeListener callback) {
    }

    /**
     * Checks whether this surface is translucent (only the rendered content is visible).
     * This is, in general, determined at creation time and may not change later.
     * @return whether this surface is translucent
     * @implSpec The default implementation returns {@code false}.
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
     * <p><i>This method is for internal use only; see {@linkplain RenderingSurface##framebuffer_methods_note this note} for details.</i>
     * @param prefWidth preferred framebuffer width or {@link #FB_ORIGINAL_SIZE}
     * @param prefHeight preferred framebuffer height or {@link #FB_ORIGINAL_SIZE}
     * @return an available render target or {@code null} if not available
     * @throws IllegalArgumentException if any argument is negative (except {@link #FB_ORIGINAL_SIZE})
     */
    Framebuffer acquireBuffer(int prefWidth, int prefHeight);

    /**
     * Presents the given frame buffer onto this surface and releases it.
     * <p><i>This method is for internal use only; see {@linkplain RenderingSurface##framebuffer_methods_note this note} for details.</i>
     * @param frameBuffer the frame buffer
     */
    void present(Framebuffer frameBuffer);

    /**
     * Check if this surface should close and clears this flag.
     * <p>A close may be either:
     * <ul>
     *   <li><b>explicit</b>: triggered by {@link #setShouldClose()}</li>
     *   <li><b>implicit</b>: triggered externally (e.g. window 'X' button or Alt+F4)</li>
     * </ul>
     * Use {@link #isExplicitShouldClose()} to distinguish between them.
     * @return whether a close was requested
     */
    boolean shouldClose();

    /**
     * Requests this surface to close; in other words, makes {@link #shouldClose()} return {@code true} on the next call.
     */
    void setShouldClose();

    /**
     * Returns whether a close was explicitly requested with {@link #setShouldClose()} and clears this flag.
     * <p>Used by the engine for headful surfaces that might be closed implicitly (e.g. with window 'X' button).
     * @return whether closing has been explicitly requested
     * @see CloseRequestedEvent
     * @see #shouldClose()
     */
    boolean isExplicitShouldClose();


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
     * Returns a pixel reader that can read this surface's contents as {@linkplain ARGB} pixels, if
     * {@link Feature#READABLE} is supported.
     * @return an object that reads this surface by pixels, if supported
     * @throws UnsupportedOperationException if not readable
     */
    default PixelReader createPixelReader() {
        throw new UnsupportedOperationException("Feature.READABLE not supported");
    }

    /**
     * {@inheritDoc}
     * <p><i>Note: surfaces must not be closed manually; this is handled by the graphics manager.
     * Use {@link #setShouldClose()} instead to signal a close request.</i>
     * <p>After calling this method, the surface instance should not be used.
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
        TRANSLUCENT,
        READABLE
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
