package ru.fokinatorr.sparkle.graphics.impl;

import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.objects.ObjectIntImmutablePair;
import it.unimi.dsi.fastutil.objects.ObjectIntPair;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceReferenceImmutablePair;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVulkan;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import ru.fokinatorr.sparkle.graphics.GraphicsManager;
import ru.fokinatorr.sparkle.graphics.impl.surface.VK_GLFWWindowSurface;
import ru.fokinatorr.sparkle.graphics.render.RenderingContext;
import ru.fokinatorr.sparkle.graphics.render.surface.EmbeddedSurface;
import ru.fokinatorr.sparkle.graphics.render.surface.RenderingSurface;
import ru.fokinatorr.sparkle.graphics.render.surface.WindowSurface;
import ru.fokinatorr.sparkle.internal.access.SharedSecrets;
import ru.fokinatorr.sparkle.stage.Stage;
import ru.fokinatorr.sparkle.stage.StageCreator;
import ru.fokinatorr.sparkle.util.Version;

import java.nio.IntBuffer;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.IntStream;

import static lombok.AccessLevel.PRIVATE;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.VK14.*;

/**
 * A Vulkan + GLFW graphics manager.
 */
@Slf4j
@FieldDefaults(makeFinal = true, level = PRIVATE)
public class VK_GLFWGraphicsManager implements GraphicsManager {

    Map<Stage, AbstractVKContext> vkContexts = new Reference2ReferenceOpenHashMap<>();
    AppContext context;
    Queue<Runnable> workQueue = new ConcurrentLinkedQueue<>();
    @NonFinal boolean closed;

    // Vulkan global handles
    VkInstance vk;
    VkPhysicalDevice vkPhysDev;
    VkDevice vkLogDev;
    int qFamilyIndex;

    /**
     * <b>Important note</b>: call the constructor and {@link #tick()} methods from the <i>same</i> thread,
     * because GLFW's main thread is the one that called {@link GLFW#glfwInit() glfwInit()}!
     */
    public VK_GLFWGraphicsManager(AppContext context) {
        this.context = context;

        // Initialize GLFW
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) {
            throw new IllegalStateException("Failed to initialize GLFW");
        }
        if (!GLFWVulkan.glfwVulkanSupported()) {
            throw new IllegalStateException("Vulkan not supported by GLFW");
        }
        glfwDefaultWindowHints();
        // Critical: no OpenGL context — Vulkan manages rendering
        glfwWindowHint(GLFW_CLIENT_API, GLFW_NO_API);

