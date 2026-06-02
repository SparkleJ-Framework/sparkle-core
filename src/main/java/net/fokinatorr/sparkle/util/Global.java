package net.fokinatorr.sparkle.util;

import lombok.experimental.UtilityClass;
import net.fokinatorr.sparkle.audio.AudioManager;
import net.fokinatorr.sparkle.audio.io.SoundDecoder;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.context.AppContextHolder;
import net.fokinatorr.sparkle.context.DefaultAppContext;
import net.fokinatorr.sparkle.event.Event;
import net.fokinatorr.sparkle.event.annotation.EventListener;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.event.dispatcher.ListenerRemover;
import net.fokinatorr.sparkle.graphics.GraphicsManager;
import net.fokinatorr.sparkle.graphics.font.FontProvider;
import net.fokinatorr.sparkle.graphics.render.renderer.RendererRegistry;

import java.lang.ref.Cleaner;
import java.lang.reflect.InaccessibleObjectException;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

/**
 * Global access to services via the current application context.
 * <p>
 * This is a convenience utility for deep-framework code or user scripts
 * that don't want to pass {@link AppContext} explicitly.
 * <p>
 * The application context created using {@link DefaultAppContext#createWithDefaults()} contains the following default components:
 * <ul>
 *     <li>
 *         {@link ScheduledExecutorService} <b>(lazy)</b>: creates threads that inherit the {@code AppContext}
 *         of the creator thread so you can use it instead of creating threads manually;
 *     </li>
 *     <li>
 *         {@link EventDispatcher}: the global event dispatcher;
 *     </li>
 *     <li>
 *         {@link Cleaner} <b>(lazy)</b>: can be used to clean up resources once an object is no longer used;
 *     </li>
 *     <li>
 *         {@link AudioManager} <b>(lazy, not in {@linkplain DefaultAppContext#createHeadless() headless})</b>: loads &amp; plays sounds;
 *     </li>
 *     <li>
 *         {@link SoundDecoder} <b>(not in headless)</b>: decodes sound files (mostly used by the audio manager);
 *     </li>
 *     <li>
 *         {@link GraphicsManager} <b>(lazy, not in headless)</b>: manages rendering contexts;
 *     </li>
 *     <li>
 *         {@link RendererRegistry} <b>(not in headless)</b>: provides renderers for objects (mostly used by the graphics manager);
 *     </li>
 *     <li>
 *         {@link FontProvider} <b>(not in headless)</b>: provides TTF fonts (mostly used by the graphics manager).
 *     </li>
 * </ul>
 * <p>
 * Example:
 * <pre><code>
 *    AudioManager audioManager = Global.get(AudioManager.class);
 *    audioManager.loadSound(Path.of("ambient.ogg"));
 *    // ...
 * </code></pre>
 * Another example:
 * <pre><code>
 *     Global.when(StartEvent.class, e -> {
 *         System.out.println("Green flag clicked!");
 *         Stage stage = e.getStage();
 *         // prepare for execution (only preparation code must be here!)
 *     });
 * </code></pre>
 *
 * @see AppContext
 * @see AppContextHolder
 */
@UtilityClass
public class Global {

    // <editor-fold desc="Retrieving components" defaultstate="collapsed">

    /**
     * Gets a component instance from the global context by the given type.
     * <p>This is a shortcut for {@code AppContextHolder.getContextOrThrow().get(type)}.
     *
     * @param type the type that was used to register the component (usually an interface type)
     * @param <T>  the type of the component
     * @return the component instance
     * @throws IllegalStateException    if there is no context for the current thread
     * @throws IllegalArgumentException if no components were registered under the given type
     * @throws NullPointerException     if type is {@code null}, or if there's a lazy component registered under that type
     *                                  in the global context and its factory function returns {@code null}
     */
    public <T> T get(Class<T> type) {
        return AppContextHolder.getContextOrThrow().get(type);
    }

