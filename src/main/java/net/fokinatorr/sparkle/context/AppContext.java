package net.fokinatorr.sparkle.context;

import java.util.Collection;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fokinatorr.sparkle.util.Global;

/**
 * Represents a lightweight runtime environment for an application.
 * Contains services such as graphics, audio, input, and asset management.
 * <p>Registered services are also called "components" or "beans" in documentation of this interface's methods.
 *
 * @see AppContextHolder
 * @see Global
 */
public interface AppContext extends AutoCloseable {
    // Not using Spring context; it's too heavy and loads slowly - this is unacceptable for desktop app development, especially games
    // TODO add TypeReference support later?

    // Accessors

    /**
     * Gets a bean instance by its type (usually an interface type). There's no guarantee to which bean will be returned
     * if multiple beans were registered under that type.
     *
     * @param type the type that was used to register the bean
     * @param <T>  the type of the bean
     * @return the bean instance
     * @throws IllegalArgumentException if no beans were registered under the given type
     * @throws NullPointerException     if type is {@code null}, or if there's a lazy bean registered under that type
     *                                  and its factory function returns {@code null}
     * @see #getAll(Class)
     */
    <T> T get(Class<T> type);

    /**
     * Gets all registered beans by the given type.
     *
     * @param type the type
     * @param <T>  the common supertype of the beans
     * @return all beans registered under that type
     * @throws IllegalArgumentException if no beans were registered under the given type
     * @throws NullPointerException     if type is {@code null}, or if there's a lazy bean registered under that type
     *                                  and its factory function returns {@code null}
     * @see #get(Class)
     */
    <T> Collection<T> getAll(Class<T> type);

    /**
     * Returns the count of beans registered under the given type.
     * <p>This method doesn't initialize lazy beans, so it can be used instead of {@code getAll(type).size()}
     * to avoid initialization when only the count of them is needed.
     * @param type the type
     * @return the count of beans registered under the given type
     * @throws NullPointerException if type is {@code null}
     */
    int count(Class<?> type);

    /**
     * Determines whether there is at least one bean registered under the given type.
     * Returns {@code true} if so and {@code false} otherwise.
     * <p>This method doesn't initialize lazy beans, so it can be used instead of {@code !getAll(type).isEmpty()}
     * to avoid initialization when only needed to check presence.
     * <p>Implementations may choose to return {@code false} instead of throwing a {@link NullPointerException}
     * when the given type is {@code null}.
     * @param type the type
     * @return whether any beans are registered under the given type
     * @throws NullPointerException (optional) if type is {@code null}
     */
    default boolean has(Class<?> type) {
        return count(type) > 0;
    }

    // Mutators

    /**
     * Registers a new component under the given type. Multiple components can
     * be registered under the same type.
     *
     * @param type     the type (usually an interface type implemented by the component)
     * @param instance the component instance to register
     * @param <T>      the type of the component
     * @return this context, for chaining calls
     * @throws NullPointerException if any argument is {@code null}
     * @see #registerLazy(Class, Function)
     * @see #registerOverride(Class, Object)
     */
    <T> AppContext register(Class<T> type, T instance);

    /**
     * Registers a new component under the given type, guaranteeing that {@link #get(Class)} returns
     * that component instance after call to this method.
     *
     * @param type     the type (usually an interface type implemented by the component)
     * @param instance the component instance to register, overriding other instances with the same type
     * @param <T>      the type of the component
     * @return this context, for chaining calls
     * @throws NullPointerException if any argument is {@code null}
     * @see #registerLazy(Class, Function)
     */
    <T> AppContext registerOverride(Class<T> type, T instance);

    /**
     * Registers a lazy-initialized component under the given type.
     * Lazy components are not initialized until they're requested with {@link #get(Class)} or similar methods.
     * <p>This is useful for registering heavy beans that might never be used, or beans that do some irreversible changes once created.
     *
     * @param type    the type (usually an interface type implemented by the component)
     * @param factory a factory function that accepts this context and produces a new component instance
     * @param <T>     the type of the component
     * @return this context, for chaining calls
     * @throws NullPointerException if any argument is {@code null} (does not check for the factory's return value)
     * @see #registerLazy(Class, Supplier)
     */
    <T> AppContext registerLazy(Class<T> type, Function<? super AppContext, ? extends T> factory);

    /**
     * Registers a lazy-initialized component under the given type.
     * Lazy components are not initialized until they're requested with {@link #get(Class)} or similar methods.
     * <p>This is useful for registering heavy beans that might never be used, or beans that do some irreversible changes once created.
     * <p>This method is a version of {@link #registerLazy(Class, Function)} where the factory
     * function does not accept arguments.
     *
     * @param type    the type (usually an interface type implemented by the component)
     * @param factory a factory function that produces a new component instance
     * @param <T>     the type of the component
     * @return this context, for chaining calls
     * @throws NullPointerException if any argument is {@code null} (does not check for the factory's return value)
     * @see #registerLazy(Class, Function)
     */
    default <T> AppContext registerLazy(Class<T> type, Supplier<? extends T> factory) {
        return registerLazy(type, _ -> factory.get());
    }

    /**
     * Closes this context and releases beans that implement {@link AutoCloseable}.
     * The context cannot be used after calling this method.
     * Calling this method more than once does not have any effect.
     * @throws Exception {@inheritDoc}
     */
    @Override
    void close() throws Exception;
}
