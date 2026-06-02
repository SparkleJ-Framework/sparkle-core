package net.fokinatorr.sparkle;

import lombok.*;
import org.slf4j.event.Level;
import net.fokinatorr.sparkle.context.AppContextHolder;
import net.fokinatorr.sparkle.util.Global;

import java.nio.file.Path;

/**
 * Initialization configuration for Sparkle.
 */
@Builder(toBuilder = true)
@With
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SparkleInit {
    /**
     * Default configuration instance. This is optimal for development and testing environments.
     */
    public static final SparkleInit DEFAULT = SparkleInit.builder().build();

    /**
     * Minimal log level ({@code null} to disable logging). Default is {@link Level#DEBUG}; recommended to increase
     * for production.
     */
    @Builder.Default
    Level logLevel = Level.DEBUG;

    /**
     * Whether debug mode should be enabled for native libraries. Disabled by default, since this heavily impacts performance.
     */
    @Builder.Default
    boolean nativeDebug = false;

    /**
     * Whether to initialize global context in {@link AppContextHolder}. Enabled by default.
     * <p>When enabled, the {@link Global} class will properly function.
     */
    @Builder.Default
    boolean setGlobalContext = true;

    /**
     * Path to extract native libraries into (must be a directory). Default is {@code null} (extracts into a temporary directory).
     * Recommended to change for production.
     */
    @Builder.Default
    Path nativeExtractPath = null;
}
