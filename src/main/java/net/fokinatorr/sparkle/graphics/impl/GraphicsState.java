package net.fokinatorr.sparkle.graphics.impl;

import lombok.Data;
import lombok.NonNull;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import net.fokinatorr.sparkle.graphics.BlendMode;
import net.fokinatorr.sparkle.graphics.impl.TransformOp.*;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;

import java.awt.geom.AffineTransform;
import java.util.Deque;
import java.util.LinkedList;
import java.util.Objects;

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

    Deque<TransformOp> transformStack = new LinkedList<>();

    int fillARGB = 0xFF_00_00_00; // Default black
    int strokeARGB = 0xFF_00_00_00; // Default black
    double lineWidth = 1.0;
    /**
     * Unsigned byte representing the opacity multiplier.
     * {@code 0} - fully transparent, {@code 255} ({@code -1}) - fully opaque.
     */
    byte alpha = -1;

    @NonNull
    BlendMode blendMode = BlendMode.NORMAL;
    @NonNull
    GraphicEffectMap effects = new GraphicEffectMap();

    double clipX = -1;
    double clipY;
    double clipW;
    double clipH;


    /**
     * Creates a deep copy of this graphics state.
     *
     * @return a new {@code GraphicsState} with identical property values
     */
    public GraphicsState copy() {
        GraphicsState copy = new GraphicsState();
        copy.transformStack = new LinkedList<>(this.transformStack);
        copy.fillARGB = this.fillARGB;
        copy.strokeARGB = this.strokeARGB;
        copy.lineWidth = this.lineWidth;
        copy.alpha = this.alpha;
        copy.blendMode = this.blendMode;
        copy.effects = this.effects.copy();
        copy.clipX = this.clipX;
        copy.clipY = this.clipY;
        copy.clipW = this.clipW;
        copy.clipH = this.clipH;
        return copy;
    }

    /**
     * Translates the transform by the given deltas.
     * @param tx the X delta
     * @param ty the Y delta
     * @throws IllegalArgumentException if any argument is infinite or NaN
     */
    public void translate(double tx, double ty) {
        if (!Double.isFinite(tx)) {
            throw new IllegalArgumentException("Translation must be finite, got: " + tx);
        }
        if (!Double.isFinite(ty)) {
            throw new IllegalArgumentException("Translation must be finite, got: " + ty);
        }
        if (tx != 0 || ty != 0) {
            transformStack.push(new TranslateOp2D((float) tx, (float) ty));
        }
    }

    /**
     * Rotates the transform by the given amount of degrees
     * @param deg the rotation delta
     * @throws IllegalArgumentException if deg is infinite, or NaN
     */
    public void rotate(double deg) {
        if (!Double.isFinite(deg)) {
            throw new IllegalArgumentException("Rotation must be positive and finite, got: " + deg);
        }
        if (deg % 360 != 0) {
            transformStack.push(new RotateOp2D((float) deg));
        }
    }

    /**
     * Scales the transform by the given deltas.
     * @param sx the X axis scale delta
     * @param sy the Y axis scale delta
     * @throws IllegalArgumentException if any argument is non-positive, infinite or NaN
     */
    public void scale(double sx, double sy) {
        if (Math.abs(sx) == 0 || !Double.isFinite(sx)) {
            throw new IllegalArgumentException("X scale must be not zero and finite, got: " + sx);
        }
        if (Math.abs(sy) == 0 || !Double.isFinite(sy)) {
            throw new IllegalArgumentException("Y scale must be not zero and finite, got: " + sy);
        }
        if (sx != 1 || sy != 1) {
            transformStack.push(new ScaleOp2D((float) sx, (float) sy));
        }
    }

    /**
     * Multiplies the transformation by the given matrix.
     * @param at the transform matrix
     * @throws NullPointerException if transform matrix is {@code null}
     */
    public void mulTransform(AffineTransform at) {
        Objects.requireNonNull(at, "transform matrix");

        double tx = at.getTranslateX(), ty = at.getTranslateY(),
                sx = at.getScaleX(), sy = at.getScaleY();
        if (!Double.isFinite(tx)) {
            throw new IllegalArgumentException("Translation must be finite, got: " + tx);
        }
        if (!Double.isFinite(ty)) {
            throw new IllegalArgumentException("Translation must be finite, got: " + ty);
        }
        if (Math.abs(sx) == 0 || !Double.isFinite(sx)) {
            throw new IllegalArgumentException("X scale must be not zero and finite, got: " + sx);
        }
        if (Math.abs(sy) == 0 || !Double.isFinite(sy)) {
            throw new IllegalArgumentException("Y scale must be not zero and finite, got: " + sy);
        }

        if (!at.isIdentity()) {
            transformStack.push(new MulOp2D(at));
        }
    }

    /**
     * Sets the new line width.
     * @param lineWidth the new line width
     * @throws IllegalArgumentException if lineWidth is non-positive, infinite, or NaN
     */
    public void setLineWidth(double lineWidth) {
        if (lineWidth <= 0 || !Double.isFinite(lineWidth)) {
            throw new IllegalArgumentException("Line width must be positive and finite, got: " + lineWidth);
        }
        this.lineWidth = lineWidth;
    }

    /**
     * Sets the X coordinate of the top-left corner of clipping region.
     * @param clipX the new value
     * @throws IllegalArgumentException if negative, infinite, or NaN
     */
    public void setClipX(double clipX) {
        if (clipX < 0 || !Double.isFinite(clipX)) {
            throw new IllegalArgumentException("Clip X must be non-negative and finite, got: " + clipX);
        }
        this.clipX = clipX;
    }

    /**
     * Sets the Y coordinate of the top-left corner of clipping region.
     * @param clipY the new value
     * @throws IllegalArgumentException if negative, infinite, or NaN
     */
    public void setClipY(double clipY) {
        if (clipY < 0 || !Double.isFinite(clipY)) {
            throw new IllegalArgumentException("Clip Y must be non-negative and finite, got: " + clipY);
        }
        this.clipY = clipY;
    }

    /**
     * Sets the width of clipping region.
     * @param clipW the new value
     * @throws IllegalArgumentException if non-positive, infinite, or NaN
     */
    public void setClipW(double clipW) {
        if (clipW <= 0 || !Double.isFinite(clipW)) {
            throw new IllegalArgumentException("Clip width must be positive and finite, got: " + clipW);
        }
        this.clipW = clipW;
    }

    /**
     * Sets the height of clipping region.
     * @param clipH the new value
     * @throws IllegalArgumentException if non-positive, infinite, or NaN
     */
    public void setClipH(double clipH) {
        if (clipH <= 0 || !Double.isFinite(clipH)) {
            throw new IllegalArgumentException("Clip height must be positive and finite, got: " + clipH);
        }
        this.clipH = clipH;
    }

    /**
     * Resets the clipping region to none.
     */
    public void resetClip() {
        clipX = -1;
    }

    /**
     * {@return whether clip must be applied}
     */
    public boolean hasClip() {
        return clipX >= 0;
    }

    /**
     * Checks whether this state has any non-identity transformations.
     * @return true if translation, rotation, or scaling is applied
     */
    public boolean hasTransform() {
        return !transformStack.isEmpty();
    }
}
