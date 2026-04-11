package ru.fokinatorr.sparkle.graphics.impl;

import org.lwjgl.vulkan.VkDevice;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.graphics.render.surface.EmbeddedSurface;
import ru.fokinatorr.sparkle.graphics.render.surface.RenderingSurface;
import ru.fokinatorr.sparkle.stage.Stage;

/**
 * A VK context for embedded surfaces.
 */
public class VKEmbeddedContext extends AbstractVKContext {
    protected VKEmbeddedContext(AppContext context, EmbeddedSurface surface, Stage stage, VkDevice vkDevice, int qFamilyIndex) {
        super(context, surface, stage, vkDevice, qFamilyIndex);
    }

    @Override
    protected VKRenderCanvas createCanvas() {
        // TODO
    }

    @Override
    public void present() {
        ensureOpen();

        EmbeddedSurface s = getSurface();
        var fb = s.acquireBuffer();
        canvas.attachTarget(fb);
        renderStage(true);
        canvas.flush();
        s.present(fb);
    }

    @Override
    public EmbeddedSurface getSurface() {
        return (EmbeddedSurface) surface;
    }
}
