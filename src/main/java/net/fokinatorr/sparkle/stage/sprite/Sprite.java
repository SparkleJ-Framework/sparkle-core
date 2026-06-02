package net.fokinatorr.sparkle.stage.sprite;

import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceObjectImmutablePair;
import lombok.AccessLevel;
import lombok.NonNull;
import lombok.experimental.FieldDefaults;
import lombok.experimental.PackagePrivate;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.assets.Assets;
import net.fokinatorr.sparkle.audio.AudioManager;
import net.fokinatorr.sparkle.audio.SoundInstance;
import net.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import net.fokinatorr.sparkle.effect.sounds.SoundEffectMap;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.graphics.render.renderer.PhysicalRenderable2D;
import net.fokinatorr.sparkle.util.GraphicsUtils;
import net.fokinatorr.sparkle.graphics.image.RasterImage;
import net.fokinatorr.sparkle.graphics.image.VectorImage;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.phys.RotationMode;
import net.fokinatorr.sparkle.graphics.image.Image;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.graphics.render.renderer.Renderable2D;
import net.fokinatorr.sparkle.internal.access.SharedSecrets;
import net.fokinatorr.sparkle.internal.access.SpriteAccess;
import net.fokinatorr.sparkle.internal.access.StageAccess;
import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.stage.RenderableID;
import net.fokinatorr.sparkle.stage.Stage;
import net.fokinatorr.sparkle.util.WaitUtils;
import net.fokinatorr.sparkle.util.GUID;
import net.fokinatorr.sparkle.util.concurrent.atomic.AtomicDouble;
import net.fokinatorr.sparkle.util.stopwatch.InstantStopwatch;
import net.fokinatorr.sparkle.util.stopwatch.Stopwatch;
import net.fokinatorr.sparkle.variable.AbstractVariableStorage;
import net.fokinatorr.sparkle.variable.Variable;

import java.awt.geom.AffineTransform;
import java.io.IOException;
import java.io.Serial;
import java.io.Serializable;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static net.fokinatorr.sparkle.graphics.render.RenderCanvas.ORIGINAL_SIZE;
import static net.fokinatorr.sparkle.util.WaitUtils.*;

/**
 * A general-purpose {@link Renderable2D 2D renderable} with Scratch-like API.
 * Holds info like position, rotation, etc. Also has several basic operations.
 * <p>On a {@link Stage}, this is a special case of a 2D renderable, since {@code Stage} supports cloning sprites,
 * and thus sprites need special handling from {@code Stage}.
 * <p><i>Note for Scratchers: This class's functionality is similar to Scratch's sprites. There are some differences, for example:<br>
 * in Scratch, sprites can access the current backdrop.
 * In this implementation, the backdrop is a property of a {@code Stage}, not a {@code Sprite}.
 * So, to access the current backdrop, you should use {@link Stage#getBackdropIndex()} or {@link Stage#getBackdropName()}
 * on a {@code Stage} instance.</i>
 */
