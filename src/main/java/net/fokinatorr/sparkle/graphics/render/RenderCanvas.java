package net.fokinatorr.sparkle.graphics.render;

import net.fokinatorr.sparkle.effect.graphics.GraphicEffect;
import net.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import net.fokinatorr.sparkle.graphics.ARGB;
import net.fokinatorr.sparkle.graphics.BlendMode;
import net.fokinatorr.sparkle.graphics.image.Image;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.Objects;

/**
 * A canvas for 2D rendering operations.
 * <p>
 * This interface provides methods for drawing shapes and images, applying transformations,
 * setting styling properties, and managing clipping regions. It maintains a state
 * stack that can be saved and restored using {@link #save()} and {@link #restore()}.
 * <p><b>Note: When images and shapes are uploaded into GPU memory, they're typically cached using
 * identity semantics (comparing by reference, not value), so custom renderers are expected to cache constantly
 * used images/shapes and treat them as immutable objects to prevent data consistency issues.</b>
 * 
 * <h2>Coordinate System</h2>
 * The coordinate system uses floating-point coordinates where {@code (0, 0)} is typically the
 * top-left corner of the rendering surface. Positive X extends right and positive Y extends down.
 * <p><i><b>Note for Scratchers</b>: This is different from Scratch's coordinate system. In Scratch, {@code (0, 0)}
 * is the center of the stage, positive X values extend right and positive Y values extend up. To get
 * the center coordinates, use {@link #getDimensions()} to get the width &amp; height of the canvas
 * and divide these values by 2. Vanilla renderers handle conversion between these systems automatically;
 * custom renderers must do this manually.</i>
 * 
 * <h2>Graphics State</h2>
 * The render canvas maintains a state that includes:
 * <ul>
 *   <li>Current transformation matrix ({@link #translate translation}, {@link #rotate rotation}, {@link #scale scaling})</li>
 *   <li>Current {@link #setFillARGB fill} and {@link #setStrokeARGB stroke} colors</li>
 *   <li>{@link #setLineWidth Line width}</li>
 *   <li>{@link #setAlpha Alpha} (transparency) value</li>
 *   <li>{@link #setBlendMode Blend mode}</li>
 *   <li>{@link #setEffects Graphic effects}</li>
 *   <li>Current {@link #clip clipping region}</li>
 * </ul>
 * This state can be pushed onto the stack with {@link #save()} and popped &amp; restored with {@link #restore()}.
 * 
 * <h2>Color Representation</h2>
 * Colors are represented as ARGB integers where:
 * <ul>
 *   <li>Bits 0-7: <span style="background-color: #000000; color: rgba(255, 255, 255, 0.5);">Alpha</span> (opacity)
 *   component (0 = fully transparent, 255 = fully opaque)</li>
 *   <li>Bits 8-15: <span style="color: #FF0000">Red</span> component</li>
 *   <li>Bits 16-23: <span style="color: #00FF00">Green</span> component</li>
 *   <li>Bits 24-31: <span style="color: #0000FF">Blue</span> component</li>
 * </ul>
 * 
 * <h2>Blend Modes</h2>
 * Blend modes control how new pixels are combined with existing pixels in the framebuffer.
 * Available modes include:
 * <ul>
 *   <li>{@link BlendMode#ADD}: Adds color components together</li>
 *   <li>{@link BlendMode#BLEND_SUBTRACT}: Subtracts color components (true subtractive)</li>
 *   <li>{@link BlendMode#RGB_SUBTRACT}: Subtracts RGB components, adds alpha (layered subtractive)</li>
 *   <li>{@link BlendMode#BLEND_MULTIPLY}: Multiplies all components (true multiplicative)</li>
 *   <li>{@link BlendMode#RGB_MULTIPLY}: Multiplies RGB components, adds alpha (layered multiplicative)</li>
 * </ul>
 *
 * <h4>See {@link ARGB} for utility methods to work with ARGB colors, an explanation of layered/true blending types,
 * and more info about ARGB format.</h4>
 * 
 * <h2>Resource Management</h2>
 * The render canvas may hold native resources that should be released by calling {@link #close()}.
 * 
 * @see ARGB
 * @see BlendMode
 * @see NonThrowingAutoCloseable
 */
