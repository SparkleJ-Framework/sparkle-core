package net.fokinatorr.sparkle.event.dispatcher;

import net.fokinatorr.sparkle.event.Event;
import net.fokinatorr.sparkle.event.annotation.EventListener;
import net.fokinatorr.sparkle.event.dispatcher.impl.DefaultEventDispatcher;
import net.fokinatorr.sparkle.event.input.MouseEvent;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.lang.reflect.InaccessibleObjectException;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * An event dispatcher that can be used to fire/listen to events.
 * <p>Implementations are not required to throw a {@link NullPointerException} if a {@code null} reference was passed to any
 * method; they are allowed to silently ignore it and/or just log that a {@code null} reference was passed.
 * <p>Some implementations might need to perform cleanup when they're no longer needed, so this interface extends {@link NonThrowingAutoCloseable}.
 * <p><i>Warning: event listeners <b>should not</b> fire the same event they received, or events that cause
 * the same event to be re-fired. This can (and will in most cases) lead to infinite loops and unpredictable
 * behaviour. Implementations may try to prevent re-firing the same event, but are NOT required to.</i>
 */
public interface EventDispatcher extends NonThrowingAutoCloseable {
    /**
     * The maximal listener priority.
     */
    byte MAX_PRIORITY = Byte.MIN_VALUE;
    /**
     * The minimal listener priority.
     */
    byte MIN_PRIORITY = Byte.MAX_VALUE;
    /**
     * The default listener priority.
     */
    byte DEFAULT_PRIORITY = 0;

    /**
     * Adds a listener for event of the given type or any of its subclasses.
     * <p>
     * If the given event listener was already present, then its priority is set to {@link #DEFAULT_PRIORITY default value}.
     *
     * @param eventClass the type of the event
     * @param listener   the listener to add
     * @return an object that can be used to remove the listener
     * @throws NullPointerException if any argument is {@code null} (optional)
     */
    <E extends Event> ListenerRemover addListener(Class<E> eventClass, Consumer<? super E> listener);

    /**
     * Adds a listener for event of the given type or any of its subclasses.
     * <p>
     * If the given event listener was already present, then its priority is set to the given one.
     *
     * @param eventClass the type of the event
     * @param priority   the priority of the listener
     * @param listener   the listener to add
     * @return an object that can be used to remove the listener
     * @throws NullPointerException if any argument is {@code null} (optional)
     * @see #MAX_PRIORITY
     * @see #MIN_PRIORITY
     */
    <E extends Event> ListenerRemover addListener(Class<E> eventClass, byte priority, Consumer<? super E> listener);

    /**
     * Registers all <b>instance</b> methods annotated with {@link EventListener @EventListener} of the given object's class as event listeners.
     * Or, if the given object is a {@link Class}, all its <b>static</b> methods annotated with {@link EventListener @EventListener}
     * are registered as listeners.
     *
     * @param o the object
     * @return an object that can be used to remove the listeners
     * @throws IllegalArgumentException    if a method annotated with {@link EventListener @EventListener} has invalid arguments
     * @throws InaccessibleObjectException if a method could not be reflectively accessed for any reason
     * @throws NullPointerException        if the object is {@code null} (optional)
     * @see EventListener
     */
    ListenerRemover register(Object o);

    /**
     * Determines whether there are registered event listeners that listen for the given event class or superclass.
     * This method can be used to determine whether firing an event has any effect. Useful to avoid firing an event
     * that is fired a lot of times (like {@link MouseEvent.MouseCursorMovedEvent MouseCursorMovedEvent}),
     * thus optimizing the CPU usage.
     * @param eventClass the event class to check for
     * @throws NullPointerException if the given class object is {@code null} (optional)
     * @return {@code true} if there are any registered listeners that listen for the given event class (or superclass),
     * {@code false} otherwise
     */
    boolean hasListenersFor(Class<? extends Event> eventClass);

    /**
     * Fires the given event, i.e. activates all listeners that listen to events of the given event's type or supertypes,
     * returning immediately.
     * <p>Be aware that listeners may change the mutable state of the given event.
     *
     * @param event the event to fire
     * @return a {@link CompletableFuture} that completes when all event handlers are done
     * @throws NullPointerException if the given event is {@code null} (optional)
     */
    CompletableFuture<Void> fireEvent(Event event);

    /**
     * Fires the given event, i.e. activates all listeners that listen to events of the given event's type or supertypes,
     * and waits until all event listeners are executed.
     * <p>Be aware that listeners may change the mutable state of the given event.
     *
     * @param event the event to fire
     * @throws NullPointerException if the given event is {@code null} (optional)
     */
    default void fireEventAndWait(Event event) {
        fireEvent(event).join();
    }

    /**
     * Returns a new default implementation of {@code EventDispatcher}.
     *
     * @return a new {@code EventDispatcher}
     */
    static EventDispatcher newDefault() {
        return new DefaultEventDispatcher();
    }

    /**
     * {@inheritDoc}
     * @implNote By default, this method does nothing. An event dispatcher doesn't usually have closeable resources.
     */
    @Override
    default void close() {
    }
}
