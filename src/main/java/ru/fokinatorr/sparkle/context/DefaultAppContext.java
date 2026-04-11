package ru.fokinatorr.sparkle.context;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import ru.fokinatorr.sparkle.audio.AudioManager;
import ru.fokinatorr.sparkle.audio.impl.OpenALAudioManager;
import ru.fokinatorr.sparkle.audio.impl.io.VorbisSoundDecoder;
import ru.fokinatorr.sparkle.audio.io.SoundDecoder;
import ru.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import ru.fokinatorr.sparkle.graphics.GraphicsManager;
import ru.fokinatorr.sparkle.graphics.font.FontProvider;
import ru.fokinatorr.sparkle.graphics.impl.OpenGLGraphicsManager;
import ru.fokinatorr.sparkle.graphics.render.renderer.RendererRegistry;
import ru.fokinatorr.sparkle.util.GUID;
import ru.fokinatorr.sparkle.util.concurrent.ContextInheritingThreadFactory;
import ru.fokinatorr.sparkle.util.concurrent.ThreadType;

import java.lang.ref.Cleaner;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static java.util.Objects.requireNonNull;

/**
 * Default implementation of {@link AppContext}.
 * Uses insertion order with override-by-prepend semantics:
 * <ul>
 *     <li>{@link #register(Class, Object)} → appends</li>
 *     <li>{@link #registerOverride(Class, Object)} → prepends</li>
 *     <li>{@link #get(Class)} → returns first match</li>
 * </ul>
 */
@FieldDefaults(level = AccessLevel.PRIVATE)
@Slf4j
public class DefaultAppContext implements AppContext {

    /**
     * The ID of this context. Useful for debugging purposes.
     */
    @Getter
    @Setter(AccessLevel.PACKAGE)
    String id = GUID.generate();

    final Map<Class<?>, List<Entry<?>>> components = new ConcurrentHashMap<>();
    final Set<AutoCloseable> disposables = ConcurrentHashMap.newKeySet();

