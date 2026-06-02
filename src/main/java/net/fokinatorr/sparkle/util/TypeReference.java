package net.fokinatorr.sparkle.util;

import lombok.Getter;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/**
 * A class used for reifying generic types. Used by creating an anonymous subclass, like this:
 * {@snippet :
 * TypeReference<String> typeRef = new TypeReference<>() {};
 * Type type = typeRef.getType(); // In this example, returns String.class
 * // do something with the type...
 * }
 * @implSpec <i>The class only works when creating a direct subclass.</i> Otherwise, the constructor may throw
 * a {@link ClassCastException}.
 * @param <T> the type to reify
 */
@Getter
@SuppressWarnings("unused")
public abstract class TypeReference<T> {

    /**
     * Returns the reified type. It may be a class if it was explicitly specified, or a wildcard type, or a
     * type parameter.
     */
    private final Type type;

    /**
     * Creates a new {@code TypeReference}.
     */
    protected TypeReference() {
        this.type = ((ParameterizedType) getClass().getGenericSuperclass()).getActualTypeArguments()[0];
    }
}
