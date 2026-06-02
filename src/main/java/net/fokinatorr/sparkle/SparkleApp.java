package net.fokinatorr.sparkle;

import lombok.Getter;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.context.DefaultAppContext;
import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.stage.Stage;
import net.fokinatorr.sparkle.stage.sprite.Sprite;

import java.util.List;

import static java.lang.StackWalker.Option.RETAIN_CLASS_REFERENCE;

/**
 * Base class for all Sparkle apps.
 * <p>
 * Subclasses must:
 * <ul>
 *   <li>Have a public no-argument constructor. <i><b>Note</b>: it is recommended to define no constructor at all
 *   (letting the compiler generate a nullary one) and move initialization to {@link #init()}, since at the moment of object
 *   construction, all getters return {@code null}.</i></li>
 *   <li>Override {@link #start(GraphicsManager)}</li>
 * </ul>
 * <p>
 * Example:
 * <pre>{@code
 * public class MyGame extends SparkleApp {
 *     private static final Assets STAGE = ...;
 *     private static final Assets PLAYER = ...;
 *
 *     public static void main(String[] args) {
 *         SparkleApp.launch(SparkleInit.DEFAULT, args);
 *     }
 *
 *     private static Stage primaryStage;
 *
 *     protected void start(GraphicsManager gm) {
 *         RenderingContext renderCtx = gm.createWindowContext("My Game", new StageCreator() {
 *             @Override
 *             public Assets getStageAssets() {
 *                 return STAGE;
 *             }
 *
 *             @Override
 *             public void customize(Stage stage) {
 *                 stage.setSize(480, 360); // Scratch's stage size
 *
 *                 Sprite player = new Sprite(PLAYER);
 *                 player.setX(-100);
 *                 player.setRotationMode(RotationMode.LEFT_RIGHT);
 *                 player.setCostume("blue");
 *                 stage.registerSprite("player", player);
 *
 *                 // ...
 *                 Global.registerEventListener(new MyGameLogic());
 *             }
 *         });
 *         primaryStage = renderCtx.getStage();
 *         renderCtx.getSurface().show();
 *     }
 * }
 * }</pre>
 */
public abstract class SparkleApp {
    private static final StackWalker STACK_WALKER = StackWalker.getInstance(RETAIN_CLASS_REFERENCE);

    /**
     * Called once during startup on the same thread that called
     * one of the {@code launch} methods, before creating audio/graphics loops.
     * Override to configure beans, load assets, register event listeners, etc.
     * (Use {@link #getContext()} to access the app context.)
     *
     * @throws Exception on error
     */
    protected void init() throws Exception {
    }

    /**
     * Called after {@link #init()} on the graphics thread. Use to create and initialize rendering contexts
     * (e.g. registering {@link Sprite}s or other renderable objects) and register {@link Stage}-dependent event listeners.
     * <p>Note: if no rendering contexts are created in this method, the app will immediately terminate.
     * <p><i>This method is never called for headless apps!</i>
     *
     * @param graphics the graphics manager
     * @throws Exception on error
     */
    protected abstract void start(GraphicsManager graphics) throws Exception;

    /**
     * Called during shutdown on the terminator thread, when all rendering contexts close or on explicit shutdown request.
     * Override to clean up resources.
     *
     * @throws Exception on error
     */
    protected void stop() throws Exception {
    }

    /**
     * Command line arguments (immutable).
     */
    @Getter
    List<String> parameters; // stable
    /**
     * The app's context.
     */
    @Getter
    AppContext context;      // stable
    /**
     * The current app state.
     */
    @Getter
    State state;             // NOT stable

    Thread audioThread;      // stable
    Thread graphicsThread;   // stable
    Thread terminatorThread; // NOT stable

    /**
     * Launches a Sparkle app.
     *
     * @param appClass the app class to launch
     * @param init     the init configuration
     * @param args     optional command-line arguments
     * @return the launched app instance
     */
    public static <A extends SparkleApp> A launch(Class<A> appClass, SparkleInit init, String... args) {
        return Lifecycle.launch(appClass, init, args, DefaultAppContext::createWithDefaults, false);
    }

    /**
     * Launches a headless Sparkle app (no audio and graphics).
     *
     * @param appClass the app class to launch
     * @param init     the init configuration
     * @param args     optional command-line arguments
     * @return the launched app instance
     */
    public static <A extends SparkleApp> A launchHeadless(Class<A> appClass, SparkleInit init, String... args) {
        return Lifecycle.launch(appClass, init, args, DefaultAppContext::createHeadless, true);
    }

    /**
     * Launches a Sparkle app, using the directly calling class as the app class.
     *
     * @param init     the init configuration
     * @param args     optional command-line arguments
     * @return the launched app instance
     * @throws ClassCastException if caller class is not a {@code SparkleApp}
     */
    public static SparkleApp launch(SparkleInit init, String... args) {
        return Lifecycle.launch(callerAsAppClass(STACK_WALKER.getCallerClass()), init, args, DefaultAppContext::createWithDefaults, false);
    }

    /**
     * Launches a headless Sparkle app, using the directly calling class as the app class.
     *
     * @param init     the init configuration
     * @param args     optional command-line arguments
     * @return the launched app instance
     * @throws ClassCastException if caller class is not a {@code SparkleApp}
     */
    public static SparkleApp launchHeadless(SparkleInit init, String... args) {
        return Lifecycle.launch(callerAsAppClass(STACK_WALKER.getCallerClass()), init, args, DefaultAppContext::createHeadless, true);
    }

    /**
     * Attempts to gracefully terminate execution of this app.
     * @throws InterruptedException if interrupted while waiting
     * @throws IllegalStateException if this app hasn't been started yet
     * @see State
     */
    public final void terminate() throws InterruptedException {
        if (state == State.NEW || state == State.INITIALIZED) {
            throw new IllegalStateException("App hasn't started yet");
        }
        if (state == State.RUNNING) {
            Lifecycle.terminate(this);
        }
    }

    /**
     * The app state.
     */
    public enum State {
        /**
         * The app instance was just created. Calling {@link SparkleApp#terminate()} at this state is illegal.
         */
        NEW,
        /**
         * The app instance has been initialized and is about to start. Calling {@link SparkleApp#terminate()} at this state is illegal.
         */
        INITIALIZED,
        /**
         * The app instance is running. Calling {@link SparkleApp#terminate()} at this state will cause graceful exit.
         */
        RUNNING,
        /**
         * The app instance is being terminated. Calling {@link SparkleApp#terminate()} at this state does nothing.
         */
        TERMINATING,
        /**
         * The app instance is terminated. Calling {@link SparkleApp#terminate()} at this state does nothing.
         */
        TERMINATED
    }


    private static Class<? extends SparkleApp> callerAsAppClass(Class<?> caller) {
        // We take caller as argument, because if we do STACK_WALKER.getCallerClass() here, we will always get SparkleApp.class
        if (!SparkleApp.class.isAssignableFrom(caller)) {
            throw new ClassCastException("Caller class is not an instance of SparkleApp: " + caller);
        }
        return caller.asSubclass(SparkleApp.class);
    }
}
