package net.fokinatorr.sparkle.variable;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.experimental.FieldDefaults;

import static net.fokinatorr.sparkle.variable.ObjectVariable.PRIMITIVE_TO_WRAPPER;

/**
 * A variable storing a {@code byte} value.
 */
@SuppressWarnings({"UnnecessaryUnboxing", "UnnecessaryBoxing"})
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@EqualsAndHashCode(callSuper = false)
public class ByteVariable extends Number implements Variable<Byte> {

    IntVariable delegate;

    /**
     * Creates a new {@code ByteVariable} with initial value {@code 0}.
     */
    public ByteVariable() {
        delegate = new IntVariable();
    }

    /**
     * Creates a new {@code ByteVariable} with the given initial value.
     */
    public ByteVariable(byte initialValue) {
        delegate = new IntVariable(initialValue);
    }

    /**
     * Returns the current value of this variable.
     * @return the value
     */
    @Override
    public byte getValueAsByte() {
        return delegate.getValueAsByte();
    }

    /**
     * Returns the current value of this variable as {@code short}.
     * @return the value as {@code short}
     */
    @Override
    public short getValueAsShort() {
        return getValueAsByte();
    }

    /**
     * Returns the current value of this variable as {@code int}.
     * @return the value as {@code int}
     */
    @Override
    public int getValueAsInt() {
        return getValueAsByte();
    }

    /**
     * Returns the current value of this variable as {@code long}.
     * @return the value as {@code long}
     */
    @Override
    public long getValueAsLong() {
        return getValueAsByte();
    }

    /**
     * Returns the current value of this variable as {@code float}.
     * @return the value as {@code float}
     */
    @Override
    public float getValueAsFloat() {
        return getValueAsByte();
    }

    /**
     * Returns the current value of this variable as {@code double}.
     * @return the value as {@code double}
     */
    @Override
    public double getValueAsDouble() {
        return getValueAsByte();
    }

    /**
     * Sets the value of this variable to the given one.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setByteValue(byte newValue) {
        delegate.setByteValue(newValue);
    }


    /**
     * Increments the current value.
     * @return the previous value
     */
    public byte getAndIncrement() {
        return getAndAdd((byte) 1);
    }

    /**
     * Decrements the current value.
     * @return the previous value
     */
    public byte getAndDecrement() {
        return getAndAdd((byte) -1);
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the previous value
     */
    public byte getAndAdd(byte delta) {
        while (true) {
            byte currentValue = getValueAsByte();
            byte nextValue = (byte) (currentValue + delta & 0xFFFF);
            if (delegate.value.compareAndSet(currentValue, nextValue)) {
                return currentValue;
            }
        }
    }

    /**
     * Increments the current value.
     * @return the updated value
     */
    public byte incrementAndGet() {
        return (byte) (getAndAdd((byte) 1) + 1);
    }

    /**
     * Decrements the current value.
     * @return the updated value
     */
    public byte decrementAndGet() {
        return (byte) (getAndAdd((byte) -1) - 1);
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the updated value
     */
    public byte addAndGet(byte delta) {
        return (byte) (getAndAdd(delta) + delta);
    }

    /**
     * {@inheritDoc}
     * @param cls {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean is(Class<?> cls) {
        return PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls) == Byte.class;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public ByteVariable copy() {
        return new ByteVariable(getValueAsByte());
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public byte byteValue() {
        return getValueAsByte();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public short shortValue() {
        return getValueAsByte();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public int intValue() {
        return getValueAsByte();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public long longValue() {
        return getValueAsByte();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public float floatValue() {
        return getValueAsByte();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public double doubleValue() {
        return getValueAsByte();
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #getValueAsByte()} instead.
     * @return {@inheritDoc}
     */
    @Override
    @Deprecated
    public Byte getValue() {
        return Byte.valueOf(getValueAsByte());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #setByteValue(byte)} instead.
     * @param newValue {@inheritDoc}
     */
    @Override
    @Deprecated
    public void setValue(Byte newValue) {
        setByteValue(newValue.byteValue());
    }

    /**
     * {@return a string representation of the current value}
     */
    @Override
    public String toString() {
        return delegate.value.toString();
    }
}
