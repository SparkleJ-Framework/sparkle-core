package net.fokinatorr.sparkle.graphics.impl.gl.shader;

import lombok.Getter;
import lombok.experimental.FieldDefaults;

import static lombok.AccessLevel.PRIVATE;

/**
 * Thrown by {@link GLShaderProgram}'s factory methods when shader compilation fails.
 * <p>Includes the shader's code and error log.
 */
@FieldDefaults(makeFinal = true, level = PRIVATE)
@Getter
public class ShaderCompileException extends RuntimeException {
    String shaderCode;
    String errorLog;

    /**
     * @param message the detail message
     * @param shaderCode the shader's source code, or {@code null} if unavailable
     * @param errorLog the compiler output, or {@code null} if unavailable
     */
    public ShaderCompileException(String message, String shaderCode, String errorLog) {
        super(message);
        this.errorLog = errorLog;
        this.shaderCode = shaderCode;
    }

    @Override
    public String getMessage() {
        return super.getMessage()
                + "\nError Log: " + (errorLog == null ? "<unavailable>" : "\n" + errorLog)
                + "\nShader Code: " + (shaderCode == null ? "<unavailable>" : "\n" + shaderCode);
    }
}
