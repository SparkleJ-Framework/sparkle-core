package net.fokinatorr.sparkle.phys2d;

/**
 * Represents a point in 2D space.
 * Can also represent a 2D vector or 2D dimensions (width &amp; height respectively).
 * <p>This class has convenience methods for movement. They all can throw an exception as specified
 * in the {@link #Point2D(double, double) constructor}.
 *
 * @param x the X coordinate
 * @param y the Y coordinate
 */
public record Point2D(double x, double y) {

    /**
     * A 2D point with both coordinates set to {@code 0}.
     */
    public static final Point2D ZERO = new Point2D(0, 0);

    /**
     * Creates a new 2D point.
     *
     * @param x the X coordinate
     * @param y the Y coordinate
     * @throws IllegalArgumentException if either {@code x} or {@code y} is {@link Double#isInfinite(double) infinite} or {@link Double#isNaN(double) NaN}.
     */
    public Point2D {
        if (Double.isInfinite(x)) throw new IllegalArgumentException("x must be finite");
        if (Double.isNaN(x)) throw new IllegalArgumentException("x must not be NaN");
        if (Double.isInfinite(y)) throw new IllegalArgumentException("y must be finite");
        if (Double.isNaN(y)) throw new IllegalArgumentException("y must not be NaN");
    }

    // Movement methods

    /**
     * Returns a new 2D point with the specified X coordinate and this one's Y coordinate.
     *
     * @param newX the new X coordinate
     * @return a new 2D point
     */
    public Point2D x(double newX) {
        return new Point2D(newX, y);
    }

    /**
     * Returns a new 2D point with this one's X coordinate and the specified Y coordinate.
     *
     * @param newY the new Y coordinate
     * @return a new 2D point
     */
    public Point2D y(double newY) {
        return new Point2D(x, newY);
    }

    /**
     * Returns a new 2D point moved by given amount of units along the X axis and unchanged Y coordinate.
     * @param dx the distance to move along the X axis
     * @return a new 2D point
     */
    public Point2D dx(double dx) {
        return new Point2D(x + dx, y);
    }

    /**
     * Returns a new 2D point moved by given amount of units along the Y axis and unchanged X coordinate.
     * @param dy the distance to move along the Y axis
     * @return a new 2D point
     */
    public Point2D dy(double dy) {
        return new Point2D(x, y + dy);
    }

    /**
     * Returns a new 2D point moved by {@code dx} units along the X axis and {@code dy} units along the Y axis.
     * @param dx the distance to move along the X axis
     * @param dy the distance to move along the Y axis
     * @return a new 2D point
     */
    public Point2D translate(double dx, double dy) {
        return new Point2D(x + dx, y + dy);
    }

    /**
     * Returns a new 2D point with both coordinates translated by the given point's coordinates respectively.
     * @param delta the translation delta vector
     * @return a new 2D point
     */
    public Point2D translate(Point2D delta) {
        return new Point2D(x + delta.x, y + delta.y);
    }
}
