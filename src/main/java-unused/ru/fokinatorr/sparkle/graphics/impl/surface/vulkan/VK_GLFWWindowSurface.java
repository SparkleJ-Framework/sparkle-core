package ru.fokinatorr.sparkle.graphics.impl.surface;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.glfw.GLFWVidMode;
import ru.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import ru.fokinatorr.sparkle.event.input.Key;
import ru.fokinatorr.sparkle.event.input.KeyboardEvent;
import ru.fokinatorr.sparkle.event.input.MouseButton;
import ru.fokinatorr.sparkle.event.input.MouseEvent;
import ru.fokinatorr.sparkle.graphics.render.framebuffer.Framebuffer;
import ru.fokinatorr.sparkle.graphics.render.surface.WindowSurface;
import ru.fokinatorr.sparkle.phys2d.Point2D;
import ru.fokinatorr.sparkle.stage.Stage;
import ru.fokinatorr.sparkle.util.concurrent.atomic.AtomicDouble;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * A GLFW window rendering surface, providing Vulkan framebuffers.
 */
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public final class VK_GLFWWindowSurface implements WindowSurface {
    /**
     * The GLFW window pointer.
     */
    @Getter
    final long glfwWindow; // pointer
    final List<ResizeListener> resizeCallback = new LinkedList<>();
    int[] oldXYWH = null;
    boolean closed;


    /**
     * @throws NullPointerException if any argument is {@code null}
     */
    @SuppressWarnings("resource")
    VK_GLFWWindowSurface(long glfwWindow, EventDispatcher dispatcher, Stage stage) {
        if (glfwWindow == NULL) {
            throw new NullPointerException("glfwWindow");
        }
        this.glfwWindow = glfwWindow;
        Objects.requireNonNull(dispatcher, "dispatcher");
        Objects.requireNonNull(stage, "stage");

        glfwSetKeyCallback(glfwWindow, (_, keyCode, scancode, action, modifiers) -> {
            Key key = GLFWToPublicAPI.KEYS_MAP.get(keyCode);
                if (key != null) {
                    switch (action) {
                        case GLFW_PRESS -> {
                            if (dispatcher.hasListenersFor(KeyboardEvent.KeyPressedEvent.class)) {
                                dispatcher.fireEvent(new KeyboardEvent.KeyPressedEvent(stage, key, modifiers));
                            }
                        }
                        case GLFW_RELEASE -> {
                            if (dispatcher.hasListenersFor(KeyboardEvent.KeyReleasedEvent.class)) {
                                dispatcher.fireEvent(new KeyboardEvent.KeyReleasedEvent(stage, key, modifiers));
                            }
                        }
                        case GLFW_REPEAT -> {
                            if (dispatcher.hasListenersFor(KeyboardEvent.KeyRepeatedEvent.class)) {
                                dispatcher.fireEvent(new KeyboardEvent.KeyRepeatedEvent(stage, key, modifiers));
                            }
                        }
                    }
                } else {
                    log.warn(
                            "Unknown key with scancode {} {}",
                            scancode,
                            switch (action) {
                                case GLFW_PRESS -> "pressed";
                                case GLFW_RELEASE -> "released";
                                case GLFW_REPEAT -> "repeated";
                                default -> "<unknown action>";
                            }
                    );
                }
        });

        glfwSetCharCallback(glfwWindow, (_, codePoint) -> {
            if (dispatcher.hasListenersFor(KeyboardEvent.CharInputEvent.class)) {
                dispatcher.fireEvent(new KeyboardEvent.CharInputEvent(stage, codePoint));
            }
        });

        AtomicLong lastMousePress = new AtomicLong(-1);
        glfwSetMouseButtonCallback(glfwWindow, (_, buttonCode, action, _) -> {
            MouseButton button = GLFWToPublicAPI.MOUSE_BUTTONS_MAP.get(buttonCode);
            double[] realX = {0}, realY = {0};
            glfwGetCursorPos(glfwWindow, realX, realY);
            double x = realX[0] - stage.getWidth() / 2d;
            double y = realY[0] - stage.getHeight() / 2d;
            switch (action) {
                case GLFW_PRESS -> {
                    lastMousePress.set(System.nanoTime());
                    if (dispatcher.hasListenersFor(MouseEvent.MousePressedEvent.class)) {
                        dispatcher.fireEvent(new MouseEvent.MousePressedEvent(button, stage, x, y));
                    }
                }
                case GLFW_RELEASE -> {
                    if (dispatcher.hasListenersFor(MouseEvent.MouseReleasedEvent.class)) {
                        dispatcher.fireEvent(new MouseEvent.MouseReleasedEvent(button, stage, x, y));
                    }
                    if (lastMousePress.get() > 0) {
                        long pressDurationNs = System.nanoTime() - lastMousePress.getAndSet(-1);
                        if (dispatcher.hasListenersFor(MouseEvent.MouseClickedEvent.class)
                            && pressDurationNs <= 500_000_000L) { // TODO configurable?
                            dispatcher.fireEvent(new MouseEvent.MouseClickedEvent(button, stage, x, y));
                        }
                    }
                }
            }
        });

        AtomicDouble lastMouseX = new AtomicDouble(-1);
        AtomicDouble lastMouseY = new AtomicDouble(-1);
        glfwSetCursorPosCallback(glfwWindow, (_, newRealX, newRealY) -> {
            double oldRealX = lastMouseX.getAndSet(newRealX);
            double oldRealY = lastMouseY.getAndSet(newRealY);
            if (dispatcher.hasListenersFor(MouseEvent.MouseCursorMovedEvent.class) && oldRealX >= 0 && oldRealY >= 0) {
                double
                        oldX = oldRealX - stage.getWidth() / 2d,
                        oldY = oldRealY - stage.getWidth() / 2d,
                        newX = newRealX - stage.getWidth() / 2d,
                        newY = newRealY - stage.getWidth() / 2d;
                Set<MouseButton> pressedButtons = EnumSet.noneOf(MouseButton.class);
                for (int mb : GLFWToPublicAPI.MOUSE_BUTTONS_MAP.keySet()) {
                    if (glfwGetMouseButton(glfwWindow, mb) == GLFW_PRESS) {
                        pressedButtons.add(GLFWToPublicAPI.MOUSE_BUTTONS_MAP.get(mb));
                    }
                }

                dispatcher.fireEvent(new MouseEvent.MouseCursorMovedEvent(stage, oldX, oldY, newX, newY, pressedButtons));
            }
        });

        glfwSetScrollCallback(glfwWindow, (_, dx, dy) -> {
            if (dispatcher.hasListenersFor(MouseEvent.MouseScrolledEvent.class)) {
                double[] realX = {0}, realY = {0};
                glfwGetCursorPos(glfwWindow, realX, realY);
                double x = realX[0] - stage.getWidth() / 2d;
                double y = realY[0] - stage.getHeight() / 2d;
                dispatcher.fireEvent(new MouseEvent.MouseScrolledEvent(stage, x, y, dx, dy));
            }
        });
    }


    /**
     * Creates a new non-fullscreen window.
     *
     * @param title      the window title
     * @param dispatcher the event dispatcher to use for sending window events
     * @param stage the stage to use for sending window events
     * @return a new window surface
     */
    public static VK_GLFWWindowSurface create(String title, EventDispatcher dispatcher, Stage stage, boolean translucent) {
        if (translucent) {
            glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, GLFW_TRUE);
            glfwWindowHint(GLFW_DECORATED, GLFW_FALSE);
        }
        VK_GLFWWindowSurface result = new VK_GLFWWindowSurface(
                glfwCreateWindow(stage.getWidth(), stage.getHeight(), title, NULL, NULL),
                dispatcher, stage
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
     * @param title      the window title
     * @param monitor    the GLFW monitor on which the window should be fullscreen
     * @param dispatcher the event dispatcher to use for sending window events
     * @param stage the stage to use for sending window events
     * @return a new window surface
     */
    public static VK_GLFWWindowSurface createFullscreen(String title, long monitor /*pointer*/,
                                                        EventDispatcher dispatcher, Stage stage,
                                                        boolean translucent) {
        if (translucent) {
            glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, GLFW_TRUE);
            glfwWindowHint(GLFW_DECORATED, GLFW_FALSE);
        }
        VK_GLFWWindowSurface result = new VK_GLFWWindowSurface(
                glfwCreateWindow(stage.getWidth(), stage.getHeight(), title, monitor, NULL),
                dispatcher, stage
        );
        if (translucent) {
            glfwWindowHint(GLFW_TRANSPARENT_FRAMEBUFFER, GLFW_FALSE);
            glfwWindowHint(GLFW_DECORATED, GLFW_TRUE);
        }
        return result;
    }


    @Override
    public int getWidth() {
        ensureOpen();
        int[] w = {0};
        glfwGetWindowSize(glfwWindow, w, null);
        return w[0];
    }

    @Override
    public int getHeight() {
        ensureOpen();
        int[] h = {0};
        glfwGetWindowSize(glfwWindow, null, h);
        return h[0];
    }

    @Override
    public Point2D getSize() {
        ensureOpen();
        int[] w = {0}, h = {0};
        glfwGetWindowSize(glfwWindow, w, h);
        return new Point2D(w[0], h[0]);
    }

    @Override
    public void pollEvents() {
        ensureOpen();
        glfwPollEvents();
    }

    @Override
    public Framebuffer acquireBuffer() {
        // TODO
    }

    @Override
    public void present(Framebuffer frameBuffer) {
        // TODO
    }

    @Override
    public boolean shouldClose() {
        ensureOpen();
        return glfwWindowShouldClose(glfwWindow);
    }

    @Override
    public void onResize(ResizeListener callback) {
        ensureOpen();
        resizeCallback.add(callback);
        glfwSetWindowSizeCallback(glfwWindow, (_, width, height) -> {
            for (var cb : resizeCallback) {
                cb.resized(this, width, height);
            }
        });
    }

    @Override
    public Set<Feature> getFeatures() {
        return Collections.unmodifiableSet(EnumSet.of(
                Feature.RESIZABLE,
                Feature.MOVABLE,
                Feature.HIDEABLE,
                Feature.NAMEABLE,
                Feature.FULLSCREENABLE,
                Feature.TRANSLUCENT
        ));
    }

    @Override
    public void setSize(int newWidth, int newHeight) {
        ensureOpen();
        glfwSetWindowSize(glfwWindow, newWidth, newHeight);
    }

    @Override
    public int getX() {
        ensureOpen();
        int[] x = {0};
        glfwGetWindowPos(glfwWindow, x, null);
        return x[0];
    }

    @Override
    public int getY() {
        ensureOpen();
        int[] y = {0};
        glfwGetWindowPos(glfwWindow, null, y);
        return y[0];
    }

    @Override
    public Point2D getPos() {
        ensureOpen();
        int[] x = {0}, y = {0};
        glfwGetWindowPos(glfwWindow, x, y);
        return new Point2D(x[0], y[0]);
    }

    @Override
    public void setPos(int newX, int newY) {
        ensureOpen();
        glfwSetWindowPos(glfwWindow, newX, newY);
    }

    @Override
    public boolean isHidden() {
        ensureOpen();
        return glfwGetWindowAttrib(glfwWindow, GLFW_VISIBLE) == GLFW_TRUE;
    }

    @Override
    public void show() {
        ensureOpen();
        glfwShowWindow(glfwWindow);
    }

    @Override
    public void hide() {
        ensureOpen();
        glfwHideWindow(glfwWindow);
    }

    @Override
    public String getName() {
        ensureOpen();
        return glfwGetWindowTitle(glfwWindow);
    }

    @Override
    public void setName(String name) {
        ensureOpen();
        glfwSetWindowTitle(glfwWindow, name);
    }

    @Override
    public boolean isFullscreen() {
        ensureOpen();
        return glfwGetWindowMonitor(glfwWindow) != NULL;
    }

    @Override
    public void setFullscreen(boolean fullscreen) {
        ensureOpen();
        GLFWVidMode vidMode = glfwGetVideoMode(glfwGetPrimaryMonitor());
        if (vidMode == null) {
            throw new IllegalStateException("GLFW error");
        }
        if (fullscreen) {
            Point2D pos = getPos(), dimensions = getSize();
            oldXYWH = new int[] {(int) pos.x(), (int) pos.y(), (int) dimensions.x(), (int) dimensions.y()};
            glfwSetWindowMonitor(
                    glfwWindow,
                    glfwGetPrimaryMonitor(),
                    0, 0,
                    vidMode.width(), vidMode.height(),
                    vidMode.refreshRate()
            );
        } else {
            glfwSetWindowMonitor(
                    glfwWindow,
                    NULL,
                    oldXYWH[0], oldXYWH[1],
                    oldXYWH[2], oldXYWH[3],
                    vidMode.refreshRate()
            );
            oldXYWH = null;
        }
    }

    @Override
    public boolean isTranslucent() {
        ensureOpen();
        return glfwGetWindowAttrib(glfwWindow, GLFW_TRANSPARENT_FRAMEBUFFER) == GLFW_TRUE;
    }

    @Override
    public void close() {
        if (!closed) {
            glfwDestroyWindow(glfwWindow);
            closed = true;
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Window closed");
        }
    }
}