public interface RenderCanvas extends NonThrowingAutoCloseable {

    /**
     * Pass this constant to width / height arguments of {@link #drawImage(Image, double, double, double, double)}
     * to prefer the original width / height of the image.
     */
    double ORIGINAL_SIZE = -1;

    // Drawing
    
    /**
     * Draws an image at the specified position with the given size.
     * <p>If either dimension is set to {@link #ORIGINAL_SIZE}, then the image's respective dimension is used.
     * 
     * @param image the image to draw
     * @param x the X coordinate of the top-left corner
     * @param y the Y coordinate of the top-left corner
     * @param w the preferred width of the image or {@link #ORIGINAL_SIZE}
     * @param h the preferred height of the image  or {@link #ORIGINAL_SIZE}
     * @throws NullPointerException if image is {@code null}
     * @throws IllegalArgumentException if dimensions are negative, or if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     * ({@link #ORIGINAL_SIZE} for coordinates doesn't count since it's a special value)
     * @see #drawImage(Image, Point2D, Point2D)
     */
    void drawImage(Image image, double x, double y, double w, double h);

    /**
     * Draws an outline of the specified shape as specified in {@link #drawShape(Shape)} and fills it using the current
     * {@link #setFillARGB fill color} and {@link #setBlendMode blend mode}.
     * 
     * @param shape the shape to fill
     * @throws NullPointerException if shape is {@code null}
     * @see #drawShape(Shape)
     * @see #setFillARGB(int)
     * @see #setBlendMode(BlendMode)
     */
    void fillShape(Shape shape);

    /**
     * Draws the outline of the specified shape using the current {@link #setStrokeARGB stroke color},
     * {@link #setLineWidth line width} and {@link #setBlendMode blend mode}.
     * 
     * @param shape the shape to draw
     * @throws NullPointerException if shape is {@code null}
     * @see #setStrokeARGB(int)
     * @see #setLineWidth(double)
     * @see #setBlendMode(BlendMode)
     */
    void drawShape(Shape shape);
    
    // <editor-fold desc="-- convenience methods for drawing --" defaultstate="collapsed">

    /**
     * Vector version of {@link #drawImage(Image, double, double, double, double)}.
     * @param image the image to draw
     * @param topLeft the top-left corner coordinates
     * @param deltaSize the preferred dimensions of the image
     * @throws NullPointerException if any argument is {@code null}
     */
    default void drawImage(Image image, Point2D topLeft, Point2D deltaSize) {
        drawImage(image, topLeft.x(), topLeft.y(), deltaSize.x(), deltaSize.y());
    }

