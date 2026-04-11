package ru.fokinatorr.sparkle.graphics.impl;

import it.unimi.dsi.fastutil.objects.ObjectIntPair;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.lwjgl.PointerBuffer;
import org.lwjgl.vulkan.*;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.graphics.render.RenderingContext;
import ru.fokinatorr.sparkle.graphics.render.renderer.RendererRegistry;
import ru.fokinatorr.sparkle.graphics.render.surface.RenderingSurface;
import ru.fokinatorr.sparkle.stage.Stage;

import java.util.List;
import java.util.Objects;

import static lombok.AccessLevel.*;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.VK14.*;

/**
 * A Vulkan rendering context.
 */
@FieldDefaults(makeFinal = true, level = PROTECTED)
@Getter
public abstract class AbstractVKContext implements RenderingContext {
    AppContext context;
    RenderingSurface surface;
    Stage stage;
    VKRenderCanvas canvas;
    @NonFinal
    @Getter(NONE)
    boolean closed;

    // Vulkan handles
    VkDevice vkDevice;
    VkQueue vkQ;

    protected AbstractVKContext(
            AppContext context,
            RenderingSurface surface,
            Stage stage,
            VkDevice vkDevice, int qFamilyIndex
    ) {
        this.context = Objects.requireNonNull(context, "context");
        this.surface = Objects.requireNonNull(surface, "surface");
        this.stage = Objects.requireNonNull(stage, "stage");
        this.vkDevice = Objects.requireNonNull(vkDevice, "VkDevice");

        try (var stack = stackPush()) {
            // <editor-fold desc="Create graphics queue" defaultstate="collapsed">
            PointerBuffer qPtrBuf = stack.callocPointer(1); // NULL by default
            vkGetDeviceQueue(vkDevice, qFamilyIndex, 0, qPtrBuf);
            this.vkQ = new VkQueue(qPtrBuf.get(0), vkDevice);
            // </editor-fold>
            this.canvas = createCanvas();
        }
    }

    protected abstract VKRenderCanvas createCanvas();

    @Override
    public void close() {
        if (!closed) {
            canvas.close();
            surface.close();
            closed = true;
        }
    }

    protected void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("This context is closed");
        }
    }

    @SuppressWarnings("unchecked")
    protected void renderStage(boolean renderControlBar) {
        RendererRegistry registry = context.get(RendererRegistry.class);
        for (ObjectIntPair<String> spriteId : stage.getSpriteLayers()) {
            Object renderable = stage.getSprite(spriteId.left(), spriteId.rightInt()); // TODO allow Stage to store not only sprites
            registry.get((Class<Object>) renderable.getClass()).render(renderable, canvas);
        }
        if (renderControlBar) {
            // TODO render stage's control bar
        }
    }
}
