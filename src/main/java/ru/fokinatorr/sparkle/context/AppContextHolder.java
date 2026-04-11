package ru.fokinatorr.sparkle.context;

import lombok.experimental.UtilityClass;
import ru.fokinatorr.sparkle.util.Global;

import java.util.Objects;

/**
 * A thread-local holder for the {@link AppContext application context}.
 * <p>For each thread, it can only be initialized once.
 * @see AppContext
 * @see ThreadLocal
 * @see Global
 */
@UtilityClass
public class AppContextHolder {

    private static final ThreadLocal<AppContext> CONTEXT = new ThreadLocal<>();
    // not using InheritableThreadLocal so that other potential inheritable thread locals are not inherited if not needed

    /**
     * Returns the application context of the current thread, or {@code null} if none.
     * @return the application context, if any, otherwise {@code null}
     */
    public AppContext getContext() {
        return CONTEXT.get();
    }

    /**
     * Returns this application context of the current thread, requiring it to be present.
     * That means, returns the context if it's not {@code null} and throws an exception otherwise.
     * @return the application context, if any
     * @throws IllegalStateException if there is no context for the current thread
     */
    public AppContext getContextOrThrow() {
        AppContext context = CONTEXT.get();
        if (context == null) {
            throw new IllegalStateException("AppContext is not initialized for " + Thread.currentThread());
        }
        return context;
    }

    /**
     * Sets the application context for the current thread, if not yet done.
     * @param ctx the application context to initialize with
     * @throws IllegalStateException if context was already initialized for the current thread
     * @throws NullPointerException if context is not initialized for the current thread and the given one is {@code null}
     */
    public void initContext(AppContext ctx) {
        if (CONTEXT.get() == null) {
            Objects.requireNonNull(ctx, "app context");
            CONTEXT.set(ctx);
        } else {
            throw new IllegalStateException("AppContext is already initialized for " + Thread.currentThread());
        }
    }
}
