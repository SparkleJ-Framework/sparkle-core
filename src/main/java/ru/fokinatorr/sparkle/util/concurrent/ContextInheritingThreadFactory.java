package ru.fokinatorr.sparkle.util.concurrent;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.context.AppContextHolder;
import ru.fokinatorr.sparkle.internal.access.SharedSecrets;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicLong;

import static lombok.AccessLevel.PRIVATE;

/**
 * A {@link ThreadFactory} that inherits the {@link AppContext} of the creator thread, if any exists.
 * <p>Gives every thread a name with the given prefix plus a number, starting from {@code 0L}
 * and increasing per each created thread. Also supports various thread types.
 * @see ThreadType ThreadType
 */
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = PRIVATE)
public class ContextInheritingThreadFactory implements ThreadFactory {

    /**
     * The name prefix for each created thread.
     */
    @NonNull
    String namePrefix;
    /**
     * The thread type to use for creating threads.
     */
    @NonNull
    ThreadType threadType;
    AtomicLong counter = new AtomicLong();

    /**
     * {@inheritDoc}
     * @param r {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public Thread newThread(@NonNull Runnable r) {
        AppContext ctx = AppContextHolder.getContext();
        return threadType.toBuilder(Thread.currentThread().getThreadGroup())
                .name(namePrefix + "-" + counter.getAndIncrement())
                .unstarted(() -> {
                    if (ctx != null) {
                        AppContextHolder.initContext(ctx);
                    }
                    r.run();
                });
    }

}
