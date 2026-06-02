package net.fokinatorr.sparkle.util.concurrent.atomic;

import it.unimi.dsi.fastutil.doubles.AbstractDoubleIterator;
import it.unimi.dsi.fastutil.doubles.DoubleIterable;
import it.unimi.dsi.fastutil.doubles.DoubleIterator;

import java.io.Serializable;
import java.lang.invoke.VarHandle;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleUnaryOperator;

import static net.fokinatorr.sparkle.util.concurrent.atomic.AtomicDouble.toLongUnaryOperator;

/**
 * A {@code double} array in which elements can be updated atomically. Internally stores a {@code long[]}.
 * Can also be used in enhanced {@code for} (for-each) loops,
 * but it's recommended to use {@link #forEach(DoubleConsumer)} to avoid (un)boxing.
 */
public class AtomicDoubleArray implements DoubleIterable, Serializable {
    private final AtomicLongArray values;

    /**
     * Creates a new {@code AtomicDoubleArray} of the given length, with all
     * elements initially zero.
     *
     * @param length the length of the array
     */
    public AtomicDoubleArray(int length) {
        this.values = new AtomicLongArray(length);
    }

    /**
     * Creates a new {@code AtomicDoubleArray} with the same length as, and
     * all elements copied from, the given array.
     *
     * @param array the array to copy elements from
     * @throws NullPointerException if array is null
     */
    public AtomicDoubleArray(double[] array) {
        this.values = new AtomicLongArray(Arrays.stream(array).mapToLong(Double::doubleToLongBits).toArray());
    }

    /**
     * {@return the length of the array}
     */
    public final int length() {
        return values.length();
    }

    /**
     * Returns the current value of the element at index {@code i},
     * with memory effects as specified by {@link VarHandle#getVolatile}.
     *
     * @param i the index
     * @return the current value
     */
    public final double get(int i) {
        return Double.longBitsToDouble(values.get(i));
    }

    /**
     * Sets the element at index {@code i} to {@code newValue},
     * with memory effects as specified by {@link VarHandle#setVolatile}.
     *
     * @param i the index
     * @param newValue the new value
     */
    public final void set(int i, double newValue) {
        values.set(i, Double.doubleToLongBits(newValue));
    }

    /**
     * Atomically sets the element at index {@code i} to {@code
     * newValue} and returns the old value,
     * with memory effects as specified by {@link VarHandle#getAndSet}.
     *
     * @param i the index
     * @param newValue the new value
     * @return the previous value
     */
    public final double getAndSet(int i, double newValue) {
        return Double.longBitsToDouble(values.getAndSet(i, Double.doubleToLongBits(newValue)));
    }

    /**
     * Atomically sets the element at index {@code i} to {@code newValue}
     * if the element's current value {@code == expectedValue},
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * @param i the index
     * @param expectedValue the expected value
     * @param newValue the new value
     * @return {@code true} if successful. False return indicates that
     * the actual value was not equal to the expected value.
     */
    public final boolean compareAndSet(int i, double expectedValue, double newValue) {
        return values.compareAndSet(i, Double.doubleToLongBits(expectedValue), Double.doubleToLongBits(newValue));
    }

    /**
     * Atomically increments the value of the element at index {@code i},
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * <p>Equivalent to {@code getAndAdd(i, 1.0)}.
     *
     * @param i the index
     * @return the previous value
     */
    public final double getAndIncrement(int i) {
        return getAndAdd(i, 1.0);
    }

    /**
     * Atomically decrements the value of the element at index {@code i},
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * <p>Equivalent to {@code getAndAdd(i, -1.0)}.
     *
     * @param i the index
     * @return the previous value
     */
    public final double getAndDecrement(int i) {
        return getAndAdd(i, -1.0);
    }

    /**
     * Atomically adds the given value to the element at index {@code i},
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * @param i the index
     * @param delta the value to add
     * @return the previous value
     */
    public final double getAndAdd(int i, double delta) {
        while (true) {
            long currentBits = values.get(i);
            double currentValue = Double.longBitsToDouble(currentBits);
            long nextBits = Double.doubleToLongBits(currentValue + delta);
            if (values.compareAndSet(i, currentBits, nextBits)) {
                return currentValue;
            }
        }
    }

    /**
     * Atomically increments the value of the element at index {@code i},
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * <p>Equivalent to {@code getAndAdd(i, 1.0)}.
     *
     * @param i the index
     * @return the updated value
     */
    public final double incrementAndGet(int i) {
        return getAndAdd(i, 1.0) + 1.0;
    }

    /**
     * Atomically decrements the value of the element at index {@code i},
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * <p>Equivalent to {@code getAndAdd(i, -1.0)}.
     *
     * @param i the index
     * @return the updated value
     */
    public final double decrementAndGet(int i) {
        return getAndAdd(i, -1.0) - 1.0;
    }

    /**
     * Atomically adds the given value to the element at index {@code i},
     * with memory effects as specified by {@link VarHandle#compareAndSet}.
     *
     * @param i the index
     * @param delta the value to add
     * @return the updated value
     */
    public final double addAndGet(int i, double delta) {
        return getAndAdd(i, delta) + delta;
    }

    /**
     * Atomically updates (with memory effects as specified by {@link
     * VarHandle#compareAndSet}) the element at index {@code i} with
     * the results of applying the given function, returning the
     * previous value. The function should be side-effect-free, since
     * it may be re-applied when attempted updates fail due to
     * contention among threads.
     *
     * @param i the index
     * @param updateFunction a side-effect-free function
     * @return the previous value
     */
    public final long getAndUpdate(int i, DoubleUnaryOperator updateFunction) {
        return values.getAndUpdate(i, toLongUnaryOperator(updateFunction));
    }

    /**
     * Atomically updates (with memory effects as specified by {@link
     * VarHandle#compareAndSet}) the element at index {@code i} with
     * the results of applying the given function, returning the
     * updated value. The function should be side-effect-free, since it
     * may be re-applied when attempted updates fail due to contention
     * among threads.
     *
     * @param i the index
     * @param updateFunction a side-effect-free function
     * @return the updated value
     */
    public final long updateAndGet(int i, DoubleUnaryOperator updateFunction) {
        return values.updateAndGet(i, toLongUnaryOperator(updateFunction));
    }

    // Atomic iterator over this double array
    private class Itr extends AbstractDoubleIterator {
        final AtomicInteger cursor = new AtomicInteger();

        @Override
        public boolean hasNext() {
            return cursor.get() < length();
        }

        @Override
        public double nextDouble() {
            if (cursor.get() > length()) {
                throw new NoSuchElementException();
            }
            return get(cursor.getAndIncrement());
        }
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public DoubleIterator iterator() {
        return new Itr();
    }
}
