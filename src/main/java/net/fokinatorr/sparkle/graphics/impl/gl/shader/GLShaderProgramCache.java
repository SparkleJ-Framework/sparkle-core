package net.fokinatorr.sparkle.graphics.impl.gl.shader;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.graphics.impl.gl.OpenGLContext;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;

/**
 * A name-based cache for {@link GLShaderProgram} instances.
 */
@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class GLShaderProgramCache implements NonThrowingAutoCloseable {

    final ConcurrentMap<String, GLShaderProgram> programs = new ConcurrentHashMap<>();
    final OpenGLContext glContext;

    boolean closed;

    /**
     * Gets or creates a shader program with the specified name. The given creation function is only called
     * if no program exists with the given name.
     *
     * @param name the unique identifier of the desired instance
     * @param creator a supplier that provides the new program
     * @return the existing or newly created and cached shader program instance
     * @throws IllegalStateException if this cache is closed
     */
    public GLShaderProgram getOrCreate(String name, Supplier<? extends GLShaderProgram> creator) {
        if (closed) {
            throw new IllegalStateException("Shader program cache is closed");
        }
        glContext.makeCurrent();
        return programs.computeIfAbsent(name, _ -> creator.get());
    }

    @Override
    public void close() {
        if (!closed) {
            glContext.makeCurrent();
            programs.values().forEach(GLShaderProgram::close);
            programs.clear();
            closed = true;
        }
    }
}
