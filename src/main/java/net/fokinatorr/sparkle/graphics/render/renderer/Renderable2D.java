package net.fokinatorr.sparkle.graphics.render.renderer;

import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Physical2D;
import net.fokinatorr.sparkle.stage.sprite.Sprite;

/**
 * A 2D {@linkplain Renderable renderable} object is a 2-dimensional object with screen bounds,
 * screen translation, rotation, and X/Y axis scaling. These operations are anchored at origin in the
 * top-left corner.
 * <p>Property methods (getters) must be side-effect-free, i.e. they should not do any modifications
 * to the given rendering context or other stateful data structures to avoid unexpected side effects.
 *
 * @see Sprite Sprite - a general-purpose physical 2D renderable
 * @see Physical2D
 */
public interface Renderable2D extends Renderable {

    /**
     * {@inheritDoc}
     * The object must be rendered as if without any transformations applied.
     * @param canvas {@inheritDoc}
     */
    @Override
    void render(RenderCanvas canvas);

    /**
     * {@return the X axis translation for this object}
     * @param ctx the rendering context
     */
    double getScreenX(RenderingContext ctx);

    /**
     * {@return the Y axis translation for this object}
     * @param ctx the rendering context
     */
    double getScreenY(RenderingContext ctx);

    /**
     * {@return the X coordinate of the point to rotate and scale around}
     * Defaults to zero.
     * @param ctx the rendering context
     */
    default double getAnchorX(RenderingContext ctx) {
        return 0;
    }

    /**
     * {@return the Y coordinate of the point to rotate and scale around}
     * Defaults to zero.
     * @param ctx the rendering context
     */
    default double getAnchorY(RenderingContext ctx) {
        return 0;
    }

    /**
     * {@return the rotation in degrees for this object}
     * @param ctx the rendering context
     */
    double getRotation(RenderingContext ctx);

    /**
     * {@return the X scale coefficient for this object}
     * @param ctx the rendering context
     */
    double getScreenScaleX(RenderingContext ctx);

    /**
     * {@return the Y scale coefficient for this object}
     * @param ctx the rendering context
     */
    double getScreenScaleY(RenderingContext ctx);

    /**
     * Returns this object's on-screen bounding hitbox, as if without any transformations applied.
     * This can be used to check what object was clicked, what objects intersect, etc.
     * <p>Note: This method should not modify the given context in any way to avoid sudden side effects.
     * @param ctx the rendering context
     * @return the bounding box
     */
    Hitbox2D getBounds(RenderingContext ctx);
}
