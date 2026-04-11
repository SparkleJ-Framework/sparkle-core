package ru.fokinatorr.sparkle.util;

import lombok.experimental.UtilityClass;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.context.AppContextHolder;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Map;
import java.util.Random;

/**
 * Utility class holding public constants.
 * <p>Note: Heavy/stateful objects <b>should not</b> be stored here; use the application context for that matter.
 * @see AppContext
 * @see AppContextHolder
 * @see Global
 */
@UtilityClass
public class Constants {

    /**
     * The common random generator.
     */
    public static final Random RANDOM = new Random();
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
            ROOT = Path.of(Constants.class.getResource("/").toURI());
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
