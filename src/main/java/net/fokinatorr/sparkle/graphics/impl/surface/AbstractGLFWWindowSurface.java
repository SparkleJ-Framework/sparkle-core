package net.fokinatorr.sparkle.graphics.impl.surface;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.system.Callback;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.event.input.Key;
import net.fokinatorr.sparkle.event.input.KeyboardEvent;
import net.fokinatorr.sparkle.event.input.MouseButton;
import net.fokinatorr.sparkle.event.input.MouseEvent;
import net.fokinatorr.sparkle.graphics.render.surface.WindowSurface;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.stage.Stage;
import net.fokinatorr.sparkle.util.concurrent.atomic.AtomicDouble;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * A GLFW window rendering surface, providing base GLFW functionality,
 * except framebuffer-related methods.
 */
@Slf4j
@FieldDefaults(level = AccessLevel.PROTECTED)
public abstract class AbstractGLFWWindowSurface implements WindowSurface {
    /**
     * The GLFW window pointer.
     */
    @Getter
    final long glfwWindow; // pointer
    final List<ResizeListener> resizeCallback = new LinkedList<>();
    final Thread graphicsThread;
    int[] oldXYWH = null;
    boolean closed;
    boolean explicitClose;


    /**
     * @throws NullPointerException if any argument is {@code null}
     */
    protected AbstractGLFWWindowSurface(long glfwWindow, EventDispatcher dispatcher, Stage stage, Thread graphicsThread) {
        if (glfwWindow == NULL) {
            throw new NullPointerException("glfwWindow");
        }
        this.glfwWindow = glfwWindow;
        Objects.requireNonNull(dispatcher, "dispatcher");
        Objects.requireNonNull(stage, "stage");
        this.graphicsThread = Objects.requireNonNull(graphicsThread, "graphics thread");

        // <editor-fold desc="-- Set callbacks --" defaultstate="collapsed">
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
            double[] x = {0}, y = {0};
            glfwGetCursorPos(glfwWindow, x, y);
            switch (action) {
                case GLFW_PRESS -> {
                    lastMousePress.set(System.nanoTime());
                    if (dispatcher.hasListenersFor(MouseEvent.MousePressedEvent.class)) {
                        dispatcher.fireEvent(new MouseEvent.MousePressedEvent(button, stage, x[0], y[0]));
                    }
                }
                case GLFW_RELEASE -> {
                    if (dispatcher.hasListenersFor(MouseEvent.MouseReleasedEvent.class)) {
                        dispatcher.fireEvent(new MouseEvent.MouseReleasedEvent(button, stage, x[0], y[0]));
                    }
                    if (lastMousePress.get() > 0) {
                        long pressDurationNs = System.nanoTime() - lastMousePress.getAndSet(-1);
                        if (dispatcher.hasListenersFor(MouseEvent.MouseClickedEvent.class)
                            && pressDurationNs <= 500_000_000L) { // TODO configurable?
                            dispatcher.fireEvent(new MouseEvent.MouseClickedEvent(button, stage, x[0], y[0]));
                        }
                    }
                }
            }
        });

        AtomicDouble lastMouseX = new AtomicDouble(-1);
        AtomicDouble lastMouseY = new AtomicDouble(-1);
        glfwSetCursorPosCallback(glfwWindow, (_, newX, newY) -> {
            double oldX = lastMouseX.getAndSet(newX);
            double oldY = lastMouseY.getAndSet(newY);
            if (dispatcher.hasListenersFor(MouseEvent.MouseCursorMovedEvent.class) && oldX >= 0 && oldY >= 0) {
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
                double[] x = {0}, y = {0};
                glfwGetCursorPos(glfwWindow, x, y);
                dispatcher.fireEvent(new MouseEvent.MouseScrolledEvent(stage, x[0], y[0], dx, dy));
            }
        });
        // </editor-fold>
    }

    @Override
    public int getWidth() {
        ensureOpen();
        ensureOnCorrectThread();
        int[] w = {0};
        glfwGetWindowSize(glfwWindow, w, null);
        return w[0];
    }

    @Override
    public int getHeight() {
        ensureOpen();
        ensureOnCorrectThread();
        int[] h = {0};
        glfwGetWindowSize(glfwWindow, null, h);
        return h[0];
    }

    @Override
    public Point2D getSize() {
        ensureOpen();
        ensureOnCorrectThread();
        int[] w = {0}, h = {0};
        glfwGetWindowSize(glfwWindow, w, h);
        return new Point2D(w[0], h[0]);
    }

    @Override
    public void pollEvents() {
        ensureOpen();
        ensureOnCorrectThread();
        glfwPollEvents();
    }

    @Override
    public boolean shouldClose() {
        if (closed || !glfwWindowShouldClose(glfwWindow)) { // order is important here!
            return false;
        }
        glfwSetWindowShouldClose(glfwWindow, false); // clear flag as required by contract
        return true;
    }

    @Override
    public void setShouldClose() {
        if (!closed) {
            glfwSetWindowShouldClose(glfwWindow, true);
            explicitClose = true;
        }
    }

    @Override
    public boolean isExplicitShouldClose() {
        boolean result = !closed && explicitClose;
        explicitClose = false;
        return result;
    }

    @Override
    public void setResizable(boolean resizable) {
        ensureOnCorrectThread();
        glfwSetWindowAttrib(glfwWindow, GLFW_RESIZABLE, resizable ? GLFW_TRUE : GLFW_FALSE);
    }

    @Override
    public boolean isResizable() {
        ensureOnCorrectThread();
        return glfwGetWindowAttrib(glfwWindow, GLFW_RESIZABLE) == GLFW_TRUE;
    }

    @Override
    public void onResize(ResizeListener callback) {
        ensureOpen();
        resizeCallback.add(callback);
        Callback oldCB = glfwSetWindowSizeCallback(glfwWindow, (_, width, height) -> {
            for (var cb : resizeCallback) {
                cb.resized(this, width, height);
            }
        });
        if (oldCB != null) oldCB.free();
    }

    @Override
    public void setSize(int newWidth, int newHeight) {
        ensureOpen();
        ensureOnCorrectThread();
        glfwSetWindowSize(glfwWindow, newWidth, newHeight);
    }

    @Override
    public int getX() {
        ensureOpen();
        ensureOnCorrectThread();
        int[] x = {0};
        glfwGetWindowPos(glfwWindow, x, null);
        return x[0];
    }

    @Override
    public int getY() {
        ensureOpen();
        ensureOnCorrectThread();
        int[] y = {0};
        glfwGetWindowPos(glfwWindow, null, y);
        return y[0];
    }

    @Override
    public Point2D getPos() {
        ensureOpen();
        ensureOnCorrectThread();
        int[] x = {0}, y = {0};
        glfwGetWindowPos(glfwWindow, x, y);
        return new Point2D(x[0], y[0]);
    }

    @Override
    public void setPos(int newX, int newY) {
        ensureOpen();
        ensureOnCorrectThread();
        glfwSetWindowPos(glfwWindow, newX, newY);
    }

    @Override
    public boolean isHidden() {
        ensureOpen();
        ensureOnCorrectThread();
        return glfwGetWindowAttrib(glfwWindow, GLFW_VISIBLE) == GLFW_TRUE;
    }

    @Override
    public void show() {
        ensureOpen();
        ensureOnCorrectThread();
        glfwShowWindow(glfwWindow);
    }

    @Override
    public void hide() {
        ensureOpen();
        ensureOnCorrectThread();
        glfwHideWindow(glfwWindow);
    }

    @Override
    public String getName() {
        ensureOpen();
        ensureOnCorrectThread();
        return glfwGetWindowTitle(glfwWindow);
    }

    @Override
    public void setName(String name) {
        ensureOpen();
        ensureOnCorrectThread();
        glfwSetWindowTitle(glfwWindow, name);
    }

    @Override
    public boolean isFullscreen() {
        ensureOpen();
        ensureOnCorrectThread();
        return glfwGetWindowMonitor(glfwWindow) != NULL;
    }

    @Override
    public void setFullscreen(boolean fullscreen) {
        ensureOpen();
        ensureOnCorrectThread();
        GLFWVidMode vidMode = glfwGetVideoMode(glfwGetPrimaryMonitor());
        if (vidMode == null) {
            throw new IllegalStateException("GLFW error");
        }
        if (fullscreen) {
            Point2D pos = getPos(), dimensions = getSize();
            oldXYWH = new int[]{(int) pos.x(), (int) pos.y(), (int) dimensions.x(), (int) dimensions.y()};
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
        ensureOnCorrectThread();
        return glfwGetWindowAttrib(glfwWindow, GLFW_TRANSPARENT_FRAMEBUFFER) == GLFW_TRUE;
    }

    @Override
    public void close() {
        if (!closed) {
            glfwFreeCallbacks(glfwWindow);
            glfwDestroyWindow(glfwWindow);
            closed = true;
        }
    }

    protected void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Window closed");
        }
    }

    protected void ensureOnCorrectThread() {
        if (Thread.currentThread() != graphicsThread) {
            throw new IllegalCallerException("Called from incorrect thread; must call from " + graphicsThread);
        }
    }
}