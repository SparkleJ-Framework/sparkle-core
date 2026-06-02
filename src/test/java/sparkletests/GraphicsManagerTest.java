package sparkletests;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.assets.Assets;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.context.DefaultAppContext;
import net.fokinatorr.sparkle.effect.graphics.GraphicEffect;
import net.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.event.lifecycle.StageStateChangeEvent;
import net.fokinatorr.sparkle.event.lifecycle.TickEvent;
import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.graphics.font.FontProvider;
import net.fokinatorr.sparkle.graphics.impl.OpenGLGraphicsManager;
import net.fokinatorr.sparkle.graphics.render.RenderCanvas;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.graphics.render.renderer.PhysicalRenderable2D;
import net.fokinatorr.sparkle.graphics.render.renderer.RendererRegistry;
import net.fokinatorr.sparkle.graphics.render.surface.WindowSurface;
import net.fokinatorr.sparkle.phys.RotationMode;
import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Point2D;
import net.fokinatorr.sparkle.stage.ControlPanel;
import net.fokinatorr.sparkle.stage.Stage;
import net.fokinatorr.sparkle.stage.StageCreator;
import net.fokinatorr.sparkle.stage.sprite.Sprite;
import net.fokinatorr.sparkle.util.Constants;
import net.fokinatorr.sparkle.util.concurrent.ContextInheritingThreadFactory;
import net.fokinatorr.sparkle.util.concurrent.ThreadType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.lang.ref.Cleaner;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static net.fokinatorr.sparkle.util.WaitUtils.waitFor;
import static net.fokinatorr.sparkle.util.WaitUtils.waitUntil;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static sparkletests.TestConstants.resource;

@Slf4j
public class GraphicsManagerTest {

    static AppContext context;
    static OpenGLGraphicsManager graphicsManager;
    static Thread graphicsThread;

    @Test
    @Disabled("Broken; to be fixed in a future release")
    void testGraphicEffects() {
        AtomicReference<RenderingContext> ctxRef = new AtomicReference<>();
        graphicsManager.runLater(() -> {
            ctxRef.set(graphicsManager.createWindowContext("Graphic Effects", new StageCreator() {
                @Override
                public Assets getStageAssets() {
                    return Assets.empty();
                }

                @Override
                public void customize(Stage stage) {
                    stage.registerRenderable("square", new RedSquare(100));
                }
            }));
            WindowSurface window = (WindowSurface) ctxRef.get().getSurface();
            window.setResizable(false);
            window.show();
        });
        waitUntil(() -> ctxRef.get() != null);
        RenderingContext ctx = ctxRef.get();
        Stage stage = ctx.getStage();

        RedSquare square = stage.getRenderable("square");
        waitFor(750);
        for (int i = 0; i < 360; i++) {
            square.graphicEffects.increment(GraphicEffect.HUE_SHIFT, 1);
            waitFor(3);
        }
        square.graphicEffects.removeDouble(GraphicEffect.HUE_SHIFT);
        waitFor(500);
        graphicPosNeg(square.graphicEffects, GraphicEffect.SKEW_X);
        waitFor(250);
        graphicPosNeg(square.graphicEffects, GraphicEffect.SKEW_Y);
        waitFor(500);
        graphicPosNeg(square.graphicEffects, GraphicEffect.BULGE);
        waitFor(500);
        graphicPosNeg(square.graphicEffects, GraphicEffect.WHIRL);
        waitFor(500);
        graphicPosNeg(square.graphicEffects, GraphicEffect.BRIGHTNESS);
        waitFor(500);
        graphicPos(square.graphicEffects, GraphicEffect.PIXELATION);
        waitFor(500);
        graphicPos(square.graphicEffects, GraphicEffect.MOSAIC);
        waitFor(500);
        graphicPos(square.graphicEffects, GraphicEffect.FADE);
        waitFor(1000);
        ctx.setShouldClose();
    }

