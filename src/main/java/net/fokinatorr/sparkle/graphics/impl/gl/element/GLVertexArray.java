package net.fokinatorr.sparkle.graphics.impl.gl.element;

import it.unimi.dsi.fastutil.floats.FloatCollection;
import it.unimi.dsi.fastutil.ints.IntCollection;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.util.Objects;

import static org.lwjgl.opengl.GL46.*;

/**
 * An OpenGL vertex array object (VAO).
 * May have a vertex buffer (VBO) and an index/element buffer (EBO).
 */
@FieldDefaults(level = AccessLevel.PRIVATE)
public class GLVertexArray implements NonThrowingAutoCloseable {
    @Getter(AccessLevel.PACKAGE)
    final int vao, vbo, ebo;
    /**
     * The vertex count, required for array drawing.
     */
    @Getter
    final int vertexCount;
    /**
     * The count of indices, required for element drawing.
     */
    @Getter
    final int indexCount;
    boolean closed;

    /**
     * Creates a new vertex array with the given vertex and index data.
     *
     * @param vertices the VBO content
     * @param indices  the EBO content
     * @param hasUV    whether VBO contains UV coordinates
     * @throws NullPointerException if any argument is {@code null}
     */
    public GLVertexArray(float[] vertices, int[] indices, boolean hasUV) {
        Objects.requireNonNull(vertices, "vertices");
        Objects.requireNonNull(indices, "indices");

        this.vao = glGenVertexArrays();
        this.vbo = glGenBuffers();
        this.ebo = glGenBuffers();
        this.vertexCount = hasUV ? vertices.length / 5 : vertices.length / 3;
        this.indexCount = indices.length;

        bind();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo);

        glBufferData(GL_ARRAY_BUFFER, vertices, GL_STATIC_DRAW);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STATIC_DRAW);

        glEnableVertexAttribArray(0);
        if (hasUV) {
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 5 * Float.BYTES, 0);
            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 2, GL_FLOAT, false, 5 * Float.BYTES, 3 * Float.BYTES);
        } else {
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 3 * Float.BYTES, 0);
        }

        unbind();
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
    }

    /**
     * Creates a new vertex array with only vertex data. It will not have an EBO.
     *
     * @param vertices the VBO content
     * @param hasUV    whether VBO contains UV coordinates
     * @throws NullPointerException if any argument is {@code null}
     */
    public GLVertexArray(float[] vertices, boolean hasUV) {
        Objects.requireNonNull(vertices, "vertices");

        this.vao = glGenVertexArrays();
        this.vbo = glGenBuffers();
        this.ebo = 0;
        this.vertexCount = hasUV ? vertices.length / 5 : vertices.length / 3;
        this.indexCount = 0;

        bind();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, vertices, GL_STATIC_DRAW);

        glEnableVertexAttribArray(0);
        if (hasUV) {
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 5 * Float.BYTES, 0);
            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 2, GL_FLOAT, false, 5 * Float.BYTES, 3 * Float.BYTES);
        } else {
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 3 * Float.BYTES, 0);
        }

        unbind();
        glBindBuffer(GL_ARRAY_BUFFER, 0);
    }

    /**
     * Creates a new vertex array with the given vertex and index data.
     *
     * @param vertices the VBO content
     * @param indices  the EBO content
     * @param hasUV    whether VBO contains UV coordinates
     * @throws NullPointerException if any argument is {@code null}
     */
    public GLVertexArray(FloatCollection vertices, IntCollection indices, boolean hasUV) {
        Objects.requireNonNull(vertices, "vertices");
        Objects.requireNonNull(indices, "indices");
        this(vertices.toFloatArray(), indices.toIntArray(), hasUV);
    }

    /**
     * Creates a new vertex array with only vertex data. It will not have an EBO.
     *
     * @param vertices the VBO content
     * @param hasUV    whether VBO contains UV coordinates
     * @throws NullPointerException if any argument is {@code null}
     */
    public GLVertexArray(FloatCollection vertices, boolean hasUV) {
        Objects.requireNonNull(vertices, "vertices");
        this(vertices.toFloatArray(), hasUV);
    }

    /**
     * Binds this vertex array.
     *
     * @throws IllegalStateException if this vertex array is closed
     */
    public void bind() {
        ensureOpen();
        glBindVertexArray(vao);
    }

    /**
     * Unbinds the currently bound vertex array.
     */
    public static void unbind() {
        glBindVertexArray(0);
    }

    /**
     * {@inheritDoc}
     * <p>After calling this method, the vertex array should not be used.
     * Idempotent.
     */
    @Override
    public void close() {
        if (!closed) {
            glDeleteVertexArrays(vao);
            glDeleteBuffers(vbo);
            if (ebo > 0) glDeleteBuffers(ebo);
            closed = true;
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Vertex array is closed");
        }
    }
}
