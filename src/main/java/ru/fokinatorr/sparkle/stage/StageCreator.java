package ru.fokinatorr.sparkle.stage;

import ru.fokinatorr.sparkle.assets.Assets;
import ru.fokinatorr.sparkle.event.input.Key;
import ru.fokinatorr.sparkle.graphics.render.RenderingContext;
import ru.fokinatorr.sparkle.stage.sprite.Sprite;

import ru.fokinatorr.sparkle.event.input.KeyboardEvent;

/**
 * A factory interface for controlled creation and customization of {@link Stage} instances.
 * <p>
 * Direct instantiation of {@link Stage} via constructor is restricted because:
 * <ul>
 *   <li>Stages are tightly bound to a {@link RenderingContext} and must be managed by the graphics system</li>
 *   <li>Uncontrolled creation could lead to resource leaks or inconsistent state</li>
 * </ul>
 * <p>
 * Implementations of this interface provide:
 * <ol>
 *   <li>The {@link Assets} bundle required for loading images, sounds, and other media during stage setup</li>
 *   <li>Custom configuration logic applied <i>after</i> the stage is constructed</li>
 * </ol>
 * <p>
 * This pattern ensures that stages are:
 * <ul>
 *   <li>Created with proper dependencies</li>
 *   <li>Configured in a consistent, testable way</li>
 *   <li>Integrated safely into the rendering lifecycle</li>
 * </ul>
 * <h3>Example usage</h3>
 * <pre>{@code
 * public class MyGameStage implements StageCreator {
 *     private final Assets assets;
 *
 *     public MyGameStage(Assets assets) {
 *         this.assets = assets;
 *     }
 *
 *     @Override
 *     public Assets getStageAssets() {
 *         return assets;
 *     }
 *
 *     private static final Assets PLAYER_ASSETS = ...;
 *
 *     @Override
 *     public void customize(Stage stage) {
 *         Sprite player = new Sprite(PLAYER_ASSETS);
 *         player.setCostume("idle");
 *         stage.registerSprite("player", player);
 *
 *         stage.setBackdrop("sky_blue");
 *         Global.when(KeyboardEvent.KeyPressedEvent.class, e -> {
 *             if (e.stage() == stage && e.key() == Key.SPACE) {
 *                 player.jump();
 *             }
 *         });
 *         // ...
 *     }
 * }
 * }</pre>
 *
 * @see RenderingContext#getStage()
 * @see KeyboardEvent.KeyPressedEvent
 * @see Stage
 * @see Sprite
 * @see Key
 */
public interface StageCreator {

    /**
     * Returns the assets bundle used by this stage (backdrops and sounds).
     *
     * @return the non-{@code null} assets bundle for this stage
     */
    Assets getStageAssets();

    /**
     * Customizes the given stage after construction.
     * <p>
     * This method is called immediately after the stage is instantiated,
     * allowing implementors to:
     * <ul>
     *   <li>Add sprites and UI elements</li>
     *   <li>Set backdrop</li>
     *   <li>Register event listeners</li>
     *   <li>Configure physics or camera settings</li>
     * </ul>
     * <p><b>Note:</b> The stage is already fully constructed and safe to use,
     * but has not yet been rendered. This is the ideal time to set up initial state.
     *
     * @param stage the stage to customize, never {@code null}
     * @throws NullPointerException if {@code stage} is {@code null}
     */
    void customize(Stage stage);
}