package ru.fokinatorr.sparkle.graphics;

import lombok.experimental.UtilityClass;
import ru.fokinatorr.sparkle.graphics.image.Image;
import ru.fokinatorr.sparkle.graphics.render.RenderCanvas;
import ru.fokinatorr.sparkle.internal.access.SharedSecrets;
import ru.fokinatorr.sparkle.internal.access.StageAccess;
import ru.fokinatorr.sparkle.phys2d.Point2D;
import ru.fokinatorr.sparkle.stage.Stage;

import javax.imageio.ImageIO;
import java.util.Objects;
import java.util.function.Supplier;

import static ru.fokinatorr.sparkle.graphics.render.RenderCanvas.ORIGINAL_SIZE;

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

        if (w == ORIGINAL_SIZE || h == ORIGINAL_SIZE) {
            if (!image.isReady()) image.prepare(); // perform lazy loading
            var reader = image.createPixelReader();
            if (w == ORIGINAL_SIZE) w = reader.getWidth();
            if (h == ORIGINAL_SIZE) h = reader.getHeight();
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
}
