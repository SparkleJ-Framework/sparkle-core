package net.fokinatorr.sparkle.stage;

import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import net.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.event.input.MouseEvent;
import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.graphics.image.Image;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.graphics.render.renderer.Renderable2D;
import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.util.Constants;
import net.fokinatorr.sparkle.util.DebugUtils;
import net.fokinatorr.sparkle.util.GraphicsUtils;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.EnumSet;

import static lombok.AccessLevel.PRIVATE;
import static net.fokinatorr.sparkle.util.Constants.ROOT;

/**
 * A stage panel that contains control buttons. Pressing these buttons may change the stage's state
 * (e.g. {@linkplain Stage#start start} or {@linkplain Stage#stop stop} its loop).
 */
@FieldDefaults(makeFinal = true, level = PRIVATE)
@RequiredArgsConstructor(access = PRIVATE)
public class ControlPanel implements Renderable2D {

    /**
     * Control panel properties.
     */
    private static final double
            WIDTH_PER_BUTTON = 40,
            HEIGHT = 40,
            BUTTON_WIDTH = 35,
            BUTTON_HEIGHT = 35;

    private static final double
            MARGIN_X = (WIDTH_PER_BUTTON - BUTTON_WIDTH) / 2,
            MARGIN_Y = (HEIGHT - BUTTON_HEIGHT) / 2;

    private static final Path
            START_IMG = ROOT.resolve("assets/textures/control_buttons/start.svg"),
            PAUSE_IMG = ROOT.resolve("assets/textures/control_buttons/pause.svg"),
            STOP_IMG = ROOT.resolve("assets/textures/control_buttons/stop.svg");

    @NonNull
    Stage stage;
    @NonNull
    String id;
    @NonNull
    Corner corner;
    EnumSet<Button> visibleButtons = DebugUtils.isDebuggerAttached()
            ? EnumSet.allOf(Button.class)
            : EnumSet.of(Button.START, Button.STOP);

    @NonFinal
    Image start, pause, stop;
    @NonFinal
    Hitbox2D cachedHB;

    /**
     * Whether this control panel should be visible.
     */
    @NonFinal
    @Getter
    @Setter
    boolean visible = true;
    /**
     * This control panel's graphic effects.
     */
    @Getter
    GraphicEffectMap graphicEffects = new GraphicEffectMap();

    /**
     * Creates a control panel and registers it in the given stage under specified ID anchored at the given corner.
     *
     * @param stage  the stage to attach to
     * @param id     the unique identifier of this panel in the stage
     * @param corner the corner to anchor to
     * @return a new control panel
     */
    public static ControlPanel register(Stage stage, String id, Corner corner) {
        ControlPanel result = new ControlPanel(stage, id, corner);
        stage.registerRenderable(id, result);
        stage.getContext().get(EventDispatcher.class).addListener(MouseEvent.MouseClickedEvent.class, result::clicked);
        return result;
    }

    /**
     * Represents a button controlling state of a stage.
     */
    public enum Button {
        /**
         * Starts the stage with {@link Stage#start()}.
         */
        START,
        /**
         * Suspends execution using {@link DebugUtils#debugSuspend()}, if a debugger is attached.
         */
        PAUSE,
        /**
         * Stops the stage with {@link Stage#stop()}.
         */
        STOP
    }

    /**
     * Represents a stage's corner to anchor a control panel to.
     */
    public enum Corner {
        TOP_LEFT {
            @Override
            double getX(Stage stage, int buttonCount) {
                return 0;
            }

            @Override
            double getY(Stage stage) {
                return 0;
            }
        },
        TOP_RIGHT {
            @Override
            double getX(Stage stage, int buttonCount) {
                return stage.getWidth() - WIDTH_PER_BUTTON * buttonCount;
            }

            @Override
            double getY(Stage stage) {
                return 0;
            }
        },
        BOTTOM_LEFT {
            @Override
            double getX(Stage stage, int buttonCount) {
                return 0;
            }

            @Override
            double getY(Stage stage) {
                return stage.getHeight() - HEIGHT;
            }
        },
        BOTTOM_RIGHT {
            @Override
            double getX(Stage stage, int buttonCount) {
                return stage.getWidth() - WIDTH_PER_BUTTON * buttonCount;
            }

            @Override
            double getY(Stage stage) {
                return stage.getHeight() - HEIGHT;
            }
        };

        abstract double getX(Stage stage, int buttonCount);

        abstract double getY(Stage stage);
    }

    /**
     * Enables the given control button in this panel.
     * @throws NullPointerException if the button is {@code null}
     */
    public void enableButton(Button button) {
        cachedHB = null;
        visibleButtons.add(button);
    }

    /**
     * Disables the given control button in this panel.
     */
    public void disableButton(Button button) {
        cachedHB = null;
        visibleButtons.remove(button);
    }