    static void graphicPosNeg(GraphicEffectMap effects, GraphicEffect effect) {
        for (int i = 0; i < 100; i++) {
            effects.increment(effect, 1);
            waitFor(3);
        }
        waitFor(10);
        for (int i = 0; i < 100; i++) {
            effects.decrement(effect, 2);
            waitFor(3);
        }
        waitFor(10);
        for (int i = 0; i < 100; i++) {
            effects.increment(effect, 1);
            waitFor(3);
        }
        effects.removeDouble(effect);
    }

    static void graphicPos(GraphicEffectMap effects, GraphicEffect effect) {
        for (int i = 0; i < 100; i++) {
            effects.increment(effect, 1);
            waitFor(3);
        }
        waitFor(10);
        for (int i = 0; i < 100; i++) {
            effects.decrement(effect, 1);
            waitFor(3);
        }
        effects.removeDouble(effect);
    }

    @Test
    void testSimpleShape() {
        AtomicReference<RenderingContext> ctxRef = new AtomicReference<>();
        graphicsManager.runLater(() -> {
            ctxRef.set(graphicsManager.createWindowContext("Moving Square", new StageCreator() {
                @Override
                public Assets getStageAssets() {
                    return Assets.empty();
                }

                @Override
                public void customize(Stage stage) {
                    stage.setFPSLimit(30);
                    stage.registerRenderable("square", new RedSquare(50))
                            .registerRenderable("circle", new BlueCircle(200));
                }
            }));
            ctxRef.get().getSurface().show();
        });
        waitUntil(() -> ctxRef.get() != null);
        RenderingContext ctx = ctxRef.get();
        Stage stage = ctx.getStage();

        RedSquare square = stage.getRenderable("square");
        for (int i = 0; i < 30*15; i++) {
            square.x = org.joml.Math.cos((float) System.nanoTime() / Constants.NANOS_PER_SECOND) * 100;
            square.y = org.joml.Math.sin((float) System.nanoTime() / Constants.NANOS_PER_SECOND) * 100;

            square.direction = (90 + (double) System.nanoTime() / Constants.NANOS_PER_SECOND * 100) % 180;
            square.stretchX = (org.joml.Math.cos((float) System.nanoTime() / Constants.NANOS_PER_SECOND) + 1.5) * 100;
            square.stretchY = (org.joml.Math.sin((float) System.nanoTime() / Constants.NANOS_PER_SECOND) + 1.5) * 100;
            waitFor(33);
        }
        ctx.setShouldClose();
    }

    public static final Assets SCRATCH_CAT = Assets.fromLoaded(
            List.of(
                    new Assets.NamedAsset("1", resource("assets/sprite/cat1.svg")),
                    new Assets.NamedAsset("2", resource("assets/sprite/cat2.svg"))
            ),
            List.of()
    );

