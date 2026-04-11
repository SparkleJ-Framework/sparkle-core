package ru.fokinatorr.sparkle.graphics.impl.gl.shader;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL20;
import ru.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.nio.FloatBuffer;
import java.util.Map;
import java.util.Objects;

import static lombok.AccessLevel.PRIVATE;
import static org.lwjgl.opengl.GL46.*;
import static org.lwjgl.system.MemoryStack.stackPush;

/**
 * An OpenGL shader program wrapper. Not thread-safe.
 */
@SuppressWarnings("UnusedReturnValue")
@FieldDefaults(level = PRIVATE)
@Getter
public class GLShaderProgram implements NonThrowingAutoCloseable {
    final int programId;
    final Int2IntMap uniformLocationsCache = new Int2IntOpenHashMap();

    boolean closed;

    // Factory methods

    /**
     * Creates a {@code GLShaderProgram} from an initialized shader program.
     *
     * @param programId the program ID
     * @throws IllegalArgumentException if program ID is invalid
     */
    public GLShaderProgram(int programId) {
        if (!glIsProgram(programId)) {
            throw new IllegalArgumentException("Invalid program ID: 0x" + Integer.toHexString(programId).toUpperCase());
        }
        this.programId = programId;
    }

    /**
     * Compiles the given GLSL sources into a new shader program.
     *
     * @param shadersGLSL the shader sources
     * @return a new {@code GLShaderProgram} of compiled shaders
     * @throws ShaderCompileException     if compilation of any source fails
     * @throws ShaderProgramLinkException if program linkage fails
     * @throws NullPointerException       if any key or value in map is {@code null}
     */
    public static GLShaderProgram compile(Map<? extends ShaderType, ? extends CharSequence> shadersGLSL) {
        IntList shaders = new IntArrayList(shadersGLSL.size());
        for (var entry : shadersGLSL.entrySet()) {
            ShaderType type = Objects.requireNonNull(entry.getKey(), "One of keys in map is null");
            String code = Objects.requireNonNull(entry.getValue(), "One of values in map is null").toString();
            int shader = glCreateShader(type.getGlEnum());
            glShaderSource(shader, code);
            glCompileShader(shader);
            checkCompiled(shader, type.getName(), code);
            shaders.add(shader);
        }
        GLShaderProgram result = ofCompiled(shaders);
        shaders.forEach(GL20::glDeleteShader);
        shaders.clear();
        return result;
    }

    /**
     * Creates a shader program from already-compiled shaders.
     * <p><i>This method does not delete the shaders after linking; do so manually if they won't be used again.</i>
     *
     * @param shaderIDs the shader IDs
     * @throws IllegalArgumentException   if any shader ID is invalid
     * @throws ShaderProgramLinkException if program linkage fails
     */
    public static GLShaderProgram ofCompiled(IntList shaderIDs) {
        int program = glCreateProgram();
        shaderIDs.forEach((int shader) -> {
            if (!glIsShader(shader)) {
                glDeleteProgram(program);
                throw new IllegalArgumentException("Invalid shader ID: 0x" + Integer.toHexString(shader).toUpperCase());
            }
            glAttachShader(program, shader);
        });
        glLinkProgram(program);
        checkLinked(program);
        shaderIDs.forEach((int shader) -> glDetachShader(program, shader));

        return new GLShaderProgram(program);
    }

    // Public API

    /**
     * Starts using this program in current context.
     *
     * @throws IllegalStateException if this program is closed
     */
    public void use() {
        ensureOpen();
        glUseProgram(programId);
    }

    /**
     * Stops using this program in current context.
     *
     * @param onlyIfCurrent if {@code true}, will only stop usage when this program is currently active
     * @throws IllegalStateException if {@code onlyIfCurrent == true} and this program is closed
     */
    public void unuse(boolean onlyIfCurrent) {
        if (onlyIfCurrent) {
            ensureOpen();
            int[] currentProgram = {0};
            glGetIntegerv(GL_CURRENT_PROGRAM, currentProgram);
            if (currentProgram[0] == programId) {
                glUseProgram(0);
            }
        } else {
            glUseProgram(0);
        }
    }

    /**
     * Updates uniform variable for this program with the specified integer value.
     * @param name the variable name
     * @param value the value
     * @return this program
     */
    public GLShaderProgram setUniform(String name, int value) {
        int loc = getUniformLocation(name);
        if (loc != -1) glUniform1i(loc, value);
        return this;
    }

    /**
     * Updates uniform variable for this program with the specified floating-point value.
     * @param name the variable name
     * @param value the value
     * @return this program
     */
    public GLShaderProgram setUniform(String name, float value) {
        int loc = getUniformLocation(name);
        if (loc != -1) glUniform1f(loc, value);
        return this;
    }

    /**
     * Updates uniform variable for this program with the specified floating-point 2D vector components.
     * @param name the variable name
     * @param x the first component
     * @param y the second component
     * @return this program
     */
    public GLShaderProgram setUniform(String name, float x, float y) {
        int loc = getUniformLocation(name);
        if (loc != -1) glUniform2f(loc, x, y);
        return this;
    }

    /**
     * Updates uniform variable for this program with the specified floating-point 4D vector components.
     * @param name the variable name
     * @param x the first component
     * @param y the second component
     * @param z the third component
     * @param w the fourth component
     * @return this program
     */
    public GLShaderProgram setUniform(String name, float x, float y, float z, float w) {
        int loc = getUniformLocation(name);
        if (loc != -1) glUniform4f(loc, x, y, z, w);
        return this;
    }

    /**
     * Updates uniform variable for this program with the specified 4x4 floating-point matrix.
     * @param name the variable name
     * @param matrix the matrix
     * @return this program
     */
    public GLShaderProgram setUniform(String name, Matrix4f matrix) {
        int loc = getUniformLocation(name);
        if (loc != -1) {
            try (var stack = stackPush()) {
                FloatBuffer buf = stack.mallocFloat(16);
                matrix.get(buf);
                glUniformMatrix4fv(loc, false, buf);
            }
        }
        return this;
    }

    /**
     * {@inheritDoc} After calling this method, the instance should no longer be used.
     * Idempotent: calling this method more than once has no effect.
     */
    @Override
    public void close() {
        if (!closed) {
            glDeleteProgram(programId);
            closed = true;
        }
    }

    // Private implementation

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("This program is closed");
        }
    }

    private int getUniformLocation(String name) {
        return uniformLocationsCache.computeIfAbsent(name.hashCode(), _ -> glGetUniformLocation(programId, name));
    }

    private static void checkCompiled(int shader, String type, String code) {
        if (glGetShaderi(shader, GL_COMPILE_STATUS) == GL_FALSE) {
            throw new ShaderCompileException(
                    type + " shader 0x" + Integer.toHexString(shader).toUpperCase() + " failed to compile",
                    code,
                    glGetShaderInfoLog(shader)
            );
        }
    }

    private static void checkLinked(int program) {
        if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE) {
            int error = glGetError();
            if (error != GL_NO_ERROR) {
                throw new RuntimeException("OpenGL Error after link: 0x" + Integer.toHexString(error).toUpperCase());
            }

            throw new ShaderProgramLinkException(
                    "Program 0x" + Integer.toHexString(program).toUpperCase() + " failed to link",
                    glGetProgramInfoLog(program)
            );
        }
    }
}
