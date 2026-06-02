package net.fokinatorr.sparkle.graphics.impl;

import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.glfw.GLFWErrorCallback;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.event.lifecycle.CloseRequestedEvent;
import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.graphics.image.Image;
import net.fokinatorr.sparkle.graphics.image.impl.AWTRasterImage;
import net.fokinatorr.sparkle.graphics.image.impl.SVGImage;
import net.fokinatorr.sparkle.graphics.impl.gl.OpenGLContext;
import net.fokinatorr.sparkle.graphics.impl.gl.surface.GL_GLFWWindowSurface;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.graphics.render.surface.EmbeddedSurface;
import net.fokinatorr.sparkle.internal.access.SharedSecrets;
import net.fokinatorr.sparkle.internal.access.StageAccess;
import net.fokinatorr.sparkle.stage.Stage;
import net.fokinatorr.sparkle.stage.StageCreator;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import static lombok.AccessLevel.PRIVATE;
import static org.lwjgl.glfw.GLFW.*;

/**
 * A graphics manager using OpenGL + GLFW as a GPU-based backend.
 * <p><b>NOTE</b>: Make sure to call the constructor from the graphics loop thread!
 */
@Slf4j
@FieldDefaults(level = PRIVATE)
@RequiredArgsConstructor
public class OpenGLGraphicsManager implements GraphicsManager {
    // NOTE: Using OpenGL for beta releases. If performance gets unbearably horrible, switch to Vulkan

    private static final StageAccess stageAcc = SharedSecrets.getStageAccess();

    @NonNull
    @Getter
    final AppContext appContext;
    final Queue<Runnable> workQ = new ConcurrentLinkedQueue<>();
    final Map<Stage, AbstractRenderingContext> renderContexts = new Reference2ReferenceOpenHashMap<>();
    final Thread graphicsThread = Thread.currentThread();
    final Map<Path, Image> images = new ConcurrentHashMap<>();
    final Set<Image> autoLoadImages = Collections.newSetFromMap(new ConcurrentHashMap<>());

    boolean glInitialized;
    GLFWErrorCallback errorCallback;

    boolean closed;

    @Override
    public void close() {
        if (!closed) {
            renderContexts.values().forEach(AbstractRenderingContext::close);
            renderContexts.clear();
            images.values().forEach(Image::unload);
            images.clear();
            autoLoadImages.clear();
            if (glInitialized) {
                glfwTerminate();
                errorCallback.free();
                glInitialized = false;
            }
            closed = true;
        }
    }

    @Override
    public RenderingContext createWindowContext(String title, StageCreator stageCreator, boolean translucent, boolean fullscreen) {
        ensureOpen();
        ensureOnCorrectThread();
        ensureGLInitialized();

        Stage stage = stageAcc.newStage(stageCreator, appContext);
        // @formatter:off  // for readability
        GL_GLFWWindowSurface window = fullscreen
                ? GL_GLFWWindowSurface.createFullscreen(
                        title, glfwGetPrimaryMonitor(), translucent,
                        appContext.get(EventDispatcher.class), stage, graphicsThread
                )
                : GL_GLFWWindowSurface.create(
                        title, translucent,
                        appContext.get(EventDispatcher.class), stage, graphicsThread
                );
        // @formatter:on
        OpenGLContext glContext = new OpenGLContext(appContext, window, stage, autoLoadImages, this);
        renderContexts.put(stage, glContext);
        stageAcc.setRenderContext(stage, glContext);
        return glContext;
    }

    @Override
    public RenderingContext createEmbeddedContext(EmbeddedSurface surface, StageCreator stageCreator) {
        ensureOpen();
        return null; // TODO implement software rendering context
    }

    @Override
    public AbstractRenderingContext getContext(Stage boundStage) {
        ensureOpen();
        return renderContexts.get(Objects.requireNonNull(boundStage, "bound stage"));
    }

    @Override
    public boolean hasActiveContexts() {
        return !(closed || renderContexts.isEmpty());
    }

