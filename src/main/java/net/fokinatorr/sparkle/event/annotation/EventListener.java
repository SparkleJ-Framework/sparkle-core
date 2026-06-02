package net.fokinatorr.sparkle.event.annotation;

import net.fokinatorr.sparkle.event.Event;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;

import java.lang.annotation.*;
import java.lang.reflect.InaccessibleObjectException;

/**
 * Annotation used by {@link EventDispatcher#register(Object)} that indicates the annotated method should be registered as a listener in the event dispatcher.
 * <p><h3>Valid Method Signature</h3>
 * <ul>
 *     <li>
 *         The method should only accept a single argument of type {@link Event} or subinterface/implementing class,
 *         otherwise an {@link IllegalArgumentException} will be thrown;
 *     </li>
 *     <li>
 *         The return value is ignored and can be of any type.
 *     </li>
 * </ul>
 * </p>
 * <p><i>Note: If you use named modules and a class containing a method annotated with this annotation is not
 * exported outside the module, or the method and/or class are not public, you should export/open the
 * containing package (respectively) to module {@code ru.fokinatorr.sparkle.core}, otherwise an {@link InaccessibleObjectException}
 * will likely be thrown by a dispatcher.</i>
 *
 * @see EventDispatcher#register(Object)
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface EventListener {

    /**
     * Specifies the priority of the listener. Default value is equal to {@link EventDispatcher#DEFAULT_PRIORITY}.
     * Higher priority listeners (the ones with less priority value) are executed first.
     *
     * @return the listener's priority
     * @see EventDispatcher#MAX_PRIORITY
     * @see EventDispatcher#MIN_PRIORITY
     * @see EventDispatcher#DEFAULT_PRIORITY
     */
    byte priority() default EventDispatcher.DEFAULT_PRIORITY;
}
