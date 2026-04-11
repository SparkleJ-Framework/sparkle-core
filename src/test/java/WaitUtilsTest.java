import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static ru.fokinatorr.sparkle.util.WaitUtils.*; // star import because static imports are processed before Lombok kicks in

@Slf4j
@Disabled("Temporary")
public class WaitUtilsTest {

    private static final long EPSILON_NANOS =
            System.getProperty("os.name").toLowerCase().contains("win")
                    ? 10_000_000L // 10ms for Windows
                    : 5_000_000L; // 5ms for *nix since they're stricter
    private static final long EPSILON_NANOS_IMMEDIATE = 100_000L; // 100μs
    private static final double MIN_SUCCESS_RATE = 0.7;
    private static final long[] FIXED_TRIALS =      {10, 20, 50, 100, 250, 500, 1000};
    private static final long[] FIXED_FLAG_TRIALS = {20, 10, 100, 50, 120, 1000, 2000}; // for timed conditional sleep

    private boolean trialNoCond(long millis) {
        log.info("======= SLEEP TRIAL =======");
        log.info("Testing delay: {} ms", millis);
        long startTime = System.nanoTime();
        waitFor(millis);
        long endTime = System.nanoTime();
        long diff = Math.abs(endTime - startTime - millis * 1_000_000L);
        log.info("Expected: {}, actual: {}, diff: {}", millis * 1_000_000L, endTime - startTime, diff);
        log.info("======= END SLEEP TRIAL =======");
        return diff <= EPSILON_NANOS;
    }

    private boolean trialCond(long millis) {
        log.info("======= CONDITIONAL SLEEP TRIAL =======");
        log.info("Switching the flag after: {} ms", millis);
        AtomicBoolean flag = new AtomicBoolean(false);
        Thread switcher = Thread.ofVirtual()
                .name("switcher-thread")
                .unstarted(() -> {
                    waitFor(millis); // simulate work
                    flag.set(true);
                });
        long startTime = System.nanoTime();
        switcher.start();
        waitUntil(flag::get);
        long endTime = System.nanoTime();
        long diff = Math.abs(endTime - startTime - millis * 1_000_000L);
        log.info("Expected: {}, actual: {}, diff: {}", millis * 1_000_000L, endTime - startTime, diff);
        log.info("======= END CONDITIONAL SLEEP TRIAL =======");
        return diff <= EPSILON_NANOS;
    }

    private boolean trialCondTimed(long flagTimeout, long waitTimeout) {
        log.info("======= CONDITIONAL TIMED SLEEP TRIAL =======");
        log.info("Switching the flag after: {} ms; waiting for: {} ms", flagTimeout, waitTimeout);
        long minTimeout = Math.min(flagTimeout, waitTimeout);
        AtomicBoolean flag = new AtomicBoolean(false);
        Thread switcher = Thread.ofVirtual()
                .name("switcher-thread")
                .unstarted(() -> {
                    waitFor(flagTimeout); // simulate work
                    flag.set(true);
                });
        long startTime = System.nanoTime();
        switcher.start();
        assertEquals(flagTimeout > waitTimeout, waitForOrUntil(flag::get, waitTimeout), "waitForOrUntil() returned incorrect result");
        long endTime = System.nanoTime();
        long diff = Math.abs(endTime - startTime - minTimeout * 1_000_000L);
        log.info("Expected: {}, actual: {}, diff: {}", minTimeout * 1_000_000L, endTime - startTime, diff);
        log.info("======= END CONDITIONAL TIMED SLEEP TRIAL =======");
        return diff <= EPSILON_NANOS;
    }

    @Test
    void fixedTrialsNoCondition() {
        log.info("============= Unconditional timed sleep, fixed delays =============");
        int successCount = 0;
        for (long t : FIXED_TRIALS) {
            if (trialNoCond(t)) successCount++;
        }
        double successRate = (double) successCount / FIXED_TRIALS.length;
        log.info("Fixed trials success rate: {}% ({}/{})", (int) (successRate * 100), successCount, FIXED_TRIALS.length);
        assertTrue(successRate >= MIN_SUCCESS_RATE, "Expected minimal success rate: " + MIN_SUCCESS_RATE + ", actual: " + successRate);
    }

