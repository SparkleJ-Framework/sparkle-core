package ru.fokinatorr.sparkle.graphics.render.renderer;

import ru.fokinatorr.sparkle.phys2d.Hitbox2D;
import ru.fokinatorr.sparkle.stage.sprite.Sprite;

/**
 * A 2-dimensional {@link Renderable renderable} object is a physical 2-dimensional object with a hitbox, position, direction, and size (X and Y axis stretches).
 *
 * @see Sprite Sprite - a general-purpose 2D renderable
 */
public interface Renderable2D extends Renderable {

    /**
     * {@return the current X coordinate}
     */
    double getX();

    /**
     * {@return the current Y coordinate}
     */
    double getY();

    /**
     * {@return the current direction in angles} The direction is relative to the upper vertical axis: {@code 0}
     * means facing up, {@code 90} means no rotation. The minimal value is {@code -180} and the maximal value is
     * {@code 180} (both of these mean facing down).
     */
    double getDirection();

    /**
     * {@return the X axis stretch in percents} If you don't want to apply stretch, return {@code 100} (100% stretch - no change).
     */
    double getStretchX();

    /**
     * {@return the Y axis stretch in percents} If you don't want to apply stretch, return {@code 100} (100% stretch - no change).
     */
    double getStretchY();

    /**
     * Returns this object's collision box. This can be used to check what object was clicked, what objects intersect, etc.
     * The hitbox's center is relative to current coordinates.
     * @return the collision box
     */
    Hitbox2D getHitbox();
}
