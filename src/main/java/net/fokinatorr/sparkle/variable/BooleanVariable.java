package net.fokinatorr.sparkle.variable;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.experimental.FieldDefaults;

import java.util.concurrent.atomic.AtomicBoolean;

import static net.fokinatorr.sparkle.variable.ObjectVariable.PRIMITIVE_TO_WRAPPER;

/**
 * A variable storing a {@code boolean} value.
 */
@SuppressWarnings({"UnnecessaryBoxing", "UnnecessaryUnboxing"})
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@EqualsAndHashCode
public class BooleanVariable implements Variable<Boolean> {

    AtomicBoolean value;

    /**
     * Constructs a new {@code BooleanVariable} with initial value {@code false}.
     */
    public BooleanVariable() {
        value = new AtomicBoolean();
    }

    /**
     * Constructs a new {@code BooleanVariable} with the given initial value.
     * @param initialValue the initial value
     */
    public BooleanVariable(boolean initialValue) {
        value = new AtomicBoolean(initialValue);
    }

    /**
     * Returns the current value of this variable.
     * @return the value
     */
    @Override
    public boolean getValueAsBoolean() {
        return value.get();
    }

    /**
     * Sets the value of this variable to the given one.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setBooleanValue(boolean newValue) {
        value.set(newValue);
    }

    /**
     * Negates the current value, returning the old value.
     * @return the previous value
     */
    public boolean getAndNegate() {
        while (true) {
            boolean currentVal = value.get();
            boolean nextVal = !currentVal;
            if (value.compareAndSet(currentVal, nextVal)) {
                return currentVal;
            }
        }
    }

    /**
     * Negates the current value, returning the new value.
     * @return the updated value
     */
    public boolean negateAndGet() {
        return !getAndNegate();
    }

    /**
     * {@inheritDoc}
     * @param cls {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean is(Class<?> cls) {
        return PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls) == Boolean.class;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public BooleanVariable copy() {
        return new BooleanVariable(value.get());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #getValueAsBoolean()} instead.
     * @return {@inheritDoc}
     */
    @Override
    @Deprecated
    public Boolean getValue() {
        return Boolean.valueOf(getValueAsBoolean());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #setBooleanValue(boolean)} instead.
     * @param newValue the new value
     */
    @Override
    @Deprecated
    public void setValue(Boolean newValue) {
        setBooleanValue(newValue.booleanValue());
    }
}
