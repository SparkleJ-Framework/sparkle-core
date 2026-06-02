package net.fokinatorr.sparkle.variable;

import lombok.EqualsAndHashCode;
import lombok.experimental.FieldDefaults;

import java.util.concurrent.atomic.AtomicInteger;

import static net.fokinatorr.sparkle.variable.ObjectVariable.PRIMITIVE_TO_WRAPPER;

/**
 * A variable storing an {@code int} value.
 */
@SuppressWarnings({"UnnecessaryUnboxing", "UnnecessaryBoxing"})
@FieldDefaults(makeFinal = true)
@EqualsAndHashCode(callSuper = false)
public class IntVariable extends Number implements Variable<Integer> {

    AtomicInteger value;

    /**
     * Creates a new {@code IntVariable} with initial value {@code 0}.
     */
    public IntVariable() {
        value = new AtomicInteger();
    }

    /**
     * Creates a new {@code IntVariable} with the given initial value.
     */
    public IntVariable(int initialValue) {
        value = new AtomicInteger(initialValue);
    }

    /**
     * Returns the current value of this variable as {@code byte}.
     * @return the value as {@code byte}
     */
    @Override
    public byte getValueAsByte() {
        return (byte) getValueAsInt();
    }

    /**
     * Returns the current value of this variable as {@code short}.
     * @return the value as {@code short}
     */
    @Override
    public short getValueAsShort() {
        return (short) getValueAsInt();
    }

    /**
     * Returns the current value of this variable.
     * @return the value
     */
    @Override
    public int getValueAsInt() {
        return value.get();
    }

    /**
     * Returns the current value of this variable as {@code long}.
     * @return the value as {@code long}
     */
    @Override
    public long getValueAsLong() {
        return getValueAsInt();
    }

    /**
     * Returns the current value of this variable as {@code float}.
     * @return the value as {@code float}
     */
    @Override
    public float getValueAsFloat() {
        return getValueAsInt();
    }

    /**
     * Returns the current value of this variable as {@code double}.
     * @return the value as {@code double}
     */
    @Override
    public double getValueAsDouble() {
        return getValueAsInt();
    }

    /**
     * Sets the current value as {@code byte}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setByteValue(byte newValue) {
        setIntValue(newValue);
    }

    /**
     * Sets the current value as {@code short}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setShortValue(short newValue) {
        setIntValue(newValue);
    }

    /**
     * Sets the value of this variable to the given one.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setIntValue(int newValue) {
        value.set(newValue);
    }

    /**
     * Increments the current value.
     * @return the previous value
     */
    public int getAndIncrement() {
        return value.getAndIncrement();
    }

    /**
     * Decrements the current value.
     * @return the previous value
     */
    public int getAndDecrement() {
        return value.getAndDecrement();
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the previous value
     */
    public int getAndAdd(int delta) {
        return value.getAndAdd(delta);
    }

    /**
     * Increments the current value.
     * @return the updated value
     */
    public int incrementAndGet() {
        return value.incrementAndGet();
    }

    /**
     * Decrements the current value.
     * @return the updated value
     */
    public int decrementAndGet() {
        return value.decrementAndGet();
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the updated value
     */
    public int addAndGet(int delta) {
        return value.addAndGet(delta);
    }

    /**
     * {@inheritDoc}
     * @param cls {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean is(Class<?> cls) {
        return PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls) == Integer.class;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public IntVariable copy() {
        return new IntVariable(value.get());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #getValueAsInt()} instead.
     * @return {@inheritDoc}
     */
    @Override
    @Deprecated
    public Integer getValue() {
        return Integer.valueOf(getValueAsInt());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #setIntValue(int)} instead.
     * @param newValue {@inheritDoc}
     */
    @Override
    @Deprecated
    public void setValue(Integer newValue) {
        setIntValue(newValue.intValue());
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public int intValue() {
        return getValueAsInt();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public long longValue() {
        return getValueAsLong();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public float floatValue() {
        return getValueAsFloat();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public double doubleValue() {
        return getValueAsDouble();
    }

    /**
     * {@return a string representation of the current value}
     */
    @Override
    public String toString() {
        return value.toString();
    }
}
