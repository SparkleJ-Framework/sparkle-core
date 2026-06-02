package net.fokinatorr.sparkle.event.dispatcher.impl;

import it.unimi.dsi.fastutil.bytes.Byte2ObjectRBTreeMap;
import it.unimi.dsi.fastutil.bytes.Byte2ObjectSortedMap;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.event.Event;
import net.fokinatorr.sparkle.event.annotation.EventListener;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.event.dispatcher.ListenerRemover;
import net.fokinatorr.sparkle.util.concurrent.ContextInheritingThreadFactory;
import net.fokinatorr.sparkle.util.concurrent.ThreadType;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Default implementation of {@link EventDispatcher}.
 */
// Not public API
@Slf4j
public class DefaultEventDispatcher implements EventDispatcher {

    private record PrioritizedEventListener<E extends Event>(
            byte priority,
            @NonNull Consumer<? super E> listener
    ) implements Consumer<E>, Comparable<PrioritizedEventListener<?>> {
        @Override
        public void accept(E e) {
            listener.accept(e);
        }

        @Override
        public int compareTo(@NonNull PrioritizedEventListener<?> that) {
            return Byte.compare(that.priority, this.priority);
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof PrioritizedEventListener<?>(_, Consumer<?> listener1))) return false;
            return listener == listener1;
        }

        @Override
        public int hashCode() {
            return listener.hashCode();
        }
    }

    private final EventListeners eventListeners = new EventListeners();
    // Use dedicated ExecutorService instead of common to prevent thread starvation
    private final ExecutorService dispatchEventExecutor = Executors.newCachedThreadPool(new ContextInheritingThreadFactory(
            "event-dispatcher-" + hashCode() + "-worker",
            ThreadType.VIRTUAL // virtual threads to avoid system overloading
    ));
    private final Lock listenersLock = new ReentrantLock();

    private static class EventListeners {

        private final Map<Class<? extends Event>, NavigableSet<PrioritizedEventListener<?>>>
                map = new HashMap<>();

        <E extends Event> NavigableSet<PrioritizedEventListener<? super E>> getOrCreate(Class<? extends E> eventClass) {
            //noinspection unchecked, RedundantCast
            return (NavigableSet<PrioritizedEventListener<? super E>>) (Object)
                    map.computeIfAbsent(eventClass, _ -> new ConcurrentSkipListSet<>());
        }

        <E extends Event> NavigableSet<PrioritizedEventListener<? super E>> getOrEmpty(Class<? extends E> eventClass) {
            return map.containsKey(eventClass) ? getOrCreate(eventClass) : Collections.emptyNavigableSet();
        }
    }

    @Override
    public <E extends Event> ListenerRemover addListener(Class<E> eventClass, Consumer<? super E> listener) {
        Objects.requireNonNull(eventClass, "event class");
        Objects.requireNonNull(listener, "listener");
        listenersLock.lock();
        try {
            return implAddListener(eventClass, listener, DEFAULT_PRIORITY);
        } finally {
            listenersLock.unlock();
        }
    }

    @Override
    public <E extends Event> ListenerRemover addListener(Class<E> eventClass, byte priority, Consumer<? super E> listener) {
        Objects.requireNonNull(eventClass, "event class");
        Objects.requireNonNull(listener, "listener");
        listenersLock.lock();
        try {
            return implAddListener(eventClass, listener, priority);
        } finally {
            listenersLock.unlock();
        }
    }

    @Override
    public ListenerRemover register(Object o) {
        Objects.requireNonNull(o, "the object");
        Class<?> clazz;
        Object target;
        Predicate<Method> methodPredicate;
        ListenerRemover listenerRemover = null;
        if (o instanceof Class<?> cls) { // Register only static methods
            clazz = cls;
            target = null; // Static methods do not have an instance target
            methodPredicate = method -> Modifier.isStatic(method.getModifiers());
        } else { // Register instance methods
            clazz = o.getClass();
            target = o;
            methodPredicate = method -> !Modifier.isStatic(method.getModifiers());
        }
        listenersLock.lock();
        try {
            for (Method method : clazz.getDeclaredMethods()) {
                if (methodPredicate.test(method)) {
                    EventListener eventListener = method.getAnnotation(EventListener.class);
                    if (eventListener != null) {
                        Class<? extends Event> eventClass = getListenedEvent(method);
                        // if we're here the signature is valid
                        method.setAccessible(true);
                        ListenerRemover addend = implAddListener(
                                eventClass,
                                asEventListener(method, target),
                                eventListener.priority()
                        );
                        if (listenerRemover == null) {
                            listenerRemover = addend;
                        } else {
                            listenerRemover = listenerRemover.andThen(addend);
                        }
                    }
                }
            }
            if (listenerRemover == null) {
                listenerRemover = () -> {
                };
                log.warn("No @EventListener methods were found in {}", clazz);
            }
            return listenerRemover;
        } finally {
            listenersLock.unlock();
        }
    }

    @Override
    public boolean hasListenersFor(Class<? extends Event> eventClass) {
        Objects.requireNonNull(eventClass, "event class");
        return eventListeners.map.keySet().stream().anyMatch(cls -> cls.isAssignableFrom(eventClass));
    }

    @Override
    public CompletableFuture<Void> fireEvent(Event event) {
        Objects.requireNonNull(event, "event");

        listenersLock.lock();
        try {
            // Recollect listeners by priority, in order from highest to lowest
            Byte2ObjectSortedMap<List<Consumer<Event>>> listenersByPriority = new Byte2ObjectRBTreeMap<>();
            Set<Class<? extends Event>> handledTypes = new HashSet<>();

            for (var entry : eventListeners.map.entrySet()) {
                Class<? extends Event> eventClass = entry.getKey();
                NavigableSet<PrioritizedEventListener<?>> listeners = entry.getValue();

                if (handledTypes.add(eventClass) && !listeners.isEmpty() && eventClass.isAssignableFrom(event.getClass())) {
                    for (PrioritizedEventListener<?> listener : listeners) {
                        @SuppressWarnings("unchecked")
                        Consumer<Event> typedListener = (Consumer<Event>) listener.listener();
                        listenersByPriority
                                .computeIfAbsent(listener.priority(), _ -> new ArrayList<>())
                                .add(typedListener);
                    }
                }
            }

            CompletableFuture<Void> chain = CompletableFuture.completedFuture(null);
            if (!listenersByPriority.isEmpty()) {
                for (var groupListeners : listenersByPriority.values()) {
                    // Different priority listeners get executed sequentially, from highest to lowest
                    chain = chain.thenCompose(_ -> {
                        List<CompletableFuture<Void>> futures = groupListeners.stream()
                                .map(listener -> CompletableFuture.runAsync(
                                        () -> listener.accept(event),
                                        dispatchEventExecutor
                                ))
                                .toList();

                        // Same priority listeners get executed concurrently
                        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
                    });
                }
            } // else silently ignore the event and return an empty future
            return chain;
        } finally {
            listenersLock.unlock();
        }
    }

    @Override
    public void close() {
        // We need cleanup
        dispatchEventExecutor.close();
    }

    // Assumes null checks were done
    private <E extends Event> ListenerRemover implAddListener(Class<E> eventClass, Consumer<? super E> cons, byte priority) {
        NavigableSet<PrioritizedEventListener<? super E>> set = eventListeners.getOrCreate(eventClass);
        PrioritizedEventListener<? super E> listener = new PrioritizedEventListener<>(priority, cons);
        // If there was such a listener, call remove and then add to replace the priority
        set.remove(listener);
        set.add(listener);
        log.debug("Registered a listener for event {}: {}", eventClass.getName(), listener);
        return () -> {
            set.remove(listener);
            log.debug("Unregistered a listener for event {}: {}", eventClass.getName(), listener);
        };
    }

    /**
     * @throws IllegalArgumentException if the signature of the method is invalid
     */
    private static Class<? extends Event> getListenedEvent(Method method) {
        Parameter[] parameters = method.getParameters();
        if (parameters.length != 1) {
            throw new IllegalArgumentException(
                    "Illegal @EventListener method parameter count; expected 1, found " + parameters.length
                    + " (in method " + method + ")"
            );
        }
        Class<?> cls = parameters[0].getType();
        if (!Event.class.isAssignableFrom(cls)) {
            throw new IllegalArgumentException(
                    "Illegal @EventListener method parameter type: expected " + Event.class.getName()
                    + " or subinterface/implementation, found " + cls.getName() + " (in method " + method + ")"
            );
        }
        return cls.asSubclass(Event.class);
    }

    private static <E extends Event> Consumer<E> asEventListener(Method method, Object target) {
        return e -> {
            try {
                method.invoke(target, e);
            } catch (InvocationTargetException ex) {
                log.error("Listener threw exception", ex.getCause());
            } catch (IllegalAccessException ex) {
                throw new AssertionError(
                        "Unexpected IllegalAccessException thrown, method should have been setAccessible(true)",
                        ex
                );
            }
        };
    }
}
