package net.fokinatorr.sparkle;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.audio.AudioManager;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.context.AppContextHolder;
import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.util.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.function.Supplier;

import static net.fokinatorr.sparkle.util.WaitUtils.*;
import static org.lwjgl.system.Configuration.DEBUG;
import static org.lwjgl.system.Configuration.LIBRARY_PATH;

/**
 * Manages the full lifecycle of a Sparkle application.
 * <p>
 * This class handles:
 * <ul>
 *   <li>App instantiation</li>
 *   <li>Thread management (audio, graphics, terminator)</li>
 *   <li>Logging setup</li>
 *   <li>Shutdown hook registration</li>
 *   <li>Clean termination</li>
 * </ul>
 * <p>
 */
@Slf4j
@UtilityClass
final class Lifecycle {

    /**
     * Launches the given app.
     *
     * @param appClass the app class
     * @param init     init config
     * @param args     CLI args
     * @param contextFactory  creator of an app environment (audio and graphics managers should be registered as lazy if they capture the current
     *                 thread in constructor and consider it the respective audio/graphics thread)
     * @param headless whether the context is headless
     * @return the launched application
     */
    <A extends SparkleApp> A launch(Class<A> appClass, SparkleInit init, String[] args, Supplier<AppContext> contextFactory, boolean headless) {
        Objects.requireNonNull(appClass, "app class");
        Objects.requireNonNull(init, "init config");
        Objects.requireNonNull(args, "args");
        Objects.requireNonNull(contextFactory, "context factory");

        try {
            // First set up logging level (using reflection to avoid compile-time logback dependency)
            Logger root = LoggerFactory.getLogger("net.fokinatorr.sparkle");
            Class<?> levelClass = Class.forName("ch.qos.logback.classic.Level");
            Level logLevel = init.getLogLevel();
            Object actualLevel = logLevel == null
                    ? levelClass.getField("OFF").get(null)
                    : levelClass.getMethod("convertAnSLF4JLevel", Level.class).invoke(null, logLevel);

            //noinspection JavaReflectionInvocation
            Class.forName("ch.qos.logback.classic.Logger").getMethod("setLevel", levelClass).invoke(root, actualLevel);
        } catch (Exception e) {
            throw new InternalError("BUG: Could not set log level, did SLF4J implementation change?", e);
        }

        log.info("Starting Sparkle core version {}", Version.current());

        if (headless) {
            log.info("Skipping native extraction; platform-specific components (graphics, audio, etc.) will not work");
        } else {
            log.trace("Extracting JNI libraries");
            DEBUG.set(init.isNativeDebug());
            Path libDir = init.getNativeExtractPath();
            if (libDir == null) {
                try {
                    libDir = Files.createTempDirectory("sparkle-natives");
                } catch (IOException e) {
                    throw report("Could not create temp directory", e);
                }
            }
            if (!Files.isDirectory(libDir)) {
                throw report("Library extraction path should be a directory", new NotDirectoryException(libDir.toString()));
            }
            IOException extractEx = null;
            boolean noLibs = true;
            for (NativeExtractor extractor : ServiceLoader.load(NativeExtractor.class)) {
                log.trace("Found native extractor: {}", extractor.getClass().getName());
                try {
                    extractor.extractTo(libDir);
                    noLibs = false;
                } catch (IOException e) {
                    if (extractEx == null) {
                        extractEx = e;
                    } else {
                        extractEx.addSuppressed(e);
                    }
                }
            }
            if (extractEx != null) {
                throw report("Some native libraries failed to extract", extractEx);
            }
            if (noLibs) {
                throw report("No native libraries found. Make sure you have at least one natives module", new NullPointerException());
            }
            String libPath = LIBRARY_PATH.get();
            if (libPath == null) {
                LIBRARY_PATH.set(libDir.toString());
            } else {
                if (!libPath.contains(libDir.toString())) {
                    LIBRARY_PATH.set(libDir + File.pathSeparator + libPath);
                }
            }
        }

        A instance;
        try {
            log.trace("Creating app class instance");
            instance = appClass.getConstructor().newInstance();
        } catch (InstantiationException e) {
            throw report("Could not instantiate app class", e);
        } catch (IllegalAccessException e) {
            throw report("Could not instantiate app class: No-arg constructor exists, but is inaccessible", e);
        } catch (InvocationTargetException e) {
            throw report("Could not instantiate app class: Constructor threw exception", e.getTargetException());
        } catch (NoSuchMethodException e) {
            throw report("Could not instantiate app class: No-arg constructor not found", e);
        }
        instance.state = SparkleApp.State.NEW;
        instance.parameters = List.of(args);
        AppContext context = Objects.requireNonNull(contextFactory.get(), "context");
        instance.context = context;
        if (init.isSetGlobalContext()) {
            AppContextHolder.initContext(context);
        }

        try {
            log.trace("Calling init()");
            instance.init();
            instance.state = SparkleApp.State.INITIALIZED;
        } catch (Exception e) {
            throw report("init() threw exception", e);
        }

        if (!headless && context.has(AudioManager.class)) {
            instance.audioThread = Thread.ofPlatform()
                    .name("sparkle-audio")
                    .start(new AudioLoop(instance, init, context));
        }
        if (!headless && context.has(GraphicsManager.class)) {
            instance.graphicsThread = Thread.ofPlatform()
                    .name("sparkle-graphics")
                    .start(new GraphicsLoop(instance, init, context));
        } else {
            instance.state = SparkleApp.State.RUNNING;
        }

        instance.terminatorThread = Thread.ofPlatform()
                .name("sparkle-terminator")
                .unstarted(() -> doTerminate(instance, true));
        Runtime.getRuntime().addShutdownHook(instance.terminatorThread);

        return instance;
    }

