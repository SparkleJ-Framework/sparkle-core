package net.fokinatorr.sparkle.util;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import static java.lang.management.ManagementFactory.getRuntimeMXBean;

/**
 * Debugging utilities.
 * <p>This class provides methods that integrate with IDE debuggers,
 * such as triggering a breakpoint programmatically via user action
 * (e.g., clicking a "Pause" button in the UI).
 * <p>This is useful for headless or embedded environments where traditional
 * breakpoints are hard to trigger deterministically.
 * <p>Note: This is not a JVM standard feature and relies on your IDE.
 * Breakpoints exist in most modern IDEs (IntelliJ IDEA, Eclipse, VS Code, etc.).
 * See {@link #debugSuspend()} for usage details.
 */
@Slf4j
@UtilityClass
public class DebugUtils {

    /**
     * Suspends the program execution.
     * <p>To use:
     * <ol>
     *     <li>
     *         See the source file and place a breakpoint at the correct line (marked by a comment)
     *     </li>
     *     <li>
     *         Ensure a debugger is attached
     *     </li>
     *     <li>
     *         Call this method (e.g. using the stage's pause button)
     *     </li>
     * </ol>
     */
    public void debugSuspend() {
        log.info("[DebugUtils] Suspending execution...");
        log.info("[DebugUtils] Resuming execution..."); // PLACE A BREAKPOINT HERE!
    }

    /**
     * Checks whether a debugger is currently attached.
     * <p>
     * Useful to avoid unnecessary logging or actions when not in debug mode.
     *
     * @return {@code true} if debugger is likely attached
     */
    public boolean isDebuggerAttached() {
        return getRuntimeMXBean().getInputArguments().toString().contains("jdwp");
    }
}
