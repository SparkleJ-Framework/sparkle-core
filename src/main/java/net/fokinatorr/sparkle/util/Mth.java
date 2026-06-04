package net.fokinatorr.sparkle.util;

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

    /**
     * Calculates a point on cubic Bézier curve using the Bernstein formula:
     * <pre>
     *     B(t, n=3) = (1−t)³·p₀ + 3(1−t)²t·p₁ + 3(1−t)t²·p₂ + t³·p₃
     * </pre>
     * @param t the <i>t</i> coefficient (0 &lt;= t &lt;= 1)
     * @param p0 start coordinate
     * @param p1 first control coordinate
     * @param p2 second control coordinate
     * @param p3 end coordinate
     * @return the calculated coordinate
     * @throws IllegalArgumentException if {@code t} is out of bounds
     */
    public double cubicCurve(double t, double p0, double p1, double p2, double p3) {
        if (t > 1 || t < 0) {
            throw new IllegalArgumentException("Invalid 't' coefficient: " + t);
        }
        // p₀(1-t)³ + 3(1-t)²tp₁ + 3(1-t)t²p₂ + t³p₃
        double oneMinusT = 1 - t;
        double tSquared = t * t;
        double oneMinusTSquared = oneMinusT * oneMinusT;
        return oneMinusTSquared * oneMinusT * p0 +
               3 * oneMinusTSquared * t * p1 +
               3 * oneMinusT * tSquared * p2 +
               tSquared * t * p3;
    }

    /**
     * Calculates a point on a quadratic Bézier curve using the Bernstein formula:
     * <pre>
     *     B(t, n=2) = (1-t)²·p₀ + 2(1-t)t·p₁ + t²·p₂
     * </pre>
     * @param t the <i>t</i> coefficient (0 &lt;= t &lt;= 1)
     * @param p0 start coordinate
     * @param p1 control coordinate
     * @param p2 end coordinate
     * @return the calculated coordinate
     * @throws IllegalArgumentException if {@code t} is out of bounds
     */
    public double quadCurve(double t, double p0, double p1, double p2) {
        if (t > 1 || t < 0) {
            throw new IllegalArgumentException("Invalid 't' coefficient: " + t);
        }
        // p₀(1-t)² + 2(1-t)tp₁ + t²p₂
        double oneMinusT = 1 - t;
        return oneMinusT * oneMinusT * p0 +
               2 * oneMinusT * t * p1 +
               t * t * p2;
    }
}