    /**
     * Draws an outline of a rectangle with the given position and dimensions as specified in {@link #drawShape(Shape)} and fills it
     * as specified in {@link #fillShape(Shape)}.
     * @param x the X coordinate of the top-left corner
     * @param y the Y coordinate of the top-left corner
     * @param w the width of the rectangle
     * @param h the height of the rectangle
     * @throws IllegalArgumentException if dimensions are negative, or if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     * @see #drawShape(Shape)
     * @see #fillShape(Shape)
     */
    default void fillRect(double x, double y, double w, double h) {
        fillShape(new Rectangle2D.Double(x, y, w, h));
    }
    /**
     * Vector version of {@link #fillRect(double, double, double, double)}.
     * @param topLeft the top-left corner coordinates
     * @param deltaSize the size dimensions of the rectangle
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if dimensions are negative, or if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     */
    default void fillRect(Point2D topLeft, Point2D deltaSize) {
        fillRect(topLeft.x(), topLeft.y(), deltaSize.x(), deltaSize.y());
    }
    /**
     * Draws an outline of a rectangle with the given position and dimensions as specified in {@link #drawShape(Shape)}.
     * @param x the X coordinate of the top-left corner
     * @param y the Y coordinate of the top-left corner
     * @param w the width of the rectangle
     * @param h the height of the rectangle
     * @throws IllegalArgumentException if coordinates or dimensions are negative, {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     * @see #drawShape(Shape)
     */
    default void drawRect(double x, double y, double w, double h) {
        drawShape(new Rectangle2D.Double(x, y, w, h));
    }
    /**
     * Vector version of {@link #drawRect(double, double, double, double)}.
     * @param topLeft the top-left corner coordinates
     * @param deltaSize the size dimensions of the rectangle
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if dimensions are negative, or if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     */
    default void drawRect(Point2D topLeft, Point2D deltaSize) {
        drawRect(topLeft.x(), topLeft.y(), deltaSize.x(), deltaSize.y());
    }
    /**
     * Draws a line from one position to another as specified in {@link #drawShape(Shape)}.
     * @param x1 the X coordinate of the first position
     * @param y1 the Y coordinate of the first position
     * @param x2 the X coordinate of the second position
     * @param y2 the Y coordinate of the second position
     * @throws IllegalArgumentException if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     * @see #drawShape(Shape)
     */
    default void drawLine(double x1, double y1, double x2, double y2) {
        drawShape(new Line2D.Double(x1, y1, x2, y2));
    }
    /**
     * Vector version of {@link #drawLine(double, double, double, double)}.
     * @param first the first position
     * @param second the second position
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     */
    default void drawLine(Point2D first, Point2D second) {
        drawLine(first.x(), first.y(), second.x(), second.y());
    }
    /**
     * Draws an outline of an oval with the given position and dimensions as specified in {@link #drawShape(Shape)} and fills it
     * as specified in {@link #fillShape(Shape)}.
     * @param x the X coordinate of the top-left corner
     * @param y the Y coordinate of the top-left corner
     * @param w the width of the oval
     * @param h the height of the oval
     * @throws IllegalArgumentException if dimensions are negative, or if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     * @see #drawShape(Shape)
     * @see #fillShape(Shape)
     */
    default void fillOval(double x, double y, double w, double h) {
        fillShape(new Ellipse2D.Double(x, y, w, h));
    }
    /**
     * Vector version of {@link #fillOval(double, double, double, double)}.
     * @param topLeft the top-left corner coordinates
     * @param deltaSize the size dimensions of the oval
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if dimensions are negative, or if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     */
    default void fillOval(Point2D topLeft, Point2D deltaSize) {
        fillOval(topLeft.x(), topLeft.y(), deltaSize.x(), deltaSize.y());
    }
    /**
     * Draws an outline of an oval with the given position and dimensions as specified in {@link #drawShape(Shape)}.
     * @param x the X coordinate of the top-left corner
     * @param y the Y coordinate of the top-left corner
     * @param w the width of the oval
     * @param h the height of the oval
     * @throws IllegalArgumentException if dimensions are negative, or if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     * @see #drawShape(Shape)
     */
    default void drawOval(double x, double y, double w, double h) {
        drawShape(new Ellipse2D.Double(x, y, w, h));
    }

    /**
     * Vector version of {@link #drawOval(double, double, double, double)}.
     * @param topLeft the top-left corner coordinates
     * @param deltaSize the size dimensions of the oval
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if dimensions are negative, or if any argument is {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     */
    default void drawOval(Point2D topLeft, Point2D deltaSize) {
        drawOval(topLeft.x(), topLeft.y(), deltaSize.x(), deltaSize.y());
    }
    // </editor-fold>

    // State management

    /**
     * Saves the current graphics state (transformations, styling, clipping) onto a stack.
     * The state can be restored later using {@link #restore()}.
     * 
     * @see #restore()
     * @see #translate(double, double)
     * @see #rotate(double)
     * @see #scale(double, double)
     */
    void save();

    /**
     * Restores the most recently saved graphics state from the stack.
     * This reverts all transformations, styling, and clipping to their values when
     * {@link #save()} was last called.
     * 
     * @throws IllegalStateException if the state stack is empty
     * @see #save()
     */
    void restore();

    /**
     * Resets the current graphics state to default values. Useful for finer control over texture/primitive position,
     * rotation, scale, etc.
     */
    void setIdentity();

    /**
     * Translates the coordinate system by the specified amounts (subsequent drawing operations will be offset by {@code (dx, dy)}).
     * @param dx the distance to translate along X axis
     * @param dy the distance to translate along Y axis
     */
    void translate(double dx, double dy);

    /**
     * Translates the coordinate system by the specified delta vector.
     * @param delta the translation amount vector point
     * @throws NullPointerException if delta is {@code null}
     */
    default void translate(Point2D delta) {
        Objects.requireNonNull(delta, "delta");
        translate(delta.x(), delta.y());
    }

