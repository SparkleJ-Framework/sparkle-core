import it.unimi.dsi.fastutil.Pair;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ru.fokinatorr.sparkle.assets.Assets;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.context.DefaultAppContext;
import ru.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import ru.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import ru.fokinatorr.sparkle.graphics.GraphicsManager;
import ru.fokinatorr.sparkle.graphics.font.FontProvider;
import ru.fokinatorr.sparkle.graphics.impl.OpenGLGraphicsManager;
import ru.fokinatorr.sparkle.graphics.render.RenderCanvas;
import ru.fokinatorr.sparkle.graphics.render.RenderingContext;
import ru.fokinatorr.sparkle.graphics.render.renderer.Renderable2D;
import ru.fokinatorr.sparkle.graphics.render.renderer.RendererRegistry;
import ru.fokinatorr.sparkle.phys2d.Hitbox2D;
import ru.fokinatorr.sparkle.stage.Stage;
import ru.fokinatorr.sparkle.stage.StageCreator;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static ru.fokinatorr.sparkle.util.WaitUtils.*;

@Slf4j
public class GraphicsManagerTest {

    static AppContext context;
    static OpenGLGraphicsManager graphicsManager;
    static Thread graphicsThread;

    @Test
    void testSimpleShape() {
        AtomicReference<SimpleShape> simpleShape = new AtomicReference<>();
        AtomicReference<Pair<Stage, RenderingContext>> ctxPair = new AtomicReference<>();
        graphicsManager.runLater(() -> ctxPair.set(graphicsManager.createWindowContext("Simple Shape", new StageCreator() {
            @Override
            public Assets getStageAssets() {
                return Assets.empty();
            }

            @Override
            public void customize(Stage stage) {
                simpleShape.set(new SimpleShape(stage));
                stage.registerRenderable("theShape", simpleShape.get());
            }
        })));
        waitUntil(() -> ctxPair.get() != null);
        Stage stage = ctxPair.get().left();
        RenderingContext ctx = ctxPair.get().right();

        assertEquals(simpleShape.get(), stage.getRenderable("theShape"));

        waitUntil(ctx::shouldClose);
    }

    @BeforeAll
    static void init() {
        log.info("------------ GRAPHICS TESTS ------------");
        log.info("Make sure a window appears for each test");
        waitFor(750);

        context = new DefaultAppContext()
                .register(EventDispatcher.class, EventDispatcher.newDefault())
                .register(RendererRegistry.class, RendererRegistry.withDefaults())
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
                            waitFor(1);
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
        graphicsThread.interrupt();
        graphicsThread.join();
        context.close();
        log.warn("------------- END GRAPHICS TESTS --------------");
    }

    static class SimpleShape implements Renderable2D {
        static final GraphicEffectMap EMPTY = new GraphicEffectMap();

        final Shape shape;

        public SimpleShape(Stage stage) {
            double s = 50;
            shape = new Ellipse2D.Double((stage.getWidth() - s) / 2, (stage.getHeight() - s) / 2, s, s);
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
        public double getStretchX() {
            return 100;
        }

        @Override
        public double getStretchY() {
            return 100;
        }

        @Override
        public Hitbox2D getHitbox() {
            return Hitbox2D.shape(shape);
        }

        @Override
        public void render(RenderCanvas canvas) {
            canvas.save();
            canvas.setStrokeARGB(0xFF_FF_00_00);
            canvas.setFillARGB(0xFF_FF_00_00);
            canvas.setLineWidth(1);
            canvas.fillShape(shape);
            canvas.restore();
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
