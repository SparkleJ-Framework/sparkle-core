package net.fokinatorr.sparkle.graphics.render;

import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.graphics.render.surface.RenderingSurface;
import net.fokinatorr.sparkle.stage.Stage;
import net.fokinatorr.sparkle.stage.StageCreator;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

/**
 * Represents a graphics environment. Binds together:
 * <ul>
 *     <li>
 *         a {@link RenderingSurface} (where to draw)
 *     </li>
 *     <li>
 *         a {@link Stage} (what to draw)
 *     </li>
 *     <li>
 *         a {@link RenderCanvas} (how to draw)
 *     </li>
 * </ul>
 * Multiple can coexist in one {@link GraphicsManager}.
 * <p>Note: do not manually close instances of this interface retrieved
 * from a {@link GraphicsManager}; it does so automatically when needed.
 * @see GraphicsManager#createWindowContext(String, StageCreator)
 */
public interface RenderingContext extends NonThrowingAutoCloseable {

    /**
     * {@return the underlying rendering surface}
     * @throws IllegalStateException if this context is closed (optional)
     */
    RenderingSurface getSurface();

    /**
     * {@return the stage associated with this context}
     * @throws IllegalStateException if this context is closed (optional)
     */
    Stage getStage();

    /**
     * Returns the canvas used for drawing operations.
     * @return the canvas
     * @throws IllegalStateException if this context is closed (optional)
     */
    RenderCanvas getCanvas();

    /**
     * Polls input and system events (e.g., window close, resize, key press) and
     * fires them on the underlying stage's local event dispatcher.
     * <p>This method is called regularly from the graphics loop, no need
     * to call it manually.
     * @throws IllegalStateException if this context is closed
     */
    default void pollEvents() {
        getSurface().pollEvents();
    }

    /**
     * Presents the rendered frame.
     * <p>This method is called regularly from the graphics loop, no need
     * to call it manually.
     * @throws IllegalStateException if this context is closed
     */
    void present();

    /**
     * Checks if the surface should close and clears this flag.
     *
     * @return whether a close was requested
     */
    default boolean shouldClose() {
        return getSurface().shouldClose();
    }

    /**
     * Requests the surface to close; in other words, makes {@link #shouldClose()} return {@code true} on the next call.
     */
    default void setShouldClose() {
        getSurface().setShouldClose();
    }

    /**
     * Adds a resize listener to the surface.
     *
     * @param callback the listener to call every time the surface gets resized
     */
    default void onResize(RenderingSurface.ResizeListener callback) {
        getSurface().onResize(callback);
    }

    /**
     * Returns the average FPS for all rendered frames.
     * @return the average FPS
     * @throws UnsupportedOperationException if querying FPS is not supported
     */
    default double getAvgFPS() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@inheritDoc}
     * <p><i>Note: contexts must not be closed manually; this is handled by the graphics manager.
     * Use {@link #setShouldClose()} instead to signal a close request.</i>
     * <p>After calling this method, the context instance should not be used.
     * Calling this method more than once does not have any effect.
     */
    @Override
    void close();
}
