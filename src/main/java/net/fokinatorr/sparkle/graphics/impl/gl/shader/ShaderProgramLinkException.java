package net.fokinatorr.sparkle.graphics.impl.gl.shader;

import lombok.Getter;
import lombok.experimental.FieldDefaults;

import static lombok.AccessLevel.PRIVATE;

/**
 * Thrown by {@link GLShaderProgram}'s factory methods when shader program linking fails.
 * <p>Includes the error log.
 */
@FieldDefaults(makeFinal = true, level = PRIVATE)
@Getter
public class ShaderProgramLinkException extends RuntimeException {
    String errorLog;

    /**
     * @param message the detail message
     * @param errorLog the linker output, or {@code null} if unavailable
     */
    public ShaderProgramLinkException(String message, String errorLog) {
        super(message);
        this.errorLog = errorLog;
    }

    @Override
    public String getMessage() {
        return super.getMessage()
                + "\nError Log: " + (errorLog == null ? "<unavailable>" : "\n" + errorLog);
    }
}
