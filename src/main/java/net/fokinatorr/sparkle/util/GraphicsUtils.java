package net.fokinatorr.sparkle.util;

import lombok.experimental.UtilityClass;
import net.fokinatorr.sparkle.event.input.MouseEvent;
import net.fokinatorr.sparkle.graphics.image.Image;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.graphics.render.renderer.Renderable2D;
import net.fokinatorr.sparkle.graphics.render.renderer.Renderer;
import net.fokinatorr.sparkle.graphics.render.renderer.RendererRegistry;
import net.fokinatorr.sparkle.internal.access.SharedSecrets;
import net.fokinatorr.sparkle.internal.access.StageAccess;
import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.stage.RenderableID;
import net.fokinatorr.sparkle.stage.Stage;

import java.util.Objects;
import java.util.function.Supplier;

import static net.fokinatorr.sparkle.graphics.render.RenderCanvas.ORIGINAL_SIZE;

/**
 * Graphics-related utilities.
 */
@UtilityClass
public class GraphicsUtils {
    private static final StageAccess stageAcc = SharedSecrets.getStageAccess();

    /**
     * Draws an image on the given canvas as if the origin is in the center, not in the top-left corner.
     *
     * @param canvas the canvas to draw on
     * @param image  the image to draw
     * @param x      the X coordinate of center
     * @param y      the Y coordinate of center
     * @param w      the preferred width
     * @param h      the preferred height
     * @see RenderCanvas#drawImage(Image, double, double, double, double)
     */
    public void drawImageOriginCenter(RenderCanvas canvas, Image image,
                                      double x, double y,
                                      double w, double h) {
        Objects.requireNonNull(canvas, "canvas");
        Objects.requireNonNull(image, "image");

        if (!image.isReady()) image.prepare();
        if (w == ORIGINAL_SIZE || h == ORIGINAL_SIZE) {
            if (w == ORIGINAL_SIZE) w = image.getIntrinsicWidth();
            if (h == ORIGINAL_SIZE) h = image.getIntrinsicHeight();
        }

        Point2D dim = canvas.getDimensions();
        canvas.drawImage(
                image,
                (dim.x() - w) / 2 + x, (dim.y() - h) / 2 - y,
                w, h
        );
    }

    /**
     * Runs the given code, disabling redraws on the given stage.
     * <p><i>Note for Scratchers: This method's functionality is similar to "run without screen refresh" in
     * custom blocks, except you can use it with any code.</i>
     *
     * @param stage the stage to suppress redraws for
     * @param run   what should be executed
     */
    public void runWithoutStageRedraw(Stage stage, Runnable run) {
        stageAcc.setSuppressRedraw(stage, true);
        try {
            run.run();
        } finally {
            stageAcc.setSuppressRedraw(stage, false);
        }
    }

    /**
     * Runs the given code, disabling redraws on the given stage, and returns the code's result.
     * <p><i>Note for Scratchers: This method's functionality is similar to "run without screen refresh" in
     * custom blocks, except you can use it with any code.</i>
     *
     * @param stage the stage to suppress redraws for
     * @param run   what should be executed
     * @param <T>   the type of return value
     * @return the value returned by {@code run}
     */
    public <T> T getWithoutStageRedraw(Stage stage, Supplier<T> run) {
        stageAcc.setSuppressRedraw(stage, true);
        try {
            return run.get();
        } finally {
            stageAcc.setSuppressRedraw(stage, false);
        }
    }

    /**
     * Returns the ID of the object that the mouse cursor hovers over as specified by the given {@link MouseEvent}
     * instance. If no object was targeted, returns {@code null}. This can be treated as the stage itself being targeted.
     * @param event a certain event related to mouse
     * @return the target renderable object, or {@code null} if no object was targeted
     */
    public RenderableID<?> getTargetObject(MouseEvent event) {
        Point2D pos = event.position();
        Stage stage = event.stage();
        RendererRegistry renderers = stage.getContext().get(RendererRegistry.class);
        for (RenderableID<?> id : stage.getLayers().reversed()) {
            Object obj = id.getFrom(stage);
            Renderer<Object> renderer = renderers.get(obj.getClass());
            Hitbox2D objHitbox = renderer.getBounds(obj, stage.getRenderContext());
            if (objHitbox.contains(pos)) {
                return id;
            }
        }
        return null;
    }

    /**
     * Returns the bounds of the given object on the given stage.
     * <p>This method should be used instead of {@link Renderable2D#getBounds(RenderingContext)}, since it
     * doesn't apply transforms.
     * @param id the object's ID
     * @param stage the stage
     * @return the object's bounds on the stage
     */
    public Hitbox2D getBounds(RenderableID<?> id, Stage stage) {
        Object obj = id.getFrom(stage);
        RendererRegistry renderers = stage.getContext().get(RendererRegistry.class);
        Renderer<Object> renderer = renderers.get(obj.getClass());
        return renderer.getBounds(obj, stage.getRenderContext());
    }
}
