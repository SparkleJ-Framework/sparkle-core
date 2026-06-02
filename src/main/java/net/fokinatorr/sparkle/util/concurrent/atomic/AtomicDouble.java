package net.fokinatorr.sparkle.util.concurrent.atomic;

import java.io.Serializable;
import java.lang.invoke.VarHandle;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.DoubleUnaryOperator;
import java.util.function.LongUnaryOperator;

/**
 * A {@code double} value that can be updated atomically. Internally stores a {@code long}.
 */
public class AtomicDouble extends Number implements Serializable {

    private final AtomicLong value;

    /**
     * Creates a new {@code AtomicDouble} with initial value {@code 0.0}.
     */
    public AtomicDouble() {
        this.value = new AtomicLong();
    }

    /**
     * Creates a new {@code AtomicDouble} with the given initial value.
     *
     * @param initialValue the initial value
     */
    public AtomicDouble(double initialValue) {
        this.value = new AtomicLong(Double.doubleToLongBits(initialValue));
    }

    // Delegate everything to "value" but converting double values to/from long bits

    /**
     * Returns the current value, with memory effects as specified by {@link VarHandle#getVolatile}.
     *
     * @return the current value
     */
    public final double get() {
        return Double.longBitsToDouble(value.get());
    }

    /**
     * Sets the value to the given value, with memory effects as specified by {@link VarHandle#setVolatile}.
     *
     * @param newValue the new value
     */
    public final void set(double newValue) {
        value.set(Double.doubleToLongBits(newValue));
    }

    /**
     * Sets the value to the given value, with memory effects as specified by {@link VarHandle#setRelease}.
     *
     * @param newValue the new value
     */
    public final void lazySet(double newValue) {
        value.lazySet(Double.doubleToLongBits(newValue));
    }

    /**
     * Atomically sets the value to the given value and returns the old value,
     * with memory effects as specified by {@link VarHandle#getAndSet}.
     *
     * @param newValue the new value
     * @return the previous value
     */
    public final double getAndSet(double newValue) {
        return Double.longBitsToDouble(value.getAndSet(Double.doubleToLongBits(newValue)));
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
    public final boolean compareAndSet(double expectedValue, double newValue) {
        return value.compareAndSet(Double.doubleToLongBits(expectedValue), Double.doubleToLongBits(newValue));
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
    public final boolean weakCompareAndSetPlain(double expectedValue, double newValue) {
        return value.weakCompareAndSetPlain(Double.doubleToLongBits(expectedValue), Double.doubleToLongBits(newValue));
    }

    /**
     * Atomically increments the current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     * <p>Equivalent to {@code getAndAdd(1.0)}.
     *
     * @return the previous value
     */
    public final double getAndIncrement() {
        return getAndAdd(1.0d);
    }

    /**
     * Atomically decrements the current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     * <p>Equivalent to {@code getAndAdd(-1.0)}.
     *
     * @return the previous value
     */
    public final double getAndDecrement() {
        return getAndAdd(-1.0d);
    }

    /**
     * Atomically adds the given value to current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * @param delta the value to add
     * @return the previous value
     */
    public final double getAndAdd(double delta) {
        while (true) {
            long currentBits = value.get();
            double currentValue = Double.longBitsToDouble(currentBits);
            long nextBits = Double.doubleToLongBits(currentValue + delta);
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
    public final double incrementAndGet() {
        return getAndAdd(1.0d) + 1.0d;
    }

    /**
     * Atomically decrements the current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     * <p>Equivalent to {@code addAndGet(-1.0)}.
     *
     * @return the updated value
     */
    public final double decrementAndGet() {
        return getAndAdd(-1.0d) - 1.0d;
    }

    /**
     * Atomically adds the given value to current value,
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * @param delta the value to add
     * @return the updated value
     */
    public final double addAndGet(double delta) {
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
    public final double getAndUpdate(DoubleUnaryOperator updateFunction) {
        return Double.longBitsToDouble(value.getAndUpdate(toLongUnaryOperator(updateFunction)));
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
    public final double updateAndGet(DoubleUnaryOperator updateFunction) {
        return Double.longBitsToDouble(value.updateAndGet(toLongUnaryOperator(updateFunction)));
    }

    @Override
    public String toString() {
        return Double.toString(get());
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
        return (float) get();
    }


    static LongUnaryOperator toLongUnaryOperator(DoubleUnaryOperator func) {
        return l -> Double.doubleToLongBits(func.applyAsDouble(Double.longBitsToDouble(l)));
    }
}
