package net.fokinatorr.sparkle.variable;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.experimental.FieldDefaults;

import java.util.concurrent.atomic.AtomicInteger;

import static net.fokinatorr.sparkle.variable.ObjectVariable.PRIMITIVE_TO_WRAPPER;

/**
 * A variable storing a {@code char} value.
 */
@SuppressWarnings({"UnnecessaryUnboxing", "UnnecessaryBoxing"})
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@EqualsAndHashCode
public class CharVariable implements Variable<Character> {

    AtomicInteger value;

    /**
     * Constructs a {@code CharVariable} with the given initial value.
     * @param initialValue the initial value
     */
    public CharVariable(char initialValue) {
        value = new AtomicInteger(initialValue);
    }

    /**
     * Returns the current value of this variable.
     * @return the value
     */
    @Override
    public char getValueAsChar() {
        return (char) value.get();
    }

    /**
     * Sets the current value of this variable.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setCharValue(char newValue) {
        value.set(newValue);
    }

    /**
     * {@inheritDoc}
     * @param cls {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean is(Class<?> cls) {
        return PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls) == Character.class;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public CharVariable copy() {
        return new CharVariable(getValueAsChar());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #getValueAsChar()} instead.
     * @return {@inheritDoc}
     */
    @Override
    @Deprecated
    public Character getValue() {
        return Character.valueOf(getValueAsChar());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #setCharValue(char)} instead.
     * @param newValue {@inheritDoc}
     */
    @Override
    @Deprecated
    public void setValue(Character newValue) {
        setCharValue(newValue.charValue());
    }

    /**
     * {@return a string representation of the current value}
     */
    @Override
    public String toString() {
        return Character.toString(getValueAsChar());
    }
}