    /**
     * Requests graceful termination of the app, if it's not already terminating/terminated.
     * @param app the app
     * @throws InterruptedException if interrupted while waiting for termination
     */
    void terminate(SparkleApp app) throws InterruptedException {
        if (app.state == SparkleApp.State.RUNNING && app.terminatorThread != null) {
            Runtime.getRuntime().removeShutdownHook(app.terminatorThread);
            if (app.terminatorThread.getState() == Thread.State.NEW) {
                // Only terminate if it never started yet
                app.terminatorThread = Thread.ofPlatform()
                        .name("sparkle-terminator")
                        .start(() -> doTerminate(app, true));
            }
            app.terminatorThread.join();
        }
    }

    private void doTerminate(SparkleApp app, boolean stopGraphics) {
        app.state = SparkleApp.State.TERMINATING;
        log.info("Stopping!");
        if (app.audioThread != null) {
            app.audioThread.interrupt();
            try {
                app.audioThread.join();
            } catch (InterruptedException e) {
                log.warn("Terminator thread interrupted", e);
            }
        }
        if (stopGraphics && app.graphicsThread != null) {
            app.graphicsThread.interrupt();
            try {
                app.graphicsThread.join();
            } catch (InterruptedException e) {
                log.warn("Terminator thread interrupted", e);
            }
        }

        try {
            log.trace("Calling stop()");
            app.stop();
        } catch (Exception e) {
            throw report("stop() threw exception", e);
        }
        try {
            log.trace("Terminating context");
            app.context.close();
        } catch (Exception e) {
            throw report("Failed to close context", e);
        }

        app.state = SparkleApp.State.TERMINATED;
        log.info("App terminated. Bye!");
    }

    /**
     * Logs the exception with the message and throws a {@link RuntimeException} that wraps the given exception.
     * <p>This method doesn't actually return anything, it always throws. Its "return value"
     * must be thrown to avoid compiler errors regarding no return statement and similar problems, like so:
     * <pre>{@code throw report(...); // compiler will think it's the final statement}</pre>
     */
    private RuntimeException report(String message, Throwable ex) {
        log.error(message, ex);
        if (ex instanceof RuntimeException rex) {
            throw rex;
        } else if (ex instanceof Error err) {
            throw err;
        } else {
            throw new RuntimeException(ex);
        }
    }


    @Slf4j
    private record AudioLoop(SparkleApp app, SparkleInit init, AppContext context) implements Runnable {
        @Override
        public synchronized void run() {
            log.info("Starting audio loop...");
            log.debug("\tApp class: {}", app.getClass().getName());
            if (init.isSetGlobalContext()) {
                AppContextHolder.initContext(context);
            }
            AudioManager manager = context.get(AudioManager.class);
            try {
                while (!Thread.interrupted()) {
                    manager.tick();
                    waitFor(1); // we don't need too much precision
                }
                log.trace("Audio thread interrupted");
            } catch (Throwable t) {
                log.error("Exception in audio loop", t);
            }
            log.info("Audio loop terminated.");
        }
    }

    @Slf4j
    private record GraphicsLoop(SparkleApp app, SparkleInit init, AppContext context) implements Runnable {
        @Override
        public synchronized void run() {
            log.info("Starting graphics loop...");
            log.debug("\tApp class: {}", app.getClass().getName());
            if (init.isSetGlobalContext()) {
                AppContextHolder.initContext(context);
            }
            GraphicsManager manager = context.get(GraphicsManager.class);

            try {
                log.trace("Calling start()");
                app.start(manager);
                app.state = SparkleApp.State.RUNNING;
            } catch (Exception e) {
                throw report("start() threw exception", e);
            }

            try {
                while (!Thread.currentThread().isInterrupted() && manager.hasActiveContexts()) {
                    manager.tick();
                }
                if (Thread.interrupted()) {
                    log.trace("Graphics thread interrupted");
                } else {
                    log.trace("No active rendering contexts");
                    terminateApp();
                }
            } catch (Throwable t) {
                log.error("Exception in graphics loop", t);
                terminateApp();
            }
            log.info("Graphics loop terminated.");
        }

        private void terminateApp() {
            if (app.state == SparkleApp.State.RUNNING && app.terminatorThread != null) {
                Runtime.getRuntime().removeShutdownHook(app.terminatorThread);
                if (app.terminatorThread.getState() == Thread.State.NEW) {
                    app.terminatorThread = Thread.ofPlatform()
                            .name("sparkle-terminator")
                            .start(() -> doTerminate(app, false));
                }
            }
        }
    }

}
