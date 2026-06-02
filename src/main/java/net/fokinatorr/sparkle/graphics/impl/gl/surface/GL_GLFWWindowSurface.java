package net.fokinatorr.sparkle.graphics.impl.gl.surface;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.graphics.impl.gl.GLFramebuffer;
import net.fokinatorr.sparkle.graphics.impl.surface.AbstractGLFWWindowSurface;
import net.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;
import net.fokinatorr.sparkle.stage.Stage;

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
        } else {
            glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, GLFW_FALSE);
            glfwWindowHint(GLFW_DECORATED, GLFW_TRUE);
        }
        return new GL_GLFWWindowSurface(
                glfwCreateWindow(stage.getWidth(), stage.getHeight(), title, NULL, NULL),
                dispatcher, stage, graphicsThread
        );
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
        } else {
            glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, GLFW_FALSE);
            glfwWindowHint(GLFW_DECORATED, GLFW_TRUE);
        }
        return new GL_GLFWWindowSurface(
                glfwCreateWindow(stage.getWidth(), stage.getHeight(), title, monitor, NULL),
                dispatcher, stage, graphicsThread
        );
    }

    @Override
    public Framebuffer acquireBuffer(int prefWidth, int prefHeight) {
        if (prefWidth < FB_ORIGINAL_SIZE || prefHeight < FB_ORIGINAL_SIZE) {
            throw new IllegalArgumentException("Invalid framebuffer size: " + prefWidth + "x" + prefHeight);
        }
        return new GLFramebuffer(
                0, // GL specification: When no framebuffer object is attached (glBindFramebuffer(GL_FRAMEBUFFER, 0)), rendering is done to default framebuffer, which is managed by the windowing system.
                prefWidth == FB_ORIGINAL_SIZE ? getWidth() : prefWidth,
                prefHeight == FB_ORIGINAL_SIZE ? getHeight() : prefHeight
        );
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