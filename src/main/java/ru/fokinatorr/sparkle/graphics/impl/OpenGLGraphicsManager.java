package ru.fokinatorr.sparkle.graphics.impl;

import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceReferenceImmutablePair;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.glfw.GLFWErrorCallback;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import ru.fokinatorr.sparkle.graphics.GraphicsManager;
import ru.fokinatorr.sparkle.graphics.image.Image;
import ru.fokinatorr.sparkle.graphics.image.RasterImage;
import ru.fokinatorr.sparkle.graphics.image.SVGImage;
import ru.fokinatorr.sparkle.graphics.impl.gl.OpenGLContext;
import ru.fokinatorr.sparkle.graphics.impl.gl.surface.GL_GLFWWindowSurface;
import ru.fokinatorr.sparkle.graphics.render.RenderingContext;
import ru.fokinatorr.sparkle.graphics.render.surface.EmbeddedSurface;
import ru.fokinatorr.sparkle.internal.access.SharedSecrets;
import ru.fokinatorr.sparkle.internal.access.StageAccess;
import ru.fokinatorr.sparkle.stage.Stage;
import ru.fokinatorr.sparkle.stage.StageCreator;

import java.net.MalformedURLException;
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
    final AppContext context;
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
            ensureOnCorrectThread();
            renderContexts.values().forEach(AbstractRenderingContext::close);
            renderContexts.clear();
            images.values().forEach(Image::close);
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
    public Pair<Stage, RenderingContext> createWindowContext(String title, StageCreator stageCreator, boolean translucent, boolean fullscreen) {
        ensureOpen();
        ensureOnCorrectThread();
        ensureGLInitialized();


        Stage stage = SharedSecrets.getStageAccess().newStage(stageCreator, context);
        // @formatter:off  // for readability
        GL_GLFWWindowSurface window = fullscreen
                ? GL_GLFWWindowSurface.createFullscreen(
                        title, glfwGetPrimaryMonitor(), translucent,
                        context.get(EventDispatcher.class), stage, graphicsThread
                )
                : GL_GLFWWindowSurface.create(
                        title, translucent,
                        context.get(EventDispatcher.class), stage, graphicsThread
                );
        // @formatter:on
        OpenGLContext glContext = new OpenGLContext(context, window, stage, autoLoadImages, this);
        renderContexts.put(stage, glContext);
        return new ReferenceReferenceImmutablePair<>(stage, glContext);
    }

    @Override
    public Pair<Stage, RenderingContext> createEmbeddedContext(EmbeddedSurface surface, StageCreator stageCreator) {
        ensureOpen();
        return null;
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

        Image newImg;
        try {
            newImg = path.getFileName().toString().endsWith(".svg") // TODO more formats later
                    ? new SVGImage(path.toUri().toURL())
                    : new RasterImage(path.toUri().toURL());
        } catch (MalformedURLException e) {
            throw new RuntimeException(e);
        }

        Image oldImg = images.put(path, newImg);
        if (oldImg != null) {
            autoLoadImages.remove(oldImg);
            oldImg.close();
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
            images.remove(path).close();
        }
    }

    @Override
    public void runLater(Runnable run) {
        ensureOpen();
        if (!workQ.offer(run)) {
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
            if (!stageAcc.isSuppressRedraw(renderCtx.getStage())) {
                renderCtx.present();
            }
            if (renderCtx.shouldClose()) {
                renderCtx.getStage().stop().thenRun(() -> runLater(() -> {
                    renderCtx.close();
                    renderContexts.remove(renderCtx.getStage());
                }));
            }
        }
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
                glfwInitHint(GLFW_PLATFORM, GLFW_PLATFORM_X11); // I don't think OpenGL works on Wayland
            }

            if (!glfwInit()) {
                throw new IllegalStateException("Unable to initialize GLFW");
            }
            glfwDefaultWindowHints();
            glfwWindowHint(GLFW_CONTEXT_CREATION_API, GLFW_NATIVE_CONTEXT_API);
            glfwWindowHint(GLFW_CLIENT_API, GLFW_OPENGL_API);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 4);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 6);
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
            glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

            // GL context not created here, so no GL calls yet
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
