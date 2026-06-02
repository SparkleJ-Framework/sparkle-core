package net.fokinatorr.sparkle.effect;

import it.unimi.dsi.fastutil.doubles.AbstractDoubleCollection;
import it.unimi.dsi.fastutil.doubles.AbstractDoubleIterator;
import it.unimi.dsi.fastutil.doubles.DoubleCollection;
import it.unimi.dsi.fastutil.doubles.DoubleIterator;
import it.unimi.dsi.fastutil.objects.*;
import lombok.Data;
import lombok.NonNull;
import net.fokinatorr.sparkle.util.concurrent.atomic.AtomicDoubleArray;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import static java.lang.reflect.Array.newInstance;

/**
 * An object mapping effects to their values.
 * <p>Null keys are not supported.
 * The map contains all the possible keys, so removing a key effectively sets the associated value to
 * {@link K#getDefaultValue() its default value}.
 * <p>The default return value of an effect map is {@code 0.0} and it can't be changed.
 * @param <K> the effect type
 */
public abstract class EffectMap<K extends NormalizableEffect> extends AbstractObject2DoubleMap<K> {

    /**
     * The values array. Similarly to {@link java.util.EnumMap}, maps enum ordinal to value.
     */
    protected final AtomicDoubleArray values;
    /**
     * The effect class, stored because of type erasure
     */
    protected final Class<K> kClass;
    /**
     * All the possible effect values.
     */
    protected final K[] effects;

    /**
     * Creates a new empty {@code EffectMap} with the given possible effect values.
     * @param effects the possible effect values
     * @throws IllegalArgumentException if the effect array size is {@code 0}
     * @throws NullPointerException if the effects array is {@code null}
     */
    protected EffectMap(K[] effects) {
        defRetValue = 0.0d;
        Objects.requireNonNull(effects, "effect array");
        if (effects.length == 0) {
            throw new IllegalArgumentException("No effects provided");
        }
        values = new AtomicDoubleArray(effects.length);
        this.effects = effects;
        //noinspection unchecked
        kClass = (Class<K>) effects.getClass().getComponentType();
        clear(); // Set all values to default
    }

    /**
     * {@inheritDoc}
     *
     * @return {@inheritDoc}
     */
    @Override
    public int size() {
        return values.length();
    }

    /**
     * An effect map is never empty.
     *
     * @return {@code false}
     */
    @Override
    public boolean isEmpty() {
        return false;
    }

    /**
     * Associates the given effect with the given value.
     *
     * @param key   the effect (must not be {@code null})
     * @param value the new value
     * @return the old value of the effect
     * @throws NullPointerException if the key is {@code null}
     */
    @Override
    public double put(K key, double value) {
        Objects.requireNonNull(key, "effect");
        return values.getAndSet(key.ordinal(), key.normalize(value));
    }

    /**
     * Increments the given effect's value by the given delta.
     * @param key the effect
     * @param delta the delta
     * @return the old effect value
     */
    public double increment(K key, double delta) {
        Objects.requireNonNull(key, "effect");
        return values.getAndUpdate(key.ordinal(), oldVal -> key.normalize(oldVal + delta));
    }

    /**
     * Decrements the given effect's value by the given delta.
     * @param key the effect
     * @param delta the delta
     * @return the old effect value
     */
    public double decrement(K key, double delta) {
        Objects.requireNonNull(key, "effect");
        return values.getAndUpdate(key.ordinal(), oldVal -> key.normalize(oldVal - delta));
    }

    /**
     * Returns the value of the given effect.
     *
     * @param key the key
     * @return {@inheritDoc}
     */
    @Override
    public double getDouble(Object key) {
        return kClass.isInstance(key) ? values.get(kClass.cast(key).ordinal()) : defRetValue;
    }

    /**
     * Sets the value of the given effect to its default value.
     *
     * @param key the effect
     * @return {@inheritDoc}
     */
    @Override
    public double removeDouble(Object key) {
        return kClass.isInstance(key)
                ? values.getAndSet(kClass.cast(key).ordinal(), kClass.cast(key).getDefaultValue())
                : defRetValue;
    }

    /**
     * Effectively sets all effect values to their respective default values.
     */
    @Override
    public void clear() {
        for (int i = 0; i < values.length(); i++) {
            values.set(i, effects[i].getDefaultValue());
        }
    }

