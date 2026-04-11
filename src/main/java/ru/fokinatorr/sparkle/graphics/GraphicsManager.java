package ru.fokinatorr.sparkle.graphics;

import it.unimi.dsi.fastutil.Pair;
import ru.fokinatorr.sparkle.audio.SoundInstance;
import ru.fokinatorr.sparkle.graphics.image.Image;
import ru.fokinatorr.sparkle.graphics.render.RenderingContext;
import ru.fokinatorr.sparkle.graphics.render.surface.EmbeddedSurface;
import ru.fokinatorr.sparkle.graphics.render.surface.RenderingSurface;
import ru.fokinatorr.sparkle.graphics.render.surface.WindowSurface;
import ru.fokinatorr.sparkle.stage.Stage;
import ru.fokinatorr.sparkle.stage.StageCreator;
import ru.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.nio.file.Path;

/**
 * Manages rendering contexts and their lifecycle.
 * <p><i>Note: Do not manually close image instances returned by a graphics manager. Instead, use
 * the </i><b>{@link #destroyImage(Path)}</b><i> method for proper cleanup.</i>
 * @see RenderingContext
 */
public interface GraphicsManager extends NonThrowingAutoCloseable {

    // Context creation & management

    /**
     * Creates a new rendering context with a {@link WindowSurface} and a stage created using the given creator.
     *
     * @param title window title
     * @param stageCreator a stage creation strategy
     * @return a new rendering context and a stage bound to it
     * @throws IllegalStateException if graphics manager is closed
     * @throws NullPointerException if any argument is {@code null}
     */
    default Pair<Stage, RenderingContext> createWindowContext(String title, StageCreator stageCreator) {
        return createWindowContext(title, stageCreator, false, false);
    }

    /**
     * Creates a new rendering context with a {@link WindowSurface} and a stage created using the given creator.
     *
     * @param title window title
     * @param stageCreator a stage creation strategy
     * @param translucent whether the window should be transparent
     * @param fullscreen whether the window should be fullscreen
     * @return a new rendering context and a stage bound to it
     * @throws IllegalStateException if graphics manager is closed
     * @throws NullPointerException if any argument is {@code null}
     */
    Pair<Stage, RenderingContext> createWindowContext(String title, StageCreator stageCreator, boolean translucent, boolean fullscreen);

    /**
     * Creates a new rendering context with the given embedded rendering surface and a stage created using the given creator.
     * <p>To create a context with a window surface, use {@link #createWindowContext createWindowContext(...)}.
     *
     * @param surface the surface to render on
     * @param stageCreator a stage creation strategy
     * @return a new rendering context and a stage bound to it
     * @throws IllegalStateException if graphics manager is closed
     * @throws NullPointerException if any argument is {@code null}
     */
    Pair<Stage, RenderingContext> createEmbeddedContext(EmbeddedSurface surface, StageCreator stageCreator);

    /**
     * Returns an existing rendering context bound to the given stage.
     * @param boundStage the bound stage
     * @return the corresponding rendering context
     * @throws NullPointerException if stage is {@code null}
     */
    RenderingContext getContext(Stage boundStage);

    /**
     * Checks whether this manager currently has any active contexts.
     * @return whether there are active contexts
     */
    boolean hasActiveContexts();

    // Image loading

    /**
     * Loads an image at the specified path. The image will automatically be closed with this manager.
     * If an image is already loaded at the given path, it is closed, removed and replaced with a new one.
     * The sprite/stage assets are loaded automatically, so there's usually no need to call this method manually.
     * @param path the file path
     * @param autoLoad whether to preload the image to all existing & future rendering contexts
     * @return the image
     * @throws IllegalStateException if graphics manager is closed
     */
    Image loadImage(Path path, boolean autoLoad);

    /**
     * Determines whether an image is already loaded at the given path. This can be useful
     * to prevent unnecessary image reloading.
     * This is always true for sprite/stage assets since they're loaded automatically.
     * @param path the file path
     * @return {@code true} if an image at the given path is already loaded by this manager, {@code false}
     * otherwise
     */
    boolean hasLoadedImage(Path path);

    /**
     * Returns an image previously loaded from the given path, if any, otherwise returns {@code null}.
     *
     * @param path the file path
     * @return the respective image or {@code null}
     * @throws IllegalStateException if graphics manager is closed
     */
    Image getLoadedImage(Path path);

    /**
     * If an image is loaded at the given path, closes and removes it, otherwise does nothing.
     *
     * @param path the file path
     * @throws IllegalStateException if graphics manager is closed
     */
    void destroyImage(Path path);


    // Lifecycle

    /**
     * Schedules the given task to run in the graphics loop.
     * <p>This is required for calling most {@link RenderingSurface} methods, since they can only change properties
     * & render within a single thread.
     * @param run the action
     * @throws NullPointerException if {@code run == null}
     * @throws IllegalStateException if the work queue cannot accept more tasks (optional)
     */
    void runLater(Runnable run);

    /**
     * Advances the graphics manager by one tick.
     * This method is called regularly from the graphics loop, no need to call in manually.
     * @throws IllegalStateException if graphics manager is closed
     */
    void tick();
}
