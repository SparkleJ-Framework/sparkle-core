package ru.fokinatorr.sparkle.graphics.render.renderer;

import ru.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import ru.fokinatorr.sparkle.graphics.render.RenderCanvas;

/**
 * A renderable object is an object that knows how to draw itself.
 * <p>This base interface has these methods: {@link #render(RenderCanvas)} for drawing, {@link #isVisible()}
 * for checking visibility, and {@link #getGraphicEffects()} for getting and editing graphic effects.
 */
public interface Renderable {

    /**
     * Render this object onto the given canvas.
     * @param canvas the canvas
     */
    void render(RenderCanvas canvas);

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
