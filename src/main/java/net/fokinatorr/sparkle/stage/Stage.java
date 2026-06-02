package net.fokinatorr.sparkle.stage;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.assets.Assets;
import net.fokinatorr.sparkle.audio.AudioManager;
import net.fokinatorr.sparkle.audio.SoundInstance;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.context.AppContextHolder;
import net.fokinatorr.sparkle.event.BackdropChangeEvent;
import net.fokinatorr.sparkle.event.lifecycle.StageStateChangeEvent;
import net.fokinatorr.sparkle.event.lifecycle.StageStateChangeEvent.StartEvent;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.event.lifecycle.TickEvent;
import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.util.GraphicsUtils;
import net.fokinatorr.sparkle.graphics.image.Image;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.graphics.render.renderer.RendererRegistry;
import net.fokinatorr.sparkle.internal.access.EventLifecycleAccess;
import net.fokinatorr.sparkle.internal.access.SharedSecrets;
import net.fokinatorr.sparkle.internal.access.SpriteAccess;
import net.fokinatorr.sparkle.internal.access.StageAccess;
import net.fokinatorr.sparkle.util.*;
import net.fokinatorr.sparkle.stage.RenderableID.OtherID;
import net.fokinatorr.sparkle.stage.RenderableID.SpriteID;
import net.fokinatorr.sparkle.stage.sprite.Sprite;
import net.fokinatorr.sparkle.variable.AbstractVariableStorage;
import net.fokinatorr.sparkle.variable.Variable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import static net.fokinatorr.sparkle.graphics.render.RenderCanvas.ORIGINAL_SIZE;
import static net.fokinatorr.sparkle.util.Constants.MILLIS_PER_SECOND;
import static net.fokinatorr.sparkle.util.Constants.NANOS_PER_MILLISECOND;
import static net.fokinatorr.sparkle.util.WaitUtils.*;

/**
 * A stage, containing backdrop, {@link Sprite sprites} and other renderable objects.
 * <p><i>Note for Scratchers: The default stage size, unlike in Scratch, is 640x360 (16:9 ratio)
 * and not 480x360 (4:3 ratio). The default framerate limit is also different, being {@code 60} instead of {@code 30}.</i>
 */
