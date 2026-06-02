package net.fokinatorr.sparkle.variable;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.experimental.FieldDefaults;

import java.util.concurrent.atomic.AtomicLong;

import static net.fokinatorr.sparkle.variable.ObjectVariable.PRIMITIVE_TO_WRAPPER;

/**
 * A variable storing a {@code long} value.
 */
@SuppressWarnings({"UnnecessaryUnboxing", "UnnecessaryBoxing"})
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@EqualsAndHashCode(callSuper = false)
public class LongVariable extends Number implements Variable<Long> {

    AtomicLong value;

    /**
     * Creates a new {@code LongVariable} with initial value {@code 0}.
     */
    public LongVariable() {
        value = new AtomicLong();
    }

    /**
     * Creates a new {@code LongVariable} with the given initial value.
     */
    public LongVariable(long initialValue) {
        value = new AtomicLong(initialValue);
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
     * Returns the current value of this variable as {@code int}.
     * @return the value as {@code int}
     */
    @Override
    public int getValueAsInt() {
        return (int) getValueAsLong();
    }

    /**
     * Returns the current value of this variable.
     * @return the value
     */
    @Override
    public long getValueAsLong() {
        return value.get();
    }

    /**
     * Returns the current value of this variable as {@code float}.
     * @return the value as {@code float}
     */
    @Override
    public float getValueAsFloat() {
        return getValueAsLong();
    }

    /**
     * Returns the current value of this variable as {@code double}.
     * @return the value as {@code double}
     */
    @Override
    public double getValueAsDouble() {
        return getValueAsLong();
    }

    /**
     * Sets the current value as {@code byte}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setByteValue(byte newValue) {
        setLongValue(newValue);
    }

    /**
     * Sets the current value as {@code short}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setShortValue(short newValue) {
        setLongValue(newValue);
    }

    /**
     * Sets the current value as {@code int}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setIntValue(int newValue) {
        setLongValue(newValue);
    }

    /**
     * Sets the value of this variable to the given one.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setLongValue(long newValue) {
        value.set(newValue);
    }

    /**
     * Increments the current value.
     * @return the previous value
     */
    public long getAndIncrement() {
        return value.getAndIncrement();
    }

    /**
     * Decrements the current value.
     * @return the previous value
     */
    public long getAndDecrement() {
        return value.getAndDecrement();
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the previous value
     */
    public long getAndAdd(long delta) {
        return value.getAndAdd(delta);
    }

    /**
     * Increments the current value.
     * @return the updated value
     */
    public long incrementAndGet() {
        return value.incrementAndGet();
    }

    /**
     * Decrements the current value.
     * @return the updated value
     */
    public long decrementAndGet() {
        return value.decrementAndGet();
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the updated value
     */
    public long addAndGet(long delta) {
        return value.addAndGet(delta);
    }

    /**
     * {@inheritDoc}
     * @param cls {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean is(Class<?> cls) {
        return PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls) == Long.class;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public LongVariable copy() {
        return new LongVariable(value.get());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #getValueAsLong()} instead.
     * @return {@inheritDoc}
     */
    @Override
    @Deprecated
    public Long getValue() {
        return Long.valueOf(getValueAsLong());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #setLongValue(long)} instead.
     * @param newValue {@inheritDoc}
     */
    @Override
    @Deprecated
    public void setValue(Long newValue) {
        setLongValue(newValue.longValue());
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