    @Override
    public Image loadImage(Path path, boolean autoLoad) {
        ensureOpen();

        // TODO more formats later
        Image newImg = path.getFileName().toString().endsWith(".svg") ? new SVGImage(path) : new AWTRasterImage(path);

        Image oldImg = images.put(path, newImg);
        if (oldImg != null) {
            autoLoadImages.remove(oldImg);
            oldImg.unload();
        }

        if (autoLoad) autoLoadImages.add(newImg);
        return newImg;
    }

    @Override
    public boolean hasLoadedImage(Path path) {
        return !closed && images.containsKey(path);
    }

    @Override
    public Image getLoadedImage(Path path) {
        ensureOpen();
        return images.get(path);
    }

    @Override
    public void destroyImage(Path path) {
        ensureOpen();
        if (images.containsKey(path)) {
            images.remove(path).unload();
        }
    }

    @Override
    public void runLater(Runnable run) {
        ensureOpen();
        if (Thread.currentThread() == graphicsThread) {
            run.run();
        } else if (!workQ.offer(run)) {
            throw new IllegalStateException("Work queue overflow; cannot add more tasks");
        }
    }

    @Override
    public void tick() {
        ensureOpen();
        ensureOnCorrectThread();

        runTasks();
        for (var renderCtx : renderContexts.values()) {
            renderCtx.pollEvents();

            // Check close request first to prevent window hang
            if (renderCtx.shouldClose()) {
                if (renderCtx.getSurface().isExplicitShouldClose()) {
                    // Explicit request; just close
                    removeAndClose(renderCtx);
                } else {
                    // Implicit close; fire a CloseRequestedEvent if there are listeners
                    EventDispatcher dispatcher = appContext.get(EventDispatcher.class);
                    if (dispatcher.hasListenersFor(CloseRequestedEvent.class)) {
                        CloseRequestedEvent event = new CloseRequestedEvent(renderCtx);
                        dispatcher.fireEvent(event).thenRun(() -> {
                            // If the event wasn't cancelled, close
                            if (!event.isCancelled()) {
                                removeAndClose(renderCtx);
                            }
                        });
                    } else {
                        // Otherwise, just close
                        removeAndClose(renderCtx);
                    }
                }
            }
            if (!stageAcc.isSuppressRedraw(renderCtx.getStage()) && renderContexts.containsValue(renderCtx)) {
                renderCtx.present();
            }
        }
    }

    private void removeAndClose(RenderingContext renderCtx) {
        renderCtx.getStage().stop().thenRun(() -> {
            renderContexts.remove(renderCtx.getStage());
            runLater(renderCtx::close);
        });
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("This manager is closed");
        }
    }

    private void ensureOnCorrectThread() {
        if (Thread.currentThread() != graphicsThread) {
            throw new IllegalCallerException("Called from incorrect thread; must call from " + graphicsThread);
        }
    }

    private void ensureGLInitialized() {
        if (!glInitialized) {
            // GLFW
            this.errorCallback = GLFWErrorCallback.createPrint(System.err).set();

            if (glfwPlatformSupported(GLFW_PLATFORM_WAYLAND) || glfwPlatformSupported(GLFW_PLATFORM_X11)) {
                // EGL/Wayland not supported by NVIDIA drivers; force XWayland mode for Linux Wayland sessions
                glfwInitHint(GLFW_PLATFORM, GLFW_PLATFORM_X11);
            }

            if (!glfwInit()) {
                throw new IllegalStateException("Unable to initialize GLFW");
            }
            glfwDefaultWindowHints();
            glfwWindowHint(GLFW_CONTEXT_CREATION_API, GLFW_NATIVE_CONTEXT_API);
            glfwWindowHint(GLFW_CLIENT_API, GLFW_OPENGL_API);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
            glfwWindowHint(GLFW_CONTEXT_RELEASE_BEHAVIOR, GLFW_RELEASE_BEHAVIOR_NONE); // Don't share resources
            glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE); // For macOS
            glfwWindowHint(GLFW_CONTEXT_DEBUG, GLFW_TRUE);
            glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
            glfwWindowHint(GLFW_RESIZABLE, GLFW_FALSE);

            glInitialized = true;
        }
    }

    private void runTasks() {
        Runnable task;
        while ((task = workQ.poll()) != null) {
            try {
                task.run();
            } catch (Exception e) {
                log.error("Exception in task", e);
            }
        }
    }
}