    /**
     * Creates and returns a deep copy of this effect map. The copied map's contents are independent of this map's contents.
     * @return a deep copy of this map
     */
    public abstract EffectMap<K> copy();

    /**
     * All keys of type {@link K} are present in the map.
     *
     * @param k {@inheritDoc}
     * @return {@code true} if the given value is not {@code null} and is an instance of {@link K}.
     */
    @Override
    public boolean containsKey(Object k) {
        return kClass.isInstance(k);
    }

    /**
     * {@inheritDoc}
     *
     * @param v the value
     */
    @Override
    public boolean containsValue(double v) {
        final AtomicBoolean result = new AtomicBoolean(false);
        values.forEach(value_ -> {
            if (value_ == v) {
                result.set(true);
            }
        });
        return result.get();
    }

    // keySet

    private transient ObjectSet<K> keySet;

    @Override
    public @NonNull ObjectSet<K> keySet() {
        var ks = keySet;
        return ks == null ? (keySet = new KeySet()) : ks;
    }

    private class KeySet extends AbstractObjectSet<K> {
        // Generally, something similar to set from values array but with "remove" options

        private class KeyItr extends AbstractObjectIterator<K> {
            // Iterator over an array with "removing" capability
            int cursor = 0;

            @Override
            public boolean hasNext() {
                return cursor < effects.length;
            }

            @Override
            public K next() {
                if (cursor >= effects.length) {
                    throw new NoSuchElementException();
                }
                return effects[cursor++];
            }

            @Override
            public void remove() {
                int cursor = this.cursor;
                if (cursor == 0) {
                    throw new IllegalStateException("next() has not been yet called");
                }
                values.set(cursor - 1, effects[cursor - 1].getDefaultValue());
            }
        }

        @Override
        public @NonNull ObjectIterator<K> iterator() {
            return new KeyItr();
        }

        @Override
        public int size() {
            return EffectMap.this.size();
        }

        @Override
        public void clear() {
            EffectMap.this.clear();
        }

        @Override
        public K @NonNull [] toArray() {
            return effects.clone();
        }

        @Override
        public <T> T @NonNull [] toArray(T @NonNull [] a) {
            int size = size();
            if (a.length < size)
                //noinspection unchecked
                a = (T[]) newInstance(a.getClass().componentType(), size);
            if (a.length > size)
                a[size] = null;
            //noinspection ReassignedVariable, SuspiciousSystemArraycopy
            System.arraycopy(effects, 0, a, 0, effects.length);
            return a;
        }

        @Override
        public boolean contains(Object o) {
            return containsKey(o);
        }

        @Override
        public boolean remove(Object o) {
            boolean result = containsKey(o);
            EffectMap.this.removeDouble(o);
            return result;
        }
    }

    // values

    private transient DoubleCollection valuesCollection;

    @Override
    public @NonNull DoubleCollection values() {
        var vals = valuesCollection;
        return vals == null ? (valuesCollection = new Values()) : vals;
    }

    private class Values extends AbstractDoubleCollection {

        @Override
        public @NonNull DoubleIterator iterator() {
            return new ValueItr();
        }

        private class ValueItr extends AbstractDoubleIterator {
            int cursor;

            @Override
            public boolean hasNext() {
                return cursor < values.length();
            }

            @Override
            public double nextDouble() {
                if (cursor >= values.length()) {
                    throw new NoSuchElementException();
                }
                return values.get(cursor++);
            }

            @Override
            public void remove() {
                int cursor = this.cursor;
                if (cursor == 0) {
                    throw new IllegalStateException("next() has not been yet called");
                }
                values.set(cursor - 1, effects[cursor - 1].getDefaultValue());
            }
        }

        @Override
        public int size() {
            return EffectMap.this.size();
        }

        @Override
        public void clear() {
            EffectMap.this.clear();
        }

        @Override
        public double[] toDoubleArray() {
            double[] result = new double[values.length()];
            for (int i = 0; i < result.length; i++) {
                result[i] = values.get(i);
            }
            return result;
        }

        @Override
        public boolean contains(double k) {
            return containsValue(k);
        }
    }

    // entrySet