    // Context implementation

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> T get(@NonNull Class<T> type) {
        requireNonNull(type, "type");
        List<Entry<T>> entries = (List) components.get(type);
        if (entries == null || entries.isEmpty()) {
            throw new NullPointerException("No components registered for " + type.getName());
        }
        T result = entries.stream()
                .map(e -> e.get(this))
                .findFirst().orElseThrow();
        log.trace("[DefaultAppContext id={}] Resolved '{}' -> {}", id, type.getSimpleName(), result);
        return result;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> Collection<T> getAll(@NonNull Class<T> type) {
        requireNonNull(type, "type");
        List<Entry<T>> entries = (List) components.get(type);
        if (entries == null || entries.isEmpty()) {
            throw new IllegalArgumentException("No components registered for " + type.getName());
        }
        List<T> result = entries.stream()
                .map(e -> e.get(this))
                .collect(Collectors.toList());
        log.trace("[DefaultAppContext id={}] Resolved all '{}' -> {}", id, type.getSimpleName(), result);
        return result;
    }

    @Override
    public int count(@NonNull Class<?> type) {
        requireNonNull(type, "type");
        List<Entry<?>> entries = components.get(type);
        return entries != null ? entries.size() : 0;
    }

    @Override
    public boolean has(Class<?> type) {
        if (type == null) {
            return false;
        }
        List<Entry<?>> entries = components.get(type);
        return entries != null && !entries.isEmpty();
    }

    @Override
    public <T> DefaultAppContext register(Class<T> type, T instance) {
        return doRegister(type, new Entry<>(instance), false);
    }

    @Override
    public <T> DefaultAppContext registerOverride(Class<T> type, T instance) {
        return doRegister(type, new Entry<>(instance), true);
    }

    @Override
    public <T> DefaultAppContext registerLazy(Class<T> type, Function<? super AppContext, ? extends T> factory) {
        return doRegister(type, new Entry<>(() -> factory.apply(this)), false);
    }

    @Override
    public <T> DefaultAppContext registerLazy(Class<T> type, Supplier<? extends T> factory) {
        return doRegister(type, new Entry<>(factory), false);
    }

    @Override
    public void close() throws Exception {
        log.info("[DefaultAppContext id={}] Shutting down context...", id);
        List<Exception> exceptions = new ArrayList<>();
        for (AutoCloseable disposable : disposables) {
            try {
                log.trace("[DefaultAppContext id={}] Closing component {}", id, disposable);
                disposable.close();
            } catch (Exception e) {
                log.error("[DefaultAppContext id={}] Failed to close {}", id, disposable, e);
                exceptions.add(e);
            }
        }
        if (!exceptions.isEmpty()) {
            throw multipleExceptions(exceptions);
        }
        log.info("[DefaultAppContext id={}] Context terminated.", id);
    }


    // Factory methods

    /**
     * Creates a new application context with default services pre-registered.
     *
     * @return a new context
     */
    public static DefaultAppContext createWithDefaults() {
        DefaultAppContext result = new DefaultAppContext()
                .registerLazy(ScheduledExecutorService.class, DefaultAppContext::createDefaultExecutor)
                .register(EventDispatcher.class, EventDispatcher.newDefault())
                .registerLazy(Cleaner.class, () -> Cleaner.create(new ContextInheritingThreadFactory("cleaner-worker", ThreadType.VIRTUAL)))
                .registerLazy(AudioManager.class, OpenALAudioManager::new)
                .register(SoundDecoder.class, VorbisSoundDecoder.INSTANCE)
                .registerLazy(GraphicsManager.class, OpenGLGraphicsManager::new)
                .register(RendererRegistry.class, RendererRegistry.withDefaults())
                .register(FontProvider.class, FontProvider.defaultProvider());
        log.info("Created headful DefaultAppContext, id={}", result.id);
        return result;
    }

    /**
     * Creates a new headless application context (without audio or graphics services).
     *
     * @return a new context
     */
    public static DefaultAppContext createHeadless() {
        DefaultAppContext result = new DefaultAppContext()
                .registerLazy(ScheduledExecutorService.class, DefaultAppContext::createDefaultExecutor)
                .register(EventDispatcher.class, EventDispatcher.newDefault())
                .registerLazy(Cleaner.class, () -> Cleaner.create(new ContextInheritingThreadFactory("cleaner-worker", ThreadType.VIRTUAL)));
        log.info("Created headless DefaultAppContext (no graphics/audio components), id={}", result.id);
        return result;
    }


    // Private implementation

    /**
     * Creates an executor service to use in the default services.
     *
     * @return the default executor service
     */
    private static ScheduledExecutorService createDefaultExecutor() {
        ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(
                Runtime.getRuntime().availableProcessors(),
                new ContextInheritingThreadFactory("scheduler-worker", ThreadType.VIRTUAL)
        );
        executor.setRemoveOnCancelPolicy(true);
        return executor;
    }

    /**
     * Registers the given component under the given type.
     *
     * @param type    the type
     * @param entry   the component entry (initialized value or lazy supplier)
     * @param prepend if {@code true} then add to the beginning of the bean list rather than end
     * @param <T>     the type of the bean
     * @return this context
     */
    private <T> DefaultAppContext doRegister(Class<T> type, Entry<T> entry, boolean prepend) {
        requireNonNull(type, "type");
        // If the type is not an interface or abstract class and has an abstract supertype (interface or an abstract class) in the hierarchy, consider it a concrete type
        if (!type.isInterface() && (type.getModifiers() & Modifier.ABSTRACT) == 0 && hasAbstractSupertype(type)) {
            log.warn(
                    "[DefaultAppContext id={}] Registering bean under concrete type '{}'. " +
                    "Prefer registering under interfaces or abstract types where possible.",
                    id, type.getSimpleName()
            );
        }

        List<Entry<?>> entries = components.computeIfAbsent(type, _ -> new CopyOnWriteArrayList<>());
        if (prepend) {
            entries.addFirst(entry);
            log.debug("[DefaultAppContext id={}] Registered override entry {} under type {}", id, entry, type);
        } else {
            entries.addLast(entry);
            log.debug("[DefaultAppContext id={}] Registered entry {} under type {}", id, entry, type);
        }

        return this;
    }

    private static boolean hasAbstractSupertype(Class<?> type) {
        while (type.isArray()) {
            type = type.getComponentType();
        }
        if (type.getInterfaces().length == 0) {
            type = type.getSuperclass();
            while (type != null) {
                if (type.getInterfaces().length > 0 || (type.getModifiers() & Modifier.ABSTRACT) != 0) {
                    return true;
                }
                type = type.getSuperclass();
            }
            return false;
        } else {
            return true;
        }
    }

    /**
     * Combines the given exceptions into a single one by suppressing.
     *
     * @param exceptions the exceptions
     * @return a combined exception
     */
    private static Exception multipleExceptions(List<Exception> exceptions) {
        Exception first = exceptions.getFirst();
        for (int i = 1; i < exceptions.size(); i++) {
            first.addSuppressed(exceptions.get(i));
        }
        return first;
    }

    /**
     * An internal component holder that can be used to store either initialized values
     * or lazily-supplied ones.
     *
     * @param <T> the type of the value
     */
    @FieldDefaults(makeFinal = true)
    private static final class Entry<T> {

        Supplier<T> supplier;
        AtomicReference<T> val;

        /**
         * Creates an uninitialized lazy entry.
         *
         * @param supplier the initialization function
         */
        @SuppressWarnings("unchecked")
        Entry(Supplier<? extends T> supplier) {
            this.supplier = (Supplier<T>) Objects.requireNonNull(supplier, "supplier");
            this.val = new AtomicReference<>();
        }

        /**
         * Creates an initialized entry.
         *
         * @param val the value
         */
        Entry(T val) {
            this.val = new AtomicReference<>(Objects.requireNonNull(val, "instance"));
            this.supplier = () -> val;
        }

        /**
         * Returns the stored component, initializing it and updating
         * the context's disposable list as necessary.
         *
         * @param ctx the context to maybe update
         * @return the stored object
         */
        T get(DefaultAppContext ctx) {
            T result = val.get();
            if (result == null) {
                T init = supplier.get();
                if (init == null) {
                    log.error("[DefaultAppContext id={}] Factory function {} returned null", ctx.id, supplier);
                    throw new NullPointerException("Factory function returned null");
                }
                if (val.compareAndSet(null, init)) {
                    // won race
                    result = init;
                    log.debug(
                            "[DefaultAppContext id={}] Initialized lazy component {} (factory function: {})",
                            ctx.id, result, supplier
                    );
                    if (result instanceof AutoCloseable disposable && !(result instanceof AppContext)) {
                        ctx.disposables.add(disposable);
                    }
                } else {
                    // lost race
                    // double object creation occurred; the instance that won might be invalid now
                    // still, attempt to close the leaked instance
                    result = val.get();
                    if (init instanceof AutoCloseable) {
                        try {
                            ((AutoCloseable) init).close();
                        } catch (Exception e) {
                            log.error("[DefaultAppContext id={}] Failed to close leaked component: {}", ctx.id, init, e);
                        }
                    }
                }
            }
            return result;
        }

        @Override
        public String toString() {
            return val.get() == null
                    ? "Entry[<uninitialized>]"
                    : "Entry[<initialized: " + val.get() + ">]";
        }
    }
}