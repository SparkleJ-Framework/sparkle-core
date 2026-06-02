package net.fokinatorr.sparkle.graphics.render.renderer;

import net.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.phys2d.Point2D;

/**
 * A renderable object is an object that knows how to draw itself. Objects of this type are
 * by default drawn into a separate {@link RenderCanvas#createSubCanvas sub-canvas} of the
 * {@link #getPreferredCanvasSize preferred size} and the resulting image is drawn in the top-left corner
 * with the renderable's properties (e.g. graphic effects, translation, scaling) applied.
 * <p>This base interface has these methods: {@link #render(RenderCanvas)} for drawing, {@link #isVisible()}
 * for checking visibility, and {@link #getGraphicEffects()} for getting and editing graphic effects.
 */
public interface Renderable {

    /**
     * Render this object onto the given canvas. The canvas's size will not be more than
     * values returned by {@link #getPreferredCanvasSize(RenderingContext)}.
     * @param canvas the canvas
     */
    void render(RenderCanvas canvas);

    /**
     * Returns preferred dimensions of the object's render. If a dimension
     * exceeds the canvas's dimension, the latter one is used instead.
     * <p>Note: This method should not modify the given context in any way to avoid sudden side effects.
     * @param ctx the rendering context
     * @return the preferred dimensions
     */
    Point2D getPreferredCanvasSize(RenderingContext ctx);

    /**
     * Checks if this object is visible. This method is used as a hint for skipping rendering of this object.
     * @return whether this object must be rendered
     */
    boolean isVisible();

    /**
     * Returns the graphic effect map to apply to this object's render. The map
     * is mutable and can be also used to edit graphic effects.
     * @return the graphic effect map of this object
     */
    GraphicEffectMap getGraphicEffects();
}
