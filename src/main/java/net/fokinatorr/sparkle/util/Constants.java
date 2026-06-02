package net.fokinatorr.sparkle.util;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.context.AppContextHolder;

import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Map;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Utility class holding public constants.
 * <p>Note: Heavy/stateful objects <b>should not</b> be stored here; use the application context for that matter.
 * @see AppContext
 * @see AppContextHolder
 * @see Global
 */
@Slf4j
@UtilityClass
public class Constants {

    /**
     * The common random generator.
     */
    public static final RandomGenerator RANDOM = new Random();
    /**
     * The resources root path (useful for loading).
     */
    public static final Path ROOT;
    /**
     * The number of nanoseconds in a millisecond.
     */
    public static final long NANOS_PER_MILLISECOND = 1_000_000L;
    /**
     * The number of milliseconds in a second.
     */
    public static final long MILLIS_PER_SECOND = 1_000L;
    /**
     * The number of nanoseconds in a second.
     */
    public static final long NANOS_PER_SECOND = NANOS_PER_MILLISECOND * MILLIS_PER_SECOND;

    static {
        try {
            //noinspection DataFlowIssue
            URI url = Constants.class.getResource("").toURI();
            if (url.getScheme().equals("file")) {
                //noinspection DataFlowIssue
                ROOT = Path.of(Constants.class.getResource("/").toURI()).toRealPath();
            } else {
                //noinspection resource
                FileSystem jarFs = FileSystems.newFileSystem(url, Map.of("accessMode", "readOnly"));
                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    try {
                        jarFs.close();
                    } catch (Exception e) {
                        log.error("Failed to close JAR filesystem", e);
                    }
                }));
                ROOT = jarFs.getPath("/");
            }
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