@Slf4j
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class Stage extends AbstractVariableStorage<String> {

    static {
        SharedSecrets.setStageAccess(new StageAccess() {
            @Override
            public void setSuppressRedraw(Stage s, boolean suppress) {
                s.setSuppressRedraw(suppress);
            }

            @Override
            public boolean isSuppressRedraw(Stage s) {
                return s.isSuppressRedraw();
            }

            @Override
            public Stage newStage(Assets assets, AppContext context) {
                return new Stage(assets, context);
            }

            @Override
            public void setRenderContext(Stage stage, RenderingContext renderContext) {
                if (stage.renderContext != null) {
                    throw new IllegalStateException("Parent render context already initialized");
                }
                stage.renderContext = renderContext;
                stage.sprites.values().forEach(m -> m.values().forEach(spriteAcc::onRenderContextInitialized));
            }
        });
    }

    private static final SpriteAccess spriteAcc = SharedSecrets.getSpriteAccess();
    private static final EventLifecycleAccess eventAcc = SharedSecrets.getEventLifecycleAccess();

    /**
     * This stage's assets (backdrops & sounds).
     */
    @Getter
    Assets assets;
    /**
     * The application context.
     */
    @Getter
    AppContext context;
    /**
     * The parent rendering context.
     */
    @Getter
    @NonFinal // changed only once when it's created
    RenderingContext renderContext;
    /**
     * A unique ID of this stage, for debug & exception messages.
     */
    @Getter
    @NonFinal
    @Setter(AccessLevel.PACKAGE)
    String id = GUID.generate();
    // Maps sprite IDs to the main sprite and its clones.
    // element with key 0 always represents the main sprite
    ConcurrentMap<String, Int2ObjectMap<Sprite>> sprites = new ConcurrentHashMap<>();
    // Arbitrary renderable objects
    ConcurrentMap<String, Object> renderables = new ConcurrentHashMap<>();
    // first element = back layer
    List<RenderableID<?>> layers = new CopyOnWriteArrayList<>();
    List<RenderableID<?>> layersView = Collections.unmodifiableList(layers);
    // default backdrop 0
    AtomicInteger backdropIndex = new AtomicInteger();

    AtomicReference<State> state = new AtomicReference<>(State.NEW);

    AtomicInteger width = new AtomicInteger(640);
    AtomicInteger height = new AtomicInteger(360);

    AtomicBoolean suppressRedraw = new AtomicBoolean();
    AtomicInteger fpsLim = new AtomicInteger(60);
    AtomicInteger tpsLim = new AtomicInteger(240);

    Lock renderablesLock = new ReentrantLock();

    Int2ObjectMap<Image> loadedBackdrops = Int2ObjectMaps.synchronize(new Int2ObjectOpenHashMap<>());
    Int2ObjectMap<String> loadedSounds = Int2ObjectMaps.synchronize(new Int2ObjectOpenHashMap<>());

    /* *********************
     *                     *
     * Renderables general *
     *                     *
     ***********************/

    /**
     * Registers a new {@link Sprite} with the given ID.
     *
     * @param spriteId the sprite's ID
     * @param sprite   the main sprite
     * @return this {@code Stage}, for chaining {@code registerXxx(...)} calls
     * @throws NullPointerException     if any argument is {@code null}
     * @throws IllegalStateException    if there already is a sprite with the given ID
     * @throws IllegalArgumentException if the given sprite is already registered in a different stage
     */
    public Stage registerSprite(String spriteId, Sprite sprite) {
        Objects.requireNonNull(spriteId, "sprite id");
        Objects.requireNonNull(sprite, "sprite");
        var parent = spriteAcc.getParent(sprite);
        if (parent != null) {
            throw new IllegalArgumentException(
                    "The given sprite already has an ID '" + parent.right().spriteId()
                    + "' in stage with ID '" + parent.left().id + "'"
            );
        }
        renderablesLock.lock();
        try {
            if (sprites.containsKey(spriteId)) {
                throw new IllegalStateException("A sprite with ID '" + spriteId + "' is already registered");
            }
            Int2ObjectMap<Sprite> map = new Int2ObjectOpenHashMap<>();
            map.put(0, sprite);
            sprites.put(spriteId, map);
            addSpriteToLayers(spriteId, 0);
            spriteAcc.attach(sprite, this, spriteId, 0);
            log.debug("[Stage id={}] Registered new sprite with ID '{}'", id, spriteId);
            return this;
        } finally {
            renderablesLock.unlock();
        }
    }


    /**
     * {@return the main sprite with the given ID}
     *
     * @param spriteId the sprite ID
     * @throws NullPointerException     if the given ID is {@code null}
     * @throws IllegalArgumentException if there is no sprite with the given ID
     */
    public Sprite getMainSprite(String spriteId) {
        return getSprite(spriteId, 0);
    }

    /**
     * Returns the sprite with the given sprite ID and clone ID. Note that the main sprite
     * always has the clone ID {@code 0}.
     *
     * @param spriteId the sprite ID
     * @param cloneId  the clone ID
     * @return the sprite identified by the given IDs
     * @throws NullPointerException     if the given ID is {@code null}
     * @throws IllegalArgumentException if there is no sprite with the given sprite ID or clone ID
     */
    public Sprite getSprite(String spriteId, int cloneId) {
        Objects.requireNonNull(spriteId, "sprite id");
        renderablesLock.lock();
        try {
            checkSpriteId(spriteId);
            Sprite result = sprites.get(spriteId).get(cloneId);
            if (result == null) {
                throw new IllegalArgumentException("No clone of sprite " + spriteId + " with clone ID " + cloneId);
            }
            return result;
        } finally {
            renderablesLock.unlock();
        }
    }

    /**
     * Unregisters the sprite with the given ID, i.e. removes it and its clones from the stage.
     *
     * @param spriteId the sprite ID
     * @return an immutable view of the removed sprites by clone ID; {@code 0} clone ID represents the
     * main sprite
     * @throws NullPointerException     if the sprite ID is {@code null}
     * @throws IllegalArgumentException if there is no such sprite with the given ID
     */
    public Int2ObjectMap<Sprite> unregisterSprite(String spriteId) {
        Objects.requireNonNull(spriteId, "sprite id");
        renderablesLock.lock();
        try {
            checkSpriteId(spriteId);
            Int2ObjectMap<Sprite> result = Int2ObjectMaps.unmodifiable(sprites.remove(spriteId));
            layers.removeIf(id -> id instanceof SpriteID(String thatSpriteId, int _) && thatSpriteId.equals(spriteId));
            result.keySet().forEach((int cloneId) -> spriteAcc.detach(result.get(cloneId)));
            log.debug("[Stage id={}] Unregistered sprite with ID {}", id, spriteId);
            return result;
        } finally {
            renderablesLock.unlock();
        }
    }

    /**
     * Registers an arbitrary renderable object with the given ID. There must be a renderer available for
     * the object's type to register successfully.
     * <p>To register sprites, use {@link #registerSprite(String, Sprite)} instead; they're a special case of renderable objects.
     *
     * @param id the object's ID
     * @param obj   the object
     * @return this {@code Stage}, for chaining {@code registerXxx(...)} calls
     * @throws NullPointerException     if any argument is {@code null}, or if the object is not renderable
     * @throws IllegalStateException    if there already is an object with the given ID
     * @throws IllegalArgumentException if the given object is a sprite
     */
    public Stage registerRenderable(String id, Object obj) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(obj, "object");

        if (obj instanceof Sprite) {
            throw new IllegalArgumentException("Cannot register a sprite as a generic renderable object");
        }
        context.get(RendererRegistry.class).get(obj.getClass()); // throws if no renderer for the object

        renderablesLock.lock();
        try {
            if (renderables.containsKey(id)) {
                throw new IllegalStateException("An object with ID '" + id + "' is already registered");
            }
            renderables.put(id, obj);
            addObjToLayers(id);
            log.debug("[Stage id={}] Registered new renderable object with ID '{}'", this.id, id);
            return this;
        } finally {
            renderablesLock.unlock();
        }
    }

    /**
     * {@return the renderable object with the given ID} This method does not check for sprites.
     *
     * @param id the object ID
     * @throws NullPointerException     if the given ID is {@code null}
     * @throws IllegalArgumentException if there is no object with the given ID
     * @throws ClassCastException if the object cannot be case to requested type
     * @param <T> the requested type of the object
     */
    @SuppressWarnings("unchecked")
    public <T> T getRenderable(String id) {
        Objects.requireNonNull(id, "id");
        renderablesLock.lock();
        try {
            checkObjId(id);
            return (T) renderables.get(id);
        } finally {
            renderablesLock.unlock();
        }
    }

    /**
     * Unregisters the renderable object with the given ID, i.e. removes it from the stage.
     *
     * @param id the object ID
     * @return the unregistered object
     * @throws NullPointerException     if the object ID is {@code null}
     * @throws IllegalArgumentException if there is no such object with the given ID
     * @throws ClassCastException if the object cannot be case to requested type
     * @param <T> the requested type of the object
     */
    @SuppressWarnings("unchecked")
    public <T> T unregisterRenderable(String id) {
        Objects.requireNonNull(id, "id");
        renderablesLock.lock();
        try {
            checkObjId(id);
            Object result = renderables.remove(id);
            log.debug("[Stage id={}] Unregistered renderable object with ID {}", this.id, id);
            return (T) result;
        } finally {
            renderablesLock.unlock();
        }
    }

    /* *********************
     *                     *
     *   Sprites cloning   *
     *                     *
     ***********************/

    /**
     * Creates a clone of the sprite with the given ID. The clone is immediately added to this stage.
     * <p><i>Note for Scratchers: Unlike in Scratch, the clone's initial layer will be front instead of back.</i>
     *
     * @param spriteId the sprite ID
     * @return the clone ID of the new clone
     * @throws IllegalArgumentException if there is no sprite with the given ID
     * @throws NullPointerException     if the given ID is {@code null}
     */
    public int createClone(String spriteId) {
        Objects.requireNonNull(spriteId, "sprite id");
        renderablesLock.lock();
        try {
            checkSpriteId(spriteId);
            Int2ObjectMap<Sprite> map = sprites.get(spriteId);
            Sprite mainSprite = map.get(0);
            int newCloneId = generateCloneId(map);
            Sprite cloneSprite = mainSprite.copy();
            map.put(newCloneId, cloneSprite);
            addSpriteToLayers(spriteId, newCloneId);
            spriteAcc.attach(cloneSprite, this, spriteId, newCloneId);
            log.debug("[Stage id={}] Cloned sprite with ID '{}', new clone ID: {}", id, spriteId, newCloneId);
            return newCloneId;
        } finally {
            renderablesLock.unlock();
        }
    }

    /**
     * Deletes a clone with the given clone ID of the sprite with the given ID. If there is no clone with the given
     * clone ID, this method does nothing.
     *
     * @param spriteId the main sprite ID
     * @param cloneId  the clone ID
     * @throws NullPointerException     if the sprite ID is {@code null}
     * @throws IllegalArgumentException if there is no sprite with the given ID, or the clone ID is {@code 0}, which represents
     *                                  the main sprite (use {@link #unregisterSprite(String)} to remove the main sprite with clones)
     */
    public void deleteClone(String spriteId, int cloneId) {
        Objects.requireNonNull(spriteId, "sprite id");
        if (cloneId == 0) {
            throw new IllegalArgumentException("Cannot delete main sprite");
        }
        renderablesLock.lock();
        try {
            checkSpriteId(spriteId);
            Int2ObjectMap<Sprite> map = sprites.get(spriteId);
            layers.remove(new SpriteID(spriteId, cloneId));
            spriteAcc.detach(map.remove(cloneId));
            log.debug("[Stage id={}] Deleted clone with ID {} of sprite with ID '{}'", id, cloneId, spriteId);
        } finally {
            renderablesLock.unlock();
        }
    }

    /**
     * Deletes all clones of the sprite with the given ID. If the sprite has no clones, this method
     * does nothing.
     *
     * @param spriteId the main sprite ID
     * @throws NullPointerException     if the sprite ID is {@code null}
     * @throws IllegalArgumentException if there is no sprite with the given ID
     */
    public void deleteAllClones(String spriteId) {
        Objects.requireNonNull(spriteId, "sprite id");
        renderablesLock.lock();
        try {
            checkSpriteId(spriteId);
            Int2ObjectMap<Sprite> map = sprites.get(spriteId);
            map.keySet().intStream()
                    .filter(cloneId -> cloneId != 0) // 0 represents the main sprite
                    .forEach(cloneId -> {
                        layers.remove(new SpriteID(spriteId, cloneId));
                        spriteAcc.detach(map.remove(cloneId));
                    });
            log.debug("[Stage id={}] Deleted all clones of sprite with ID '{}'", id, spriteId);
        } finally {
            renderablesLock.unlock();
        }
    }

    /* ********************
     *                    *
     *    Render order    *
     *                    *
     **********************/

    /**
     * Moves the object with the given ID to the given layer.
     *
     * @param id the renderable's ID
     * @param newLayer the new layer of the desired object, will be clamped to be in range {@code [0; renderable count)}
     * @throws NullPointerException     if ID is {@code null}
     * @throws IllegalArgumentException if no object/sprite with the given ID was found
     * @see RenderableID
     */
    public void moveToLayer(RenderableID<?> id, int newLayer) {
        Objects.requireNonNull(id, "id");
        renderablesLock.lock();
        try {
            checkId(id);
            doMoveToLayer(layers.indexOf(id), newLayer);
        } finally {
            renderablesLock.unlock();
        }
    }

    /**
     * Moves the object with the given ID to the front layer.
     * <p>Equivalent to {@code moveToLayer(id, getLayers().size() - 1)}.
     *
     * @param id the renderable's ID
     * @throws NullPointerException     if ID is {@code null}
     * @throws IllegalArgumentException if no object/sprite with the given ID was found
     * @see RenderableID
     */
    public void moveToFrontLayer(RenderableID<?> id) {
        moveToLayer(id, layers.size() - 1);
    }

    /**
     * Moves the object with the given ID to the front layer.
     * <p>Equivalent to {@code moveToLayer(id, 0)}.
     *
     * @param id the renderable's ID
     * @throws NullPointerException     if ID is {@code null}
     * @throws IllegalArgumentException if no object/sprite with the given ID was found
     * @see RenderableID
     */
    public void moveToBackLayer(RenderableID<?> id) {
        moveToLayer(id, 0);
    }

    /**
     * Moves the object with the given ID {@code delta} count of layers. Negative {@code delta}
     * stands for moving backward, positive {@code delta} stands for moving forward.
     *
     * @param id the renderable's ID
     * @param delta    how much layers to move the object; moves forward if positive, or moves backward if negative,
     *                 {@code Math.abs(delta)} layers. If {@code 0}, does nothing
     * @throws NullPointerException     if {@code delta != 0 && id == null}
     * @throws IllegalArgumentException if {@code delta != 0} and no object/sprite with the given ID was found
     * @see RenderableID
     */
    public void moveByLayers(RenderableID<?> id, int delta) {
        if (delta == 0) return;
        Objects.requireNonNull(id, "id");
        renderablesLock.lock();
        try {
            checkId(id);
            int currentLayer = layers.indexOf(id);
            doMoveToLayer(currentLayer, currentLayer + delta);
        } finally {
            renderablesLock.unlock();
        }
    }

    /**
     * Returns an immutable {@link List} view which represents in which order to render the objects (in other words,
     * the objects' layers). Whenever an object's layer is updated, it is reflected in the view returned by this method.
     *
     * @return a view over this stage's objects' layers
     * @see #getSprite(String, int)
     * @see #getRenderable(String)
     * @see RenderableID
     */
    public List<RenderableID<?>> getLayers() {
        return layersView;
    }


    /* ****************************
     *                            *
     *  Miscellaneous properties  *
     *                            *
     ******************************/

    /**
     * {@return the current width of this stage}
     */
    public int getWidth() {
        return width.get();
    }

    /**
     * {@return the current height of this stage}
     */
    public int getHeight() {
        return height.get();
    }

    /**
     * Sets the width for this stage to the given value.
     *
     * @param newWidth the new width
     * @throws IllegalArgumentException if the new width is non-positive
     */
    public void setWidth(int newWidth) {
        setSize(newWidth, getHeight());
    }

    /**
     * Sets the new height for this stage to the given value.
     *
     * @param newHeight the new height
     * @throws IllegalArgumentException if the new height are non-positive
     */
    public void setHeight(int newHeight) {
        setSize(getWidth(), newHeight);
    }

    /**
     * Sets the width and height for this stage to the given values.
     *
     * @param newWidth  the new width
     * @param newHeight the new height
     * @throws IllegalArgumentException if either width or height are non-positive
     */
    public void setSize(int newWidth, int newHeight) {
        if (newWidth <= 0) {
            throw new IllegalArgumentException("width is non-positive: " + newWidth);
        }
        if (newHeight <= 0) {
            throw new IllegalArgumentException("height is non-positive: " + newHeight);
        }
        width.set(newWidth);
        height.set(newHeight);
    }

    // not public API
    void setSuppressRedraw(boolean newValue) {
        suppressRedraw.set(newValue);
    }

    // not public API
    boolean isSuppressRedraw() {
        return suppressRedraw.get();
    }

    /**
     * {@return the current framerate limit} It is not guaranteed that the actual framerate would be equal to this value;
     * this is just the upper bound.
     */
    public int getFPSLimit() {
        return fpsLim.get();
    }

    /**
     * Sets the current framerate limit to the given value.
     * It is not guaranteed that the actual framerate would be equal to this value; this is just the upper bound.
     *
     * @param fpsLimit the new framerate limit
     * @return the old framerate limit
     */
    public int setFPSLimit(int fpsLimit) {
        return fpsLim.getAndSet(fpsLimit);
    }

    /**
     * {@return the current tick rate limit} It is not guaranteed that the actual tick rate would be equal to this value;
     * this is just the upper bound.
     */
    public int getTPSLimit() {
        return tpsLim.get();
    }

    /**
     * Sets the current tick rate limit to the given value.
     * It is not guaranteed that the actual tick rate would be equal to this value; this is just the upper bound.
     *
     * @param tpsLimit the new tick rate limit
     * @return the old tick rate limit
     */
    public int setTPSLimit(int tpsLimit) {
        return tpsLim.getAndSet(tpsLimit);
    }

    /* *******************
     *                   *
     *    Stage state    *
     *                   *
     *********************/


    /**
     * Represents the state of a stage.
     */
    public enum State {
        /**
         * The stage has never been started yet.
         */
        NEW,
        /**
         * The stage has been started and is preparing to run.
         */
        PREPARING,
        /**
         * The stage has been started and is running.
         */
        RUNNING,
        /**
         * The stage has been started before, and it's stopping.
         */
        STOPPING,
        /**
         * The stage has been started before, but it's now stopped. Can be restarted at this point.
         */
        STOPPED
    }

    /**
     * Returns the current state of this stage.
     *
     * @return this stage's state, never {@code null}
     * @see State
     */
    public State getState() {
        return state.get();
    }

    /**
     * Fires the start event on this stage, then, after its dispatch completes,
     * starts the stage's loop thread. Doesn't do anything if the stage is already running or stopping. Returns immediately.
     *
     * @return a {@link CompletableFuture} that completes when the {@link StartEvent} was dispatched by every listener
     * and the loop thread was started.
     */
    public CompletableFuture<Void> start() {
        State current = state.get();
        if ((current == State.NEW || current == State.STOPPED) && state.compareAndSet(current, State.PREPARING)) {
            log.trace("[Stage id={}] Preparing to run...", id);
            return context.get(EventDispatcher.class).fireEvent(eventAcc.newStartEvent(this))
                    .thenRun(() -> {
                        loopThread = createLoopThread();
                        loopThread.start();
                        // state set to RUNNING in the thread
                    });
        }
        return CompletableFuture.completedFuture(null);
    }

    @NonFinal
    Thread loopThread;

    /**
     * Fires the stop event on this stage, then, after its dispatch completes,
     * stops the stage's loop thread. Returns immediately.
     *
     * @return a {@link CompletableFuture} that completes when the {@link StageStateChangeEvent.StopEvent} was dispatched by every listener
     * and the loop thread was stopped.
     */
    public CompletableFuture<Void> stop() {
        State current = state.get();
        if (current == State.RUNNING && state.compareAndSet(current, State.STOPPING)) {
            log.trace("[Stage id={}] Stopping...", id);
            return context.get(EventDispatcher.class).fireEvent(eventAcc.newStopEvent(this))
                    .thenRun(() -> {
                        try {
                            if (loopThread != Thread.currentThread()) { // prevent deadlock
                                loopThread.interrupt();
                                loopThread.join();
                            }
                        } catch (InterruptedException _) {
                        } finally {
                            loopThread = null;
                            state.set(State.STOPPED);
                            log.trace("[Stage id={}] Stopped.", id);
                        }
                    });
        }
        return CompletableFuture.completedFuture(null);
    }

    /* *********************
     *                     *
     *  Backdrops, sounds  *
     *                     *
     ***********************/

    /**
     * Sets the backdrop index to the given one. This action is not guaranteed to be done since event listeners
     * can cancel the event. This method does not wait for the event to be processed by listeners.
     * <p><i>Note for Scratchers: Unlike in Scratch, the first backdrop index value is {@code 0}.</i>
     *
     * @param index the backdrop index
     * @throws IndexOutOfBoundsException if no backdrop with the given index was found
     */
    public void setBackdrop(int index) {
        setBackdrop(index, false);
    }

    /**
     * Sets the backdrop index to the given one. This action is not guaranteed to be done since event listeners
     * can cancel the event.
     * <p><i>Note for Scratchers: Unlike in Scratch, the first backdrop index value is {@code 0}.</i>
     *
     * @param index            the backdrop index
     * @param waitForListeners whether to wait until the event was processed by listeners
     * @throws IndexOutOfBoundsException if no backdrop with the given index was found
     */
    public void setBackdrop(int index, boolean waitForListeners) {
        Objects.checkIndex(index, getAssets().texturesByIndex().size());
        int oldIndex = backdropIndex.get();
        BackdropChangeEvent.Before event = new BackdropChangeEvent.Before(this, oldIndex, index);
        try {
            context.get(EventDispatcher.class).fireEventAndWait(event);
        } finally {
            index = event.newBackdropId(); // newBackdropId is mutable
            if (event.isCancelled()) {
                log.info("{}: setBackdrop({}) was cancelled", this, index);
            } else {
                backdropIndex.set(index);
                var future = context.get(EventDispatcher.class).fireEvent(new BackdropChangeEvent.After(this, oldIndex, index));
                if (waitForListeners) future.join();
            }
        }
    }

    /**
     * Increments the backdrop index, wrapping around if necessary.
     */
    public void incrementBackdrop() {
        int size = assets.texturesByIndex().size();
        backdropIndex.getAndUpdate(index -> (index + 1) % size);
    }

    /**
     * Decrements the backdrop index, wrapping around if necessary.
     */
    public void decrementBackdrop() {
        int size = assets.texturesByIndex().size();
        backdropIndex.getAndUpdate(index -> (index - 1 + size) % size);
    }

    /**
     * Sets the backdrop name to the given one. This action is not guaranteed to be done since event listeners
     * can cancel the event. This method does not wait for the event to be processed by listeners.
     *
     * @param name the backdrop name
     * @throws IndexOutOfBoundsException if no backdrop with the given name was found
     * @throws NullPointerException      if backdrop name is {@code null}
     */
    public void setBackdrop(String name) {
        setBackdrop(name, false);
    }

    /**
     * Sets the backdrop name to the given one. This action is not guaranteed to be done since event listeners
     * can cancel the event.
     *
     * @param name             the backdrop name
     * @param waitForListeners whether to wait until the event was processed by listeners
     * @throws IndexOutOfBoundsException if no backdrop with the given name was found
     * @throws NullPointerException      if backdrop name is {@code null}
     */
    public void setBackdrop(String name, boolean waitForListeners) {
        Objects.requireNonNull(name, "backdrop name");
        setBackdrop(assets.texturesIndexesByName().getInt(name), waitForListeners);
    }

    /**
     * {@return the current backdrop index}
     * <p><i>Note for Scratchers: This method matches the functionality of "backdrop number" block.</i>
     */
    public int getBackdropIndex() {
        return backdropIndex.get();
    }

    /**
     * {@return the current backdrop name}
     */
    public String getBackdropName() {
        return getAssets().texturesByIndex().get(backdropIndex.get()).name();
    }

    /**
     * Draws the current backdrop onto the given canvas.
     * @param canvas the canvas
     * @throws NullPointerException if canvas is {@code null}
     */
    public void drawBackdrop(RenderCanvas canvas) {
        canvas.save();
        canvas.setIdentity();
        GraphicsUtils.drawImageOriginCenter(canvas, getCurrentBackdropImage(), 0, 0, ORIGINAL_SIZE, ORIGINAL_SIZE);
        canvas.restore();
    }

    /**
     * Starts playing a sound with the given name.
     *
     * @param soundName the sound name
     * @return the control ID of the sound. Can be used to stop the sound or change its effects.
     * @throws IndexOutOfBoundsException if there is no sound with the given name in assets.
     */
    public String startSound(String soundName) {
        return startSound(soundName, false);
    }

    /**
     * Starts playing a sound with the given name.
     *
     * @param soundName   the sound name
     * @param waitForDone whether to wait until the sound finished playing. If set to {@code true}, the return value
     *                    is essentially useless.
     * @return the control ID of the sound. Can be used to stop the sound or change its effects.
     * @throws IndexOutOfBoundsException if there is no sound with the given name in assets.
     */
    public String startSound(String soundName, boolean waitForDone) {
        AudioManager audioManager = context.get(AudioManager.class);
        String soundId = loadedSounds.computeIfAbsent(
                assets.soundsIndexesByName().getInt(soundName),
                index -> {
                    Path location = assets.soundsByIndex().get(index).location();
                    if (!audioManager.hasLoadedSound(location)) {
                        try {
                            audioManager.loadSound(location);
                        } catch (IOException e) {
                            log.error("Failed to load sound: {}", location, e);
                        }
                    }
                    return audioManager.createStaticSoundInstance(location).left();
                }
        );
        SoundInstance<?> sound = audioManager.getSoundInstance(soundId);
        sound.play();
        if (waitForDone) {
            waitUntil(() -> sound.getState() == SoundInstance.State.STOPPED);
        }
        return soundId;
    }

    /* ********************
     *                    *
     *    Private API     *
     *                    *
     **********************/

    /**
     * {@inheritDoc}
     *
     * @return {@inheritDoc}
     */
    @Override
    protected Map<String, Variable<?>> createVariables() {
        return new ConcurrentHashMap<>();
    }

    /**
     * Moves whatever sprite at layer {@code currentLayer} to {@code newLayer}. Assume that the {@link #renderablesLock}
     * is acquired.
     *
     * @param currentLayer the current (old) layer
     * @param newLayer     the new layer, will be clamped to be in the bounds
     */
    private void doMoveToLayer(int currentLayer, int newLayer) {
        layers.add(Mth.clamp(newLayer, 0, layers.size() - 1), layers.remove(currentLayer));
    }

    /**
     * Adds the sprite with the given ID and clone ID to the front layer. Assume that the {@link #renderablesLock}
     * is acquired.
     */
    private void addSpriteToLayers(String spriteId, int cloneId) {
        layers.addLast(new SpriteID(spriteId, cloneId));
    }

    /**
     * Adds the object with the given ID to the front layer. Assume that the {@link #renderablesLock}
     * is acquired.
     */
    private void addObjToLayers(String id) {
        layers.addLast(new OtherID(id));
    }

    /**
     * Throws IllegalArgumentException if the ID is absent
     */
    private void checkSpriteId(String spriteId) {
        if (!sprites.containsKey(spriteId)) {
            throw new IllegalArgumentException("No sprite with ID " + spriteId);
        }
    }

    /**
     * Throws IllegalArgumentException if the ID is absent
     */
    private void checkId(RenderableID<?> id) {
        if (id instanceof SpriteID(String spriteId, int cloneId)){
            checkSpriteId(spriteId, cloneId);
        } else if (id instanceof OtherID(String objId)) {
            checkObjId(objId);
        }
    }

    /**
     * Throws IllegalArgumentException if the sprite ID or clone ID is absent
     */
    private void checkSpriteId(String spriteId, int cloneId) {
        checkSpriteId(spriteId);
        if (!sprites.get(spriteId).containsKey(cloneId)) {
            throw new IllegalArgumentException("No clone of sprite " + spriteId + " with clone ID " + cloneId);
        }
    }

    /**
     * Throws IllegalArgumentException if the ID is absent
     */
    private void checkObjId(String id) {
        if (!renderables.containsKey(id)) {
            throw new IllegalArgumentException("No object with ID " + id);
        }
    }

    /**
     * Creates a loop thread for this stage that continuously fires {@link TickEvent TickEvents} until one of them is cancelled
     * or {@link #stop()} is called.
     *
     * @return a new virtual thread
     */
    private Thread createLoopThread() {
        return Thread.ofVirtual()
                .name("stage#" + id + "-loop")
                .unstarted(() -> {
                    state.set(State.RUNNING);
                    log.trace("[Stage id={}] Running...", id);
                    try {
                        AppContextHolder.initContext(context); // init global context for this thread
                    } catch (IllegalStateException _) {
                    } // already initialized; ignore
                    EventDispatcher dispatcher = context.get(EventDispatcher.class);
                    long prevTickTime = System.nanoTime();
                    long lastTickTime = prevTickTime;
                    long tpsLimit = tpsLim.get();

                    log.trace("[Stage id={}] Entering loop...", id);
                    while (!Thread.interrupted()) {
                        if (dispatcher.hasListenersFor(TickEvent.class)) {
                            TickEvent event = new TickEvent(this, (double) (lastTickTime - prevTickTime) / NANOS_PER_MILLISECOND);
                            try {
                                dispatcher.fireEventAndWait(event);
                            } finally {
                                prevTickTime = lastTickTime;
                                lastTickTime = System.nanoTime();
                            }
                            if (event.isCancelled()) {
                                break;
                            }
                            WaitUtils.waitFor(MILLIS_PER_SECOND / tpsLimit - (lastTickTime - prevTickTime) / NANOS_PER_MILLISECOND);
                            tpsLimit = tpsLim.get();
                        } else {
                            WaitUtils.waitFor(MILLIS_PER_SECOND / tpsLimit);
                            if (tpsLimit > 5) {
                                tpsLimit /= 2;
                            }
                        }
                    }
                    stop(); // only joins the loop thread if the loop thread is NOT the current thread, so no deadlocks
                });
    }

    /**
     * Clone ID generator that avoids collisions.
     */
    private static int generateCloneId(Int2ObjectMap<Sprite> map) {
        int newCloneId;
        do {
            newCloneId = Constants.RANDOM.nextInt();
        } while (map.containsKey(newCloneId)); // avoid collisions
        return newCloneId;
    }

    /**
     * Returns an image respective to the current backdrop.
     */
    Image getCurrentBackdropImage() {
        return loadedBackdrops.computeIfAbsent(
                getBackdropIndex(),
                idx -> {
                    GraphicsManager graphicsManager = context.get(GraphicsManager.class);
                    Path imgPath = assets.texturesByIndex().get(idx).location();
                    return graphicsManager.hasLoadedImage(imgPath)
                            ? graphicsManager.getLoadedImage(imgPath)
                            : graphicsManager.loadImage(imgPath, true);
                }
        );
    }
}
