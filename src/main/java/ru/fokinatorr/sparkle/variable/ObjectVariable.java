package ru.fokinatorr.sparkle.variable;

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
 * Variable<List<String>> listVar = new ObjectVariable<>(new ArrayList<>());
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

    AtomicReference<T> value;

    /**
     * Constructs a new {@code ObjectVariable} with the initial value {@code null}.
     */
    public ObjectVariable() {
        value = new AtomicReference<>();
    }

    /**
     * Constructs a new {@code ObjectVariable} with the given initial value.
     * @param initialValue the initial value (nullable)
     */
    public ObjectVariable(T initialValue) {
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
        value.set(newValue);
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
        T value = this.value.get();
        cls = PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls);
        return value == null ? !cls.isPrimitive() : cls.isInstance(value);
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public ObjectVariable<T> copy() {
        return new ObjectVariable<>(value.get());
    }

    /**
     * {@return a string representation of the current value}
     */
    @Override
    public String toString() {
        return value.toString();
    }
}
