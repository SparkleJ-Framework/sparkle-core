package ru.fokinatorr.sparkle.graphics.impl;

import lombok.Data;
import lombok.NonNull;
import lombok.experimental.FieldDefaults;
import ru.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import ru.fokinatorr.sparkle.graphics.BlendMode;
import ru.fokinatorr.sparkle.graphics.render.RenderCanvas;
import ru.fokinatorr.sparkle.phys2d.Point2D;
import ru.fokinatorr.sparkle.util.Mth;

import java.awt.*;

import static lombok.AccessLevel.PRIVATE;

/**
 * Represents the current graphics state of a {@link RenderCanvas}.
 *
 * @see RenderCanvas
 * @see RenderCanvas#save()
 * @see RenderCanvas#restore()
 */
@FieldDefaults(level = PRIVATE)
@Data
public class GraphicsState {

    double translateX;
    double translateY;
    double rotationDegrees;
    double scaleX = 1.0;
    double scaleY = 1.0;

    int fillARGB = 0xFF_00_00_00; // Default black
    int strokeARGB = 0xFF_00_00_00; // Default black
    double lineWidth = 1.0;
    /**
     * Unsigned byte representing the opacity multiplier.
     * {@code 0} - fully transparent, {@code 255} ({@code -1}) - fully opaque.
     */
    byte alpha = (byte) 255;

    @NonNull
    BlendMode blendMode = BlendMode.ADD;
    @NonNull
    GraphicEffectMap effects = new GraphicEffectMap();

    Shape clip;


    /**
     * Creates a deep copy of this graphics state.
     *
     * @return a new {@code GraphicsState} with identical property values
     */
    public GraphicsState copy() {
        GraphicsState copy = new GraphicsState();
        copy.translateX = this.translateX;
        copy.translateY = this.translateY;
        copy.rotationDegrees = this.rotationDegrees;
        copy.scaleX = this.scaleX;
        copy.scaleY = this.scaleY;
        copy.fillARGB = this.fillARGB;
        copy.strokeARGB = this.strokeARGB;
        copy.lineWidth = this.lineWidth;
        copy.alpha = this.alpha;
        copy.blendMode = this.blendMode;
        copy.effects = this.effects.copy();
        copy.clip = this.clip;
        return copy;
    }

    /**
     * Sets the new X coordinate translation.
     * @param translateX the new translation
     * @throws IllegalArgumentException if translateX is infinite or NaN
     */
    public void setTranslateX(double translateX) {
        if (Double.isInfinite(translateX) || Double.isNaN(translateX)) {
            throw new IllegalArgumentException("Translation must be finite, got: " + translateX);
        }
        this.translateX = translateX;
    }

    /**
     * Sets the new Y coordinate translation.
     * @param translateY the new translation
     * @throws IllegalArgumentException if translateY is infinite or NaN
     */
    public void setTranslateY(double translateY) {
        if (Double.isInfinite(translateY) || Double.isNaN(translateY)) {
            throw new IllegalArgumentException("Translation must be finite, got: " + translateY);
        }
        this.translateY = translateY;
    }

    /**
     * Translates the state by the given deltas.
     * @param dx the X delta
     * @param dy the Y delta
     * @throws IllegalArgumentException if any argument is infinite or NaN
     */
    public void translate(double dx, double dy) {
        setTranslateX(translateX + dx);
        setTranslateY(translateY + dy);
    }

    /**
     * Sets the new rotation, in degrees.
     * @param rotationDegrees the new rotation
     * @throws IllegalArgumentException if rotationDegrees is infinite, or NaN
     */
    public void setRotationDegrees(double rotationDegrees) {
        if (Double.isInfinite(rotationDegrees) || Double.isNaN(rotationDegrees)) {
            throw new IllegalArgumentException("Rotation must be positive and finite, got: " + rotationDegrees);
        }
        this.rotationDegrees = Mth.wrapClamp(rotationDegrees, -360d, 360d);
    }

    /**
     * Adds the given delta (in degrees) to the current rotation.
     * @param dr the rotation delta
     * @throws IllegalArgumentException if dr is infinite, or NaN
     */
    public void rotate(double dr) {
        setRotationDegrees(rotationDegrees + dr);
    }

    /**
     * Sets the new X axis scale.
     * @param scaleX the new X axis scale
     * @throws IllegalArgumentException if scaleX is non-positive, infinite, or NaN
     */
    public void setScaleX(double scaleX) {
        if (scaleX <= 0 || Double.isInfinite(scaleX) || Double.isNaN(scaleX)) {
            throw new IllegalArgumentException("Scale must be positive and finite, got: " + scaleX);
        }
        this.scaleX = scaleX;
    }

    /**
     * Sets the new Y axis scale.
     * @param scaleY the new Y axis scale
     * @throws IllegalArgumentException if scaleY is non-positive, infinite, or NaN
     */
    public void setScaleY(double scaleY) {
        if (scaleY <= 0 || Double.isInfinite(scaleY) || Double.isNaN(scaleY)) {
            throw new IllegalArgumentException("Scale must be positive and finite, got: " + scaleY);
        }
        this.scaleY = scaleY;
    }

    /**
     * Scales the state by the given deltas.
     * @param sx the X axis scale delta
     * @param sy the Y axis scale delta
     * @throws IllegalArgumentException if any argument is non-positive, infinite or NaN
     */
    public void scale(double sx, double sy) {
        setScaleX(scaleX * sx);
        setScaleY(scaleY * sy);
    }

    /**
     * Sets the new line width.
     * @param lineWidth the new line width
     * @throws IllegalArgumentException if lineWidth is non-positive, infinite, or NaN
     */
    public void setLineWidth(double lineWidth) {
        if (lineWidth <= 0 || Double.isInfinite(lineWidth) || Double.isNaN(lineWidth)) {
            throw new IllegalArgumentException("Line width must be positive and finite, got: " + lineWidth);
        }
        this.lineWidth = lineWidth;
    }

    /**
     * Transforms the given point by this state's transformation matrix.
     * @param x the X coordinate
     * @param y the Y coordinate
     * @return a new {@link Point2D} with transformed coordinates
     */
    public Point2D transformPoint(double x, double y) {
        // Apply scale
        double tx = x * scaleX;
        double ty = y * scaleY;

        // Apply rotation (clockwise)
        double cos = Math.cos(Math.toRadians(rotationDegrees));
        double sin = Math.sin(Math.toRadians(rotationDegrees));
        double rx = tx * cos + ty * sin;
        double ry = -tx * sin + ty * cos;

        // Apply translation
        return new Point2D(rx + translateX, ry + translateY);
    }

    /**
     * Checks whether this state has any non-identity transformations.
     * @return true if translation, rotation, or scaling is applied
     */
    public boolean hasTransform() {
        return translateX != 0 || translateY != 0 ||
               rotationDegrees != 0 ||
               scaleX != 1.0 || scaleY != 1.0;
    }
}
