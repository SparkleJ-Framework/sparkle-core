package net.fokinatorr.sparkle.effect;

/**
 * An effect that supports normalizing its values.
 */
public interface NormalizableEffect {

    /**
     * Normalizes the given value to be suitable for this effect.
     * @param value the value to normalize
     * @return the normalized value
     */
    double normalize(double value);

    /**
     * Returns the ordinal of this effect instance (in case it's an enum, its position
     * in its enum declaration, where the initial constant is assigned
     * an ordinal of zero).
     * @return the ordinal of this effect instance
     */
    int ordinal();

    /**
     * Returns the default value of this effect instance.
     * @return the default effect value
     */
    double getDefaultValue();
}