    private void clicked(MouseEvent.MouseClickedEvent event) {
        if (visible
            && event.stage() == stage
            && GraphicsUtils.getTargetObject(event) instanceof RenderableID.OtherID(String thatId)
            && id.equals(thatId)
        ) {
            double relativeClickX = event.x() - corner.getX(stage, visibleButtons.size());
            double relativeClickY = event.y() - corner.getY(stage);
            if (relativeClickY >= 0 && relativeClickY < HEIGHT && relativeClickX >= 0 && relativeClickX < WIDTH_PER_BUTTON * visibleButtons.size()) {
                switch (visibleButtons.size()) {
                    case 1 -> buttonClicked(visibleButtons.iterator().next());
                    case 2 ->
                        // If relativeClickX < WIDTH_PER_BUTTON then it's the first button, otherwise the second
                            buttonClicked(
                                    visibleButtons.stream()
                                            .min(relativeClickX < WIDTH_PER_BUTTON ? Comparator.naturalOrder() : Comparator.reverseOrder())
                                            .orElseThrow()
                            );
                    case 3 -> {
                        // There are only 3 buttons, so order is known
                        if (relativeClickX < WIDTH_PER_BUTTON) {
                            stage.start();
                        } else if (relativeClickX < WIDTH_PER_BUTTON * 2) {
                            DebugUtils.debugSuspend();
                        } else {
                            stage.stop();
                        }
                    }
                }
            }
        }
    }

    private void buttonClicked(Button button) {
        switch (button) {
            case START -> stage.start();
            case PAUSE -> DebugUtils.debugSuspend();
            case STOP -> stage.stop();
        }
    }


    @Override
    public double getRotation(RenderingContext ctx) {
        return 0;
    }

    @Override
    public Hitbox2D getBounds(RenderingContext ctx) {
        if (cachedHB == null) {
            double width = WIDTH_PER_BUTTON * visibleButtons.size();
            cachedHB = width == 0
                    ? Hitbox2D.never()
                    : Hitbox2D.shape(new Rectangle2D.Double(0, 0, width, HEIGHT));
        }
        return cachedHB;
    }

    @Override
    public double getScreenScaleX(RenderingContext ctx) {
        return 1;
    }

    @Override
    public double getScreenScaleY(RenderingContext ctx) {
        return 1;
    }

    @Override
    public double getScreenX(RenderingContext ctx) {
        return corner.getX(stage, visibleButtons.size());
    }

    @Override
    public double getScreenY(RenderingContext ctx) {
        return corner.getY(stage);
    }

    @Override
    public void render(RenderCanvas canvas) {
        if (!visibleButtons.isEmpty()) {
            canvas.save();
            Point2D dim = canvas.getDimensions();
            canvas.setStrokeARGB(0x80_00_00_00);
            canvas.setFillARGB(0x80_00_00_00);
            canvas.setLineWidth(1);
            canvas.fillRect(0, 0, dim.x(), dim.y());
            double currentX = MARGIN_X;
            if (visibleButtons.contains(Button.START)) {
                canvas.drawImage(getStartButton(), currentX, MARGIN_Y, BUTTON_WIDTH, BUTTON_HEIGHT);
                currentX += WIDTH_PER_BUTTON;
            }
            if (visibleButtons.contains(Button.PAUSE)) {
                canvas.drawImage(getPauseButton(), currentX, MARGIN_Y, BUTTON_WIDTH, BUTTON_HEIGHT);
                currentX += WIDTH_PER_BUTTON;
            }
            if (visibleButtons.contains(Button.STOP)) {
                canvas.drawImage(getStopButton(), currentX, MARGIN_Y, BUTTON_WIDTH, BUTTON_HEIGHT);
            }
            canvas.restore();
        }
    }

    @Override
    public Point2D getPreferredCanvasSize(RenderingContext ctx) {
        return new Point2D(WIDTH_PER_BUTTON * visibleButtons.size(), HEIGHT);
    }


    private Image getStartButton() {
        if (start == null) {
            GraphicsManager graphics = stage.getContext().get(GraphicsManager.class);
            start = graphics.hasLoadedImage(START_IMG)
                    ? graphics.getLoadedImage(START_IMG)
                    : graphics.loadImage(START_IMG, false);
        }
        return start;
    }

    private Image getPauseButton() {
        if (pause == null) {
            GraphicsManager graphics = stage.getContext().get(GraphicsManager.class);
            if (Constants.RANDOM.nextFloat() < 0.02f) {
                Path nothingToSeeHerePleaseKeepGoing = ROOT.resolve("assets/textures/control_buttons/test.svg");
                pause = graphics.hasLoadedImage(nothingToSeeHerePleaseKeepGoing)
                        ? graphics.getLoadedImage(nothingToSeeHerePleaseKeepGoing)
                        : graphics.loadImage(nothingToSeeHerePleaseKeepGoing, false);
            } else {
                pause = graphics.hasLoadedImage(PAUSE_IMG)
                        ? graphics.getLoadedImage(PAUSE_IMG)
                        : graphics.loadImage(PAUSE_IMG, false);
            }
        }
        return pause;
    }

    private Image getStopButton() {
        if (stop == null) {
            GraphicsManager graphics = stage.getContext().get(GraphicsManager.class);
            stop = graphics.hasLoadedImage(STOP_IMG)
                    ? graphics.getLoadedImage(STOP_IMG)
                    : graphics.loadImage(STOP_IMG, false);
        }
        return stop;
    }
}
