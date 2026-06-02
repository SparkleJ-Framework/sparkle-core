package net.fokinatorr.sparkle.graphics.impl.gl.element;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.joml.*;

/**
 * A decorator over {@link GLVertexArray}, adding transformation matrices.
 * <p>There are two: one for internal transformations (e.g. transforming unit VAOs),
 * and another - for user-supplied transformations.
 * <p>The underlying vertex array is not owned by this decorator, you must close it manually when needed!
 */
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@Getter
@RequiredArgsConstructor
public class GLTransformedVertexArray {
    /**
     * The decorated VAO.
     */
    GLVertexArray vertexArray;
    /**
     * The internal model matrix.
     */
    Matrix4f internTransform = new Matrix4f();
    /**
     * The user-provided model matrix.
     */
    Matrix4f transform = new Matrix4f();
    Matrix4f totalTransform = new Matrix4f();

    @NonFinal boolean transformDirty = true; // lazy (re)calculation on demand

    /**
     * Returns the combined transformation matrix of this object.
     * @return the total transformation matrix
     */
    public Matrix4fc getTotalTransform() {
        if (transformDirty) {
            transform.mul(internTransform, totalTransform);
            transformDirty = false;
        }
        return totalTransform;
    }

    /**
     * Marks that a change in one of transform matrices has occurred
     * and the final transform needs to be recalculated.
     */
    public void setDirtyTransform() {
        transformDirty = true;
    }

    /**
     * Binds this vertex array.
     *
     * @throws IllegalStateException if the underlying vertex array is closed
     */
    public void bind() {
        vertexArray.bind();
    }

    /**
     * Unbinds the currently bound vertex array.
     */
    public static void unbind() {
        GLVertexArray.unbind();
    }
}
