package net.fokinatorr.sparkle.util.concurrent;

/**
 * Different kinds of threads. Can be represented as a {@link Thread.Builder}.
 * @see Thread#isDaemon()
 * @see Thread#isVirtual()
 * @see Thread.Builder
 */
public enum ThreadType {
    /**
     * Platform non-daemon thread. Can have a thread group.
     */
    NON_DAEMON {
        @Override
        public Thread.Builder toBuilder(ThreadGroup threadGroup) {
            var result = Thread.ofPlatform();
            if (threadGroup != null) {
                result.group(threadGroup);
            }
            return result;
        }
    },
    /**
     * Platform daemon thread. Can have a thread group.
     */
    DAEMON {
        @Override
        public Thread.Builder toBuilder(ThreadGroup threadGroup) {
            var result = Thread.ofPlatform().daemon();
            if (threadGroup != null) {
                result.group(threadGroup);
            }
            return result;
        }
    },
    /**
     * Virtual thread. Such thread are always daemon. and can NOT have a thread group.
     */
    VIRTUAL {
        @Override
        public Thread.Builder toBuilder(ThreadGroup threadGroup) {
            return Thread.ofVirtual();
        }
    };

    /**
     * Creates a builder matching the characteristics of this thread type.
     *
     * @param threadGroup the thread group to set for the builder (ignored if {@code null} or not applicable to
     *                    this thread type)
     * @return a new {@link Thread.Builder}
     */
    public abstract Thread.Builder toBuilder(ThreadGroup threadGroup);
}
