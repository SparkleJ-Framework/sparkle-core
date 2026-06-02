package net.fokinatorr.sparkle.graphics.render.renderer;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.graphics.render.surface.RenderingSurface;
import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.phys2d.impl.*;
import net.fokinatorr.sparkle.util.Mth;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;

import static lombok.AccessLevel.PRIVATE;
import static net.fokinatorr.sparkle.graphics.render.RenderCanvas.ORIGINAL_SIZE;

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
     *
     * @param obj the object
     * @param ctx the rendering context
     * @return the object's 2D bounds
     * @see RenderingSurface
     */
    Hitbox2D getBounds(T obj, RenderingContext ctx);

    /**
     * A simple implementation of {@link Renderer} which draws {@link Renderable} objects.
     * It is possible to extend this class and add custom functionality.
     * @param <T> the type this renderer can draw
     */
    class ForRenderable<T extends Renderable> implements Renderer<T> {

        /**
         * {@inheritDoc} The default implementation renders the object into a sub-canvas,
         * then submits the image with the object's preferred {@linkplain Renderable#getPreferredCanvasSize size}
         * and its {@linkplain Renderable#getGraphicEffects graphic effects}.
         * @param obj {@inheritDoc}
         * @param canvas {@inheritDoc}
         */
        @Override
        public void render(T obj, RenderCanvas canvas) {
            canvas.save();
            canvas.setEffects(obj.getGraphicEffects());
            Point2D
                    dim = canvas.getDimensions(),
                    prefLayerDim = obj.getPreferredCanvasSize(canvas.getContext());
            try (RenderCanvas layer = canvas.createSubCanvas(
                    Mth.clamp(1, prefLayerDim.x(), dim.x()),
                    Mth.clamp(1, prefLayerDim.y(), dim.y())
            )) {
                obj.render(layer);
                layer.submitImage(0, 0, ORIGINAL_SIZE, ORIGINAL_SIZE);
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
         *
         * @param obj {@inheritDoc}
         * @param ctx
         * @return {@inheritDoc}
         */
        @Override
        public Hitbox2D getBounds(T obj, RenderingContext ctx) {
            return Hitbox2D.never();
        }
    }

    /**
     * An implementation of {@link Renderer} which draws {@link Renderable2D} objects,
     * applying respective transformations.
     * It is possible to extend this class and add custom functionality.
     * @param <T> the type this renderer can draw
     */
    @Slf4j
    class ForRenderable2D<T extends Renderable2D> extends ForRenderable<T> {

        @Override
        public void render(T obj, RenderCanvas canvas) {
            canvas.save();
            RenderingContext ctx = canvas.getContext();

            double rotation = obj.getRotation(ctx);
            double scaleX = obj.getScreenScaleX(ctx), scaleY = obj.getScreenScaleY(ctx);
            if (rotation % 360 != 0 || scaleX != 1 || scaleY != 1) {
                double anchorX = obj.getAnchorX(ctx), anchorY = obj.getAnchorY(ctx);
                canvas.translate(-anchorX, -anchorY);
                canvas.rotate(obj.getRotation(ctx));
                canvas.scale(obj.getScreenScaleX(ctx), obj.getScreenScaleY(ctx));
                canvas.translate(obj.getScreenX(ctx) + anchorX, obj.getScreenY(ctx) + anchorY);
            } else {
                canvas.translate(obj.getScreenX(ctx), obj.getScreenY(ctx));
            }

            // Draw
            super.render(obj, canvas);
            canvas.restore();
        }

        /**
         * {@inheritDoc} The default implementation calls the object's
         * {@link Renderable2D#getBounds(RenderingContext) getBounds()} method and transforms it as needed.
         *
         * @param obj {@inheritDoc}
         * @param ctx
         * @return {@inheritDoc}
         */
        @Override
        public Hitbox2D getBounds(T obj, RenderingContext ctx) {
            AffineTransform affine = new AffineTransform();

            double anchorX = obj.getAnchorX(ctx), anchorY = obj.getAnchorY(ctx);
            affine.translate(-anchorX, -anchorY);
            affine.rotate(obj.getRotation(ctx));
            affine.scale(obj.getScreenScaleX(ctx), obj.getScreenScaleY(ctx));
            affine.translate(obj.getScreenX(ctx) + anchorX, obj.getScreenY(ctx) + anchorY);

            return obj.getBounds(ctx).transform(affine);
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

        @Override
        public void render(T obj, RenderCanvas canvas) {
            super.render(obj, canvas);
            renderHitbox(getBounds(obj, canvas.getContext()), canvas);
        }

        private void renderHitbox(Hitbox2D hitbox, RenderCanvas canvas) {
            switch (hitbox) {
                case ShapeHitbox2D hb -> fillShape(hb.shape(), canvas);
                case AlwaysHitbox2D _ -> {
                    canvas.save();
                    canvas.setStrokeARGB(fillColor);
                    canvas.setFillARGB(fillColor);
                    canvas.fillRect(Point2D.ZERO, canvas.getDimensions());
                    canvas.restore();
                }
                case TransformedHitbox2D thb -> {
                    canvas.save();
                    canvas.mulTransform(thb.transform());
                    renderHitbox(thb.delegate(), canvas);
                    canvas.restore();
                }
                case NeverHitbox2D _ -> {
                }
                case NotHitbox2D hb -> hb.createArea().ifPresentOrElse(
                        area -> fillShape(area, canvas),
                        () -> hb.delegate().createArea().ifPresent(area -> {
                            // NotHitbox's delegate is usually finite
                            Point2D dimensions = canvas.getDimensions();
                            Area negated = new Area(new Rectangle2D.Double(0, 0, dimensions.x(), dimensions.y()));
                            negated.subtract(area);
                            fillShape(negated, canvas);
                        })
                );
                default -> hitbox.createArea().ifPresent(area -> fillShape(area, canvas));
            }
        }

        private void fillShape(Shape shape, RenderCanvas canvas) {
            canvas.save();
            canvas.setStrokeARGB(outlineColor);
            canvas.setFillARGB(fillColor);
            canvas.fillShape(shape);
            canvas.restore();
        }
    }
}
