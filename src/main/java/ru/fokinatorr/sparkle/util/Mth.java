package ru.fokinatorr.sparkle.util;

import lombok.experimental.UtilityClass;

import java.util.random.RandomGenerator;

/**
 * Several other math utilities.
 */
@UtilityClass
public class Mth {

    /**
     * Returns {@code value} clamped between {@code min} and {@code max}.
     * @param value the value to clamp
     * @param min the min value
     * @param max the max value
     */
    public double clamp(double value, double min, double max) {
        return Math.clamp(value, min, max);
    }

    /**
     * Returns {@code value} clamped between {@code min} and {@code max}.
     * @param value the value to clamp
     * @param min the min value
     * @param max the max value
     */
    public int clamp(long value, int min, int max) {
        return Math.clamp(value, min, max);
    }

    /**
     * Returns {@code value} wrap-around clamped between {@code min} and {@code max}
     * (the result is clamped to the range {@code [min, max)}).
     * @param value the value to clamp
     * @param min the min value
     * @param max the max value
     * @throws IllegalArgumentException if {@code min} is more than or equal to {@code max}
     */
    public double wrapClamp(double value, double min, double max) {
        if (min >= max) {
            throw new IllegalArgumentException("min should be less than max");
        }
        // I honestly don't know how this even works
        double range = max - min;
        double diff = value - min;
        double wrapped = diff % range;
        if (wrapped < 0) {
            wrapped += range;
        }
        return min + wrapped;
    }

    /**
     * Returns {@code value} wrap-around clamped between {@code min} and {@code max}
     * (the result is clamped to the range {@code [min, max)}).
     * @param value the value to clamp
     * @param min the min value
     * @param max the max value
     * @throws IllegalArgumentException if {@code min} is more than or equal to {@code max}
     */
    public int wrapClamp(int value, int min, int max) {
        if (min >= max) {
            throw new IllegalArgumentException("min should be less than max");
        }
        int range = max - min;
        int diff = value - min;
        int wrapped = diff % range;
        if (wrapped < 0) {
            wrapped += range;
        }
        return min + wrapped;
    }
}
