package net.fokinatorr.sparkle.util;

import lombok.experimental.UtilityClass;

import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import static net.fokinatorr.sparkle.util.Constants.NANOS_PER_MILLISECOND;

/**
 * This class has methods for accurate waiting.
 * <p><i>Note for Scratchers: This class matches the functionality of Scratch's
 * [wait () seconds] and [wait until &lt;&gt;] blocks, and also the functionality of
 * PenguinMod's [wait () seconds or until &lt;&gt;] block.</i>
 */
@UtilityClass
public class WaitUtils {

    /**
     * Waits for the given count of milliseconds and returns.
     * @param millis the milliseconds count; if non-positive, returns immediately
     */
    public void waitFor(long millis) {
        if (millis > 0) {
            LockSupport.parkNanos(millis * NANOS_PER_MILLISECOND);
        }
    }

    /**
     * Waits until the given condition supplier evaluates to {@code true}. Note that
     * using this method instead of {@link #waitForOrUntil(BooleanSupplier, long)} can lead to
     * an indefinite stall if the given supplier never evaluates to {@code true}.
     * @param condition the condition supplier, must not be {@code null}
     */
    public void waitUntil(BooleanSupplier condition) {
        if (condition.getAsBoolean()) return;
        while (!condition.getAsBoolean()) {
            LockSupport.parkNanos(NANOS_PER_MILLISECOND); // 1ms
        }
    }

    /**
     * Waits until the given condition supplier evaluates to {@code true} or until the given timeout is reached,
     * then returns.
     * @param condition the condition supplier; must not be {@code null}
     * @param timeoutMillis how much to wait for the condition supplier evaluating to {@code true}; if non-positive,
     *                     this method returns {@code !condition.getAsBoolean()} immediately
     * @return whether the timeout was reached before the condition evaluated to {@code true}
     */
    public boolean waitForOrUntil(BooleanSupplier condition, long timeoutMillis) {
        if (condition.getAsBoolean()) {
            return false;
        } else if (timeoutMillis <= 0) {
            return true;
        }

        long timeoutNanos = timeoutMillis * NANOS_PER_MILLISECOND;
        long startTime = System.nanoTime();
        while (!condition.getAsBoolean()) {
            long remainingNanos = -(System.nanoTime() - startTime - timeoutNanos);
            if (remainingNanos <= 0) {
                return true;
            }
            LockSupport.parkNanos(Math.min(remainingNanos, NANOS_PER_MILLISECOND));
        }
        return false;
    }
}