    /**
     * Rotates the coordinate system around the origin by the specified angle (subsequent drawing operations will be rotated).
     * <p><i>Note for Scratchers: In Scratch, the rotation angle is relative to the upper part of the vertical axis (0 degrees is
     * facing up, 90 degrees is no rotation, etc.). In the context of graphics, for convenience’s sake (and because
     * there's usually no front face like with Scratch's built-in costumes), a different system is used:
     * 0 degrees means no rotation, positive values rotate clockwise and negative values - counterclockwise.
     * Conversion between these systems happens automatically in vanilla classes, but custom renderers need to do this manually.</i>
     * @param degrees the angle of rotation in degrees (0 or multiples of 360 mean no rotation)
     */
    void rotate(double degrees);

    /**
     * Scales the coordinate system by the specified factors.
     * Subsequent drawing operations will have their coordinates multiplied by (sx, sy).
     * 
     * @param sx the scaling factor for the X axis
     * @param sy the scaling factor for the Y axis
     * @throws IllegalArgumentException if sx or sy is/are 0, {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     */
    void scale(double sx, double sy);

    /**
     * Scales the coordinate system by the specified delta vector.
     * @param delta the scale factor vector point
     * @throws NullPointerException if delta is {@code null}
     * @throws IllegalArgumentException if any vector component is 0, {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     */
    default void scale(Point2D delta) {
        Objects.requireNonNull(delta, "delta");
        scale(delta.x(), delta.y());
    }

    /**
     * Multiplies the coordinate system by the specified affine transform matrix.
     * @param at the transform matrix
     * @throws NullPointerException if transform matrix is {@code null}
     */
    void mulTransform(AffineTransform at);

    /**
     * Sets the fill color for shape filling operations.
     * This color will be used by subsequent calls to {@link #fillShape(Shape)} and convenience methods.
     * 
     * @param argb the ARGB color value (see {@link ARGB})
     * @see #fillShape(Shape)
     * @see #setBlendMode(BlendMode)
     * @see ARGB
     */
    void setFillARGB(int argb);

    /**
     * Sets the stroke color for shape outline drawing operations.
     * This color will be used by subsequent calls to {@link #drawShape(Shape)} and convenience methods.
     * 
     * @param argb the ARGB color value (see {@link ARGB})
     * @see #drawShape(Shape)
     * @see #setBlendMode(BlendMode)
     * @see ARGB
     */
    void setStrokeARGB(int argb);

    /**
     * Sets the line width for stroke operations.
     * This width will be used by subsequent calls to {@link #drawShape(Shape)} and convenience methods.
     * 
     * @param width the line width in coordinate units (must be positive)
     * @throws IllegalArgumentException if width is non-positive, {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     */
    void setLineWidth(double width);

    /**
     * Sets the alpha (transparency) value for all drawing operations.
     * This value is combined with the alpha components of fill/stroke colors.
     * A value of 0 means fully transparent, 255 (-1) means fully opaque.
     * 
     * @param alpha the alpha value (0-255 unsigned)
     * @see #setFillARGB(int)
     * @see #setStrokeARGB(int)
     */
    // ARGB.alpha(int) returns byte, so we respect that here
    void setAlpha(byte alpha);

    /**
     * Sets the blend mode for combining source pixels with destination pixels.
     * The blend mode affects all drawing operations including shape filling/drawing and image drawing.
     * 
     * @param mode the blend mode to use
     * @throws NullPointerException if mode is {@code null}
     * @see BlendMode
     * @see #drawImage(Image, double, double, double, double)
     * @see #fillShape(Shape)
     * @see #drawShape(Shape)
     */
    void setBlendMode(BlendMode mode);

    /**
     * Sets the graphic effects map to apply to subsequent drawing operations.
     * <p><i>Note: Spatial distortion effects can't be applied to vector content (shapes, text); effects
     * that can be applied to them are: {@link GraphicEffect#HUE_SHIFT HUE_SHIFT}, {@link GraphicEffect#BRIGHTNESS BRIGHTNESS}
     * and {@link GraphicEffect#FADE FADE}. Use {@link #createSubCanvas(double, double)} and {@link #submitImage(double, double, double, double)}
     * to apply spatial distortion to vector elements.</i>
     * @param effects the effect map
     */
    void setEffects(GraphicEffectMap effects);

