package net.fokinatorr.sparkle.graphics.impl;

import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

import java.awt.geom.AffineTransform;
import java.util.Objects;

/**
 * A transform operation to apply to a matrix.
 * <p><i>Transform operations are value-based types; treat equal instances as interchangeable
 * and don't use them wherever an identity is required (e.g. synchronization, {@link java.lang.ref.Reference} API).</i>
 */
public sealed interface TransformOp
        permits TransformOp.MulOp2D, TransformOp.RotateOp2D, TransformOp.ScaleOp2D, TransformOp.TranslateOp2D {

    /**
     * Applies this transform operation to the given matrix.
     *
     * @param dest the destination matrix
     */
    void apply(Matrix4f dest);

    /**
     * Applies this transform operation to the given {@link AffineTransform} instance.
     *
     * @param affine the destination object
     * @throws UnsupportedOperationException if this transform is not applicable (e.g. 3D transform (affine transforms are 2D))
     */
    default void apply(AffineTransform affine) {
        throw new UnsupportedOperationException("Applying a non-2D transform to an AffineTransform instance");
    }

    /**
     * Translate by the specified delta.
     *
     * @param tx X translation
     * @param ty Y translation
     */
    record TranslateOp2D(float tx, float ty) implements TransformOp {

        public TranslateOp2D {
            if (!(Float.isFinite(tx) && Float.isFinite(ty))) {
                throw new IllegalArgumentException("Translate deltas must be finite, got: " + tx + ", " + ty);
            }
        }

        @Override
        public void apply(Matrix4f dest) {
            dest.translate(tx, ty, 0);
        }

        @Override
        public void apply(AffineTransform affine) {
            affine.translate(tx, ty);
        }
    }

    /**
     * Scale by the specified delta.
     *
     * @param sx X scaling
     * @param sy Y scaling
     */
    record ScaleOp2D(float sx, float sy) implements TransformOp {

        public ScaleOp2D {
            if (!(sx != 0 && sy != 0 && Float.isFinite(sx) && Float.isFinite(sy))) {
                throw new IllegalArgumentException("Scale factors must be finite and not 0, got: " + sx + ", " + sy);
            }
        }

        @Override
        public void apply(Matrix4f dest) {
            dest.scaleXY(sx, sy);
        }

        @Override
        public void apply(AffineTransform affine) {
            affine.scale(sx, sy);
        }
    }

    /**
     * Rotate by the specified degrees.
     *
     * @param deg rotation degrees
     */
    record RotateOp2D(float deg) implements TransformOp {

        public RotateOp2D {
            if (!Float.isFinite(deg)) {
                throw new IllegalArgumentException("Rotation degrees must be finite, got: " + deg);
            }
        }

        @Override
        public void apply(Matrix4f dest) {
            dest.rotateZ(org.joml.Math.toRadians(deg));
        }

        @Override
        public void apply(AffineTransform affine) {
            affine.rotate(org.joml.Math.toRadians(deg));
        }
    }

    /**
     * Multiply by the specified transform matrix.
     * @param at the transform matrix
     */
    record MulOp2D(AffineTransform at) implements TransformOp {

        public MulOp2D {
            Objects.requireNonNull(at, "transform matrix");
        }

        @Override
        public void apply(Matrix4f dest) {
            Matrix3x2f factor = new Matrix3x2f();
            factor.m00 = (float) at.getScaleX();
            factor.m10 = (float) at.getShearX();
            factor.m20 = (float) at.getTranslateX();
            factor.m01 = (float) at.getShearY();
            factor.m11 = (float) at.getScaleY();
            factor.m21 = (float) at.getTranslateY();
            dest.mul(factor);
        }

        @Override
        public void apply(AffineTransform affine) {
            affine.concatenate(at);
        }
    }
}
