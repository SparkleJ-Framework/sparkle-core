package ru.fokinatorr.sparkle.graphics.impl.gl;

import lombok.Getter;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.opengl.GL;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.graphics.GraphicsManager;
import ru.fokinatorr.sparkle.graphics.image.Image;
import ru.fokinatorr.sparkle.graphics.impl.AbstractRenderingContext;
import ru.fokinatorr.sparkle.graphics.impl.gl.surface.GL_GLFWWindowSurface;
import ru.fokinatorr.sparkle.stage.Stage;

import java.util.Set;

import static lombok.AccessLevel.PRIVATE;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * An OpenGL rendering context bound to a GLFW window.
 * <p>
 * This context uses the GLFW window's OpenGL context for rendering.
 */
@Slf4j
@FieldDefaults(makeFinal = true, level = PRIVATE)
public class OpenGLContext extends AbstractRenderingContext {
    @Getter
    final long glfwWindow; // pointer
    @Getter
    final GLRenderCanvas canvas; // TODO implement & create!

    public OpenGLContext(AppContext context, GL_GLFWWindowSurface surface, Stage stage, Set<Image> autoLoadImages, GraphicsManager parent) {
        super(context, surface, stage, parent);
        this.glfwWindow = surface.getGlfwWindow();
        makeCurrent();
        if (!GL.getCapabilities().OpenGL46) {
            throw new IllegalStateException("OpenGL 4.6 required but not supported");
        }
        log.info("Initialized OpenGL context version {}", glGetString(GL_VERSION));
        log.info("\tGL Renderer: {}", glGetString(GL_RENDERER));
        log.info("\tGL Vendor: {}", glGetString(GL_VENDOR));

        this.canvas = new GLRenderCanvas(this, autoLoadImages);
    }

    public void makeCurrent() {
        glfwMakeContextCurrent(glfwWindow);
        try {
            if (GL.getCapabilities() == null) {
                GL.createCapabilities();
            }
        } catch (IllegalStateException _) { // thrown when no capabilities were created yet
            GL.createCapabilities(); // sets automatically
        }
    }

    @Override
    protected void doClose() {
        canvas.close();
        // GL context destroyed by the surface
    }

    @Override
    protected boolean renderControlBar() {
        return !getSurface().isTranslucent();
    }

    @Override
    public GL_GLFWWindowSurface getSurface() {
        return (GL_GLFWWindowSurface) super.getSurface();
    }
}