package ru.fokinatorr.sparkle.graphics.render.renderer;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import ru.fokinatorr.sparkle.graphics.image.Image;
import ru.fokinatorr.sparkle.graphics.render.RenderCanvas;
import ru.fokinatorr.sparkle.phys2d.Hitbox2D;
import ru.fokinatorr.sparkle.phys2d.Point2D;

import java.util.Map;
import java.util.WeakHashMap;

import static lombok.AccessLevel.PRIVATE;

/**
 * A renderer is an object that can render a specific type of objects. The objects don't have to
 * implement {@link Renderable}. This interface allows for dynamic rendering implementations.
 * @param <T> the type this renderer can draw
 * @see ForRenderable
 * @see ForRenderable2D
 * @see ForRenderable2DWithHitbox
 * @see Renderable
 */
public interface Renderer<T> {

    /**
     * Render the given object onto the given canvas.
     * @param obj the object to render
     * @param canvas the canvas
     */
    void render(T obj, RenderCanvas canvas);

    /**
     * Checks if the given object is visible. This method is used as a hint for skipping rendering of the object.
     * @param obj the object to check
     * @return whether the object should be rendered
     */
    boolean isVisible(T obj);

    /**
     * Returns the boundaries of the given object on a 2D surface.
     * @param obj the object
     * @return the object's 2D bounds
     * @see ru.fokinatorr.sparkle.graphics.render.surface.RenderingSurface
     */
    Hitbox2D getBounds(T obj);

    /**
     * A simple implementation of {@link Renderer} which draws {@link Renderable} objects.
     * It is possible to extend this class and add custom functionality.
     * @param <T> the type this renderer can draw
     */
    class ForRenderable<T extends Renderable> implements Renderer<T> {

        /**
         * {@inheritDoc} The default implementation calls the object's {@link Renderable#render(RenderCanvas) render()} method.
         * @param obj {@inheritDoc}
         * @param canvas {@inheritDoc}
         */
        @Override
        public void render(T obj, RenderCanvas canvas) {
            canvas.save();
            canvas.setEffects(obj.getGraphicEffects());
            Point2D dim = canvas.getDimensions();
            try (RenderCanvas layer = canvas.createSubCanvas(dim.x(), dim.y())) {
                obj.render(layer);
                canvas.drawImage(layer.getFinalImage(), 0, 0, dim.x(), dim.y());
            }
            canvas.restore();
        }

        /**
         * {@inheritDoc} The default implementation calls the object's {@link Renderable#isVisible() isVisible()} method.
         * @param obj {@inheritDoc}
         * @return {@inheritDoc}
         */
        @Override
        public boolean isVisible(T obj) {
            return obj.isVisible();
        }

        /**
         * {@inheritDoc} The default implementation returns {@link Hitbox2D#never()}.
         * @param obj {@inheritDoc}
         * @return {@inheritDoc}
         */
        @Override
        public Hitbox2D getBounds(T obj) {
            return Hitbox2D.never();
        }
    }

    /**
     * An implementation of {@link Renderer} which draws {@link Renderable2D} objects,
     * applying respective transformations.
     * It is possible to extend this class and add custom functionality.
     * @param <T> the type this renderer can draw
     */
    class ForRenderable2D<T extends Renderable2D> extends ForRenderable<T> {

        @Override
        public void render(T obj, RenderCanvas canvas) {
            canvas.save();
            canvas.translate(obj.getX(), obj.getY());
            canvas.rotate(obj.getDirection() - 90); // Convert from face direction to relative rotation
            canvas.scale(obj.getStretchX() / 100, obj.getStretchY() / 100); // Convert from percentage to coefficients
            super.render(obj, canvas);
            canvas.restore();
        }

        /**
         * {@inheritDoc} The default implementation call the object's {@link Renderable2D#getHitbox() getHitbox()} method.
         * @param obj {@inheritDoc}
         * @return {@inheritDoc}
         */
        @Override
        public Hitbox2D getBounds(T obj) {
            return obj.getHitbox();
        }
    }

    /**
     * An implementation of {@link Renderer} which draws a {@link Renderable2D} and its hitbox on top.
     * It is possible to extend this class and add custom functionality.
     * @param <T> the type this renderer can draw
     */
    @Getter
    @RequiredArgsConstructor
    @FieldDefaults(makeFinal = true, level = PRIVATE)
    class ForRenderable2DWithHitbox<T extends Renderable2D> extends ForRenderable2D<T> {

        /**
         * The outline color of the hitbox's area, in ARGB format.
         */
        int outlineColor;
        /**
         * The fill color of the hitbox's area, in ARGB format.
         */
        int fillColor;
        Map<Hitbox2D, Renderable2D> hitboxRenderers = new WeakHashMap<>(); // avoid constant recreation of hitbox renderers


        @Override
        public void render(T obj, RenderCanvas context) {
            super.render(obj, context);
            Renderable2D hitboxRenderer = hitboxRenderers.computeIfAbsent(obj.getHitbox(), hitbox -> hitbox.asRenderable(outlineColor, fillColor));
            hitboxRenderer.render(context);
        }
    }
}