    /**
     * Sets the current clipping region to the given rectangular path.
     *
     * @param x X coordinate of top-left corner
     * @param y Y coordinate of top-left corner
     * @param w width
     * @param h height
     * @throws IllegalArgumentException if w or h is/are non-positive,
     * or if any argument is negative, {@link Double#isInfinite infinite} or {@link Double#NaN NaN}
     *
     * @see #resetClip()
     * @see #translate(double, double)
     * @see #rotate(double)
     * @see #scale(double, double)
     */
    void clip(double x, double y, double w, double h);

    /**
     * Resets the clipping region to the default (typically the entire rendering surface).
     * After calling this method, all drawing operations will not be clipped (except by
     * the bounds of the rendering surface itself).
     *
     * @see #clip(double, double, double, double)
     */
    void resetClip();

    // Sub-canvases

    /**
     * Creates a new sub-canvas that renders into an offscreen buffer.
     * <p>
     * All drawing operations on the returned canvas are isolated and rasterized
     * into a procedural image when closed. The result can be drawn onto the parent canvas via
     * {@link #submitImage(double, double, double, double)}.
     * <p>
     * This enables:
     * <ul>
     *   <li>Coherent application of graphic effects</li>
     *   <li>Layered rendering</li>
     *   <li>Reusable render passes</li>
     * </ul>
     *
     * Example:
     * <pre>{@code
     * try (RenderCanvas layer = canvas.createSubCanvas(200, 200)) {
     *     layer.setFillArgb(ARGB.RED);
     *     layer.fillRect(10, 10, 50, 50);
     *     layer.drawOval(30, 30, 40, 40);
     *     // If "canvas" has graphic effects, they'll be applied to the whole image, not to each component separately!
     *     layer.submitImage(100, 100, 200, 200);
     * }
     * }</pre>
     *
     * @param width  the width of the sub-canvas
     * @param height the height of the sub-canvas
     * @return a new render canvas targeting an offscreen buffer
     * @throws IllegalArgumentException if either dimension exceeds this canvas's respective dimension or is non-positive
     */
    RenderCanvas createSubCanvas(double width, double height);

    /**
     * Checks whether this canvas is a sub-canvas. If {@code true}, then {@link #submitImage(double, double, double, double)} can be safely called.
     *
     * @return {@code true} for sub-canvases, {@code false} for the main canvas
     */
    default boolean isSubCanvas() {
        return false;
    }

    /**
     * Draws the final rendered image on the parent canvas as described in {@link #drawImage drawImage()}, if this canvas is a sub-canvas.
     * @param x the X coordinate of the top-left corner
     * @param y the Y coordinate of the top-left corner
     * @param w the preferred width of the image or {@link #ORIGINAL_SIZE}
     * @param h the preferred height of the image or {@link #ORIGINAL_SIZE}
     * @throws IllegalStateException if this canvas is not a sub-canvas
     * @see #isSubCanvas()
     */
    default void submitImage(double x, double y, double w, double h) {
        throw new IllegalStateException("This canvas is not a sub-canvas");
    }

    /**
     * Vector version of {@link #submitImage(double, double, double, double)}.
     *
     * @param topLeft   the top-left corner coordinates
     * @param deltaSize the preferred dimensions of the image
     * @throws IllegalStateException if this canvas is not a sub-canvas
     * @see #isSubCanvas()
     */
    default void submitImage(Point2D topLeft, Point2D deltaSize) {
        submitImage(topLeft.x(), topLeft.y(), deltaSize.x(), deltaSize.y());
    }

    // Getters

    /**
     * Returns a vector representing the width and height of the canvas area.
     * @return the dimensions of this canvas
     */
    Point2D getDimensions();

    /**
     * {@return the parent context of this canvas}
     */
    RenderingContext getContext();

    // Lifecycle

    /**
     * Releases any resources associated with this render canvas.
     * After calling this method, the canvas should not be used.
     * Calling this method more than once does not have any effect.
     */
    @Override
    void close();
}
