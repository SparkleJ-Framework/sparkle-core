package net.fokinatorr.sparkle.phys2d;

import net.fokinatorr.sparkle.phys.RotationMode;
import net.fokinatorr.sparkle.graphics.render.renderer.PhysicalRenderable2D;

/**
 * A physical 2-dimensional object with properties like world coordinates, direction, X/Y axis stretching,
 * and a hitbox. These properties are anchored to the object's center point.
 * <p><i>It's important to distinguish between <b>screen coordinate system</b> (SCS; origin in top-left corner; X axis right,
 * Y axis <b>down</b>) vs. <b>world coordinate system</b> (WCS; origin in the center; X axis right, Y axis <b>up</b>).</i>
 * SCS is more convenient for rendering, while WCS is preferred for physics calculations. While it's possible
 * to convert between them if bounds are known, they should NOT be mixed together to prevent confusions and sudden bugs.
 * <p>Therefore, do not implement this interface if you want a purely graphical entity!
 * @see PhysicalRenderable2D
 */
public interface Physical2D {

    /**
     * {@return the current X coordinate}
     */
    double getX();

    /**
     * {@return the current Y coordinate}
     */
    double getY();

    /**
     * {@return the current direction in degrees} The direction is relative to the upper vertical axis: {@code 0}
     * means facing up, {@code 90} means no rotation.
     */
    double getDirection();

    /**
     * {@return the rotation mode} The returned value changes how this object gets rendered depending on the
     * {@linkplain #getDirection() direction}.
     * @see RotationMode
     */
    RotationMode getRotationMode();

    /**
     * {@return the X axis stretch in percents} If you don't want to apply stretch, return {@code 100} (100% stretch - no change).
     */
    double getStretchX();

    /**
     * {@return the Y axis stretch in percents} If you don't want to apply stretch, return {@code 100} (100% stretch - no change).
     */
    double getStretchY();

    /**
     * Returns this object's collision box, as if without any transformations applied.
     * @return the collision box
     */
    Hitbox2D getHitbox();
}