    @Test
    void testSprites() {
        AtomicReference<RenderingContext> ctxRef = new AtomicReference<>();
        graphicsManager.runLater(() -> {
            ctxRef.set(graphicsManager.createWindowContext("Sprites", new StageCreator() {
                @Override
                public Assets getStageAssets() {
                    return Assets.fromLoaded(
                            List.of(new Assets.NamedAsset("the_backdrop", resource("assets/stage/at_symbol.png"))),
                            List.of()
                    );
                }

                @Override
                public void customize(Stage stage) {
                    stage.setSize(640, 360);

                    Sprite cat1 = new Sprite(SCRATCH_CAT), cat2 = new Sprite(SCRATCH_CAT);
                    cat1.setX(-100);
                    cat2.setX(100);
                    stage
                            .registerSprite("cat1", cat1)
                            .registerSprite("cat2", cat2);
                }
            }));
            ctxRef.get().getSurface().show();
        });
        waitUntil(() -> ctxRef.get() != null);
        RenderingContext ctx = ctxRef.get();
        Stage stage = ctx.getStage();

        Sprite cat1 = stage.getMainSprite("cat1"), cat2 = stage.getMainSprite("cat2");
        cat2.setRotationMode(RotationMode.LEFT_RIGHT);
        for (int i = 0; i < 36; i++) {
            waitFor(250);
            cat1.incrementCostume();
            cat1.moveSteps(10);
            cat1.rotateLeft(10);
            cat2.rotateRight(180);
        }
        waitFor(250);
        cat1.setVisible(false);
        waitFor(250);
        cat1.setVisible(true);
        cat2.setVisible(false);
        waitFor(250);
        cat2.setVisible(true);
        waitFor(250);
        cat1.setRotationMode(RotationMode.LOOK_AT);
        cat2.setRotationMode(RotationMode.LOOK_AT);
        cat1.rotateRight(15);
        cat2.rotateLeft(15);
        for (int i = 0; i < 2000; i++) {
            cat1.moveSteps(1);
            if (Math.abs(cat1.getX() * 2) >= stage.getWidth() || Math.abs(cat1.getY() * 2) >= stage.getHeight()) {
                cat1.bounce();
            }
            cat2.moveSteps(1);
            if (Math.abs(cat2.getX() * 2) >= stage.getWidth() || Math.abs(cat2.getY() * 2) >= stage.getHeight()) {
                cat2.bounce();
            }
            waitFor(1);
        }
        ctx.setShouldClose();
    }

    @Test
    void testControlPanel() {
        AtomicReference<RenderingContext> ctxRef = new AtomicReference<>();
        graphicsManager.runLater(() -> {
            ctxRef.set(graphicsManager.createWindowContext("Control Panel", new StageCreator() {
                @Override
                public Assets getStageAssets() {
                    return Assets.empty();
                }

                @Override
                public void customize(Stage stage) {
                    Sprite cat = new Sprite(SCRATCH_CAT);
                    cat.setVisible(false);
                    stage.registerSprite("cat", cat);
                    ControlPanel.register(stage, "control_panel", ControlPanel.Corner.TOP_LEFT); // top left is default Scratch placement

                    EventDispatcher events = context.get(EventDispatcher.class);
                    events.addListener(StageStateChangeEvent.StartEvent.class, e -> {
                        if (e.getStage() == stage) {
                            cat.setVisible(true);
                        }
                    });
                    events.addListener(TickEvent.class, e -> {
                        if (e.getStage() == stage) {
                            cat.setCostume((int) ((System.nanoTime() / Constants.NANOS_PER_SECOND) % 2));
                        }
                    });
                    events.addListener(StageStateChangeEvent.StopEvent.class, e -> {
                        if (e.getStage() == stage) {
                            cat.setVisible(false);
                        }
                    });
                }
            }));
            ctxRef.get().getSurface().show();
        });
        waitUntil(() -> ctxRef.get() != null);
        RenderingContext ctx = ctxRef.get();
        log.warn("Click the buttons of the control panel;");
        log.warn("start button must make the cat appear, stop - disappear,");
        log.warn("pause must appear in debug mode and suspend execution when clicked");
        waitFor(10000);
        ctx.setShouldClose();
    }

    @BeforeAll
    static void init() {
        log.info("------------ GRAPHICS TESTS ------------");
        assumeFalse(GraphicsEnvironment.isHeadless(), "Headless environment, skipping tests");
        log.info("Make sure a window appears for each test");
        waitFor(750);

        System.setProperty("joml.fastmath", "true");
        context = new DefaultAppContext()
                .register(EventDispatcher.class, EventDispatcher.newDefault())
                .register(RendererRegistry.class, RendererRegistry.withDefaults())
                .register(Cleaner.class, Cleaner.create(new ContextInheritingThreadFactory("cleaner-worker", ThreadType.VIRTUAL)))
                .register(FontProvider.class, FontProvider.defaultProvider());
        AtomicBoolean initDone = new AtomicBoolean();
        graphicsThread = Thread.ofPlatform()
                .name("sparkle-graphics")
                .start(() -> {
                    log.info("Initializing the graphics manager...");
                    try (var _ = graphicsManager = new OpenGLGraphicsManager(context)) {
                        context.register(GraphicsManager.class, graphicsManager);
                        initDone.set(true);
                        log.info("Done. Entering main loop...");
                        while (!Thread.interrupted()) {
                            graphicsManager.tick();
                        }
                        log.info("Requested interrupt; cleaning up...");
                    } catch (Throwable t) {
                        log.error("Exception in graphics loop", t);
                        log.info("Cleaning up...");
                    }
                    log.info("Stopping...");
                });
        waitUntil(initDone::get);
    }