    /**
     * Gets all component instances from the global context by the given type.
     * <p>This is a shortcut for {@code AppContextHolder.getContextOrThrow().getAll(type)}.
     *
     * @param type the type (usually an interface type)
     * @param <T>  the common supertype of the components
     * @return all components registered under that type
     * @throws IllegalStateException    if there is no context for the current thread
     * @throws IllegalArgumentException if no components were registered under the given type
     * @throws NullPointerException     if type is {@code null}, or if there's a lazy component registered under that type
     *                                  in the global context and its factory function returns {@code null}
     */
    public <T> Collection<T> getAll(Class<T> type) {
        return AppContextHolder.getContextOrThrow().getAll(type);
    }

    // </editor-fold>
    // <editor-fold desc="Other convenience methods">

    /**
     * Adds a listener to the global event dispatcher (the event dispatcher registered in the global context).
     * <p>This is a shortcut for:
     * <br>{@code AppContextHolder.getContextOrThrow().get(EventDispatcher.class).addListener(...)}.
     *
     * @param eventClass the type of the event
     * @param listener   the listener to add
     * @return an object that can be used to remove the listener
     * @throws IllegalStateException if there is no context for the current thread
     * @see EventDispatcher#addListener(Class, Consumer)
     * @param <E> the type of event
     */
    public <E extends Event> ListenerRemover when(Class<E> eventClass, Consumer<? super E> listener) {
        return AppContextHolder.getContextOrThrow().get(EventDispatcher.class).addListener(eventClass, listener);
    }

    /**
     * The behaviour of this method depends on the type of the given object:
     * <ol>
     *     <li>
     *         if the given object is a {@link Class} object: registers all <b>static</b> methods annotated with {@link EventListener @EventListener}
     *         in the class represented by the object as event listeners in the global event dispatcher
     *         (the event dispatcher registered in the global context);
     *     </li>
     *     <li>
     *         if the given object is not a {@link Class} object: registers all <b>instance</b> methods annotated with {@link EventListener @EventListener}
     *         in the class of the object as event listeners in the global event dispatcher.
     *     </li>
     * </ol>
     * <p>This is a shortcut for:
     * <br>{@code AppContextHolder.getContextOrThrow().get(EventDispatcher.class).register(...)}.
     * @param o the object
     * @return an object that can be used to remove the listeners
     * @throws IllegalStateException if there is no context for the current thread
     * @throws IllegalArgumentException    if a method annotated with {@link EventListener @EventListener} has invalid arguments
     * @throws InaccessibleObjectException if a method could not be reflectively accessed for any reason
     * @throws NullPointerException        if the object is {@code null} (implementation-dependent)
     * @see EventDispatcher#register(Object)
     * @see EventListener
     */
    public ListenerRemover registerEventListener(Object o) {
        return AppContextHolder.getContextOrThrow().get(EventDispatcher.class).register(o);
    }

    /**
     * Fires the given event on the global event dispatcher (the event dispatcher registered in the global context),
     * returning immediately.
     * <p>This is a shortcut for:
     * <br>{@code AppContextHolder.getContextOrThrow().get(EventDispatcher.class).fireEvent(...);}
     *
     * @param event the event to fire
     * @return a {@link CompletableFuture} that completes when all event handlers are done
     * @throws IllegalStateException if there is no context for the current thread
     * @throws NullPointerException if the given event is {@code null} (implementation-dependent)
     * @see EventDispatcher#fireEvent(Event)
     */
    public CompletableFuture<Void> fire(Event event) {
        return AppContextHolder.getContextOrThrow().get(EventDispatcher.class).fireEvent(event);
    }

    /**
     * Fires the given event on the global event dispatcher (the event dispatcher registered in the global context),
     * and waits until all event listeners finish executing.
     * <p>This is a shortcut for:
     * <br>{@code AppContextHolder.getContextOrThrow().get(EventDispatcher.class).fireEventAndWait(...);}
     *
     * @param event the event to fire
     * @throws IllegalStateException if there is no context for the current thread
     * @throws NullPointerException if the given event is {@code null} (implementation-dependent)
     * @see EventDispatcher#fireEventAndWait(Event)
     */
    public void fireAndWait(Event event) {
        AppContextHolder.getContextOrThrow().get(EventDispatcher.class).fireEventAndWait(event);
    }

    // </editor-fold>
}
