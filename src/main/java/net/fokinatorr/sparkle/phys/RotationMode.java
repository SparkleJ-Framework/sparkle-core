package net.fokinatorr.sparkle.phys;

import net.fokinatorr.sparkle.phys2d.Physical2D;
import net.fokinatorr.sparkle.stage.sprite.Sprite;

/**
 * Changes the way a physical object should be transformed depending on its {@linkplain Physical2D#getDirection() direction} value.
 * <p><i>Note for Scratchers: This enum brings functionality similar to the "rotation style" feature of sprites.</i>
 */
public enum RotationMode {
    /**
     * Apply rotation normally (default mode in {@link Sprite}).
     */
    ALL_AROUND,
    /**
     * Apply no rotation <b>and</b> mirror horizontally if sine of direction is negative.
     */
    LEFT_RIGHT,
    /**
     * Apply no rotation.
     * <p><i>Note for Scratchers: This mode functions similarly to "don't rotate" rotation style in Scratch.
     * It was named "no rotation" for grammar accuracy.</i>
     */
    NO_ROTATION,
    /**
     * Apply rotation normally <b>and</b> mirror vertically if sine of direction is negative.
     */
    LOOK_AT,
    /**
     * Apply no rotation <b>and</b> mirror <i>vertically</i> if cosine of direction is negative.
     */
    UP_DOWN
}
