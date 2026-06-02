package net.fokinatorr.sparkle.graphics.impl.gl;

import net.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;

import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL46.*;

/**
 * A wrapper for an OpenGL framebuffer.
 * @param fboId the framebuffer object ID
 * @param texId the bound color texture ID
 * @param width the buffer width
 * @param height the buffer height
 */
public record GLFramebuffer(int fboId, int texId, int width, int height) implements Framebuffer {

    public GLFramebuffer {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Width and height must be positive");
        }
        if (fboId > 0 && texId > 0) {
            glBindFramebuffer(GL_FRAMEBUFFER, fboId);
            // Create texture
            glBindTexture(GL_TEXTURE_2D, texId);
            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            glTexImage2D(
                    GL_TEXTURE_2D,
                    0,
                    GL_RGBA,
                    width, height,
                    0,
                    GL_RGBA,
                    GL_UNSIGNED_BYTE,
                    (ByteBuffer) null
            );
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

            // Attach to FBO
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texId, 0);
            glDrawBuffers(GL_COLOR_ATTACHMENT0);

            int status = glCheckFramebufferStatus(GL_FRAMEBUFFER);
            if (status != GL_FRAMEBUFFER_COMPLETE) {
                String msg = switch (status) {
                    case GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT -> "Incomplete attachment";
                    case GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT -> "Missing attachment";
                    case GL_FRAMEBUFFER_UNSUPPORTED -> "Unsupported format";
                    default -> "Unknown error";
                };
                throw new RuntimeException("Framebuffer not complete: " + msg + " (0x" + Integer.toHexString(status).toUpperCase() + ")");
            }

            glBindFramebuffer(GL_FRAMEBUFFER, 0);
            glBindTexture(GL_TEXTURE_2D, 0);
        }
    }

    /**
     * Uses the given FBO with the given default dimensions.
     * @param fboId the existing FBO ID
     * @param width the initial width
     * @param height the initial height
     */
    public GLFramebuffer(int fboId, int width, int height) {
        this(fboId, fboId > 0 ? glGenTextures() : 0, width, height);
    }

    /**
     * Creates a new FBO with the given default dimensions.
     * @param width the initial width
     * @param height the initial height
     */
    public GLFramebuffer(int width, int height) {
        this(glGenFramebuffers(), glGenTextures(), width, height);
    }

    @Override
    public void close() {
        if (fboId > 0) {
            glDeleteFramebuffers(fboId);
            glDeleteTextures(texId);
        }
    }
}
