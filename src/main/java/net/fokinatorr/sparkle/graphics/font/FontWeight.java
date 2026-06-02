package net.fokinatorr.sparkle.graphics.font;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.util.Collection;

import static lombok.AccessLevel.PRIVATE;

/**
 * A font's weight (thickness).
 * <p>Note: most fonts don't support all weights; most widely supported weight values are {@link #NORMAL} and {@link #BOLD}.
 */
@FieldDefaults(makeFinal = true, level = PRIVATE)
@Getter
@RequiredArgsConstructor
public enum FontWeight {
    THIN(1),
    EXTRA_LIGHT(2),
    LIGHT(3),
    NORMAL(4),
    MEDIUM(5),
    SEMI_BOLD(6),
    BOLD(7),
    EXTRA_BOLD(8),
    BLACK(9);

    /**
     * The lightest font weight.
     */
    public static final FontWeight MIN_VALUE = THIN;
    /**
     * The boldest font weight.
     */
    public static final FontWeight MAX_VALUE = BLACK;

    /**
     * The weight's scalar value.
     * <p>This is used to choose the closest supported weight.
     */
    int value;

    /**
     * Returns a font weight that is bolder than this weight by one.
     * @return a bolder font weight
     */
    public FontWeight bolder() {
        return this == MAX_VALUE ? this : ValueOfMapHolder.MAP.get(value + 1);
    }

    /**
     * Returns a font weight that is lighter than this weight by one.
     * @return a lighter font weight
     */
    public FontWeight lighter() {
        return this == MIN_VALUE ? this : ValueOfMapHolder.MAP.get(value - 1);
    }

    /**
     * Returns the closest weight to this one from the specified collection.
     * <p>If two weights are found at the same distance from this one, the lighter one is returned.
     * @param weights the possible candidates
     * @return the closest of them to this one
     * @throws IllegalArgumentException if the collection is empty
     */
    public FontWeight closestOf(Collection<? extends FontWeight> weights) {
        if (weights.contains(this)) {
            return this;
        }
        for (
                FontWeight lighter = this, bolder = this;
                !(lighter == MIN_VALUE || bolder == MAX_VALUE);
                lighter = lighter.lighter(), bolder = bolder.bolder()
        ) {
            if (weights.contains(lighter)) return lighter;
            if (weights.contains(bolder)) return bolder;
        }
        throw new IllegalArgumentException("No available weights");
    }

    /**
     * Returns a font weight with the given scalar value.
     * @param value the weight value
     * @return the respective font weight
     * @throws IllegalArgumentException if no such font weight exists
     */
    public static FontWeight valueOf(int value) {
        Int2ObjectMap<FontWeight> m = ValueOfMapHolder.MAP;
        if (!m.containsKey(value)) {
            throw new IllegalArgumentException("No weight with value " + value);
        }
        return m.get(value);
    }

    /**
     * Lazy holder for the scalar value to instance map.
     */
    private static class ValueOfMapHolder {
        static final Int2ObjectMap<FontWeight> MAP;

        static {
            Int2ObjectMap<FontWeight> m = new Int2ObjectOpenHashMap<>();
            for (FontWeight wt : values()) {
                m.put(wt.value, wt);
            }
            MAP = Int2ObjectMaps.unmodifiable(m);
        }
    }
}
