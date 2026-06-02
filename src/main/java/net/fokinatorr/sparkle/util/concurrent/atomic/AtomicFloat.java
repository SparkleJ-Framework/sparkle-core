package net.fokinatorr.sparkle.util.concurrent.atomic;

import it.unimi.dsi.fastutil.floats.FloatUnaryOperator;

import java.io.Serializable;
import java.lang.invoke.VarHandle;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntUnaryOperator;

/**
 * A {@code float} value that can be updated atomically. Internally stores an {@code int}.
 */
public class AtomicFloat extends Number implements Serializable {

    private final AtomicInteger value;

    /**
     * Creates a new {@code AtomicFloat} with initial value {@code 0.0}.
     */
    public AtomicFloat() {
        this.value = new AtomicInteger();
    }

    /**
     * Creates a new {@code AtomicFloat} with the given initial value.
     *
     * @param initialValue the initial value
     */
    public AtomicFloat(float initialValue) {
        this.value = new AtomicInteger(Float.floatToIntBits(initialValue));
    }

    // Delegate everything to "value" but converting float values to/from int bits

    /**
     * Returns the current value, with memory effects as specified by {@link VarHandle#getVolatile}.
     *
     * @return the current value
     */
    public final float get() {
        return Float.intBitsToFloat(value.get());
    }

    /**
     * Sets the value to the given value, with memory effects as specified by {@link VarHandle#setVolatile}.
     *
     * @param newValue the new value
     */
    public final void set(float newValue) {
        value.set(Float.floatToIntBits(newValue));
    }

    /**
     * Sets the value to the given value, with memory effects as specified by {@link VarHandle#setRelease}.
     *
     * @param newValue the new value
     */
    public final void lazySet(float newValue) {
        value.lazySet(Float.floatToIntBits(newValue));
    }

    /**
     * Atomically sets the value to the given value and returns the old value,
     * with memory effects as specified by {@link VarHandle#getAndSet}.
     *
     * @param newValue the new value
     * @return the previous value
     */
    public final float getAndSet(float newValue) {
        return Float.intBitsToFloat(value.getAndSet(Float.floatToIntBits(newValue)));
    }

    /**
     * Atomically sets the value to {@code newValue}
     * if the current value {@code == expectedValue},
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * @param expectedValue the expected value
     * @param newValue      the new value
     * @return {@code true} if successful. False return indicates that
     * the actual value was not equal to the expected value.
     */
    public final boolean compareAndSet(float expectedValue, float newValue) {
        return value.compareAndSet(Float.floatToIntBits(expectedValue), Float.floatToIntBits(newValue));
    }

    /**
     * Possibly atomically sets the value to {@code newValue}
     * if the current value {@code == expectedValue},
     * with memory effects as specified by {@link VarHandle#weakCompareAndSetPlain}.
     *
     * @param expectedValue the expected value
     * @param newValue      the new value
     * @return {@code true} if successful
     */
    public final boolean weakCompareAndSetPlain(float expectedValue, float newValue) {
        return value.weakCompareAndSetPlain(Float.floatToIntBits(expectedValue), Float.floatToIntBits(newValue));
    }

    /**
     * Atomically increments the current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     * <p>Equivalent to {@code getAndAdd(1.0)}.
     *
     * @return the previous value
     */
    public final float getAndIncrement() {
        return getAndAdd(1.0f);
    }

    /**
     * Atomically decrements the current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     * <p>Equivalent to {@code getAndAdd(-1.0)}.
     *
     * @return the previous value
     */
    public final float getAndDecrement() {
        return getAndAdd(-1.0f);
    }

    /**
     * Atomically adds the given value to current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * @param delta the value to add
     * @return the previous value
     */
    public final float getAndAdd(float delta) {
        while (true) {
            int currentBits = value.get();
            float currentValue = Float.intBitsToFloat(currentBits);
            int nextBits = Float.floatToIntBits(currentValue + delta);
            if (value.compareAndSet(currentBits, nextBits)) {
                return currentValue;
            }
        }
    }

    /**
     * Atomically increments the current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     * <p>Equivalent to {@code addAndGet(1.0)}.
     *
     * @return the updated value
     */
    public final float incrementAndGet() {
        return getAndAdd(1.0f) + 1.0f;
    }

    /**
     * Atomically decrements the current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     * <p>Equivalent to {@code addAndGet(-1.0)}.
     *
     * @return the updated value
     */
    public final float decrementAndGet() {
        return getAndAdd(-1.0f) - 1.0f;
    }

    /**
     * Atomically adds the given value to current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * @param delta the value to add
     * @return the updated value
     */
    public final float addAndGet(float delta) {
        return getAndAdd(delta) + delta;
    }

    /**
     * Atomically updates (with memory effects as specified by {@link
     * VarHandle#compareAndSet}) the current value with the results of
     * applying the given function, returning the updated value. The
     * function should be side-effect-free, since it may be re-applied
     * when attempted updates fail due to contention among threads.
     *
     * @param updateFunction a side-effect-free function
     * @return the previous value
     */
    public final float getAndUpdate(FloatUnaryOperator updateFunction) {
        return value.getAndUpdate(toIntUnaryOperator(updateFunction));
    }

    /**
     * Atomically updates (with memory effects as specified by {@link
     * VarHandle#compareAndSet}) the current value with the results of
     * applying the given function, returning the updated value. The
     * function should be side-effect-free, since it may be re-applied
     * when attempted updates fail due to contention among threads.
     *
     * @param updateFunction a side-effect-free function
     * @return the updated value
     */
    public final float updateAndGet(FloatUnaryOperator updateFunction) {
        return value.updateAndGet(toIntUnaryOperator(updateFunction));
    }

    @Override
    public String toString() {
        return Float.toString(get());
    }

    @Override
    public int intValue() {
        return (int) get();
    }

    @Override
    public long longValue() {
        return (long) get();
    }

    @Override
    public double doubleValue() {
        return get();
    }

    @Override
    public float floatValue() {
        return get();
    }


    static IntUnaryOperator toIntUnaryOperator(FloatUnaryOperator func) {
        return i -> Float.floatToIntBits(func.apply(Float.intBitsToFloat(i)));
    }
}