    @AfterAll
    static void destroy() throws Exception {
        if (graphicsThread != null && graphicsThread.isAlive()) {
            graphicsThread.interrupt();
            graphicsThread.join();
        }
        if (context != null) {
            context.close();
        }
        log.warn("------------- END GRAPHICS TESTS --------------");
    }

    @Getter
    static class RedSquare implements PhysicalRenderable2D {
        final Shape shape;
        final Hitbox2D hitbox;
        final double size;
        final Point2D canvasDim;
        final GraphicEffectMap graphicEffects = new GraphicEffectMap();
        double
                x = 0,
                y = 0,
                direction = 90,
                stretchX = 100,
                stretchY = 100;

        public RedSquare(double size) {
            this.size = size;
            canvasDim = new Point2D(size + 2, size + 2); // extra size for border
            shape = new Rectangle2D.Double(1, 1, size, size);
            hitbox = Hitbox2D.shape(new Rectangle2D.Double(size / -2, size / -2, size, size));
        }

        @Override
        public RotationMode getRotationMode() {
            return RotationMode.ALL_AROUND;
        }

        @Override
        public Hitbox2D getHitbox() {
            return hitbox;
        }

        @Override
        public void render(RenderCanvas canvas) {
            canvas.save();
            canvas.setStrokeARGB(0xFF_FF_00_00);
            canvas.setFillARGB(0x80_FF_00_00);
            canvas.setLineWidth(1);
            canvas.fillShape(shape);
            canvas.restore();
        }

        @Override
        public Point2D getPreferredCanvasSize(RenderingContext ctx) {
            return canvasDim;
        }

        @Override
        public boolean isVisible() {
            return true;
        }
    }

    static class BlueCircle implements PhysicalRenderable2D {

        static final GraphicEffectMap EMPTY = new GraphicEffectMap();
        final double diameter;
        final Point2D canvasDim;
        final Shape shape;
        final Hitbox2D hb;

        public BlueCircle(double diameter) {
            this.diameter = diameter;
            canvasDim = new Point2D(diameter + 2, diameter + 2); // extra size for border
            shape = new Ellipse2D.Double(1, 1, diameter, diameter);
            hb = Hitbox2D.shape(new Ellipse2D.Double(diameter / -2, diameter / -2, diameter, diameter));
        }

        @Override
        public double getX() {
            return 0;
        }

        @Override
        public double getY() {
            return 0;
        }

        @Override
        public double getDirection() {
            return 90;
        }

        @Override
        public RotationMode getRotationMode() {
            return RotationMode.ALL_AROUND;
        }

        @Override
        public double getStretchX() {
            return 100;
        }

        @Override
        public double getStretchY() {
            return 100;
        }

        @Override
        public Hitbox2D getHitbox() {
            return hb;
        }

        @Override
        public void render(RenderCanvas canvas) {
            canvas.save();
            canvas.setStrokeARGB(0xFF_00_00_FF);
            canvas.setLineWidth(1);
            canvas.drawShape(shape);
            canvas.restore();
        }

        @Override
        public Point2D getPreferredCanvasSize(RenderingContext ctx) {
            return canvasDim;
        }

        @Override
        public boolean isVisible() {
            return true;
        }

        @Override
        public GraphicEffectMap getGraphicEffects() {
            return EMPTY;
        }
    }
}
