package net.fokinatorr.sparkle.variable;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.experimental.FieldDefaults;

import static net.fokinatorr.sparkle.variable.ObjectVariable.PRIMITIVE_TO_WRAPPER;

/**
 * A variable storing a {@code short} value.
 */
@SuppressWarnings({"UnnecessaryUnboxing", "UnnecessaryBoxing"})
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@EqualsAndHashCode(callSuper = false)
public class ShortVariable extends Number implements Variable<Short> {

    IntVariable delegate;

    /**
     * Creates a new {@code ShortVariable} with initial value {@code 0}.
     */
    public ShortVariable() {
        delegate = new IntVariable();
    }

    /**
     * Creates a new {@code ShortVariable} with the given initial value.
     */
    public ShortVariable(short initialValue) {
        delegate = new IntVariable(initialValue);
    }

    /**
     * Returns the current value of this variable as {@code byte}.
     * @return the value as {@code byte}
     */
    @Override
    public byte getValueAsByte() {
        return delegate.getValueAsByte();
    }

    /**
     * Returns the current value of this variable.
     * @return the value
     */
    @Override
    public short getValueAsShort() {
        return delegate.getValueAsShort();
    }

    /**
     * Returns the current value of this variable as {@code int}.
     * @return the value as {@code int}
     */
    @Override
    public int getValueAsInt() {
        return getValueAsShort();
    }

    /**
     * Returns the current value of this variable as {@code long}.
     * @return the value as {@code long}
     */
    @Override
    public long getValueAsLong() {
        return getValueAsShort();
    }

    /**
     * Returns the current value of this variable as {@code float}.
     * @return the value as {@code float}
     */
    @Override
    public float getValueAsFloat() {
        return getValueAsShort();
    }

    /**
     * Returns the current value of this variable as {@code double}.
     * @return the value as {@code double}
     */
    @Override
    public double getValueAsDouble() {
        return getValueAsShort();
    }

    /**
     * Sets the current value as {@code byte}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setByteValue(byte newValue) {
        delegate.setByteValue(newValue);
    }

    /**
     * Sets the value of this variable to the given one.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setShortValue(short newValue) {
        delegate.setShortValue(newValue);
    }

    /**
     * Increments the current value.
     * @return the previous value
     */
    public short getAndIncrement() {
        return getAndAdd((short) 1);
    }

    /**
     * Decrements the current value.
     * @return the previous value
     */
    public short getAndDecrement() {
        return getAndAdd((short) -1);
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the previous value
     */
    public short getAndAdd(short delta) {
        while (true) {
            short currentValue = getValueAsShort();
            short nextValue = (short) (currentValue + delta & 0xFFFF);
            if (delegate.value.compareAndSet(currentValue, nextValue)) {
                return currentValue;
            }
        }
    }

    /**
     * Increments the current value.
     * @return the updated value
     */
    public short incrementAndGet() {
        return (short) (getAndAdd((short) 1) + 1);
    }

    /**
     * Decrements the current value.
     * @return the updated value
     */
    public short decrementAndGet() {
        return (short) (getAndAdd((short) -1) - 1);
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the updated value
     */
    public short addAndGet(short delta) {
        return (short) (getAndAdd(delta) + delta);
    }

    /**
     * {@inheritDoc}
     * @param cls {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean is(Class<?> cls) {
        return PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls) == Short.class;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public ShortVariable copy() {
        return new ShortVariable(getValueAsShort());
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public byte byteValue() {
        return (byte) getValueAsShort();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public short shortValue() {
        return getValueAsShort();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public int intValue() {
        return getValueAsShort();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public long longValue() {
        return getValueAsShort();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public float floatValue() {
        return getValueAsShort();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public double doubleValue() {
        return getValueAsShort();
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #getValueAsShort()} instead.
     * @return {@inheritDoc}
     */
    @Override
    @Deprecated
    public Short getValue() {
        return Short.valueOf(getValueAsShort());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #setShortValue(short)} instead.
     * @param newValue {@inheritDoc}
     */
    @Override
    @Deprecated
    public void setValue(Short newValue) {
        setShortValue(newValue.shortValue());
    }

    /**
     * {@return a string representation of the current value}
     */
    @Override
    public String toString() {
        return delegate.value.toString();
    }
}
