package net.fokinatorr.sparkle.graphics.impl.gl;

import lombok.Getter;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GLCapabilities;
import org.slf4j.event.Level;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.graphics.image.Image;
import net.fokinatorr.sparkle.graphics.image.RasterImage;
import net.fokinatorr.sparkle.graphics.impl.AbstractRenderingContext;
import net.fokinatorr.sparkle.graphics.impl.OpenGLGraphicsManager;
import net.fokinatorr.sparkle.graphics.impl.gl.element.GLTextureCache;
import net.fokinatorr.sparkle.graphics.impl.gl.element.GLVertexArrayCache;
import net.fokinatorr.sparkle.graphics.impl.gl.shader.GLShaderProgramCache;
import net.fokinatorr.sparkle.graphics.impl.gl.surface.GL_GLFWWindowSurface;
import net.fokinatorr.sparkle.stage.Stage;

import java.util.Set;

import static lombok.AccessLevel.PRIVATE;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL46.*;
import static org.lwjgl.system.MemoryUtil.*;

/**
 * An OpenGL rendering context bound to a GLFW window.
 * <p>
 * This context uses the GLFW window's OpenGL context for rendering.
 */
@Slf4j
@FieldDefaults(makeFinal = true, level = PRIVATE)
@Getter
public class OpenGLContext extends AbstractRenderingContext {
    long glfwWindow; // pointer
    Set<Image> autoLoadImages;
    GLCapabilities caps;
    GLRenderCanvas canvas;
    GLVertexArrayCache vaoCache;
    GLShaderProgramCache programCache;
    GLTextureCache textureCache;

    public OpenGLContext(AppContext context,
                         GL_GLFWWindowSurface surface, Stage stage,
                         Set<Image> autoLoadImages,
                         OpenGLGraphicsManager parent) {
        super(context, surface, stage, parent);
        this.glfwWindow = surface.getGlfwWindow();
        this.autoLoadImages = autoLoadImages;
        this.vaoCache = new GLVertexArrayCache(context, this);
        this.programCache = new GLShaderProgramCache(this);
        this.textureCache = new GLTextureCache(context, this);

        makeCurrent();
        caps = GL.createCapabilities(true);

        if (!caps.OpenGL33) {
            throw new IllegalStateException("OpenGL 3.3 required but not supported");
        }

        for (Image img : autoLoadImages) {
            if (img instanceof RasterImage raster) textureCache.getOrUploadRaster(raster);
        }

        String windowPtrString = "0x" + Long.toHexString(glfwWindow).toUpperCase();

        glfwSwapInterval(1); // V-sync
        glEnable(GL_BLEND);
        glEnable(GL_DEBUG_OUTPUT);
        glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS);
        glDebugMessageCallback((source, _, _, severity, length, messagePtr, _) -> {
            Level logLevel = switch (severity) {
                case GL_DEBUG_SEVERITY_HIGH -> Level.ERROR;
                case GL_DEBUG_SEVERITY_MEDIUM -> Level.WARN;
                default -> Level.DEBUG;
            };
            String message = memUTF8(messagePtr, length);
            String sourceStr = switch (source) {
                case GL_DEBUG_SOURCE_API -> "OpenGL API";
                case GL_DEBUG_SOURCE_WINDOW_SYSTEM -> "GLFW";
                case GL_DEBUG_SOURCE_APPLICATION -> "application";
                case GL_DEBUG_SOURCE_SHADER_COMPILER -> "shader compiler";
                default -> "<unknown>";
            };
            log.atLevel(logLevel).log("[{} on context {}] {}", sourceStr, windowPtrString, message);
        }, NULL);
        glDisable(GL_LINE_SMOOTH);
        this.canvas = new GLRenderCanvas(this, !surface.isTranslucent());
        glFinish(); // wait for GPU initialization

        log.debug("Initialized OpenGL context version {}", glGetString(GL_VERSION));
        log.debug("\tGL Renderer: {}", glGetString(GL_RENDERER));
        log.debug("\tGL Vendor: {}", glGetString(GL_VENDOR));
        log.debug("\tGLFW window: {} ({})", glfwGetWindowTitle(glfwWindow), windowPtrString);
        int profile = glGetInteger(GL_CONTEXT_PROFILE_MASK);
        log.debug("\tGL Profile: {}", switch (profile) {
            case GL_CONTEXT_CORE_PROFILE_BIT -> "Core";
            case GL_CONTEXT_COMPATIBILITY_PROFILE_BIT -> "Compatibility";
            case 0 -> "None";
            default -> "Unknown: " + profile;
        });
    }

    public void makeCurrent() {
        ensureOpen();
        glfwMakeContextCurrent(glfwWindow);
        GL.setCapabilities(caps);
    }

    @Override
    protected void doClose() {
        makeCurrent();
        glFinish();

        vaoCache.close();
        programCache.close();
        textureCache.close();
        canvas.close();

        GL.setCapabilities(null);
        glfwMakeContextCurrent(0);

        // GL context destroyed by the surface
    }

    @Override
    public OpenGLGraphicsManager getParent() {
        return (OpenGLGraphicsManager) super.getParent();
    }

    @Override
    public GL_GLFWWindowSurface getSurface() {
        return (GL_GLFWWindowSurface) super.getSurface();
    }
}