    private transient ObjectSet<Object2DoubleMap.Entry<K>> entrySet;

    @Override
    public ObjectSet<Object2DoubleMap.Entry<K>> object2DoubleEntrySet() {
        var es = entrySet;
        return es == null ? (entrySet = new EntrySet()) : es;
    }

    private class EntrySet extends AbstractObjectSet<Object2DoubleMap.Entry<K>> {

        final Object[] entries = new Object[values.length()];

        EntrySet() {
            for (int i = 0; i < entries.length; i++) {
                entries[i] = new Entry(i);
            }
        }

        @Override
        public @NonNull ObjectIterator<Object2DoubleMap.Entry<K>> iterator() {
            return new EntryItr();
        }

        class EntryItr extends AbstractObjectIterator<Object2DoubleMap.Entry<K>> {
            int cursor = 0;

            @Override
            public boolean hasNext() {
                return cursor < entries.length;
            }

            @Override
            public Object2DoubleMap.Entry<K> next() {
                if (cursor >= entries.length) {
                    throw new NoSuchElementException();
                }
                //noinspection unchecked
                return (Entry) entries[cursor++];
            }

            @Override
            public void remove() {
                int cursor = this.cursor;
                if (cursor == 0) {
                    throw new IllegalStateException("next() has not been yet called");
                }
                values.set(cursor - 1, effects[cursor - 1].getDefaultValue());
            }
        }

        @Override
        public int size() {
            return EffectMap.this.size();
        }

        @Override
        public void clear() {
            EffectMap.this.clear();
        }

        @Override
        public Object @NonNull [] toArray() {
            return entries.clone();
        }

        @Override
        public <T> T @NonNull [] toArray(T @NonNull [] a) {
            int size = size();
            if (a.length < size)
                //noinspection unchecked
                a = (T[]) newInstance(a.getClass().componentType(), size);
            if (a.length > size)
                a[size] = null;
            //noinspection ReassignedVariable, SuspiciousSystemArraycopy
            System.arraycopy(entries, 0, a, 0, entries.length);
            return a;
        }

        @Override
        public boolean contains(Object o) {
            return o instanceof Object2DoubleMap.Entry<?> entry
                    && kClass.isInstance(entry.getKey())
                    && EffectMap.this.getDouble(entry.getKey()) == entry.getDoubleValue();
        }

        @Override
        public boolean remove(Object o) {
            if (o != null) {
                for (Object object : entries) {
                    //noinspection unchecked
                    Entry entry = (Entry) object;
                    if (entry.equals(o)) {
                        entry.setValue(entry.getKey().getDefaultValue());
                        return true;
                    }
                }
            }
            return false;
        }
    }


    @Data
    private class Entry implements Object2DoubleMap.Entry<K> {
        final int index;

        @Override
        public K getKey() {
            return effects[index];
        }

        @Override
        public double getDoubleValue() {
            return values.get(index);
        }

        @Override
        public double setValue(double value) {
            return EffectMap.this.put(effects[index], value);
        }

        @Override
        public boolean equals(Object o) {
            if (o instanceof Object2DoubleMap.Entry<?> object2DoubleEntry) {
                // No instanceof because of compile error
                //noinspection RedundantClassCall
                if (Entry.class.isInstance(object2DoubleEntry)) {
                    @SuppressWarnings("unchecked")
                    Entry entry = (Entry) object2DoubleEntry;
                    return entry.index == this.index
                            && entry.getDoubleValue() == this.getDoubleValue();
                }
                return object2DoubleEntry.getKey() instanceof NormalizableEffect effect
                        && effect.ordinal() == index
                        && object2DoubleEntry.getDoubleValue() == this.getDoubleValue();
            }
            return false;
        }

        @Override
        public int hashCode() {
            return getKey().hashCode() ^ Double.hashCode(getDoubleValue());
        }
    }

    /**
     * Throws {@link UnsupportedOperationException}.
     *
     * @param rv ignored
     * @throws UnsupportedOperationException always
     */
    @Override
    public final void defaultReturnValue(double rv) {
        throw new UnsupportedOperationException("defaultReturnValue() is not supported for EffectMap. This map always contains all " + kClass.getSimpleName() + " keys each with its own default value.");
    }
}