@Slf4j
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public class Sprite extends AbstractVariableStorage<String> implements Serializable, PhysicalRenderable2D {

    static {
        SharedSecrets.setSpriteAccess(new SpriteAccess() {

            @Override
            public Pair<Stage, RenderableID.SpriteID> getParent(Sprite sprite) {
                return sprite.parentStage.get();
            }

            @Override
            public void attach(Sprite sprite, Stage toStage, String spriteId, int cloneId) {
                sprite.parentStage.set(new ReferenceObjectImmutablePair<>(toStage, new RenderableID.SpriteID(spriteId, cloneId)));
                if (toStage.getRenderContext() != null) onRenderContextInitialized(sprite); // re-evaluate on resize
            }

            @Override
            public void onRenderContextInitialized(Sprite sprite) {
                sprite.parentStage.get().left().getRenderContext().onResize((_, _, _) -> sprite.loadedCostumes.clear());
            }

            @Override
            public void detach(Sprite sprite) {
                sprite.parentStage.set(null);
                sprite.loadedCostumes.clear();
            }
        });
    }

    @Serial
    private static final long serialVersionUID = -7283596994843063991L;

    AtomicDouble x = new AtomicDouble();
    AtomicDouble y = new AtomicDouble();
    AtomicDouble direction = new AtomicDouble(90);
    AtomicReference<RotationMode> rotationMode = new AtomicReference<>(RotationMode.ALL_AROUND);
    AtomicDouble stretchX = new AtomicDouble(100);
    AtomicDouble stretchY = new AtomicDouble(100);
    AtomicReference<BubbleState> bubbleState = new AtomicReference<>(BubbleState.EMPTY);
    Assets assets;
    AtomicInteger costumeIndex = new AtomicInteger(); // 0 by default
    GraphicEffectMap graphicEffectMap;
    AtomicBoolean visible = new AtomicBoolean(true);
    SoundEffectMap soundEffectMap;

    @PackagePrivate
    final AtomicReference<Pair<Stage, RenderableID.SpriteID>> parentStage = new AtomicReference<>();

    final Int2ObjectMap<CostumeInfo> loadedCostumes = Int2ObjectMaps.synchronize(new Int2ObjectOpenHashMap<>());
    final Int2ObjectMap<String> loadedSounds = Int2ObjectMaps.synchronize(new Int2ObjectOpenHashMap<>());


    /**
     * Creates a new {@code Sprite} instance.
     *
     * @param assets the assets (costumes and sounds)
     * @see Assets#fromLoaded(List, List)
     * @see Assets#resolve(Path, Path)
     */
    public Sprite(Assets assets) {
        this(assets, new GraphicEffectMap(), new SoundEffectMap());
    }

    /**
     * Internal constructor which is used in the {@link #copy()} method.
     */
    Sprite(Assets assets, GraphicEffectMap graphicEffectMap, SoundEffectMap soundEffectMap) {
        this.assets = assets;
        this.graphicEffectMap = graphicEffectMap;
        this.soundEffectMap = soundEffectMap;
    }

    /**
     * Creates and returns a deep copy of this sprite.
     *
     * @return a copy of this sprite
     */
    public Sprite copy() {
        Sprite copy = new Sprite(assets, graphicEffectMap.copy(), soundEffectMap.copy());
        copy.x.set(x.get());
        copy.y.set(y.get());
        copy.direction.set(direction.get());
        copy.rotationMode.set(rotationMode.get());
        copy.stretchX.set(stretchX.get());
        copy.stretchY.set(stretchY.get());
        copy.bubbleState.set(bubbleState.get());
        copy.costumeIndex.set(costumeIndex.get());
        copy.visible.set(visible.get());
        for (String varId : getVariables().keySet()) {
            copy.registerVariable(varId, getVariable(varId).copy());
        }
        return copy;
    }

    // motion

    /**
     * Move {@code steps} steps towards the current direction.
     *
     * @param steps steps to move
     */
    public void moveSteps(double steps) {
        double direction = Math.toRadians(this.direction.get());
        x.getAndAdd(Math.sin(direction) * steps);
        y.getAndAdd(Math.cos(direction) * steps);
    }

    /**
     * Rotates right the given count of degrees.
     *
     * @param degrees degrees to rotate right
     */
    public void rotateRight(double degrees) {
        while (true) {
            double currentDir = direction.get();
            double newDir = (currentDir + degrees) % 360;
            if (direction.compareAndSet(currentDir, newDir)) {
                break;
            }
        }
    }

    /**
     * Rotates left the given count of degrees.
     *
     * @param degrees degrees to rotate left
     */
    public void rotateLeft(double degrees) {
        rotateRight(-degrees);
    }

    /**
     * Moves to the given sprite's position.
     *
     * @param another the sprite to move to
     * @throws NullPointerException if the given sprite is {@code null}
     */
    public void copyPos(Sprite another) {
        Objects.requireNonNull(another, "The given sprite is null");
        x.set(another.getX());
        y.set(another.getY());
    }

    /**
     * Moves to the given coordinates.
     *
     * @param x the new x
     * @param y the new y
     */
    public void goTo(double x, double y) {
        this.x.set(x);
        this.y.set(y);
    }

    /**
     * Glides to the given sprite position for the given count of milliseconds.
     *
     * @param another the sprite to glide towards. The target position is not changed
     *                if this sprite moves while this one is gliding.
     * @param millis  how long to glide in milliseconds
     * @throws NullPointerException if the given sprite is {@code null}
     */
    public void glideTo(Sprite another, long millis) {
        Objects.requireNonNull(another, "The given sprite is null");
        glide(another.getX(), another.getY(), millis);
    }

    /**
     * Glides at the given position for the given count of milliseconds.
     *
     * @param targetX x position to glide towards
     * @param targetY y position to glide towards
     * @param millis  how long to glide in milliseconds
     */
    public void glide(double targetX, double targetY, long millis) {
        if (millis <= 0) {
            // Duration too short to glide.
            goTo(targetX, targetY);
        } else {
            double startX = x.get();
            double startY = y.get();
            Stopwatch stopwatch = new InstantStopwatch();
            stopwatch.start();
            while (true) {
                long timeElapsed = stopwatch.timeElapsed();
                if (timeElapsed < millis) {
                    // Move to intermediate position.
                    double frac = (double) timeElapsed / millis;
                    double dx = frac * (targetX - startX);
                    double dy = frac * (targetY - startY);
                    goTo(startX + dx, startY + dy);
                } else {
                    // Finished: move to final position.
                    goTo(targetX, targetY);
                    stopwatch.stop(); // Potentially free some memory
                    break;
                }
            }
        }
    }

    /**
     * Sets the current direction to the given value.
     *
     * @param dir the new direction
     */
    public void setDirection(double dir) {
        direction.set(dir % 360);
    }

    /**
     * Points towards the given sprite's position.
     *
     * @param another the sprite to point towards
     * @throws NullPointerException if the given sprite is {@code null}
     */
    public void pointTowards(Sprite another) {
        Objects.requireNonNull(another, "The given sprite is null");
        pointTowards(another.getX(), another.getY());
    }

    /**
     * Points towards the given position.
     *
     * @param targetX the X coordinate of the position
     * @param targetY the Y coordinate of the position
     */
    public void pointTowards(double targetX, double targetY) {
        double dx = targetX - x.get();
        double dy = targetY - y.get();
        setDirection(90 - Math.toDegrees(Math.atan2(dy, dx)));
    }

    /**
     * Adds the given value to the x coordinate.
     *
     * @param dx the delta x
     */
    public void changeX(double dx) {
        x.getAndAdd(dx);
    }

    /**
     * Sets the x coordinate to the given value.
     *
     * @param x the new x
     */
    public void setX(double x) {
        this.x.set(x);
    }

    /**
     * Adds the given value to the y coordinate.
     *
     * @param dy the delta y
     */
    public void changeY(double dy) {
        y.getAndAdd(dy);
    }

    /**
     * Sets the y coordinate to the given value.
     *
     * @param y the new y
     */
    public void setY(double y) {
        this.y.set(y);
    }

    /**
     * Rotates away from the nearest edge.
     *
     * @throws IllegalStateException if not registered to a stage
     * @see Stage#registerSprite(String, Sprite)
     */
    public void bounce() {
        Stage parent = getParentStage();
        int width = parent.getWidth(), height = parent.getHeight();
        double dir = Math.toRadians(90 - getDirection());
        double dx = Math.cos(dir), dy = -Math.sin(dir); // negative dy to point away
        // Measure distance to edges.
        // Values are positive when the sprite is far away, 0 when right on the edge, negative when the sprite is beyond.
        double
                distLeft = width / 2d + getX(),
                distTop = height / 2d - getY(),
                distRight = width / 2d - getX(),
                distBottom = height / 2d + getY();

        // Point away from the nearest edge.
        double minDist = Double.POSITIVE_INFINITY;
        if (distLeft < minDist) {
            minDist = distLeft;
        }
        if (distTop < minDist) {
            minDist = distTop;
        }
        if (distRight < minDist) {
            minDist = distRight;
        }
        if (distBottom < minDist) {
            minDist = distBottom;
        }

        if (minDist == distLeft) {
            dx = Math.max(0.2, Math.abs(dx));
        } else if (minDist == distTop) {
            dy = Math.max(0.2, Math.abs(dy));
        } else if (minDist == distRight) {
            dx = -Math.max(0.2, Math.abs(dx));
        } else {
            dy = -Math.max(0.2, Math.abs(dy));
        }
        setDirection(Math.toDegrees(Math.atan2(dy, dx)) + 90);
    }

    /**
     * Updates the rotation mode to the given value.
     *
     * @param newMode the new rotation mode
     * @throws NullPointerException if the given value is {@code null}
     */
    public void setRotationMode(RotationMode newMode) {
        Objects.requireNonNull(newMode, "The given rotation mode is null");
        rotationMode.set(newMode);
    }

    /**
     * {@return the current rotation mode}
     */
    @NonNull
    @Override
    public RotationMode getRotationMode() {
        return rotationMode.get();
    }

    /**
     * {@return the current X coordinate}
     */
    @Override
    public double getX() {
        return x.get();
    }

    /**
     * {@return the current Y coordinate}
     */
    @Override
    public double getY() {
        return y.get();
    }

    /**
     * {@return the current direction} The minimal value is {@code 0} and the maximal value is
     * {@code 360} (not inclusive).
     */
    @Override
    public double getDirection() {
        return direction.get();
    }

    // looks

    /**
     * Creates a text bubble near this sprite with the given text that lasts for the given count of milliseconds.
     * <i>Note: If any other thread executes say/think operation, the previous text bubble is discarded.</i>
     *
     * @param text   the text to appear in the bubble
     * @param millis how long the text should last
     */
    public void sayFor(String text, long millis) {
        say(text);
        removeTextBubbleAfter(millis);
    }

    /**
     * Creates a text bubble near this sprite with the given text that lasts until the next text bubble.
     * <i>Note: If any other thread executes say/think operation, the previous text bubble is discarded.</i>
     *
     * @param text the text to appear in the bubble
     */
    public void say(String text) {
        bubbleState.set(new BubbleState(text,
                BubbleState.BubbleType.SAY,
                GUID.generate()
        ));
    }

    /**
     * Creates a think cloud near this sprite with the given text that lasts for the given count of milliseconds.
     * <i>Note: If any other thread executes say/think operation, the previous text bubble is discarded.</i>
     *
     * @param text   the text to appear in the bubble
     * @param millis how long the text should last
     */
    public void thinkFor(String text, long millis) {
        think(text);
        removeTextBubbleAfter(millis);
    }

    /**
     * Creates a think cloud near this sprite with the given text that lasts until the next text bubble.
     * <i>Note: If any other thread executes say/think operation, the previous text bubble is discarded.</i>
     *
     * @param text the text to appear in the bubble
     */
    public void think(String text) {
        bubbleState.set(new BubbleState(text,
                BubbleState.BubbleType.THINK,
                GUID.generate()
        ));
    }

    private void removeTextBubbleAfter(long millis) {
        String usageId = bubbleState.get().getUsageId();
        assert usageId != null;
        waitFor(millis);
        // Only clear the bubble if it hasn't been changed before
        if (bubbleState.get().getUsageId().equals(usageId)) {
            bubbleState.set(BubbleState.EMPTY);
        }
    }

    /**
     * {@return the current text bubble state}
     */
    public BubbleState getBubbleState() {
        return bubbleState.get();
    }

    /**
     * Returns this sprite's assets (costumes and sounds).
     *
     * @return this sprite's assets
     */
    @NonNull
    public Assets getAssets() {
        return assets;
    }

    /**
     * Sets the costume index to the given one.
     * <p><i>Note for Scratchers: Unlike in Scratch, the first costume index value is {@code 0}.</i>
     *
     * @param index the costume index
     * @throws IndexOutOfBoundsException if no costume with the given index was found
     */
    public void setCostume(int index) {
        Objects.checkIndex(index, getAssets().texturesByIndex().size());
        costumeIndex.set(index);
    }

    /**
     * Sets the costume name to the given one.
     *
     * @param name the costume name
     * @throws NullPointerException      if the name is {@code null}
     * @throws IndexOutOfBoundsException if no costume with the given name was found
     */
    public void setCostume(String name) {
        Objects.requireNonNull(name, "costume name");
        // IndexOutOfBoundsException is thrown if the map returns value less than 0
        setCostume(getAssets().texturesIndexesByName().getInt(name));
    }

    /**
     * Increments the costume index, wrapping around if necessary.
     */
    public void incrementCostume() {
        int size = getAssets().texturesByIndex().size();
        costumeIndex.getAndUpdate(index -> (index + 1) % size);
    }

    /**
     * Decrements the costume index, wrapping around if necessary.
     */
    public void decrementCostume() {
        int size = getAssets().texturesByIndex().size();
        costumeIndex.getAndUpdate(index -> (index - 1 + size) % size);
    }

    /**
     * Changes the X axis stretch by the given count of percents.
     *
     * @param percents how much to change the X axis stretch
     */
    public void changeStretchX(double percents) {
        stretchX.getAndUpdate(stretch -> Math.max(0, stretch + percents));
    }

    /**
     * Changes the Y axis stretch by the given count of percents.
     *
     * @param percents how much to change the Y axis stretch
     */
    public void changeStretchY(double percents) {
        stretchY.getAndUpdate(stretch -> Math.max(0, stretch + percents));
    }

    /**
     * Changes both X and Y axis stretches by the given count of percents.
     *
     * @param percents how much to change the size
     */
    public void changeSize(double percents) {
        changeStretchX(percents);
        changeStretchY(percents);
    }

    /**
     * Sets the X axis stretch to the given value.
     *
     * @param newStretch the new X axis stretch
     */
    public void setStretchX(double newStretch) {
        stretchX.set(Math.max(0, newStretch));
    }

    /**
     * Sets the Y axis stretch to the given value.
     *
     * @param newStretch the new Y axis stretch
     */
    public void setStretchY(double newStretch) {
        stretchY.set(Math.max(0, newStretch));
    }

    /**
     * Sets both X and Y stretches to the given value.
     *
     * <p><i>Note for Scratchers: In this sprite implementation, there is no {@code getSize()},
     * since size is stored as two separate properties: {@link #getStretchX() X stretch} and
     * {@link #getStretchY() Y stretch}. If you're sure they're always equal, you can use either
     * of these properties to determine the size.</i>
     *
     * @param newSize the new size
     */
    public void setSize(double newSize) {
        setStretchX(newSize);
        setStretchY(newSize);
    }

    /**
     * Returns this sprite's graphic effect map, i.e. an object storing values of graphic effects.
     * It is mutable, i.e. can be changed.
     * <p><i>Note for Scratchers: This method can be used for both changing effect values, setting them, and clearing,
     * either all effects, or the preferred one. Example usages:</i>
     * <pre><code>
     * sprite.getGraphicEffects().put(GraphicEffect.FADE, 100.0); // Equivalent to "set ghost effect to 100" block
     * // To convert Scratch's "color" effect value to hue degrees, multiply it by 1.8
     * sprite.getGraphicEffects().increment(GraphicEffect.HUE_SHIFT, 45.0); // Equivalent to "change color effect by 25" block
     * sprite.getGraphicEffects().clear(); // Equivalent to "clear graphic effects" block
     * double pixelationValue = sprite.getGraphicEffects().getDouble(GraphicEffect.PIXELATION); // retrieve the current value without changing
     * double oldWhirlValue = sprite.getGraphicEffects().removeDouble(GraphicEffect.WHIRL); // sets the value to 0.0, returning the old value
     * </code></pre>
     *
     * @return the graphic effect map
     */
    @NonNull
    @Override
    public GraphicEffectMap getGraphicEffects() {
        return graphicEffectMap;
    }

    /**
     * Shows this sprite if the given value is {@code true}, or hides this sprite otherwise.
     * <p>When a sprite is visible, it is rendered on the stage. When it is hidden, it is not rendered,
     * but it still exists and can continue to execute code.
     * <p><i>Note for Scratchers: This method matches the functionality of "show" and "hide" blocks.</i>
     *
     * @param visible {@code true} to show this sprite, {@code false} to hide it.
     */
    public void setVisible(boolean visible) {
        this.visible.set(visible);
    }

    @Override
    public void render(RenderCanvas canvas) {
        Stage parent = canvas.getContext().getStage();
        Image costumeImg = getCurrentCostume(parent).image();
        GraphicsUtils.drawImageOriginCenter(canvas, costumeImg, 0, 0, ORIGINAL_SIZE, ORIGINAL_SIZE);
        // TODO draw the text bubble when text support added
    }

    @Override
    public Point2D getPreferredCanvasSize(RenderingContext ctx) {
        return getCurrentCostume(ctx.getStage()).canvasDim();
    }

    @Override
    public Hitbox2D getHitbox() {
        return getCurrentCostume(getParentStage()).hitbox();
    }

    /**
     * Returns whether this sprite is visible.
     * <p>A visible sprite is rendered on the stage, while a hidden sprite is not. However, a hidden sprite
     * still exists and can continue to execute code.
     *
     * @return {@code true} if this sprite is visible, {@code false} otherwise.
     */
    @Override
    public boolean isVisible() {
        return visible.get();
    }

    /**
     * {@return the current costume index}
     * <p><i>Note for Scratchers: This method matches the functionality of "costume number" block.</i>
     */
    public int getCostumeIndex() {
        return costumeIndex.get();
    }

    /**
     * {@return the current costume name}
     */
    public String getCostumeName() {
        return assets.texturesByIndex().get(costumeIndex.get()).name();
    }

    /**
     * Returns the current X axis stretch.
     *
     * @return the X axis stretch
     */
    @Override
    public double getStretchX() {
        return stretchX.get();
    }

    /**
     * Returns the current Y axis stretch.
     *
     * @return the Y axis stretch
     */
    @Override
    public double getStretchY() {
        return stretchY.get();
    }

    // sound

    /**
     * Starts playing a sound with the given name. This sprite's sound effects will be applied.
     *
     * @param soundName the sound name
     * @return the control ID of the sound. Can be used to stop the sound or change its effects.
     * @throws IndexOutOfBoundsException if there is no sound with the given name in assets.
     */
    public String startSound(String soundName) {
        return startSound(soundName, false, false);
    }

    /**
     * Starts playing a sound with the given name. This sprite's sound effects will be applied.
     *
     * @param soundName   the sound name
     * @param waitForDone whether to wait until the sound finished playing. If set to {@code true}, the return value
     *                    is essentially useless.
     * @return the control ID of the sound. Can be used to stop the sound or change its effects.
     * @throws IndexOutOfBoundsException if there is no sound with the given name in assets.
     */
    public String startSound(String soundName, boolean waitForDone) {
        return startSound(soundName, waitForDone, false);
    }

    /**
     * Starts playing a sound with the given name.
     *
     * @param soundName    the sound name
     * @param soundEffects the sound effect map to use. The changes made to the given map are reflected on the
     *                     playing sound.
     * @return the control ID of the sound. Can be used to stop the sound or change its effects.
     * @throws IndexOutOfBoundsException if there is no sound with the given name in assets.
     */
    public String startSound(String soundName, SoundEffectMap soundEffects) {
        return startSound(soundName, false, soundEffects);
    }

    /**
     * Starts playing a sound with the given name. This sprite's sound effects will be applied.
     *
     * @param soundName        the sound name
     * @param copySoundEffects whether to copy the sound effect map.
     *                         Set this to {@code true} if you do not want this sprite's sound effect map changes
     *                         to affect the sound.
     * @param waitForDone      whether to wait until the sound finished playing. If set to {@code true}, the return value
     *                         is essentially useless.
     * @return the control ID of the sound. Can be used to stop the sound or change its effects.
     * @throws IndexOutOfBoundsException if there is no sound with the given name in assets.
     */
    public String startSound(String soundName, boolean waitForDone, boolean copySoundEffects) {
        return startSound(
                soundName,
                waitForDone,
                copySoundEffects ? soundEffectMap.copy() : soundEffectMap
        );
    }

    /**
     * Starts playing a sound with the given name.
     *
     * @param soundName    the sound name
     * @param soundEffects the sound effect map to use. The changes made to the given map are reflected on the
     *                     playing sound.
     * @param waitForDone  whether to wait until the sound finished playing. If set to {@code true}, the return value
     *                     is essentially useless.
     * @return the control ID of the sound. Can be used to stop the sound or change its effects.
     * @throws IndexOutOfBoundsException if there is no sound with the given name in assets.
     */
    public String startSound(String soundName, boolean waitForDone, SoundEffectMap soundEffects) {
        AudioManager audioManager = getParentStage().getContext().get(AudioManager.class);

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
        sound.attachProperties(soundEffects);
        sound.play();
        if (waitForDone) {
            waitUntil(() -> sound.getState() == SoundInstance.State.STOPPED);
        }
        return soundId;
    }

    /**
     * Returns this sprite's sound effect map, i.e. an object storing values of sound effects.
     * It is mutable, i.e. can be changed. This is also the default sound effect map for playing sounds.
     * <p><i>Note for Scratchers: This method can be used for both changing effect values, setting them, and clearing,
     * either all effects, or the preferred one. Example usages:</i>
     * <pre><code>
     *       sprite.getSoundEffects().put(SoundEffect.VOLUME, 80.0); // Equivalent to "set volume to 80" block
     *       sprite.getSoundEffects().increment(SoundEffect.PITCH, 25.0); // Equivalent to "change pitch effect by 25" block
     *       sprite.getSoundEffects().clear(); // Equivalent to "clear sound effects" block
     *       double panValue = sprite.getSoundEffects().getDouble(SoundEffect.PAN); // retrieve the current value
     * </code></pre>
     *
     * @return the sound effect map
     */
    public SoundEffectMap getSoundEffects() {
        return soundEffectMap;
    }

    /**
     * <b>Events:</b> Methods related to event handling are not present in the Sprite class
     * because Sprites are passive targets, and not the entities that execute code.
     * Instead, event processing is the responsibility of the {@link EventDispatcher}.
     * <p>
     * <b>Controls:</b> Methods related to control flow, such as loops and conditional statements,
     * are largely handled by standard Java features. Specific Scratch control blocks are
     * addressed as follows:
     * <ol>
     *     <li>
     *         Many of the Scratch control blocks have direct equivalents in standard Java
     *         (e.g., {@code if}, {@code for}, {@code while}).
     *     </li>
     *     <li>
     *         Cloning and clone management are handled by the {@link Stage} class.
     *         See the {@link Stage#createClone(String)} and {@link Stage#deleteClone(String, int)}
     *         methods.
     *     </li>
     *     <li>
     *         The "wait for" and "wait until" blocks can be found in the {@link WaitUtils}
     *         class (also not a responsibility of the Sprite).
     *     </li>
     * </ol>
     */
    @SuppressWarnings("unused")
    private void WhyEventsAndControlsAreAbsent() {
    }

    @Override
    protected Map<String, Variable<?>> createVariables() {
        return new ConcurrentHashMap<>();
    }

    private Stage getParentStage() {
        var parentProps = parentStage.get();
        if (parentProps == null) {
            throw new IllegalStateException("Not registered in a stage");
        }

        return parentProps.left();
    }

    private CostumeInfo getCurrentCostume(Stage parent) {
        return loadedCostumes.computeIfAbsent(
                getCostumeIndex(),
                idx -> {
                    GraphicsManager graphicsManager = parent.getContext().get(GraphicsManager.class);
                    Path imgPath = assets.texturesByIndex().get(idx).location();

                    Image img = graphicsManager.hasLoadedImage(imgPath)
                            ? graphicsManager.getLoadedImage(imgPath)
                            : graphicsManager.loadImage(imgPath, true);
                    img.prepare();
                    Point2D dim = new Point2D(img.getIntrinsicWidth() * 2, img.getIntrinsicHeight() * 2);

                    Hitbox2D hb;
                    switch (img) {
                        case VectorImage vector -> {
                            List<VectorImage.Vector> vectors = vector.getVectors();
                            hb = Hitbox2D.or(
                                    vectors.stream()
                                            .map(VectorImage.Vector::vector)
                                            .map(Hitbox2D::shape)
                                            .toArray(Hitbox2D[]::new)
                            );
                        }
                        case RasterImage raster -> hb = Hitbox2D.shape(PixelContourCreator.createEdgeContour(raster.createPixelReader()));
                        default -> throw new InternalError("BUG: Missing case in image switch");
                    }
                    AffineTransform at = new AffineTransform();
                    at.translate(dim.x() / -2d, dim.y() / -2d);
                    return new CostumeInfo(img, dim, hb.transform(at));
                }
        );
    }

    /**
     * Stores sprite's behavior depending on the current costume.
     * @param image the costume image
     * @param canvasDim the canvas dimensions for the image
     * @param hitbox the hitbox matching the costume image
     */
    private record CostumeInfo(Image image, Point2D canvasDim, Hitbox2D hitbox) {}
}
