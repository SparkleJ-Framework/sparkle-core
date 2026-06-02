package net.fokinatorr.sparkle.variable;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.util.concurrent.atomic.AtomicFloat;

import static net.fokinatorr.sparkle.variable.ObjectVariable.PRIMITIVE_TO_WRAPPER;

/**
 * A variable storing a {@code double} value.
 */
@SuppressWarnings({"UnnecessaryUnboxing", "UnnecessaryBoxing"})
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@EqualsAndHashCode(callSuper = false)
public class FloatVariable extends Number implements Variable<Float> {

    AtomicFloat value;

    /**
     * Creates a new {@code FloatVariable} with initial value {@code 0.0}.
     */
    public FloatVariable() {
        value = new AtomicFloat();
    }

    /**
     * Creates a new {@code FloatVariable} with the given initial value.
     */
    public FloatVariable(float initialValue) {
        value = new AtomicFloat(initialValue);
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
        return (int) getValueAsFloat();
    }

    /**
     * Returns the current value of this variable as {@code long}.
     * @return the value as {@code long}
     */
    @Override
    public long getValueAsLong() {
        return (long) getValueAsFloat();
    }

    /**
     * Returns the current value of this variable.
     * @return the value
     */
    @Override
    public float getValueAsFloat() {
        return value.get();
    }

    /**
     * Returns the current value of this variable as {@code double}.
     * @return the value as {@code double}
     */
    @Override
    public double getValueAsDouble() {
        return getValueAsFloat();
    }

    /**
     * Sets the current value as {@code byte}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setByteValue(byte newValue) {
        setFloatValue(newValue);
    }

    /**
     * Sets the current value as {@code short}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setShortValue(short newValue) {
        setFloatValue(newValue);
    }

    /**
     * Sets the current value as {@code int}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setIntValue(int newValue) {
        setFloatValue(newValue);
    }

    /**
     * Sets the current value as {@code long}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setLongValue(long newValue) {
        setFloatValue(newValue);
    }

    /**
     * Sets the value of this variable to the given one.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setFloatValue(float newValue) {
        value.set(newValue);
    }

    /**
     * Sets the current value as {@code double}.
     * @param newValue {@inheritDoc}
     */
    @Override
    public void setDoubleValue(double newValue) {
        setFloatValue((float) newValue);
    }

    /**
     * Increments the current value.
     * @return the previous value
     */
    public float getAndIncrement() {
        return value.getAndIncrement();
    }

    /**
     * Decrements the current value.
     * @return the previous value
     */
    public float getAndDecrement() {
        return value.getAndDecrement();
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the previous value
     */
    public float getAndAdd(float delta) {
        return value.getAndAdd(delta);
    }

    /**
     * Increments the current value.
     * @return the updated value
     */
    public float incrementAndGet() {
        return value.incrementAndGet();
    }

    /**
     * Decrements the current value.
     * @return the updated value
     */
    public float decrementAndGet() {
        return value.decrementAndGet();
    }

    /**
     * Adds the given value to current value.
     * @param delta the value to add
     * @return the updated value
     */
    public float addAndGet(float delta) {
        return value.addAndGet(delta);
    }

    /**
     * {@inheritDoc}
     * @param cls {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean is(Class<?> cls) {
        return PRIMITIVE_TO_WRAPPER.getOrDefault(cls, cls) == Float.class;
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public FloatVariable copy() {
        return new FloatVariable(value.get());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #getValueAsFloat()} instead.
     * @return {@inheritDoc}
     */
    @Override
    @Deprecated
    public Float getValue() {
        return Float.valueOf(getValueAsFloat());
    }

    /**
     * {@inheritDoc}
     * @deprecated Please use {@link #setFloatValue(float)} instead.
     * @param newValue {@inheritDoc}
     */
    @Override
    @Deprecated
    public void setValue(Float newValue) {
        setFloatValue(newValue.floatValue());
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public int intValue() {
        return (int) getValueAsFloat();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public long longValue() {
        return (long) getValueAsFloat();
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
        return getValueAsFloat();
    }

    /**
     * {@return a string representation of the current value}
     */
    @Override
    public String toString() {
        return value.toString();
    }
}
