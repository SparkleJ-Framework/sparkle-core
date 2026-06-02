package net.fokinatorr.sparkle.graphics.impl.gl.shader;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import static lombok.AccessLevel.PRIVATE;
import static org.lwjgl.opengl.GL46.*;

/**
 * Represents a GL shader type.
 */
@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = PRIVATE)
public enum ShaderType {
    VERTEX(GL_VERTEX_SHADER, "Vertex"),
    FRAGMENT(GL_FRAGMENT_SHADER, "Fragment"),
    TESS_CTRL(GL_TESS_CONTROL_SHADER, "Tessellation control"),
    TESS_EVAL(GL_TESS_EVALUATION_SHADER, "Tessellation evaluation"),
    GEOMETRY(GL_GEOMETRY_SHADER, "Geometry"),
    COMPUTE(GL_COMPUTE_SHADER, "Compute");

    /**
     * The OpenGL constant for this shader type.
     */
    int glEnum;
    /**
     * User-friendly name of this shader type.
     */
    String name;
}