        // Init global VK handles
        try (var stack = stackPush()) {
            this.vk = createVkInstance(stack);
            var physDevAndQFamilyIdx = pickVkPhysicalDevice(stack);
            this.vkPhysDev = physDevAndQFamilyIdx.left();
            this.qFamilyIndex = physDevAndQFamilyIdx.rightInt();
            this.vkLogDev = createVkLogicalDevice(stack);
        }
        // Most VK initialization done in VKContexts
    }

    @Override
    public void tick() {
        ensureOpen();
        runTasks();
        for (AbstractVKContext vkContext : vkContexts.values()) {
            vkContext.pollEvents();
            vkContext.present();
            if (vkContext.shouldClose()) {
                vkContext.getStage().stop().thenRun(() -> {
                    // close and remove the context
                    vkContext.close();
                    vkContexts.remove(vkContext.getStage());
                });
            }
            // TODO
        }
    }

    @Override
    public void close() {
        if (!closed) {
            vkContexts.values().forEach(AbstractVKContext::close);
            vkContexts.clear();
            vkDestroyDevice(vkLogDev, null);
            vkDestroyInstance(vk, null);
            glfwTerminate();
            closed = true;
        }
    }

    @Override
    public Pair<Stage, RenderingContext> createWindowContext(String title, StageCreator stageCreator,
                                                             boolean translucent, boolean fullscreen) {
        ensureOpen();
        Stage stage = SharedSecrets.getStageAccess().newStage(stageCreator, context);
        VK_GLFWWindowSurface window = fullscreen
                ? VK_GLFWWindowSurface.createFullscreen(title, glfwGetPrimaryMonitor(), context.get(EventDispatcher.class), stage, translucent)
                : VK_GLFWWindowSurface.create(title, context.get(EventDispatcher.class), stage, translucent);
        return createAndPutWindowContext(window, stage);
    }

    @Override
    public Pair<Stage, RenderingContext> createContext(RenderingSurface surface, StageCreator stageCreator) {
        ensureOpen();
        if (surface instanceof WindowSurface) {
            if (surface instanceof VK_GLFWWindowSurface glfw) {
                return createAndPutWindowContext(glfw, SharedSecrets.getStageAccess().newStage(stageCreator, context));
            } else {
                throw new UnsupportedOperationException("Unsupported window surface: " + surface.getClass());
            }
        } else if (!(surface instanceof EmbeddedSurface embedded)) {
            throw new UnsupportedOperationException("Unsupported rendering surface: " + surface.getClass());
        } else {
            return createAndPutEmbeddedContext(embedded, SharedSecrets.getStageAccess().newStage(stageCreator, context));
        }
    }

    @Override
    public AbstractVKContext getContext(Stage boundStage) {
        ensureOpen();
        return vkContexts.get(Objects.requireNonNull(boundStage, "bound stage"));
    }

    @Override
    public boolean hasActiveContexts() {
        return !(closed || vkContexts.isEmpty());
    }

    @Override
    public void runLater(Runnable run) {
        Objects.requireNonNull(run, "run");
        if (!workQueue.offer(run)) {
            throw new IllegalStateException("Work queue overflow");
        }
    }

    // Private implementation

    private void runTasks() {
        Runnable task;
        while ((task = workQueue.poll()) != null) {
            try {
                task.run();
            } catch (Exception e) {
                log.error("Exception in graphics task", e);
            }
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Graphics manager already closed");
        }
    }

    private synchronized Pair<Stage, RenderingContext> createAndPutEmbeddedContext(EmbeddedSurface surface, Stage stage) {
        AbstractVKContext vkContext = new VKEmbeddedContext(context, surface, stage, vkLogDev, qFamilyIndex);
        vkContexts.put(stage, vkContext);
        return new ReferenceReferenceImmutablePair<>(stage, vkContext);
    }

    private synchronized Pair<Stage, RenderingContext> createAndPutWindowContext(VK_GLFWWindowSurface surface, Stage stage) {
        AbstractVKContext vkContext = null; // TODO
        vkContexts.put(stage, vkContext);
        return new ReferenceReferenceImmutablePair<>(stage, vkContext);
    }


    private static int getVkVersion(Version version) {
        return VK_MAKE_VERSION(version.getMajor(), version.getMinor(), version.getPatch());
    }

    private VkInstance createVkInstance(MemoryStack stack) {
        VkApplicationInfo appInfo = VkApplicationInfo.calloc(stack)
                .sType(VK_STRUCTURE_TYPE_APPLICATION_INFO)
                .pApplicationName(stack.ASCII("SparkleApp"))
                .applicationVersion(getVkVersion(Version.current()))
                .apiVersion(VK_API_VERSION_1_4);

        VkInstanceCreateInfo createInfo = VkInstanceCreateInfo.calloc(stack)
                .sType(VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO)
                .pApplicationInfo(appInfo)
                .flags(0)
                .ppEnabledExtensionNames(GLFWVulkan.glfwGetRequiredInstanceExtensions());

        PointerBuffer instancePtrBuf = stack.mallocPointer(1);
        int resultCode = vkCreateInstance(createInfo, null, instancePtrBuf);

        if (resultCode != VK_SUCCESS) {
            throw new IllegalStateException("Failed to initialize Vulkan (error code " + resultCode + ")");
        }

        return new VkInstance(instancePtrBuf.get(), createInfo);
    }

    private ObjectIntPair<VkPhysicalDevice> pickVkPhysicalDevice(MemoryStack stack) {
        IntBuffer deviceCount = stack.mallocInt(1);
        vkEnumeratePhysicalDevices(vk, deviceCount, null);
        if (deviceCount.get(0) <= 0) {
            throw new IllegalStateException("VK error: No suitable GPUs found");
        }

        PointerBuffer physDevices = stack.mallocPointer(deviceCount.get(0));
        vkEnumeratePhysicalDevices(vk, deviceCount, physDevices);
        physDevices.rewind();
        VkPhysicalDevice physDevice = null;
        int qFamilyIndex = -1;
        while (physDevices.hasRemaining()) {
            // Basically, we're looking for a physical device whose queues support graphics.
            // Shouldn't all GPUs have it? Their second name is "graphics card" after all :P
            VkPhysicalDevice pdHandle = new VkPhysicalDevice(physDevices.get(), vk);

            IntBuffer qFamilyPropsCount = stack.callocInt(1);
            vkGetPhysicalDeviceQueueFamilyProperties(pdHandle, qFamilyPropsCount, null);
            VkQueueFamilyProperties.Buffer qFamilyPropsBuff = VkQueueFamilyProperties.malloc(qFamilyPropsCount.get(0), stack);
            vkGetPhysicalDeviceQueueFamilyProperties(pdHandle, qFamilyPropsCount, qFamilyPropsBuff);

            OptionalInt qFamilyIndexOpt = IntStream.range(0, qFamilyPropsBuff.capacity())
                    .filter(idx -> (qFamilyPropsBuff.get(idx).queueFlags() & VK_QUEUE_GRAPHICS_BIT) != 0)
                    .findFirst();

            if (qFamilyIndexOpt.isPresent()) {
                physDevice = pdHandle;
                qFamilyIndex = qFamilyIndexOpt.getAsInt();
                break;
            }
        }
        if (physDevice == null) {
            throw new IllegalStateException("VK error: Couldn't find GPU with graphics queue support");
        }
        return new ObjectIntImmutablePair<>(physDevice, qFamilyIndex);
    }

    private VkDevice createVkLogicalDevice(MemoryStack stack) {
        VkDeviceQueueCreateInfo.Buffer qCreateInfos = VkDeviceQueueCreateInfo.calloc(1, stack)
                .sType(VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO)
                .queueFamilyIndex(qFamilyIndex)
                .pQueuePriorities(stack.callocFloat(1).put(0, 1f));

        VkPhysicalDeviceFeatures physDeviceFeatures = VkPhysicalDeviceFeatures.calloc(stack);
        vkGetPhysicalDeviceFeatures(vkPhysDev, physDeviceFeatures);

        VkDeviceCreateInfo logDeviceCreateInfo = VkDeviceCreateInfo.calloc(stack)
                .sType(VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO)
                .pQueueCreateInfos(qCreateInfos)
                .pEnabledFeatures(physDeviceFeatures);

        PointerBuffer logDevicePtrBuf = stack.callocPointer(1); // NULL by default because using calloc
        int resultCode = vkCreateDevice(vkPhysDev, logDeviceCreateInfo, null, logDevicePtrBuf);
        if (resultCode != VK_SUCCESS) {
            throw new IllegalStateException("VK error: Failed to create logical device (error code " + resultCode + ")");
        }
        return new VkDevice(logDevicePtrBuf.get(0), vkPhysDev, logDeviceCreateInfo);
    }
}
