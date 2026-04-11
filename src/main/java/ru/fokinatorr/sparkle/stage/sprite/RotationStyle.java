package ru.fokinatorr.sparkle.stage.sprite;

/**
 * Adds sprite rendering rules depending on its direction value.
 */
public enum RotationStyle {
    /**
     * Render direction as is
     */
    ALL_AROUND,
    /**
     * Render the sprite as if direction is {@code 90} and also mirror it if the direction is negative
     */
    LEFT_RIGHT,
    /**
     * Always render the sprite as if direction is {@code 90}
     */
    DO_NOT_ROTATE,
    /**
     * Same as {@link #ALL_AROUND}, but also mirror the sprite if the direction is negative
     */
    LOOK_AT,
    /**
     * Render the sprite as if direction is {@code 0} and also mirror it if the direction is negative
     */
    UP_DOWN
}
