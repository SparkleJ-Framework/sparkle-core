package net.fokinatorr.sparkle.variable;

import it.unimi.dsi.fastutil.objects.Reference2ReferenceMap;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.experimental.FieldDefaults;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A variable storing an object. This can be also used to create a list variable, e.g.: <blockquote><pre>
 * import java.util.ArrayList;
 * import java.util.List;
 *
 * Variable&lt;List&lt;String&gt;&gt; listVar = new ObjectVariable&lt;&gt;(new ArrayList&lt;&gt;());
 * // do something with the list
 * listVar.getValue().add("Example value");
 * // ...
 * </pre></blockquote>
 * <p>Note: It is discouraged to use this class as a primitive variable because of the (un)boxing overhead. See other
 * implementations of {@link Variable} for that purpose.
 * @param <T> the type of the object
 */
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@EqualsAndHashCode
public class ObjectVariable<T> implements Variable<T> {

    /**
     * Maps primitive classes to their respective wrapper classes.
     */
    static final Reference2ReferenceMap<Class<?>, Class<?>> PRIMITIVE_TO_WRAPPER =
            new Reference2ReferenceOpenHashMap<>(Map.ofEntries(
                    Map.entry(boolean.class, Boolean.class),
                    Map.entry(byte.class, Byte.class),
                    Map.entry(short.class, Short.class),
                    Map.entry(int.class, Integer.class),
                    Map.entry(long.class, Long.class),
                    Map.entry(char.class, Character.class),
                    Map.entry(float.class, Float.class),
                    Map.entry(double.class, Double.class),
                    Map.entry(void.class, Void.class)
            ));

    Class<T> type;
    AtomicReference<T> value;

    /**
     * Constructs a new {@code ObjectVariable} with the initial value {@code null}.
     * <p>Note: If you want to call the {@link #ObjectVariable(Object)} constructor with a {@link Class} argument, explicitly
     * specify the generic parameter as {@code Class}. Example:
     * <pre>{@code new ObjectVariable<Class<?>>(String.class)}</pre>
     * @param type the runtime type of this variable (required due to type erasure)
     * @throws NullPointerException if type is {@code null}
     */
    public ObjectVariable(Class<T> type) {
        this.type = Objects.requireNonNull(type, "type");
        value = new AtomicReference<>();
    }

    /**
     * Constructs a new {@code ObjectVariable} with the given initial value. The type is inferred
     * from the initial value's runtime type, so the value must not be {@code null}!
     * @param initialValue the initial value (should not be {@code null})
     *                     @throws NullPointerException if initial value is {@code null}
     */
    @SuppressWarnings("unchecked")
    public ObjectVariable(T initialValue) {
        type = (Class<T>) Objects.requireNonNull(initialValue, "initial value").getClass(); // safe cast in this case
        value = new AtomicReference<>(initialValue);
    }

    /**
     * Constructs a new {@code ObjectVariable} with the given initial value.
     * @param type the runtime type of this variable
     * @param initialValue the initial value (nullable)
     * @throws NullPointerException if type is {@code null}
     */
    public ObjectVariable(Class<T> type, T initialValue) {
        this.type = Objects.requireNonNull(type, "type");
        value = new AtomicReference<>(initialValue);
    }

    /**
     * {@inheritDoc}
     *
     * @return {@inheritDoc}
     */
    @Override
    public T getValue() {
        return value.get();
    }

    /**
     * {@inheritDoc}
     *
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setValue(T newValue) {
        if (newValue == null || type.isInstance(newValue)) {
            value.set(newValue);
        } else {
            throw new ClassCastException(
                    "Value of type " + newValue.getClass().getName() +
                    " is not assignable to " + type.getName()
            );
        }
    }

    /**
     * {@inheritDoc}
     *
     * @param cls {@inheritDoc}
     * @return {@inheritDoc}
     * @throws NullPointerException {@inheritDoc}
     */
    @Override
    public boolean is(Class<?> cls) {
        Objects.requireNonNull(cls, "class");
        cls = PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls);
        return type.isAssignableFrom(cls); // for consistency, don't return true if value is null
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public ObjectVariable<T> copy() {
        return new ObjectVariable<>(type, value.get());
    }

    /**
     * {@return a string representation of the current value}
     */
    @Override
    public String toString() {
        return value.toString();
    }
}