    @Test
    void randomTrialsNoCondition() {
        log.info("============= Unconditional timed sleep, randomized delays =============");
        int trialCount = 10;
        int successCount = 0;
        for (int i = 0; i < trialCount; i++) {
            long t = (long) (Math.random() * 1000);
            if (trialNoCond(t)) successCount++;
        }
        double successRate = (double) successCount / trialCount;
        log.info("Random trials success rate: {}% ({}/{})", (int) (successRate * 100), successCount, trialCount);
        assertTrue(successRate >= MIN_SUCCESS_RATE, "Expected minimal success rate: " + MIN_SUCCESS_RATE + ", actual: " + successRate);
    }

    @Test
    void fixedTrialsCondition() {
        log.info("============= Conditional indefinite sleep, fixed delays =============");
        int successCount = 0;
        for (long t : FIXED_TRIALS) {
            if (trialCond(t)) successCount++;
        }
        double successRate = (double) successCount / FIXED_TRIALS.length;
        log.info("Fixed conditional trials success rate: {}% ({}/{})", (int) (successRate * 100), successCount, FIXED_TRIALS.length);
        assertTrue(successRate >= MIN_SUCCESS_RATE, "Expected minimal success rate: " + MIN_SUCCESS_RATE + ", actual: " + successRate);
    }

    @Test
    void randomTrialsCondition() {
        log.info("============= Conditional indefinite sleep, randomized delays =============");
        int trialCount = 10;
        int successCount = 0;
        for (int i = 0; i < trialCount; i++) {
            long t = (long) (Math.random() * 1000);
            if (trialCond(t)) successCount++;
        }
        double successRate = (double) successCount / trialCount;
        log.info("Random conditional trials success rate: {}% ({}/{})", (int) (successRate * 100), successCount, trialCount);
        assertTrue(successRate >= MIN_SUCCESS_RATE, "Expected minimal success rate: " + MIN_SUCCESS_RATE + ", actual: " + successRate);
    }

    @Test
    void conditionAlwaysTrue() {
        log.info("============= Conditional indefinite sleep, condition is always true =============");
        waitUntil(() -> true); // warmup

        long startTime = System.nanoTime();
        waitUntil(() -> true);
        long endTime = System.nanoTime();
        log.info("Wait time: {}ns", endTime - startTime);
        assertTrue(endTime - startTime <= EPSILON_NANOS_IMMEDIATE, "waitUntil(() -> true) didn't return immediately");
    }

    @Test
    void fixedTrialsConditionTimed() {
        log.info("============= Conditional timed sleep, fixed delays =============");
        int successCount = 0;
        for (int i = 0; i < FIXED_TRIALS.length; i++) {
            long tWait = FIXED_TRIALS[i];
            long tFlag = FIXED_FLAG_TRIALS[i];
            if (trialCondTimed(tFlag, tWait)) successCount++;
        }
        double successRate = (double) successCount / FIXED_TRIALS.length;
        log.info("Fixed conditional timed trials success rate: {}% ({}/{})", (int) (successRate * 100), successCount, FIXED_TRIALS.length);
        assertTrue(successRate >= MIN_SUCCESS_RATE, "Expected minimal success rate: " + MIN_SUCCESS_RATE + ", actual: " + successRate);
    }

    @Test
    void randomTrialsConditionTimed() {
        log.info("============= Conditional timed sleep, randomized delays =============");
        int trialCount = 10;
        int successCount = 0;
        for (int i = 0; i < trialCount; i++) {
            long tWait = (long) (Math.random() * 2000);
            long tFlag = (long) (Math.random() * 1000);
            if (trialCondTimed(tWait, tFlag)) successCount++;
        }
        double successRate = (double) successCount / trialCount;
        log.info("Random conditional timed trials success rate: {}% ({}/{})", (int) (successRate * 100), successCount, trialCount);
        assertTrue(successRate >= MIN_SUCCESS_RATE, "Expected minimal success rate: " + MIN_SUCCESS_RATE + ", actual: " + successRate);
    }

    @Test
    void conditionTimedAlwaysTrue() {
        log.info("============= Conditional timed sleep, condition is always true =============");
        waitForOrUntil(() -> true, 0); // warmup

        long startTime = System.nanoTime();
        boolean result = waitForOrUntil(() -> true, 10000);
        long endTime = System.nanoTime();
        log.info("Wait time: {}ns", endTime - startTime);
        assertFalse(result, "Condition was satisfied immediately but waitForOrUntil returned true (should be false)");
        assertTrue(endTime - startTime <= EPSILON_NANOS_IMMEDIATE, "waitUntil(() -> true) didn't return immediately");
    }
}
