package net.fokinatorr.sparkle.variable;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.util.concurrent.atomic.AtomicDouble;

import static net.fokinatorr.sparkle.variable.ObjectVariable.PRIMITIVE_TO_WRAPPER;

/**
 * A variable storing a {@code double} value.
 */
@SuppressWarnings({"UnnecessaryUnboxing", "UnnecessaryBoxing"})
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@EqualsAndHashCode(callSuper = false)
public class DoubleVariable extends Number implements Variable<Double> {

    AtomicDouble value;

    /**
     * Creates a new {@code DoubleVariable} with initial value {@code 0.0}.
     */
    public DoubleVariable() {
        value = new AtomicDouble();
    }

    /**
     * Creates a new {@code DoubleVariable} with the given initial value.
     */
    public DoubleVariable(double initialValue) {
        value = new AtomicDouble(initialValue);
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
        return (int) getValueAsDouble();
    }

    /**
     * Returns the current value of this variable as {@code long}.
     * @return the value as {@code long}
     */
    @Override
    public long getValueAsLong() {
        return (long) getValueAsDouble();
    }

    /**
     * Returns the current value of this variable as {@code float}.
     * @return the value as {@code float}
     */
    @Override
    public float getValueAsFloat() {
        return (float) getValueAsDouble();
    }

    /**
     * Returns the current value of this variable.
     * @return the value
     */
    @Override
    public double getValueAsDouble() {
        return value.get();
    }

    /**
     * Sets the current value as {@code byte}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setByteValue(byte newValue) {
        setDoubleValue(newValue);
    }

    /**
     * Sets the current value as {@code short}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setShortValue(short newValue) {
        setDoubleValue(newValue);
    }

    /**
     * Sets the current value as {@code int}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setIntValue(int newValue) {
        setDoubleValue(newValue);
    }

    /**
     * Sets the current value as {@code long}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setLongValue(long newValue) {
        setDoubleValue(newValue);
    }

    /**
     * Sets the current value as {@code float}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setFloatValue(float newValue) {
        setDoubleValue(newValue);
    }

    /**
     * Sets the value of this variable to the given one.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setDoubleValue(double newValue) {
        value.set(newValue);
    }

    /**
     * Increments the current value.
     * @return the previous value
     */
    public double getAndIncrement() {
        return value.getAndIncrement();
    }

    /**
     * Decrements the current value.
     * @return the previous value
     */
    public double getAndDecrement() {
        return value.getAndDecrement();
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the previous value
     */
    public double getAndAdd(double delta) {
        return value.getAndAdd(delta);
    }

    /**
     * Increments the current value.
     * @return the updated value
     */
    public double incrementAndGet() {
        return value.incrementAndGet();
    }

    /**
     * Decrements the current value.
     * @return the updated value
     */
    public double decrementAndGet() {
        return value.decrementAndGet();
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the updated value
     */
    public double addAndGet(double delta) {
        return value.addAndGet(delta);
    }

    /**
     * {@inheritDoc}
     * @param cls {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean is(Class<?> cls) {
        return PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls) == Double.class;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public DoubleVariable copy() {
        return new DoubleVariable(value.get());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #getValueAsDouble()} instead.
     * @return {@inheritDoc}
     */
    @Override
    @Deprecated
    public Double getValue() {
        return Double.valueOf(getValueAsDouble());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #setDoubleValue(double)} instead.
     * @param newValue {@inheritDoc}
     */
    @Override
    @Deprecated
    public void setValue(Double newValue) {
        setDoubleValue(newValue.doubleValue());
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public int intValue() {
        return (int) getValueAsDouble();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public long longValue() {
        return (long) getValueAsDouble();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public float floatValue() {
        return (float) getValueAsDouble();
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
