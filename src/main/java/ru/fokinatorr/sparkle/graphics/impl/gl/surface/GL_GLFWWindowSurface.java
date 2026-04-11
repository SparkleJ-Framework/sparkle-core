package ru.fokinatorr.sparkle.graphics.impl.gl.surface;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import ru.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import ru.fokinatorr.sparkle.graphics.impl.gl.GLFramebuffer;
import ru.fokinatorr.sparkle.graphics.impl.surface.AbstractGLFWWindowSurface;
import ru.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;
import ru.fokinatorr.sparkle.phys2d.Point2D;
import ru.fokinatorr.sparkle.stage.Stage;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * A GLFW window rendering surface, providing GL framebuffers.
 */
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public final class GL_GLFWWindowSurface extends AbstractGLFWWindowSurface {

    /**
     * @throws NullPointerException if any argument is {@code null}
     */
    GL_GLFWWindowSurface(long glfwWindow, EventDispatcher dispatcher, Stage stage, Thread graphicsThread) {
        super(glfwWindow, dispatcher, stage, graphicsThread);
        glfwMakeContextCurrent(glfwWindow);
        glfwSwapInterval(1);
    }


    /**
     * Creates a new non-fullscreen window.
     *
     * @param title          the window title
     * @param translucent    whether the window must be translucent
     * @param dispatcher     the event dispatcher to use for sending window events
     * @param stage          the stage to use for sending window events
     * @param graphicsThread the thread on which all calls must be made
     * @return a new window surface
     */
    public static GL_GLFWWindowSurface create(String title, boolean translucent,
                                              EventDispatcher dispatcher, Stage stage, Thread graphicsThread) {
        if (translucent) {
            glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, GLFW_TRUE);
            glfwWindowHint(GLFW_DECORATED, GLFW_FALSE);
        }
        GL_GLFWWindowSurface result = new GL_GLFWWindowSurface(
                glfwCreateWindow(stage.getWidth(), stage.getHeight(), title, NULL, NULL),
                dispatcher, stage, graphicsThread
        );
        if (translucent) {
            glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, GLFW_FALSE);
            glfwWindowHint(GLFW_DECORATED, GLFW_TRUE);
        }
        return result;
    }

    /**
     * Creates a new fullscreen window.
     *
     * @param title          the window title
     * @param translucent    whether the window must be translucent
     * @param monitor        the GLFW monitor on which the window should be fullscreen
     * @param dispatcher     the event dispatcher to use for sending window events
     * @param stage          the stage to use for sending window events
     * @param graphicsThread the thread on which all calls must be made
     * @return a new window surface
     */
    public static GL_GLFWWindowSurface createFullscreen(String title, long monitor /*pointer*/, boolean translucent,
                                                        EventDispatcher dispatcher, Stage stage, Thread graphicsThread) {
        if (translucent) {
            glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, GLFW_TRUE);
            glfwWindowHint(GLFW_DECORATED, GLFW_FALSE);
        }
        GL_GLFWWindowSurface result = new GL_GLFWWindowSurface(
                glfwCreateWindow(stage.getWidth(), stage.getHeight(), title, monitor, NULL),
                dispatcher, stage, graphicsThread
        );
        if (translucent) {
            glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, GLFW_FALSE);
            glfwWindowHint(GLFW_DECORATED, GLFW_TRUE);
        }
        return result;
    }

    @Override
    public Framebuffer acquireBuffer() {
        Point2D dim = getSize();
        return new GLFramebuffer(0, (int) dim.x(), (int) dim.y());
    }

    @Override
    public void present(Framebuffer frameBuffer) {
        if (!(frameBuffer instanceof GLFramebuffer fb)) {
            throw new IllegalArgumentException("Unsupported frame buffer type: " + frameBuffer.getClass());
        }
        if (fb.fboId() != 0) {
            throw new IllegalArgumentException("Can only render from the default framebuffer");
        }
        glfwSwapBuffers(glfwWindow);
    }
}